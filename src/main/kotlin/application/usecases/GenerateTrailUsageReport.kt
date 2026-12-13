package application.usecases

import application.dtos.queries.GenerateTrailUsageReportQuery
import application.dtos.results.TrailUsageReportResult

/** Réservé aux administrateurs. */
interface GenerateTrailUsageReport {
    fun generateTrailUsageReport(query: GenerateTrailUsageReportQuery): TrailUsageReportResult
}
