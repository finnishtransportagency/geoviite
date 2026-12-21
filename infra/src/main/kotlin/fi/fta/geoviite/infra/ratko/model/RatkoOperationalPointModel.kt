package fi.fta.geoviite.infra.ratko.model

import fi.fta.geoviite.infra.common.IntId
import fi.fta.geoviite.infra.common.Oid
import fi.fta.geoviite.infra.math.Point
import fi.fta.geoviite.infra.tracklayout.LayoutTrackNumber
import fi.fta.geoviite.infra.tracklayout.OperationalPoint
import fi.fta.geoviite.infra.tracklayout.OperationalPointAbbreviation
import fi.fta.geoviite.infra.tracklayout.OperationalPointName
import fi.fta.geoviite.infra.tracklayout.UicCode
import org.slf4j.Logger

enum class OperationalPointRatoType {
    LP, // Liikennepaikka
    LPO, // Liikennepaikan osa
    OLP, // Osiin jaettu liikennepaikka
    SEIS, // Seisake
    LVH,
    // Linjavaihde
}

abstract class AbstractRatkoOperationalPoint(
    open val name: OperationalPointName,
    open val abbreviation: OperationalPointAbbreviation,
    open val uicCode: UicCode,
    open val type: OperationalPointRatoType,
    open val location: Point,
)

data class RatkoOperationalPointParse(
    val externalId: Oid<OperationalPoint>,
    override val name: OperationalPointName,
    override val abbreviation: OperationalPointAbbreviation,
    override val uicCode: UicCode,
    override val type: OperationalPointRatoType,
    override val location: Point,
    val trackNumberExternalId: Oid<LayoutTrackNumber>,
) : AbstractRatkoOperationalPoint(name, abbreviation, uicCode, type, location)

data class RatkoOperationalPoint(
    val externalId: Oid<OperationalPoint>,
    override val name: OperationalPointName,
    override val abbreviation: OperationalPointAbbreviation,
    override val uicCode: UicCode,
    override val type: OperationalPointRatoType,
    override val location: Point,
    val trackNumberId: IntId<LayoutTrackNumber>,
) : AbstractRatkoOperationalPoint(name, abbreviation, uicCode, type, location)

data class RatkoOperationalPointFetchResult(
    val points: List<RatkoOperationalPointParse>,
    // Includes the points that were rejected by parsing: they still exist in Ratko
    val receivedIds: Set<Oid<OperationalPoint>>,
)

fun parseAsset(asset: RatkoOperationalPointAsset, logger: Logger): RatkoOperationalPointParse? {
    val externalId = Oid<OperationalPoint>(asset.id)
    val rejections = mutableListOf<String>()
    val type = asset.getEnumProperty<OperationalPointRatoType>("operational_point_type")
    if (type == null) rejections.add("unknown type")
    // Ratko does not define the position of the solo point in the locations list: take the first one found by priority.
    // Priority may be missing: those go last, and the (stable) sort keeps the list order between equal priorities.
    val soloPoint =
        asset.locations
            ?.sortedBy { location -> location.priority ?: Int.MAX_VALUE }
            ?.firstNotNullOfOrNull { location ->
                location.nodecollection.nodes.find { node -> node.nodeType == RatkoNodeType.SOLO_POINT }
            }
            ?.point
    val location = soloPoint?.geometry?.coordinates?.let { cs -> Point(cs[0], cs[1]) }
    if (location == null) rejections.add("null location")
    val trackNumberExternalId: Oid<LayoutTrackNumber>? = soloPoint?.routenumber?.toString()?.let(::Oid)
    if (trackNumberExternalId == null) rejections.add("null trackNumberExternalId")
    val name = getSanitizedName(asset, rejections)
    val abbreviation = getSanitizedAbbreviation(asset, rejections)
    val uicCode = getSanitizedUicCode(asset, rejections)

    if (rejections.isNotEmpty()) {
        logger.warn("operational point with id $externalId will be rejected: ${rejections.joinToString(", ")}")
    }
    return if (
        type == null ||
            location == null ||
            trackNumberExternalId == null ||
            name == null ||
            abbreviation == null ||
            uicCode == null
    )
        null
    else
        RatkoOperationalPointParse(
            externalId = externalId,
            name = name,
            abbreviation = abbreviation,
            uicCode = uicCode,
            type = type,
            location = location,
            trackNumberExternalId = trackNumberExternalId,
        )
}

private fun getSanitizedName(
    asset: RatkoOperationalPointAsset,
    rejections: MutableList<String>,
): OperationalPointName? {
    val name = asset.getStringProperty("name")
    return if (name == null) {
        rejections.add("null name")
        null
    } else if (!OperationalPointName.isSanitized(name)) {
        rejections.add("name not sanitized")
        null
    } else {
        OperationalPointName(name)
    }
}

private fun getSanitizedAbbreviation(
    asset: RatkoOperationalPointAsset,
    rejections: MutableList<String>,
): OperationalPointAbbreviation? {
    val abbreviation = asset.getStringProperty("operational_point_abbreviation")
    return if (abbreviation == null) {
        rejections.add("null abbreviation")
        null
    } else if (!OperationalPointAbbreviation.isSanitized(abbreviation)) {
        rejections.add("abbreviation not sanitized")
        null
    } else {
        OperationalPointAbbreviation(abbreviation)
    }
}

private fun getSanitizedUicCode(asset: RatkoOperationalPointAsset, rejections: MutableList<String>): UicCode? {
    val uicCode = asset.getIntProperty("operational_point_code")
    return if (uicCode == null) {
        rejections.add("null uic_code")
        null
    } else {
        UicCode(uicCode.toString())
    }
}
