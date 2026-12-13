package com.peakda.server.domain.cardnews.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.exception.CardNewsInvalidException
import com.peakda.server.domain.cardnews.exception.CardNewsInvalidPeriodException
import com.peakda.server.domain.cardnews.exception.CardNewsNotFoundException
import com.peakda.server.domain.cardnews.exception.CardNewsSpotInvalidException
import com.peakda.server.domain.cardnews.exception.CardNewsSpotRequiredException
import com.peakda.server.domain.cardnews.exception.PartnerLinkNotFoundException
import com.peakda.server.domain.cardnews.repository.CardNewsPartnerLinkRepository
import com.peakda.server.domain.cardnews.repository.CardNewsRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSlideRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSpotRepository
import com.peakda.server.domain.cardnews.repository.PartnerLinkClickRepository
import com.peakda.server.domain.collection.entity.CollectionSeason
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.seasonal.entity.Estimator
import com.peakda.server.domain.seasonal.entity.SeasonalBloomEstimate
import com.peakda.server.domain.seasonal.repository.SeasonalBloomEstimateRepository
import com.peakda.server.domain.spot.application.SpotRecordPhotoUrlResolver
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotFavorite
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPhoto
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Transactional
class CardNewsIntegrationTest : IntegrationTestSupport() {

    @Autowired lateinit var adminService: CardNewsAdminService
    @Autowired lateinit var queryService: CardNewsQueryService
    @Autowired lateinit var clickService: PartnerLinkClickService
    @Autowired lateinit var cardNewsRepository: CardNewsRepository
    @Autowired lateinit var slideRepository: CardNewsSlideRepository
    @Autowired lateinit var cardNewsSpotRepository: CardNewsSpotRepository
    @Autowired lateinit var partnerLinkRepository: CardNewsPartnerLinkRepository
    @Autowired lateinit var clickRepository: PartnerLinkClickRepository
    @Autowired lateinit var spotRepository: SpotRepository
    @Autowired lateinit var spotFavoriteRepository: SpotFavoriteRepository
    @Autowired lateinit var entityManager: EntityManager
    @Autowired lateinit var estimateRepository: SeasonalBloomEstimateRepository
    @Autowired lateinit var spotRecordRepository: SpotRecordRepository
    @Autowired lateinit var spotRecordPhotoRepository: SpotRecordPhotoRepository
    @Autowired lateinit var spotRecordPhotoUrlResolver: SpotRecordPhotoUrlResolver

    private var nextAttractionId = 990_000L

    @Test
    fun `이번 주 가볼 곳은 노출 중인 대표 명소 추천 중 최근 발행 1개이고 숨긴 명소를 빼고 칩 4개까지 준다`() {
        val sokcho = spot("속초 엑스포 타워", "강원특별자치도 속초시 엑스포로 72")
        val hidden = spot("숨긴 명소", "충청북도 단양군 단양읍", visible = false)
        val gyeongju = spot("경주 동궁과 월지", "경상북도 경주시 원화로 102")
        val gangneung = spot("강릉 경포대", "강원특별자치도 강릉시 경포로 365")
        val seoul = spot("청계천", "서울특별시 종로구 창신동")
        val busan = spot("해운대", "부산광역시 해운대구 우동")
        val older = create(recommendation(spots = listOf(sokcho)), publishedAt = Instant.parse("2026-12-10T00:00:00Z"))
        val newer = create(
            recommendation(spots = listOf(sokcho, hidden, gyeongju, gangneung, seoul, busan)),
            publishedAt = Instant.parse("2026-12-12T00:00:00Z"),
        )
        create(recommendation(spots = listOf(sokcho)).copy(representative = false), publishedAt = Instant.parse("2026-12-14T00:00:00Z"))
        create(
            recommendation(spots = listOf(sokcho)).copy(exposureEndsOn = TODAY.minusDays(1)),
            publishedAt = Instant.parse("2026-12-15T00:00:00Z"),
        )

        val featured = requireNotNull(queryService.explore(TODAY).featured)

        assertThat(featured.card.cardNews.id).isEqualTo(newer).isNotEqualTo(older)
        assertThat(featured.spots.map { it.spot.id }).containsExactly(sokcho, gyeongju, gangneung, seoul)
        assertThat(featured.spots.map { it.link.chipOrder }).containsExactly(1, 3, 4, 5)
        assertThat(featured.spots.first().region).isEqualTo("강원 속초시")
        assertThat(featured.regionText).isEqualTo("강원·경북·서울")
        assertThat(featured.card.spots.map { it.spot.id }).containsExactly(sokcho, gyeongju, gangneung, seoul, busan)
    }

