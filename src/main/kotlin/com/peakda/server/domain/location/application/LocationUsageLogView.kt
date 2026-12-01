package com.peakda.server.domain.location.application

import com.peakda.server.domain.location.entity.LocationAccessChannel
import com.peakda.server.domain.location.entity.LocationServiceType
import com.peakda.server.domain.location.entity.LocationUsageLog
import java.time.Instant

/** 위치정보 확인자료 한 건. 이메일·닉네임은 조회 시점의 사용자 계정에서 붙이며, 계정이 없으면 null 이다. */
data class LocationUsageLogView(
    val id: Long,
    val userId: Long,
    val email: String?,
    val nickname: String?,
    val channel: LocationAccessChannel,
    val service: LocationServiceType,
    val usedAt: Instant,
) {
    companion object {
        fun from(usageLog: LocationUsageLog, email: String?, nickname: String?): LocationUsageLogView =
            LocationUsageLogView(
                id = requireNotNull(usageLog.id),
                userId = usageLog.userId,
                email = email,
                nickname = nickname,
                channel = usageLog.channel,
                service = usageLog.service,
                usedAt = usageLog.usedAt,
            )
    }
}
