package fi.fta.geoviite.infra.ratko

import fi.fta.geoviite.infra.math.Point
import fi.fta.geoviite.infra.ratko.model.IncomingRatkoAssetLocation
import fi.fta.geoviite.infra.ratko.model.IncomingRatkoGeometry
import fi.fta.geoviite.infra.ratko.model.IncomingRatkoNode
import fi.fta.geoviite.infra.ratko.model.IncomingRatkoNodes
import fi.fta.geoviite.infra.ratko.model.IncomingRatkoPoint
import fi.fta.geoviite.infra.ratko.model.RatkoAssetProperty
import fi.fta.geoviite.infra.ratko.model.RatkoCrs
import fi.fta.geoviite.infra.ratko.model.RatkoGeometryType
import fi.fta.geoviite.infra.ratko.model.RatkoNodeType
import fi.fta.geoviite.infra.ratko.model.RatkoOid
import fi.fta.geoviite.infra.ratko.model.RatkoOperationalPointAsset
import fi.fta.geoviite.infra.ratko.model.parseAsset
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory

class RatkoOperationalPointParseTest {
    private val logger = LoggerFactory.getLogger(this::class.java)

    private fun node(type: RatkoNodeType, x: Double) =
        IncomingRatkoNode(
            nodeType = type,
            point =
                IncomingRatkoPoint(
                    geometry = IncomingRatkoGeometry(RatkoGeometryType.POINT, listOf(x, 1.0), RatkoCrs()),
                    routenumber = RatkoOid("1.1.1.1.1"),
                ),
        )

    private fun location(vararg nodes: IncomingRatkoNode, priority: Int? = null) =
        IncomingRatkoAssetLocation(IncomingRatkoNodes(nodes.toList()), priority)

    private fun asset(vararg locations: IncomingRatkoAssetLocation) =
        RatkoOperationalPointAsset(
            id = "1.2.3.4.5",
            properties =
                listOf(
                    RatkoAssetProperty("operational_point_type", enumValue = "LP"),
                    RatkoAssetProperty("name", stringValue = "Test"),
                    RatkoAssetProperty("operational_point_abbreviation", stringValue = "TST"),
                    RatkoAssetProperty("operational_point_code", integerValue = 1234),
                ),
            locations = locations.toList(),
        )

    @Test
    fun `solo point in the first location is parsed`() {
        val parsed = parseAsset(asset(location(node(RatkoNodeType.SOLO_POINT, 5.0))), logger)
        assertEquals(Point(5.0, 1.0), assertNotNull(parsed).location)
    }

    @Test
    fun `solo point is found when it is not in the first location`() {
        val parsed =
            parseAsset(
                asset(
                    location(node(RatkoNodeType.START_POINT, 1.0), node(RatkoNodeType.END_POINT, 2.0)),
                    location(node(RatkoNodeType.SOLO_POINT, 5.0)),
                ),
                logger,
            )
        assertEquals(Point(5.0, 1.0), assertNotNull(parsed).location)
    }

    @Test
    fun `first solo point wins when there are several`() {
        val parsed =
            parseAsset(
                asset(
                    location(node(RatkoNodeType.START_POINT, 1.0)),
                    location(node(RatkoNodeType.SOLO_POINT, 5.0)),
                    location(node(RatkoNodeType.SOLO_POINT, 6.0)),
                ),
                logger,
            )
        assertEquals(Point(5.0, 1.0), assertNotNull(parsed).location)
    }

    @Test
    fun `solo point with the lowest priority wins regardless of list order`() {
        val parsed =
            parseAsset(
                asset(
                    location(node(RatkoNodeType.SOLO_POINT, 6.0), priority = 3),
                    location(node(RatkoNodeType.SOLO_POINT, 5.0), priority = 2),
                    location(node(RatkoNodeType.START_POINT, 1.0), priority = 1),
                ),
                logger,
            )
        assertEquals(Point(5.0, 1.0), assertNotNull(parsed).location)
    }

    @Test
    fun `locations without priority go last and keep list order`() {
        val parsed =
            parseAsset(
                asset(
                    location(node(RatkoNodeType.SOLO_POINT, 6.0)),
                    location(node(RatkoNodeType.SOLO_POINT, 7.0)),
                    location(node(RatkoNodeType.SOLO_POINT, 5.0), priority = 4),
                ),
                logger,
            )
        assertEquals(Point(5.0, 1.0), assertNotNull(parsed).location)
        val noPriorities =
            parseAsset(
                asset(
                    location(node(RatkoNodeType.SOLO_POINT, 6.0)),
                    location(node(RatkoNodeType.SOLO_POINT, 7.0)),
                ),
                logger,
            )
        assertEquals(Point(6.0, 1.0), assertNotNull(noPriorities).location)
    }

    @Test
    fun `asset without a solo point is rejected`() {
        val parsed =
            parseAsset(
                asset(location(node(RatkoNodeType.START_POINT, 1.0), node(RatkoNodeType.END_POINT, 2.0))),
                logger,
            )
        assertNull(parsed)
    }
}