    @Test
    fun `대표 글의 명소가 모두 숨겨져 있으면 이번 주 가볼 곳은 null 이다`() {
        create(recommendation(spots = listOf(spot("숨긴 명소", "강원 속초시", visible = false))))

        assertThat(queryService.explore(TODAY).featured).isNull()
    }

    @Test
    fun `계절 이야기는 노출 중인 글만, 다른 계절은 오늘 시즌의 모음에 남긴 지난 글만, 모음은 둘 다 준다`() {
        val inWindow = create(story(), publishedAt = Instant.parse("2026-12-15T00:00:00Z"))
        create(story().copy(exposureStartsOn = TODAY.plusDays(1), exposureEndsOn = TODAY.plusDays(7)))
        val keptWinter = create(
            story().copy(exposureStartsOn = TODAY.minusDays(30), exposureEndsOn = TODAY.minusDays(20), keepInArchive = true),
            publishedAt = Instant.parse("2026-11-20T00:00:00Z"),
        )
        create(story().copy(exposureStartsOn = TODAY.minusDays(30), exposureEndsOn = TODAY.minusDays(20)))
        val keptSummer = create(
            story().copy(season = CollectionSeason.SUMMER, exposureStartsOn = TODAY.minusDays(150), exposureEndsOn = TODAY.minusDays(140), keepInArchive = true),
            publishedAt = Instant.parse("2026-07-20T00:00:00Z"),
        )
        create(story().copy(status = CardNewsStatus.DRAFT))

        val explore = queryService.explore(TODAY)
        val archive = queryService.archive(CardNewsType.SEASON_STORY, TODAY, PageRequest.of(0, 20))

        assertThat(explore.seasonStories.map { it.cardNews.id }).containsExactly(inWindow)
        assertThat(explore.otherSeasonStories.map { it.cardNews.id }).containsExactly(keptWinter)
        assertThat(archive.content.map { it.cardNews.id }).containsExactly(inWindow, keptWinter, keptSummer)
        assertThat(queryService.archive(CardNewsType.SPOT_RECOMMENDATION, TODAY, PageRequest.of(0, 20)).content).isEmpty()
    }

    @Test
    fun `목록 카드에는 숨긴 명소를 뺀 연결 명소를 칩 순서대로 담는다`() {
        val sokcho = spot("속초 엑스포 타워", "강원특별자치도 속초시 엑스포로 72")
        val hidden = spot("숨긴 명소", "충청북도 단양군", visible = false)
        val jeongdongjin = spot("정동진", "강원특별자치도 강릉시 강동면")
        val first = create(story().copy(spots = listOf(spotCommand(hidden), spotCommand(jeongdongjin), spotCommand(sokcho))), publishedAt = Instant.parse("2026-12-15T00:00:00Z"))
        val second = create(story().copy(spots = listOf(spotCommand(sokcho))), publishedAt = Instant.parse("2026-12-14T00:00:00Z"))
        val noSpots = create(story(), publishedAt = Instant.parse("2026-12-13T00:00:00Z"))

        val cards = queryService.explore(TODAY).seasonStories.associateBy { it.cardNews.id }
        val archived = queryService.archive(CardNewsType.SEASON_STORY, TODAY, PageRequest.of(0, 20)).content.associateBy { it.cardNews.id }

        assertThat(cards.getValue(first).spots.map { it.spot.id }).containsExactly(jeongdongjin, sokcho)
        assertThat(cards.getValue(first).spots.map { it.link.chipOrder }).containsExactly(2, 3)
        assertThat(cards.getValue(first).spots.first().region).isEqualTo("강원 강릉시")
        assertThat(cards.getValue(second).spots.map { it.spot.id }).containsExactly(sokcho)
        assertThat(cards.getValue(noSpots).spots).isEmpty()
        assertThat(archived.getValue(first).spots.map { it.spot.id }).containsExactly(jeongdongjin, sokcho)
    }

