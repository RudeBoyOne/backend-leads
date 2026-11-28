package com.br.semesperanca.backendleads.application.controller.security

import com.br.semesperanca.backendleads.application.model.response.LoginResponse
import com.br.semesperanca.backendleads.domain.service.security.AuthService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.util.UUID

class AuthControllerRoutesTest {
    private val authService: AuthService = mock()
    private val mockMvc: MockMvc = MockMvcBuilders.standaloneSetup(AuthController(authService)).build()

    @Test
    fun `login responde na rota login`() {
        whenever(authService.login(any())).thenReturn(LoginResponse("token"))
        val body = """{"email":"user@example.com","password":"123456"}"""

        mockMvc
            .perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").value("token"))
    }

    @Test
    fun `register responde na rota register`() {
        whenever(authService.register(any())).thenReturn(LoginResponse("token"))
        val body = """{"name":"User","email":"user@example.com","password":"123456","realEstateAgencyId":"${UUID.randomUUID()}"}"""

        mockMvc
            .perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.token").value("token"))
    }
}
