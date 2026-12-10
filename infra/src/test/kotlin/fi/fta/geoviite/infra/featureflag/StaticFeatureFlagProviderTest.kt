package fi.fta.geoviite.infra.featureflag

import dev.openfeature.sdk.OpenFeatureAPI
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.core.io.ByteArrayResource
import tools.jackson.module.kotlin.jacksonMapperBuilder

class StaticFeatureFlagProviderTest {
    @Test
    fun `loads all flags and exposes only ui flags`() {
        val provider =
            StaticFeatureFlagProvider(
                jacksonMapperBuilder().build(),
                ByteArrayResource(
                    """
                    {
                      "ui-enabled": { "value": true, "ui": true },
                      "ui-disabled": { "value": false, "ui": true },
                      "backend-only": { "value": true, "ui": false }
                    }
                    """
                        .toByteArray()
                ),
            )
        val api = OpenFeatureAPI.createIsolated()
        api.setProviderAndWait(provider)

        try {
            val client = api.getClient()

            assertTrue(client.getBooleanValue("ui-enabled", false))
            assertFalse(client.getBooleanValue("ui-disabled", true))
            assertTrue(client.getBooleanValue("backend-only", false))
            assertEquals(mapOf("ui-enabled" to true, "ui-disabled" to false), provider.uiFlags())
        } finally {
            api.shutdown()
        }
    }
}