    @Test
    fun `상세는 발행했고 노출이 시작된 글만 주고 숨긴 명소까지 순서대로, 사용자의 찜과 알림 여부, 활성 제휴 링크만 준다`() {
        val sokcho = spot("속초 엑스포 타워", "강원특별자치도 속초시 엑스포로 72")
        val hidden = spot("숨긴 명소", "충청북도 단양군", visible = false)
        val jeonju = spot("전주 한옥마을", "전북특별자치도 전주시 완산구")
        spotFavoriteRepository.saveAndFlush(SpotFavorite(userId = USER_ID, spotId = sokcho, notifyEnabled = false))
        val id = create(
            recommendation(spots = listOf(jeonju, hidden, sokcho)).copy(
                partnerLinks = listOf(link("숙소", active = true), link("체험", active = false)),
            ),
        )

        val detail = queryService.detail(id, USER_ID, TODAY)

        assertThat(detail.spots.map { it.spot.id }).containsExactly(jeonju, hidden, sokcho)
        assertThat(detail.spots.map { it.spot.visible }).containsExactly(true, false, true)
        assertThat(detail.spots.map { it.favorited }).containsExactly(false, false, true)
        assertThat(detail.spots.map { it.notifyEnabled }).containsExactly(false, false, false)
        assertThat(detail.spots.map { it.status }).containsOnlyNulls()
        assertThat(detail.regionText).isEqualTo("전북·충북·강원")
        assertThat(detail.slides.map { it.imageKey }).containsExactly("slide-1.webp", "slide-2.webp")
        assertThat(detail.partnerLinks.map { it.name }).containsExactly("숙소")
        assertThat(queryService.detail(id, null, TODAY).spots.map { it.favorited }).containsOnly(false)

        val draft = create(story().copy(status = CardNewsStatus.DRAFT))
        val future = create(story().copy(exposureStartsOn = TODAY.plusDays(1), exposureEndsOn = TODAY.plusDays(2)))
        assertThatThrownBy { queryService.detail(draft, null, TODAY) }.isInstanceOf(CardNewsNotFoundException::class.java)
        assertThatThrownBy { queryService.detail(future, null, TODAY) }.isInstanceOf(CardNewsNotFoundException::class.java)
    }

    @Test
    fun `수정하면 남긴 제휴 링크 id 를 유지하고 빠진 링크를 지우며 발행 시각은 다시 발행해도 유지한다`() {
        val id = create(story().copy(partnerLinks = listOf(link("A"), link("B"))))
        val publishedAt = cardNewsRepository.findById(id).get().publishedAt
        val (a, b) = partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(id).map { requireNotNull(it.id) }

        adminService.update(ADMIN_ID, id, story().copy(partnerLinks = listOf(link("B2", linkId = b), link("C"))))
        flushAndClear()

        val links = partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(id)
        assertThat(links.map { it.id }).first().isEqualTo(b)
        assertThat(links.map { it.name to it.sortOrder }).containsExactly("B2" to 1, "C" to 2)
        assertThat(partnerLinkRepository.findById(a)).isEmpty()
        assertThat(cardNewsRepository.findById(id).get().publishedAt).isEqualTo(publishedAt)

        adminService.update(ADMIN_ID, id, story().copy(status = CardNewsStatus.DRAFT))
        flushAndClear()
        assertThat(cardNewsRepository.findById(id).get().publishedAt).isNull()
        assertThat(partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(id)).isEmpty()
    }

