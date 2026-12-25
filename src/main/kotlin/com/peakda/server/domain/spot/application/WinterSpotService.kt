package com.peakda.server.domain.spot.application

import com.peakda.server.domain.seasonal.repository.AttractionBloomRepository
import com.peakda.server.domain.spot.entity.BloomInput
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.repository.SpotWinterCategoryRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class WinterSpotService(
    private val spotWinterCategoryRepository: SpotWinterCategoryRepository,
    private val spotThumbnailResolver: SpotThumbnailResolver,
    private val attractionBloomRepository: AttractionBloomRepository,
) {

    fun list(category: WinterCategory?, pageable: Pageable): Page<WinterSpotView> {
        val spots = spotWinterCategoryRepository.findVisibleSpots(category?.let(::listOf) ?: WinterCategory.entries, pageable)
        val categories = categoriesOf(spots.content.map { requireNotNull(it.id) })
        val images = spotThumbnailResolver.resolve(spots.content)
        return spots.map { spot ->
            val spotId = requireNotNull(spot.id)
            WinterSpotView(
                id = spotId,
                name = spot.name,
                address = spot.address,
                latitude = spot.latitude,
                longitude = spot.longitude,
                imageUrl = images[spotId],
                categories = categories[spotId].orEmpty(),
            )
        }
    }

    fun categoriesOf(spotId: Long): List<WinterCategory> =
        spotWinterCategoryRepository.findBySpotId(spotId).map { it.category }.sorted()

    fun categoriesOf(spotIds: Collection<Long>): Map<Long, List<WinterCategory>> {
        if (spotIds.isEmpty()) return emptyMap()
        return spotWinterCategoryRepository.findBySpotIdIn(spotIds)
            .groupBy({ it.spotId }, { it.category })
            .mapValues { (_, categories) -> categories.sorted() }
    }

    fun isBloomInputRequired(spotId: Long): Boolean = categoriesOf(spotId).all { it.bloomInputRequired }

    /** 트리·눈·일출 명소는 꽃 없이도 기록한다. 꽃·단풍 명소이기도 하면 그 계절의 기록도 받을 수 있게 입력은 보여 준다. */
    fun bloomInputOf(spot: Spot): BloomInput = when {
        isBloomInputRequired(requireNotNull(spot.id)) -> BloomInput.REQUIRED
        spot.attractionId?.let(attractionBloomRepository::existsByAttractionId) ?: false -> BloomInput.OPTIONAL
        else -> BloomInput.NONE
    }
}
