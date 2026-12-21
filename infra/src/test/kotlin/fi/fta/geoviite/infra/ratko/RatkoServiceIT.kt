package fi.fta.geoviite.infra.ratko

import fi.fta.geoviite.infra.DBTestBase
import fi.fta.geoviite.infra.common.AlignmentName
import fi.fta.geoviite.infra.common.IntId
import fi.fta.geoviite.infra.common.JointNumber
import fi.fta.geoviite.infra.common.KmNumber
import fi.fta.geoviite.infra.common.LayoutBranch
import fi.fta.geoviite.infra.common.LocationAccuracy
import fi.fta.geoviite.infra.common.LocationTrackDescriptionBase
import fi.fta.geoviite.infra.common.MainLayoutContext
import fi.fta.geoviite.infra.common.MeasurementMethod
import fi.fta.geoviite.infra.common.Oid
import fi.fta.geoviite.infra.common.PublicationState
import fi.fta.geoviite.infra.common.Srid
import fi.fta.geoviite.infra.common.TrackMeter
import fi.fta.geoviite.infra.common.TrackNumber
import fi.fta.geoviite.infra.common.TrackNumberDescription
import fi.fta.geoviite.infra.geometry.GeometryDao
import fi.fta.geoviite.infra.geometry.PlanQuality
import fi.fta.geoviite.infra.geometry.geometryAlignment
import fi.fta.geoviite.infra.geometry.lineFromOrigin
import fi.fta.geoviite.infra.geometry.plan
import fi.fta.geoviite.infra.inframodel.InfraModelFile
import fi.fta.geoviite.infra.integration.RatkoAssetType
import fi.fta.geoviite.infra.integration.RatkoPushAssetError
import fi.fta.geoviite.infra.integration.RatkoPushErrorType
import fi.fta.geoviite.infra.integration.RatkoPushGeneralError
import fi.fta.geoviite.infra.linking.TrackNumberSaveRequest
import fi.fta.geoviite.infra.math.Point
import fi.fta.geoviite.infra.math.boundingBoxAroundPoint
import fi.fta.geoviite.infra.publication.PublicationCause
import fi.fta.geoviite.infra.publication.PublicationDao
import fi.fta.geoviite.infra.publication.PublicationMessage
import fi.fta.geoviite.infra.publication.PublicationRequest
import fi.fta.geoviite.infra.publication.PublicationRequestIds
import fi.fta.geoviite.infra.publication.PublicationResult
import fi.fta.geoviite.infra.publication.PublicationService
import fi.fta.geoviite.infra.publication.PublicationTestSupportService
import fi.fta.geoviite.infra.publication.publicationRequest
import fi.fta.geoviite.infra.publication.publicationRequestIds
import fi.fta.geoviite.infra.ratko.model.OperationalPointRatoType
import fi.fta.geoviite.infra.ratko.model.RatkoAssetLocation
import fi.fta.geoviite.infra.ratko.model.RatkoAssetState
import fi.fta.geoviite.infra.ratko.model.RatkoLocationTrackState
import fi.fta.geoviite.infra.ratko.model.RatkoLocationTrackType
import fi.fta.geoviite.infra.ratko.model.RatkoMeasurementMethod
import fi.fta.geoviite.infra.ratko.model.RatkoMetadataAsset
import fi.fta.geoviite.infra.ratko.model.RatkoNodeType
import fi.fta.geoviite.infra.ratko.model.RatkoPlan
import fi.fta.geoviite.infra.ratko.model.RatkoPlanId
import fi.fta.geoviite.infra.ratko.model.RatkoPlanItem
import fi.fta.geoviite.infra.ratko.model.RatkoPlanPhase
import fi.fta.geoviite.infra.ratko.model.RatkoPlanState
import fi.fta.geoviite.infra.ratko.model.RatkoPoint
import fi.fta.geoviite.infra.ratko.model.RatkoPointStates
import fi.fta.geoviite.infra.ratko.model.RatkoRouteNumberStateType
import fi.fta.geoviite.infra.split.BulkTransferState
import fi.fta.geoviite.infra.split.Split
import fi.fta.geoviite.infra.split.SplitDao
import fi.fta.geoviite.infra.split.SplitRequest
import fi.fta.geoviite.infra.split.SplitRequestTarget
import fi.fta.geoviite.infra.split.SplitRequestTargetDuplicate
import fi.fta.geoviite.infra.split.SplitService
import fi.fta.geoviite.infra.split.SplitTargetDuplicateOperation
import fi.fta.geoviite.infra.split.SplitTestDataService
import fi.fta.geoviite.infra.tracklayout.DesignState
import fi.fta.geoviite.infra.tracklayout.LAYOUT_SRID
import fi.fta.geoviite.infra.tracklayout.LayoutAlignmentDao
import fi.fta.geoviite.infra.tracklayout.LayoutDesignDao
import fi.fta.geoviite.infra.tracklayout.LayoutDesignName
import fi.fta.geoviite.infra.tracklayout.LayoutDesignSaveRequest
import fi.fta.geoviite.infra.tracklayout.LayoutEdge
import fi.fta.geoviite.infra.tracklayout.LayoutKmPost
import fi.fta.geoviite.infra.tracklayout.LayoutKmPostDao
import fi.fta.geoviite.infra.tracklayout.LayoutKmPostService
import fi.fta.geoviite.infra.tracklayout.LayoutRowVersion
import fi.fta.geoviite.infra.tracklayout.LayoutState
import fi.fta.geoviite.infra.tracklayout.LayoutStateCategory
import fi.fta.geoviite.infra.tracklayout.LayoutSwitch
import fi.fta.geoviite.infra.tracklayout.LayoutSwitchDao
import fi.fta.geoviite.infra.tracklayout.LayoutSwitchService
import fi.fta.geoviite.infra.tracklayout.LayoutTrackNumber
import fi.fta.geoviite.infra.tracklayout.LayoutTrackNumberDao
import fi.fta.geoviite.infra.tracklayout.LayoutTrackNumberService
import fi.fta.geoviite.infra.tracklayout.LocationTrack
import fi.fta.geoviite.infra.tracklayout.LocationTrackDao
import fi.fta.geoviite.infra.tracklayout.LocationTrackDescriptionStructure
import fi.fta.geoviite.infra.tracklayout.LocationTrackDescriptionSuffix
import fi.fta.geoviite.infra.tracklayout.LocationTrackNameFreeTextPart
import fi.fta.geoviite.infra.tracklayout.LocationTrackNamingScheme
import fi.fta.geoviite.infra.tracklayout.LocationTrackService
import fi.fta.geoviite.infra.tracklayout.LocationTrackState
import fi.fta.geoviite.infra.tracklayout.LocationTrackType
import fi.fta.geoviite.infra.tracklayout.OperationalPoint
import fi.fta.geoviite.infra.tracklayout.OperationalPointDao
import fi.fta.geoviite.infra.tracklayout.OperationalPointName
import fi.fta.geoviite.infra.tracklayout.OperationalPointOrigin
import fi.fta.geoviite.infra.tracklayout.OperationalPointRinfType
import fi.fta.geoviite.infra.tracklayout.OperationalPointService
import fi.fta.geoviite.infra.tracklayout.OperationalPointState
import fi.fta.geoviite.infra.tracklayout.TmpLocationTrackGeometry
import fi.fta.geoviite.infra.tracklayout.TmpReferenceLineGeometry
import fi.fta.geoviite.infra.tracklayout.asMainDraft
import fi.fta.geoviite.infra.tracklayout.combineEdges
import fi.fta.geoviite.infra.tracklayout.createMainContext
import fi.fta.geoviite.infra.tracklayout.edge
import fi.fta.geoviite.infra.tracklayout.kmPost
import fi.fta.geoviite.infra.tracklayout.kmPostGkLocation
import fi.fta.geoviite.infra.tracklayout.locationTrack
import fi.fta.geoviite.infra.tracklayout.operationalPoint
import fi.fta.geoviite.infra.tracklayout.ratkoOperationalPoint
import fi.fta.geoviite.infra.tracklayout.referenceLineGeometry
import fi.fta.geoviite.infra.tracklayout.segment
import fi.fta.geoviite.infra.tracklayout.someOid
import fi.fta.geoviite.infra.tracklayout.switch
import fi.fta.geoviite.infra.tracklayout.switchJoint
import fi.fta.geoviite.infra.tracklayout.switchLinkYV
import fi.fta.geoviite.infra.tracklayout.trackGeometry
import fi.fta.geoviite.infra.tracklayout.trackGeometryOfSegments
import fi.fta.geoviite.infra.tracklayout.trackNameStructure
import fi.fta.geoviite.infra.tracklayout.trackNumber
import fi.fta.geoviite.infra.tracklayout.verticalEdge
import fi.fta.geoviite.infra.util.FileName
import fi.fta.geoviite.infra.util.queryOne
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

