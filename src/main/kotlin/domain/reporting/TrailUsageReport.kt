package domain.reporting

import domain.hiking.HikeRepository
import domain.hiking.HikeStatus
import domain.registration.HikeRosterRepository
import domain.shared.DomainException
import domain.trails.TrailId
import java.time.LocalDate

data class ReportPeriod(val from: LocalDate, val to: LocalDate)

/** Statistiques d’un sentier pour une période; calculées à la demande, jamais modifiées. */
data class TrailUsageReport(
    val trailId: TrailId,
    val period: ReportPeriod,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int,
)

/** Opérations du sous-domaine Rapports d’utilisation (cas Générer un rapport d’utilisation des sentiers). */
class ReportingFacade(
    private val hikes: HikeRepository,
    private val rosters: HikeRosterRepository,
) {
    fun trailUsage(trailId: TrailId, period: ReportPeriod): TrailUsageReport {
        if (period.to.isBefore(period.from)) throw DomainException("La date de fin doit suivre la date de début")
        val hikesInPeriod = hikes.findAll().filter {
            it.trailId == trailId && it.details.startsAt.toLocalDate() in period.from..period.to
        }
        val (cancelled, held) = hikesInPeriod.partition { it.status == HikeStatus.CANCELLED }
        val participants = held.sumOf { rosters.findByHikeId(it.id)?.confirmed()?.size ?: 0 }
        return TrailUsageReport(trailId, period, hikesInPeriod.size, participants, cancelled.size)
    }
}
