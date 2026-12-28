package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.application.RecordAdminAuditCommand
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.attraction.repository.AttractionOperatingInfoRepository
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.festival.application.FestivalAdminService
import com.peakda.server.domain.festival.application.SaveFestivalCommand
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalHighlight
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark
import com.peakda.server.domain.festival.landmark.entity.LandmarkCheck
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRule
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkEvent
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkPhoto
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkPreDawnEntry
import com.peakda.server.domain.festival.landmark.entity.LandmarkSource
import com.peakda.server.domain.festival.landmark.exception.LandmarkInvalidException
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotFoundException
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotPublishableException
import com.peakda.server.domain.festival.landmark.exception.LandmarkTourApiNotFoundException
import com.peakda.server.domain.festival.landmark.repository.FestivalLandmarkRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkAdminRow
import com.peakda.server.domain.festival.landmark.repository.LandmarkAdminSearchCondition
import com.peakda.server.domain.festival.landmark.repository.LandmarkCheckRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkDateRuleRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkEventRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkPhotoRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkSourceRepository
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalHighlightRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Service
class LandmarkAdminService(
    private val festivalAdminService: FestivalAdminService,
    private val festivalRepository: FestivalRepository,
    private val editorialRepository: FestivalEditorialRepository,
    private val highlightRepository: FestivalHighlightRepository,
    private val landmarkRepository: FestivalLandmarkRepository,
    private val photoRepository: LandmarkPhotoRepository,
    private val checkRepository: LandmarkCheckRepository,
    private val dateRuleRepository: LandmarkDateRuleRepository,
    private val sourceRepository: LandmarkSourceRepository,
    private val eventRepository: LandmarkEventRepository,
    private val attractionRepository: AttractionRepository,
    private val operatingInfoRepository: AttractionOperatingInfoRepository,
    private val objectKeyUrlResolver: ObjectKeyUrlResolver,
    private val adminAuditRecorder: AdminAuditRecorder,
) {

    @Transactional(readOnly = true)
    fun list(
        query: String?,
        kind: FestivalKind?,
        status: FestivalEditorialStatus?,
        filter: LandmarkAdminFilter?,
        today: LocalDate,
        pageable: Pageable,
    ): Page<LandmarkAdminSummaryView> {
        if (kind != null && kind !in FestivalKind.LANDMARKS) throw LandmarkInvalidException()
        val condition = LandmarkAdminSearchCondition(
            kinds = kind?.let(::listOf) ?: FestivalKind.LANDMARKS,
            nameKeyword = query?.trim()?.takeIf { it.isNotEmpty() },
            status = status,
            recheck = recheckCriteria(today).takeIf { filter == LandmarkAdminFilter.RECHECK },
            ending = endingCriteria(today).takeIf { filter == LandmarkAdminFilter.ENDING_SOON },
        )
        return landmarkRepository.findAdminLandmarks(condition, pageable).map { it.toSummary(today) }
    }

    @Transactional(readOnly = true)
    fun counts(today: LocalDate): LandmarkAdminCountsView = LandmarkAdminCountsView(
        recheck = landmarkRepository.countAdminLandmarks(
            LandmarkAdminSearchCondition(kinds = FestivalKind.LANDMARKS, recheck = recheckCriteria(today)),
        ),
        endingSoon = landmarkRepository.countAdminLandmarks(
            LandmarkAdminSearchCondition(kinds = FestivalKind.LANDMARKS, ending = endingCriteria(today)),
        ),
    )

    @Transactional(readOnly = true)
    fun detail(festivalId: Long): LandmarkAdminDetailView {
        val festival = findLandmarkFestival(festivalId)
        val landmark = landmarkRepository.findByFestivalId(festivalId)
        val editorial = editorialRepository.findByFestivalId(festivalId)
        val highlights = editorial?.id?.let(highlightRepository::findByFestivalEditorialIdOrderBySortOrderAsc).orEmpty()
        val eventIds = eventRepository.findByFestivalIdOrderBySortOrderAsc(festivalId).map { it.eventFestivalId }
        val eventsById = festivalRepository.findAllById(eventIds).associateBy { requireNotNull(it.id) }
        return LandmarkAdminDetailView(
            festivalId = festivalId,
            kind = festival.kind,
            status = editorial?.status ?: FestivalEditorialStatus.DRAFT,
            publishedAt = editorial?.publishedAt,
            name = festival.name,
            viewpointName = festival.venue,
            regionLabel = landmark?.regionLabel,
            roadAddress = festival.roadAddress,
            latitude = festival.latitude,
            longitude = festival.longitude,
            tourApiContentId = landmark?.tourApiContentId,
            spotId = landmark?.spotId,
            preDawnEntry = landmark?.preDawnEntry,
            placeType = landmark?.placeType,
            storeType = landmark?.storeType,
            startsOn = festival.startsOn.takeIf { festival.kind == FestivalKind.TREE },
            endsOn = festival.endsOn.takeIf { festival.kind == FestivalKind.TREE },
            endDateStatus = landmark?.endDateStatus,
            lightingStatus = landmark?.lightingStatus,
            lightsOnAt = landmark?.lightsOnAt,
            lightsOffAt = landmark?.lightsOffAt,
            lightingNote = landmark?.lightingNote,
            operatingHours = editorial?.operatingHours,
            closedWeekdays = landmark?.closedWeekdays.orEmpty().sorted(),
            closedDaysNote = landmark?.closedDaysNote,
            freeAdmission = landmark?.freeAdmission ?: false,
            admissionFee = editorial?.admissionFee,
            usageConditions = landmark?.usageConditions.orEmpty().sorted(),
            intro = editorial?.hook,
            tips = highlights.map { LandmarkAdminDetailView.TextItem(it.title, it.body) },
            checks = checkRepository.findByFestivalIdOrderBySortOrderAsc(festivalId)
                .map { LandmarkAdminDetailView.TextItem(it.title, it.body) },
            photos = photoRepository.findByFestivalIdOrderBySortOrderAsc(festivalId).map { it.imageKey }
                .ifEmpty { listOfNotNull(editorial?.heroImageUrl) }
                .map { LandmarkAdminDetailView.Photo(it, objectKeyUrlResolver.resolve(it)) },
            photoCredit = landmark?.photoCredit,
            parkingName = landmark?.parkingName,
            parkingAddress = landmark?.parkingAddress,
            parkingFee = landmark?.parkingFee,
            parkingNote = landmark?.parkingNote,
            transit = editorial?.directionsTransit,
            periodNote = editorial?.periodNote,
            placeNote = editorial?.placeNote,
            operatingHoursNote = editorial?.operatingHoursNote,
            admissionFeeNote = editorial?.admissionFeeNote,
            caution = editorial?.caution,
            cautionNote = editorial?.cautionNote,
            directionsCar = editorial?.directionsCar,
            dateRules = dateRuleRepository.findByFestivalIdOrderBySortOrderAsc(festivalId).map {
                LandmarkAdminDetailView.DateRule(it.startsOn, it.endsOn, it.ruleType, it.content, it.alternative)
            },
            events = eventIds.mapNotNull(eventsById::get).map {
                LandmarkAdminDetailView.Event(requireNotNull(it.id), it.name, it.startsOn, it.endsOn)
            },
            sources = sourceRepository.findByFestivalIdOrderBySortOrderAsc(festivalId).map {
                LandmarkAdminDetailView.Source(it.name, it.url, it.sourceType, it.verifiedOn)
            },
        )
    }

    @Transactional
    fun create(adminId: Long, command: SaveLandmarkCommand, today: LocalDate): Long {
        val normalized = command.normalized()
        validateDraft(normalized, festivalId = null)
        val festivalId = festivalAdminService.createManual(normalized.toFestivalCommand(existing = null, today = today))
        landmarkRepository.save(FestivalLandmark(festivalId = festivalId).apply { applyCommand(normalized) })
        val editorial = editorialRepository.save(
            FestivalEditorial(festivalId = festivalId, status = FestivalEditorialStatus.DRAFT).apply { applyCommand(normalized) },
        )
        saveChildren(festivalId, requireNotNull(editorial.id), normalized)
        audit(adminId, AdminAuditAction.LANDMARK_CREATE, festivalId)
        return festivalId
    }

    @Transactional
    fun update(adminId: Long, festivalId: Long, command: SaveLandmarkCommand, today: LocalDate) {
        val festival = findLandmarkFestival(festivalId)
        val normalized = command.normalized()
        validateDraft(normalized, festivalId)
        val editorial = editorialRepository.findByFestivalId(festivalId)
            ?: editorialRepository.save(FestivalEditorial(festivalId = festivalId, status = FestivalEditorialStatus.DRAFT))
        val landmark = landmarkRepository.findByFestivalId(festivalId)
            ?: landmarkRepository.save(FestivalLandmark(festivalId = festivalId))
        // 공개 조건이 생기기 전에 공개된 명소는 조건이 비어 있어도 고칠 수 있어야 한다.
        if (editorial.status == FestivalEditorialStatus.PUBLISHED &&
            publishRequirement(festival, landmark).isMet() &&
            !normalized.publishRequirement().isMet()
        ) {
            throw LandmarkNotPublishableException()
        }
        festivalAdminService.updateManual(festivalId, normalized.toFestivalCommand(existing = festival, today = today))
        landmark.applyCommand(normalized)
        editorial.applyCommand(normalized)
        editorial.markModified()
        replaceChildren(festivalId, requireNotNull(editorial.id), normalized)
        audit(adminId, AdminAuditAction.LANDMARK_UPDATE, festivalId)
    }

    @Transactional
    fun publish(adminId: Long, festivalId: Long) {
        val festival = findLandmarkFestival(festivalId)
        val landmark = landmarkRepository.findByFestivalId(festivalId)
        if (!publishRequirement(festival, landmark).isMet()) throw LandmarkNotPublishableException()
        val editorial = editorialRepository.findByFestivalId(festivalId)
            ?: editorialRepository.save(FestivalEditorial(festivalId = festivalId, status = FestivalEditorialStatus.DRAFT))
        if (editorial.status != FestivalEditorialStatus.PUBLISHED) {
            editorial.status = FestivalEditorialStatus.PUBLISHED
            editorial.publishedAt = Instant.now()
        }
        audit(adminId, AdminAuditAction.LANDMARK_PUBLISH, festivalId)
    }

    @Transactional
    fun unpublish(adminId: Long, festivalId: Long) {
        findLandmarkFestival(festivalId)
        editorialRepository.findByFestivalId(festivalId)?.apply {
            status = FestivalEditorialStatus.DRAFT
            publishedAt = null
            pinnedAt = null
        }
        audit(adminId, AdminAuditAction.LANDMARK_UNPUBLISH, festivalId)
    }

    @Transactional(readOnly = true)
    fun duplicates(name: String, latitude: Double, longitude: Double, excludeFestivalId: Long?): List<LandmarkDuplicateView> {
        val target = normalizeName(name)
        if (target.isEmpty()) return emptyList()
        val latDelta = Math.toDegrees(DUPLICATE_RADIUS_METERS / EARTH_RADIUS_METERS)
        val lngDelta = latDelta / cos(Math.toRadians(latitude)).coerceAtLeast(MIN_COS)
        return festivalRepository.findByKindInAndLatitudeBetweenAndLongitudeBetween(
            FestivalKind.LANDMARKS,
            latitude - latDelta,
            latitude + latDelta,
            longitude - lngDelta,
            longitude + lngDelta,
        ).mapNotNull { festival ->
            val id = requireNotNull(festival.id)
            if (id == excludeFestivalId) return@mapNotNull null
            val other = normalizeName(festival.name)
            if (!(other.contains(target) || target.contains(other))) return@mapNotNull null
            val distance = haversine(latitude, longitude, requireNotNull(festival.latitude), requireNotNull(festival.longitude))
            if (distance > DUPLICATE_RADIUS_METERS) return@mapNotNull null
            LandmarkDuplicateView(id, festival.kind, festival.name, distance.roundToInt())
        }.sortedBy { it.distanceMeters }
    }

    @Transactional(readOnly = true)
    fun tourApiPrefill(contentId: String): LandmarkTourApiPrefillView {
        val attraction = attractionRepository.findByTourApiContentId(contentId.trim())
            ?: throw LandmarkTourApiNotFoundException()
        val info = operatingInfoRepository.findByAttractionId(requireNotNull(attraction.id))
        return LandmarkTourApiPrefillView(
            contentId = attraction.tourApiContentId,
            name = attraction.title,
            roadAddress = attraction.addressMain,
            latitude = attraction.latitude,
            longitude = attraction.longitude,
            operatingHours = info?.operatingHours,
            closedDays = info?.closedDays,
            admissionFee = info?.admissionFee,
            parking = info?.parking,
        )
    }

    private fun findLandmarkFestival(festivalId: Long): Festival {
        val festival = festivalRepository.findByIdOrNull(festivalId) ?: throw LandmarkNotFoundException()
        if (festival.kind !in FestivalKind.LANDMARKS) throw LandmarkNotFoundException()
        return festival
    }

    private fun SaveLandmarkCommand.normalized(): SaveLandmarkCommand = when (kind) {
        FestivalKind.SUNRISE -> copy(
            preDawnEntry = preDawnEntry ?: LandmarkPreDawnEntry.UNKNOWN,
            placeType = null,
            storeType = null,
            startsOn = null,
            endsOn = null,
            endDateStatus = null,
            lightingStatus = null,
            lightsOnAt = null,
            lightsOffAt = null,
            lightingNote = null,
            closedWeekdays = emptySet(),
            usageConditions = emptySet(),
            admissionFee = admissionFee.takeUnless { freeAdmission },
        )
        FestivalKind.TREE -> {
            val store = placeType == LandmarkPlaceType.STORE
            val lightingConfirmed = lightingStatus == LandmarkLightingStatus.CONFIRMED
            copy(
                endsOn = endsOn.takeUnless { endDateStatus == LandmarkEndDateStatus.UNDECIDED },
                lightingNote = lightingNote.takeIf { lightingConfirmed },
                preDawnEntry = null,
                storeType = storeType.takeIf { store },
                closedWeekdays = closedWeekdays.takeIf { store }.orEmpty(),
                usageConditions = usageConditions.takeIf { store }.orEmpty(),
                lightsOnAt = lightsOnAt.takeIf { lightingConfirmed },
                lightsOffAt = lightsOffAt.takeIf { lightingConfirmed },
                admissionFee = admissionFee.takeUnless { freeAdmission },
            )
        }
        FestivalKind.FESTIVAL -> throw LandmarkInvalidException()
    }

    private fun validateDraft(command: SaveLandmarkCommand, festivalId: Long?) {
        if ((command.latitude == null) != (command.longitude == null)) throw LandmarkInvalidException()
        if (command.kind == FestivalKind.TREE) {
            val startsOn = command.startsOn ?: throw LandmarkInvalidException()
            if (command.endsOn != null && command.endsOn.isBefore(startsOn)) throw LandmarkInvalidException()
        }
        if (command.dateRules.any { it.endsOn.isBefore(it.startsOn) }) throw LandmarkInvalidException()
        val eventIds = command.eventFestivalIds
        if (eventIds.size != eventIds.toSet().size || festivalId in eventIds) throw LandmarkInvalidException()
        if (eventIds.isNotEmpty()) {
            val events = festivalRepository.findAllById(eventIds)
            if (events.size != eventIds.size || events.any { it.kind != FestivalKind.FESTIVAL }) throw LandmarkInvalidException()
        }
    }

    private fun publishRequirement(festival: Festival, landmark: FestivalLandmark?): LandmarkPublishRequirement =
        LandmarkPublishRequirement(
            kind = festival.kind,
            regionLabel = landmark?.regionLabel,
            latitude = festival.latitude,
            longitude = festival.longitude,
            sourceCount = sourceRepository.countByFestivalId(requireNotNull(festival.id)).toInt(),
            placeType = landmark?.placeType,
            storeType = landmark?.storeType,
            endDateStatus = landmark?.endDateStatus,
            endsOn = festival.endsOn,
            lightingStatus = landmark?.lightingStatus,
            lightsOnAt = landmark?.lightsOnAt,
            lightsOffAt = landmark?.lightsOffAt,
        )

    private fun SaveLandmarkCommand.publishRequirement(): LandmarkPublishRequirement = LandmarkPublishRequirement(
        kind = kind,
        regionLabel = regionLabel,
        latitude = latitude,
        longitude = longitude,
        sourceCount = sources.size,
        placeType = placeType,
        storeType = storeType,
        endDateStatus = endDateStatus,
        endsOn = endsOn,
        lightingStatus = lightingStatus,
        lightsOnAt = lightsOnAt,
        lightsOffAt = lightsOffAt,
    )

    private fun SaveLandmarkCommand.toFestivalCommand(existing: Festival?, today: LocalDate): SaveFestivalCommand {
        val treeDates = kind == FestivalKind.TREE
        return SaveFestivalCommand(
            kind = kind,
            name = name,
            venue = viewpointName,
            // 일출 명소는 기간이 없지만 festivals.start_date 가 필수라 처음 등록한 날을 그대로 둔다.
            startsOn = if (treeDates) requireNotNull(startsOn) else existing?.startsOn ?: today,
            // 새해 해돋이 기간이 저장된 일출은 화면에 기간 칸이 없으므로 저장된 종료일을 지킨다.
            endsOn = if (treeDates) endsOn else existing?.takeIf { it.kind == FestivalKind.SUNRISE }?.endsOn,
            roadAddress = roadAddress,
            latitude = latitude,
            longitude = longitude,
            homepageUrl = existing?.homepageUrl,
            phoneNumber = existing?.phoneNumber,
            hostOrganization = existing?.hostOrganization,
            organizingInstitution = existing?.organizingInstitution,
            isDateConfirmed = !treeDates || endDateStatus == LandmarkEndDateStatus.CONFIRMED,
        )
    }

    private fun FestivalLandmark.applyCommand(command: SaveLandmarkCommand) {
        regionLabel = command.regionLabel
        tourApiContentId = command.tourApiContentId
        placeType = command.placeType
        storeType = command.storeType
        endDateStatus = command.endDateStatus
        lightingStatus = command.lightingStatus
        lightsOnAt = command.lightsOnAt
        lightsOffAt = command.lightsOffAt
        lightingNote = command.lightingNote
        preDawnEntry = command.preDawnEntry
        closedWeekdays = command.closedWeekdays
        closedDaysNote = command.closedDaysNote
        freeAdmission = command.freeAdmission
        usageConditions = command.usageConditions
        parkingName = command.parkingName
        parkingAddress = command.parkingAddress
        parkingFee = command.parkingFee
        parkingNote = command.parkingNote
        photoCredit = command.photoCredit
        lastVerifiedOn = command.sources.maxOfOrNull { it.verifiedOn }
    }

    private fun FestivalEditorial.applyCommand(command: SaveLandmarkCommand) {
        hook = command.intro
        operatingHours = command.operatingHours
        admissionFee = command.admissionFee
        directionsTransit = command.transit
        heroImageUrl = command.photoKeys.firstOrNull()
        command.notes.periodNote?.let { periodNote = it.ifEmpty { null } }
        command.notes.placeNote?.let { placeNote = it.ifEmpty { null } }
        command.notes.operatingHoursNote?.let { operatingHoursNote = it.ifEmpty { null } }
        command.notes.admissionFeeNote?.let { admissionFeeNote = it.ifEmpty { null } }
        command.notes.caution?.let { caution = it.ifEmpty { null } }
        command.notes.cautionNote?.let { cautionNote = it.ifEmpty { null } }
        command.notes.directionsCar?.let { directionsCar = it.ifEmpty { null } }
    }

    private fun replaceChildren(festivalId: Long, editorialId: Long, command: SaveLandmarkCommand) {
        highlightRepository.deleteByFestivalEditorialId(editorialId)
        photoRepository.deleteByFestivalId(festivalId)
        checkRepository.deleteByFestivalId(festivalId)
        dateRuleRepository.deleteByFestivalId(festivalId)
        sourceRepository.deleteByFestivalId(festivalId)
        eventRepository.deleteByFestivalId(festivalId)
        saveChildren(festivalId, editorialId, command)
    }

    private fun saveChildren(festivalId: Long, editorialId: Long, command: SaveLandmarkCommand) {
        highlightRepository.saveAll(
            command.tips.mapIndexed { index, tip -> FestivalHighlight(editorialId, index + 1, tip.title, tip.body) },
        )
        photoRepository.saveAll(command.photoKeys.mapIndexed { index, key -> LandmarkPhoto(festivalId, index + 1, key) })
        checkRepository.saveAll(
            command.checks.mapIndexed { index, check -> LandmarkCheck(festivalId, index + 1, check.title, check.body) },
        )
        dateRuleRepository.saveAll(
            command.dateRules.mapIndexed { index, rule ->
                LandmarkDateRule(festivalId, index + 1, rule.startsOn, rule.endsOn, rule.ruleType, rule.content, rule.alternative)
            },
        )
        sourceRepository.saveAll(
            command.sources.mapIndexed { index, source ->
                LandmarkSource(festivalId, index + 1, source.name, source.url, source.sourceType, source.verifiedOn)
            },
        )
        eventRepository.saveAll(command.eventFestivalIds.mapIndexed { index, id -> LandmarkEvent(festivalId, index + 1, id) })
    }

    private fun LandmarkAdminRow.toSummary(today: LocalDate): LandmarkAdminSummaryView {
        val tree = festival.kind == FestivalKind.TREE
        val endsOn = festival.endsOn.takeIf { tree }
        val confirmedEnd = landmark?.endDateStatus == LandmarkEndDateStatus.CONFIRMED
        val ended = confirmedEnd && endsOn != null && endsOn.isBefore(today)
        val stale = landmark?.lastVerifiedOn?.isBefore(today.minusDays(RECHECK_AFTER_DAYS)) ?: true
        val uncertainEnd = landmark?.endDateStatus in UNCERTAIN_END_DATE_STATUSES
        val daysLeft = endsOn?.let { ChronoUnit.DAYS.between(today, it) }
        return LandmarkAdminSummaryView(
            festivalId = requireNotNull(festival.id),
            kind = festival.kind,
            name = festival.name,
            regionLabel = landmark?.regionLabel,
            placeType = landmark?.placeType,
            storeType = landmark?.storeType,
            status = editorialStatus ?: FestivalEditorialStatus.DRAFT,
            startsOn = festival.startsOn.takeIf { tree },
            endsOn = endsOn,
            endDateStatus = landmark?.endDateStatus,
            lastVerifiedOn = landmark?.lastVerifiedOn,
            needsRecheck = (stale || uncertainEnd) && !ended,
            endsInDays = daysLeft?.takeIf { confirmedEnd && it in 0..ENDING_SOON_DAYS },
        )
    }

    private fun recheckCriteria(today: LocalDate) = LandmarkAdminSearchCondition.Recheck(
        verifiedBefore = today.minusDays(RECHECK_AFTER_DAYS),
        uncertainEndDateStatuses = UNCERTAIN_END_DATE_STATUSES,
        activeOn = today,
        confirmedEndDateStatus = LandmarkEndDateStatus.CONFIRMED,
    )

    private fun endingCriteria(today: LocalDate) = LandmarkAdminSearchCondition.Ending(
        from = today,
        to = today.plusDays(ENDING_SOON_DAYS),
        endDateStatus = LandmarkEndDateStatus.CONFIRMED,
    )

    private fun normalizeName(name: String): String = name.filterNot(Char::isWhitespace).lowercase()

    private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
        return EARTH_RADIUS_METERS * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun audit(adminId: Long, action: AdminAuditAction, festivalId: Long) {
        adminAuditRecorder.record(
            RecordAdminAuditCommand(
                adminId = adminId,
                action = action,
                targetType = AdminAuditTargetType.FESTIVAL,
                targetId = festivalId,
            ),
        )
    }

    companion object {
        private val UNCERTAIN_END_DATE_STATUSES = listOf(LandmarkEndDateStatus.ESTIMATED, LandmarkEndDateStatus.UNDECIDED)
        private const val RECHECK_AFTER_DAYS = 30L
        private const val ENDING_SOON_DAYS = 14L
        private const val DUPLICATE_RADIUS_METERS = 200.0
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        private const val MIN_COS = 0.01
    }
}
