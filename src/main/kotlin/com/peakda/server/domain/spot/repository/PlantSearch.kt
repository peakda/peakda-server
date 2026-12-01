package com.peakda.server.domain.spot.repository

import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface PlantSearch {
    /**
     * 백오피스 식물 목록. 값이 있는 조건만 AND 로 결합한다.
     *
     * [status] 가 null 이면 상태 조건을 걸지 않고, [suggestedOnly] 이면 제안자가 있는 식물만 조회한다.
     * 정렬은 항상 id 내림차순이다. 고유한 id 가 첫 정렬 키라 [pageable] 의 Sort 는 결과에 영향이 없어 적용하지 않는다.
     */
    fun findAdminPlants(status: PlantStatus?, suggestedOnly: Boolean, pageable: Pageable): Page<Plant>
}