@ActiveProfiles("dev", "test")
@SpringBootTest
class RatkoServiceIT
@Autowired
constructor(
    val trackNumberService: LayoutTrackNumberService,
    val locationTrackService: LocationTrackService,
    val locationTrackDao: LocationTrackDao,
    val alignmentDao: LayoutAlignmentDao,
    val ratkoService: RatkoService,
    val ratkoOperationalPointDao: RatkoOperationalPointDao,
    val operationalPointService: OperationalPointService,
    val operationalPointDao: OperationalPointDao,
    val layoutTrackNumberDao: LayoutTrackNumberDao,
    val publicationService: PublicationService,
    val switchService: LayoutSwitchService,
    val switchDao: LayoutSwitchDao,
    val kmPostService: LayoutKmPostService,
    val kmPostDao: LayoutKmPostDao,
    val fakeRatkoService: FakeRatkoService,
    val geometryDao: GeometryDao,
    val publicationDao: PublicationDao,
    val splitDao: SplitDao,
    val splitService: SplitService,
    val splitTestDataService: SplitTestDataService,
    val layoutDesignDao: LayoutDesignDao,
    val publicationTestSupportService: PublicationTestSupportService,
    val ratkoTestService: RatkoTestService,
    val ratkoPushDao: RatkoPushDao,
) : DBTestBase() {

    @BeforeEach
    fun cleanup() {
        val sql =
            """
            truncate publication.publication,
                     integrations.lock,
                     layout.track_number_id,
                     layout.location_track_id,
                     layout.switch_id,
                     integrations.ratko_operational_point,
                     integrations.ratko_operational_point_version,
                     layout.operational_point_id,
                     layout.operational_point_version,
                     layout.design
              cascade;
            """
                .trimIndent()
        jdbc.execute(sql) { it.execute() }
        jdbc.execute("update integrations.ratko_push set status = 'SUCCESSFUL' where status != 'SUCCESSFUL'") {
            it.execute()
        }
    }

    lateinit var fakeRatko: FakeRatko

    @BeforeEach
    fun startServer() {
        fakeRatko = fakeRatkoService.start()
        fakeRatko.isOnline()
    }

    @AfterEach
    fun stopServer() {
        fakeRatko.stop()
    }

    @Test
    fun startRatkoPublish() {
        ratkoService.pushChangesToRatko(LayoutBranch.main)
    }

    @Test
    fun testChangeSet() {
        val locationTrackGeometry = trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(10.0, 10.0)))
        val trackNumber = trackNumber(testDBService.getUnusedTrackNumber(), draft = false)
        val trackNumberId =
            layoutTrackNumberDao
                .save(trackNumber, referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 10.0))))
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, someOid())
        val official =
            locationTrackDao.save(locationTrack(trackNumberId = trackNumberId, draft = false), locationTrackGeometry)
        val oid = Oid<LocationTrack>("1.2.3.4.5")
        locationTrackDao.insertExternalId(official.id, LayoutBranch.main, oid)
        val draft =
            locationTrackService.getOrThrow(MainLayoutContext.draft, official.id).let { orig ->
                orig.copy(name = AlignmentName("${orig.name}-draft"))
            }
        locationTrackService.saveDraft(LayoutBranch.main, draft, locationTrackGeometry)
        fakeRatko.hasLocationTrack(ratkoLocationTrack(id = oid.toString()))
        publishAndPush(locationTracks = listOf(official.id))
    }

    @Test
    fun pushNewTrackNumber() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val originalTrackNumber =
            layoutTrackNumberDao.save(
                trackNumber(trackNumber, description = "augh", draft = true),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )

        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.2.3.4.5"))
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))

        val pushedRouteNumber = fakeRatko.getPushedRouteNumber(Oid("1.2.3.4.5"))
        assertEquals(trackNumber.value, pushedRouteNumber[0].name)
        assertEquals("augh", pushedRouteNumber[0].description)
        assertEquals(RatkoRouteNumberStateType.VALID, pushedRouteNumber[0].state.name)
    }

    @Test
    fun updateTrackNumber() {
        val originalTrackNumber = establishedTrackNumber()
        val newTrackNumber = testDBService.getUnusedTrackNumber()
        trackNumberService.update(
            LayoutBranch.main,
            originalTrackNumber.id,
            TrackNumberSaveRequest(
                newTrackNumber,
                TrackNumberDescription("aoeu"),
                LayoutState.IN_USE,
                TrackMeter("0123+0000.000"),
            ),
        )
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))
        val pushedRouteNumber = fakeRatko.getPushedRouteNumber(originalTrackNumber.externalId)
        assertEquals(newTrackNumber.value, pushedRouteNumber[0].name)
        assertEquals("aoeu", pushedRouteNumber[0].description)
        assertEquals(RatkoRouteNumberStateType.VALID, pushedRouteNumber[0].state.name)
    }

    @Test
    fun deleteTrackNumber() {
        val trackNumber = establishedTrackNumber()
        trackNumberService.update(
            LayoutBranch.main,
            trackNumber.id,
            TrackNumberSaveRequest(
                trackNumber.trackNumberObject.number,
                TrackNumberDescription("augh"),
                LayoutState.DELETED,
                TrackMeter("0123+0000.000"),
            ),
        )
        publishAndPush(trackNumbers = listOf(trackNumber.id))
        val pushedRouteNumber = fakeRatko.getPushedRouteNumber(trackNumber.externalId)
        assertEquals(RatkoRouteNumberStateType.NOT_VALID, pushedRouteNumber[0].state.name)
    }

    @Test
    fun pushAndDeleteLocationTrack() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val locationTrackOriginal =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    state = LocationTrackState.BUILT,
                    draft = true,
                ),
                trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        fakeRatko.hostCreatedLocationTrack("2.3.4.5.6")
        val officialVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.official, locationTrackOriginal.id)
        val createdPush = fakeRatko.getLastCreatedLocationTrack("2.3.4.5.6")!!
        assertEquals("abcde", createdPush.name)
        assertEquals("cdefg", createdPush.description)
        assertEquals(RatkoAssetState.BUILT.name, createdPush.state.name)
        assertEquals(RatkoLocationTrackType.CHORD.name, createdPush.type.name)

        locationTrackService.saveDraft(
            LayoutBranch.main,
            locationTrackDao.fetch(officialVersion).copy(state = LocationTrackState.DELETED),
            alignmentDao.fetch(officialVersion),
        )
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))

        assertEquals(listOf(""), fakeRatko.getLocationTrackPointDeletions("2.3.4.5.6"))
        val deletedPush = fakeRatko.getLastUpdatedLocationTrack("2.3.4.5.6")!!
        assertEquals(RatkoLocationTrackState.DELETED.name, deletedPush.state.name)
    }

    @Test
    fun modifyLocationTrackProperties() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val locationTrackOriginal =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    draft = true,
                ),
                trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        fakeRatko.hostCreatedLocationTrack("2.3.4.5.6")
        val officialVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.official, locationTrackOriginal.id)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            asMainDraft(
                locationTrackDao
                    .fetch(officialVersion)
                    .copy(
                        descriptionStructure =
                            LocationTrackDescriptionStructure(
                                LocationTrackDescriptionBase("aoeu"),
                                LocationTrackDescriptionSuffix.NONE,
                            ),
                        nameStructure = trackNameStructure("uuba aaba"),
                        type = LocationTrackType.MAIN,
                    )
            ),
            alignmentDao.fetch(officialVersion),
        )
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        val pushed = fakeRatko.getLastUpdatedLocationTrack("2.3.4.5.6")!!
        val createdPoints = fakeRatko.getCreatedLocationTrackPoints("2.3.4.5.6")
        val updatedPoints = fakeRatko.getUpdatedLocationTrackPoints("2.3.4.5.6")
        val deletedPoints = fakeRatko.getLocationTrackPointDeletions("2.3.4.5.6")
        assertEquals("aoeu", pushed.description)
        assertEquals("uuba aaba", pushed.name)
        assertEquals(RatkoLocationTrackType.MAIN, pushed.type)
        assertEquals(1, createdPoints.size)
        assertEquals(9, createdPoints[0].size)
        assertEquals(listOf<List<RatkoPoint>>(), updatedPoints)
        assertEquals(listOf<String>(), deletedPoints)
    }

    @Test
    fun lengthenLocationTrack() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val locationTrackOriginal =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    draft = true,
                ),
                trackGeometryOfSegments(segment(Point(4.0, 0.0), Point(6.0, 0.0))),
            )
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        fakeRatko.hostCreatedLocationTrack("2.3.4.5.6")
        val officialVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.official, locationTrackOriginal.id)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            asMainDraft(locationTrackDao.fetch(officialVersion)),
            trackGeometryOfSegments(segment(Point(2.0, 0.0), Point(8.0, 0.0))),
        )
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        val createdPoints = fakeRatko.getCreatedLocationTrackPoints("2.3.4.5.6")
        val updatedPoints = fakeRatko.getUpdatedLocationTrackPoints("2.3.4.5.6")
        assertEquals(1, createdPoints.size)
        assertEquals(1, createdPoints[0].size)
        assertEquals(5, createdPoints[0][0].kmM.meters.intValueExact())
        assertEquals((3..7).toList(), updatedPoints[0].map { p -> p.kmM.meters.intValueExact() })
    }

    @Test
    fun shortenLocationTrack() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val locationTrackOriginal =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    draft = true,
                ),
                trackGeometryOfSegments(segment(Point(2.0, 0.0), Point(8.0, 0.0))),
            )
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        fakeRatko.hostCreatedLocationTrack("2.3.4.5.6")
        val officialVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.official, locationTrackOriginal.id)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            asMainDraft(locationTrackDao.fetch(officialVersion)),
            trackGeometryOfSegments(segment(Point(4.0, 0.0), Point(6.0, 0.0))),
        )
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        val createdPoints = fakeRatko.getCreatedLocationTrackPoints("2.3.4.5.6")
        val updatedPoints = fakeRatko.getUpdatedLocationTrackPoints("2.3.4.5.6")
        assertEquals(1, updatedPoints.size)
        assertEquals(1, updatedPoints[0].size)
        assertEquals(5, updatedPoints[0][0].kmM.meters.intValueExact())
        assertEquals((3..7).toList(), createdPoints[0].map { p -> p.kmM.meters.intValueExact() })
    }

    @Test
    fun alterLocationTrackGeometry() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val locationTrackOriginal =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    draft = true,
                ),
                trackGeometryOfSegments(
                    segment(Point(0.0, 0.0), Point(1.0, 0.0), Point(5.0, 3.0), Point(9.0, 0.0), Point(10.0, 0.0))
                ),
            )
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        fakeRatko.hostCreatedLocationTrack("2.3.4.5.6")
        val officialVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.official, locationTrackOriginal.id)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            asMainDraft(locationTrackDao.fetch(officialVersion)),
            trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
        )
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        val createdPoints = fakeRatko.getCreatedLocationTrackPoints("2.3.4.5.6")
        val updatedPoints = fakeRatko.getUpdatedLocationTrackPoints("2.3.4.5.6")
        assertEquals(1, updatedPoints.size)
        assertEquals(9, createdPoints[0].size)
        assertEquals(9, updatedPoints[0].size)
        (0..8).forEach { i ->
            assertEquals(
                createdPoints[0][i].geometry!!.coordinates[0],
                updatedPoints[0][i].geometry!!.coordinates[0],
                0.00001,
            )
        }
        assertTrue(createdPoints[0].subList(1, 8).all { p -> p.geometry!!.coordinates[1] > 0.0 })
        assertEquals(List(9) { 0.0 }, updatedPoints[0].map { p -> p.geometry!!.coordinates[1] })
    }

    @Test
    fun `push new deleted location track without points`() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val locationTrackOriginal =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    draft = true,
                    state = LocationTrackState.DELETED,
                ),
                trackGeometryOfSegments(
                    segment(Point(0.0, 0.0), Point(1.0, 0.0), Point(5.0, 3.0), Point(9.0, 0.0), Point(10.0, 0.0))
                ),
            )
        fakeRatko.acceptsNewLocationTrackWithoutPointsGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
        fakeRatko.hostLocationTrackOid("2.3.4.5.6")
        val officialVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.official, locationTrackOriginal.id)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            asMainDraft(locationTrackDao.fetch(officialVersion)),
            trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
        )
        publishAndPush(locationTracks = listOf(locationTrackOriginal.id))
    }

    @Test
    fun pushLocationTrackMetadata() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.2.3.4.5"))

        val planVersion =
            geometryDao.insertPlan(
                plan(
                    trackNumber,
                    srid = Srid(3879),
                    measurementMethod = MeasurementMethod.OFFICIALLY_MEASURED_GEODETICALLY,
                    quality = PlanQuality.PLAN,
                    planTime = Instant.parse("2018-11-30T18:35:24.00Z"),
                    alignments = listOf(geometryAlignment(name = "geo name", elements = listOf(lineFromOrigin(1.0)))),
                ),
                InfraModelFile(FileName("foobar"), "<a></a>"),
                null,
            )
        val plan = geometryDao.fetchPlan(planVersion)

        val locationTrack =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(
                    trackNumberId,
                    name = "abcde",
                    description = "cdefg",
                    type = LocationTrackType.CHORD,
                    draft = true,
                ),
                trackGeometryOfSegments(
                    segment(Point(2.0, 0.0), Point(8.0, 0.0), sourceId = plan.alignments[0].elements[0].id)
                ),
            )
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(locationTracks = listOf(locationTrack.id))
        val metadata = fakeRatko.getPushedMetadata(locationTrackOid = "2.3.4.5.6")

        val props = metadata[0].properties
        fun prop(name: String) = props.find { p -> p.name == name }!!
        assertEquals("foobar", prop("filename").stringValue)
        assertEquals(
            RatkoMeasurementMethod.OFFICIALLY_MEASURED_GEODETICALLY.value,
            prop("measurement_method").enumValue,
        )
        assertEquals(2018, prop("created_year").integerValue)
        assertEquals("EPSG:3879", prop("original_crs").stringValue)
        assertEquals("geo name", prop("alignment").stringValue)
    }

    @Test
    fun pushTwoTrackNumbers() {
        val trackNumber1 = testDBService.getUnusedTrackNumber()
        val trackNumber1Version =
            trackNumberService.saveDraft(
                LayoutBranch.main,
                trackNumber(trackNumber1, draft = true),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )
        val trackNumber2 = testDBService.getUnusedTrackNumber()
        val trackNumber2Version =
            trackNumberService.saveDraft(
                LayoutBranch.main,
                trackNumber(trackNumber2, draft = true),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )

        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("2.3.4.5.6", "3.4.5.6.7"))
        publishAndPush(trackNumbers = listOf(trackNumber1Version.id, trackNumber2Version.id))
        val pushedRouteNumber1 = fakeRatko.getPushedRouteNumber(Oid("2.3.4.5.6"))
        val pushedRouteNumber2 = fakeRatko.getPushedRouteNumber(Oid("3.4.5.6.7"))
        assertEquals(trackNumber1.value, pushedRouteNumber1[0].name)
        assertEquals(trackNumber2.value, pushedRouteNumber2[0].name)
    }

    @Test
    fun lengthenReferenceLine() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val originalTrackNumber =
            layoutTrackNumberDao.save(
                trackNumber(trackNumber, description = "augh", draft = true),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )

        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.2.3.4.5"))
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))
        trackNumberService.saveDraft(
            LayoutBranch.main,
            mainOfficialContext.fetch<LayoutTrackNumber>(originalTrackNumber.id)!!,
            referenceLineGeometry(segment(Point(0.0, 0.0), Point(20.0, 0.0))),
        )
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))
        val pushedPoints = fakeRatko.getCreatedRouteNumberPoints("1.2.3.4.5")
        assertEquals(9, pushedPoints[0].size)
        assertEquals(19, pushedPoints[1].size)
        assertEquals(
            pushedPoints[0].map { p -> p.geometry?.coordinates },
            pushedPoints[1].take(9).map { p -> p.geometry?.coordinates },
        )
        assertEquals((1..19).toList(), pushedPoints[1].map { p -> p.kmM.meters.toInt() })
    }

    @Test
    fun shortenReferenceLine() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val originalTrackNumber =
            trackNumberService.saveDraft(
                LayoutBranch.main,
                trackNumber(trackNumber, description = "augh", draft = true),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )

        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.2.3.4.5"))
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))
        fakeRatko.hasRouteNumber(ratkoRouteNumber("1.2.3.4.5"))
        trackNumberService.saveDraft(
            LayoutBranch.main,
            mainOfficialContext.fetch<LayoutTrackNumber>(originalTrackNumber.id)!!,
            referenceLineGeometry(segment(Point(0.0, 0.0), Point(5.0, 0.0))),
        )
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))
        val pushedPoints = fakeRatko.getCreatedRouteNumberPoints("1.2.3.4.5")
        val updatedPoints = fakeRatko.getUpdatedRouteNumberPoints("1.2.3.4.5")
        val deletions = fakeRatko.getRouteNumberPointDeletions("1.2.3.4.5")
        assertEquals(9, pushedPoints[0].size)
        assertEquals(4, updatedPoints[0].size)
        assertEquals(
            pushedPoints[0].take(4).map { p -> p.geometry?.coordinates },
            updatedPoints[0].map { p -> p.geometry?.coordinates },
        )
        assertEquals(RatkoPointStates.VALID, pushedPoints[0].map { p -> p.state?.name }.distinct().single())
        assertEquals(RatkoPointStates.VALID, updatedPoints[0].map { p -> p.state?.name }.distinct().single())
        assertEquals(listOf("0000"), deletions)
    }

    @Test
    fun changeReferenceLineGeometry() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val originalTrackNumber =
            trackNumberService.saveDraft(
                LayoutBranch.main,
                trackNumber(trackNumber, description = "augh", draft = true),
                referenceLineGeometry(
                    segment(
                        Point(0.0, 0.0),
                        Point(10.0, 0.0),
                        Point(20.0, 1.0), // reference line has bump
                        Point(30.0, 0.0),
                        Point(40.0, 0.0),
                    )
                ),
            )
        val locationTrackDaoResponse =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(originalTrackNumber.id, draft = true),
                trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(40.0, 0.0))),
            )

        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.2.3.4.5"))
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.3.4.5.6")
        publishAndPush(
            trackNumbers = listOf(originalTrackNumber.id),
            locationTracks = listOf(locationTrackDaoResponse.id),
        )
        fakeRatko.hasRouteNumber(ratkoRouteNumber("1.2.3.4.5"))
        fakeRatko.hostCreatedLocationTrack("2.3.4.5.6")
        trackNumberService.saveDraft(
            LayoutBranch.main,
            mainOfficialContext.fetch<LayoutTrackNumber>(originalTrackNumber.id)!!,
            referenceLineGeometry(segment(Point(0.0, 0.0), Point(40.0, 0.0))),
        )
        publishAndPush(
            // not publishing a change to location track, but we want to update its points anyway
            // due to reference line
            // geometry change
            trackNumbers = listOf(originalTrackNumber.id)
        )
        val updatedOnTrack = fakeRatko.getUpdatedLocationTrackPoints("2.3.4.5.6")
        val createdOnTrack = fakeRatko.getCreatedLocationTrackPoints("2.3.4.5.6")
        // bump in reference line was after 10 m, so the addresses of the first 9 points (separate
        // of start point) on
        // the track don't move, but the rest do
        assertEquals(40, createdOnTrack[0].size)
        assertEquals(39, updatedOnTrack[0].size)
        assertEquals(
            createdOnTrack[0].take(9).map { p -> p.geometry?.coordinates?.get(0) },
            updatedOnTrack[0].take(9).map { p -> p.geometry?.coordinates?.get(0) },
        )
        (10..38).forEach { i ->
            assertNotEquals(
                createdOnTrack[0][i].geometry?.coordinates?.get(0),
                updatedOnTrack[0][i].geometry?.coordinates?.get(0),
            )
        }
    }

    @Test
    fun `push new deleted track number and reference line without points`() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val originalTrackNumber =
            trackNumberService.saveDraft(
                LayoutBranch.main,
                trackNumber(trackNumber, description = "augh", draft = true, state = LayoutState.DELETED),
                referenceLineGeometry(
                    segment(
                        Point(0.0, 0.0),
                        Point(10.0, 0.0),
                        Point(20.0, 1.0), // reference line has bump
                        Point(30.0, 0.0),
                        Point(40.0, 0.0),
                    )
                ),
            )

        fakeRatko.acceptsNewRouteNumbersWithoutPointsGivingThemOids(listOf("1.2.3.4.5"))
        publishAndPush(trackNumbers = listOf(originalTrackNumber.id))
        fakeRatko.hasRouteNumber(ratkoRouteNumber("1.2.3.4.5"))
    }

    @Test
    fun removeKmPostBeforeSwitch() {
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberId =
            layoutTrackNumberDao
                .save(
                    trackNumber(trackNumber, description = "augh", draft = false),
                    referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
                )
                .id
        layoutTrackNumberDao.insertExternalId(trackNumberId, LayoutBranch.main, Oid("1.1.1.1.1"))

        val kmPost1 =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumberId, KmNumber(1), kmPostGkLocation(2.0, 0.0), draft = true),
            )
        val kmPost2 =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumberId, KmNumber(2), kmPostGkLocation(4.0, 0.0), draft = true),
            )

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumberId)
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")
        fakeRatko.hasRouteNumber(ratkoRouteNumber("1.1.1.1.1"))

        publishAndPush(
            locationTracks = listOf(throughTrack.id, branchingTrack.id),
            switches = listOf(switch.id),
            kmPosts = listOf(kmPost1.id, kmPost2.id),
        )

        kmPostService.saveDraft(
            LayoutBranch.main,
            asMainDraft(kmPostDao.getOrThrow(MainLayoutContext.official, kmPost2.id)).copy(state = LayoutState.DELETED),
        )
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::hostCreatedLocationTrack)
        fakeRatko.hostCreatedSwitch("3.4.5.6.7")

        publishAndPush(kmPosts = listOf(kmPost2.id))

        val switchLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7")
        val createPush = switchLocations.first().let(::sortRatkoSwitchLocationsByTrack)
        val updatePush = switchLocations.last().let(::sortRatkoSwitchLocationsByTrack)

        // switch was originally after kmPost2, but it got removed and then we pushed again. kmPost2 was at m=4, while
        // throughTrack's non-math joints are at 0 and 9.5, branchingTrack's at 0 and 7.5. Existing unchanged locations
        // at 0 get re-pushed.
        assertEquals(
            listOf(listOf("0000+0000", "0002+0005.5"), listOf("0000+0000", "0002+0003.5")),
            createPush.map { track -> track.nodecollection.nodes.map { joint -> joint.point.kmM.toString() } },
        )
        assertEquals(
            listOf(listOf("0000+0000"), listOf("0001+0007.5"), listOf("0000+0000"), listOf("0001+0005.5")),
            updatePush.map { track -> track.nodecollection.nodes.map { joint -> joint.point.kmM.toString() } },
        )
    }

    private fun sortRatkoSwitchLocationsByTrack(locations: List<RatkoAssetLocation>) = locations.sortedBy {
        it.nodecollection.nodes.first().point.locationtrack.toString()
    }

    @Test
    fun removeLocationTrackWithSwitch() {
        val trackNumber = establishedTrackNumber()
        val kmPost1 =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumber.id, KmNumber(1), kmPostGkLocation(2.0, 0.0), draft = true),
            )
        val kmPost2 =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumber.id, KmNumber(2), kmPostGkLocation(4.0, 0.0), draft = true),
            )

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")

        publishAndPush(
            locationTracks = listOf(throughTrack.id, branchingTrack.id),
            switches = listOf(switch.id),
            kmPosts = listOf(kmPost1.id, kmPost2.id),
        )
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::hostCreatedLocationTrack)
        locationTrackService.updateState(LayoutBranch.main, throughTrack.id, LocationTrackState.DELETED)
        publishAndPush(locationTracks = listOf(throughTrack.id))
        val pushedSwitchLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7")

        val createPush = pushedSwitchLocations.first().let(::sortRatkoSwitchLocationsByTrack)
        assertEquals(2, createPush.size)
        assertEquals(
            listOf(listOf("JOINT_A", "JOINT_B"), listOf("JOINT_A", "JOINT_C")),
            createPush.map { track -> track.nodecollection.nodes.map { node -> node.nodeType.name } },
        )
        val updatePush = pushedSwitchLocations.last()
        assertEquals(0, updatePush.size)
    }

    @Test
    fun modifySwitchJointPositionAccuracy() {
        val trackNumber = establishedTrackNumber()
        val kmPost1 =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumber.id, KmNumber(1), kmPostGkLocation(2.0, 0.0), draft = true),
            )
        val kmPost2 =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumber.id, KmNumber(2), kmPostGkLocation(4.0, 0.0), draft = true),
            )

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")

        publishAndPush(
            locationTracks = listOf(throughTrack.id, branchingTrack.id),
            switches = listOf(switch.id),
            kmPosts = listOf(kmPost1.id, kmPost2.id),
        )
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::hostCreatedLocationTrack)
        fakeRatko.hostCreatedSwitch("3.4.5.6.7")

        val officialSwitchVersion = switchDao.fetchVersionOrThrow(MainLayoutContext.official, switch.id)
        val officialSwitch = switchDao.fetch(officialSwitchVersion)
        switchService.saveDraft(
            LayoutBranch.main,
            officialSwitch.copy(
                joints =
                    officialSwitch.joints.map { j -> j.copy(locationAccuracy = LocationAccuracy.GEOMETRY_CALCULATED) }
            ),
        )
        publishAndPush(switches = listOf(switch.id))
        val pushedSwitchGeoms = fakeRatko.getPushedSwitchGeometries("3.4.5.6.7")
        assertEquals(
            (0 until 4).toList().map { "OFFICIALLY MEASURED GEODETICALLY" },
            pushedSwitchGeoms[0].map { geom -> geom.assetGeomAccuracyType.value },
        )
        assertEquals(
            (0 until 4).toList().map { "GEOMETRY CALCULATED" },
            pushedSwitchGeoms[1].map { geom -> geom.assetGeomAccuracyType.value },
        )
    }

    @Test
    fun pushSwitch() {
        val trackNumber = establishedTrackNumber()

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id, "TV123")

        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")

        publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        val switchLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7")[0].let(::sortRatkoSwitchLocationsByTrack)

        assertEquals(
            listOf(listOf(0.0, 9.5), listOf(0.0, 7.5)),
            switchLocations.map { l -> l.nodecollection.nodes.map { p -> p.point.kmM.meters.toDouble() } },
        )
        assertEquals(
            listOf(
                listOf(RatkoNodeType.JOINT_A, RatkoNodeType.JOINT_B),
                listOf(RatkoNodeType.JOINT_A, RatkoNodeType.JOINT_C),
            ),
            switchLocations.map { l -> l.nodecollection.nodes.map { n -> n.nodeType } },
        )
        assertEquals(
            listOf(listOf("1.2.3.4.5", "1.2.3.4.5"), listOf("2.3.4.5.6", "2.3.4.5.6")),
            switchLocations.map { push -> push.nodecollection.nodes.map { n -> n.point.locationtrack!!.toString() } },
        )
        assertEquals(
            trackNumber.externalId.toString(),
            switchLocations
                .map { s -> s.nodecollection.nodes.first().point.routenumber!!.toString() }
                .distinct()
                .single(),
        )
        assertEquals(listOf(1, 2), switchLocations.map { s -> s.priority })
        val pushedSwitch = fakeRatko.getLastCreatedSwitch("3.4.5.6.7")!!
        fun prop(name: String) = pushedSwitch.properties!!.find { p -> p.name == name }!!
        assertEquals("TV123", prop("name").stringValue)
        assertEquals("TV123", prop("turnout_id").stringValue)
    }

    @Test
    fun `push new deleted switch without data`() {
        val trackNumber = establishedTrackNumber()

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id, "TV123")

        // establish switch as existing with one publication, then delete it in another, so both
        // publications validate but the integration has to contend with pushing an already-deleted
        // switch
        publicationTestSupportService.publish(
            LayoutBranch.main,
            publicationRequestIds(
                locationTracks = listOf(throughTrack.id, branchingTrack.id),
                switches = listOf(switch.id),
            ),
        )
        mainDraftContext.save(switchDao.fetch(switch).copy(stateCategory = LayoutStateCategory.NOT_EXISTING))
        detachSwitchesFromTrack(throughTrack.id)
        detachSwitchesFromTrack(branchingTrack.id)

        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchWithoutDataGivingItOid("3.4.5.6.7")

        publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
    }

    @Test
    fun moveSwitch() {
        val trackNumber = establishedTrackNumber()

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)

        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")

        publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        fakeRatko.hasSwitch(fakeRatko.getLastCreatedSwitch("3.4.5.6.7")!!)
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::hostCreatedLocationTrack)

        detachSwitchesFromTrack(throughTrack.id)
        detachSwitchesFromTrack(branchingTrack.id)

        val differentThroughTrack =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(trackNumber.id, draft = true),
                trackGeometry(
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 5),
                        segments = listOf(segment(Point(0.0, 10.0), Point(5.0, 10.0))),
                    ),
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 5),
                        endInnerSwitch = switchLinkYV(switch.id, 2),
                        segments = listOf(segment(Point(5.0, 10.0), Point(10.0, 10.0))),
                    ),
                ),
            )
        val differentBranchingTrack =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(trackNumber.id, draft = true),
                trackGeometry(
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 3),
                        segments =
                            listOf(
                                segment(Point(5.0, 10.0), Point(7.5, 10.5)),
                                segment(Point(7.5, 10.5), Point(10.0, 11.0)),
                            ),
                    )
                ),
            )
        listOf("4.4.4.4.4", "5.5.5.5.5").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        publishAndPush(locationTracks = listOf(differentThroughTrack.id, differentBranchingTrack.id))
        val switchLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7")
        val initialPush = switchLocations.first().let(::sortRatkoSwitchLocationsByTrack)
        val updatePush = switchLocations.last().let(::sortRatkoSwitchLocationsByTrack)

        assertEquals(
            listOf(
                listOf(RatkoNodeType.JOINT_A, RatkoNodeType.JOINT_B),
                listOf(RatkoNodeType.JOINT_A, RatkoNodeType.JOINT_C),
            ),
            initialPush.map { location -> location.nodecollection.nodes.map { n -> n.nodeType } },
        )

        assertEquals(
            listOf(
                listOf(RatkoNodeType.JOINT_A, RatkoNodeType.JOINT_B),
                listOf(RatkoNodeType.JOINT_A, RatkoNodeType.JOINT_C),
            ),
            updatePush.map { location -> location.nodecollection.nodes.map { n -> n.nodeType } },
        )

        assertEquals(
            listOf(listOf("1.2.3.4.5", "1.2.3.4.5"), listOf("2.3.4.5.6", "2.3.4.5.6")),
            initialPush.map { location -> location.nodecollection.nodes.map { n -> n.point.locationtrack.toString() } },
        )
        assertEquals(
            listOf(listOf("4.4.4.4.4", "4.4.4.4.4"), listOf("5.5.5.5.5", "5.5.5.5.5")),
            updatePush.map { location -> location.nodecollection.nodes.map { n -> n.point.locationtrack.toString() } },
        )
    }

    /**
     * Setup a switch and tracks such that:
     * - throughTrack has joint sequence 1,5,2 at positions (0, 0), (5, 0), (9.5, 0)
     * - branchingTrack has joint sequence 1,3 at positions (0, 0), (7.5, 0.5)
     */
    private fun setupDraftSwitchAndLocationTracks(
        trackNumberId: IntId<LayoutTrackNumber>,
        switchName: String = "TV123",
        switchStateCategory: LayoutStateCategory = LayoutStateCategory.EXISTING,
    ): Triple<LayoutRowVersion<LayoutSwitch>, LayoutRowVersion<LocationTrack>, LayoutRowVersion<LocationTrack>> {
        val switch =
            switchService.saveDraft(
                LayoutBranch.main,
                switch(
                    name = switchName,
                    joints =
                        listOf(
                            switchJoint(124)
                                .copy(
                                    number = JointNumber(1),
                                    locationAccuracy = LocationAccuracy.OFFICIALLY_MEASURED_GEODETICALLY,
                                ),
                            switchJoint(125)
                                .copy(
                                    number = JointNumber(3),
                                    locationAccuracy = LocationAccuracy.OFFICIALLY_MEASURED_GEODETICALLY,
                                ),
                            switchJoint(126)
                                .copy(
                                    number = JointNumber(5),
                                    locationAccuracy = LocationAccuracy.OFFICIALLY_MEASURED_GEODETICALLY,
                                ),
                            switchJoint(127)
                                .copy(
                                    number = JointNumber(2),
                                    locationAccuracy = LocationAccuracy.OFFICIALLY_MEASURED_GEODETICALLY,
                                ),
                        ),
                    draft = true,
                    stateCategory = switchStateCategory,
                ),
            )
        val throughTrack =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(trackNumberId, draft = true),
                trackGeometry(
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 5),
                        segments = listOf(segment(Point(0.0, 0.0), Point(5.0, 0.0))),
                    ),
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 5),
                        endInnerSwitch = switchLinkYV(switch.id, 2),
                        segments = listOf(segment(Point(5.0, 0.0), Point(9.5, 0.0))),
                    ),
                ),
            )
        val branchingTrack =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(trackNumberId, draft = true),
                trackGeometry(
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 3),
                        segments = listOf(segment(Point(0.0, 0.0), Point(7.5, 0.5))),
                    )
                ),
            )

        return Triple(switch, throughTrack, branchingTrack)
    }

    @Test
    fun linkKmPost() {
        val trackNumber =
            layoutTrackNumberDao.save(
                trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )
        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.2.3.4.5"))
        publishAndPush(trackNumbers = listOf(trackNumber.id))
        fakeRatko.hasRouteNumber(ratkoRouteNumber(id = "1.2.3.4.5"))
        val pushedPoints = fakeRatko.getCreatedRouteNumberPoints("1.2.3.4.5")

        val kmPost =
            kmPostService.saveDraft(
                LayoutBranch.main,
                kmPost(trackNumber.id, KmNumber(1), kmPostGkLocation(5.0, 0.0), draft = true),
            )
        publishAndPush(kmPosts = listOf(kmPost.id))
        val deletions = fakeRatko.getRouteNumberPointDeletions("1.2.3.4.5")
        val updatedPoints = fakeRatko.getUpdatedRouteNumberPoints("1.2.3.4.5")
        assertEquals(listOf("0000", "0001"), deletions)
        // km post was placed roughly at meter point, causing updated points' positions to move
        // slightly due to
        // conversion from GK to layout coordinates
        pushedPoints.flatten().zip(updatedPoints.flatten()) { expected, actual ->
            assertEquals(expected.geometry!!.coordinates[0], actual.geometry!!.coordinates[0], 0.000001)
            assertEquals(expected.geometry.coordinates[1], actual.geometry.coordinates[1], 0.000001)
        }
        assertEquals("0000", updatedPoints[0].map { p -> p.kmM.kmNumber.toString() }.distinct().single())
        assertEquals("0001", updatedPoints[1].map { p -> p.kmM.kmNumber.toString() }.distinct().single())
    }

    @Test
    fun pushTrackNumberDeletion() {
        val trackNumber = establishedTrackNumber()
        val (_, existingGeometry) =
            trackNumberService.getWithGeometryOrThrow(mainOfficialContext.context, trackNumber.id)
        trackNumberService.saveDraft(
            LayoutBranch.main,
            trackNumber.trackNumberObject.copy(state = LayoutState.DELETED),
            existingGeometry,
        )

        val originalVersion =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(trackNumber.id, draft = true),
                trackGeometryOfSegments(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )
        val locationTrack = locationTrackDao.fetch(originalVersion)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            locationTrack.copy(state = LocationTrackState.DELETED),
            alignmentDao.fetch(originalVersion),
        )
        val oid: Oid<LocationTrack> = Oid("1.2.3.4.5")
        locationTrackDao.insertExternalId(originalVersion.id, LayoutBranch.main, oid)

        fakeRatko.hasLocationTrack(ratkoLocationTrack(id = oid.toString()))

        publishAndPush(trackNumbers = listOf(trackNumber.id), locationTracks = listOf(originalVersion.id))
        assertEquals(listOf(""), fakeRatko.getRouteNumberPointDeletions(trackNumber.externalId.toString()))
        assertEquals(listOf(""), fakeRatko.getLocationTrackPointDeletions(oid.toString()))
    }

    @Test
    fun avoidPushingShortMetadata() {
        val trackNumber = establishedTrackNumber()
        val plan =
            plan(
                trackNumber.number,
                LAYOUT_SRID,
                // elements don't matter, only the names being different matters since that makes
                // the metadatas distinct
                geometryAlignment(elements = listOf(lineFromOrigin(1.0)), name = "foo"),
                geometryAlignment(elements = listOf(lineFromOrigin(1.0)), name = "bar"),
            )
        val fileContent = "<a></a>"
        val planVersion = geometryDao.insertPlan(plan, InfraModelFile(plan.fileName, fileContent), null)
        val planAlignments = geometryDao.fetchPlan(planVersion).alignments

        val locationTrack =
            locationTrackService.saveDraft(
                LayoutBranch.main,
                locationTrack(trackNumber.id, draft = true),
                trackGeometryOfSegments(
                    segment(Point(0.0, 0.0), Point(5.0, 0.0), sourceId = planAlignments[0].elements[0].id),
                    segment(Point(5.0, 0.0), Point(5.6, 0.0), sourceId = planAlignments[1].elements[0].id),
                ),
            )

        fakeRatko.acceptsNewLocationTrackGivingItOid("1.2.3.4.5")
        publishAndPush(locationTracks = listOf(locationTrack.id))
        val pushedMetadata = fakeRatko.getPushedMetadata(locationTrackOid = "1.2.3.4.5")
        assertEquals(1, pushedMetadata.size)
        val pushedNodes = pushedMetadata[0].locations[0].nodecollection.nodes.toList()
        assertEquals("0000+0000", pushedNodes[0].point.kmM.toString())
        assertEquals("0000+0005", pushedNodes[1].point.kmM.toString())
    }

    @Test
    fun fetchAndFindOperationalPoints() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))

        val kannustamoOperationalPoint =
            ratkoOperationalPoint(
                "1.2.3.4.5",
                name = "Kannustamo",
                abbreviation = "KST",
                uicCode = "123101431",
                type = OperationalPointRatoType.LPO,
                location = Point(100.0, 100.0),
                trackNumberOid = "5.5.5.5.5",
            )
        fakeRatko.hasOperationalPoints(
            listOf(
                ratkoOperationalPoint(
                    "1.2.3.4.6",
                    "Turpeela",
                    trackNumberOid = "5.5.5.5.5",
                    location = Point(10.0, 10.0),
                ),
                kannustamoOperationalPoint,
            )
        )
        ratkoService.updateOperationalPointsFromRatko()

        val pointsFromLayoutTable =
            operationalPointService.list(
                LayoutBranch.main.draft,
                locationBbox = boundingBoxAroundPoint(Point(95.0, 95.0), 10.0),
                ids = null,
            )
        assertEquals(1, pointsFromLayoutTable.size)
        val pointFromLayoutTable = pointsFromLayoutTable[0]
        assertEquals(
            "1.2.3.4.5",
            operationalPointDao.fetchExternalId(LayoutBranch.main, pointFromLayoutTable.id as IntId)?.oid?.toString(),
        )
        assertEquals("Kannustamo", pointFromLayoutTable.name.toString())
        assertEquals("KST", pointFromLayoutTable.abbreviation.toString())
        assertEquals("123101431", pointFromLayoutTable.uicCode.toString())
        assertEquals(OperationalPointRatoType.LPO, pointFromLayoutTable.ratoType)
        assertEquals(Point(100.0, 100.0), pointFromLayoutTable.location)
    }

    @Test
    fun updateOperationalPointsVersioning() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))
        val turpeela = ratkoOperationalPoint("1.2.3.4.6", "Turpeela", trackNumberOid = "5.5.5.5.5")
        val kannustamo = ratkoOperationalPoint("1.2.3.4.5", "Kannustamo", trackNumberOid = "5.5.5.5.5")
        val liukuainen = ratkoOperationalPoint("1.2.3.4.7", "Liukuainen", trackNumberOid = "5.5.5.5.5")

        fakeRatko.hasOperationalPoints(listOf(turpeela, kannustamo, liukuainen))
        ratkoService.updateOperationalPointsFromRatko()
        fakeRatko.hasOperationalPoints(listOf(turpeela.copy(name = OperationalPointName("Turpasauna")), liukuainen))
        ratkoService.updateOperationalPointsFromRatko()
        val pointsFromDatabase = ratkoOperationalPointDao.listLatestVersions()
        assertEquals(3, pointsFromDatabase.size)
        val sortedPoints = pointsFromDatabase.sortedBy { it.point.name.toString() }
        assertEquals(listOf("Kannustamo", "Liukuainen", "Turpasauna"), sortedPoints.map { it.point.name.toString() })
        assertEquals(listOf(true, false, false), sortedPoints.map { it.deleted })
        assertEquals(
            5,
            jdbc.queryOne("""select count(*) as c from integrations.ratko_operational_point_version""") { rs, _ ->
                rs.getInt("c")
            },
        )
    }

    @Test
    fun `should trim surrounding whitespace in operational point name`() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))

        val turpeelaOP =
            ratkoOperationalPoint(
                "1.2.3.4.6",
                " Turpeela  ",
                trackNumberOid = "5.5.5.5.5",
            )

        fakeRatko.hasOperationalPoints(listOf(turpeelaOP))
        ratkoService.updateOperationalPointsFromRatko()

        val pointsFromLayoutTable =
            operationalPointService.list(
                LayoutBranch.main.draft,
                ids = null,
            )
        assertEquals(1, pointsFromLayoutTable.size)
        val pointFromLayoutTable = pointsFromLayoutTable[0]
        assertEquals("Turpeela", pointFromLayoutTable.name.toString())
    }

    @Test
    fun `listLatestVersions returns all points including deleted`() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))
        val alpha = ratkoOperationalPoint("1.2.3.4.1", "Alpha", trackNumberOid = "5.5.5.5.5")
        val beta = ratkoOperationalPoint("1.2.3.4.2", "Beta", trackNumberOid = "5.5.5.5.5")
        val gamma = ratkoOperationalPoint("1.2.3.4.3", "Gamma", trackNumberOid = "5.5.5.5.5")

        ratkoOperationalPointDao.updateOperationalPoints(listOf(alpha, beta, gamma))

        ratkoOperationalPointDao
            .listLatestVersions()
            .sortedBy { it.point.name.toString() }
            .also { versions ->
                assertEquals(3, versions.size)
                assertEquals(listOf("Alpha", "Beta", "Gamma"), versions.map { it.point.name.toString() })
                assertEquals(listOf(1, 1, 1), versions.map { it.version })
                assertEquals(listOf(false, false, false), versions.map { it.deleted })
            }

        ratkoOperationalPointDao.updateOperationalPoints(listOf(alpha, gamma))

        ratkoOperationalPointDao
            .listLatestVersions()
            .sortedBy { it.point.name.toString() }
            .also { versions ->
                assertEquals(3, versions.size)
                assertEquals(listOf("Alpha", "Beta", "Gamma"), versions.map { it.point.name.toString() })
                assertEquals(listOf(false, true, false), versions.map { it.deleted })
                val betaVersion = versions.first { it.point.name.toString() == "Beta" }
                assertEquals(2, betaVersion.version)
            }
    }

    @Test
    fun `operational point that Ratko still returns but cannot be parsed is not deleted`() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))
        val station = ratkoOperationalPoint("1.2.3.4.8", "Station", trackNumberOid = "5.5.5.5.5")

        fakeRatko.hasOperationalPoints(listOf(station))
        ratkoService.updateOperationalPointsFromRatko()

        fakeRatko.hasUnparseableOperationalPoints(listOf(station))
        ratkoService.updateOperationalPointsFromRatko()

        ratkoOperationalPointDao.listLatestVersions().also { versions ->
            assertEquals(1, versions.size)
            assertEquals(false, versions[0].deleted)
            assertEquals(1, versions[0].version)
        }
        operationalPointDao
            .list(mainDraftContext.context, true)
            .filter { it.origin == OperationalPointOrigin.RATKO }
            .also { points ->
                assertEquals(1, points.size)
                assertEquals(OperationalPointState.IN_USE, points.first().state)
            }
    }

    @Test
    fun `deleted operational point is restored when recreated in Ratko`() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))
        val station = ratkoOperationalPoint("1.2.3.4.8", "Station", trackNumberOid = "5.5.5.5.5")

        // Create the point
        fakeRatko.hasOperationalPoints(listOf(station))
        ratkoService.updateOperationalPointsFromRatko()

        operationalPointDao
            .list(mainDraftContext.context, true)
            .filter { it.origin == OperationalPointOrigin.RATKO }
            .also { points ->
                assertEquals(1, points.size)
                assertEquals(OperationalPointState.IN_USE, points.first().state)
                assertEquals(1, points.first().ratkoVersion)
            }

        // Delete the point
        fakeRatko.hasOperationalPoints(emptyList())
        ratkoService.updateOperationalPointsFromRatko()

        operationalPointDao
            .list(mainDraftContext.context, true)
            .filter { it.origin == OperationalPointOrigin.RATKO }
            .also { points ->
                assertEquals(1, points.size)
                assertEquals(OperationalPointState.DELETED, points.first().state)
                assertEquals(2, points.first().ratkoVersion)
            }

        // Recreate the point with different content
        val recreatedStation = station.copy(name = OperationalPointName("Station Reborn"))
        fakeRatko.hasOperationalPoints(listOf(recreatedStation))
        ratkoService.updateOperationalPointsFromRatko()

        operationalPointDao
            .list(mainDraftContext.context, true)
            .filter { it.origin == OperationalPointOrigin.RATKO }
            .also { points ->
                assertEquals(1, points.size)
                assertEquals(OperationalPointState.IN_USE, points.first().state)
                assertEquals(3, points.first().ratkoVersion)
            }
    }

    private data class OperationalPointComparison(
        val name: String,
        val draft: Boolean,
        val version: Int,
        val state: OperationalPointState,
        val ratkoVersion: Int?,
    )

    private fun assertLayoutOperationalTableContent(expected: List<OperationalPointComparison>) =
        assertEquals(
            expected,
            operationalPointDao
                .list(mainDraftContext.context, true)
                .map { op ->
                    OperationalPointComparison(
                        op.name.toString(),
                        op.isDraft,
                        requireNotNull(op.version).version,
                        op.state,
                        op.ratkoVersion,
                    )
                }
                .sortedBy { it.name },
        )

    @Test
    fun `operational point import updates layout table properly`() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))
        val turpeela = ratkoOperationalPoint("1.2.3.4.6", "Turpeela", trackNumberOid = "5.5.5.5.5")
        val kannustamo = ratkoOperationalPoint("1.2.3.4.5", "Kannustamo", trackNumberOid = "5.5.5.5.5")
        val liukuainen = ratkoOperationalPoint("1.2.3.4.7", "Liukuainen", trackNumberOid = "5.5.5.5.5")

        fakeRatko.hasOperationalPoints(listOf(turpeela, kannustamo, liukuainen))
        ratkoService.updateOperationalPointsFromRatko()
        assertLayoutOperationalTableContent(
            listOf(
                OperationalPointComparison("Kannustamo", true, 1, OperationalPointState.IN_USE, 1),
                OperationalPointComparison("Liukuainen", true, 1, OperationalPointState.IN_USE, 1),
                OperationalPointComparison("Turpeela", true, 1, OperationalPointState.IN_USE, 1),
            )
        )

        operationalPointDao.fetchVersions(mainDraftContext.context, false).forEach(mainOfficialContext::moveFrom)

        // rename Turpeela to Turpasauna, delete Kannustamo
        fakeRatko.hasOperationalPoints(listOf(turpeela.copy(name = OperationalPointName("Turpasauna")), liukuainen))
        ratkoService.updateOperationalPointsFromRatko()
        // TestLayoutContext::moveFrom is implemented by inserting the new row and deleting the original, which saves
        // a deletion row in the version table, so draft versions get incremented an extra time
        assertLayoutOperationalTableContent(
            listOf(
                OperationalPointComparison("Kannustamo", true, 3, OperationalPointState.DELETED, 2),
                OperationalPointComparison("Liukuainen", false, 1, OperationalPointState.IN_USE, 1),
                OperationalPointComparison("Turpasauna", true, 3, OperationalPointState.IN_USE, 2),
            )
        )
        operationalPointDao
            .list(mainDraftContext.context, true)
            .filter { it.isDraft }
            .map { it.version!! }
            .forEach(mainOfficialContext::moveFrom)

        // no content changes from Ratko on this update, but fakeRatko#hasOperationalPoints() only supports a single
        // fetch
        fakeRatko.hasOperationalPoints(listOf(turpeela.copy(name = OperationalPointName("Turpasauna")), liukuainen))
        ratkoService.updateOperationalPointsFromRatko()
        // should have no updates now that the official state of everything matched the integration table already
        assertLayoutOperationalTableContent(
            listOf(
                OperationalPointComparison("Kannustamo", false, 2, OperationalPointState.DELETED, 2),
                OperationalPointComparison("Liukuainen", false, 1, OperationalPointState.IN_USE, 1),
                OperationalPointComparison("Turpasauna", false, 2, OperationalPointState.IN_USE, 2),
            )
        )
    }

    @Test
    fun `operational point import does not overwrite changes made in Geoviite`() {
        val trackNumberId =
            trackNumberService
                .saveDraft(
                    LayoutBranch.main,
                    trackNumber(testDBService.getUnusedTrackNumber(), draft = true),
                    TmpReferenceLineGeometry.empty,
                )
                .id
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberId, Oid("5.5.5.5.5"))
        val turpeela = ratkoOperationalPoint("1.2.3.4.6", "Turpeela", trackNumberOid = "5.5.5.5.5")
        val kannustamo = ratkoOperationalPoint("1.2.3.4.5", "Kannustamo", trackNumberOid = "5.5.5.5.5")
        val liukuainen = ratkoOperationalPoint("1.2.3.4.7", "Liukuainen", trackNumberOid = "5.5.5.5.5")
        val surmankaki = ratkoOperationalPoint("1.2.3.4.8", "Surmankäki", trackNumberOid = "5.5.5.5.5")
        fakeRatko.hasOperationalPoints(listOf(turpeela, kannustamo, liukuainen, surmankaki))
        ratkoService.updateOperationalPointsFromRatko()

        // operational points have been imported from Ratko, now users make some changes and publish some of them
        val layoutPoints = operationalPointDao.list(mainDraftContext.context, false)
        mainDraftContext
            .save(
                layoutPoints
                    .find { it.name.toString() == "Kannustamo" }!!
                    .copy(rinfType = OperationalPointRinfType.SMALL_STATION)
            )
            .let(mainOfficialContext::moveFrom)
        mainDraftContext.save(
            layoutPoints
                .find { it.name.toString() == "Turpeela" }!!
                .copy(rinfType = OperationalPointRinfType.FREIGHT_TERMINAL)
        )
        mainDraftContext
            .save(
                layoutPoints
                    .find { it.name.toString() == "Liukuainen" }!!
                    .copy(rinfType = OperationalPointRinfType.SMALL_STATION)
            )
            .let(mainOfficialContext::moveFrom)
        mainDraftContext.save(
            layoutPoints
                .find { it.name.toString() == "Surmankäki" }!!
                .copy(rinfType = OperationalPointRinfType.FREIGHT_TERMINAL)
        )

        fakeRatko.hasOperationalPoints(listOf(turpeela, kannustamo))
        ratkoService.updateOperationalPointsFromRatko()

        // deleted versions retain user-assigned rinf codes
        val afterFirstUpdate = operationalPointDao.list(mainDraftContext.context, true)
        assertEquals(
            OperationalPointRinfType.SMALL_STATION,
            afterFirstUpdate.find { it.name.toString() == "Liukuainen" }?.rinfType,
        )
        assertEquals(
            OperationalPointRinfType.FREIGHT_TERMINAL,
            afterFirstUpdate.find { it.name.toString() == "Surmankäki" }?.rinfType,
        )

        fakeRatko.hasOperationalPoints(
            listOf(
                turpeela.copy(name = OperationalPointName("Turpasauna")),
                kannustamo.copy(name = OperationalPointName("Nujertamo")),
            )
        )
        ratkoService.updateOperationalPointsFromRatko()

        // renamed versions retain user-assigned rinf codes
        val afterSecondUpdate = operationalPointDao.list(mainDraftContext.context, true)
        assertEquals(
            OperationalPointRinfType.FREIGHT_TERMINAL,
            afterSecondUpdate.find { it.name.toString() == "Turpasauna" }?.rinfType,
        )
        assertEquals(
            OperationalPointRinfType.SMALL_STATION,
            afterSecondUpdate.find { it.name.toString() == "Nujertamo" }?.rinfType,
        )
    }

    @Test
    fun `rows removed from Ratko are placed in deleted state even if draft-only`() {
        val externalPointId =
            ratkoTestService.setupRatkoOperationalPoints(ratkoOperationalPoint("1.2.3.4.5", name = "external"))[0]

        val point =
            mainDraftContext
                .save(
                    operationalPoint(
                        contextData = createMainContext(externalPointId, true),
                        origin = OperationalPointOrigin.RATKO,
                        ratkoVersion = 1,
                    )
                )
                .id
        ratkoTestService.updateRatkoOperationalPoints()
        assertEquals(OperationalPointState.DELETED, mainDraftContext.fetch(point)?.state)
    }

    @Test
    fun `Bulk transfers should not be started for any unpublished splits`() {
        splitTestDataService.forcefullyFinishAllCurrentlyUnfinishedSplits(LayoutBranch.main)

        val splitId = splitTestDataService.insertSplit()
        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)
        val splitAfterManagerRun = splitDao.getOrThrow(splitId)

        assertEquals(null, splitAfterManagerRun.publicationId)
        assertEquals(null, splitAfterManagerRun.bulkTransferId)
        assertEquals(BulkTransferState.PENDING, splitAfterManagerRun.bulkTransferState)
    }

    @Test
    fun `Bulk transfer manager should start and poll bulk transfers for pending & published splits`() {
        splitTestDataService.forcefullyFinishAllCurrentlyUnfinishedSplits(LayoutBranch.main)

        val splitId = splitTestDataService.insertSplit()
        val publicationId =
            publicationDao.createPublication(
                LayoutBranch.main,
                PublicationMessage.of("test: bulk transfer to in progress"),
                PublicationCause.MANUAL,
                parentId = null,
            )
        splitDao.updateSplit(splitId = splitId, publicationId = publicationId)

        val someBulkTransferId = testDBService.getUnusedBulkTransferId()
        fakeRatko.acceptsNewBulkTransferGivingItId(someBulkTransferId)

        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)

        val splitAfterBulkTransferStart = splitDao.getOrThrow(splitId)
        assertEquals(BulkTransferState.IN_PROGRESS, splitAfterBulkTransferStart.bulkTransferState)
        assertEquals(someBulkTransferId, splitAfterBulkTransferStart.bulkTransferId)

        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)

        val splitAfterPoll = splitDao.getOrThrow(splitId)
        assertEquals(BulkTransferState.DONE, splitAfterPoll.bulkTransferState)
        assertEquals(someBulkTransferId, splitAfterPoll.bulkTransferId)
    }

    @Test
    fun `Bulk transfer should not be started when another bulk transfer is in progress`() {
        val someBulkTransferId = testDBService.getUnusedBulkTransferId()

        splitTestDataService.insertSplit().let { splitId ->
            splitDao
                .updateSplit(
                    splitId = splitId,
                    publicationId =
                        publicationDao.createPublication(
                            LayoutBranch.main,
                            PublicationMessage.of("some in progress bulk transfer"),
                            PublicationCause.MANUAL,
                            parentId = null,
                        ),
                    bulkTransferState = BulkTransferState.IN_PROGRESS,
                    bulkTransferId = someBulkTransferId,
                )
                .id
        }

        val pendingSplitId =
            splitTestDataService.insertSplit().let { splitId ->
                splitDao
                    .updateSplit(
                        splitId = splitId,
                        publicationId =
                            publicationDao.createPublication(
                                LayoutBranch.main,
                                PublicationMessage.of("pending bulk transfer"),
                                PublicationCause.MANUAL,
                                parentId = null,
                            ),
                    )
                    .id
            }

        fakeRatko.allowsBulkTransferStatePollingAndAnswersWithState(someBulkTransferId, BulkTransferState.IN_PROGRESS)
        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)

        val pendingSplitAfterBulkTransferProcessing = splitDao.getOrThrow(pendingSplitId)
        assertEquals(null, pendingSplitAfterBulkTransferProcessing.bulkTransferId)
        assertEquals(BulkTransferState.PENDING, pendingSplitAfterBulkTransferProcessing.bulkTransferState)
    }

    @Test
    fun `Temporary failed bulk transfer should be retried`() {
        splitTestDataService.forcefullyFinishAllCurrentlyUnfinishedSplits(LayoutBranch.main)

        val splitId =
            splitTestDataService.insertSplit().let { splitId ->
                splitDao
                    .updateSplit(
                        splitId = splitId,
                        publicationId =
                            publicationDao.createPublication(
                                LayoutBranch.main,
                                PublicationMessage.of("pending bulk transfer"),
                                PublicationCause.MANUAL,
                                parentId = null,
                            ),
                    )
                    .id
            }

        val bulkTransferIdThatWillFail = testDBService.getUnusedBulkTransferId()
        fakeRatko.acceptsNewBulkTransferGivingItId(bulkTransferIdThatWillFail)
        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)

        val splitAfterFirstBulkTransferStart = splitDao.getOrThrow(splitId)
        assertEquals(bulkTransferIdThatWillFail, splitAfterFirstBulkTransferStart.bulkTransferId)
        assertEquals(BulkTransferState.IN_PROGRESS, splitAfterFirstBulkTransferStart.bulkTransferState)

        splitDao.updateSplit(splitId = splitId, bulkTransferState = BulkTransferState.TEMPORARY_FAILURE)

        val retriedBulkTransferId = testDBService.getUnusedBulkTransferId()
        fakeRatko.acceptsNewBulkTransferGivingItId(retriedBulkTransferId)
        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)

        val splitAfterSecondExpectedBulkTransferStart = splitDao.getOrThrow(splitId)
        assertEquals(retriedBulkTransferId, splitAfterSecondExpectedBulkTransferStart.bulkTransferId)
        assertEquals(BulkTransferState.IN_PROGRESS, splitAfterSecondExpectedBulkTransferStart.bulkTransferState)
    }

    @Test
    fun `Bulk transfer should be started on the earliest unfinished split`() {
        splitTestDataService.forcefullyFinishAllCurrentlyUnfinishedSplits(LayoutBranch.main)

        val splitIds =
            (0..2).map { index ->
                splitTestDataService.insertSplit().let { splitId ->
                    splitDao
                        .updateSplit(
                            splitId = splitId,
                            publicationId =
                                publicationDao.createPublication(
                                    LayoutBranch.main,
                                    PublicationMessage.of("pending bulk transfer $index"),
                                    PublicationCause.MANUAL,
                                    parentId = null,
                                ),
                        )
                        .id
                }
            }

        val someBulkTransferId = testDBService.getUnusedBulkTransferId()
        fakeRatko.acceptsNewBulkTransferGivingItId(someBulkTransferId)
        ratkoService.manageRatkoBulkTransfers(LayoutBranch.main)

        val splitAfterSecondExpectedBulkTransferStart = splitDao.getOrThrow(splitIds[0])
        assertEquals(someBulkTransferId, splitAfterSecondExpectedBulkTransferStart.bulkTransferId)
        assertEquals(BulkTransferState.IN_PROGRESS, splitAfterSecondExpectedBulkTransferStart.bulkTransferState)
    }

    @Test
    fun `Polling bulk transfer state updates should not change the state of any splits that are not in progress`() {
        val splitsAndExpectedBulkTransferStates =
            BulkTransferState.entries
                .filter { state -> state != BulkTransferState.IN_PROGRESS }
                .map { bulkTransferState ->
                    val splitId = splitTestDataService.insertSplit()

                    when (bulkTransferState) {
                        BulkTransferState.PENDING ->
                            splitDao.updateSplit(splitId = splitId, bulkTransferState = bulkTransferState)

                        else ->
                            splitDao.updateSplit(
                                splitId = splitId,
                                publicationId =
                                    publicationDao.createPublication(
                                        LayoutBranch.main,
                                        PublicationMessage.of("testing $bulkTransferState"),
                                        PublicationCause.MANUAL,
                                        parentId = null,
                                    ),
                                bulkTransferId = testDBService.getUnusedBulkTransferId(),
                                bulkTransferState = bulkTransferState,
                            )
                    }

                    splitId to bulkTransferState
                }

        splitsAndExpectedBulkTransferStates.forEach { (splitId, _) ->
            val split = splitDao.getOrThrow(splitId)
            ratkoService.pollBulkTransferStateUpdate(LayoutBranch.main, split)
        }

        splitsAndExpectedBulkTransferStates.forEach { (splitId, expectedBulkTransferState) ->
            assertEquals(expectedBulkTransferState, splitDao.getOrThrow(splitId).bulkTransferState)
        }
    }

    @Test
    fun `design publication push fetches plan ID for design`() {
        val design = testDBService.createDesignBranch()
        fakeRatko.acceptsNewDesignGivingItId(123)
        publicationService.publishManualPublication(design, publicationRequest(message = "aoeu"))
        ratkoService.pushChangesToRatko(design)
        assertEquals(123, layoutDesignDao.fetchRatkoId(design.designId)?.intValue)
    }

    @Test
    fun `design updates get sent with design publication push`() {
        val design = testDBService.createDesignBranch()
        fakeRatko.acceptsNewDesignGivingItId(123)
        publicationService.publishManualPublication(design, publicationRequest(message = "aoeu"))
        layoutDesignDao.update(
            design.designId,
            LayoutDesignSaveRequest(
                name = LayoutDesignName("diipa daapa"),
                estimatedCompletion = LocalDate.parse("2022-02-02"),
                designState = DesignState.ACTIVE,
            ),
        )
        publicationService.publishManualPublication(design, publicationRequest(message = "aoeu"))
        ratkoService.pushChangesToRatko(design)
        layoutDesignDao.update(
            design.designId,
            LayoutDesignSaveRequest(
                name = LayoutDesignName("uuba aaba"),
                estimatedCompletion = LocalDate.parse("2023-02-02"),
                designState = DesignState.COMPLETED,
            ),
        )
        publicationService.publishManualPublication(design, publicationRequest(message = "aoeu"))
        ratkoService.pushChangesToRatko(design)
        assertEquals(
            listOf(
                RatkoPlan(
                    id = RatkoPlanId(123),
                    name = "uuba aaba",
                    estimatedCompletion = "2023-02-02T12:00Z",
                    phase = RatkoPlanPhase.RAILWAY_PLAN,
                    state = RatkoPlanState.COMPLETED,
                )
            ),
            fakeRatko.getUpdatesToDesign(123),
        )
    }

    @Test
    fun `multiple pushes don't unnecessarily send updates to design`() {
        val design = testDBService.createDesignBranch()
        fakeRatko.acceptsNewDesignGivingItId(123)
        publishAndPush()
        publicationService.publishManualPublication(design, publicationRequest(message = "aoeu"))
        publicationService.publishManualPublication(design, publicationRequest(message = "uuba aaba"))
        ratkoService.pushChangesToRatko(design)
        assertEquals(listOf<RatkoPlan>(), fakeRatko.getUpdatesToDesign(123))
    }

    @Test
    fun `pushing location tracks and switches created in design works`() {
        val design = testDBService.createDesignBranch()
        val designDraft = testDBService.testContext(design, PublicationState.DRAFT)

        val trackNumber = establishedTrackNumber("1.1.1.1.1")
        val switch =
            designDraft
                .save(switch(joints = listOf(switchJoint(1, Point(1.0, 0.0)), switchJoint(3, Point(10.0, 0.0)))))
                .id
        val locationTrack =
            designDraft
                .save(
                    locationTrack(trackNumber.id),
                    trackGeometry(
                        edge(
                            endOuterSwitch = switchLinkYV(switch, 1),
                            segments = listOf(segment(Point(0.0, 0.0), Point(1.0, 0.0))),
                        ),
                        edge(
                            startInnerSwitch = switchLinkYV(switch, 1),
                            endInnerSwitch = switchLinkYV(switch, 3),
                            segments = listOf(segment(Point(1.0, 0.0), Point(10.0, 0.0))),
                        ),
                    ),
                )
                .id
        fakeRatko.acceptsNewLocationTrackGivingItOid("2.2.2.2.2")
        fakeRatko.acceptsNewSwitchGivingItOid("3.3.3.3.3")
        publicationService.publishManualPublication(
            design,
            publicationRequest(locationTracks = listOf(locationTrack), switches = listOf(switch), message = "aoeu"),
        )

        fakeRatko.acceptsNewDesignGivingItId(123)
        fakeRatko.providesPlanItemIdsInDesign(123)
        ratkoService.pushChangesToRatko(design)
        val pushedLocationTrack = fakeRatko.getLastCreatedLocationTrack("2.2.2.2.2")!!
        val pushedSwitch = fakeRatko.getLastCreatedSwitch("3.3.3.3.3")!!
        assertTrue(pushedSwitch.isPlanContext)
        assertEquals(pushedSwitch.planItemIds!![0], switchDao.fetchExternalId(design, switch)?.planItemId?.intValue)
        assertTrue(pushedLocationTrack.isPlanContext)
        assertEquals(
            pushedLocationTrack.planItemIds!![0],
            locationTrackDao.fetchExternalId(design, locationTrack)?.planItemId?.intValue,
        )
        assertEquals(listOf<RatkoMetadataAsset>(), fakeRatko.getPushedMetadata(locationTrackOid = "2.2.2.2.2"))
    }

    @Disabled // Pushing designs is not in the designs MVP
    @Test
    fun `objects that are cancelled before being ever pushed don't get pushed post-cancellation`() {
        val designBranch = testDBService.createDesignBranch()
        val designDraftContext = testDBService.testContext(designBranch, PublicationState.DRAFT)

        val trackNumber =
            designDraftContext.save(trackNumber(), referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))))
        val switch =
            designDraftContext.save(
                switch(joints = listOf(switchJoint(1, Point(4.0, 0.0)), switchJoint(3, Point(8.0, 0.0))))
            )
        val locationTrack =
            designDraftContext.save(
                locationTrack(trackNumber.id),
                trackGeometry(
                    edge(
                        endOuterSwitch = switchLinkYV(switch.id, 1),
                        segments = listOf(segment(Point(0.0, 0.0), Point(4.0, 0.0))),
                    ),
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 3),
                        segments = listOf(segment(Point(4.0, 0.0), Point(8.0, 0.0))),
                    ),
                ),
            )

        val publishAll =
            publicationRequestIds(
                trackNumbers = listOf(trackNumber.id),
                locationTracks = listOf(locationTrack.id),
                switches = listOf(switch.id),
            )
        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.1.1.1.2"))
        fakeRatko.acceptsNewSwitchGivingItOid("1.1.1.2.2")
        fakeRatko.acceptsNewLocationTrackGivingItOid("1.1.1.3.2")
        publicationService.publishManualPublication(
            designBranch,
            PublicationRequest(publishAll, PublicationMessage.of("")),
        )
        trackNumberService.cancel(designBranch, trackNumber.id)
        locationTrackService.cancel(designBranch, locationTrack.id)
        switchService.cancel(designBranch, switch.id)
        publicationService.publishManualPublication(
            designBranch,
            PublicationRequest(publishAll, PublicationMessage.of("")),
        )

        fakeRatko.acceptsNewDesignGivingItId(123)
        fakeRatko.providesPlanItemIdsInDesign(123)

        ratkoService.pushChangesToRatko(designBranch)
        // no location track pushed, no points attempted to be either pushed or deleted
        assertEquals(listOf<List<RatkoPoint>>(), fakeRatko.getCreatedLocationTrackPoints("1.1.1.3.2"))
        assertEquals(listOf<List<RatkoPoint>>(), fakeRatko.getUpdatedLocationTrackPoints("1.1.1.3.2"))
        assertEquals(listOf<String>(), fakeRatko.getLocationTrackPointDeletions("1.1.1.3.2"))
        assertNull(fakeRatko.getLastCreatedLocationTrack("1.1.1.3.2"))
        assertNull(fakeRatko.getLastUpdatedLocationTrack("1.1.1.3.2"))

        // no switch pushed either
        assertNull(fakeRatko.getLastCreatedSwitch("1.1.1.2.2"))

        // and no route number
        assertEquals(listOf<List<RatkoPoint>>(), fakeRatko.getCreatedRouteNumberPoints("1.1.1.1.2"))
        assertEquals(listOf<List<RatkoPoint>>(), fakeRatko.getUpdatedRouteNumberPoints("1.1.1.1.2"))
        assertEquals(listOf<String>(), fakeRatko.getRouteNumberPointDeletions("1.1.1.1.2"))
        assertNull(fakeRatko.getLastCreatedRouteNumber("1.1.1.1.2"))
        assertNull(fakeRatko.getLastUpdatedRouteNumber("1.1.1.1.2"))
    }

    @Disabled // Pushing designs to Ratko is not in the designs MVP
    @Test
    fun `cancellations get pushed as plan item states`() {
        val designBranch = testDBService.createDesignBranch()
        val designDraftContext = testDBService.testContext(designBranch, PublicationState.DRAFT)

        val trackNumber =
            designDraftContext.save(trackNumber(), referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))))
        val switch =
            designDraftContext.save(
                switch(joints = listOf(switchJoint(1, Point(4.0, 0.0)), switchJoint(3, Point(8.0, 0.0))))
            )
        val locationTrack =
            designDraftContext.save(
                locationTrack(trackNumber.id),
                trackGeometry(
                    edge(
                        endOuterSwitch = switchLinkYV(switch.id, 1),
                        segments = listOf(segment(Point(0.0, 0.0), Point(4.0, 0.0))),
                    ),
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 3),
                        segments = listOf(segment(Point(4.0, 0.0), Point(8.0, 0.0))),
                    ),
                ),
            )

        val publishAll =
            publicationRequestIds(
                trackNumbers = listOf(trackNumber.id),
                locationTracks = listOf(locationTrack.id),
                switches = listOf(switch.id),
            )
        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.1.1.1.2"))
        fakeRatko.acceptsNewSwitchGivingItOid("1.1.1.2.2")
        fakeRatko.acceptsNewLocationTrackGivingItOid("1.1.1.3.2")
        fakeRatko.acceptsNewDesignGivingItId(123)
        fakeRatko.providesPlanItemIdsInDesign(123)
        publicationService.publishManualPublication(
            designBranch,
            PublicationRequest(publishAll, PublicationMessage.of("")),
        )
        ratkoService.pushChangesToRatko(designBranch)

        fakeRatko.hostCreatedLocationTrack("1.1.1.3.2")
        fakeRatko.hostCreatedSwitch("1.1.1.2.2")
        fakeRatko.hostCreatedRouteNumber("1.1.1.1.2")

        trackNumberService.cancel(designBranch, trackNumber.id)
        locationTrackService.cancel(designBranch, locationTrack.id)
        switchService.cancel(designBranch, switch.id)

        publicationService.publishManualPublication(
            designBranch,
            PublicationRequest(publishAll, PublicationMessage.of("")),
        )
        ratkoService.pushChangesToRatko(designBranch)
        val trackNumberPlanItem = layoutTrackNumberDao.fetchExternalId(designBranch, trackNumber.id)!!.planItemId!!
        assertEquals(
            listOf(RatkoPlanItem(trackNumberPlanItem, RatkoPlanId(123), null, RatkoPlanState.CANCELLED)),
            fakeRatko.getUpdatesToPlanItem(trackNumberPlanItem.intValue),
        )
        val locationTrackPlanItem = locationTrackDao.fetchExternalId(designBranch, locationTrack.id)!!.planItemId!!
        assertEquals(
            listOf(RatkoPlanItem(locationTrackPlanItem, RatkoPlanId(123), null, RatkoPlanState.CANCELLED)),
            fakeRatko.getUpdatesToPlanItem(locationTrackPlanItem.intValue),
        )
        val switchPlanItem = switchDao.fetchExternalId(designBranch, switch.id)!!.planItemId!!
        assertEquals(
            listOf(RatkoPlanItem(switchPlanItem, RatkoPlanId(123), null, RatkoPlanState.CANCELLED)),
            fakeRatko.getUpdatesToPlanItem(switchPlanItem.intValue),
        )
    }

    @Test
    fun `completed merges get pushed as plan item states`() {
        val designBranch = testDBService.createDesignBranch()
        val designDraftContext = testDBService.testContext(designBranch, PublicationState.DRAFT)

        val trackNumber = establishedTrackNumber("1.1.1.1.1")
        val switch =
            mainOfficialContext.save(
                switch(joints = listOf(switchJoint(1, Point(4.0, 0.0)), switchJoint(3, Point(8.0, 0.0))))
            )
        switchDao.insertExternalId(switch.id, LayoutBranch.main, Oid("1.1.1.2.1"))
        fakeRatko.hasSwitch(ratkoSwitch("1.1.1.2.1"))
        val locationTrack =
            mainOfficialContext.save(
                locationTrack(trackNumber.id),
                trackGeometry(
                    edge(
                        endOuterSwitch = switchLinkYV(switch.id, 1),
                        segments = listOf(segment(Point(0.0, 0.0), Point(4.0, 0.0))),
                    ),
                    edge(
                        startInnerSwitch = switchLinkYV(switch.id, 1),
                        endInnerSwitch = switchLinkYV(switch.id, 3),
                        segments = listOf(segment(Point(4.0, 0.0), Point(8.0, 0.0))),
                    ),
                ),
            )
        locationTrackDao.insertExternalId(locationTrack.id, LayoutBranch.main, Oid("1.1.1.3.1"))
        fakeRatko.hasLocationTrack(ratkoLocationTrack("1.1.1.3.1"))

        fakeRatko.acceptsNewDesignGivingItId(123)
        fakeRatko.providesPlanItemIdsInDesign(123)
        designDraftContext.copyFrom(trackNumber.trackNumberVersion)
        designDraftContext.copyFrom(switch)
        designDraftContext.copyFrom(locationTrack)

        val publishAll =
            publicationRequestIds(
                trackNumbers = listOf(trackNumber.id),
                locationTracks = listOf(locationTrack.id),
                switches = listOf(switch.id),
            )
        fakeRatko.acceptsNewRouteNumbersGivingThemOids(listOf("1.1.1.1.2"))
        fakeRatko.acceptsNewSwitchGivingItOid("1.1.1.2.2")
        fakeRatko.acceptsNewLocationTrackGivingItOid("1.1.1.3.2")
        publicationService.publishManualPublication(
            designBranch,
            PublicationRequest(publishAll, PublicationMessage.of("")),
        )
        ratkoService.pushChangesToRatko(designBranch)
        fakeRatko.hostCreatedLocationTrack("1.1.1.3.2")
        fakeRatko.hostCreatedSwitch("1.1.1.2.2")

        trackNumberService.mergeToMainBranch(designBranch, trackNumber.id)
        locationTrackService.mergeToMainBranch(designBranch, locationTrack.id)
        switchService.mergeToMainBranch(designBranch, switch.id)
        publicationService.publishManualPublication(
            LayoutBranch.main,
            PublicationRequest(publishAll, PublicationMessage.of("")),
        )
        ratkoService.pushChangesToRatko(designBranch)
        val trackNumberPlanItem = layoutTrackNumberDao.fetchExternalId(designBranch, trackNumber.id)!!.planItemId!!
        val locationTrackPlanItem = locationTrackDao.fetchExternalId(designBranch, locationTrack.id)!!.planItemId!!
        val switchPlanItem = switchDao.fetchExternalId(designBranch, switch.id)!!.planItemId!!
        assertEquals(
            listOf(
                RatkoPlanItem(
                    trackNumberPlanItem,
                    RatkoPlanId(123),
                    Oid<LayoutTrackNumber>("1.1.1.1.1"),
                    RatkoPlanState.COMPLETED,
                )
            ),
            fakeRatko.getUpdatesToPlanItem(trackNumberPlanItem.intValue),
        )
        assertEquals(
            listOf(
                RatkoPlanItem(
                    locationTrackPlanItem,
                    RatkoPlanId(123),
                    Oid<LayoutTrackNumber>("1.1.1.3.1"),
                    RatkoPlanState.COMPLETED,
                )
            ),
            fakeRatko.getUpdatesToPlanItem(locationTrackPlanItem.intValue),
        )
        assertEquals(
            listOf(
                RatkoPlanItem(
                    switchPlanItem,
                    RatkoPlanId(123),
                    Oid<LayoutTrackNumber>("1.1.1.2.1"),
                    RatkoPlanState.COMPLETED,
                )
            ),
            fakeRatko.getUpdatesToPlanItem(switchPlanItem.intValue),
        )
    }

    @Test
    fun `Ratko integration creates the split source track if it does not exist in Ratko`() {
        cleanup()
        val ratkoSplitTest = createRatkoSplitTestData(switchAmount = 1, splitSourceTrackOid = null)

        val splitSourceTrackOid = someOid<LocationTrack>().toString()
        fakeRatko.acceptsNewLocationTrackGivingItOid(
            splitSourceTrackOid,
            ratkoLocationTrackAfterCreation = ratkoLocationTrack(id = splitSourceTrackOid),
        )

        ratkoSplitTest.switchOids.values.forEach { oid -> fakeRatko.acceptsNewSwitchGivingItOid(oid.toString()) }

        val someDuplicateTrackId1 =
            mainOfficialContext
                .save(
                    locationTrack(ratkoSplitTest.trackNumberId, duplicateOf = ratkoSplitTest.splitSourceTrackId),
                    trackGeometryOfSegments(segment(Point(10.0, 0.0), Point(30.0, 0.0))),
                )
                .id

        val someDuplicateTrackOid1 = testDBService.generateOid(someDuplicateTrackId1, LayoutBranch.main)

        val someDuplicateTrackId2 =
            mainOfficialContext
                .save(
                    locationTrack(ratkoSplitTest.trackNumberId, duplicateOf = ratkoSplitTest.splitSourceTrackId),
                    trackGeometryOfSegments(segment(Point(10.0, 0.0), Point(30.0, 0.0))),
                )
                .id

        val someDuplicateTrackOid2 = testDBService.generateOid(someDuplicateTrackId2, LayoutBranch.main)

        val targetTracks =
            testCreateSplitRequestTargets(
                duplicateTrack(duplicateTrackId = someDuplicateTrackId1),
                duplicateTrack(startAtSwitch = ratkoSplitTest.switches[0], duplicateTrackId = someDuplicateTrackId2),
            )

        fakeRatko.acceptsMultipleNewLocationTracksWithReferencedGeometry(
            listOf(someDuplicateTrackOid1.toString(), someDuplicateTrackOid2.toString()),
            splitSourceTrackOid,
        )

        val split = saveTestSplit(ratkoSplitTest.splitSourceTrackId, targetTracks).also(::publishTestSplit)
        ratkoService.pushChangesToRatko(LayoutBranch.main)

        assertEquals(splitService.get(split.id)?.bulkTransferState, BulkTransferState.DONE)
    }

    @Test
    fun `Ratko integration sets a split as completed after all push related steps have completed`() {
        val ratkoSplitTest = createRatkoSplitTestData(switchAmount = 1)
        fakeRatkoHasAllSplitTestSourceOids(ratkoSplitTest)

        val targetTracks =
            testCreateSplitRequestTargets(newTrack(), newTrack(startAtSwitch = ratkoSplitTest.switches[0]))

        val oids = targetTracks.map { _ -> someOid<LocationTrack>().toString() }
        fakeRatko.acceptsMultipleNewLocationTracksWithReferencedGeometry(
            oids,
            ratkoSplitTest.splitSourceTrackOid.toString(),
        )

        val split = saveTestSplit(ratkoSplitTest.splitSourceTrackId, targetTracks).also(::publishTestSplit)
        ratkoService.pushChangesToRatko(LayoutBranch.main)

        assertEquals(splitService.get(split.id)?.bulkTransferState, BulkTransferState.DONE)
    }

    @Test
    fun `Ratko integration overwrites duplicate track's geometry within a split`() {
        val ratkoSplitTest = createRatkoSplitTestData(switchAmount = 2)

        fakeRatko.hasLocationTrack(ratkoLocationTrack(id = ratkoSplitTest.splitSourceTrackOid.toString()))
        ratkoSplitTest.switchOids.values.map { oid -> fakeRatko.hasSwitch(ratkoSwitch(oid = oid.toString())) }

        // This track's geometry may not actually be overlapping. This is fine, as a duplicate track's geometry
        // should be completely overwritten when pushing to Ratko.
        val someDuplicateTrackId =
            mainOfficialContext
                .save(
                    locationTrack(ratkoSplitTest.trackNumberId, duplicateOf = ratkoSplitTest.splitSourceTrackId),
                    trackGeometryOfSegments(segment(Point(10.0, 0.0), Point(30.0, 0.0))),
                )
                .id

        val someDuplicateTrackOid = testDBService.generateOid(someDuplicateTrackId, LayoutBranch.main)

        val targetTracks =
            testCreateSplitRequestTargets(
                newTrack(),
                duplicateTrack(startAtSwitch = ratkoSplitTest.switches[0], duplicateTrackId = someDuplicateTrackId),
            )

        fakeRatko.acceptsNewLocationTrackWithReferencedGeometry(
            someOid<LocationTrack>().toString(),
            ratkoSplitTest.splitSourceTrackOid.toString(),
        )

        fakeRatko.acceptsUpdatingLocationTrackWithReferencedGeometry(
            ratkoLocationTrack(id = someDuplicateTrackOid.toString()),
            ratkoSplitTest.splitSourceTrackOid.toString(),
        )

        val split = saveTestSplit(ratkoSplitTest.splitSourceTrackId, targetTracks).also(::publishTestSplit)
        ratkoService.pushChangesToRatko(LayoutBranch.main)

        assertEquals(splitService.get(split.id)?.bulkTransferState, BulkTransferState.DONE)
    }

    @Test
    fun `Ratko integration sets the source track state to IN_USE when starting a split and to OLD after pushing a split`() {
        val ratkoSplitTest = createRatkoSplitTestData(switchAmount = 1)
        fakeRatko.hasRouteNumber(ratkoRouteNumber(ratkoSplitTest.trackNumberOid.toString()))
        ratkoSplitTest.switchOids.values.forEach { oid -> fakeRatko.hasSwitch(ratkoSwitch(oid = oid.toString())) }

        fakeRatko.expectsLocationTrackStateTransforms(
            ratkoLocationTrack(id = ratkoSplitTest.splitSourceTrackOid.toString()),
            listOf(RatkoLocationTrackState.IN_USE, RatkoLocationTrackState.OLD),
        )

        val targetTracks =
            testCreateSplitRequestTargets(newTrack(), newTrack(startAtSwitch = ratkoSplitTest.switches[0]))

        val oids = targetTracks.map { _ -> someOid<LocationTrack>().toString() }
        fakeRatko.acceptsMultipleNewLocationTracksWithReferencedGeometry(
            oids,
            ratkoSplitTest.splitSourceTrackOid.toString(),
        )

        val split = saveTestSplit(ratkoSplitTest.splitSourceTrackId, targetTracks).also(::publishTestSplit)
        ratkoService.pushChangesToRatko(LayoutBranch.main)

        assertEquals(splitService.get(split.id)?.bulkTransferState, BulkTransferState.DONE)
    }

    @Test
    fun `Ratko integration partially updates the geometry of a partial duplicate track in a split`() {
        val ratkoSplitTest = createRatkoSplitTestData(switchAmount = 4)
        fakeRatkoHasAllSplitTestSourceOids(ratkoSplitTest)

        val (_, sourceTrackGeometry) =
            locationTrackService.getWithGeometryOrThrow(mainOfficialContext.context, ratkoSplitTest.splitSourceTrackId)

        val someDuplicateTrackId =
            mainOfficialContext
                .save(
                    locationTrack(ratkoSplitTest.trackNumberId, duplicateOf = ratkoSplitTest.splitSourceTrackId),
                    sourceTrackGeometry,
                )
                .id

        val someDuplicateTrackOid = testDBService.generateOid(someDuplicateTrackId, LayoutBranch.main)

        val targetTracks =
            testCreateSplitRequestTargets(
                newTrack(),
                partialDuplicateTrack(
                    startAtSwitch = ratkoSplitTest.switches[0],
                    duplicateTrackId = someDuplicateTrackId,
                ),
                newTrack(startAtSwitch = ratkoSplitTest.switches[1]),
            )

        fakeRatko.acceptsMultipleNewLocationTracksWithReferencedGeometry(
            listOf<Oid<LocationTrack>>(someOid(), someOid()).map { it.toString() },
            ratkoSplitTest.splitSourceTrackOid.toString(),
        )

        fakeRatko.acceptsUpdatingLocationTrackPartiallyWithReferencedGeometry(
            ratkoLocationTrack(id = someDuplicateTrackOid.toString()),
            ratkoSplitTest.splitSourceTrackOid.toString(),
        )

        val split = saveTestSplit(ratkoSplitTest.splitSourceTrackId, targetTracks).also(::publishTestSplit)
        ratkoService.pushChangesToRatko(LayoutBranch.main)

        assertEquals(splitService.get(split.id)?.bulkTransferState, BulkTransferState.DONE)
    }

    @Test
    fun `Ratko integration uses split source track geometry for new tracks created in a split`() {
        val ratkoSplitTest = createRatkoSplitTestData(switchAmount = 2)

        fakeRatko.hasLocationTrack(ratkoLocationTrack(id = ratkoSplitTest.splitSourceTrackOid.toString()))
        ratkoSplitTest.switchOids.values.map { oid -> fakeRatko.hasSwitch(ratkoSwitch(oid = oid.toString())) }

        val targetTracks =
            testCreateSplitRequestTargets(
                newTrack(),
                newTrack(startAtSwitch = ratkoSplitTest.switches[0]), //
            )

        targetTracks.forEach { _ ->
            val targetTrackOid = someOid<LocationTrack>()

            fakeRatko.acceptsNewLocationTrackWithReferencedGeometry(
                targetTrackOid.toString(),
                ratkoSplitTest.splitSourceTrackOid.toString(),
            )
        }

        val split = saveTestSplit(ratkoSplitTest.splitSourceTrackId, targetTracks).also(::publishTestSplit)

        ratkoService.pushChangesToRatko(LayoutBranch.main)
        assertEquals(splitService.get(split.id)?.bulkTransferState, BulkTransferState.DONE)
    }

    @Test
    fun `switch creation doesn't send locations on removed location tracks`() {
        val trackNumber = establishedTrackNumber()

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)

        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")
        locationTrackService.updateState(LayoutBranch.main, throughTrack.id, LocationTrackState.DELETED)
        publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        val lastPushLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7").last()
        assertEquals(
            listOf("2.3.4.5.6", "2.3.4.5.6"),
            lastPushLocations.flatMap { location ->
                location.nodecollection.nodes.map { node -> node.point.locationtrack!!.toString() }
            },
        )
    }

    @Test
    fun `switch update doesn't send locations on removed location tracks`() {
        val trackNumber = establishedTrackNumber()

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)

        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")

        publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        fakeRatko.hostCreatedSwitch("3.4.5.6.7")
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::hostCreatedLocationTrack)

        locationTrackService.updateState(LayoutBranch.main, throughTrack.id, LocationTrackState.DELETED)
        switchService.saveDraft(LayoutBranch.main, switchService.getOrThrow(mainOfficialContext.context, switch.id))
        publishAndPush(locationTracks = listOf(throughTrack.id), switches = listOf(switch.id))

        val lastPushLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7").last()
        assertEquals(
            listOf("2.3.4.5.6", "2.3.4.5.6"),
            lastPushLocations.flatMap { location ->
                location.nodecollection.nodes.map { node -> node.point.locationtrack!!.toString() }
            },
        )
    }

    @Test
    fun `switch update doesn't send locations on removed location tracks, even if joint was changed`() {
        val trackNumber = establishedTrackNumber()

        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)

        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::acceptsNewLocationTrackGivingItOid)
        fakeRatko.acceptsNewSwitchGivingItOid("3.4.5.6.7")

        publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        fakeRatko.hostCreatedSwitch("3.4.5.6.7")
        listOf("1.2.3.4.5", "2.3.4.5.6").forEach(fakeRatko::hostCreatedLocationTrack)

        // link point for switch on through track gets moved 0.1 m east (to x=5.1)
        locationTrackService.saveDraft(
            LayoutBranch.main,
            locationTrackService.getOrThrow(mainOfficialContext.context, throughTrack.id),
            trackGeometry(
                edge(
                    startInnerSwitch = switchLinkYV(switch.id, 1),
                    endInnerSwitch = switchLinkYV(switch.id, 5),
                    segments = listOf(segment(Point(0.0, 0.0), Point(5.1, 0.0))),
                ),
                edge(
                    startInnerSwitch = switchLinkYV(switch.id, 5),
                    endInnerSwitch = switchLinkYV(switch.id, 2),
                    segments = listOf(segment(Point(5.1, 0.0), Point(9.5, 0.0))),
                ),
            ),
        )
        locationTrackService.updateState(LayoutBranch.main, throughTrack.id, LocationTrackState.DELETED)
        switchService.saveDraft(LayoutBranch.main, switchService.getOrThrow(mainOfficialContext.context, switch.id))
        publishAndPush(locationTracks = listOf(throughTrack.id), switches = listOf(switch.id))
        val lastPushLocations = fakeRatko.getPushedSwitchLocations("3.4.5.6.7").last()
        assertEquals(
            listOf("2.3.4.5.6", "2.3.4.5.6"),
            lastPushLocations.flatMap { location ->
                location.nodecollection.nodes.map { node -> node.point.locationtrack!!.toString() }
            },
        )
    }

    private fun detachSwitchesFromTrack(locationTrackId: IntId<LocationTrack>) {
        val locationTrackVersion = locationTrackDao.fetchVersionOrThrow(MainLayoutContext.draft, locationTrackId)
        val locationTrack = locationTrackDao.fetch(locationTrackVersion)
        val geometry = alignmentDao.fetch(locationTrackVersion)
        val deSwitchedGeometry = TmpLocationTrackGeometry.ofSegments(geometry.segments, locationTrackId)
        locationTrackService.saveDraft(LayoutBranch.main, locationTrack, deSwitchedGeometry)
    }

    private fun publishAndPush(
        branch: LayoutBranch = LayoutBranch.main,
        trackNumbers: List<IntId<LayoutTrackNumber>> = listOf(),
        locationTracks: List<IntId<LocationTrack>> = listOf(),
        switches: List<IntId<LayoutSwitch>> = listOf(),
        kmPosts: List<IntId<LayoutKmPost>> = listOf(),
        operationalPoints: List<IntId<OperationalPoint>> = listOf(),
    ) {
        val ids =
            PublicationRequestIds(
                trackNumbers = trackNumbers,
                locationTracks = locationTracks,
                switches = switches,
                kmPosts = kmPosts,
                operationalPoints = operationalPoints,
            )
        publicationService.publishManualPublication(branch, PublicationRequest(ids, PublicationMessage.of("")))
        ratkoService.pushChangesToRatko(branch)
    }

    private data class EstablishedTrackNumber(
        val trackNumberVersion: LayoutRowVersion<LayoutTrackNumber>,
        val externalId: Oid<LayoutTrackNumber>,
        val trackNumberObject: LayoutTrackNumber,
    ) {
        val number = trackNumberObject.number
        val id = trackNumberVersion.id
    }

    private fun establishedTrackNumber(oidString: String = "1.1.1.1.1"): EstablishedTrackNumber {
        val oid = Oid<LayoutTrackNumber>(oidString)
        val trackNumber = testDBService.getUnusedTrackNumber()
        val trackNumberVersion =
            layoutTrackNumberDao.save(
                trackNumber(trackNumber, draft = false),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )
        trackNumberService.insertExternalId(LayoutBranch.main, trackNumberVersion.id, Oid(oidString))
        fakeRatko.hasRouteNumber(ratkoRouteNumber(oidString))
        return EstablishedTrackNumber(
            trackNumberVersion = trackNumberVersion,
            externalId = oid,
            trackNumberObject = layoutTrackNumberDao.fetch(trackNumberVersion),
        )
    }

    private fun saveTestSplit(splitSourceTrackId: IntId<LocationTrack>, targetTracks: List<SplitRequestTarget>): Split {
        return splitService
            .split(LayoutBranch.main, SplitRequest(sourceTrackId = splitSourceTrackId, targetTracks = targetTracks))
            .let(splitService::get)
            .let(::requireNotNull)
    }

    private fun publishTestSplit(split: Split): PublicationResult {
        return publicationService.publishManualPublication(
            LayoutBranch.main,
            PublicationRequest(
                publicationRequestIds(switches = split.relinkedSwitches, locationTracks = split.locationTracks),
                PublicationMessage.of(""),
            ),
        )
    }

    private fun fakeRatkoHasAllSplitTestSourceOids(ratkoSplitTestData: RatkoSplitTestData) {
        fakeRatko.hasRouteNumber(ratkoRouteNumber(ratkoSplitTestData.trackNumberOid.toString()))
        fakeRatko.hasLocationTrack(ratkoLocationTrack(ratkoSplitTestData.splitSourceTrackOid.toString()))
        ratkoSplitTestData.switchOids.values.forEach { oid -> fakeRatko.hasSwitch(ratkoSwitch(oid = oid.toString())) }
    }

    private fun createRatkoSplitTestData(
        trackNumber: TrackNumber = TrackNumber("123"),
        startPoint: Point = Point(0.0, 0.0),
        switchAmount: Int = 2,
        segmentPointOffset: Double = 10.0,
        splitSourceTrackOid: Oid<LocationTrack>? = someOid(),
    ): RatkoSplitTestData {
        val branch = LayoutBranch.main
        val layoutContext = mainOfficialContext

        val switches = mutableListOf<Pair<IntId<LayoutSwitch>, Oid<LayoutSwitch>>>()

        val preEdge = verticalEdge(startPoint, 3, segmentPointOffset)
        val straightEdges = mutableListOf(preEdge)
        val turningEdges = mutableListOf<LayoutEdge>()

        repeat(switchAmount) { i ->
            val switchOid = someOid<LayoutSwitch>()
            val switchStartPoint = straightEdges.last().lastSegmentEnd

            val (switchVersion, switchStraightEdges, switchTurningEdges) =
                splitTestDataService.createSwitchAndGeometry(
                    switchStartPoint,
                    externalId = switchOid,
                    layoutContext = layoutContext,
                )

            switches += switchVersion.id to switchOid

            straightEdges += switchStraightEdges
            turningEdges += switchTurningEdges

            if (i != switchAmount - 1) {
                val edgeBetweenSwitches = verticalEdge(straightEdges.last().lastSegmentEnd, 2)
                straightEdges += edgeBetweenSwitches
            }
        }

        straightEdges += verticalEdge(straightEdges.last().lastSegmentEnd, 4)
        val straightGeometry = trackGeometry(combineEdges(straightEdges))

        val trackNumberId =
            mainOfficialContext
                .createLayoutTrackNumber(trackNumber, referenceLineGeometry(straightGeometry.segments))
                .id

        val splitSourceTrackId = layoutContext.save(locationTrack(trackNumberId), straightGeometry).id

        return RatkoSplitTestData(
            trackNumberId = trackNumberId,
            trackNumberOid = testDBService.generateOid(trackNumberId, branch),
            splitSourceTrackId = splitSourceTrackId,
            splitSourceTrackOid =
                splitSourceTrackOid?.also { oid ->
                    locationTrackService.insertExternalId(branch, splitSourceTrackId, oid)
                },
            switches = switches.map { it.first },
            switchOids = switches.toMap(),
            turningTracks =
                turningEdges
                    .map { edge -> layoutContext.save(locationTrack(trackNumberId), trackGeometry(edge)) }
                    .map { version -> version.id },
        )
    }

    @Test
    fun `unexpected exception during push is stored as INTERNAL error`() {
        val (trackNumberId, trackNumberOid) =
            mainDraftContext.saveWithOid(
                trackNumber(testDBService.getUnusedTrackNumber()),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )

        fakeRatko.respondsWithMalformedBodyForRouteNumberCreation(trackNumberOid.toString())

        runCatching { publishAndPush(trackNumbers = listOf(trackNumberId)) }

        val (error, _) = assertNotNull(ratkoPushDao.getCurrentRatkoPushError())
        assertIs<RatkoPushGeneralError>(error)
        assertEquals(RatkoPushErrorType.INTERNAL, error.errorType)
        assertNull(error.ratkoStatusCode)
    }

    @Test
    fun `RatkoException during push is stored with ratko-provided message and no asset ref`() {
        val design = testDBService.createDesignBranch()
        fakeRatko.rejectsPlanCreationWithError("PLAN_ERROR", "Plan creation failed in Ratko")
        publicationService.publishManualPublication(design, publicationRequest(message = ""))
        runCatching { ratkoService.pushChangesToRatko(design) }

        val (error, _) = assertNotNull(ratkoPushDao.getCurrentRatkoPushError())
        assertIs<RatkoPushGeneralError>(error)
        assertEquals("Plan creation failed in Ratko", error.technicalMessage)
        assertEquals("PLAN_ERROR", error.ratkoStatusCode)
    }

    @Test
    fun `RatkoAssetPushException during track number push is stored with correct ref`() {
        val (trackNumberId, trackNumberOid) =
            mainDraftContext.saveWithOid(
                trackNumber(testDBService.getUnusedTrackNumber()),
                referenceLineGeometry(segment(Point(0.0, 0.0), Point(10.0, 0.0))),
            )

        fakeRatko.rejectsRouteNumberCreationWithError(trackNumberOid.toString(), "TN_ERROR", "Track number push failed")

        runCatching { publishAndPush(trackNumbers = listOf(trackNumberId)) }

        val (error, _) = assertNotNull(ratkoPushDao.getCurrentRatkoPushError())
        assertIs<RatkoPushAssetError<*>>(error)
        assertEquals(RatkoAssetType.TRACK_NUMBER, error.assetRef.type)
        assertEquals(trackNumberId, error.assetRef.id)
        assertEquals(trackNumberOid, error.assetRef.oid)
        assertEquals("Track number push failed", error.technicalMessage)
        assertEquals("TN_ERROR", error.ratkoStatusCode)
    }

    @Test
    fun `RatkoAssetPushException during location track push is stored with correct ref`() {
        val trackNumber = establishedTrackNumber()
        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)
        testDBService.generateOid(switch.id, LayoutBranch.main)
        val throughTrackOid = testDBService.generateOid(throughTrack.id, LayoutBranch.main)
        val branchingTrackOid = testDBService.generateOid(branchingTrack.id, LayoutBranch.main)

        fakeRatko.rejectsLocationTrackCreationWithError(
            throughTrackOid.toString(),
            "LT_ERROR",
            "Location track push failed",
        )
        fakeRatko.doesNotHaveLocationTrack(branchingTrackOid.toString())

        runCatching {
            publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        }

        val (error, _) = assertNotNull(ratkoPushDao.getCurrentRatkoPushError())
        assertIs<RatkoPushAssetError<*>>(error)
        assertEquals(RatkoAssetType.LOCATION_TRACK, error.assetRef.type)
        assertEquals(throughTrack.id, error.assetRef.id)
        assertEquals(throughTrackOid, error.assetRef.oid)
        assertEquals("Location track push failed", error.technicalMessage)
        assertEquals("LT_ERROR", error.ratkoStatusCode)
    }

    @Test
    fun `RatkoAssetPushException during switch push is stored with correct ref`() {
        val trackNumber = establishedTrackNumber()
        val (switch, throughTrack, branchingTrack) = setupDraftSwitchAndLocationTracks(trackNumber.id)
        val switchOid = testDBService.generateOid(switch.id, LayoutBranch.main)
        val throughTrackOid = testDBService.generateOid(throughTrack.id, LayoutBranch.main)
        val branchingTrackOid = testDBService.generateOid(branchingTrack.id, LayoutBranch.main)

        fakeRatko.acceptsNewLocationTrackGivingItOid(throughTrackOid.toString())
        fakeRatko.acceptsNewLocationTrackGivingItOid(branchingTrackOid.toString())
        fakeRatko.rejectsSwitchCreationWithError(switchOid.toString(), "SW_ERROR", "Switch push failed")

        runCatching {
            publishAndPush(locationTracks = listOf(throughTrack.id, branchingTrack.id), switches = listOf(switch.id))
        }

        val (error, _) = assertNotNull(ratkoPushDao.getCurrentRatkoPushError())
        assertIs<RatkoPushAssetError<*>>(error)
        assertEquals(RatkoAssetType.SWITCH, error.assetRef.type)
        assertEquals(switch.id, error.assetRef.id)
        assertEquals(switchOid, error.assetRef.oid)
        assertEquals("Switch push failed", error.technicalMessage)
        assertEquals("SW_ERROR", error.ratkoStatusCode)
    }
}

