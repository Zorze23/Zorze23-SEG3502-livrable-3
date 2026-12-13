package application.usecases.implementation

import application.dtos.results.HikerDetails
import application.dtos.results.RegistrationSummary
import application.services.Session
import application.usecases.ViewHikers
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.trails.TrailsFacade
import java.time.Clock
import java.time.OffsetDateTime

class ViewHikersImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val hiking: HikingFacade,
    private val trails: TrailsFacade,
    private val registration: RegistrationFacade,
    private val clock: Clock,
) : ViewHikers {

    override fun myProfile(): HikerDetails = hikers.hiker(session.requireUser().requireHiker()).toDetails()

    override fun myRegistrations(): List<RegistrationSummary> {
        val hikerId = session.requireUser().requireHiker()
        val now = OffsetDateTime.now(clock)
        return hiking.allHikes().mapNotNull { hike ->
            val roster = registration.findRoster(hike.id) ?: return@mapNotNull null
            val active = roster.activeRegistrationOf(hikerId) ?: return@mapNotNull null
            RegistrationSummary(
                registrationId = active.id.value,
                hikeId = hike.id.value,
                hikeTitle = hike.details.title,
                trailName = trails.trail(hike.trailId).name,
                startsAt = hike.details.startsAt,
                registrationDeadline = hike.details.registrationDeadline,
                status = active.status.name,
                waitlistPosition = roster.waitlistPosition(active.id),
                cancellable = hike.isRegistrationOpen(now),
            )
        }
    }

    override fun listHikers(): List<HikerDetails> {
        session.requireAdministrator()
        return hikers.allHikers().map { it.toDetails() }
    }
}
