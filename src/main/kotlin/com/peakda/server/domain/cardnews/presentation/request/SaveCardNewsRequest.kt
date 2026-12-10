package com.peakda.server.domain.cardnews.presentation.request

import com.peakda.server.domain.cardnews.application.SaveCardNewsCommand
import com.peakda.server.domain.cardnews.application.SaveCardNewsPartnerLinkCommand
import com.peakda.server.domain.cardnews.application.SaveCardNewsSpotCommand
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.LocalDate

@Schema(description = "카드뉴스 등록, 수정 요청. 슬라이드와 연결 명소는 요청 배열 전체로 교체한다")
data class SaveCardNewsRequest(
    @field:NotNull
    @field:Schema(description = "유형. SPOT_RECOMMENDATION: 명소 추천, SEASON_STORY: 계절 이야기", example = "SPOT_RECOMMENDATION")
    val type: CardNewsType,

    @field:NotNull
    @field:Schema(description = "상태. 발행한 글만 사용자 API에 나온다", example = "PUBLISHED")
    val status: CardNewsStatus,

    @field:NotBlank
    @field:Size(max = 200)
    @field:Schema(description = "제목. 줄바꿈 포함 그대로 저장한다", example = "이번 주말\n트리 보러 갈까요?")
    val title: String,

    @field:NotBlank
    @field:Size(max = 5000)
    @field:Schema(description = "인스타 캡션 원문. 줄바꿈 포함 그대로 저장한다")
    val caption: String,

    @field:NotBlank
    @field:Size(max = 500)
    @field:Schema(description = "표지 이미지 objectKey(이미지 업로드 usage=CARD_NEWS)", example = "curations/2026-12/uuid/main.webp")
    val coverImageKey: String,

    @field:Size(max = 2000)
    @field:Pattern(regexp = "^https?://\\S+$")
    @field:Schema(description = "인스타 원문 링크. 없으면 null", example = "https://www.instagram.com/p/abc/")
    val sourceUrl: String? = null,

    @field:NotNull
    @field:Schema(description = "시즌. 계절 도감과 같은 값", example = "WINTER")
    val season: CollectionSeason,

    @field:NotNull
    @field:Schema(description = "노출 시작일(KST, 포함)", example = "2026-12-14")
    val exposureStartsOn: LocalDate,

    @field:NotNull
    @field:Schema(description = "노출 종료일(KST, 포함)", example = "2026-12-20")
    val exposureEndsOn: LocalDate,

    @field:Schema(description = "이번 주 가볼 곳 대표 여부. 명소 추천에만 쓴다", example = "true")
    val representative: Boolean = false,

    @field:Schema(description = "노출 기간이 지나도 계절 이야기 모음과 알고 가면 다른 계절에 남길지", example = "false")
    val keepInArchive: Boolean = false,

    @field:NotEmpty
    @field:Size(max = 20)
    @field:Schema(description = "슬라이드 이미지 objectKey. 배열 순서대로 1부터 번호를 붙인다")
    val slideImageKeys: List<@NotBlank @Size(max = 500) String>,

    @field:Valid
    @field:Size(max = 10)
    @field:Schema(description = "연결 명소. 배열 순서가 칩 순서다. 명소 추천을 발행하려면 1개 이상")
    val spots: List<Spot> = emptyList(),

    @field:Valid
    @field:Size(max = 2)
    @field:Schema(description = "제휴 링크(최대 2개). 배열 순서가 버튼 순서다")
    val partnerLinks: List<PartnerLink> = emptyList(),
) {
    @Schema(name = "SaveCardNewsSpotRequest", description = "카드뉴스 연결 명소 입력")
    data class Spot(
        @field:NotNull
        @field:Schema(description = "명소 id", example = "100")
        val spotId: Long,

        @field:Size(max = 500)
        @field:Schema(description = "점등 시간, 운영 기간 등의 출처 문구. 없으면 null", example = "점등 17:30~23:00, 구청 공지")
        val sourceNote: String? = null,

        @field:Schema(description = "출처를 확인한 날짜. 없으면 null", example = "2026-12-08")
        val checkedOn: LocalDate? = null,
    )

    @Schema(name = "SaveCardNewsPartnerLinkRequest", description = "카드뉴스 제휴 링크 입력")
    data class PartnerLink(
        @field:Schema(description = "기존 링크 id. 새 링크면 null. 같은 id 를 보내면 공유한 /go 주소가 유지된다", example = "7")
        val linkId: Long? = null,

        @field:NotBlank
        @field:Size(max = 100)
        @field:Schema(description = "제휴처 이름", example = "야놀자")
        val name: String,

        @field:NotBlank
        @field:Size(max = 14)
        @field:Schema(description = "버튼 문구(최대 14자)", example = "근처 숙소 보기")
        val buttonText: String,

        @field:NotBlank
        @field:Size(max = 2000)
        @field:Pattern(regexp = "^https?://\\S+$")
        @field:Schema(description = "이동할 제휴 URL", example = "https://partner.example.com/stay?id=1")
        val url: String,

        @field:Schema(description = "활성 여부. 비활성 링크는 사용자 화면에 나오지 않고 /go 도 404 다", example = "true")
        val active: Boolean = true,
    )

    fun toCommand(): SaveCardNewsCommand = SaveCardNewsCommand(
        type = type,
        status = status,
        title = title,
        caption = caption,
        coverImageKey = coverImageKey,
        sourceUrl = sourceUrl?.takeIf { it.isNotBlank() },
        season = season,
        exposureStartsOn = exposureStartsOn,
        exposureEndsOn = exposureEndsOn,
        representative = representative,
        keepInArchive = keepInArchive,
        slideImageKeys = slideImageKeys,
        spots = spots.map { SaveCardNewsSpotCommand(it.spotId, it.sourceNote?.takeIf(String::isNotBlank), it.checkedOn) },
        partnerLinks = partnerLinks.map { SaveCardNewsPartnerLinkCommand(it.linkId, it.name, it.buttonText, it.url, it.active) },
    )
}
