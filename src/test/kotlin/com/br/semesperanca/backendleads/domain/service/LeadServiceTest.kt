package com.br.semesperanca.backendleads.domain.service

import com.br.semesperanca.backendleads.application.mapper.LeadMapper
import com.br.semesperanca.backendleads.application.model.LeadReceivedNotificationDTO
import com.br.semesperanca.backendleads.application.model.request.CreateLeadRequest
import com.br.semesperanca.backendleads.configuration.MailProperties
import com.br.semesperanca.backendleads.configuration.exception.NotFoundException
import com.br.semesperanca.backendleads.domain.model.Lead
import com.br.semesperanca.backendleads.domain.model.RealEstateAgency
import com.br.semesperanca.backendleads.domain.model.user.RealEstateAgent
import com.br.semesperanca.backendleads.domain.repository.LeadRepository
import com.br.semesperanca.backendleads.domain.repository.RealEstateAgencyRepository
import com.br.semesperanca.backendleads.domain.repository.user.RealEstateAgentRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.springframework.dao.IncorrectResultSizeDataAccessException
import org.springframework.data.jpa.domain.Specification
import java.util.Optional
import java.util.UUID

class LeadServiceTest {
    private val leadRepository = mock<LeadRepository>()
    private val emailService = mock<EmailService>()
    private val insightClient = mock<InsightClient>()
    private val realEstateAgentRepository = mock<RealEstateAgentRepository>()
    private val realEstateAgencyRepository = mock<RealEstateAgencyRepository>()
    private val leadMapper = LeadMapper()

    private val mailProperties =
        MailProperties().apply {
            from = "no-reply@test"
            notifyTo = "equipe@imobiliaria.test"
        }

    private val service =
        LeadService(
            leadRepository,
            emailService,
            mailProperties,
            insightClient,
            realEstateAgentRepository,
            realEstateAgencyRepository,
            leadMapper,
        )

    private val dto =
        LeadReceivedNotificationDTO(leadId = "db-1", originLeadId = "ORIGIN-1", leadOrigin = "ZAP")

    private fun leadEncontrado() = Lead(originLeadId = "ORIGIN-1", leadOrigin = "ZAP")

    @Test
    fun `RN02 - envia o e-mail antes de solicitar o insight com o lead resolvido`() {
        val lead = leadEncontrado()
        whenever(leadRepository.findOne(any<Specification<Lead>>())).thenReturn(Optional.of(lead))

        service.receiveLead(dto)

        inOrder(emailService, insightClient) {
            verify(emailService).sendLeadReceived(dto, "equipe@imobiliaria.test")
            verify(insightClient).createInsight(lead)
        }
    }

    @Test
    fun `RN05 - destinatario e sempre o configurado em app mail notify-to`() {
        whenever(leadRepository.findOne(any<Specification<Lead>>())).thenReturn(Optional.of(leadEncontrado()))
        val outro = LeadReceivedNotificationDTO("db-2", "ORIGIN-2", "VIVAREAL")

        service.receiveLead(dto)
        service.receiveLead(outro)

        verify(emailService).sendLeadReceived(dto, "equipe@imobiliaria.test")
        verify(emailService).sendLeadReceived(outro, "equipe@imobiliaria.test")
    }

    @Test
    fun `notify-to nulo - envia com destinatario vazio (predicado do elvis)`() {
        mailProperties.notifyTo = null
        whenever(leadRepository.findOne(any<Specification<Lead>>())).thenReturn(Optional.of(leadEncontrado()))

        service.receiveLead(dto)

        verify(emailService).sendLeadReceived(dto, "")
    }

    @Test
    fun `RN01 - resolve o lead apenas via findOne com Specification (repositorio escopado)`() {
        whenever(leadRepository.findOne(any<Specification<Lead>>())).thenReturn(Optional.of(leadEncontrado()))

        service.receiveLead(dto)

        verify(leadRepository).findOne(any<Specification<Lead>>())
        verifyNoMoreInteractions(leadRepository)
    }

