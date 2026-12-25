package com.peakda.server.domain.festival.application

import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalHighlight
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.exception.FestivalNotFoundException
import com.peakda.server.domain.festival.landmark.application.LandmarkDetailService
import com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse
import com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse.FestivalEditorialResponse
import com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse.FestivalHighlightResponse
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalHighlightRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.seasonal.entity.BloomCategory
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Service
class FestivalDetailService(
    private val festivalRepository: FestivalRepository,
    private val festivalEditorialRepository: FestivalEditorialRepository,
    private val festivalHighlightRepository: FestivalHighlightRepository,
    private val landmarkDetailService: LandmarkDetailService,
    private val properties: FestivalDetailProperties,
    private val objectKeyUrlResolver: ObjectKeyUrlResolver,
) {

    @Transactional(readOnly = true)
    fun detail(festivalId: Long, today: LocalDate): FestivalDetailResponse {
        val festival = festivalRepository.findByIdOrNull(festivalId)
            ?: throw FestivalNotFoundException()
        val editorial = festivalEditorialRepository.findByFestivalIdAndStatus(
            festivalId,
            FestivalEditorialStatus.PUBLISHED,
        )
        if (!FestivalExposure.isPublic(festival.kind, hasPublishedEditorial = editorial != null)) throw FestivalNotFoundException()
        val highlights = editorial?.id?.let(festivalHighlightRepository::findByFestivalEditorialIdOrderBySortOrderAsc)
            ?: emptyList()
        // 트리·일출 명소는 꽃 타이밍 대상이 아니므로 이름에 꽃 이름이 들어 있어도 꽃 카테고리를 붙이지 않는다.
        val category = if (festival.kind == FestivalKind.FESTIVAL) BloomCategory.ofFestivalName(festival.name) else null
        val openEnded = festival.kind in FestivalKind.OPEN_ENDED
        val startsOn = festival.startsOn.takeUnless { openEnded }
        val endsOn = festival.endsOn.takeUnless { openEnded }
        val undecidedEnd = festival.hasUndecidedEnd
        val effectiveEndsOn = FestivalPhaseResolver.effectiveEndsOn(startsOn, endsOn).takeUnless { undecidedEnd }
        val phase = FestivalPhaseResolver.resolve(startsOn, endsOn, today, properties.endingSoonDays, undecidedEnd)
            .takeUnless { undecidedEnd && it != FestivalPhase.UPCOMING }

        return FestivalDetailResponse(
            festivalId = requireNotNull(festival.id),
            name = festival.name,
            kind = festival.kind,
            venue = festival.venue,
            roadAddress = festival.roadAddress,
            latitude = festival.latitude,
            longitude = festival.longitude,
            homepageUrl = festival.homepageUrl,
            category = category,
            displayName = category?.displayName,
            startsOn = startsOn,
            endsOn = endsOn,
            durationDays = if (startsOn == null || effectiveEndsOn == null) {
                null
            } else {
                ChronoUnit.DAYS.between(startsOn, effectiveEndsOn).toInt() + 1
            },
            phase = phase,
            isDateConfirmed = festival.isDateConfirmed,
            festivalSeriesId = festival.seriesId,
            dDay = if (phase == FestivalPhase.UPCOMING) {
                ChronoUnit.DAYS.between(today, requireNotNull(startsOn))
            } else {
                null
            },
            endsInDays = if (phase == FestivalPhase.ONGOING || phase == FestivalPhase.ENDING_SOON) {
                ChronoUnit.DAYS.between(today, requireNotNull(effectiveEndsOn))
            } else {
                null
            },
            editorial = editorial?.toResponse(highlights),
        ).withLandmark(if (festival.kind in FestivalKind.LANDMARKS) landmarkDetailService.find(festivalId, today) else null)
    }

    private fun FestivalEditorial.toResponse(
        highlights: List<FestivalHighlight>,
    ): FestivalEditorialResponse = FestivalEditorialResponse(
        hook = hook,
        heroImageUrl = objectKeyUrlResolver.resolve(heroImageUrl),
        periodNote = periodNote,
        placeNote = placeNote,
        admissionFee = admissionFee,
        admissionFeeNote = admissionFeeNote,
        operatingHours = operatingHours,
        operatingHoursNote = operatingHoursNote,
        caution = caution,
        cautionNote = cautionNote,
        directionsTransit = directionsTransit,
        directionsCar = directionsCar,
        highlights = highlights.map { it.toResponse() },
    )

    private fun FestivalHighlight.toResponse(): FestivalHighlightResponse = FestivalHighlightResponse(
        sortOrder = sortOrder,
        title = title,
        body = body,
    )
}
