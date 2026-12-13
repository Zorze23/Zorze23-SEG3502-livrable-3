package domain.hikers

interface HikerFactory {
    fun create(email: String, profile: HikerProfile, waiver: Waiver): Hiker
}

interface HikerRepository {
    fun save(hiker: Hiker)
    fun findById(id: HikerId): Hiker?
    fun findAll(): List<Hiker>
}

interface InvitationCodeRepository {
    fun save(invitationCode: InvitationCode)
    fun findByCode(code: String): InvitationCode?
}
