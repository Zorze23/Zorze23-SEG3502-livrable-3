package application.usecases

import application.dtos.results.ScheduledTasksReport

/**
 * Exécuté par le planificateur de l’infrastructure : ferme les randonnées dont la date limite est atteinte
 * (Fermer une randonnée) et envoie les rappels des randonnées qui commencent dans 24 heures (Envoyer un rappel).
 */
interface RunScheduledTasks {
    fun runScheduledTasks(): ScheduledTasksReport
}
