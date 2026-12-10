package fi.fta.geoviite.infra.featureflag

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.core.io.Resource
import org.springframework.stereotype.Component
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue

@Component
@ConditionalOnProperty(prefix = "geoviite.feature-flags", name = ["provider"], havingValue = "static")
class StaticFeatureFlagProvider(
    mapper: JsonMapper,
    @Value("\${geoviite.feature-flags.static-file:classpath:feature-flags.json}") resource: Resource,
) : GeoviiteFeatureFlagProvider() {
    init {
        val flagNodes = mapper.readValue<Map<String, JsonNode>>(resource.inputStream)
        replaceFlags(flagNodes.mapValues { (_, node) -> parseFeatureFlag(node) })
    }
}