    @Test
    fun `저장 요청의 기간, 연결 명소, 제휴 링크를 검증한다`() {
        val sokcho = spot("속초", "강원 속초시")
        val other = create(story().copy(partnerLinks = listOf(link("다른 글 링크"))))
        val otherLinkId = requireNotNull(partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(other).single().id)

        assertThatThrownBy { adminService.create(ADMIN_ID, story().copy(exposureEndsOn = TODAY.minusDays(1), exposureStartsOn = TODAY)) }
            .isInstanceOf(CardNewsInvalidPeriodException::class.java)
        assertThatThrownBy { adminService.create(ADMIN_ID, recommendation(spots = emptyList())) }
            .isInstanceOf(CardNewsSpotRequiredException::class.java)
        assertThatThrownBy { adminService.create(ADMIN_ID, recommendation(spots = listOf(sokcho, sokcho))) }
            .isInstanceOf(CardNewsSpotInvalidException::class.java)
        assertThatThrownBy { adminService.create(ADMIN_ID, recommendation(spots = listOf(Long.MAX_VALUE))) }
            .isInstanceOf(CardNewsSpotInvalidException::class.java)
        assertThatThrownBy { adminService.create(ADMIN_ID, story().copy(partnerLinks = listOf(link("남의 링크", linkId = otherLinkId)))) }
            .isInstanceOf(PartnerLinkNotFoundException::class.java)
        assertThatThrownBy { adminService.create(ADMIN_ID, story().copy(slideImageKeys = listOf(" "))) }
            .isInstanceOf(CardNewsInvalidException::class.java)
        listOf("https://partner.example.com/a|b", "javascript:alert(1)", "https:///path", "ftp://partner.example.com").forEach { url ->
            assertThatThrownBy { adminService.create(ADMIN_ID, story().copy(partnerLinks = listOf(link("잘못된 주소", url = url)))) }
                .isInstanceOf(CardNewsInvalidException::class.java)
        }
        val ownLinkId = requireNotNull(partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(other).single().id)
        assertThatThrownBy {
            adminService.update(ADMIN_ID, other, story().copy(partnerLinks = listOf(link("A", linkId = ownLinkId), link("B", linkId = ownLinkId))))
        }.isInstanceOf(CardNewsInvalidException::class.java)
        assertThat(adminService.create(ADMIN_ID, recommendation(spots = emptyList()).copy(status = CardNewsStatus.DRAFT))).isPositive()
    }

    @Test
    fun `제휴 링크 클릭은 발행한 글의 활성 링크만 기록하고 URL 을 돌려준다`() {
        val published = create(story().copy(partnerLinks = listOf(link("숙소"), link("꺼짐", active = false))))
        val draft = create(story().copy(status = CardNewsStatus.DRAFT, partnerLinks = listOf(link("임시"))))
        val (active, inactive) = partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(published).map { requireNotNull(it.id) }
        val draftLink = requireNotNull(partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(draft).single().id)
        val clickedAt = Instant.parse("2026-12-16T03:00:00Z")

        val url = clickService.click(active, "device-1", clickedAt, TODAY)

        assertThat(url.toString()).isEqualTo("https://partner.example.com/sukso")
        val click = clickRepository.findAll().single()
        assertThat(listOf(click.linkId, click.cardNewsId)).containsExactly(active, published)
        assertThat(click.deviceId).isEqualTo("device-1")
        assertThat(click.clickedAt).isEqualTo(clickedAt)
        assertThatThrownBy { clickService.click(inactive, "device-1", clickedAt, TODAY) }.isInstanceOf(PartnerLinkNotFoundException::class.java)
        assertThatThrownBy { clickService.click(draftLink, "device-1", clickedAt, TODAY) }.isInstanceOf(PartnerLinkNotFoundException::class.java)
        assertThatThrownBy { clickService.click(Long.MAX_VALUE, "device-1", clickedAt, TODAY) }.isInstanceOf(PartnerLinkNotFoundException::class.java)
        assertThatThrownBy { clickService.click(active, "device-1", clickedAt, LocalDate.of(2026, 12, 1)) }
            .isInstanceOf(PartnerLinkNotFoundException::class.java)
        assertThat(clickRepository.count()).isEqualTo(1)

        adminService.delete(ADMIN_ID, published)
        flushAndClear()
        assertThat(cardNewsRepository.findById(published)).isEmpty()
        assertThat(slideRepository.findByCardNewsIdOrderBySortOrderAsc(published)).isEmpty()
        assertThat(partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(published)).isEmpty()
        assertThat(clickRepository.count()).isEqualTo(1)
    }

