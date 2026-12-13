package application.usecases.implementation

import application.dtos.queries.GenerateTrailUsageReportQuery
import application.dtos.results.TrailUsageReportResult
import application.services.Session
import application.usecases.GenerateTrailUsageReport
import domain.reporting.ReportPeriod
import domain.reporting.ReportingFacade
import domain.trails.TrailId
import domain.trails.TrailsFacade

class GenerateTrailUsageReportImpl(
    private val session: Session,
    private val trails: TrailsFacade,
    private val reporting: ReportingFacade,
) : GenerateTrailUsageReport {

    override fun generateTrailUsageReport(query: GenerateTrailUsageReportQuery): TrailUsageReportResult {
        session.requireAdministrator()
        val trail = trails.trail(TrailId(query.trailId))
        val report = reporting.trailUsage(trail.id, ReportPeriod(query.from, query.to))
        return TrailUsageReportResult(
            trailId = trail.id.value,
            trailName = trail.name,
            from = report.period.from,
            to = report.period.to,
            hikeCount = report.hikeCount,
            participantCount = report.participantCount,
            cancelledHikeCount = report.cancelledHikeCount,
        )
    }
}
