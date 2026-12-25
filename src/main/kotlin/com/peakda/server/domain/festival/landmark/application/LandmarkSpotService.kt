package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.application.RecordAdminAuditCommand
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.attraction.application.AttractionEligibilityProperties
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotFoundException
import com.peakda.server.domain.festival.landmark.exception.LandmarkSpotUnavailableException
import com.peakda.server.domain.festival.landmark.repository.FestivalLandmarkRepository
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.spot.application.SpotAdminService
import com.peakda.server.domain.spot.application.SpotResolveInput
import com.peakda.server.domain.spot.application.SpotService
import com.peakda.server.domain.spot.application.WinterSpotService
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 트리·일출 명소를 찜·기록에 쓰는 스팟과 잇는다.
 * 가까운 스팟이 다른 장소인 경우가 있어 좌표로 자동 연결하지 않고 관리자가 고르게 한다.
 */
@Service
@Transactional
class LandmarkSpotService(
    private val festivalRepository: FestivalRepository,
    private val editorialRepository: FestivalEditorialRepository,
    private val landmarkRepository: FestivalLandmarkRepository,
    private val attractionRepository: AttractionRepository,
    private val eligibilityProperties: AttractionEligibilityProperties,
    private val spotService: SpotService,
    private val spotAdminService: SpotAdminService,
    private val winterSpotService: WinterSpotService,
    private val adminAuditRecorder: AdminAuditRecorder,
) {

    fun link(adminId: Long, festivalId: Long, spotId: Long): Long {
        val festival = lockPublished(festivalId)
        return connect(adminId, festival, landmarkOf(festivalId), spotService.getById(spotId))
    }

    /** 이미 연결돼 있으면 새로 만들지 않고 그 스팟을 돌려준다. */
    fun create(adminId: Long, festivalId: Long): Long {
        val festival = lockPublished(festivalId)
        val landmark = landmarkOf(festivalId)
        landmark.spotId?.let { return it }
        return connect(adminId, festival, landmark, findOrCreateSpot(adminId, festival, landmark))
    }

    fun unlink(adminId: Long, festivalId: Long) {
        lockLandmark(festivalId)
        val landmark = landmarkOf(festivalId)
        val spotId = landmark.spotId ?: return
        landmark.spotId = null
        audit(adminId, festivalId, "기록 스팟 #$spotId 연결 해제")
    }

    private fun connect(adminId: Long, festival: Festival, landmark: FestivalLandmark, spot: Spot): Long {
        if (!spot.visible) throw LandmarkSpotUnavailableException()
        val spotId = requireNotNull(spot.id)
        landmark.spotId = spotId
        val categories = winterSpotService.categoriesOf(spotId).toSet() + festival.kind.toWinterCategory()
        spotAdminService.updateWinterCategories(adminId, spotId, categories, memo = null)
        audit(adminId, requireNotNull(festival.id), "기록 스팟 #$spotId 연결")
        return spotId
    }

    private fun findOrCreateSpot(adminId: Long, festival: Festival, landmark: FestivalLandmark): Spot {
        val attraction = landmark.tourApiContentId?.let(attractionRepository::findByTourApiContentId)
            ?.takeIf { it.visible && eligibilityProperties.isEligible(it.contentTypeCode, it.lclsSystmMinor) }
        if (attraction != null) return spotService.findOrCreateForAttraction(attraction)
        return spotService.findOrCreate(
            SpotResolveInput(
                existingSpotId = null,
                type = SpotType.LOCAL,
                attractionId = null,
                name = festival.name,
                address = festival.roadAddress,
                latitude = festival.latitude ?: throw LandmarkSpotUnavailableException(),
                longitude = festival.longitude ?: throw LandmarkSpotUnavailableException(),
                kakaoPlaceId = null,
                userId = adminId,
            ),
        )
    }

    private fun lockPublished(festivalId: Long): Festival {
        val festival = lockLandmark(festivalId)
        // 임시 저장한 명소의 스팟을 만들면 공개 전에 검색에 나온다.
        if (editorialRepository.findByFestivalId(festivalId)?.status != FestivalEditorialStatus.PUBLISHED) {
            throw LandmarkSpotUnavailableException()
        }
        return festival
    }

    private fun lockLandmark(festivalId: Long): Festival =
        festivalRepository.findByIdForUpdate(festivalId)?.takeIf { it.kind in FestivalKind.LANDMARKS }
            ?: throw LandmarkNotFoundException()

    private fun landmarkOf(festivalId: Long): FestivalLandmark =
        landmarkRepository.findByFestivalId(festivalId) ?: landmarkRepository.save(FestivalLandmark(festivalId = festivalId))

    private fun FestivalKind.toWinterCategory(): WinterCategory = when (this) {
        FestivalKind.TREE -> WinterCategory.TREE
        FestivalKind.SUNRISE -> WinterCategory.SUNRISE
        FestivalKind.FESTIVAL -> throw LandmarkNotFoundException()
    }

    private fun audit(adminId: Long, festivalId: Long, memo: String) {
        adminAuditRecorder.record(
            RecordAdminAuditCommand(adminId, AdminAuditAction.LANDMARK_UPDATE, AdminAuditTargetType.FESTIVAL, festivalId, memo),
        )
    }
}
