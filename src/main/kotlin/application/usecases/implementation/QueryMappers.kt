package application.usecases.implementation

import application.dtos.queries.MembershipStatus as MembershipStatusDto
import application.dtos.queries.SkillLevel as SkillLevelDto
import application.dtos.queries.HikerProfile as HikerProfileDto
import application.dtos.results.HikerDetails
import application.dtos.results.StatusStep
import application.dtos.results.TrailSummary
import domain.hikers.Hiker
import domain.hiking.Hike
import domain.identity.AccountId
import domain.identity.IdentityFacade
import domain.shared.Actor
import domain.shared.DomainException
import domain.trails.Trail

internal fun Hiker.toDetails() = HikerDetails(
    id = id.value,
    email = email,
    profile = HikerProfileDto(
        name = profile.name,
        phone = profile.phone,
        address = profile.address,
        birthDate = profile.birthDate,
        emergencyContactName = profile.emergencyContact.name,
        emergencyContactPhone = profile.emergencyContact.phone,
        skillLevel = SkillLevelDto.valueOf(profile.skillLevel.name),
    ),
    membershipStatus = MembershipStatusDto.valueOf(membershipStatus.name),
    organizer = isOrganizer,
    certificateNumber = certification?.certificateNumber,
    certificationIssuedOn = certification?.issuedOn,
    certificationExpiresOn = certification?.expiresOn,
    organizerLevel = certification?.organizerLevel?.toDto(),
)

internal fun Trail.toSummary() = TrailSummary(
    id = id.value,
    name = name,
    sector = sector,
    difficulty = difficulty.toDto(),
    season = season.name,
    departurePoint = departurePoint.name,
    latitude = departurePoint.latitude,
    longitude = departurePoint.longitude,
)

/** Historique du cycle de vie avec l’auteur de chaque étape. */
internal fun Hike.statusSteps(identity: IdentityFacade): List<StatusStep> = statusHistory.map { change ->
    val by = when (val actor = change.by) {
        is Actor.System -> "Système"
        is Actor.User -> try {
            identity.account(AccountId(actor.accountId)).email
        } catch (unknown: DomainException) {
            actor.accountId.toString()
        }
    }
    StatusStep(change.status.name, by, change.at)
}
