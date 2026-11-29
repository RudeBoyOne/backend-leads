package com.br.semesperanca.backendleads.application.model.request

import jakarta.validation.Validation
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class CreateLeadRequestValidationTest {
    companion object {
        private val factory = Validation.buildDefaultValidatorFactory()
        private val validator = factory.validator

        @JvmStatic
        @AfterAll
        fun closeFactory() = factory.close()
    }

    @Test
    fun `validacao rejeita lead sem agencia e sem corretor`() {
        val violations = validator.validate(CreateLeadRequest(name = "Ana"))

        assertTrue(violations.any { it.message == "Informe a imobiliária ou o corretor" })
    }

    @Test
    fun `validacao aceita lead apenas com corretor`() {
        val request = CreateLeadRequest(realEstateAgentId = UUID.randomUUID(), name = "Ana")

        assertTrue(validator.validate(request).isEmpty())
    }

    @Test
    fun `validacao aceita lead apenas com agencia`() {
        val request = CreateLeadRequest(realEstateAgencyId = UUID.randomUUID(), name = "Ana")

        assertTrue(validator.validate(request).isEmpty())
    }
}
