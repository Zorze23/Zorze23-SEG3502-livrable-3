package infrastructure.web

import domain.shared.DomainException
import org.slf4j.LoggerFactory
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

data class ApiError(val status: Int, val message: String)

/** Traduit les refus du domaine et les erreurs techniques en réponses HTTP avec un message en français. */
@RestControllerAdvice
class ApiExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(DomainException::class)
    fun domain(e: DomainException): ResponseEntity<ApiError> {
        val message = e.message ?: "Commande refusée"
        val status = when {
            message.startsWith("Connexion requise") -> HttpStatus.UNAUTHORIZED
            message.startsWith("Réservé") || message.startsWith("Seul") -> HttpStatus.FORBIDDEN
            message.contains("inconnu") -> HttpStatus.NOT_FOUND
            else -> HttpStatus.UNPROCESSABLE_ENTITY
        }
        return error(status, message)
    }

    @ExceptionHandler(AuthenticationException::class)
    fun authentication(e: AuthenticationException) = error(HttpStatus.UNAUTHORIZED, "Courriel ou mot de passe invalide")

    @ExceptionHandler(AccessDeniedException::class)
    fun denied(e: AccessDeniedException) = error(HttpStatus.FORBIDDEN, "Accès refusé")

    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun conflict(e: OptimisticLockingFailureException) =
        error(HttpStatus.CONFLICT, "La randonnée vient d’être modifiée par un autre membre; veuillez réessayer")

    @ExceptionHandler(
        IllegalArgumentException::class, IllegalStateException::class, HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class, MissingServletRequestParameterException::class,
    )
    fun badRequest(e: Exception): ResponseEntity<ApiError> {
        log.debug("Requête invalide", e)
        val message = when (e) {
            is HttpMessageNotReadableException -> "Données invalides ou incomplètes"
            is MethodArgumentTypeMismatchException -> "Paramètre invalide : ${e.name}"
            else -> e.message ?: "Requête invalide"
        }
        return error(HttpStatus.BAD_REQUEST, message)
    }

    private fun error(status: HttpStatus, message: String) = ResponseEntity.status(status).body(ApiError(status.value(), message))
}
