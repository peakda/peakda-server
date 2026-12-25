package com.peakda.server.domain.spot.application

import com.peakda.server.domain.attraction.application.AttractionEligibilityProperties
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.exception.AttractionNotFoundException
import com.peakda.server.domain.spot.exception.SpotNotFoundException
import com.peakda.server.domain.spot.repository.SpotRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class SpotService(
    private val spotRepository: SpotRepository,
    private val attractionRepository: AttractionRepository,
    private val eligibilityProperties: AttractionEligibilityProperties,
) {

    @Transactional(readOnly = true)
    fun getById(id: Long): Spot =
        spotRepository.findById(id).orElseThrow { SpotNotFoundException() }

    @Transactional(readOnly = true)
    fun isVisible(id: Long): Boolean = spotRepository.existsByIdAndVisibleTrue(id)

    @Transactional
    fun findOrCreateForAttraction(attraction: Attraction): Spot {
        val attractionId = requireNotNull(attraction.id) { "attraction.id must not be null" }
        spotRepository.findByTypeAndAttractionId(SpotType.ATTRACTION, attractionId)?.let { return it }
        val newSpot = Spot(
            type = SpotType.ATTRACTION,
            attractionId = attractionId,
            name = attraction.title,
            address = attraction.addressMain,
            latitude = requireNotNull(attraction.latitude) { "attraction.latitude must not be null" },
            longitude = requireNotNull(attraction.longitude) { "attraction.longitude must not be null" },
        )
        return spotRepository.save(newSpot)
    }

    /** 새로 만들지 않고 [input] 이 가리키는 기존 스팟만 찾는다. */
    @Transactional(readOnly = true)
    fun findExisting(input: SpotResolveInput): Spot? {
        input.existingSpotId?.let { return spotRepository.findById(it).orElse(null) }
        return when (input.type) {
            SpotType.ATTRACTION -> input.attractionId?.let { spotRepository.findByTypeAndAttractionId(SpotType.ATTRACTION, it) }
            SpotType.LOCAL -> input.kakaoPlaceId?.takeIf { it.isNotBlank() }
                ?.let { spotRepository.findByTypeAndKakaoPlaceId(SpotType.LOCAL, it) }
        }
    }

    @Transactional
    fun findOrCreate(input: SpotResolveInput): Spot {
        input.existingSpotId?.let { id ->
            return spotRepository.findById(id).orElseThrow { SpotNotFoundException() }
        }
        return when (input.type) {
            SpotType.ATTRACTION -> resolveAttractionSpot(input)
            SpotType.LOCAL -> resolveLocalSpot(input)
        }
    }

    private fun resolveAttractionSpot(input: SpotResolveInput): Spot {
        val attractionId = input.attractionId ?: throw AttractionNotFoundException()
        val attraction = attractionRepository.findById(attractionId)
            .orElseThrow { AttractionNotFoundException() }
        // 음식점·행사 등 서비스 대상이 아닌 명소는 Spot 으로 만들지 않는다. 클라이언트는 LOCAL 경로로 기록한다.
        if (!eligibilityProperties.isEligible(attraction.contentTypeCode, attraction.lclsSystmMinor)) throw AttractionNotFoundException()
        return findOrCreateForAttraction(attraction)
    }

    private fun resolveLocalSpot(input: SpotResolveInput): Spot {
        input.kakaoPlaceId?.takeIf { it.isNotBlank() }?.let { kpid ->
            spotRepository.findByTypeAndKakaoPlaceId(SpotType.LOCAL, kpid)?.let { return it }
        }
        val newSpot = Spot(
            type = SpotType.LOCAL,
            attractionId = null,
            name = input.name,
            address = input.address,
            latitude = input.latitude,
            longitude = input.longitude,
            kakaoPlaceId = input.kakaoPlaceId?.takeIf { it.isNotBlank() },
            createdByUserId = input.userId,
        )
        return spotRepository.save(newSpot)
    }
}
