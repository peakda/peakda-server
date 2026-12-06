package com.peakda.server.domain.auth.oauth.handler

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.admin")
data class AdminLoginProperties(
    /**
     * 백오피스에서 시작한 소셜 로그인이 끝나고 돌아갈 백오피스 첫 화면.
     * 서버가 그리는 백오피스는 `/admin/index.html`, 분리한 관리자 화면은 `https://admin.peakda.com/` 처럼 절대 주소를 쓴다.
     * 실패하면 `?error=<사유>` 가 붙는다.
     */
    val baseUrl: String = "/admin/index.html",
) {
    init {
        require(isSameServerPath(baseUrl) || isHttpUrl(baseUrl)) {
            "app.admin.base-url 은 '/' 로 시작하는 경로나 http(s) 절대 주소여야 합니다: $baseUrl"
        }
    }

    // 브라우저는 `/\host` 를 `//host`(다른 사이트)로 읽으므로 역슬래시도 막는다.
    private fun isSameServerPath(value: String) =
        value.startsWith("/") && !value.startsWith("//") && !value.contains('\\')

    private fun isHttpUrl(value: String) = value.startsWith("https://") || value.startsWith("http://")
}
