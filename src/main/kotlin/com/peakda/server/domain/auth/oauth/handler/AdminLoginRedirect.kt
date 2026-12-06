package com.peakda.server.domain.auth.oauth.handler

import com.peakda.server.domain.auth.oauth.model.OAuth2ClientKind
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.util.UriComponentsBuilder

/**
 * 백오피스에서 시작한 로그인을 그 백오피스의 첫 화면으로 되돌려 보낸다.
 * 돌아갈 곳은 클라이언트별 설정값뿐이라 요청 값으로 외부 주소에 새어 나갈 여지가 없다.
 * 로그인 전에 보던 화면은 백오피스가 브라우저에 기억해 두었다가 스스로 복원한다.
 *
 * 서버가 그리는 백오피스는 `/admin/` 가 `/admin/index.html` 로 한 번 더 리다이렉트되며 쿼리가 버려지므로
 * 기본값은 index.html 로 바로 보낸다.
 */
@Component
class AdminLoginRedirect(
    private val properties: AdminLoginProperties,
) {

    fun isAdmin(kind: OAuth2ClientKind) = kind == OAuth2ClientKind.ADMIN || kind == OAuth2ClientKind.ADMIN_WEB

    fun sendHome(response: HttpServletResponse, kind: OAuth2ClientKind) {
        response.sendRedirect(homeOf(kind))
    }

    fun sendError(response: HttpServletResponse, kind: OAuth2ClientKind, error: String) {
        val location = UriComponentsBuilder.fromUriString(homeOf(kind))
            .queryParam(ERROR, error)
            .build()
            .encode()
            .toUriString()
        response.sendRedirect(location)
    }

    private fun homeOf(kind: OAuth2ClientKind) =
        if (kind == OAuth2ClientKind.ADMIN_WEB) properties.webHome else properties.baseUrl

    companion object {
        private const val ERROR = "error"

        /** 가입 절차는 사용자용 웹·앱에만 있다. 백오피스에서는 가입된 관리자 계정만 로그인할 수 있다. */
        const val SIGNUP_REQUIRED = "SIGNUP_REQUIRED"
    }
}
