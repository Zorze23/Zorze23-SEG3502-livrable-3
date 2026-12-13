package infrastructure.config

import application.services.EmailService
import application.services.PasswordHasher
import application.services.Session
import application.services.WeatherService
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
import application.usecases.implementation.BrowseHikesImpl
import application.usecases.implementation.CancelHikeImpl
import application.usecases.implementation.CancelSignUpImpl
import application.usecases.implementation.CloseHikeImpl
import application.usecases.implementation.CreateHikeImpl
import application.usecases.implementation.GenerateTrailUsageReportImpl
import application.usecases.implementation.ListTrailsImpl
import application.usecases.implementation.ManageHikesImpl
import application.usecases.implementation.RegisterHikerImpl
import application.usecases.implementation.RunScheduledTasksImpl
import application.usecases.implementation.SendHikeReminderImpl
import application.usecases.implementation.SignUpForHikeImpl
import application.usecases.implementation.UpdateHikerImpl
import application.usecases.implementation.ViewHikersImpl
import domain.hikers.HikerFactory
import domain.hikers.HikerRepository
import domain.hikers.HikersFacade
import domain.hikers.InvitationCodeRepository
import domain.hiking.HikeFactory
import domain.hiking.HikeRepository
import domain.hiking.HikingFacade
import domain.identity.AccountFactory
import domain.identity.AccountRepository
import domain.identity.IdentityFacade
import domain.registration.HikeRosterFactory
import domain.registration.HikeRosterRepository
import domain.registration.RegistrationFacade
import domain.reporting.ReportingFacade
import domain.shared.DomainEventEmitter
import domain.trails.TrailRepository
import domain.trails.TrailsFacade
import infrastructure.persistence.EncryptedStringConverter
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.ZoneId

/**
 * Racine de composition : les façades du domaine et les réalisations des cas d’utilisation sont des classes
 * Kotlin pures; Spring injecte ici les adaptateurs (dépôts, fabriques, services) qui réalisent leurs ports.
 */
/** Marqueur : la clé de chiffrement est configurée. */
object DataProtection

@Configuration
class ApplicationConfig {

    @Bean
    fun clock(@Value("\${carhms.time-zone:America/Toronto}") zone: String): AdjustableClock =
        AdjustableClock(Clock.system(ZoneId.of(zone)))

    /** Configure la clé de chiffrement des renseignements personnels avant tout accès à la base. */
    @Bean
    fun dataProtection(@Value("\${carhms.data-key}") key: String): DataProtection {
        EncryptedStringConverter.configure(key)
        return DataProtection
    }

    // ---------- Façades du domaine ----------

    @Bean
    fun trailsFacade(trails: TrailRepository) = TrailsFacade(trails)

    @Bean
    fun hikersFacade(
        hikers: HikerRepository, codes: InvitationCodeRepository, factory: HikerFactory,
        events: DomainEventEmitter, clock: AdjustableClock,
    ) = HikersFacade(hikers, codes, factory, events, clock)

    @Bean
    fun identityFacade(accounts: AccountRepository, factory: AccountFactory, events: DomainEventEmitter, clock: AdjustableClock) =
        IdentityFacade(accounts, factory, events, clock)

    @Bean
    fun hikingFacade(hikes: HikeRepository, factory: HikeFactory, events: DomainEventEmitter, clock: AdjustableClock) =
        HikingFacade(hikes, factory, events, clock)

    @Bean
    fun registrationFacade(
        rosters: HikeRosterRepository, factory: HikeRosterFactory, events: DomainEventEmitter, clock: AdjustableClock,
    ) = RegistrationFacade(rosters, factory, events, clock)

    @Bean
    fun reportingFacade(hikes: HikeRepository, rosters: HikeRosterRepository) = ReportingFacade(hikes, rosters)

    // ---------- Cas d’utilisation (livrables 1 et 2) ----------

    @Bean
    fun browseHikes(session: Session, hiking: HikingFacade, trails: TrailsFacade, hikers: HikersFacade, registration: RegistrationFacade): BrowseHikes =
        BrowseHikesImpl(session, hiking, trails, hikers, registration)

    @Bean
    fun registerHiker(hikers: HikersFacade, identity: IdentityFacade, hasher: PasswordHasher, clock: AdjustableClock): RegisterHiker =
        RegisterHikerImpl(hikers, identity, hasher, clock)

    @Bean
    fun signUpForHike(session: Session, hikers: HikersFacade, hiking: HikingFacade, registration: RegistrationFacade, email: EmailService): SignUpForHike =
        SignUpForHikeImpl(session, hikers, hiking, registration, email)

    @Bean
    fun cancelSignUp(session: Session, hiking: HikingFacade, registration: RegistrationFacade, hikers: HikersFacade, email: EmailService): CancelSignUp =
        CancelSignUpImpl(session, hiking, registration, hikers, email)

    @Bean
    fun updateHiker(session: Session, hikers: HikersFacade, clock: AdjustableClock): UpdateHiker =
        UpdateHikerImpl(session, hikers, clock)

    @Bean
    fun closeHike(hiking: HikingFacade): CloseHike = CloseHikeImpl(hiking)

    @Bean
    fun sendHikeReminder(
        hiking: HikingFacade, trails: TrailsFacade, registration: RegistrationFacade, hikers: HikersFacade,
        weather: WeatherService, email: EmailService,
    ): SendHikeReminder = SendHikeReminderImpl(hiking, trails, registration, hikers, weather, email)

    @Bean
    fun createHike(session: Session, hikers: HikersFacade, trails: TrailsFacade, hiking: HikingFacade, registration: RegistrationFacade): CreateHike =
        CreateHikeImpl(session, hikers, trails, hiking, registration)

    @Bean
    fun cancelHike(session: Session, hiking: HikingFacade, registration: RegistrationFacade, hikers: HikersFacade, email: EmailService): CancelHike =
        CancelHikeImpl(session, hiking, registration, hikers, email)

    // ---------- Commandes et consultations ajoutées au livrable 3 ----------

    @Bean
    fun generateTrailUsageReport(session: Session, trails: TrailsFacade, reporting: ReportingFacade): GenerateTrailUsageReport =
        GenerateTrailUsageReportImpl(session, trails, reporting)

    @Bean
    fun listTrails(trails: TrailsFacade): ListTrails = ListTrailsImpl(trails)

    @Bean
    fun viewHikers(
        session: Session, hikers: HikersFacade, hiking: HikingFacade, trails: TrailsFacade,
        registration: RegistrationFacade, clock: AdjustableClock,
    ): ViewHikers = ViewHikersImpl(session, hikers, hiking, trails, registration, clock)

    @Bean
    fun manageHikes(
        session: Session, hiking: HikingFacade, trails: TrailsFacade, hikers: HikersFacade,
        registration: RegistrationFacade, identity: IdentityFacade,
    ): ManageHikes = ManageHikesImpl(session, hiking, trails, hikers, registration, identity)

    @Bean
    fun runScheduledTasks(hiking: HikingFacade, closeHike: CloseHike, sendHikeReminder: SendHikeReminder): RunScheduledTasks =
        RunScheduledTasksImpl(hiking, closeHike, sendHikeReminder)
}
