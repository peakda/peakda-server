package com.peakda.server.domain.feed.presentation.v2.response

import com.peakda.server.domain.feed.application.ReactionUser
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "반응 남긴 사람 한 명")
data class ReactionUserResponse(
    @field:Schema(description = "사용자 ID", example = "42")
    val userId: Long,
    @field:Schema(description = "닉네임", example = "꽃구경러")
    val nickname: String,
    @field:Schema(description = "프로필 이미지 URL(아바타 크기). 없으면 null", example = "https://cdn.peakda.com/profile-images/42/abc_128.webp")
    val profileImageUrl: String?,
    @field:Schema(description = "이 사람이 남긴 이모지 전부. 먼저 남긴 순서다")
    val emojis: List<Emoji>,
    @field:Schema(description = "로그인 사용자가 이 사람을 팔로우하는지. 비로그인·본인은 false", example = "false")
    val following: Boolean,
) {
    @Schema(name = "ReactionUserEmoji", description = "반응 남긴 사람이 고른 이모지")
    data class Emoji(
        @field:Schema(description = "이모지 식별 키", example = "u:2764-fe0f")
        val key: String,
        @field:Schema(description = "표시할 이모지", example = "❤️")
        val emoji: String,
    )

    companion object {
        fun from(user: ReactionUser): ReactionUserResponse = ReactionUserResponse(
            userId = user.userId,
            nickname = user.nickname,
            profileImageUrl = user.profileImageUrl,
            emojis = user.emojis.map { Emoji(it.key, it.emoji) },
            following = user.following,
        )
    }
}
