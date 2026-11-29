package com.peakda.server.domain.location.repository

import com.peakda.server.domain.location.entity.LocationServiceType
import com.peakda.server.domain.location.entity.LocationUsageLog
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Instant

interface LocationUsageLogSearch {
    /**
     * 대상 사용자·제공서비스·이용일시 구간([from]·[to] 양끝 포함)을 선택 조건으로 확인자료를 조회한다.
     * 값이 있는 조건만 AND 로 결합한다.
     *
     * [userIds] 가 null 이면 사용자 조건을 걸지 않고, 빈 컬렉션이면 빈 결과를 돌려준다.
     * 정렬은 항상 id 내림차순이다. 고유한 id 가 첫 정렬 키라 [pageable] 의 Sort 는 결과에 영향이 없어 적용하지 않는다.
     */
    fun search(
        userIds: Collection<Long>?,
        service: LocationServiceType?,
        from: Instant?,
        to: Instant?,
        pageable: Pageable,
    ): Page<LocationUsageLog>
}
