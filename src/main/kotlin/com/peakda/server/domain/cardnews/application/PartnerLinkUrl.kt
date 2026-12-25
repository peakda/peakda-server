package com.peakda.server.domain.cardnews.application

import java.net.URI

object PartnerLinkUrl {
    // 302 Location 으로 그대로 내보내므로 URI 로 파싱되고 http(s) 호스트가 있는 주소만 받는다.
    fun parse(url: String): URI? = runCatching { URI(url) }.getOrNull()
        ?.takeIf { (it.scheme == "http" || it.scheme == "https") && !it.host.isNullOrBlank() }

    fun isValid(url: String): Boolean = parse(url) != null
}
