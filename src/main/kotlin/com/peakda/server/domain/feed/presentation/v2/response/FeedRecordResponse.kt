package com.peakda.server.domain.feed.presentation.v2.response

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "v2 피드 기록 상세 응답")
data class FeedRecordResponse(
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

    @field:Schema(description = "리액션 요약")
    val reactions: ReactionOverviewResponse,
) {
    @Schema(name = "FeedSpotSummary", description = "스팟 요약")
    data class SpotSummary(
        @field:Schema(description = "기록 또는 항목 ID", example = "1024")
        val id: Long,
        @field:Schema(description = "스팟 종류", example = "ATTRACTION")
        val type: SpotType,
        @field:Schema(description = "이름", example = "벚나무")
        val name: String,
        @field:Schema(description = "주소", example = "서울특별시")
        val address: String?,
        @field:Schema(description = "명소 ID", example = "55")
        val attractionId: Long?,
    )

    @Schema(name = "FeedUserSummary", description = "작성자 요약")
    data class UserSummary(
        @field:Schema(description = "기록 또는 항목 ID", example = "1024")
        val id: Long,
        @field:Schema(description = "작성자 닉네임", example = "여행자")
        val nickname: String,
        @field:Schema(description = "프로필 이미지 URL (key 인 경우 presigned URL 로 변환된 값)")
        val profileImageUrl: String?,
        @field:Schema(description = "현재 로그인 사용자가 작성자를 팔로우 중인지. 비로그인·본인 기록은 false", example = "false")
        val following: Boolean = false,
    )

    @Schema(name = "FeedPlantSummary", description = "식물 요약")
    data class PlantSummary(
        @field:Schema(description = "기록 또는 항목 ID", example = "1024")
        val id: Long,
        @field:Schema(description = "이름", example = "벚나무")
        val name: String,
        @field:Schema(description = "도감 꽃 키(19종). 도감에 연결되지 않은 식물은 null", example = "CHERRY", nullable = true)
        val collectionFlower: CollectionFlower? = null,
        @field:Schema(
            description = "꽃 태그 색 키. 관리자가 따로 지정하지 않으면 collectionFlower와 같은 값이고, " +
                "도감에 없는 꽃(겹벚꽃 등)은 자체 키다. 연결되지 않은 식물은 null",
            example = "DOUBLE_CHERRY",
            nullable = true,
        )
        val flowerKey: FlowerKey? = null,
    )

    @Schema(name = "FeedContentLink", description = "관련 콘텐츠 링크 — 미리보기(제목·썸네일)는 클라이언트가 url 로 조회한다")
    data class ContentLink(
        @field:Schema(description = "링크 URL (스킴 보정된 값)", example = "https://www.instagram.com/p/C5y7abcDEF/")
        val url: String,
        @field:Schema(description = "hostname 으로 분류한 플랫폼. UNSUPPORTED 면 URL 만 노출한다", example = "INSTAGRAM")
        val platform: ContentLinkPlatform,
        @field:Schema(description = "광고·협찬 표시 — GENERAL(표시 없음)·AD(광고 포함)·SPONSORED(협찬 포함)", example = "GENERAL")
        val type: ContentLinkType? = null,
    )

    @Schema(name = "FeedAffiliateLink", description = "제휴 상품 링크 — 있으면 기록 시트에 '광고 포함'과 제휴 상품 행을 표시한다")
    data class AffiliateLink(
        @field:Schema(description = "제휴 상품 링크 URL (스킴 보정된 값)", example = "https://link.coupang.com/a/bXyZ12")
        val url: String,
        @field:Schema(description = "hostname 으로 분류한 판매처. UNSUPPORTED 면 URL 만 노출한다", example = "COUPANG")
        val platform: AffiliateLinkPlatform,
        @field:Schema(description = "제휴 상품명", example = "캠핑 접이식 의자")
        val productName: String,
    )

    @Schema(name = "FeedPhotoEntry", description = "사진 항목")
    data class PhotoEntry(
        @field:Schema(description = "사진 오브젝트 키", example = "spot-records/42/main.jpg")
        val objectKey: String,
        @field:Schema(
            description = "원본(1600px) URL. CDN 공개 주소가 설정돼 있으면 만료가 없고, 아니면 응답 시점 발급 presigned URL",
            example = "https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/main.jpg",
        )
        val url: String,
        @field:Schema(description = "사진 정렬 순서", example = "0")
        val sortOrder: Int,
        @field:Schema(
            description = "사이즈 variant 별 URL. thumbnail=256px(정사각 크롭), medium=1080px, main=1600px. " +
                "아직 보유하지 않은 variant 는 main URL 로 채워진다.",
            example = "{\"thumbnail\":\"https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/thumbnail.jpg\"," +
                "\"medium\":\"https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/medium.jpg\"," +
                "\"main\":\"https://cdn.peakda.com/spot-records/42/2026/09/9b1deb4d/main.jpg\"}",
        )
        val variants: Map<String, String> = emptyMap(),
        @field:Schema(description = "main(url) 이미지 가로(px). 크기를 아직 채우지 않은 사진은 null", example = "1200", nullable = true)
        val width: Int? = null,
        @field:Schema(description = "main(url) 이미지 세로(px). 크기를 아직 채우지 않은 사진은 null", example = "1600", nullable = true)
        val height: Int? = null,
    )
}
