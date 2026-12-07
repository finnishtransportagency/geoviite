package fi.fta.geoviite.infra.featureflag

import tools.jackson.databind.JsonNode

data class FeatureFlag(val value: Boolean, val ui: Boolean)

internal fun parseFeatureFlag(node: JsonNode): FeatureFlag {
    val value = node.get("value")
    val ui = node.get("ui")
    require(value != null && value.isBoolean) { "Feature flag field 'value' must be a boolean" }
    require(ui != null && ui.isBoolean) { "Feature flag field 'ui' must be a boolean" }

    return FeatureFlag(value.booleanValue(), ui.booleanValue())
}
