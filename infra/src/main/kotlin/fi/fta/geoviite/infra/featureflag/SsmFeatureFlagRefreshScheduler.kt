package fi.fta.geoviite.infra.featureflag

import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
@Profile("(backend | ext-api) & !dev & !test & !e2e")
class SsmFeatureFlagRefreshScheduler(private val provider: SsmFeatureFlagProvider) {
    @Scheduled(
        initialDelayString = "\${geoviite.feature-flags.initial-delay:PT0S}",
        fixedDelayString = "\${geoviite.feature-flags.refresh-interval:PT5M}",
    )
    fun refresh() {
        provider.refreshFromSsm()
    }
}
