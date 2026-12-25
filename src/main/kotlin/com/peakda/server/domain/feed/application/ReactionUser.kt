package com.peakda.server.domain.feed.application

data class ReactionUser(
    val userId: Long,
    val nickname: String,
    val profileImageUrl: String?,
    val emojis: List<EmojiDefinition>,
    val following: Boolean,
)
