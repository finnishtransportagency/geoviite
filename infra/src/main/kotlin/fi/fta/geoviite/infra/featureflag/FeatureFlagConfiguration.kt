package fi.fta.geoviite.infra.featureflag

import dev.openfeature.sdk.Client
import dev.openfeature.sdk.OpenFeatureAPI
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.services.ssm.SsmClient

@Configuration
@ConditionalOnProperty(prefix = "geoviite.feature-flags", name = ["provider"])
class FeatureFlagConfiguration {
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "geoviite.feature-flags", name = ["provider"], havingValue = "ssm")
    @ConditionalOnMissingBean(SsmClient::class)
    fun ssmClient(): SsmClient = SsmClient.builder().build()

    @Bean(destroyMethod = "shutdown")
    fun openFeatureApi(provider: GeoviiteFeatureFlagProvider): OpenFeatureAPI =
        OpenFeatureAPI.createIsolated().apply { setProviderAndWait(provider) }

    @Bean fun openFeatureClient(api: OpenFeatureAPI): Client = api.getClient()
}
