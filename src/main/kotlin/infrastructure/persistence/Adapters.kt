package infrastructure.persistence

import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerFactory
import domain.hikers.HikerId
import domain.hikers.HikerProfile
import domain.hikers.HikerRepository
import domain.hikers.InvitationCode
import domain.hikers.InvitationCodeRepository
import domain.hikers.MembershipStatus
import domain.hikers.OrganizerCertification
import domain.hikers.SkillLevel
import domain.hikers.Waiver
import domain.hiking.Cancellation
import domain.hiking.Hike
import domain.hiking.HikeDetails
import domain.hiking.HikeFactory
import domain.hiking.HikeId
import domain.hiking.HikeRepository
import domain.hiking.HikeStatus
import domain.hiking.StatusChange
import domain.identity.Account
import domain.identity.AccountFactory
import domain.identity.AccountId
import domain.identity.AccountRepository
import domain.identity.PasswordHash
import domain.identity.Role
import domain.registration.HikeRoster
import domain.registration.HikeRosterFactory
import domain.registration.HikeRosterRepository
import domain.registration.Registration
import domain.registration.RegistrationId
import domain.registration.RegistrationStatus
import domain.shared.Actor
import domain.trails.DeparturePoint
import domain.trails.Difficulty
import domain.trails.Season
import domain.trails.Trail
import domain.trails.TrailId
import domain.trails.TrailRepository
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

// ---------- Sentiers (lecture seule : copie locale des données de la CCN) ----------

@Component
class JpaTrailRepository(private val jpa: TrailJpaRepository) : TrailRepository {
    override fun findById(id: TrailId): Trail? = jpa.findById(id.value).orElse(null)?.toDomain()
    override fun findAll(): List<Trail> = jpa.findAll().map { it.toDomain() }
}

internal fun TrailEntity.toDomain() = Trail(
    TrailId(id), name, sector, Difficulty.valueOf(difficulty), Season.valueOf(season), hikingAllowed,
    DeparturePoint(departureName, latitude, longitude),
)

// ---------- Randonneurs et codes d’invitation ----------

@Component
class JpaHikerRepository(private val jpa: HikerJpaRepository) : HikerRepository {

    override fun save(hiker: Hiker) {
        val entity = jpa.findById(hiker.id.value).orElseGet { HikerEntity(id = hiker.id.value) }
        val profile = hiker.profile
        entity.email = hiker.email
        entity.name = profile.name
        entity.phone = profile.phone
        entity.address = profile.address
        entity.birthDate = profile.birthDate.toString()
        entity.emergencyContactName = profile.emergencyContact.name
        entity.emergencyContactPhone = profile.emergencyContact.phone
        entity.skillLevel = profile.skillLevel.name
        entity.waiverSignedOn = hiker.waiver.signedOn
        entity.waiverMemberAccepted = hiker.waiver.memberAccepted
        entity.waiverGuardianAccepted = hiker.waiver.guardianAccepted
        entity.waiverGuardianName = hiker.waiver.guardianName
        entity.membershipStatus = hiker.membershipStatus.name
        val certification = hiker.certification
        entity.certificateNumber = certification?.certificateNumber
        entity.certificationIssuedOn = certification?.issuedOn
        entity.certificationExpiresOn = certification?.expiresOn
        entity.organizerLevel = certification?.organizerLevel?.name
        jpa.save(entity)
    }

    override fun findById(id: HikerId): Hiker? = jpa.findById(id.value).orElse(null)?.toDomain()

    override fun findAll(): List<Hiker> = jpa.findAll().map { it.toDomain() }

    private fun HikerEntity.toDomain(): Hiker {
        val certification = certificateNumber?.let {
            OrganizerCertification(it, certificationIssuedOn!!, certificationExpiresOn!!, Difficulty.valueOf(organizerLevel!!))
        }
        return Hiker(
            HikerId(id),
            email,
            HikerProfile(
                name, phone, address, LocalDate.parse(birthDate),
                EmergencyContact(emergencyContactName, emergencyContactPhone), SkillLevel.valueOf(skillLevel),
            ),
            Waiver(waiverSignedOn, waiverMemberAccepted, waiverGuardianAccepted, waiverGuardianName),
            MembershipStatus.valueOf(membershipStatus),
            certification,
        )
    }
}

@Component
class JpaInvitationCodeRepository(private val jpa: InvitationCodeJpaRepository) : InvitationCodeRepository {
    override fun save(invitationCode: InvitationCode) {
        jpa.save(InvitationCodeEntity(invitationCode.code, invitationCode.usedBy?.value))
    }

    override fun findByCode(code: String): InvitationCode? =
        jpa.findById(code.trim()).orElse(null)?.let { InvitationCode(it.code, it.usedBy?.let(::HikerId)) }
}

@Component
class UuidHikerFactory : HikerFactory {
    override fun create(email: String, profile: HikerProfile, waiver: Waiver) =
        Hiker(HikerId(UUID.randomUUID()), email.trim(), profile, waiver)
}

// ---------- Comptes ----------

@Component
class JpaAccountRepository(private val jpa: AccountJpaRepository) : AccountRepository {
    override fun save(account: Account) {
        jpa.save(
            AccountEntity(
                account.id.value, account.email, account.passwordHash.value,
                account.roles.map { it.name }.toMutableSet(), account.hikerId?.value,
            ),
        )
    }

    override fun findById(id: AccountId): Account? = jpa.findById(id.value).orElse(null)?.toDomain()

    override fun findByEmail(email: String): Account? = jpa.findByEmailIgnoreCase(email.trim())?.toDomain()

