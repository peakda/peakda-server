package com.peakda.server.domain.feed.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.exception.SpotRecordNotFoundException
import com.peakda.server.domain.spot.repository.SpotRecordReactionRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.user.application.ProfileImageUrlResolver
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.FollowRepository
import com.peakda.server.domain.user.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class FeedReactionUserService(
    private val spotRecordRepository: SpotRecordRepository,
    private val spotRecordReactionRepository: SpotRecordReactionRepository,
    private val userRepository: UserRepository,
    private val followRepository: FollowRepository,
    private val blockRepository: BlockRepository,
    private val emojiCatalog: EmojiCatalog,
    private val profileImageUrlResolver: ProfileImageUrlResolver,
) {
    fun list(recordId: Long, viewerId: Long?, pageRequest: PageRequest): PageResponse<ReactionUser> {
        val record = spotRecordRepository.findById(recordId).orElseThrow { SpotRecordNotFoundException() }
        if (record.status != SpotRecordStatus.PUBLISHED) throw SpotRecordNotFoundException()

        val blockedIds = viewerId?.let { blockRepository.findBlockedIdsByBlockerId(it) }.orEmpty()
        val page = spotRecordReactionRepository.findReactorIdPage(recordId, blockedIds, pageRequest.toPageable())
        val userIds = page.content
        if (userIds.isEmpty()) return page.toReactionUsers(emptyList())

        val emojisByUserId = spotRecordReactionRepository.findByRecordAndUserIds(recordId, userIds)
            .groupBy({ it.userId }, { emojiCatalog.fromStorageKey(it.reactionType) })
        val usersById = userRepository.findAllById(userIds).associateBy { requireNotNull(it.id) }
        val followingIds = viewerId?.let { followRepository.findFollowingTargetIds(it, userIds).toSet() }.orEmpty()

        return page.toReactionUsers(
            userIds.mapNotNull { userId ->
                val user = usersById[userId] ?: return@mapNotNull null
                ReactionUser(
                    userId = userId,
                    nickname = user.nickname,
                    profileImageUrl = profileImageUrlResolver.thumbnailUrl(user.profileImageUrl),
                    emojis = emojisByUserId[userId].orEmpty(),
                    following = userId in followingIds,
                )
            },
        )
    }

    private fun Page<Long>.toReactionUsers(content: List<ReactionUser>): PageResponse<ReactionUser> =
        PageResponse(content, number, size, totalElements, totalPages, hasNext())
}
