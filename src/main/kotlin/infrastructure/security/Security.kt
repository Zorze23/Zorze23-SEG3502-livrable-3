package infrastructure.security

import application.services.CurrentUser
import application.services.PasswordHasher
import application.services.Session
import domain.hikers.HikerId
import domain.identity.AccountId
import domain.identity.AccountRepository
import domain.identity.PasswordHash
import domain.identity.Role
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.stereotype.Component
import java.util.UUID

/** Utilisateur authentifié conservé dans la session HTTP. */
class AccountPrincipal(
    val accountId: UUID,
    val hikerId: UUID?,
    val roles: Set<Role>,
    private val email: String,
    private val passwordHash: String,
) : UserDetails {
    override fun getAuthorities(): Collection<GrantedAuthority> = roles.map { SimpleGrantedAuthority("ROLE_${it.name}") }
    override fun getPassword(): String = passwordHash
    override fun getUsername(): String = email
    override fun isAccountNonExpired(): Boolean = true
    override fun isAccountNonLocked(): Boolean = true
    override fun isCredentialsNonExpired(): Boolean = true
    override fun isEnabled(): Boolean = true
}

/** Charge le compte par courriel pour l’authentification (cas Se connecter). */
@Component
class AccountUserDetailsService(private val accounts: AccountRepository) : UserDetailsService {
    override fun loadUserByUsername(username: String): UserDetails {
        val account = accounts.findByEmail(username) ?: throw UsernameNotFoundException("Compte inconnu")
        return AccountPrincipal(account.id.value, account.hikerId?.value, account.roles, account.email, account.passwordHash.value)
    }
}

/** Adaptateur du port PasswordHasher : BCrypt avec sel aléatoire. */
@Component
class BCryptPasswordHasher(private val encoder: PasswordEncoder) : PasswordHasher {
    override fun hash(rawPassword: String): PasswordHash {
        require(rawPassword.length >= MIN_LENGTH) { "Le mot de passe doit compter au moins $MIN_LENGTH caractères" }
        return PasswordHash(encoder.encode(rawPassword))
    }

    companion object {
        const val MIN_LENGTH = 8
    }
}

/** Adaptateur du port Session : l’utilisateur courant vient du contexte de Spring Security. */
@Component
class SpringSecuritySession : Session {
    override fun currentUser(): CurrentUser? {
        val principal = SecurityContextHolder.getContext().authentication?.principal as? AccountPrincipal ?: return null
        return CurrentUser(AccountId(principal.accountId), principal.hikerId?.let(::HikerId), principal.roles)
    }
}

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    @Bean
    fun authenticationManager(users: AccountUserDetailsService, encoder: PasswordEncoder): AuthenticationManager {
        val provider = DaoAuthenticationProvider(users)
        provider.setPasswordEncoder(encoder)
        return ProviderManager(provider)
    }

    /**
     * Seule la consultation des randonnées ouvertes (et l’enregistrement avec un code d’invitation) est publique.
     * La session est un témoin HttpOnly SameSite=Strict servi par la même origine que le frontend (mandataire nginx),
     * ce qui bloque les requêtes intersites; la protection CSRF par jeton est donc désactivée pour l’API JSON.
     */
    @Bean
    fun securityFilterChain(http: HttpSecurity, contextRepository: SecurityContextRepository): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .securityContext { it.securityContextRepository(contextRepository) }
            .authorizeHttpRequests {
                it.requestMatchers(HttpMethod.GET, "/api/hikes").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/hikers/register").permitAll()
                    .requestMatchers("/api/auth/login", "/api/auth/me", "/api/auth/logout").permitAll()
                    .requestMatchers("/actuator/health").permitAll()
                    .requestMatchers("/api/admin/**").hasRole(Role.ADMINISTRATOR.name)
                    .requestMatchers("/api/me/**", "/api/registrations/**").hasRole(Role.HIKER.name)
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/registrations").hasRole(Role.HIKER.name)
                    .anyRequest().authenticated()
            }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .logout {
                it.logoutUrl("/api/auth/logout")
                    .invalidateHttpSession(true)
                    .clearAuthentication(true)
                    .deleteCookies("JSESSIONID")
                    .logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.OK))
            }
        return http.build()
    }
}
