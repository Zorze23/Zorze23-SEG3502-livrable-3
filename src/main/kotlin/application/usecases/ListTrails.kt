package application.usecases

import application.dtos.results.TrailSummary

/** Sentiers de la CCN où la randonnée est permise (formulaire Créer une randonnée, rapport). */
interface ListTrails {
    fun listTrails(): List<TrailSummary>
}
