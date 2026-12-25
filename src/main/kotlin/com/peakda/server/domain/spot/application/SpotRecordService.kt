package com.peakda.server.domain.spot.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPhoto
import com.peakda.server.domain.spot.entity.SpotRecordPlant
import com.peakda.server.domain.spot.entity.SpotRecordPlantId
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.exception.PlantInactiveException
import com.peakda.server.domain.spot.exception.PlantNotFoundException
import com.peakda.server.domain.spot.exception.SpotRecordForbiddenException
import com.peakda.server.domain.spot.exception.SpotRecordInvalidStatusException
import com.peakda.server.domain.spot.exception.SpotRecordNotFoundException
import com.peakda.server.domain.spot.presentation.response.SpotRecordResponse
import com.peakda.server.domain.spot.presentation.response.SpotRecordSummaryResponse
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordPlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
@Transactional
class SpotRecordService(
    private val spotRecordRepository: SpotRecordRepository,
    private val spotRecordPhotoRepository: SpotRecordPhotoRepository,
    private val spotRecordPlantRepository: SpotRecordPlantRepository,
    private val plantRepository: PlantRepository,
    private val spotService: SpotService,
    private val winterSpotService: WinterSpotService,
    private val photoAccess: SpotRecordPhotoAccessService,
    private val responseAssembler: SpotRecordResponseAssembler,
    private val eventPublisher: ApplicationEventPublisher,
    private val missionTracker: SpotMissionTracker,
) {

    fun create(command: CreateSpotRecordCommand): SpotRecordResponse {
        if (command.status == SpotRecordStatus.HIDDEN) throw SpotRecordInvalidStatusException()
        val links = SpotRecordContentLinkPolicy.resolve(SpotRecordLinks(), command.linkChange)
        validatePlantIds(command.plantIds)
        validatePhotoKeysCount(command.photoKeys.size)
        if (command.status == SpotRecordStatus.PUBLISHED) {
            requirePublishedReady(
                hasVisitedDate = command.visitedDate != null,
                hasBloomStage = command.bloomStage != null,
                plantIds = command.plantIds,
                photoKeys = command.photoKeys,
                findSpotId = { spotService.findExisting(command.spot)?.id },
            )
        }

        val spot = spotService.findOrCreate(command.spot)
        val spotId = requireNotNull(spot.id)
        val now = Instant.now()

        val existingDraft = spotRecordRepository.findByUserIdAndStatusForUpdate(command.userId, SpotRecordStatus.DRAFT)
        val record = if (existingDraft != null) {
            existingDraft.spotId = spotId
            existingDraft.visitedDate = command.visitedDate
            existingDraft.bloomStage = command.bloomStage
            existingDraft.memo = command.memo
            existingDraft.applyLinks(links)
            existingDraft.status = command.status
            existingDraft.publishedAt = if (command.status == SpotRecordStatus.PUBLISHED) now else null
            existingDraft
        } else {
            spotRecordRepository.save(
                SpotRecord(
                    spotId = spotId,
                    userId = command.userId,
                    visitedDate = command.visitedDate,
                    bloomStage = command.bloomStage,
                    memo = command.memo,
                    status = command.status,
                    publishedAt = if (command.status == SpotRecordStatus.PUBLISHED) now else null,
                ).apply { applyLinks(links) }
            )
        }

        val recordId = requireNotNull(record.id)
        replacePlants(recordId, command.plantIds)
        replacePhotos(recordId, command.userId, command.photoKeys)
        val completedMissions = if (record.status == SpotRecordStatus.PUBLISHED) onPublished(record, command.plantIds) else emptyList()
        return responseAssembler.assemble(record, command.userId).copy(completedMissions = completedMissions)
    }

    fun update(command: UpdateSpotRecordCommand): SpotRecordResponse {
        val record = loadOwned(command.recordId, command.userId)
        command.visitedDate?.let { record.visitedDate = it }
        command.bloomStage?.let { record.bloomStage = it }
        command.memo?.let { record.memo = it.takeIf { value -> value.isNotEmpty() } }
        record.applyLinks(SpotRecordContentLinkPolicy.resolve(record.links(), command.linkChange))
        command.plantIds?.let {
            validatePlantIds(it)
            replacePlants(command.recordId, it)
        }
        command.photoKeys?.let {
            validatePhotoKeysCount(it.size)
            replacePhotos(command.recordId, command.userId, it)
        }
        return responseAssembler.assemble(record, command.userId)
    }

    fun publish(recordId: Long, userId: Long): SpotRecordResponse {
        val record = loadOwned(recordId, userId)
        when (record.status) {
            SpotRecordStatus.PUBLISHED -> return responseAssembler.assemble(record, userId)
            SpotRecordStatus.HIDDEN -> throw SpotRecordInvalidStatusException()
            SpotRecordStatus.DRAFT -> Unit
        }
        val plantIds = spotRecordPlantRepository.findByIdSpotRecordId(recordId).map { it.plantId }
        val photoKeys = spotRecordPhotoRepository.findBySpotRecordIdOrderBySortOrderAsc(recordId).map { it.objectKey }
        requirePublishedReady(
            hasVisitedDate = record.visitedDate != null,
            hasBloomStage = record.bloomStage != null,
            plantIds = plantIds,
            photoKeys = photoKeys,
            findSpotId = { record.spotId },
        )
        record.status = SpotRecordStatus.PUBLISHED
        record.publishedAt = Instant.now()
        val completedMissions = onPublished(record, plantIds)
        return responseAssembler.assemble(record, userId).copy(completedMissions = completedMissions)
    }

    fun delete(recordId: Long, userId: Long) {
        val record = loadOwned(recordId, userId)
        val photos = spotRecordPhotoRepository.findBySpotRecordIdOrderBySortOrderAsc(recordId)
        val keys = photos.map { it.objectKey }.toSet()
        val locked = photoAccess.lockForChange(userId, keys, emptySet())
        spotRecordPlantRepository.deleteByIdSpotRecordId(recordId)
        spotRecordPhotoRepository.deleteBySpotRecordId(recordId)
        spotRecordRepository.delete(record)
        photoAccess.deleteUnreferenced(userId, keys, locked)
    }

    /** 사용자의 모든 스팟 기록(사진·식물·스토리지 객체 포함)을 삭제한다. 계정 탈퇴 시 사용. */
    fun deleteAllByUser(userId: Long) {
        val records = spotRecordRepository.findByUserIdForUpdate(userId)
        if (records.isEmpty()) return
        val recordIds = records.mapNotNull { it.id }
        val photos = spotRecordPhotoRepository.findBySpotRecordIdIn(recordIds)
        val keys = photos.map { it.objectKey }.toSet()
        val locked = photoAccess.lockForChange(userId, keys, emptySet())
        recordIds.forEach { recordId ->
            spotRecordPlantRepository.deleteByIdSpotRecordId(recordId)
            spotRecordPhotoRepository.deleteBySpotRecordId(recordId)
        }
        spotRecordRepository.deleteAll(records)
        photoAccess.deleteUnreferenced(userId, keys, locked)
    }

    /** 본인 기록은 DRAFT/PUBLISHED 상관없이 조회 가능. 타인 기록은 PUBLISHED 만 노출하고, DRAFT 는 404 로 응답해 존재 자체를 숨긴다. */
    @Transactional(readOnly = true)
    fun get(recordId: Long, userId: Long?): SpotRecordResponse {
        val record = spotRecordRepository.findById(recordId).orElseThrow { SpotRecordNotFoundException() }
        if (record.userId != userId && record.status != SpotRecordStatus.PUBLISHED) throw SpotRecordNotFoundException()
        return responseAssembler.assemble(record, userId)
    }

    @Transactional(readOnly = true)
    fun listBySpot(spotId: Long, userId: Long?, pageRequest: PageRequest): PageResponse<SpotRecordSummaryResponse> {
        val pageable = pageRequest.toPageable(Sort.by(Sort.Direction.DESC, "createdAt"))
        val page = spotRecordRepository.findBySpotIdAndStatus(spotId, SpotRecordStatus.PUBLISHED, pageable)
        val summariesById = responseAssembler.assembleSummaries(page.content, userId).associateBy { it.id }
        return page.map { record -> summariesById.getValue(requireNotNull(record.id)) }.toPageResponse()
    }

    @Transactional(readOnly = true)
    fun listMine(userId: Long, status: SpotRecordStatus, pageRequest: PageRequest): PageResponse<SpotRecordSummaryResponse> {
        val pageable = pageRequest.toPageable()
        val page = spotRecordRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable)
        val summariesById = responseAssembler.assembleSummaries(page.content, userId).associateBy { it.id }
        return page.map { record -> summariesById.getValue(requireNotNull(record.id)) }.toPageResponse()
    }

    private fun onPublished(record: SpotRecord, plantIds: List<Long>): List<String> {
        eventPublisher.publishEvent(
            SpotRecordPublishedEvent(requireNotNull(record.id), record.userId, requireNotNull(record.visitedDate), plantIds),
        )
        return missionTracker.onRecordPublished(record.userId, record.spotId)
    }

    private fun loadOwned(recordId: Long, userId: Long): SpotRecord {
        val record = spotRecordRepository.findByIdForUpdate(recordId) ?: throw SpotRecordNotFoundException()
        if (record.userId != userId) throw SpotRecordForbiddenException()
        return record
    }

    private fun SpotRecord.links() = SpotRecordLinks(contentLinkUrl, contentLinkType, affiliateLinkUrl, affiliateProductName)

    private fun SpotRecord.applyLinks(links: SpotRecordLinks) {
        contentLinkUrl = links.contentLinkUrl
        contentLinkPlatform = links.contentLinkUrl?.let { SpotRecordContentLinkPolicy.classify(it) }
        contentLinkType = links.contentLinkType
        affiliateLinkUrl = links.affiliateLinkUrl
        affiliateLinkPlatform = links.affiliateLinkUrl?.let { SpotRecordContentLinkPolicy.classifyAffiliate(it) }
        affiliateProductName = links.affiliateProductName
    }

    private fun validatePlantIds(plantIds: List<Long>) {
        if (plantIds.isEmpty()) return
        val distinctIds = plantIds.toSet()
        val plants = plantRepository.findAllById(distinctIds)
        if (plants.size != distinctIds.size) throw PlantNotFoundException()
        if (plants.any { it.status != PlantStatus.ACTIVE }) throw PlantInactiveException()
    }

    private fun validatePhotoKeysCount(size: Int) {
        if (size > 5) throw SpotRecordInvalidStatusException()
    }

    private fun requirePublishedReady(
        hasVisitedDate: Boolean,
        hasBloomStage: Boolean,
        plantIds: List<Long>,
        photoKeys: List<String>,
        findSpotId: () -> Long?,
    ) {
        if (!hasVisitedDate || photoKeys.isEmpty() || photoKeys.size > 5) throw SpotRecordInvalidStatusException()
        if (hasBloomStage && plantIds.isNotEmpty()) return
        val spotId = findSpotId()
        if (spotId == null || winterSpotService.isBloomInputRequired(spotId)) throw SpotRecordInvalidStatusException()
    }

    private fun replacePlants(recordId: Long, plantIds: List<Long>) {
        spotRecordPlantRepository.deleteByIdSpotRecordId(recordId)
        spotRecordPlantRepository.flush()
        if (plantIds.isEmpty()) return
        val entries = plantIds.distinct().map { SpotRecordPlant(SpotRecordPlantId(recordId, it)) }
        spotRecordPlantRepository.saveAll(entries)
    }

    private fun replacePhotos(recordId: Long, userId: Long, photoKeys: List<String>) {
        val existing = spotRecordPhotoRepository.findBySpotRecordIdOrderBySortOrderAsc(recordId)
        val existingByKey = existing.associateBy { it.objectKey }
        val existingKeys = existingByKey.keys
        val nextKeys = photoKeys.toList()
        val nextKeySet = nextKeys.toSet()
        val orphanedKeys = existingKeys - nextKeySet
        val locked = photoAccess.lockForChange(userId, existingKeys, nextKeySet)

        spotRecordPhotoRepository.deleteBySpotRecordId(recordId)
        spotRecordPhotoRepository.flush()
        nextKeys.forEachIndexed { index, key ->
            val upload = locked[key]
            val previous = existingByKey[key]
            val sized = upload?.takeIf { it.width != null }?.let { it.width to it.height }
                ?: previous?.let { it.width to it.height }
            spotRecordPhotoRepository.save(
                SpotRecordPhoto(
                    spotRecordId = recordId,
                    objectKey = key,
                    sortOrder = index + 1,
                    // 잠금을 기다리는 동안 backfill된 목록을 덮어쓰지 않는다. 미등록 legacy만 기존 값을 유지한다.
                    variantNames = upload?.variantNames ?: previous?.variantNames,
                    width = sized?.first,
                    height = sized?.second,
                )
            )
        }
        photoAccess.deleteUnreferenced(userId, orphanedKeys, locked)
    }
}
