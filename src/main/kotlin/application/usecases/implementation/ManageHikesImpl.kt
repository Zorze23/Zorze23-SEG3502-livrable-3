package application.usecases.implementation

import application.dtos.results.ManagedHike
import application.services.Session
import application.usecases.ManageHikes
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.identity.IdentityFacade
import domain.registration.RegistrationFacade
import domain.shared.DomainException
import domain.trails.TrailsFacade

class ManageHikesImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val trails: TrailsFacade,
    private val hikers: HikersFacade,
    private val registration: RegistrationFacade,
    private val identity: IdentityFacade,
) : ManageHikes {

    override fun managedHikes(): List<ManagedHike> {
        val user = session.requireUser()
        val organizerId = if (user.isAdministrator) null else user.requireHiker()
        if (organizerId != null && !hikers.hiker(organizerId).isOrganizer) {
            throw DomainException("Réservé aux organisateurs et aux administrateurs")
        }
        return hiking.allHikes()
            .filter { organizerId == null || it.organizerId == organizerId }
            .map { hike ->
                val roster = registration.findRoster(hike.id)
                ManagedHike(
                    id = hike.id.value,
                    title = hike.details.title,
                    trailName = trails.trail(hike.trailId).name,
                    organizerName = hikers.hiker(hike.organizerId).profile.name,
                    startsAt = hike.details.startsAt,
                    registrationDeadline = hike.details.registrationDeadline,
                    status = hike.status.name,
                    capacity = hike.details.capacity,
                    confirmedCount = roster?.confirmed()?.size ?: 0,
                    waitlistCount = roster?.waitlist()?.size ?: 0,
                    cancellationReason = hike.cancellation?.reason,
                    statusHistory = hike.statusSteps(identity),
                )
            }
    }
}
