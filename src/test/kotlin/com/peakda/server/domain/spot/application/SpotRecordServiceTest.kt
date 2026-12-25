package com.peakda.server.domain.spot.application

import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.exception.SpotRecordInvalidAffiliateLinkException
import com.peakda.server.domain.spot.exception.SpotRecordInvalidContentLinkException
import com.peakda.server.domain.spot.exception.SpotRecordInvalidStatusException
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.SpotRecordPlant
import com.peakda.server.domain.spot.entity.SpotRecordPlantId
import com.peakda.server.domain.spot.entity.SpotRecordPhoto
import com.peakda.server.domain.spot.exception.SpotRecordNotFoundException
import com.peakda.server.domain.spot.presentation.response.SpotRecordResponse
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordPlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.context.ApplicationEventPublisher
import org.springframework.test.util.ReflectionTestUtils
import java.time.Instant
import java.util.Optional

class SpotRecordServiceTest {

    private val spotRecordRepository = mock(SpotRecordRepository::class.java)
    private val spotRecordPhotoRepository = mock(SpotRecordPhotoRepository::class.java)
    private val spotRecordPlantRepository = mock(SpotRecordPlantRepository::class.java)
    private val plantRepository = mock(PlantRepository::class.java)
    private val spotService = mock(SpotService::class.java)
    private val winterSpotService = mock(WinterSpotService::class.java)
    private val photoAccess = mock(SpotRecordPhotoAccessService::class.java)
    private val responseAssembler = mock(SpotRecordResponseAssembler::class.java)
    private val eventPublisher = mock(ApplicationEventPublisher::class.java)

    private val missionTracker = mock(SpotMissionTracker::class.java)

    private val service = SpotRecordService(
        spotRecordRepository,
        spotRecordPhotoRepository,
        spotRecordPlantRepository,
        plantRepository,
        spotService,
        winterSpotService,
        photoAccess,
        responseAssembler,
        eventPublisher,
        missionTracker,
    )

