package com.peakda.server.domain.spot.presentation.request

import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.Size
import java.time.LocalDate

@Schema(
    description = "스팟 기록 생성 — DRAFT 면 임시저장, PUBLISHED 면 즉시 게시. " +
        "사용자에게 기존 DRAFT 가 있으면 같은 행을 덮어쓰거나 promote 한다.",
)
data class CreateSpotRecordRequest(
    @field:Valid
    @field:Schema(description = "스팟 식별·생성 입력")
    val spotInput: SpotInputRequest,

    @field:Schema(description = "방문 일자 (PUBLISHED 시 필수)", example = "2026-05-22")
    val visitedDate: LocalDate? = null,

    @field:Schema(description = "개화/단풍 상태 (PUBLISHED 시 필수. 트리·눈·일출 명소는 선택)", example = "PEAK")
    val bloomStage: BloomStage? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "메모 (최대 1000자)", example = "벚꽃이 정말 만개했어요.")
    val memo: String? = null,

    @field:Size(max = 2048)
    @field:Schema(
        description = "관련 콘텐츠 링크 1개 (선택). 플랫폼은 서버가 hostname 으로 분류한다 — " +
            "instagram.com → INSTAGRAM, blog.naver.com → NAVER_BLOG, youtube.com·youtu.be → YOUTUBE, 그 외 UNSUPPORTED. " +
            "스킴이 없으면 https 로 보정한다. null 이나 빈 문자열이면 링크 없음.",
        example = "https://www.instagram.com/p/C5y7abcDEF/",
    )
    val contentLinkUrl: String? = null,

    @field:Schema(
        description = "일반 링크의 광고·협찬 표시 — GENERAL(표시 없음)·AD(광고 포함)·SPONSORED(협찬 포함). " +
            "링크가 있는데 비워 두면 GENERAL 로 저장한다. 링크 없이 보내면 400.",
        example = "SPONSORED",
    )
    val contentLinkType: ContentLinkType? = null,

    @field:Size(max = 2048)
    @field:Schema(
        description = "제휴 상품 링크 1개 (선택). 판매처는 서버가 hostname 으로 분류한다 — " +
            "coupang.com·coupa.ng → COUPANG, shopping·smartstore·brand.naver.com → NAVER_SHOPPING, 그 외 UNSUPPORTED. " +
            "스킴이 없으면 https 로 보정한다. null 이나 빈 문자열이면 제휴 링크 없음.",
        example = "https://link.coupang.com/a/bXyZ12",
    )
    val affiliateLinkUrl: String? = null,

    @field:Schema(description = "제휴 상품명 (최대 100자). affiliateLinkUrl 이 있으면 필수, 없이 보내면 400.", example = "캠핑 접이식 의자")
    val affiliateProductName: String? = null,

    @field:Size(max = 10)
    @field:Schema(description = "선택한 식물 id 리스트. PUBLISHED 시 1개 이상(트리·눈·일출 명소는 선택), ACTIVE 상태만 허용.")
    val plantIds: List<Long> = emptyList(),

    @field:Size(max = 5)
    @field:Schema(
        description = "사전 업로드된 사진 key 리스트 (순서 = 표시 순서). PUBLISHED 시 1~5장.",
        example = "[\"spot-records/42/2026/05/uuid/main.jpg\"]",
    )
    val photoKeys: List<String> = emptyList(),

    @field:Schema(description = "기록 상태", example = "DRAFT")
    val status: SpotRecordStatus,
)
