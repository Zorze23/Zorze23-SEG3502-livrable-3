package application.usecases

import application.dtos.results.HikerDetails
import application.dtos.results.RegistrationSummary

/** Consultations qui alimentent les formulaires de Mettre à jour un randonneur et Annuler une inscription. */
interface ViewHikers {
    // Randonneur connecté.
    fun myProfile(): HikerDetails
    // Randonneur connecté : inscriptions confirmées ou en attente.
    fun myRegistrations(): List<RegistrationSummary>
    // Administrateur seulement.
    fun listHikers(): List<HikerDetails>
}