    @Test
    fun `관리자 상세는 숨긴 명소와 비활성 링크도 준다`() {
        val hidden = spot("숨긴 명소", "충청북도 단양군", visible = false)
        val id = create(recommendation(spots = listOf(hidden)).copy(partnerLinks = listOf(link("꺼짐", active = false))))

        val detail = adminService.detail(id)

        assertThat(detail.spots.map { it.spot.id }).containsExactly(hidden)
        assertThat(detail.partnerLinks.map { it.active }).containsExactly(false)
        assertThat(cardNewsSpotRepository.findByCardNewsIdOrderByChipOrderAsc(id).single().sourceNote).isEqualTo("구청 공지")
    }

    @Test
    fun `상세 연결 명소에 명소 사진과 공개 방문 기록의 최근 방문일을 준다`() {
        val jeonju = spot("전주 한옥마을", "전북특별자치도 전주시 완산구")
        val sokcho = spot("속초 엑스포 타워", "강원특별자치도 속초시 엑스포로 72")
        record(jeonju, visitedDate = LocalDate.of(2026, 12, 1))
        val undated = record(jeonju, visitedDate = null, createdAt = Instant.parse("2026-12-09T16:00:00Z"))
        record(jeonju, visitedDate = LocalDate.of(2026, 12, 15), status = SpotRecordStatus.HIDDEN)
        spotRecordPhotoRepository.saveAndFlush(SpotRecordPhoto(spotRecordId = undated, objectKey = "records/jeonju.webp", sortOrder = 1))
        val id = create(recommendation(spots = listOf(jeonju, sokcho)))

        val spots = queryService.detail(id, null, TODAY).spots

        assertThat(spots.map { it.latestRecordDate }).containsExactly(LocalDate.of(2026, 12, 10), null)
        assertThat(spots.map { it.thumbnailUrl }).containsExactly(spotRecordPhotoUrlResolver.thumbnailUrl("records/jeonju.webp"), null)
        assertThat(adminService.detail(id).spots.map { it.latestRecordDate }).containsOnlyNulls()
    }

    @Test
    fun `지금 절정 명소는 노출이 시작된 가볼 곳 글을 최근 발행 순, 칩 순으로 보며 절정과 피기 시작만 한 번씩 준다`() {
        val started = attractionSpot("피기 시작", BloomStatus.STARTED)
        val ended = attractionSpot("늦음", BloomStatus.ENDED)
        val noEstimate = spot("추정 없음", "강원특별자치도 속초시")
        val hiddenPeak = attractionSpot("숨긴 절정", BloomStatus.PEAK, visible = false)
        val peak = attractionSpot("절정", BloomStatus.PEAK)
        val olderPeak = attractionSpot("지난 글 절정", BloomStatus.PEAK)
        val futurePeak = attractionSpot("노출 전 절정", BloomStatus.PEAK)
        val storyPeak = attractionSpot("이야기 절정", BloomStatus.PEAK)
        spotFavoriteRepository.saveAndFlush(SpotFavorite(userId = USER_ID, spotId = olderPeak, notifyEnabled = true))
        create(
            recommendation(spots = listOf(started, ended, noEstimate, hiddenPeak, peak)).copy(representative = false),
            publishedAt = Instant.parse("2026-12-15T00:00:00Z"),
        )
        create(
            recommendation(spots = listOf(peak, olderPeak)).copy(exposureStartsOn = TODAY.minusDays(60), exposureEndsOn = TODAY.minusDays(50)),
            publishedAt = Instant.parse("2026-10-20T00:00:00Z"),
        )
        create(
            recommendation(spots = listOf(futurePeak)).copy(exposureStartsOn = TODAY.plusDays(1), exposureEndsOn = TODAY.plusDays(7)),
            publishedAt = Instant.parse("2026-12-16T00:00:00Z"),
        )
        create(recommendation(spots = listOf(futurePeak)).copy(status = CardNewsStatus.DRAFT))
        create(story().copy(spots = listOf(spotCommand(storyPeak))), publishedAt = Instant.parse("2026-12-16T00:00:00Z"))

        val spots = queryService.peakSpots(USER_ID, TODAY)

        assertThat(spots.map { it.spot.id }).containsExactly(started, peak, olderPeak)
        assertThat(spots.map { it.status }).containsExactly(BloomStatus.STARTED, BloomStatus.PEAK, BloomStatus.PEAK)
        assertThat(spots.map { it.link.chipOrder }).containsExactly(1, 5, 2)
        assertThat(spots.map { it.favorited }).containsExactly(false, false, true)
        assertThat(spots.map { it.notifyEnabled }).containsExactly(false, false, true)
        assertThat(queryService.peakSpots(null, TODAY).map { it.favorited }).containsOnly(false)
    }