    @Test
    fun `본인 DRAFT 기록은 조회된다`() {
        val record = record(1L, userId = OWNER_ID, status = SpotRecordStatus.DRAFT)
        `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record))
        `when`(responseAssembler.assemble(record, OWNER_ID)).thenReturn(response(1L))

        val result = service.get(1L, OWNER_ID)

        assertThat(result.id).isEqualTo(1L)
    }

    @Test
    fun `타인의 DRAFT 기록 조회는 404 로 처리한다`() {
        val record = record(1L, userId = OWNER_ID, status = SpotRecordStatus.DRAFT)
        `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record))

        assertThatThrownBy { service.get(1L, OTHER_USER_ID) }.isInstanceOf(SpotRecordNotFoundException::class.java)
    }

    @Test
    fun `타인의 PUBLISHED 기록은 조회된다`() {
        val record = record(1L, userId = OWNER_ID, status = SpotRecordStatus.PUBLISHED)
        `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record))
        `when`(responseAssembler.assemble(record, OTHER_USER_ID)).thenReturn(response(1L))

        val result = service.get(1L, OTHER_USER_ID)

        assertThat(result.id).isEqualTo(1L)
    }

    @Test
    fun `비로그인 사용자는 게시된 기록을 조회한다`() {
        val record = record(1L, OWNER_ID, SpotRecordStatus.PUBLISHED)
        `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record))
        `when`(responseAssembler.assemble(record, null)).thenReturn(response(1L))

        assertThat(service.get(1L, null).id).isEqualTo(1L)
    }

    @Test
    fun `비로그인 사용자는 임시저장과 숨김 기록을 조회할 수 없다`() {
        for (status in listOf(SpotRecordStatus.DRAFT, SpotRecordStatus.HIDDEN)) {
            `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record(1L, OWNER_ID, status)))

            assertThatThrownBy { service.get(1L, null) }
                .isInstanceOf(SpotRecordNotFoundException::class.java)
        }
        org.mockito.Mockito.verifyNoInteractions(responseAssembler)
    }

    @Test
    fun `기록 생성 시 관련 콘텐츠 링크를 보정해 저장하고 플랫폼을 분류한다`() {
        val draft = record(1L, OWNER_ID, SpotRecordStatus.DRAFT)
        val spotInput = spotInput()
        `when`(spotService.findOrCreate(spotInput)).thenReturn(spot(100L))
        `when`(spotRecordRepository.findByUserIdAndStatusForUpdate(OWNER_ID, SpotRecordStatus.DRAFT)).thenReturn(draft)
        `when`(responseAssembler.assemble(draft, OWNER_ID)).thenReturn(response(1L))

        service.create(createCommand(spotInput, contentLinkUrl = " instagram.com/p/C5y7abc "))

        assertThat(draft.contentLinkUrl).isEqualTo("https://instagram.com/p/C5y7abc")
        assertThat(draft.contentLinkPlatform).isEqualTo(ContentLinkPlatform.INSTAGRAM)
        org.mockito.Mockito.verifyNoInteractions(eventPublisher)
    }

    @Test
    fun `임시저장을 덮어쓸 때 링크를 비워 보내면 기존 링크를 지운다`() {
        val draft = record(1L, OWNER_ID, SpotRecordStatus.DRAFT).apply {
            contentLinkUrl = "https://youtu.be/x"
            contentLinkPlatform = ContentLinkPlatform.YOUTUBE
        }
        val spotInput = spotInput()
        `when`(spotService.findOrCreate(spotInput)).thenReturn(spot(100L))
        `when`(spotRecordRepository.findByUserIdAndStatusForUpdate(OWNER_ID, SpotRecordStatus.DRAFT)).thenReturn(draft)
        `when`(responseAssembler.assemble(draft, OWNER_ID)).thenReturn(response(1L))

        service.create(createCommand(spotInput, contentLinkUrl = null))

        assertThat(draft.contentLinkUrl).isNull()
        assertThat(draft.contentLinkPlatform).isNull()
    }

    @Test
    fun `잘못된 링크로 생성하면 스팟을 만들기 전에 거절한다`() {
        assertThatThrownBy { service.create(createCommand(spotInput(), contentLinkUrl = "ftp://example.com/a")) }
            .isInstanceOf(SpotRecordInvalidContentLinkException::class.java)
        org.mockito.Mockito.verifyNoInteractions(spotService, spotRecordRepository)
    }

    @Test
    fun `수정 시 링크를 바꾸면 플랫폼을 다시 분류하고 빈 문자열이면 지우며 null 이면 유지한다`() {
        val record = record(1L, OWNER_ID, SpotRecordStatus.PUBLISHED).apply {
            contentLinkUrl = "https://www.instagram.com/p/old"
            contentLinkPlatform = ContentLinkPlatform.INSTAGRAM
        }
        `when`(spotRecordRepository.findByIdForUpdate(1L)).thenReturn(record)
        `when`(responseAssembler.assemble(record, OWNER_ID)).thenReturn(response(1L))

        service.update(updateCommand(contentLinkUrl = null))
        assertThat(record.contentLinkUrl).isEqualTo("https://www.instagram.com/p/old")
        assertThat(record.contentLinkPlatform).isEqualTo(ContentLinkPlatform.INSTAGRAM)

        service.update(updateCommand(contentLinkUrl = "https://blog.naver.com/louin/1"))
        assertThat(record.contentLinkUrl).isEqualTo("https://blog.naver.com/louin/1")
        assertThat(record.contentLinkPlatform).isEqualTo(ContentLinkPlatform.NAVER_BLOG)

        service.update(updateCommand(contentLinkUrl = "https://tistory.com/entry/1"))
        assertThat(record.contentLinkPlatform).isEqualTo(ContentLinkPlatform.UNSUPPORTED)

        service.update(updateCommand(contentLinkUrl = ""))
        assertThat(record.contentLinkUrl).isNull()
        assertThat(record.contentLinkPlatform).isNull()
    }

    @Test
    fun `기록 생성과 수정에서 광고·협찬 표시와 제휴 상품 링크를 저장하고 판매처를 분류한다`() {
        val draft = record(1L, OWNER_ID, SpotRecordStatus.DRAFT)
        val spotInput = spotInput()
        `when`(spotService.findOrCreate(spotInput)).thenReturn(spot(100L))
        `when`(spotRecordRepository.findByUserIdAndStatusForUpdate(OWNER_ID, SpotRecordStatus.DRAFT)).thenReturn(draft)
        `when`(spotRecordRepository.findByIdForUpdate(1L)).thenReturn(draft)
        `when`(responseAssembler.assemble(draft, OWNER_ID)).thenReturn(response(1L))

        service.create(
            createCommand(spotInput, contentLinkUrl = "https://youtu.be/x").copy(
                contentLinkType = ContentLinkType.SPONSORED,
                affiliateLinkUrl = "smartstore.naver.com/shop/products/1",
                affiliateProductName = "캠핑 의자",
            ),
        )

        assertThat(draft.contentLinkType).isEqualTo(ContentLinkType.SPONSORED)
        assertThat(draft.affiliateLinkUrl).isEqualTo("https://smartstore.naver.com/shop/products/1")
        assertThat(draft.affiliateLinkPlatform).isEqualTo(AffiliateLinkPlatform.NAVER_SHOPPING)
        assertThat(draft.affiliateProductName).isEqualTo("캠핑 의자")

        service.update(updateCommand(contentLinkUrl = null).copy(affiliateLinkUrl = "https://link.coupang.com/a/abc"))
        assertThat(draft.affiliateLinkPlatform).isEqualTo(AffiliateLinkPlatform.COUPANG)
        assertThat(draft.affiliateProductName).isEqualTo("캠핑 의자")
        assertThat(draft.contentLinkType).isEqualTo(ContentLinkType.SPONSORED)

        service.update(updateCommand(contentLinkUrl = "").copy(affiliateLinkUrl = ""))
        assertThat(draft.contentLinkUrl).isNull()
        assertThat(draft.contentLinkType).isNull()
        assertThat(draft.affiliateLinkUrl).isNull()
        assertThat(draft.affiliateLinkPlatform).isNull()
        assertThat(draft.affiliateProductName).isNull()
    }

    @Test
    fun `상품명 없는 제휴 상품 링크로 생성하면 스팟을 만들기 전에 거절한다`() {
        assertThatThrownBy {
            service.create(createCommand(spotInput(), contentLinkUrl = null).copy(affiliateLinkUrl = "https://coupa.ng/abc"))
        }.isInstanceOf(SpotRecordInvalidAffiliateLinkException::class.java)
        org.mockito.Mockito.verifyNoInteractions(spotService, spotRecordRepository)
    }

    @Test
    fun `숨김 기록은 작성자가 게시해도 상태와 게시 시각을 유지하고 기존 상태 오류로 거부한다`() {
        val publishedAt = Instant.parse("2026-11-01T00:00:00Z")
        val record = record(1L, OWNER_ID, SpotRecordStatus.HIDDEN).apply { this.publishedAt = publishedAt }
        `when`(spotRecordRepository.findByIdForUpdate(1L)).thenReturn(record)

        assertThatThrownBy { service.publish(1L, OWNER_ID) }
            .isInstanceOf(SpotRecordInvalidStatusException::class.java)
        assertThat(record.status).isEqualTo(SpotRecordStatus.HIDDEN)
        assertThat(record.publishedAt).isEqualTo(publishedAt)
        org.mockito.Mockito.verifyNoInteractions(spotRecordPlantRepository, spotRecordPhotoRepository, photoAccess, responseAssembler)
    }

    @Test
    fun `숨김 상태로 직접 생성할 수 없고 기존 초안에도 영향을 주지 않는다`() {
        val command = createCommand(spotInput(), null).copy(status = SpotRecordStatus.HIDDEN)
        assertThatThrownBy { service.create(command) }.isInstanceOf(SpotRecordInvalidStatusException::class.java)
        org.mockito.Mockito.verifyNoInteractions(spotService, spotRecordRepository, photoAccess)
    }

    @Test
    fun `게시 상태로 생성하면 커밋 뒤 알림을 위한 게시 이벤트를 낸다`() {
        val draft = record(1L, OWNER_ID, SpotRecordStatus.DRAFT)
        val spotInput = spotInput()
        val visitedDate = java.time.LocalDate.of(2026, 4, 1)
        `when`(spotService.findOrCreate(spotInput)).thenReturn(spot(100L))
        `when`(spotRecordRepository.findByUserIdAndStatusForUpdate(OWNER_ID, SpotRecordStatus.DRAFT)).thenReturn(draft)
        `when`(plantRepository.findAllById(setOf(10L)))
            .thenReturn(listOf(com.peakda.server.domain.spot.entity.Plant("벚꽃", status = com.peakda.server.domain.spot.entity.PlantStatus.ACTIVE)))
        `when`(photoAccess.lockForChange(OWNER_ID, emptySet(), setOf("photo.jpg"))).thenReturn(emptyMap())
        `when`(responseAssembler.assemble(draft, OWNER_ID)).thenReturn(response(1L))

        service.create(
            createCommand(spotInput, null).copy(
                visitedDate = visitedDate,
                bloomStage = BloomStage.PEAK,
                plantIds = listOf(10L),
                photoKeys = listOf("photo.jpg"),
                status = SpotRecordStatus.PUBLISHED,
            ),
        )

        org.mockito.Mockito.verify(eventPublisher).publishEvent(SpotRecordPublishedEvent(1L, OWNER_ID, visitedDate, listOf(10L)))
    }

    @Test
    fun `준비된 초안은 게시하고 게시 재요청은 최초 게시 시각과 응답을 유지한다`() {
        val record = record(1L, OWNER_ID, SpotRecordStatus.DRAFT).apply {
            visitedDate = java.time.LocalDate.of(2026, 11, 1)
            bloomStage = BloomStage.PEAK
        }
        `when`(spotRecordRepository.findByIdForUpdate(1L)).thenReturn(record)
        `when`(spotRecordPlantRepository.findByIdSpotRecordId(1L)).thenReturn(listOf(SpotRecordPlant(SpotRecordPlantId(1L, 10L))))
        `when`(spotRecordPhotoRepository.findBySpotRecordIdOrderBySortOrderAsc(1L)).thenReturn(listOf(SpotRecordPhoto(1L, "legacy.jpg", 1)))
        val expected = response(1L)
        `when`(responseAssembler.assemble(record, OWNER_ID)).thenReturn(expected)

        assertThat(service.publish(1L, OWNER_ID)).isEqualTo(expected)
        val publishedAt = record.publishedAt
        assertThat(record.status).isEqualTo(SpotRecordStatus.PUBLISHED)
        assertThat(publishedAt).isNotNull()
        assertThat(service.publish(1L, OWNER_ID)).isEqualTo(expected)
        assertThat(record.publishedAt).isEqualTo(publishedAt)
        org.mockito.Mockito.verify(spotRecordPlantRepository).findByIdSpotRecordId(1L)
        org.mockito.Mockito.verify(spotRecordPhotoRepository).findBySpotRecordIdOrderBySortOrderAsc(1L)
        org.mockito.Mockito.verifyNoInteractions(photoAccess)
        org.mockito.Mockito.verify(eventPublisher)
            .publishEvent(SpotRecordPublishedEvent(1L, OWNER_ID, java.time.LocalDate.of(2026, 11, 1), listOf(10L)))
    }

    @Test
    fun `꽃 입력이 선택인 명소는 식물과 개화 상태 없이 게시한다`() {
        val draft = record(1L, OWNER_ID, SpotRecordStatus.DRAFT)
        val spotInput = spotInput()
        `when`(spotService.findExisting(spotInput)).thenReturn(spot(100L))
        `when`(spotService.findOrCreate(spotInput)).thenReturn(spot(100L))
        `when`(winterSpotService.isBloomInputRequired(100L)).thenReturn(false)
        `when`(spotRecordRepository.findByUserIdAndStatusForUpdate(OWNER_ID, SpotRecordStatus.DRAFT)).thenReturn(draft)
        `when`(photoAccess.lockForChange(OWNER_ID, emptySet(), setOf("photo.jpg"))).thenReturn(emptyMap())
        `when`(responseAssembler.assemble(draft, OWNER_ID)).thenReturn(response(1L))

        service.create(publishWithoutBloom(spotInput))

        assertThat(draft.status).isEqualTo(SpotRecordStatus.PUBLISHED)
        assertThat(draft.bloomStage).isNull()
    }

    @Test
    fun `게시로 새로 채운 미션을 응답에 담고 임시저장이면 판정하지 않는다`() {
        val draft = record(1L, OWNER_ID, SpotRecordStatus.DRAFT)
        val spotInput = spotInput()
        `when`(spotService.findExisting(spotInput)).thenReturn(spot(100L))
        `when`(spotService.findOrCreate(spotInput)).thenReturn(spot(100L))
        `when`(spotRecordRepository.findByUserIdAndStatusForUpdate(OWNER_ID, SpotRecordStatus.DRAFT)).thenReturn(draft)
        `when`(photoAccess.lockForChange(OWNER_ID, emptySet(), setOf("photo.jpg"))).thenReturn(emptyMap())
        `when`(responseAssembler.assemble(draft, OWNER_ID)).thenReturn(response(1L))
        `when`(missionTracker.onRecordPublished(OWNER_ID, 100L)).thenReturn(listOf("record_winter", "record_tree"))

        assertThat(service.create(createCommand(spotInput, null)).completedMissions).isEmpty()
        org.mockito.Mockito.verifyNoInteractions(missionTracker)

        assertThat(service.create(publishWithoutBloom(spotInput)).completedMissions).containsExactly("record_winter", "record_tree")
    }

    @Test
    fun `꽃 입력이 필수인 명소는 식물과 개화 상태가 없으면 스팟을 만들지 않고 거절한다`() {
        val spotInput = spotInput()
        `when`(spotService.findExisting(spotInput)).thenReturn(spot(100L))
        `when`(winterSpotService.isBloomInputRequired(100L)).thenReturn(true)

        assertThatThrownBy { service.create(publishWithoutBloom(spotInput)) }
            .isInstanceOf(SpotRecordInvalidStatusException::class.java)
        org.mockito.Mockito.verify(spotService, org.mockito.Mockito.never()).findOrCreate(spotInput)
    }

    @Test
    fun `아직 없는 장소는 식물과 개화 상태가 없으면 거절한다`() {
        val spotInput = spotInput()
        `when`(spotService.findExisting(spotInput)).thenReturn(null)

        assertThatThrownBy { service.create(publishWithoutBloom(spotInput)) }
            .isInstanceOf(SpotRecordInvalidStatusException::class.java)
        org.mockito.Mockito.verify(spotService, org.mockito.Mockito.never()).findOrCreate(spotInput)
    }

    @Test
    fun `꽃 입력이 선택인 명소의 초안은 식물과 개화 상태 없이 게시한다`() {
        val record = record(1L, OWNER_ID, SpotRecordStatus.DRAFT).apply { visitedDate = java.time.LocalDate.of(2027, 1, 1) }
        `when`(spotRecordRepository.findByIdForUpdate(1L)).thenReturn(record)
        `when`(spotRecordPlantRepository.findByIdSpotRecordId(1L)).thenReturn(emptyList())
        `when`(spotRecordPhotoRepository.findBySpotRecordIdOrderBySortOrderAsc(1L)).thenReturn(listOf(SpotRecordPhoto(1L, "legacy.jpg", 1)))
        `when`(winterSpotService.isBloomInputRequired(100L)).thenReturn(false)
        `when`(responseAssembler.assemble(record, OWNER_ID)).thenReturn(response(1L))

        service.publish(1L, OWNER_ID)

        assertThat(record.status).isEqualTo(SpotRecordStatus.PUBLISHED)
    }

    private fun publishWithoutBloom(spotInput: SpotResolveInput) = createCommand(spotInput, null).copy(
        visitedDate = java.time.LocalDate.of(2027, 1, 1),
        photoKeys = listOf("photo.jpg"),
        status = SpotRecordStatus.PUBLISHED,
    )

    private fun spotInput() = SpotResolveInput(
        existingSpotId = 100L,
        type = SpotType.LOCAL,
        attractionId = null,
        name = "남산",
        address = null,
        latitude = 37.55,
        longitude = 126.99,
        kakaoPlaceId = null,
        userId = OWNER_ID,
    )

    private fun spot(id: Long): Spot {
        val spot = Spot(type = SpotType.LOCAL, name = "남산", latitude = 37.55, longitude = 126.99)
        ReflectionTestUtils.setField(spot, "id", id)
        return spot
    }

    private fun createCommand(spotInput: SpotResolveInput, contentLinkUrl: String?) = CreateSpotRecordCommand(
        userId = OWNER_ID,
        spot = spotInput,
        visitedDate = null,
        bloomStage = null,
        memo = null,
        contentLinkUrl = contentLinkUrl,
        plantIds = emptyList(),
        photoKeys = emptyList(),
        status = SpotRecordStatus.DRAFT,
    )

    private fun updateCommand(contentLinkUrl: String?) = UpdateSpotRecordCommand(
        recordId = 1L,
        userId = OWNER_ID,
        visitedDate = null,
        bloomStage = null,
        memo = null,
        contentLinkUrl = contentLinkUrl,
        plantIds = null,
        photoKeys = null,
    )

    private fun record(id: Long, userId: Long, status: SpotRecordStatus): SpotRecord {
        val record = SpotRecord(spotId = 100L, userId = userId, status = status)
        ReflectionTestUtils.setField(record, "id", id)
        return record
    }

    private fun response(id: Long) = SpotRecordResponse(
        id = id,
        spot = SpotRecordResponse.SpotSummary(id = 100L, type = SpotType.LOCAL, name = "남산", address = null, attractionId = null),
        user = SpotRecordResponse.UserSummary(id = OWNER_ID, nickname = "user", profileImageUrl = null),
        visitedDate = null,
        bloomStage = null,
        memo = null,
        plants = emptyList(),
        photos = emptyList(),
        status = SpotRecordStatus.PUBLISHED,
        publishedAt = null,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
    )

    companion object {
        private const val OWNER_ID = 1L
        private const val OTHER_USER_ID = 2L
    }
}
