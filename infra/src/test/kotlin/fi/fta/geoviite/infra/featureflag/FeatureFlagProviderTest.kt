package fi.fta.geoviite.infra.featureflag

import dev.openfeature.sdk.ErrorCode
import dev.openfeature.sdk.OpenFeatureAPI
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.jacksonMapperBuilder

class FeatureFlagProviderTest {
    private val mapper = jacksonMapperBuilder().build()

    @Test
    fun `uses call-site defaults until a snapshot is loaded and for missing flags`() {
        val provider = TestFeatureFlagProvider()
        val api = OpenFeatureAPI.createIsolated()
        api.setProviderAndWait(provider)

        try {
            val client = api.getClient()

            assertEquals(emptyMap(), provider.uiFlags())
            assertTrue(client.getBooleanValue("new-flag", true))
            assertEquals(ErrorCode.PROVIDER_NOT_READY, client.getBooleanDetails("new-flag", false).errorCode)

            provider.load(mapOf("enabled" to FeatureFlag(value = false, ui = true)))

            assertFalse(client.getBooleanValue("enabled", true))
            assertTrue(client.getBooleanValue("missing", true))
            assertEquals(ErrorCode.FLAG_NOT_FOUND, client.getBooleanDetails("missing", false).errorCode)
        } finally {
            api.shutdown()
        }
    }

    @Test
    fun `rejects non-boolean flag fields`() {
        val node = mapper.readTree("""{"value":"true","ui":true}""")

        assertFailsWith<IllegalArgumentException> { parseFeatureFlag(node) }
    }

    private class TestFeatureFlagProvider : GeoviiteFeatureFlagProvider() {
        fun load(flags: Map<String, FeatureFlag>) = replaceFlags(flags)
    }
}
