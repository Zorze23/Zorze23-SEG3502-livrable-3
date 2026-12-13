package domain.trails

import domain.shared.DomainException

/** Opérations du référentiel des sentiers offertes à la couche application. */
class TrailsFacade(private val trails: TrailRepository) {

    fun trail(id: TrailId): Trail =
        trails.findById(id) ?: throw DomainException("Sentier CCN inconnu : ${id.value}")

    /** Sentiers du catalogue de la CCN sur lesquels la randonnée est permise, triés par nom. */
    fun hikingTrails(): List<Trail> = trails.findAll().filter { it.hikingAllowed }.sortedBy { it.name }
}
