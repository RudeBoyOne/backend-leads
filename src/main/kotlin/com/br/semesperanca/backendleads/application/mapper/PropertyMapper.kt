package com.br.semesperanca.backendleads.application.mapper

import com.br.semesperanca.backendleads.application.model.request.CreatePropertyRequest
import com.br.semesperanca.backendleads.application.model.request.UpdatePropertyRequest
import com.br.semesperanca.backendleads.application.model.response.PropertyResponse
import com.br.semesperanca.backendleads.domain.model.BranchOffice
import com.br.semesperanca.backendleads.domain.model.Property
import org.springframework.stereotype.Component

@Component
class PropertyMapper {
    fun toEntity(
        request: CreatePropertyRequest,
        branchOffice: BranchOffice,
    ): Property =
        Property(
            realEstateAgencyId = branchOffice.realEstateAgency?.id,
            branchOffice = branchOffice,
            title = request.title,
            description = request.description,
            price = request.price,
            propertyType = request.propertyType,
            bedrooms = request.bedrooms,
            bathrooms = request.bathrooms,
            areaSqm = request.areaSqm,
            address = request.address,
            city = request.city,
            state = request.state,
            zipCode = request.zipCode,
            status = request.status ?: "available",
            active = true,
        )

    fun toEntity(
        request: UpdatePropertyRequest,
        property: Property,
        branchOffice: BranchOffice,
    ): Property =
        property.apply {
            title = request.title
            description = request.description
            price = request.price
            propertyType = request.propertyType
            bedrooms = request.bedrooms
            bathrooms = request.bathrooms
            areaSqm = request.areaSqm
            address = request.address
            city = request.city
            state = request.state
            zipCode = request.zipCode
            status = request.status ?: "available"
            this.branchOffice = branchOffice
            realEstateAgencyId = branchOffice.realEstateAgency?.id
        }

    fun toResponse(property: Property): PropertyResponse =
        PropertyResponse(
            id = property.id!!,
            realEstateAgencyId = property.realEstateAgencyId!!,
            branchOfficeId = property.branchOffice?.id,
            title = property.title!!,
            description = property.description,
            price = property.price,
            propertyType = property.propertyType,
            bedrooms = property.bedrooms,
            bathrooms = property.bathrooms,
            areaSqm = property.areaSqm,
            address = property.address,
            city = property.city,
            state = property.state,
            zipCode = property.zipCode,
            status = property.status,
            active = property.active ?: false,
            createdAt = property.createdAt,
            updatedAt = property.updatedAt,
        )
}
