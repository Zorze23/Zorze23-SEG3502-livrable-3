package application.usecases.implementation

import application.dtos.results.TrailSummary
import application.usecases.ListTrails
import domain.trails.TrailsFacade

class ListTrailsImpl(private val trails: TrailsFacade) : ListTrails {

    override fun listTrails(): List<TrailSummary> = trails.hikingTrails().map { it.toSummary() }
}
