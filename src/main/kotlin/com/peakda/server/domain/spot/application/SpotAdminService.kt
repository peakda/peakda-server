package com.peakda.server.domain.spot.application

import com.peakda.server.common.persistence.LikePatterns
import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.application.RecordAdminAuditCommand
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.attraction.application.AttractionEligibilityProperties
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.SpotWinterCategory
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.exception.SpotNotFoundException
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.spot.repository.SpotWinterCategoryRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 관리자 명소 노출 관리. 검색에 나오면 안 되는 일반 업체 등을 스팟 단위로 숨긴다.
 *
 * 숨기면 [Spot.visible] 을 내려 검색·탐색·찜 목록 등 visible 을 보는 모든 화면에서 빠진다.
 * [Spot.hiddenByAdmin] 이 켜져 있으면 명소형 스팟의 visible 동기화도 다시 공개하지 않는다.
 * 해제하면 사용자 장소는 바로 공개하고, 명소형 스팟은 연결 명소가 서비스 대상일 때만 공개한다.
 */
@Service
class SpotAdminService(
    private val spotRepository: SpotRepository,
    private val spotWinterCategoryRepository: SpotWinterCategoryRepository,
    private val winterSpotService: WinterSpotService,
    private val attractionRepository: AttractionRepository,
    private val eligibilityProperties: AttractionEligibilityProperties,
    private val adminAuditRecorder: AdminAuditRecorder,
) {

    @Transactional(readOnly = true)
    fun list(
        query: String?,
        type: SpotType?,
        hiddenByAdmin: Boolean?,
        winterCategory: WinterCategory?,
        pageable: Pageable,
    ): Page<SpotAdminView> {
        val spots = spotRepository
            .searchForAdmin(LikePatterns.containing(query?.trim().orEmpty()), type, hiddenByAdmin, winterCategory, pageable)
        val winterCategories = winterSpotService.categoriesOf(spots.content.map { requireNotNull(it.id) })
        val attractions = attractionsById(spots.content)
        return spots.map { it.toView(it.attractionId?.let(attractions::get), winterCategories[it.id].orEmpty()) }
    }

    @Transactional
    fun updateVisibility(adminId: Long, spotId: Long, hidden: Boolean, memo: String?): SpotAdminView {
        val spot = spotRepository.findById(spotId).orElseThrow { SpotNotFoundException() }
        val attraction = spot.attractionId?.let { attractionRepository.findById(it).orElse(null) }
        spot.hiddenByAdmin = hidden
        spot.visible = !hidden && when (spot.type) {
            SpotType.LOCAL -> true
            SpotType.ATTRACTION -> attraction?.let { it.visible && it.isEligible() } ?: false
        }
        adminAuditRecorder.record(
            RecordAdminAuditCommand(
                adminId = adminId,
                action = if (hidden) AdminAuditAction.SPOT_HIDE else AdminAuditAction.SPOT_UNHIDE,
                targetType = AdminAuditTargetType.SPOT,
                targetId = spotId,
                memo = memo?.trim()?.ifEmpty { null },
            ),
        )
        return spot.toView(attraction, winterSpotService.categoriesOf(spotId))
    }

    @Transactional
    fun updateWinterCategories(adminId: Long, spotId: Long, categories: Set<WinterCategory>, memo: String?): SpotAdminView {
        val spot = spotRepository.findById(spotId).orElseThrow { SpotNotFoundException() }
        val existing = spotWinterCategoryRepository.findBySpotId(spotId)
        val current = existing.map { it.category }.toSet()
        if (current != categories) {
            spotWinterCategoryRepository.deleteAll(existing.filter { it.category !in categories })
            spotWinterCategoryRepository.saveAll((categories - current).map { SpotWinterCategory(spotId, it) })
            adminAuditRecorder.record(
                RecordAdminAuditCommand(
                    adminId = adminId,
                    action = AdminAuditAction.SPOT_WINTER_CATEGORY_UPDATE,
                    targetType = AdminAuditTargetType.SPOT,
                    targetId = spotId,
                    memo = memo?.trim()?.ifEmpty { null },
                ),
            )
        }
        val attraction = spot.attractionId?.let { attractionRepository.findById(it).orElse(null) }
        return spot.toView(attraction, categories.sorted())
    }

    private fun attractionsById(spots: List<Spot>): Map<Long, Attraction> {
        val ids = spots.mapNotNull { it.attractionId }.distinct()
        if (ids.isEmpty()) return emptyMap()
        return attractionRepository.findAllById(ids).associateBy { requireNotNull(it.id) }
    }

    private fun Attraction.isEligible(): Boolean = eligibilityProperties.isEligible(contentTypeCode, lclsSystmMinor)

    private fun Spot.toView(attraction: Attraction?, winterCategories: List<WinterCategory>): SpotAdminView = SpotAdminView(
        id = requireNotNull(id),
        type = type,
        name = name,
        address = address,
        visible = visible,
        hiddenByAdmin = hiddenByAdmin,
        attractionId = attractionId,
        contentTypeCode = attraction?.contentTypeCode,
        categoryCodes = listOfNotNull(attraction?.lclsSystmMajor, attraction?.lclsSystmMedium, attraction?.lclsSystmMinor),
        categoryExcluded = attraction?.lclsSystmMinor?.let { it in eligibilityProperties.excludedCategoryCodes } ?: false,
        winterCategories = winterCategories,
    )
}