private data class RatkoSplitTestData(
    val trackNumberId: IntId<LayoutTrackNumber>,
    val trackNumberOid: Oid<LayoutTrackNumber>,
    val splitSourceTrackId: IntId<LocationTrack>,
    val splitSourceTrackOid: Oid<LocationTrack>?,
    val switches: List<IntId<LayoutSwitch>>,
    val switchOids: Map<IntId<LayoutSwitch>, Oid<LayoutSwitch>>,
    val turningTracks: List<IntId<LocationTrack>>,
)

private fun newTrack(
    startAtSwitch: IntId<LayoutSwitch>? = null
): Pair<IntId<LayoutSwitch>?, SplitRequestTargetDuplicate?> {
    return startAtSwitch to null
}

private fun duplicateTrack(
    startAtSwitch: IntId<LayoutSwitch>? = null,
    duplicateTrackId: IntId<LocationTrack>,
): Pair<IntId<LayoutSwitch>?, SplitRequestTargetDuplicate?> {
    return startAtSwitch to SplitRequestTargetDuplicate(id = duplicateTrackId, SplitTargetDuplicateOperation.OVERWRITE)
}

private fun partialDuplicateTrack(
    startAtSwitch: IntId<LayoutSwitch>? = null,
    duplicateTrackId: IntId<LocationTrack>,
): Pair<IntId<LayoutSwitch>?, SplitRequestTargetDuplicate?> {
    return startAtSwitch to SplitRequestTargetDuplicate(id = duplicateTrackId, SplitTargetDuplicateOperation.TRANSFER)
}

fun testCreateSplitRequestTargets(
    vararg splits: Pair<IntId<LayoutSwitch>?, SplitRequestTargetDuplicate?>
): List<SplitRequestTarget> {

    splits.forEachIndexed { index, (switchId, _) ->
        if (index == 0) {
            require(switchId == null) { "The first split should not have a starting switch id" }
        } else {
            require(switchId != null) { "The split at index=$index > 0 should have a startAtSwitchId defined" }
        }
    }

    return splits.mapIndexed { index, (startAtSwitchId, targetDuplicate) ->
        SplitRequestTarget(
            duplicateTrack = targetDuplicate,
            startAtSwitchId = startAtSwitchId,
            namingScheme = LocationTrackNamingScheme.FREE_TEXT,
            nameFreeText = LocationTrackNameFreeTextPart("split test track $index"),
            nameSpecifier = null,
            descriptionBase = LocationTrackDescriptionBase("test description $index"),
            descriptionSuffix = LocationTrackDescriptionSuffix.NONE,
        )
    }
}
