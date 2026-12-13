package domain.hiking

import domain.hikers.HikerId
import domain.hikers.OrganizerCertification
import domain.shared.Actor
import domain.shared.DomainEvent
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import domain.trails.Trail
import java.time.Clock
import java.time.Duration
import java.time.OffsetDateTime

/** Opérations du sous-domaine Gestion des randonnées offertes à la couche application. */
class HikingFacade(
    private val hikes: HikeRepository,
    private val hikeFactory: HikeFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun hike(id: HikeId): Hike =
        hikes.findById(id) ?: throw DomainException("Randonnée inconnue : ${id.value}")

    /** Randonnées ouvertes ou complètes dont la date limite n’est pas atteinte. */
    fun browsableHikes(): List<Hike> {
        val now = now()
        return hikes.findAll().filter { it.isRegistrationOpen(now) }
    }

    /** Toutes les randonnées, quel que soit leur statut, triées par date de début. */
    fun allHikes(): List<Hike> = hikes.findAll().sortedBy { it.details.startsAt }

    /** Randonnées ouvertes ou complètes dont la date limite d’inscription est atteinte (Fermer une randonnée). */
    fun dueForClosing(): List<Hike> {
        val now = now()
        return hikes.findAll().filter {
            (it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL) && !now.isBefore(it.details.registrationDeadline)
        }
    }

    /** Randonnées non annulées qui commencent dans les prochaines 24 heures (Envoyer un rappel). */
    fun dueForReminder(): List<Hike> {
        val now = now()
        return hikes.findAll().filter {
            it.status != HikeStatus.CANCELLED && !it.hasStarted(now) && !it.details.startsAt.isAfter(now.plus(REMINDER_LEAD))
        }
    }

    /** Randonnée qui accepte encore les inscriptions et les annulations individuelles. */
    fun openForRegistration(id: HikeId): Hike =
        hike(id).takeIf { it.isRegistrationOpen(now()) }
            ?: throw DomainException("Inscriptions fermées pour la randonnée ${id.value}")

    /**
     * Vérifie le sentier (randonnée permise, saison), la certification et le niveau de l’organisateur,
     * les détails et la date limite (future, avant le début, au plus deux semaines avant).
     */
    fun createHike(
        details: HikeDetails,
        trail: Trail,
        organizerId: HikerId,
        certification: OrganizerCertification?,
        by: Actor,
    ): HikeId {
        val now = now()
        val hikeDate = details.startsAt.toLocalDate()
        when {
            certification == null -> throw DomainException("Le randonneur n’est pas organisateur")
            !certification.isValidOn(hikeDate) -> throw DomainException("Certification non valide à la date de la randonnée")
            !certification.canLead(trail.difficulty) -> throw DomainException("Niveau d’organisateur insuffisant")
            !trail.allowsHikeOn(hikeDate) -> throw DomainException("Sentier non autorisé ou hors saison")
        }
        validate(details, now)

        val hike = hikeFactory.create(details, trail, organizerId, by, now)
        hikes.save(hike)
        events.emit(HikeCreated(hike.id, organizerId, trail.id, by, now))
        return hike.id
    }

    fun markFull(id: HikeId, by: Actor) = change(id) { hike, now -> hike.markFull(by, now) }

    fun reopen(id: HikeId, by: Actor) = change(id) { hike, now -> hike.reopen(by, now) }

    fun close(id: HikeId) = change(id) { hike, now -> hike.close(now) }

    fun cancel(id: HikeId, reason: String, by: Actor) = change(id) { hike, now -> hike.cancel(reason, by, now) }

    private fun validate(details: HikeDetails, now: OffsetDateTime) {
        val deadline = details.registrationDeadline
        when {
            details.title.isBlank() || details.description.isBlank() -> throw DomainException("Titre et description requis")
            details.duration <= Duration.ZERO -> throw DomainException("Durée invalide")
            details.capacity <= 0 -> throw DomainException("Capacité invalide")
            !deadline.isAfter(now) -> throw DomainException("La date limite doit être future")
            !deadline.isBefore(details.startsAt) -> throw DomainException("La date limite doit précéder le début")
            deadline.isBefore(details.startsAt.minus(MAX_DEADLINE_LEAD)) ->
                throw DomainException("La date limite ne peut précéder le début de plus de deux semaines")
        }
    }

    private fun change(id: HikeId, command: (Hike, OffsetDateTime) -> DomainEvent) {
        val hike = hike(id)
        val event = command(hike, now())
        hikes.save(hike)
        events.emit(event)
    }

    private fun now(): OffsetDateTime = OffsetDateTime.now(clock)

    private companion object {
        val MAX_DEADLINE_LEAD: Duration = Duration.ofDays(14)
        val REMINDER_LEAD: Duration = Duration.ofHours(24)
    }
}
