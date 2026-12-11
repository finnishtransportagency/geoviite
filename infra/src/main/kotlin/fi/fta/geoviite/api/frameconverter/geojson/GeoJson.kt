package fi.fta.geoviite.api.frameconverter.geojson

import io.swagger.v3.oas.annotations.media.Schema

@Schema(hidden = true, title = "GeoJSON FeatureCollection")
interface GeoJsonFeatureCollection {
    @get:Schema(type = "string", allowableValues = ["FeatureCollection"])
    val type: GeoJsonType
        get() = GeoJsonType.FeatureCollection

    val features: List<GeoJsonFeature>
}

enum class GeoJsonType {
    FeatureCollection,
    Feature,
}

@Schema(hidden = true, title = "GeoJSON Feature")
interface GeoJsonFeature {
    @get:Schema(type = "string", allowableValues = ["Feature"])
    val type: GeoJsonType
        get() = GeoJsonType.Feature

    val geometry: GeoJsonGeometry?
    val properties: GeoJsonProperties?
}

@Schema(hidden = true, title = "GeoJSON Geometry") interface GeoJsonGeometry

enum class GeoJsonGeometryType {
    Point
}

@Schema(hidden = true, title = "GeoJSON Point")
data class GeoJsonGeometryPoint(@get:Schema(example = "[259348.205, 6804094.515]") val coordinates: List<Double>) :
    GeoJsonGeometry {
    @get:Schema(type = "string", allowableValues = ["Point"]) val type: GeoJsonGeometryType = GeoJsonGeometryType.Point

    companion object {
        fun empty() = GeoJsonGeometryPoint(coordinates = listOf())
    }
}

@Schema(hidden = true, title = "GeoJSON Properties") interface GeoJsonProperties
