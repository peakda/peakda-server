package com.peakda.server.domain.user.repository

import com.peakda.server.domain.user.entity.SignupChannel
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.entity.UserStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface UserSearch {
    /**
     * 백오피스 사용자 검색. 값이 있는 조건만 AND 로 결합한다.
     *
     * [nicknamePattern] 은 `\` 로 이스케이프한 LIKE 패턴이며 대소문자를 무시해 비교한다. null 이면 닉네임 조건을 걸지 않는다.
     * 정렬은 항상 id 내림차순이다. 고유한 id 가 첫 정렬 키라 [pageable] 의 Sort 는 결과에 영향이 없어 적용하지 않는다.
     */
    fun findAdminUsers(
        nicknamePattern: String?,
        status: UserStatus?,
        role: UserRole?,
        signupChannel: SignupChannel?,
        pageable: Pageable,
    ): Page<User>
}
