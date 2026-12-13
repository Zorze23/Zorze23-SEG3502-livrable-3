package infrastructure.web

import application.dtos.queries.ApproveOrganizerQuery
import application.dtos.queries.BrowseHikesQuery
import application.dtos.queries.CancelHikeQuery
import application.dtos.queries.CancelSignUpQuery
import application.dtos.queries.CloseHikeQuery
import application.dtos.queries.CreateHikeQuery
import application.dtos.queries.Difficulty
import application.dtos.queries.GenerateTrailUsageReportQuery
import application.dtos.queries.MembershipStatus
import application.dtos.queries.RegisterHikerQuery
import application.dtos.queries.SendHikeReminderQuery
import application.dtos.queries.SignUpForHikeQuery
import application.dtos.queries.UpdateHikerProfileQuery
import application.dtos.queries.UpdateMembershipStatusQuery
import application.dtos.results.HikeSummary
import application.dtos.results.HikerDetails
import application.dtos.results.ManagedHike
import application.dtos.results.RegistrationSummary
import application.dtos.results.ScheduledTasksReport
import application.dtos.results.TrailSummary
import application.dtos.results.TrailUsageReportResult
import application.services.Session
import application.usecases.BrowseHikes
import application.usecases.CancelHike
import application.usecases.CancelSignUp
import application.usecases.CloseHike
import application.usecases.CreateHike
import application.usecases.GenerateTrailUsageReport
import application.usecases.ListTrails
import application.usecases.ManageHikes
import application.usecases.RegisterHiker
import application.usecases.RunScheduledTasks
import application.usecases.SendHikeReminder
import application.usecases.SignUpForHike
import application.usecases.UpdateHiker
import application.usecases.ViewHikers
import infrastructure.config.AdjustableClock
import infrastructure.security.BCryptPasswordHasher
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

// Les contrôleurs appellent seulement les commandes de la couche application (jamais les dépôts ni le domaine).
// Chaque requête est une transaction : un refus du domaine annule tout changement.

data class IdResponse(val id: UUID)
data class LoginRequest(val email: String, val password: String)
data class CurrentUserResponse(
    val authenticated: Boolean,
    val email: String? = null,
    val name: String? = null,
    val roles: List<String> = emptyList(),
    val hikerId: UUID? = null,
    val organizer: Boolean = false,
)
data class CancelHikeRequest(val reason: String)
data class MembershipRequest(val status: MembershipStatus)
data class CertificationRequest(
    val certificateNumber: String,
    val issuedOn: LocalDate,
    val expiresOn: LocalDate,
    val organizerLevel: Difficulty,
)
data class ClockRequest(val hours: Long)
data class ClockResponse(val now: OffsetDateTime, val offsetHours: Long, val enabled: Boolean)

/** Cas Se connecter / Se déconnecter (la déconnexion est gérée par le filtre de Spring Security). */
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authenticationManager: AuthenticationManager,
    private val contextRepository: SecurityContextRepository,
    private val session: Session,
    private val viewHikers: ViewHikers,
) {

    @PostMapping("/login")
    @Transactional(readOnly = true)
    fun login(@RequestBody body: LoginRequest, request: HttpServletRequest, response: HttpServletResponse): CurrentUserResponse {
        val authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(body.email.trim(), body.password),
        )
        request.getSession(true)
        request.changeSessionId() // protection contre la fixation de session
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        contextRepository.saveContext(context, request, response)
        return me()
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    fun me(): CurrentUserResponse {
        val user = session.currentUser() ?: return CurrentUserResponse(authenticated = false)
        val profile = user.hikerId?.let { viewHikers.myProfile() }
        val email = (SecurityContextHolder.getContext().authentication?.name)
        return CurrentUserResponse(
            authenticated = true,
            email = profile?.email ?: email,
            name = profile?.profile?.name ?: "Administrateur",
            roles = user.roles.map { it.name },
            hikerId = user.hikerId?.value,
            organizer = profile?.organizer ?: false,
        )
    }
}

@RestController
@RequestMapping("/api/hikes")
@Transactional
class HikeController(
    private val browseHikes: BrowseHikes,
    private val createHike: CreateHike,
    private val signUpForHike: SignUpForHike,
    private val cancelHike: CancelHike,
    private val manageHikes: ManageHikes,
) {

    /** Parcourir les randonnées : public. */
    @GetMapping
    fun browse(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: Difficulty?,
    ): List<HikeSummary> = browseHikes.browseHikes(BrowseHikesQuery(trailName?.takeIf { it.isNotBlank() }, date, difficulty))

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody query: CreateHikeQuery) = IdResponse(createHike.createHike(query))

    @GetMapping("/managed")
    fun managed(): List<ManagedHike> = manageHikes.managedHikes()

    @PostMapping("/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    fun signUp(@PathVariable id: UUID) = IdResponse(signUpForHike.signUpForHike(SignUpForHikeQuery(id)))

    @PostMapping("/{id}/cancel")
    fun cancel(@PathVariable id: UUID, @RequestBody body: CancelHikeRequest): ResponseEntity<Unit> {
        cancelHike.cancelHike(CancelHikeQuery(id, body.reason))
        return ResponseEntity.noContent().build()
    }
}

