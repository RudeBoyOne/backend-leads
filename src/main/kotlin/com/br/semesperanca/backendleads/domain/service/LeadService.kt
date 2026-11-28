package com.br.semesperanca.backendleads.domain.service

import com.br.semesperanca.backendleads.application.mapper.LeadMapper
import com.br.semesperanca.backendleads.application.model.LeadDTO
import com.br.semesperanca.backendleads.application.model.LeadReceivedNotificationDTO
import com.br.semesperanca.backendleads.application.model.request.CreateLeadRequest
import com.br.semesperanca.backendleads.application.model.request.UpdateLeadRequest
import com.br.semesperanca.backendleads.configuration.MailProperties
import com.br.semesperanca.backendleads.configuration.exception.NotFoundException
import com.br.semesperanca.backendleads.domain.model.Lead
import com.br.semesperanca.backendleads.domain.repository.LeadRepository
import com.br.semesperanca.backendleads.domain.repository.RealEstateAgencyRepository
import com.br.semesperanca.backendleads.domain.repository.user.RealEstateAgentRepository
import com.br.semesperanca.backendleads.domain.security.PrincipalResolver
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class LeadService(
    private val leadRepository: LeadRepository,
    private val emailService: EmailService,
    private val mailProperties: MailProperties,
    private val insightClient: InsightClient,
    private val realEstateAgentRepository: RealEstateAgentRepository,
    private val realEstateAgencyRepository: RealEstateAgencyRepository,
    private val leadMapper: LeadMapper,
) {
    @PreAuthorize("hasRole('FULL_ADMIN') or hasRole('ADMIN') or hasRole('MANAGER') or hasRole('REAL_ESTATE_AGENT')")
    @Transactional
    fun create(request: CreateLeadRequest): LeadDTO {
        val principal = PrincipalResolver.currentOrNull()
        val isAgent = principal?.isAgent == true
        val agentId = principal?.takeIf { it.isAgent }?.id ?: request.realEstateAgentId
        val agent =
            agentId?.let { id ->
                realEstateAgentRepository.findById(id).orElseThrow { NotFoundException("Corretor não encontrado") }
            }
        val agencyId =
            if (isAgent) {
                agent?.realEstateAgencyId ?: throw IllegalArgumentException("Imobiliária não encontrada")
            } else {
                request.realEstateAgencyId ?: agent?.realEstateAgencyId
                    ?: throw IllegalArgumentException("Imobiliária não encontrada")
            }
        val agency =
            realEstateAgencyRepository
                .findById(agencyId)
                .orElseThrow { NotFoundException("Imobiliária não encontrada") }

        val lead = leadMapper.toEntity(request, agency, agent)

        return leadMapper.toResponse(leadRepository.save(lead))
    }

    fun receiveLead(receivedNotificationDTO: LeadReceivedNotificationDTO) {
        emailService.sendLeadReceived(receivedNotificationDTO, mailProperties.notifyTo ?: "")
        insightClient.createInsight(findByOriginLeadId(receivedNotificationDTO.originLeadId))
    }

    private fun findByOriginLeadId(originLeadId: String): Lead {
        val spec = Specification<Lead> { root, _, cb -> cb.equal(root.get<Any>("originLeadId"), originLeadId) }
        return leadRepository.findOne(spec).orElseThrow { NotFoundException("Lead não encontrado") }
    }

    fun findLeads(
        status: String?,
        corretorId: Long?,
        origin: String?,
        search: String?,
        pageable: Pageable,
    ): Page<Lead> {
        var spec: Specification<Lead> = Specification.unrestricted()

        if (status != null) {
            spec = spec.and { root, _, cb -> cb.equal(root.get<Any>("status"), status) }
        }
        if (corretorId != null) {
            spec = spec.and { root, _, cb -> cb.equal(root.get<Any>("clientListingId"), corretorId.toString()) }
        }
        if (origin != null) {
            spec = spec.and { root, _, cb -> cb.equal(root.get<Any>("leadOrigin"), origin) }
        }
        if (search != null) {
            val pattern = "%" + search.lowercase() + "%"
            spec =
                spec.and { root, _, cb ->
                    cb.or(
                        cb.like(cb.lower(root.get<String>("name")), pattern),
                        cb.like(cb.lower(root.get<String>("email")), pattern),
                    )
                }
        }

        return leadRepository.findAll(spec, pageable)
    }

    fun getById(id: UUID): LeadDTO {
        if (id == null) {
            throw IllegalArgumentException("the id cant be none.")
        }

        return leadMapper.toResponse(
            leadRepository
                .findById(id)
                .orElseThrow { NotFoundException("Lead não encontrado") },
        )
    }

    @PreAuthorize("hasRole('FULL_ADMIN') or hasRole('REAL_ESTATE_AGENT')")
    @Transactional
    fun delete(id: UUID) {
        val lead =
            leadRepository
                .findById(id)
                .orElseThrow { NotFoundException("Lead não encontrado") }
        leadRepository.delete(lead)
    }

    @PreAuthorize("hasRole('FULL_ADMIN') or hasRole('ADMIN') or hasRole('MANAGER') or hasRole('REAL_ESTATE_AGENT')")
    @Transactional
    fun update(
        id: UUID,
        request: UpdateLeadRequest,
    ): LeadDTO {
        val lead = leadRepository.findById(id).orElseThrow { NotFoundException("Lead não encontrado") }

        request.name?.let { lead.name = it }

        request.email?.let { lead.email = it }

        request.phoneNumber?.let { lead.phoneNumber = it.toLongOrNull() ?: lead.phoneNumber }

        request.message?.let { lead.message = it }
        request.temperature?.let { lead.temperature = it }
        request.transactionType?.let { lead.transactionType = it }
        request.source?.let { lead.source = it }
        request.status?.let { lead.status = it }
        request.realEstateAgentId?.let { agentId ->
            lead.realEstateAgent = realEstateAgentRepository.findById(agentId).orElse(null)
        }
        request.funnelStageId?.let { lead.funnelStageId = it }
        lead.updatedAt = Instant.now()

        return leadMapper.toResponse(leadRepository.save(lead))
    }
}
