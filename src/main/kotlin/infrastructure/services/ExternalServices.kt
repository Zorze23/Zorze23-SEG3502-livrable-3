package infrastructure.services

import application.services.EmailMessage
import application.services.EmailService
import application.services.Precipitation
import application.services.WeatherService
import com.fasterxml.jackson.databind.JsonNode
import domain.shared.DomainEvent
import domain.shared.DomainEventEmitter
import domain.trails.DeparturePoint
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.time.LocalDate

/** Signale que le service météo n’a pas répondu; le cas Envoyer un rappel envoie alors le rappel sans avertissement. */
class WeatherUnavailableException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * Adaptateur du port WeatherService : prévisions quotidiennes d’Open-Meteo (gratuit, sans clé).
 * L’URL de base est configurable (carhms.weather.base-url) pour simuler une panne avec une adresse invalide.
 */
@Component
class OpenMeteoWeatherService(
    @Value("\${carhms.weather.base-url}") private val baseUrl: String,
    @Value("\${carhms.weather.timeout-ms:3000}") timeoutMs: Int,
) : WeatherService {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = RestClient.builder()
        .baseUrl(baseUrl)
        .requestFactory(SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(timeoutMs)
            setReadTimeout(timeoutMs)
        })
        .build()

    override fun precipitationForecast(location: DeparturePoint, date: LocalDate): Precipitation {
        val response: JsonNode? = try {
            client.get()
                .uri { builder ->
                    builder.path("/v1/forecast")
                        .queryParam("latitude", location.latitude)
                        .queryParam("longitude", location.longitude)
                        .queryParam("daily", "rain_sum,snowfall_sum,precipitation_sum")
                        .queryParam("timezone", "America/Toronto")
                        .queryParam("start_date", date)
                        .queryParam("end_date", date)
                        .build()
                }
                .retrieve()
                .body(JsonNode::class.java)
        } catch (failure: Exception) {
            log.warn("Service météo indisponible ({}) : {}", baseUrl, failure.message)
            throw WeatherUnavailableException("Service météo indisponible", failure)
        }
        val daily: JsonNode = response?.get("daily")
            ?: throw WeatherUnavailableException("Réponse météo sans prévisions quotidiennes")

        fun first(field: String): Double = daily.get(field)?.get(0)?.takeUnless { it.isNull }?.asDouble() ?: 0.0
        return when {
            first("snowfall_sum") > 0.0 -> Precipitation.SNOW
            first("rain_sum") > 0.0 || first("precipitation_sum") > 0.0 -> Precipitation.RAIN
            else -> Precipitation.NONE
        }
    }
}

/**
 * Adaptateur du port EmailService : SMTP (Mailpit dans Docker Compose).
 * Un serveur de courriel indisponible ne bloque pas le cas d’utilisation : l’échec est journalisé.
 */
@Component
class SmtpEmailService(
    private val mailSender: JavaMailSender,
    @Value("\${carhms.mail.from}") private val from: String,
) : EmailService {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(message: EmailMessage) {
        try {
            mailSender.send(SimpleMailMessage().apply {
                setFrom(from)
                setTo(message.to)
                subject = "[CAR-HMS] ${message.subject}"
                text = message.body
            })
            log.info("Courriel envoyé à {} : {}", message.to, message.subject)
        } catch (failure: MailException) {
            log.warn("Service de courriel indisponible, message non envoyé à {} : {}", message.to, failure.message)
        }
    }
}

/** Publie les événements de domaine comme événements Spring et les journalise (traçabilité). */
@Component
class SpringDomainEventEmitter(private val publisher: ApplicationEventPublisher) : DomainEventEmitter {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun emit(event: DomainEvent) {
        log.info("Événement de domaine : {}", event)
        publisher.publishEvent(event)
    }
}
