package stubs

import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.HikerRepository
import domain.hikers.InvitationCode
import domain.hikers.InvitationCodeRepository
import domain.hiking.Hike
import domain.hiking.HikeId
import domain.hiking.HikeRepository
import domain.identity.Account
import domain.identity.AccountId
import domain.identity.AccountRepository
import domain.registration.HikeRoster
import domain.registration.HikeRosterRepository
import domain.registration.RegistrationId
import domain.trails.Trail
import domain.trails.TrailId
import domain.trails.TrailRepository

class InMemoryTrailRepository : TrailRepository {
    private val trails = linkedMapOf<TrailId, Trail>()
    fun save(trail: Trail) { trails[trail.id] = trail }
    override fun findById(id: TrailId) = trails[id]
    override fun findAll() = trails.values.toList()
}

class InMemoryHikerRepository : HikerRepository {
    private val hikers = linkedMapOf<HikerId, Hiker>()
    override fun save(hiker: Hiker) { hikers[hiker.id] = hiker }
    override fun findById(id: HikerId) = hikers[id]
    override fun findAll() = hikers.values.toList()
}

class InMemoryInvitationCodeRepository : InvitationCodeRepository {
    private val codes = linkedMapOf<String, InvitationCode>()
    override fun save(invitationCode: InvitationCode) { codes[invitationCode.code] = invitationCode }
    override fun findByCode(code: String) = codes[code]
}

class InMemoryAccountRepository : AccountRepository {
    private val accounts = linkedMapOf<AccountId, Account>()
    override fun save(account: Account) { accounts[account.id] = account }
    override fun findById(id: AccountId) = accounts[id]
    override fun findByEmail(email: String) = accounts.values.find { it.email == email }
    fun findAll() = accounts.values.toList()
}

class InMemoryHikeRepository : HikeRepository {
    private val hikes = linkedMapOf<HikeId, Hike>()
    override fun save(hike: Hike) { hikes[hike.id] = hike }
    override fun findById(id: HikeId) = hikes[id]
    override fun findAll() = hikes.values.toList()
}

class InMemoryHikeRosterRepository : HikeRosterRepository {
    private val rosters = linkedMapOf<HikeId, HikeRoster>()
    override fun save(roster: HikeRoster) { rosters[roster.hikeId] = roster }
    override fun findByHikeId(hikeId: HikeId) = rosters[hikeId]
    override fun findByRegistrationId(registrationId: RegistrationId) =
        rosters.values.find { roster -> roster.registration(registrationId) != null }
    fun findAll() = rosters.values.toList()
}
