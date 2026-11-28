package com.br.semesperanca.backendleads.application.mapper

import com.br.semesperanca.backendleads.application.model.LeadDTO
import com.br.semesperanca.backendleads.application.model.request.CreateLeadRequest
import com.br.semesperanca.backendleads.domain.model.Lead
import com.br.semesperanca.backendleads.domain.model.RealEstateAgency
import com.br.semesperanca.backendleads.domain.model.user.RealEstateAgent
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class LeadMapper {
    fun toEntity(
        request: CreateLeadRequest,
        agency: RealEstateAgency,
        agent: RealEstateAgent?,
    ): Lead =
        Lead(
            realEstateAgencyId = agency.id,
            realEstateAgent = agent,
            portalId = request.portalId,
            funnelStageId = request.funnelStageId,
            originLeadId = request.originLeadId,
            originListingId = request.originListingId,
            leadOrigin = request.leadOrigin,
            clientListingId = request.clientListingId,
            name = request.name,
            email = request.email,
            phoneNumber = request.phoneNumber,
            message = request.message,
            temperature = request.temperature,
            transactionType = request.transactionType,
            source = request.source,
            status = request.status ?: "new",
            active = true,
            timestamp = Instant.now(),
        )

    fun toEntity(dto: LeadDTO): Lead =
        Lead(
            leadOrigin = dto.leadOrigin,
            timestamp = if (dto.timestamp.isBlank()) null else Instant.parse(dto.timestamp),
            originLeadId = dto.originLeadId,
            originListingId = dto.originListingId,
            clientListingId = dto.clientListingId,
            name = dto.name,
            email = dto.email,
            phoneNumber = dto.phone,
            message = dto.message,
            temperature = dto.temperature,
            transactionType = dto.transactionType,
            realEstateAgencyId = dto.realEstateAgencyId,
            portalId = dto.portalId,
            funnelStageId = dto.funnelStageId,
            source = dto.source,
            status = dto.status,
            insightId = dto.insightId,
        )

    fun toResponse(lead: Lead): LeadDTO =
        LeadDTO(
            id = lead.id,
            leadOrigin = lead.leadOrigin ?: "",
            timestamp = lead.timestamp?.toString() ?: "",
            originLeadId = lead.originLeadId ?: "",
            originListingId = lead.originListingId ?: "",
            clientListingId = lead.clientListingId ?: "",
            name = lead.name ?: "",
            email = lead.email ?: "",
            phone = lead.phoneNumber ?: 0L,
            message = lead.message ?: "",
            temperature = lead.temperature ?: "",
            transactionType = lead.transactionType ?: "",
            realEstateAgencyId = lead.realEstateAgencyId,
            realEstateAgentId = lead.realEstateAgent?.id,
            portalId = lead.portalId,
            funnelStageId = lead.funnelStageId,
            source = lead.source,
            status = lead.status ?: "",
            insightId = lead.insightId,
            createdAt = lead.createdAt?.toString(),
            updatedAt = lead.updatedAt?.toString(),
        )
}
