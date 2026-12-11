package fi.fta.geoviite.api

import com.fasterxml.jackson.annotation.JsonInclude
import fi.fta.geoviite.infra.InfraApplication
import fi.fta.geoviite.infra.TestApi
import jakarta.servlet.DispatcherType
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import tools.jackson.databind.json.JsonMapper

@ActiveProfiles("dev", "test", "ext-api", "ext-api-dev-swagger")
@SpringBootTest(classes = [InfraApplication::class])
@AutoConfigureMockMvc
class ExtApiSwaggerIT @Autowired constructor(val mockMvc: MockMvc) {
    private val mapper =
        JsonMapper()
            .rebuild()
            .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_NULL) }
            .build()
    val testApi = TestApi(mapper, mockMvc)

    @Test
    fun `generate openapi documents`() {
        val openApiJson = testApi.doGet("/v3/api-docs/geoviite-dev", HttpStatus.OK, DispatcherType.FORWARD)
        val rataVkmOpenApiJson = testApi.doGet("/v3/api-docs/rata-vkm-dev", HttpStatus.OK, DispatcherType.FORWARD)

        assertTrue(openApiJson.isNotBlank(), "OpenAPI document must not be empty")
        assertTrue(rataVkmOpenApiJson.isNotBlank(), "Rata-VKM OpenAPI document must not be empty")

        val outputPath = Path.of("build/openapi.json")
        Files.createDirectories(outputPath.parent)
        Files.writeString(outputPath, openApiJson)
        Files.writeString(Path.of("build/openapi-rata-vkm.json"), rataVkmOpenApiJson)
    }
}
