package domain.hikers

import domain.shared.DomainEvent
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import java.time.Clock
import java.time.OffsetDateTime

/** Opérations du sous-domaine Profils et qualifications offertes à la couche application. */
class HikersFacade(
    private val hikers: HikerRepository,
    private val invitationCodes: InvitationCodeRepository,
    private val hikerFactory: HikerFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun hiker(id: HikerId): Hiker =
        hikers.findById(id) ?: throw DomainException("Randonneur inconnu : ${id.value}")

    /** Tous les randonneurs, triés par nom (gestion par un administrateur). */
    fun allHikers(): List<Hiker> = hikers.findAll().sortedBy { it.profile.name }

    /** Code valide et inutilisé, profil complet et décharge valide; le code est consommé. */
    fun registerHiker(invitationCode: String, email: String, profile: HikerProfile, waiver: Waiver): HikerId {
        val code = invitationCodes.findByCode(invitationCode) ?: throw DomainException("Code d’invitation invalide")
        if (code.isUsed) throw DomainException("Code d’invitation déjà utilisé")
        if (!profile.isComplete()) throw DomainException("Renseignements personnels incomplets")
        if (!waiver.isValidFor(profile)) throw DomainException("Décharge non acceptée")

        val now = now()
        val hiker = hikerFactory.create(email, profile, waiver)
        val codeUsed = code.use(hiker.id, now)
        hikers.save(hiker)
        invitationCodes.save(code)
        events.emit(HikerRegistered(hiker.id, email, now))
        events.emit(codeUsed)
        return hiker.id
    }

    fun updateProfile(id: HikerId, profile: HikerProfile, guardianWaiver: Waiver?) =
        change(id) { hiker, now -> hiker.updateProfile(profile, guardianWaiver, now) }

    fun changeMembershipStatus(id: HikerId, status: MembershipStatus) =
        change(id) { hiker, now -> hiker.changeMembershipStatus(status, now) }

    fun approveOrganizer(id: HikerId, certification: OrganizerCertification) =
        change(id) { hiker, now -> hiker.approveAsOrganizer(certification, now) }

    private fun change(id: HikerId, command: (Hiker, OffsetDateTime) -> DomainEvent) {
        val hiker = hiker(id)
        val event = command(hiker, now())
        hikers.save(hiker)
        events.emit(event)
    }

    private fun now(): OffsetDateTime = OffsetDateTime.now(clock)
}
