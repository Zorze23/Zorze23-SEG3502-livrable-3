package infrastructure

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

/** Point d’entrée : seule la couche infrastructure connaît Spring. */
@SpringBootApplication
@EnableScheduling
class CarHmsApplication

fun main(args: Array<String>) {
    runApplication<CarHmsApplication>(*args)
}