@RestController
@RequestMapping("/api")
@Transactional
class HikerController(
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val cancelSignUp: CancelSignUp,
    private val viewHikers: ViewHikers,
    private val listTrails: ListTrails,
) {

    /** Enregistrer un randonneur : public, autorisé par un code d’invitation. */
    @PostMapping("/hikers/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@RequestBody query: RegisterHikerQuery): IdResponse {
        require(query.password.length >= BCryptPasswordHasher.MIN_LENGTH) {
            "Le mot de passe doit compter au moins ${BCryptPasswordHasher.MIN_LENGTH} caractères"
        }
        return IdResponse(registerHiker.registerHiker(query))
    }

    @GetMapping("/me/profile")
    fun myProfile(): HikerDetails = viewHikers.myProfile()

    @PutMapping("/me/profile")
    fun updateProfile(@RequestBody query: UpdateHikerProfileQuery): HikerDetails {
        updateHiker.updateHikerProfile(query)
        return viewHikers.myProfile()
    }

    @GetMapping("/me/registrations")
    fun myRegistrations(): List<RegistrationSummary> = viewHikers.myRegistrations()

    @DeleteMapping("/registrations/{id}")
    fun cancelRegistration(@PathVariable id: UUID): ResponseEntity<Unit> {
        cancelSignUp.cancelSignUp(CancelSignUpQuery(id))
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/trails")
    fun trails(): List<TrailSummary> = listTrails.listTrails()
}

@RestController
@RequestMapping("/api/admin")
@Transactional
class AdminController(
    private val viewHikers: ViewHikers,
    private val updateHiker: UpdateHiker,
    private val generateReport: GenerateTrailUsageReport,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val runScheduledTasks: RunScheduledTasks,
    private val clock: AdjustableClock,
    @Value("\${carhms.demo.enabled:false}") private val demoEnabled: Boolean,
) {

    @GetMapping("/hikers")
    fun hikers(): List<HikerDetails> = viewHikers.listHikers()

    @PutMapping("/hikers/{id}/membership")
    fun membership(@PathVariable id: UUID, @RequestBody body: MembershipRequest): ResponseEntity<Unit> {
        updateHiker.updateMembershipStatus(UpdateMembershipStatusQuery(id, body.status))
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/hikers/{id}/certification")
    fun approveOrganizer(@PathVariable id: UUID, @RequestBody body: CertificationRequest): ResponseEntity<Unit> {
        updateHiker.approveOrganizer(
            ApproveOrganizerQuery(id, body.certificateNumber, body.issuedOn, body.expiresOn, body.organizerLevel),
        )
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/reports/trail-usage")
    fun trailUsage(
        @RequestParam trailId: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    ): TrailUsageReportResult = generateReport.generateTrailUsageReport(GenerateTrailUsageReportQuery(trailId, from, to))

    /** Déclenchement manuel de Fermer une randonnée (le domaine exige toujours que la date limite soit atteinte). */
    @PostMapping("/hikes/{id}/close")
    fun close(@PathVariable id: UUID): ResponseEntity<Unit> {
        closeHike.closeHike(CloseHikeQuery(id))
        return ResponseEntity.noContent().build()
    }

    /** Déclenchement manuel de Envoyer un rappel de randonnée. */
    @PostMapping("/hikes/{id}/reminder")
    fun remind(@PathVariable id: UUID): ResponseEntity<Unit> {
        sendHikeReminder.sendHikeReminder(SendHikeReminderQuery(id))
        return ResponseEntity.noContent().build()
    }

    /** Exécute tout de suite ce que le planificateur ferait à sa prochaine exécution. */
    @PostMapping("/scheduler/run")
    fun runScheduler(): ScheduledTasksReport = runScheduledTasks.runScheduledTasks()

    @GetMapping("/clock")
    fun clock() = ClockResponse(OffsetDateTime.now(clock), clock.offset.toHours(), demoEnabled)

    /** Mode démonstration : avance l’horloge du système, puis exécute le planificateur. */
    @PostMapping("/clock/advance")
    fun advance(@RequestBody body: ClockRequest): ScheduledTasksReport {
        check(demoEnabled) { "Mode démonstration désactivé" }
        clock.advance(Duration.ofHours(body.hours))
        return runScheduledTasks.runScheduledTasks()
    }

    @PostMapping("/clock/reset")
    fun reset(): ClockResponse {
        check(demoEnabled) { "Mode démonstration désactivé" }
        clock.reset()
        return clock()
    }
}
