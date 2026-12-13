package application.usecases

import application.dtos.results.ManagedHike

/** Randonnées de l’organisateur connecté, ou toutes les randonnées pour un administrateur. */
interface ManageHikes {
    fun managedHikes(): List<ManagedHike>
}
