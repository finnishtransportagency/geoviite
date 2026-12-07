package fi.fta.geoviite.infra.featureflag

import dev.openfeature.sdk.Client
import dev.openfeature.sdk.OpenFeatureAPI
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import software.amazon.awssdk.services.ssm.SsmClient

@Configuration
@Profile("backend | ext-api")
class FeatureFlagConfiguration {
    @Bean(destroyMethod = "close")
    @Profile("(backend | ext-api) & !dev & !test & !e2e")
    @ConditionalOnMissingBean(SsmClient::class)
    fun ssmClient(): SsmClient = SsmClient.builder().build()

    @Bean(destroyMethod = "shutdown")
    fun openFeatureApi(provider: GeoviiteFeatureFlagProvider): OpenFeatureAPI =
        OpenFeatureAPI.createIsolated().apply { setProviderAndWait(provider) }

    @Bean fun openFeatureClient(api: OpenFeatureAPI): Client = api.getClient()
}