    private fun AccountEntity.toDomain() =
        Account(AccountId(id), email, PasswordHash(passwordHash), roles.map(Role::valueOf).toSet(), hikerId?.let(::HikerId))
}

@Component
class UuidAccountFactory : AccountFactory {
    override fun create(email: String, passwordHash: PasswordHash, hikerId: HikerId) =
        Account(AccountId(UUID.randomUUID()), email.trim(), passwordHash, setOf(Role.HIKER), hikerId)
}

// ---------- Randonnées ----------

@Component
class JpaHikeRepository(private val jpa: HikeJpaRepository) : HikeRepository {

    override fun save(hike: Hike) {
        val entity = jpa.findById(hike.id.value).orElseGet { HikeEntity(id = hike.id.value) }
        entity.trailId = hike.trailId.value
        entity.organizerId = hike.organizerId.value
        entity.title = hike.details.title
        entity.description = hike.details.description
        entity.startsAt = hike.details.startsAt
        entity.durationMinutes = hike.details.duration.toMinutes()
        entity.registrationDeadline = hike.details.registrationDeadline
        entity.capacity = hike.details.capacity
        entity.difficulty = hike.difficulty.name
        entity.meetingPointName = hike.meetingPoint.name
        entity.meetingPointLatitude = hike.meetingPoint.latitude
        entity.meetingPointLongitude = hike.meetingPoint.longitude
        entity.statusHistory.clear()
        entity.statusHistory.addAll(hike.statusHistory.map { StatusChangeEmbeddable(it.status.name, it.by.accountId(), it.at) })
        val cancellation = hike.cancellation
        entity.cancellationReason = cancellation?.reason
        entity.cancelledBySystem = cancellation?.by == Actor.System
        entity.cancelledByAccount = cancellation?.by?.accountId()
        entity.cancelledAt = cancellation?.at
        jpa.save(entity)
    }

    override fun findById(id: HikeId): Hike? = jpa.findById(id.value).orElse(null)?.toDomain()

    override fun findAll(): List<Hike> = jpa.findAll().map { it.toDomain() }

    private fun HikeEntity.toDomain(): Hike {
        val cancellation = cancellationReason?.let {
            Cancellation(it, actorOf(if (cancelledBySystem) null else cancelledByAccount), cancelledAt!!)
        }
        return Hike(
            id = HikeId(id),
            trailId = TrailId(trailId),
            organizerId = HikerId(organizerId),
            details = HikeDetails(
                title, description, startsAt, Duration.ofMinutes(durationMinutes), registrationDeadline, capacity,
            ),
            difficulty = Difficulty.valueOf(difficulty),
            meetingPoint = DeparturePoint(meetingPointName, meetingPointLatitude, meetingPointLongitude),
            statusHistory = statusHistory.map { StatusChange(HikeStatus.valueOf(it.status), actorOf(it.byAccount), it.occurredAt) },
            cancellation = cancellation,
        )
    }
}

private fun Actor.accountId(): UUID? = (this as? Actor.User)?.accountId

private fun actorOf(accountId: UUID?): Actor = accountId?.let { Actor.User(it) } ?: Actor.System

/** Crée une randonnée ouverte; difficulté et point de rassemblement viennent du sentier de la CCN. */
@Component
class UuidHikeFactory : HikeFactory {
    override fun create(details: HikeDetails, trail: Trail, organizerId: HikerId, createdBy: Actor, createdAt: OffsetDateTime) =
        Hike(
            id = HikeId(UUID.randomUUID()),
            trailId = trail.id,
            organizerId = organizerId,
            details = details,
            difficulty = trail.difficulty,
            meetingPoint = trail.departurePoint,
            statusHistory = listOf(StatusChange(HikeStatus.OPEN, createdBy, createdAt)),
        )
}

// ---------- Listes des participants ----------

@Component
class JpaHikeRosterRepository(private val jpa: HikeRosterJpaRepository) : HikeRosterRepository {

    /** Met à jour l’entité gérée : sa version (verrouillage optimiste) détecte deux inscriptions simultanées. */
    override fun save(roster: HikeRoster) {
        val entity = jpa.findById(roster.hikeId.value).orElseGet { HikeRosterEntity(hikeId = roster.hikeId.value) }
        entity.capacity = roster.capacity
        val existing = entity.registrations.associateBy { it.id }
        roster.registrations.forEach { registration ->
            val row = existing[registration.id.value]
                ?: RegistrationEntity(id = registration.id.value).also { entity.registrations += it }
            row.hikerId = registration.hikerId.value
            row.registeredAt = registration.registeredAt
            row.status = registration.status.name
            row.reminderSent = registration.reminderSent
        }
        jpa.save(entity)
    }

    override fun findByHikeId(hikeId: HikeId): HikeRoster? = jpa.findById(hikeId.value).orElse(null)?.toDomain()

    override fun findByRegistrationId(registrationId: RegistrationId): HikeRoster? =
        jpa.findByRegistrationId(registrationId.value)?.toDomain()

    private fun HikeRosterEntity.toDomain() = HikeRoster(
        HikeId(hikeId),
        capacity,
        registrations.map {
            Registration(
                RegistrationId(it.id), HikerId(it.hikerId), it.registeredAt,
                RegistrationStatus.valueOf(it.status), it.reminderSent,
            )
        },
    )
}

@Component
class DefaultHikeRosterFactory : HikeRosterFactory {
    override fun create(hikeId: HikeId, capacity: Int) = HikeRoster(hikeId, capacity)
}