    @Test
    fun `RN01 - lead inexistente ou fora do escopo lanca NotFoundException e nao envia dados ao insight`() {
        whenever(leadRepository.findOne(any<Specification<Lead>>())).thenReturn(Optional.empty())

        assertThrows(NotFoundException::class.java) { service.receiveLead(dto) }

        verify(emailService).sendLeadReceived(dto, "equipe@imobiliaria.test")
        verify(insightClient, never()).createInsight(any())
    }

    @Test
    fun `falha no envio do e-mail interrompe o fluxo (sem busca de lead e sem insight)`() {
        doThrow(RuntimeException("smtp indisponivel"))
            .whenever(emailService)
            .sendLeadReceived(any<LeadReceivedNotificationDTO>(), any<String>())

        assertThrows(RuntimeException::class.java) { service.receiveLead(dto) }

        verifyNoInteractions(leadRepository)
        verifyNoInteractions(insightClient)
    }

    @Test
    fun `originLeadId duplicado no escopo propaga erro e nao solicita insight`() {
        whenever(leadRepository.findOne(any<Specification<Lead>>()))
            .thenThrow(IncorrectResultSizeDataAccessException(1, 2))

        assertThrows(IncorrectResultSizeDataAccessException::class.java) { service.receiveLead(dto) }

        verify(emailService).sendLeadReceived(eq(dto), any<String>())
        verify(insightClient, never()).createInsight(any())
    }

    @Test
    fun `criacao de lead sem agencia usa a agencia do corretor`() {
        val agencyId = UUID.randomUUID()
        val agentId = UUID.randomUUID()
        val agent =
            RealEstateAgent(creci = "12345").apply {
                id = agentId
                realEstateAgencyId = agencyId
            }
        val agency = RealEstateAgency(id = agencyId, name = "Imobiliária")
        val request = CreateLeadRequest(realEstateAgentId = agentId, name = "Ana")

        whenever(realEstateAgentRepository.findById(agentId)).thenReturn(Optional.of(agent))
        whenever(realEstateAgencyRepository.findById(agencyId)).thenReturn(Optional.of(agency))
        whenever(leadRepository.save(any<Lead>())).thenAnswer { it.getArgument<Lead>(0) }

        val response = service.create(request)

        val captor = argumentCaptor<Lead>()
        verify(leadRepository).save(captor.capture())
        val saved = captor.firstValue
        assertEquals(agencyId, saved.realEstateAgencyId)
        assertSame(agent, saved.realEstateAgent)
        assertEquals("new", saved.status)
        assertTrue(saved.active)
        assertEquals(agencyId, response.realEstateAgencyId)
        assertEquals(agentId, response.realEstateAgentId)
        verify(realEstateAgencyRepository).findById(agencyId)
    }

    @Test
    fun `criacao de lead com agencia informada nao consulta corretor`() {
        val agencyId = UUID.randomUUID()
        val request = CreateLeadRequest(realEstateAgencyId = agencyId, name = "Ana")

        whenever(realEstateAgencyRepository.findById(agencyId)).thenReturn(
            Optional.of(RealEstateAgency(id = agencyId, name = "Imobiliária")),
        )
        whenever(leadRepository.save(any<Lead>())).thenAnswer { it.getArgument<Lead>(0) }

        val response = service.create(request)

        assertEquals(agencyId, response.realEstateAgencyId)
        assertEquals(null, response.realEstateAgentId)
        verifyNoInteractions(realEstateAgentRepository)
    }

    @Test
    fun `criacao de lead sem agencia e sem corretor lanca IllegalArgumentException`() {
        val request = CreateLeadRequest(name = "Ana")

        assertThrows(IllegalArgumentException::class.java) { service.create(request) }

        verifyNoInteractions(realEstateAgencyRepository)
        verify(leadRepository, never()).save(any<Lead>())
    }
}
