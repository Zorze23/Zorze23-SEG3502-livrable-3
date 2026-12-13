package infrastructure.scheduling

import application.usecases.RunScheduledTasks
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

/**
 * Planificateur : déclenche Fermer une randonnée (date limite atteinte) et Envoyer un rappel de randonnée
 * (24 heures avant le début). La fréquence est réglée par carhms.scheduler.delay-ms (une minute par défaut).
 */
@Component
class HikeScheduler(private val runScheduledTasks: RunScheduledTasks) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(initialDelayString = "\${carhms.scheduler.initial-delay-ms:30000}", fixedDelayString = "\${carhms.scheduler.delay-ms:60000}")
    @Transactional
    fun run() {
        val report = runScheduledTasks.runScheduledTasks()
        if (report.closedHikes.isNotEmpty() || report.remindedHikes.isNotEmpty()) {
            log.info("Planificateur : {} randonnée(s) fermée(s), rappels pour {} randonnée(s)", report.closedHikes.size, report.remindedHikes.size)
        }
    }
}
