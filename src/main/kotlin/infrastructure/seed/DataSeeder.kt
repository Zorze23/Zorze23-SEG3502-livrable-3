package infrastructure.seed

import application.services.PasswordHasher
import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.HikerProfile
import domain.hikers.HikerRepository
import domain.hikers.InvitationCode
import domain.hikers.InvitationCodeRepository
import domain.hikers.MembershipStatus
import domain.hikers.OrganizerCertification
import domain.hikers.SkillLevel
import domain.hikers.Waiver
import domain.hiking.HikeDetails
import domain.hiking.HikingFacade
import domain.identity.Account
import domain.identity.AccountId
import domain.identity.AccountRepository
import domain.identity.Role
import domain.registration.RegistrationFacade
import domain.shared.Actor
import domain.shared.DomainException
import domain.trails.Difficulty
import domain.trails.TrailsFacade
import infrastructure.config.AdjustableClock
import infrastructure.persistence.AccountJpaRepository
import infrastructure.persistence.TrailEntity
import infrastructure.persistence.TrailJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Données initiales :
 * - la réplique locale du catalogue des sentiers de la CCN (ncc-trails.csv), rechargée à chaque démarrage;
 * - au premier démarrage seulement : les comptes de test, les codes d’invitation et quelques randonnées.
 */
