package fi.fta.geoviite.infra.featureflag

import fi.fta.geoviite.infra.TestApi
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpStatus.OK
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue

@ActiveProfiles("dev", "test", "nodb", "backend")
@SpringBootTest(properties = ["geoviite.feature-flags.static-file=classpath:feature-flags-test.json"])
@AutoConfigureMockMvc(addFilters = false)
class FeatureFlagControllerIT @Autowired constructor(mapper: JsonMapper, mockMvc: MockMvc) {
    private val testApi = TestApi(mapper, mockMvc)

    @Test
    fun `returns ui flags including disabled flags`() {
        try {
            SecurityContextHolder.getContext().authentication =
                UsernamePasswordAuthenticationToken(
                    "test",
                    "",
                    listOf(SimpleGrantedAuthority("view-basic")),
                )

            val response = testApi.doGet("/feature-flags", OK)
            val flags = testApi.mapper.readValue<Map<String, Boolean>>(response)

            assertEquals(
                mapOf(
                    "ui-enabled" to true,
                    "ui-disabled" to false,
                    "ratko-push-enabled" to true,
                ),
                flags,
            )
        } finally {
            SecurityContextHolder.clearContext()
        }
    }
}
