package com.peakda.server.domain.spot.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Season
import java.time.Instant

/**
 * 관리자 식물 목록·수정의 결과. 계절은 지연 로딩 컬렉션이라 트랜잭션 안에서 정렬된 목록으로 복사해 둔다.
 * 제안자 닉네임은 사용자 도메인에서 따로 조회해 붙인다.
 */
data class PlantAdminView(
    val id: Long,
    val name: String,
    val sortOrder: Int,
    val status: PlantStatus,
    val suggestedByUserId: Long?,
    val suggestedByNickname: String?,
    val approvedAt: Instant?,
    val bloomCategory: BloomCategory?,
    val collectionFlower: CollectionFlower?,
    val flowerKey: FlowerKey?,
    val seasons: List<Season>,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(plant: Plant, suggestedByNickname: String?): PlantAdminView = PlantAdminView(
            id = requireNotNull(plant.id),
            name = plant.name,
            sortOrder = plant.sortOrder,
            status = plant.status,
            suggestedByUserId = plant.suggestedByUserId,
            suggestedByNickname = suggestedByNickname,
            approvedAt = plant.approvedAt,
            bloomCategory = plant.bloomCategory,
            collectionFlower = plant.collectionFlower,
            flowerKey = plant.flowerKey,
            seasons = plant.seasons.sorted(),
            createdAt = plant.createdAt,
            updatedAt = plant.updatedAt,
        )
    }
}
