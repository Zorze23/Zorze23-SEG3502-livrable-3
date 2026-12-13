package infrastructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface TrailJpaRepository : JpaRepository<TrailEntity, String>

interface HikerJpaRepository : JpaRepository<HikerEntity, UUID>

interface InvitationCodeJpaRepository : JpaRepository<InvitationCodeEntity, String>

interface AccountJpaRepository : JpaRepository<AccountEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): AccountEntity?
}

interface HikeJpaRepository : JpaRepository<HikeEntity, UUID>

interface HikeRosterJpaRepository : JpaRepository<HikeRosterEntity, UUID> {
    @Query("select r from HikeRosterEntity r join r.registrations g where g.id = :registrationId")
    fun findByRegistrationId(@Param("registrationId") registrationId: UUID): HikeRosterEntity?
}
