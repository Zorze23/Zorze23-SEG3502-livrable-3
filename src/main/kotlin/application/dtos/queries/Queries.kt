package application.dtos.queries

import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

enum class SkillLevel { BEGINNER, INTERMEDIATE, ADVANCED, EXPERT }
enum class Difficulty { EASY, MODERATE, DIFFICULT, VERY_DIFFICULT }
enum class MembershipStatus { ACTIVE, EXPIRED, SUSPENDED }

data class HikerProfile(
    val name: String,
    val phone: String,
    val address: String,
    val birthDate: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel
)

data class Waiver(
    val accepted: Boolean,
    val guardianAccepted: Boolean = false,
    val guardianName: String? = null
)

data class BrowseHikesQuery(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: Difficulty? = null
)

// Le mot de passe sert à la création du compte et ne doit pas être journalisé.
class RegisterHikerQuery(
    val invitationCode: String,
    val email: String,
    val password: String,
    val profile: HikerProfile,
    val waiver: Waiver
)

data class SignUpForHikeQuery(val hikeId: UUID)
data class CancelSignUpQuery(val registrationId: UUID)
data class UpdateHikerProfileQuery(
    val profile: HikerProfile,
    val guardianWaiver: Waiver? = null
)
data class UpdateMembershipStatusQuery(val hikerId: UUID, val status: MembershipStatus)

data class ApproveOrganizerQuery(
    val hikerId: UUID,
    val certificateNumber: String,
    val issuedOn: LocalDate,
    val expiresOn: LocalDate,
    val organizerLevel: Difficulty
)

data class CloseHikeQuery(val hikeId: UUID)
data class SendHikeReminderQuery(val hikeId: UUID)

data class CreateHikeQuery(
    val title: String,
    val description: String,
    val trailId: String,
    val startsAt: OffsetDateTime,
    val durationMinutes: Int,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int
)

data class CancelHikeQuery(val hikeId: UUID, val reason: String)

data class GenerateTrailUsageReportQuery(val trailId: String, val from: LocalDate, val to: LocalDate)