@Component
class DataSeeder(
    private val trailJpa: TrailJpaRepository,
    private val accountJpa: AccountJpaRepository,
    private val accounts: AccountRepository,
    private val hikers: HikerRepository,
    private val codes: InvitationCodeRepository,
    private val passwordHasher: PasswordHasher,
    private val trails: TrailsFacade,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val clock: AdjustableClock,
    transactionManager: PlatformTransactionManager,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)
    private val tx = TransactionTemplate(transactionManager)

    override fun run(args: ApplicationArguments) {
        tx.executeWithoutResult { loadTrailCatalogue() }
        if (accountJpa.count() == 0L) {
            tx.executeWithoutResult { seedClub() }
        }
    }

    private fun loadTrailCatalogue() {
        val lines = ClassPathResource(TRAIL_FILE).inputStream.bufferedReader(Charsets.UTF_8).readLines()
        val header = lines.first().split(';')
        val rows = lines.drop(1).filter { it.isNotBlank() }.map { line -> header.zip(line.split(';')).toMap() }
        trailJpa.saveAll(rows.map { r ->
            TrailEntity(
                id = r.getValue("id"), name = r.getValue("name"), sector = r.getValue("sector"),
                trailType = r.getValue("trailType"), surface = r.getValue("surface"),
                difficulty = r.getValue("difficulty"), season = r.getValue("season"),
                hikingAllowed = r.getValue("hikingAllowed").toBoolean(), parking = r.getValue("parking").toBoolean(),
                departureName = r.getValue("departureName"),
                latitude = r.getValue("latitude").toDouble(), longitude = r.getValue("longitude").toDouble(),
            )
        })
        log.info("Catalogue des sentiers de la CCN : {} sentiers chargés depuis {}", rows.size, TRAIL_FILE)
    }

    private fun seedClub() {
        val today = LocalDate.now(clock)

        accounts.save(
            Account(AccountId(UUID.randomUUID()), ADMIN_EMAIL, passwordHasher.hash(ADMIN_PASSWORD), setOf(Role.ADMINISTRATOR), null),
        )

        val organizerCertification = OrganizerCertification(
            "CAIRN-CERT-001", today.minusYears(1), today.plusYears(2), Difficulty.VERY_DIFFICULT,
        )
        val organizer = member(
            ORGANIZER_EMAIL, "Ava Kami", "613-555-0101", "12 chemin du Lac, Chelsea (QC)", LocalDate.of(1978, 5, 14),
            SkillLevel.EXPERT, organizerCertification,
        )
        val organizerAccount = account(organizer, ORGANIZER_PASSWORD)
        account(
            member(HIKER_EMAIL, "Jean Tremblay", "613-555-0102", "45 rue Elgin, Ottawa (ON)", LocalDate.of(1995, 9, 2), SkillLevel.INTERMEDIATE),
            HIKER_PASSWORD,
        )
        account(
            member(HIKER2_EMAIL, "Marie Gagnon", "819-555-0103", "8 rue Laurier, Gatineau (QC)", LocalDate.of(2001, 1, 23), SkillLevel.BEGINNER),
            HIKER_PASSWORD,
        )

        INVITATION_CODES.forEach { codes.save(InvitationCode(it)) }

        seedHikes(organizer, organizerAccount, today)
        log.info("Données de démonstration créées : comptes de test, {} codes d’invitation", INVITATION_CODES.size)
    }

    private fun member(
        email: String, name: String, phone: String, address: String, birthDate: LocalDate, skill: SkillLevel,
        certification: OrganizerCertification? = null,
    ): Hiker {
        val profile = HikerProfile(name, phone, address, birthDate, EmergencyContact("Contact de $name", "613-555-0199"), skill)
        val hiker = Hiker(
            HikerId(UUID.randomUUID()), email, profile, Waiver(LocalDate.now(clock), memberAccepted = true),
            MembershipStatus.ACTIVE, certification,
        )
        hikers.save(hiker)
        return hiker
    }

    private fun account(hiker: Hiker, password: String): AccountId {
        val account = Account(AccountId(UUID.randomUUID()), hiker.email, passwordHasher.hash(password), setOf(Role.HIKER), hiker.id)
        accounts.save(account)
        return account.id
    }

    /** Randonnées passées par la façade du domaine : elles respectent les mêmes règles qu’une création par l’interface. */
    private fun seedHikes(organizer: Hiker, organizerAccount: AccountId, today: LocalDate) {
        val by = Actor.User(organizerAccount.value)
        val plans = listOf(
            Triple("Sortie découverte en raquettes", 3L, 10),
            Triple("Randonnée hivernale du samedi", 6L, 2),
            Triple("Boucle familiale au marais", 10L, 12),
        )
        plans.forEachIndexed { index, (title, inDays, capacity) ->
            val date = today.plusDays(inDays)
            val trail = trails.hikingTrails()
                .filter { it.allowsHikeOn(date) && organizer.certification!!.canLead(it.difficulty) }
                .let { candidates -> candidates.getOrNull(index % candidates.size.coerceAtLeast(1)) }
                ?: return@forEachIndexed
            val startsAt = ZonedDateTime.of(date.atTime(9, 30), clock.zone).toOffsetDateTime()
            val details = HikeDetails(
                title, "Sortie du club sur ${trail.name}. Apportez de l’eau et des vêtements chauds.",
                startsAt, Duration.ofHours(3), deadlineFor(startsAt), capacity,
            )
            try {
                val hikeId = hiking.createHike(details, trail, organizer.id, organizer.certification, by)
                registration.openRoster(hikeId, capacity)
            } catch (refused: DomainException) {
                log.warn("Randonnée de démonstration non créée ({}) : {}", title, refused.message)
            }
        }
    }

    /** Date limite : deux jours avant le début, mais toujours dans le futur. */
    private fun deadlineFor(startsAt: OffsetDateTime): OffsetDateTime {
        val now = OffsetDateTime.now(clock)
        val twoDaysBefore = startsAt.minusDays(2)
        return if (twoDaysBefore.isAfter(now)) twoDaysBefore else now.plus(Duration.between(now, startsAt).dividedBy(2))
    }

    companion object {
        const val TRAIL_FILE = "ncc-trails.csv"
        const val ADMIN_EMAIL = "admin@cairn-club.ca"
        const val ADMIN_PASSWORD = "Admin2026!"
        const val ORGANIZER_EMAIL = "organisateur@cairn-club.ca"
        const val ORGANIZER_PASSWORD = "Organisateur2026!"
        const val HIKER_EMAIL = "randonneur@cairn-club.ca"
        const val HIKER2_EMAIL = "randonneuse@cairn-club.ca"
        const val HIKER_PASSWORD = "Randonneur2026!"
        val INVITATION_CODES = (1..10).map { "CAIRN-2026-%02d".format(it) }
    }
}
