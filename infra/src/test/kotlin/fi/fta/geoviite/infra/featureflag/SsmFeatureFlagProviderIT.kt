package fi.fta.geoviite.infra.featureflag

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.options
import com.github.tomakehurst.wiremock.stubbing.Scenario
import java.net.URI
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.convention.TestBean
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.ssm.SsmClient

@ActiveProfiles("backend", "nodb")
@SpringBootTest(
    properties =
        [
            "RELEASE_ENVIRONMENT=test",
            "geoviite.ratko-fake-oid-generator.enabled=true",
            "geoviite.feature-flags.initial-delay=PT0S",
            "geoviite.feature-flags.refresh-interval=PT0.2S",
        ]
)
class SsmFeatureFlagProviderIT @Autowired constructor(private val provider: SsmFeatureFlagProvider) {
    @field:TestBean(name = "ssmClient", methodName = "createSsmClient", enforceOverride = true)
    lateinit var ssmClient: SsmClient

    @Test
    fun `scheduled ssm failure retains the last successful snapshot`() {
        awaitCondition { provider.uiFlags() == mapOf("scheduled-flag" to true) }
        awaitCondition { ssmServer.allServeEvents.any { event -> event.response.status == 500 } }

        assertEquals(mapOf("scheduled-flag" to true), provider.uiFlags())
    }

    companion object {
        private const val SCENARIO_NAME = "feature flag refresh"
        private const val LOADED_STATE = "loaded"

        @JvmStatic
        fun createSsmClient(): SsmClient =
            SsmClient.builder()
                .endpointOverride(URI.create("http://localhost:${ssmServer.port()}"))
                .region(Region.US_EAST_1)
                .credentialsProvider(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create("test-access-key", "test-secret-key"))
                )
                .build()

        private val ssmServer =
            WireMockServer(options().dynamicPort()).apply {
                start()
                stubFor(
                    post(urlEqualTo("/"))
                        .inScenario(SCENARIO_NAME)
                        .whenScenarioStateIs(Scenario.STARTED)
                        .willReturn(
                            aResponse()
                                .withStatus(200)
                                .withHeader("Content-Type", "application/x-amz-json-1.1")
                                .withBody(
                                    """{"Parameters":[{"Name":"/Geoviite/test/OF/scheduled-flag","Type":"String","Value":"{\"value\":true,\"ui\":true}"}]}"""
                                )
                        )
                        .willSetStateTo(LOADED_STATE)
                )
                stubFor(
                    post(urlEqualTo("/"))
                        .inScenario(SCENARIO_NAME)
                        .whenScenarioStateIs(LOADED_STATE)
                        .willReturn(
                            aResponse()
                                .withStatus(500)
                                .withHeader("Content-Type", "application/x-amz-json-1.1")
                                .withBody("""{"__type":"InternalServerError","Message":"test failure"}""")
                        )
                )
            }

        @JvmStatic
        @AfterAll
        fun stopSsmServer() {
            ssmServer.stop()
        }

        private fun awaitCondition(condition: () -> Boolean) {
            val deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos()
            while (!condition()) {
                assertTrue(System.nanoTime() < deadline, "Condition was not met before timeout")
                Thread.sleep(25)
            }
        }
    }
}
