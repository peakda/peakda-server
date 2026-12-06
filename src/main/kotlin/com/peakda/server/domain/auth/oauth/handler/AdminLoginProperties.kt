package com.peakda.server.domain.auth.oauth.handler

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.admin")
data class AdminLoginProperties(
    /** 서버가 그리는 백오피스(`client=admin`)의 로그인 후 첫 화면. 실패하면 `?error=<사유>` 가 붙는다. */
    val baseUrl: String = "/admin/index.html",
    /** 분리한 관리자 화면(`client=admin-web`)의 로그인 후 첫 화면. 비어 있으면 [baseUrl] 로 돌아간다. */
    val webBaseUrl: String? = null,
) {
    init {
        require(isAllowed(baseUrl)) { "app.admin.base-url 은 '/' 로 시작하는 경로나 http(s) 절대 주소여야 합니다: $baseUrl" }
        require(webBaseUrl.isNullOrBlank() || isAllowed(webBaseUrl)) {
            "app.admin.web-base-url 은 '/' 로 시작하는 경로나 http(s) 절대 주소여야 합니다: $webBaseUrl"
        }
    }

    val webHome: String get() = webBaseUrl?.takeIf { it.isNotBlank() } ?: baseUrl

    private fun isAllowed(value: String) = isSameServerPath(value) || isHttpUrl(value)

    // 브라우저는 `/\host` 를 `//host`(다른 사이트)로 읽으므로 역슬래시도 막는다.
    private fun isSameServerPath(value: String) =
        value.startsWith("/") && !value.startsWith("//") && !value.contains('\\')

    private fun isHttpUrl(value: String) = value.startsWith("https://") || value.startsWith("http://")
}
