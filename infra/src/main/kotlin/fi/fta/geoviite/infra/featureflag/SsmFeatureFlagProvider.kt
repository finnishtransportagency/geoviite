package fi.fta.geoviite.infra.featureflag

import fi.fta.geoviite.infra.environmentInfo.EnvironmentInfo
import java.util.stream.Collectors
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import software.amazon.awssdk.services.ssm.SsmClient
import software.amazon.awssdk.services.ssm.model.GetParametersByPathRequest
import software.amazon.awssdk.services.ssm.model.Parameter
import tools.jackson.databind.json.JsonMapper

@Component
@ConditionalOnProperty(prefix = "geoviite.feature-flags", name = ["provider"], havingValue = "ssm")
class SsmFeatureFlagProvider(
    private val ssmClient: SsmClient,
    private val mapper: JsonMapper,
    environmentInfo: EnvironmentInfo,
) : GeoviiteFeatureFlagProvider() {
    private val logger = LoggerFactory.getLogger(this::class.java)
    private val path = "/Geoviite/${environmentInfo.environmentName}/OF"

    // Keep the last known-good snapshot for any failure during retrieval or parsing.
    @Suppress("TooGenericExceptionCaught")
    fun refreshFromSsm() {
        try {
            replaceFlags(loadFlags())
        } catch (exception: Exception) {
            logger.warn(
                "Failed to refresh feature flags from SSM path {}; leaving the current snapshot unchanged",
                path,
                exception,
            )
        }
    }

    private fun loadFlags(): Map<String, FeatureFlag> {
        val responseParameters =
            ssmClient
                .getParametersByPathPaginator(GetParametersByPathRequest.builder().path(path).recursive(true).build())
                .stream()
                .flatMap { response -> response.parameters().stream() }
                .collect(Collectors.toList())

        val namePrefix = "$path/"
        return responseParameters.associate { parameter -> parameter.toFeatureFlag(namePrefix) }
    }

    private fun Parameter.toFeatureFlag(namePrefix: String): Pair<String, FeatureFlag> {
        val parameterName = requireNotNull(name()) { "SSM returned a feature flag without a parameter name" }
        require(parameterName.startsWith(namePrefix)) {
            "SSM returned feature flag parameter '$parameterName' outside '$namePrefix'"
        }
        val flagName = parameterName.removePrefix(namePrefix)
        require(flagName.isNotBlank()) { "SSM returned an empty feature flag name" }

        return flagName to parseFeatureFlag(mapper.readTree(value()))
    }
}