    @Test
    fun `지금 절정 명소는 최대 8개다`() {
        val manyPeaks = (1..9).map { attractionSpot("절정 $it", BloomStatus.PEAK) }
        create(recommendation(spots = manyPeaks), publishedAt = Instant.parse("2026-12-15T00:00:00Z"))

        assertThat(queryService.peakSpots(null, TODAY).map { it.spot.id }).containsExactlyElementsOf(manyPeaks.take(8))
    }

    @Test
    fun `지금 절정 명소는 앞쪽 글에 없으면 다음 묶음의 글까지 찾는다`() {
        val ended = attractionSpot("늦음", BloomStatus.ENDED)
        repeat(20) { index ->
            create(recommendation(spots = listOf(ended)), publishedAt = Instant.parse("2026-12-15T00:00:00Z").minusSeconds(index.toLong()))
        }
        val lastPeak = attractionSpot("마지막 글 절정", BloomStatus.PEAK)
        create(recommendation(spots = listOf(lastPeak)), publishedAt = Instant.parse("2026-11-01T00:00:00Z"))

        assertThat(queryService.peakSpots(null, TODAY).map { it.spot.id }).containsExactly(lastPeak)
    }

    @Test
    fun `가볼 곳 주차별 목록은 목요일 기준 연도로 노출이 끝난 글까지 주차별로 묶는다`() {
        val sokcho = spot("속초 엑스포 타워", "강원특별자치도 속초시 엑스포로 72")
        fun weekly(startsOn: LocalDate, publishedAt: String) = create(
            recommendation(spots = listOf(sokcho)).copy(representative = false, exposureStartsOn = startsOn, exposureEndsOn = startsOn.plusDays(6)),
            publishedAt = Instant.parse(publishedAt),
        )
        val tuesday = weekly(LocalDate.of(2026, 12, 1), "2026-12-01T00:00:00Z")
        val sunday = weekly(LocalDate.of(2026, 12, 6), "2026-12-02T00:00:00Z")
        val ended = weekly(LocalDate.of(2026, 11, 20), "2026-11-20T00:00:00Z")
        val newYear = weekly(LocalDate.of(2026, 1, 1), "2026-01-01T00:00:00Z")
        val lastYear = weekly(LocalDate.of(2025, 12, 28), "2025-12-28T00:00:00Z")
        weekly(LocalDate.of(2024, 6, 3), "2024-06-03T00:00:00Z")
        weekly(TODAY.plusDays(1), "2026-12-16T00:00:00Z")
        create(recommendation(spots = listOf(sokcho)).copy(status = CardNewsStatus.DRAFT, exposureStartsOn = LocalDate.of(2023, 3, 1)))
        create(story().copy(exposureStartsOn = LocalDate.of(2022, 3, 1), exposureEndsOn = LocalDate.of(2022, 3, 7)))

        val thisYear = queryService.weeklyRecommendations(null, TODAY)

        assertThat(thisYear.years).containsExactly(2026, 2025, 2024)
        assertThat(thisYear.year).isEqualTo(2026)
        assertThat(thisYear.totalCount).isEqualTo(4)
        assertThat(thisYear.weeks.map { listOf(it.week.year, it.week.month, it.week.weekOfMonth) })
            .containsExactly(listOf(2026, 12, 1), listOf(2026, 11, 3), listOf(2026, 1, 1))
        assertThat(thisYear.weeks.map { it.week.startsOn to it.week.endsOn }).containsExactly(
            LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6),
            LocalDate.of(2026, 11, 16) to LocalDate.of(2026, 11, 22),
            LocalDate.of(2025, 12, 29) to LocalDate.of(2026, 1, 4),
        )
        assertThat(thisYear.weeks.map { week -> week.cards.map { it.cardNews.id } })
            .containsExactly(listOf(sunday, tuesday), listOf(ended), listOf(newYear))
        assertThat(thisYear.weeks.first().cards.first().spots.map { it.spot.id }).containsExactly(sokcho)

