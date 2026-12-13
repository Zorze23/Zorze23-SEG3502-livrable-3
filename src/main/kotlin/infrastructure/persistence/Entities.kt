package infrastructure.persistence

import jakarta.persistence.CascadeType
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

/** Copie locale du catalogue des sentiers de la CCN. */
@Entity
@Table(name = "trails")
class TrailEntity(
    @Id var id: String = "",
    var name: String = "",
    var sector: String = "",
    var trailType: String = "",
    var surface: String = "",
    var difficulty: String = "",
    var season: String = "",
    var hikingAllowed: Boolean = true,
    var parking: Boolean = false,
    var departureName: String = "",
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
)

/** Randonneur. Les renseignements personnels sont chiffrés (AES-GCM) au repos. */
@Entity
@Table(name = "hikers")
class HikerEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(unique = true, nullable = false) var email: String = "",
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var name: String = "",
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var phone: String = "",
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 1024) var address: String = "",
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var birthDate: String = "",
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var emergencyContactName: String = "",
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var emergencyContactPhone: String = "",
    var skillLevel: String = "",
    var waiverSignedOn: LocalDate = LocalDate.EPOCH,
    var waiverMemberAccepted: Boolean = false,
    var waiverGuardianAccepted: Boolean = false,
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var waiverGuardianName: String? = null,
    var membershipStatus: String = "",
    var certificateNumber: String? = null,
    var certificationIssuedOn: LocalDate? = null,
    var certificationExpiresOn: LocalDate? = null,
    var organizerLevel: String? = null,
)

@Entity
@Table(name = "invitation_codes")
class InvitationCodeEntity(
    @Id var code: String = "",
    var usedBy: UUID? = null,
)

/** Compte de connexion; seul le hachage BCrypt du mot de passe est conservé. */
@Entity
@Table(name = "accounts")
class AccountEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(unique = true, nullable = false) var email: String = "",
    @Column(nullable = false) var passwordHash: String = "",
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "account_roles", joinColumns = [JoinColumn(name = "account_id")])
    @Column(name = "role")
    var roles: MutableSet<String> = mutableSetOf(),
    var hikerId: UUID? = null,
)

/** Étape du cycle de vie; un compte nul signifie le système. */
@Embeddable
class StatusChangeEmbeddable(
    var status: String = "",
    var byAccount: UUID? = null,
    var occurredAt: OffsetDateTime = OffsetDateTime.MIN,
)

@Entity
@Table(name = "hikes")
class HikeEntity(
    @Id var id: UUID = UUID.randomUUID(),
    var trailId: String = "",
    var organizerId: UUID = UUID.randomUUID(),
    var title: String = "",
    @Column(length = 4000) var description: String = "",
    var startsAt: OffsetDateTime = OffsetDateTime.MIN,
    var durationMinutes: Long = 0,
    var registrationDeadline: OffsetDateTime = OffsetDateTime.MIN,
    var capacity: Int = 0,
    var difficulty: String = "",
    var meetingPointName: String = "",
    var meetingPointLatitude: Double = 0.0,
    var meetingPointLongitude: Double = 0.0,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "hike_status_history", joinColumns = [JoinColumn(name = "hike_id")])
    @OrderColumn(name = "step_index")
    var statusHistory: MutableList<StatusChangeEmbeddable> = mutableListOf(),
    var cancellationReason: String? = null,
    var cancelledBySystem: Boolean = false,
    var cancelledByAccount: UUID? = null,
    var cancelledAt: OffsetDateTime? = null,
)

/** Liste des participants. La version assure qu’une place n’est jamais attribuée deux fois. */
@Entity
@Table(name = "hike_rosters")
class HikeRosterEntity(
    @Id var hikeId: UUID = UUID.randomUUID(),
    var capacity: Int = 0,
    @Version var version: Long? = null,
    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "hike_id")
    var registrations: MutableList<RegistrationEntity> = mutableListOf(),
)

@Entity
@Table(name = "registrations")
class RegistrationEntity(
    @Id var id: UUID = UUID.randomUUID(),
    var hikerId: UUID = UUID.randomUUID(),
    var registeredAt: OffsetDateTime = OffsetDateTime.MIN,
    var status: String = "",
    var reminderSent: Boolean = false,
)
