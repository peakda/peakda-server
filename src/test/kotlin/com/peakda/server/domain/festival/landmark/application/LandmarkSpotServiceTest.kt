package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotFoundException
import com.peakda.server.domain.festival.landmark.exception.LandmarkSpotUnavailableException
import com.peakda.server.domain.festival.landmark.repository.FestivalLandmarkRepository
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.spot.application.SpotAdminService
import com.peakda.server.domain.spot.application.WinterSpotService
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.repository.SpotRepository
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional

@Transactional
class LandmarkSpotServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var service: LandmarkSpotService
    @Autowired lateinit var detailService: LandmarkDetailService
    @Autowired lateinit var spotAdminService: SpotAdminService
    @Autowired lateinit var winterSpotService: WinterSpotService
    @Autowired lateinit var festivalRepository: FestivalRepository
    @Autowired lateinit var editorialRepository: FestivalEditorialRepository
    @Autowired lateinit var landmarkRepository: FestivalLandmarkRepository
    @Autowired lateinit var attractionRepository: AttractionRepository
    @Autowired lateinit var spotRepository: SpotRepository

    @Test
    fun `맞는 스팟이 없으면 명소 이름과 좌표로 한 번만 만들고 구분을 지정한다`() {
        val id = landmark(FestivalKind.TREE)

        val spotId = service.create(ADMIN_ID, id)

        assertThat(service.create(ADMIN_ID, id)).isEqualTo(spotId)
        val spot = spotRepository.findById(spotId).orElseThrow()
        assertThat(listOf(spot.type, spot.name, spot.latitude, spot.longitude)).containsExactly(SpotType.LOCAL, "광장 트리 LMS", LAT, LNG)
        assertThat(winterSpotService.categoriesOf(spotId)).containsExactly(WinterCategory.TREE)
        assertThat(detailService.find(id, TODAY)?.spotId).isEqualTo(spotId)
    }

    @Test
    fun `관광지 정보를 불러온 명소는 그 관광지의 스팟에 연결한다`() {
        val attraction = attractionRepository.save(
            Attraction(tourApiContentId = "LMS-1", title = "성산일출봉", contentTypeCode = "12", latitude = LAT, longitude = LNG),
        )
        val id = landmark(FestivalKind.SUNRISE, contentId = "LMS-1")

        val spot = spotRepository.findById(service.create(ADMIN_ID, id)).orElseThrow()

        assertThat(spot.type).isEqualTo(SpotType.ATTRACTION)
        assertThat(spot.attractionId).isEqualTo(attraction.id)
        assertThat(winterSpotService.categoriesOf(spot.id!!)).containsExactly(WinterCategory.SUNRISE)
    }

    @Test
    fun `기존 스팟에 연결하면 이미 지정된 구분을 남기고 더한다`() {
        val spotId = spot().id!!
        spotAdminService.updateWinterCategories(ADMIN_ID, spotId, setOf(WinterCategory.SNOW), null)
        val id = landmark(FestivalKind.TREE)

        service.link(ADMIN_ID, id, spotId)

        assertThat(winterSpotService.categoriesOf(spotId)).containsExactly(WinterCategory.TREE, WinterCategory.SNOW)
        service.unlink(ADMIN_ID, id)
        assertThat(detailService.find(id, TODAY)?.spotId).isNull()
        assertThat(winterSpotService.categoriesOf(spotId)).hasSize(2)
    }

    @Test
    fun `연결한 스팟을 숨기면 상세에서 스팟 id 를 주지 않는다`() {
        val id = landmark(FestivalKind.TREE)
        val spotId = service.create(ADMIN_ID, id)

        spotAdminService.updateVisibility(ADMIN_ID, spotId, hidden = true, memo = null)
        spotRepository.flush()

        assertThat(detailService.find(id, TODAY)?.spotId).isNull()
    }

    @Test
    fun `임시 저장했거나 좌표가 없는 명소, 숨긴 스팟, 일반 축제는 연결하지 않는다`() {
        val spotId = spot(visible = false).id!!
        val published = landmark(FestivalKind.TREE)

        listOf(landmark(FestivalKind.TREE, FestivalEditorialStatus.DRAFT), landmark(FestivalKind.TREE, latitude = null)).forEach { id ->
            assertThatThrownBy { service.create(ADMIN_ID, id) }.isInstanceOf(LandmarkSpotUnavailableException::class.java)
        }
        assertThatThrownBy { service.link(ADMIN_ID, published, spotId) }.isInstanceOf(LandmarkSpotUnavailableException::class.java)
        assertThatThrownBy { service.create(ADMIN_ID, landmark(FestivalKind.FESTIVAL)) }.isInstanceOf(LandmarkNotFoundException::class.java)
    }

    private var sequence = 0

    private fun landmark(
        kind: FestivalKind,
        status: FestivalEditorialStatus = FestivalEditorialStatus.PUBLISHED,
        contentId: String? = null,
        latitude: Double? = LAT,
    ): Long {
        val festival = festivalRepository.saveAndFlush(
            Festival(name = "광장 트리 LMS", venue = "광장 ${sequence++}", startDate = "2026-12-01", startsOn = LocalDate.of(2026, 12, 1), kind = kind)
                .apply { this.latitude = latitude; longitude = LNG },
        )
        val id = requireNotNull(festival.id)
        editorialRepository.save(FestivalEditorial(festivalId = id, status = status))
        landmarkRepository.save(FestivalLandmark(festivalId = id, tourApiContentId = contentId))
        return id
    }

    private fun spot(visible: Boolean = true): Spot =
        spotRepository.save(Spot(type = SpotType.LOCAL, name = "광장", latitude = LAT, longitude = LNG, visible = visible))

    companion object {
        private const val ADMIN_ID = 1L
        private const val LAT = 37.5663
        private const val LNG = 126.9779
        private val TODAY: LocalDate = LocalDate.of(2026, 12, 25)
    }
}
