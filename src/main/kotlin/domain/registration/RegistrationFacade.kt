package domain.registration

import domain.hikers.HikerId
import domain.hiking.HikeId
import domain.shared.DomainEvent
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import java.time.Clock
import java.time.OffsetDateTime

interface HikeRosterFactory {
    fun create(hikeId: HikeId, capacity: Int): HikeRoster
}

interface HikeRosterRepository {
    fun save(roster: HikeRoster)
    fun findByHikeId(hikeId: HikeId): HikeRoster?
    fun findByRegistrationId(registrationId: RegistrationId): HikeRoster?
}

data class SignUpOutcome(
    val registrationId: RegistrationId,
    val status: RegistrationStatus,
    val waitlistPosition: Int?,
    val hikeIsFull: Boolean,
)

data class CancellationOutcome(
    val hikeId: HikeId,
    val promotedHikerId: HikerId?,
    val hasRemainingPlaces: Boolean,
)

/** Opérations du sous-domaine Participation aux randonnées offertes à la couche application. */
class RegistrationFacade(
    private val rosters: HikeRosterRepository,
    private val rosterFactory: HikeRosterFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun roster(hikeId: HikeId): HikeRoster =
        rosters.findByHikeId(hikeId) ?: throw DomainException("Aucune liste de participants : ${hikeId.value}")

    /** Liste des participants, ou null si la randonnée n’en a pas encore. */
    fun findRoster(hikeId: HikeId): HikeRoster? = rosters.findByHikeId(hikeId)

    fun rosterOf(registrationId: RegistrationId): HikeRoster =
        rosters.findByRegistrationId(registrationId)
            ?: throw DomainException("Inscription inconnue : ${registrationId.value}")

    fun openRoster(hikeId: HikeId, capacity: Int) {
        rosters.save(rosterFactory.create(hikeId, capacity))
    }

    fun signUp(hikeId: HikeId, hikerId: HikerId): SignUpOutcome {
        val roster = roster(hikeId)
        record(roster, roster.signUp(hikerId, now()))
        val registration = roster.activeRegistrationOf(hikerId)!!
        return SignUpOutcome(registration.id, registration.status, roster.waitlistPosition(registration.id), roster.isFull())
    }

    /** Seul le propriétaire de l’inscription peut l’annuler. */
    fun cancel(registrationId: RegistrationId, requesterId: HikerId): CancellationOutcome {
        val roster = rosterOf(registrationId)
        if (roster.registration(registrationId)?.hikerId != requesterId) {
            throw DomainException("Seul le propriétaire peut annuler l’inscription")
        }
        val events = roster.cancel(registrationId, now())
        record(roster, events)
        val promoted = events.filterIsInstance<WaitlistedHikerPromoted>().firstOrNull()?.hikerId
        return CancellationOutcome(roster.hikeId, promoted, !roster.isFull())
    }

    /** Annule toutes les inscriptions actives et retourne les membres concernés. */
    fun cancelAll(hikeId: HikeId): List<HikerId> {
        val roster = roster(hikeId)
        val events = roster.cancelAll(now())
        record(roster, events)
        return events.map { it.hikerId }
    }

    fun recordReminderSent(hikeId: HikeId, registrationId: RegistrationId) {
        val roster = roster(hikeId)
        record(roster, listOf(roster.recordReminderSent(registrationId, now())))
    }

    private fun record(roster: HikeRoster, changes: List<DomainEvent>) {
        rosters.save(roster)
        changes.forEach(events::emit)
    }

    private fun now(): OffsetDateTime = OffsetDateTime.now(clock)
}