        val previousYear = queryService.weeklyRecommendations(2025, TODAY)

        assertThat(previousYear.totalCount).isEqualTo(1)
        assertThat(previousYear.weeks.single().cards.single().cardNews.id).isEqualTo(lastYear)
        assertThat(listOf(previousYear.weeks.single().week.month, previousYear.weeks.single().week.weekOfMonth)).containsExactly(12, 4)
        assertThat(queryService.weeklyRecommendations(2023, TODAY).weeks).isEmpty()
        assertThat(queryService.weeklyRecommendations(null, LocalDate.of(2027, 1, 2)).year).isEqualTo(2026)
        assertThat(queryService.weeklyRecommendations(null, LocalDate.of(2025, 12, 30)).year).isEqualTo(2026)
    }

    private fun create(command: SaveCardNewsCommand, publishedAt: Instant? = null): Long {
        val id = adminService.create(ADMIN_ID, command)
        if (publishedAt != null) cardNewsRepository.findById(id).get().publishedAt = publishedAt
        flushAndClear()
        return id
    }

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    private fun spot(name: String, address: String, visible: Boolean = true): Long =
        requireNotNull(
            spotRepository.saveAndFlush(
                Spot(type = SpotType.LOCAL, name = name, address = address, latitude = 37.5, longitude = 127.0, visible = visible),
            ).id,
        )

    private fun attractionSpot(name: String, status: BloomStatus?, visible: Boolean = true): Long {
        val attractionId = nextAttractionId++
        val id = requireNotNull(
            spotRepository.saveAndFlush(
                Spot(type = SpotType.ATTRACTION, attractionId = attractionId, name = name, address = "강원특별자치도 속초시", latitude = 37.5, longitude = 127.0, visible = visible),
            ).id,
        )
        if (status != null) {
            estimateRepository.saveAndFlush(
                SeasonalBloomEstimate(attractionId, BloomCategory.CHERRY, LocalDate.now(ZoneId.of("Asia/Seoul")), status, 0.8, Estimator.CALENDAR),
            )
        }
        return id
    }

    private fun record(
        spotId: Long,
        visitedDate: LocalDate?,
        status: SpotRecordStatus = SpotRecordStatus.PUBLISHED,
        createdAt: Instant? = null,
    ): Long {
        val id = requireNotNull(spotRecordRepository.saveAndFlush(SpotRecord(spotId = spotId, userId = USER_ID, visitedDate = visitedDate, status = status)).id)
        if (createdAt != null) {
            entityManager.createNativeQuery("UPDATE spot_records SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", id)
                .executeUpdate()
        }
        return id
    }

    private fun recommendation(spots: List<Long>) = base(CardNewsType.SPOT_RECOMMENDATION).copy(
        representative = true,
        spots = spots.map { SaveCardNewsSpotCommand(it, "구청 공지", LocalDate.of(2026, 12, 8)) },
    )

    private fun story() = base(CardNewsType.SEASON_STORY)

    private fun spotCommand(spotId: Long) = SaveCardNewsSpotCommand(spotId, null, null)

    private fun base(type: CardNewsType) = SaveCardNewsCommand(
        type = type,
        status = CardNewsStatus.PUBLISHED,
        title = "제목",
        caption = "캡션",
        coverImageKey = "cover.webp",
        sourceUrl = "https://www.instagram.com/p/abc/",
        season = CollectionSeason.WINTER,
        exposureStartsOn = TODAY.minusDays(2),
        exposureEndsOn = TODAY.plusDays(4),
        representative = false,
        keepInArchive = false,
        slideImageKeys = listOf("slide-1.webp", "slide-2.webp"),
        spots = emptyList(),
        partnerLinks = emptyList(),
    )

    private fun link(name: String, active: Boolean = true, linkId: Long? = null, url: String = "https://partner.example.com/sukso") =
        SaveCardNewsPartnerLinkCommand(linkId, name, "$name 보기", url, active)

    companion object {
        private val TODAY = LocalDate.of(2026, 12, 16)
        private const val ADMIN_ID = 1L
        private const val USER_ID = 42L
    }
}
