package com.br.semesperanca.backendleads

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

@Testcontainers
@SpringBootTest
class BackendLeadsApplicationTests {
    companion object {
        @JvmField
        @Container
        val postgres = PostgreSQLContainer(DockerImageName.parse("postgres:16.10"))

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { postgres.jdbcUrl }
            registry.add("spring.datasource.username") { postgres.username }
            registry.add("spring.datasource.password") { postgres.password }
            registry.add("spring.datasource.driver-class-name") { "org.postgresql.Driver" }
            registry.add("spring.mail.username") { "test@example.com" }
            registry.add("spring.mail.password") { "test-password" }
            registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri") { "https://accounts.google.com" }
            registry.add("spring.security.oauth2.client.registration.google.client-id") { "test-client-id" }
            registry.add("spring.security.oauth2.client.registration.google.client-secret") { "test-client-secret" }
            registry.add("app.jwt.secret") { "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=" }
            registry.add("app.jwt.issuer") { "http://backend-leads.local" }
            registry.add("app.iot.mqtt.enabled") { "false" }
        }
    }

    @Test
    fun contextLoads() {
    }
}
