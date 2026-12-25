package com.peakda.server.domain.spot.presentation.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.peakda.server.domain.feed.presentation.v2.response.ReactionOverviewResponse
import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "스팟 기록 상세 응답")
data class SpotRecordResponse(
    @field:Schema(description = "기록 PK", example = "201")
    val id: Long,

    @field:Schema(description = "스팟 요약")
    val spot: SpotSummary,

    @field:Schema(description = "작성자 요약")
    val user: UserSummary,

    @field:Schema(description = "방문 일자", example = "2026-05-22")
    val visitedDate: LocalDate?,

    @field:Schema(description = "개화/단풍 상태", example = "PEAK")
    val bloomStage: BloomStage?,

    @field:Schema(description = "메모", example = "벚꽃이 정말 만개했어요.")
    val memo: String?,

    @field:Schema(description = "관련 콘텐츠 링크 (없으면 null)")
    val contentLink: ContentLink? = null,

    @field:Schema(description = "제휴 상품 링크 (없으면 null)")
    val affiliateLink: AffiliateLink? = null,

    @field:Schema(description = "기록된 식물 목록")
    val plants: List<PlantSummary>,

    @field:Schema(description = "첨부 사진 목록 (sortOrder 오름차순)")
    val photos: List<PhotoEntry>,

    @field:Schema(description = "기록 상태", example = "PUBLISHED")
    val status: SpotRecordStatus,

    @field:Schema(description = "게시 시각 (DRAFT 이면 null)")
    val publishedAt: Instant?,

    @field:Schema(description = "최초 생성 시각")
    val createdAt: Instant,

    @field:Schema(description = "최종 수정 시각")
    val updatedAt: Instant,

    @field:Schema(description = "이모지 리액션 요약 (v2 피드와 동일, 최대 8종)")
    val reactions: ReactionOverviewResponse = ReactionOverviewResponse(emptyList(), false),

    @field:Schema(description = "이번 게시로 새로 채운 겨울 빙고 칸. 없으면 빈 배열", example = "[\"record_tree\", \"record_winter\"]")
    val completedMissions: List<String> = emptyList(),
) {
    @Schema(description = "스팟 요약")
    data class SpotSummary(
        val id: Long,
        val type: SpotType,
        val name: String,
        val address: String?,
        val attractionId: Long?,
    )

    @Schema(description = "작성자 요약")
    data class UserSummary(
        val id: Long,
        val nickname: String,
        @field:Schema(description = "프로필 이미지 URL (key 인 경우 presigned URL 로 변환된 값)")
        val profileImageUrl: String?,
    )

    @Schema(description = "식물 요약")
    data class PlantSummary(
        val id: Long,
        val name: String,
    )

    @Schema(description = "관련 콘텐츠 링크 — 미리보기(제목·썸네일)는 클라이언트가 url 로 조회한다")
    data class ContentLink(
        @field:Schema(description = "링크 URL (스킴 보정된 값)", example = "https://www.instagram.com/p/C5y7abcDEF/")
        val url: String,
        @field:Schema(description = "hostname 으로 분류한 플랫폼. UNSUPPORTED 면 URL 만 노출한다", example = "INSTAGRAM")
        val platform: ContentLinkPlatform,
        // v1 피드도 이 타입을 쓰므로, 표시를 넣지 않는 v1 응답에는 필드가 나가지 않게 한다.
        @field:JsonInclude(JsonInclude.Include.NON_NULL)
        @field:Schema(description = "광고·협찬 표시 — GENERAL(표시 없음)·AD(광고 포함)·SPONSORED(협찬 포함). v1 피드에는 없다", example = "GENERAL")
        val type: ContentLinkType? = null,
    )

    @Schema(description = "제휴 상품 링크")
    data class AffiliateLink(
        @field:Schema(description = "제휴 상품 링크 URL (스킴 보정된 값)", example = "https://link.coupang.com/a/bXyZ12")
        val url: String,
        @field:Schema(description = "hostname 으로 분류한 판매처. UNSUPPORTED 면 URL 만 노출한다", example = "COUPANG")
        val platform: AffiliateLinkPlatform,
        @field:Schema(description = "제휴 상품명", example = "캠핑 접이식 의자")
        val productName: String,
    )

    @Schema(description = "사진 항목")
    data class PhotoEntry(
        val objectKey: String,
        @field:Schema(
            description = "원본(1600px) URL. CDN 공개 주소가 설정돼 있으면 만료가 없고, 아니면 응답 시점 발급 presigned URL",
            example = "https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/main.jpg",
        )
        val url: String,
        val sortOrder: Int,
        @field:Schema(
            description = "사이즈 variant 별 URL. thumbnail=256px(정사각 크롭), medium=1080px, main=1600px. " +
                "아직 보유하지 않은 variant 는 main URL 로 채워진다.",
            example = "{\"thumbnail\":\"https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/thumbnail.jpg\"," +
                "\"medium\":\"https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/medium.jpg\"," +
                "\"main\":\"https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/main.jpg\"}",
        )
        val variants: Map<String, String> = emptyMap(),
    )
}
