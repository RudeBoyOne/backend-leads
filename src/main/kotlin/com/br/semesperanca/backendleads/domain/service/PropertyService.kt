package com.br.semesperanca.backendleads.domain.service

import com.br.semesperanca.backendleads.application.mapper.PropertyMapper
import com.br.semesperanca.backendleads.application.model.request.CreatePropertyRequest
import com.br.semesperanca.backendleads.application.model.request.UpdatePropertyRequest
import com.br.semesperanca.backendleads.application.model.response.PropertyResponse
import com.br.semesperanca.backendleads.configuration.exception.NotFoundException
import com.br.semesperanca.backendleads.domain.model.BranchOffice
import com.br.semesperanca.backendleads.domain.model.Property
import com.br.semesperanca.backendleads.domain.repository.BranchOfficeRepository
import com.br.semesperanca.backendleads.domain.repository.PropertyRepository
import jakarta.persistence.criteria.Predicate
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

@Service
class PropertyService(
    private val repository: PropertyRepository,
    private val branchOfficeRepository: BranchOfficeRepository,
    private val propertyMapper: PropertyMapper,
) {
    @PreAuthorize("hasRole('FULL_ADMIN') or hasRole('ADMIN') or hasRole('MANAGER')")
    @Transactional
    fun create(request: CreatePropertyRequest): PropertyResponse {
        val branchOffice = findBranchOfficeById(request.branchOfficeId)
        val property = propertyMapper.toEntity(request, branchOffice)
        return propertyMapper.toResponse(repository.save(property))
    }

    fun findById(id: UUID): PropertyResponse = propertyMapper.toResponse(findPropertyById(id))

    fun searchByTitle(title: String): List<PropertyResponse> =
        repository.searchByTitle(title).map { propertyMapper.toResponse(it) }

    fun findAll(
        realEstateAgencyId: UUID?,
        active: Boolean?,
        status: String?,
        propertyType: String?,
        search: String?,
        minPrice: BigDecimal?,
        maxPrice: BigDecimal?,
        pageable: Pageable,
    ): Page<PropertyResponse> =
        repository
            .findAll(
                buildSpec(realEstateAgencyId, active, status, propertyType, search, minPrice, maxPrice),
                pageable,
            ).map { propertyMapper.toResponse(it) }

    @PreAuthorize("hasRole('FULL_ADMIN') or hasRole('ADMIN') or hasRole('MANAGER')")
    @Transactional
    fun update(
        id: UUID,
        request: UpdatePropertyRequest,
    ): PropertyResponse {
        val property = findPropertyById(id)
        val branchOffice = findBranchOfficeById(request.branchOfficeId)
        val updated = propertyMapper.toEntity(request, property, branchOffice)
        return propertyMapper.toResponse(repository.save(updated))
    }

    @PreAuthorize("hasRole('FULL_ADMIN') or hasRole('ADMIN') or hasRole('MANAGER')")
    @Transactional
    fun toggleActive(id: UUID): PropertyResponse {
        val property = findPropertyById(id)
        property.active = !(property.active ?: false)
        return propertyMapper.toResponse(repository.save(property))
    }

    @PreAuthorize("hasRole('FULL_ADMIN')")
    @Transactional
    fun delete(id: UUID) {
        repository.delete(findPropertyById(id))
    }

    private fun findBranchOfficeById(id: UUID): BranchOffice =
        branchOfficeRepository.findById(id).orElseThrow { NotFoundException("Filial não encontrada") }

    private fun findPropertyById(id: UUID): Property =
        repository.findById(id).orElseThrow { NotFoundException("Imóvel não encontrado") }

    private fun buildSpec(
        realEstateAgencyId: UUID?,
        active: Boolean?,
        status: String?,
        propertyType: String?,
        search: String?,
        minPrice: BigDecimal?,
        maxPrice: BigDecimal?,
    ): Specification<Property> =
        Specification { root, _, cb ->
            val predicates = mutableListOf<Predicate>()
            if (realEstateAgencyId != null) {
                predicates.add(cb.equal(root.get<Any>("realEstateAgencyId"), realEstateAgencyId))
            }
            if (active != null) {
                predicates.add(cb.equal(root.get<Boolean>("active"), active))
            }
            if (status != null) {
                predicates.add(cb.equal(root.get<String>("status"), status))
            }
            if (propertyType != null) {
                predicates.add(cb.equal(root.get<String>("propertyType"), propertyType))
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get<BigDecimal>("price"), minPrice))
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get<BigDecimal>("price"), maxPrice))
            }
            if (!search.isNullOrBlank()) {
                val pattern = "%" + search.lowercase() + "%"
                predicates.add(
                    cb.or(
                        cb.like(cb.lower(root.get<String>("title")), pattern),
                        cb.like(cb.lower(root.get<String>("address")), pattern),
                        cb.like(cb.lower(root.get<String>("city")), pattern),
                    ),
                )
            }
            cb.and(*predicates.toTypedArray())
        }
}
