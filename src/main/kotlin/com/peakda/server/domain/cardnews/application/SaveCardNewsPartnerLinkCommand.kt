package com.peakda.server.domain.cardnews.application

data class SaveCardNewsPartnerLinkCommand(
    val linkId: Long?,
    val name: String,
    val buttonText: String,
    val url: String,
    val active: Boolean,
)
