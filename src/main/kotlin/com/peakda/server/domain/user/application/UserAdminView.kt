package com.peakda.server.domain.user.application

import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.user.entity.SignupChannel
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.entity.UserStatus
import java.time.Instant

/** 관리자 사용자 목록·상태 변경의 결과. 트랜잭션 안에서 엔티티 값을 옮겨 담는다. */
data class UserAdminView(
    val id: Long,
    val nickname: String,
    val email: String?,
    val provider: OAuth2LoginType,
    val status: UserStatus,
    val role: UserRole,
    val signupChannel: SignupChannel,
    val createdAt: Instant,
) {
    companion object {
        fun from(user: User): UserAdminView = UserAdminView(
            id = requireNotNull(user.id),
            nickname = user.nickname,
            email = user.email,
            provider = user.provider,
            status = user.status,
            role = user.role,
            signupChannel = user.signupChannel,
            createdAt = user.createdAt,
        )
    }
}
