package com.peakda.server.domain.user.repository

import com.peakda.server.common.persistence.LikePatterns
import com.peakda.server.domain.user.entity.QUser
import com.peakda.server.domain.user.entity.SignupChannel
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.entity.UserStatus
import com.querydsl.core.types.dsl.Expressions
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils

class UserSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : UserSearch {
    override fun findAdminUsers(
        nicknamePattern: String?,
        status: UserStatus?,
        role: UserRole?,
        signupChannel: SignupChannel?,
        pageable: Pageable,
    ): Page<User> {
        val user = QUser.user
        val filters = listOfNotNull(
            nicknamePattern?.let {
                user.nickname.lower().like(Expressions.asString(it).lower(), LikePatterns.ESCAPE_CHAR)
            },
            status?.let { user.status.eq(it) },
            role?.let { user.role.eq(it) },
            signupChannel?.let { user.signupChannel.eq(it) },
        ).toTypedArray()

        val query = queryFactory.selectFrom(user).where(*filters).orderBy(user.id.desc())
        if (pageable.isPaged) {
            query.offset(PageableUtils.getOffsetAsInteger(pageable).toLong()).limit(pageable.pageSize.toLong())
        }

        return PageableExecutionUtils.getPage(query.fetch(), pageable) {
            queryFactory.select(user.id.count()).from(user).where(*filters).fetchOne() ?: 0L
        }
    }
}
