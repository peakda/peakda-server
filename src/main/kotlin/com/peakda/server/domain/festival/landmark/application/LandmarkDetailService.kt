package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.domain.festival.application.FestivalPhaseResolver
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.landmark.repository.FestivalLandmarkRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkCheckRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkDateRuleRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkEventRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkPhotoRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkSourceRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.spot.application.SpotService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/** 앱 상세에 보여 줄 트리·일출 명소 정보. 공개 여부는 호출하는 쪽이 먼저 확인한다. */
@Service
class LandmarkDetailService(
    private val landmarkRepository: FestivalLandmarkRepository,
    private val photoRepository: LandmarkPhotoRepository,
    private val checkRepository: LandmarkCheckRepository,
    private val dateRuleRepository: LandmarkDateRuleRepository,
    private val sourceRepository: LandmarkSourceRepository,
    private val eventRepository: LandmarkEventRepository,
    private val festivalRepository: FestivalRepository,
    private val spotService: SpotService,
    private val objectKeyUrlResolver: ObjectKeyUrlResolver,
) {
    @Transactional(readOnly = true)
    fun find(festivalId: Long, today: LocalDate): LandmarkDetailView? {
        val landmark = landmarkRepository.findByFestivalId(festivalId) ?: return null
        return LandmarkDetailView(
            spotId = landmark.spotId?.takeIf(spotService::isVisible),
            regionLabel = landmark.regionLabel,
            preDawnEntry = landmark.preDawnEntry,
            placeType = landmark.placeType,
            storeType = landmark.storeType,
            endDateStatus = landmark.endDateStatus,
            lightingStatus = landmark.lightingStatus,
            lightsOnAt = landmark.lightsOnAt,
            lightsOffAt = landmark.lightsOffAt,
            lightingNote = landmark.lightingNote,
            closedWeekdays = landmark.closedWeekdays.sorted(),
            closedDaysNote = landmark.closedDaysNote,
            freeAdmission = landmark.freeAdmission,
            usageConditions = landmark.usageConditions.sorted(),
            checks = checkRepository.findByFestivalIdOrderBySortOrderAsc(festivalId)
                .map { LandmarkDetailView.Check(it.title, it.body) },
            photoUrls = photoRepository.findByFestivalIdOrderBySortOrderAsc(festivalId)
                .mapNotNull { objectKeyUrlResolver.resolve(it.imageKey) },
            photoCredit = landmark.photoCredit,
            parkingName = landmark.parkingName,
            parkingAddress = landmark.parkingAddress,
            parkingFee = landmark.parkingFee,
            parkingNote = landmark.parkingNote,
            dateRules = dateRuleRepository
                .findByFestivalIdAndEndsOnGreaterThanEqualOrderByStartsOnAscSortOrderAsc(festivalId, today)
                .map { LandmarkDetailView.DateRule(it.startsOn, it.endsOn, it.ruleType, it.content, it.alternative) },
            events = activeEvents(festivalId, today),
            sources = sourceRepository.findByFestivalIdOrderBySortOrderAsc(festivalId)
                .map { LandmarkDetailView.Source(it.name, it.url, it.sourceType, it.verifiedOn) },
        )
    }

    /** 행사 배너는 행사 기간 중이거나 [EVENT_LOOKAHEAD_DAYS] 일 안에 시작할 때만 보여 준다. */
    private fun activeEvents(festivalId: Long, today: LocalDate): List<LandmarkDetailView.Event> {
        val eventIds = eventRepository.findByFestivalIdOrderBySortOrderAsc(festivalId).map { it.eventFestivalId }
        if (eventIds.isEmpty()) return emptyList()
        val eventsById = festivalRepository.findAllById(eventIds).associateBy { it.id }
        return eventIds.mapNotNull { eventsById[it]?.toActiveEvent(today) }
    }

    private fun Festival.toActiveEvent(today: LocalDate): LandmarkDetailView.Event? {
        val startsOn = startsOn ?: return null
        val endsOn = FestivalPhaseResolver.effectiveEndsOn(startsOn, endsOn) ?: return null
        if (startsOn > today.plusDays(EVENT_LOOKAHEAD_DAYS) || endsOn < today) return null
        return LandmarkDetailView.Event(requireNotNull(id), name, startsOn, endsOn)
    }

    companion object {
        private const val EVENT_LOOKAHEAD_DAYS = 30L
    }
}
