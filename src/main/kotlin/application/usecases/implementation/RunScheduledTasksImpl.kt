package application.usecases.implementation

import application.dtos.queries.CloseHikeQuery
import application.dtos.queries.SendHikeReminderQuery
import application.dtos.results.ScheduledTasksReport
import application.usecases.CloseHike
import application.usecases.RunScheduledTasks
import application.usecases.SendHikeReminder
import domain.hiking.HikingFacade

/** Les échéances sont calculées par le domaine; chaque randonnée échue passe par le cas d’utilisation correspondant. */
class RunScheduledTasksImpl(
    private val hiking: HikingFacade,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
) : RunScheduledTasks {

    override fun runScheduledTasks(): ScheduledTasksReport {
        val closed = hiking.dueForClosing().map { hike ->
            closeHike.closeHike(CloseHikeQuery(hike.id.value))
            hike.id.value
        }
        val reminded = hiking.dueForReminder().map { hike ->
            sendHikeReminder.sendHikeReminder(SendHikeReminderQuery(hike.id.value))
            hike.id.value
        }
        return ScheduledTasksReport(closed, reminded)
    }
}
