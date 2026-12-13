package application.dtos.results

import application.dtos.queries.Difficulty
import application.dtos.queries.HikerProfile
import application.dtos.queries.MembershipStatus
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

/** Sentier du catalogue de la CCN présenté à l’utilisateur. */
data class TrailSummary(
    val id: String,
    val name: String,
    val sector: String,
    val difficulty: Difficulty,
    val season: String,
    val departurePoint: String,
    val latitude: Double,
    val longitude: Double,
)

/** Statistiques d’un sentier pour une période (Générer un rapport d’utilisation des sentiers). */
data class TrailUsageReportResult(
    val trailId: String,
    val trailName: String,
    val from: LocalDate,
    val to: LocalDate,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int,
)

/** Fiche d’un randonneur : visible par lui-même ou par un administrateur. */
data class HikerDetails(
    val id: UUID,
    val email: String,
    val profile: HikerProfile,
    val membershipStatus: MembershipStatus,
    val organizer: Boolean,
    val certificateNumber: String?,
    val certificationIssuedOn: LocalDate?,
    val certificationExpiresOn: LocalDate?,
    val organizerLevel: Difficulty?,
)

/** Inscription active du randonneur connecté. */
data class RegistrationSummary(
    val registrationId: UUID,
    val hikeId: UUID,
    val hikeTitle: String,
    val trailName: String,
    val startsAt: OffsetDateTime,
    val registrationDeadline: OffsetDateTime,
    val status: String,
    val waitlistPosition: Int?,
    val cancellable: Boolean,
)

/** Randonnée vue par son organisateur ou par un administrateur, quel que soit son statut. */
data class ManagedHike(
    val id: UUID,
    val title: String,
    val trailName: String,
    val organizerName: String,
    val startsAt: OffsetDateTime,
    val registrationDeadline: OffsetDateTime,
    val status: String,
    val capacity: Int,
    val confirmedCount: Int,
    val waitlistCount: Int,
    val cancellationReason: String?,
    val statusHistory: List<StatusStep>,
)

/** Étape du cycle de vie : statut, auteur (courriel du compte ou « Système ») et moment. */
data class StatusStep(val status: String, val by: String, val at: OffsetDateTime)

/** Résultat d’une exécution du planificateur. */
data class ScheduledTasksReport(val closedHikes: List<UUID>, val remindedHikes: List<UUID>)
