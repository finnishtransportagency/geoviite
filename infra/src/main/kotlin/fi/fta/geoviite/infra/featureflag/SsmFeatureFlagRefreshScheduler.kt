package fi.fta.geoviite.infra.featureflag

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(prefix = "geoviite.feature-flags", name = ["provider"], havingValue = "ssm")
class SsmFeatureFlagRefreshScheduler(private val provider: SsmFeatureFlagProvider) {
    @Scheduled(
        initialDelayString = "\${geoviite.feature-flags.initial-delay:PT0S}",
        fixedDelayString = "\${geoviite.feature-flags.refresh-interval:PT5M}",
    )
    fun refresh() {
        provider.refreshFromSsm()
    }
}
