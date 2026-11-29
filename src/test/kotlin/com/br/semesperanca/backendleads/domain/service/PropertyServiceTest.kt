package com.br.semesperanca.backendleads.domain.service

import com.br.semesperanca.backendleads.application.mapper.PropertyMapper
import com.br.semesperanca.backendleads.application.model.request.CreatePropertyRequest
import com.br.semesperanca.backendleads.application.model.request.UpdatePropertyRequest
import com.br.semesperanca.backendleads.configuration.exception.NotFoundException
import com.br.semesperanca.backendleads.domain.model.BranchOffice
import com.br.semesperanca.backendleads.domain.model.Property
import com.br.semesperanca.backendleads.domain.model.RealEstateAgency
import com.br.semesperanca.backendleads.domain.repository.BranchOfficeRepository
import com.br.semesperanca.backendleads.domain.repository.PropertyRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.math.BigDecimal
import java.util.Optional
import java.util.UUID

class PropertyServiceTest {
    private val repository = mock<PropertyRepository>()
    private val branchOfficeRepository = mock<BranchOfficeRepository>()
    private val service = PropertyService(repository, branchOfficeRepository, PropertyMapper())

    private fun branch(
        id: UUID,
        agencyId: UUID,
    ) = BranchOffice(id = id, name = "Filial", realEstateAgency = RealEstateAgency(id = agencyId, name = "Imobiliária"))

    private fun property(
        id: UUID,
        agencyId: UUID,
        branchOffice: BranchOffice,
    ) = Property(
        id = id,
        realEstateAgencyId = agencyId,
        branchOffice = branchOffice,
        title = "Antigo",
        status = "available",
        active = true,
    )

    private fun createRequest(branchOfficeId: UUID) =
        CreatePropertyRequest(
            title = "Apartamento",
            description = null,
            price = BigDecimal("100000"),
            propertyType = "apartamento",
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = BigDecimal("60.00"),
            address = "Rua A",
            city = "São Paulo",
            state = "SP",
            zipCode = "01001000",
            branchOfficeId = branchOfficeId,
        )

    private fun updateRequest(branchOfficeId: UUID) =
        UpdatePropertyRequest(
            title = "Apartamento Novo",
            description = null,
            price = BigDecimal("120000"),
            propertyType = "apartamento",
            bedrooms = 3,
            bathrooms = 2,
            areaSqm = BigDecimal("80.00"),
            address = "Rua B",
            city = "São Paulo",
            state = "SP",
            zipCode = "01001000",
            branchOfficeId = branchOfficeId,
            status = "reserved",
        )

    @Test
    fun `criacao de imovel expoe filial e usa a agencia da filial`() {
        val branchId = UUID.randomUUID()
        val agencyId = UUID.randomUUID()
        val propertyId = UUID.randomUUID()

        whenever(branchOfficeRepository.findById(branchId)).thenReturn(Optional.of(branch(branchId, agencyId)))
        whenever(repository.save(any<Property>())).thenAnswer { invocation ->
            invocation.getArgument<Property>(0).apply { id = propertyId }
        }

        val response = service.create(createRequest(branchId))

        assertEquals(propertyId, response.id)
        assertEquals(agencyId, response.realEstateAgencyId)
        assertEquals(branchId, response.branchOfficeId)
        assertEquals("available", response.status)
    }

    @Test
    fun `atualizacao de imovel troca filial e recalcula agencia`() {
        val propertyId = UUID.randomUUID()
        val oldAgencyId = UUID.randomUUID()
        val newAgencyId = UUID.randomUUID()
        val newBranchId = UUID.randomUUID()
        val newBranch = branch(newBranchId, newAgencyId)
        val property = property(propertyId, oldAgencyId, branch(UUID.randomUUID(), oldAgencyId))

        whenever(repository.findById(propertyId)).thenReturn(Optional.of(property))
        whenever(branchOfficeRepository.findById(newBranchId)).thenReturn(Optional.of(newBranch))
        whenever(repository.save(any<Property>())).thenAnswer { it.getArgument<Property>(0) }

        val response = service.update(propertyId, updateRequest(newBranchId))

        assertEquals(newAgencyId, response.realEstateAgencyId)
        assertEquals(newBranchId, response.branchOfficeId)
        assertEquals("Apartamento Novo", response.title)
        assertEquals("reserved", response.status)
        val captor = argumentCaptor<Property>()
        verify(repository).save(captor.capture())
        val saved = captor.firstValue
        assertSame(property, saved)
        assertSame(newBranch, saved.branchOffice)
        assertEquals(newAgencyId, saved.realEstateAgencyId)
    }

    @Test
    fun `atualizacao de imovel com filial inexistente lanca NotFoundException e nao salva`() {
        val propertyId = UUID.randomUUID()
        val branchId = UUID.randomUUID()
        val property = property(propertyId, UUID.randomUUID(), branch(UUID.randomUUID(), UUID.randomUUID()))

        whenever(repository.findById(propertyId)).thenReturn(Optional.of(property))
        whenever(branchOfficeRepository.findById(branchId)).thenReturn(Optional.empty())

        assertThrows(NotFoundException::class.java) { service.update(propertyId, updateRequest(branchId)) }

        verify(repository, never()).save(any<Property>())
    }
}
