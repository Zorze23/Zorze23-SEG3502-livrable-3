package infrastructure.config

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Horloge injectée dans le domaine. En mode démonstration (carhms.demo.enabled), un administrateur peut
 * l’avancer pour déclencher Fermer une randonnée et Envoyer un rappel sans attendre les vraies échéances.
 */
class AdjustableClock(private val base: Clock) : Clock() {

    @Volatile
    var offset: Duration = Duration.ZERO
        private set

    fun advance(by: Duration) {
        offset = offset.plus(by)
    }

    fun reset() {
        offset = Duration.ZERO
    }

    override fun getZone(): ZoneId = base.zone

    override fun withZone(zone: ZoneId): Clock = AdjustableClock(base.withZone(zone)).also { it.offset = offset }

    override fun instant(): Instant = base.instant().plus(offset)
}
