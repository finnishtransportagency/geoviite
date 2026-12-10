package fi.fta.geoviite.infra.ratko

import dev.openfeature.sdk.Client
import fi.fta.geoviite.infra.common.LayoutBranch
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class RatkoPushTaskTest {
    private val ratkoService = mock(RatkoService::class.java)
    private val featureFlags = mock(Client::class.java)
    private val task = RatkoPushTask(ratkoService, featureFlags)

    @Test
    fun `does not push when feature flag is disabled`() {
        `when`(featureFlags.getBooleanValue(RATKO_PUSH_FEATURE_FLAG, true)).thenReturn(false)

        task.scheduledRatkoPush()

        verify(ratkoService, never()).pushChangesToRatko(LayoutBranch.main)
    }

    @Test
    fun `pushes when feature flag is enabled`() {
        `when`(featureFlags.getBooleanValue(RATKO_PUSH_FEATURE_FLAG, true)).thenReturn(true)

        task.scheduledRatkoPush()

        verify(ratkoService).pushChangesToRatko(LayoutBranch.main)
    }
}
