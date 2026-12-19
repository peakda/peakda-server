package com.peakda.server.domain.spot.presentation.request

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.application.UpdatePlantCommand
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Season
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "식물 검수 수정 요청")
data class UpdatePlantRequest(
    @field:NotBlank
    @field:Size(max = 30)
    @field:Schema(description = "정규화해 저장할 식물 이름", example = "왕벚나무", nullable = true)
    val name: String? = null,

    @field:Min(0)
    @field:Schema(description = "노출 정렬 순서", example = "10", nullable = true)
    val sortOrder: Int? = null,

    @field:Schema(description = "식물 상태", example = "ACTIVE", nullable = true)
    val status: PlantStatus? = null,

    @field:Schema(description = "개화 카테고리", example = "CHERRY", nullable = true)
    val bloomCategory: BloomCategory? = null,

    @field:Schema(description = "계절 도감·피드 꽃 필터 항목", example = "CHERRY", nullable = true)
    val collectionFlower: CollectionFlower? = null,

    @field:Schema(
        description = "꽃 태그 색 키. 도감 항목과 다른 색으로 칠할 꽃(예: 겹벚꽃)만 지정한다. 비어 있으면 도감 항목을 따른다",
        example = "DOUBLE_CHERRY",
        nullable = true,
    )
    val flowerKey: FlowerKey? = null,

    @field:Schema(description = "true면 개화 카테고리를 비운다. bloomCategory 와 함께 보낼 수 없다", example = "false")
    val clearBloomCategory: Boolean = false,

    @field:Schema(description = "true면 도감 항목을 비운다. collectionFlower 와 함께 보낼 수 없다", example = "false")
    val clearCollectionFlower: Boolean = false,

    @field:Schema(description = "true면 꽃 태그 색 키를 비운다. flowerKey 와 함께 보낼 수 없다", example = "false")
    val clearFlowerKey: Boolean = false,

    @field:Schema(
        description = "주개화 계절 전체 배열. 빈 배열이면 모두 제거한다.",
        example = "[\"SPRING\"]",
        nullable = true,
    )
    val seasons: Set<Season>? = null,
) {
    @get:AssertTrue(message = "bloomCategory 와 clearBloomCategory 는 함께 보낼 수 없습니다.")
    @get:Schema(hidden = true)
    val isBloomCategoryUnambiguous: Boolean
        get() = !(clearBloomCategory && bloomCategory != null)

    @get:AssertTrue(message = "collectionFlower 와 clearCollectionFlower 는 함께 보낼 수 없습니다.")
    @get:Schema(hidden = true)
    val isCollectionFlowerUnambiguous: Boolean
        get() = !(clearCollectionFlower && collectionFlower != null)

    @get:AssertTrue(message = "flowerKey 와 clearFlowerKey 는 함께 보낼 수 없습니다.")
    @get:Schema(hidden = true)
    val isFlowerKeyUnambiguous: Boolean
        get() = !(clearFlowerKey && flowerKey != null)

    fun toCommand(): UpdatePlantCommand = UpdatePlantCommand(
        name = name,
        sortOrder = sortOrder,
        status = status,
        bloomCategory = bloomCategory,
        collectionFlower = collectionFlower,
        flowerKey = flowerKey,
        clearBloomCategory = clearBloomCategory,
        clearCollectionFlower = clearCollectionFlower,
        clearFlowerKey = clearFlowerKey,
        seasons = seasons,
    )
}
