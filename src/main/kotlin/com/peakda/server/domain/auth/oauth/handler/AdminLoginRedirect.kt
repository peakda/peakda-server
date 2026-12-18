package com.peakda.server.domain.auth.oauth.handler

import com.peakda.server.domain.auth.oauth.model.OAuth2ClientKind
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.util.UriComponentsBuilder

/**
 * 관리자 화면에서 시작한 로그인을 관리자 화면의 첫 화면으로 되돌려 보낸다.
 * 돌아갈 곳은 설정값뿐이라 요청 값으로 외부 주소에 새어 나갈 여지가 없다.
 * 로그인 전에 보던 화면은 관리자 화면이 브라우저에 기억해 두었다가 스스로 복원한다.
 */
@Component
class AdminLoginRedirect(
    private val properties: AdminLoginProperties,
) {

    fun isAdmin(kind: OAuth2ClientKind) = kind == OAuth2ClientKind.ADMIN_WEB

    fun sendHome(response: HttpServletResponse) {
        response.sendRedirect(properties.webBaseUrl)
    }

    fun sendError(response: HttpServletResponse, error: String) {
        val location = UriComponentsBuilder.fromUriString(properties.webBaseUrl)
            .queryParam(ERROR, error)
            .build()
            .encode()
            .toUriString()
        response.sendRedirect(location)
    }

    companion object {
        private const val ERROR = "error"

        /** 가입 절차는 사용자용 웹·앱에만 있다. 백오피스에서는 가입된 관리자 계정만 로그인할 수 있다. */
        const val SIGNUP_REQUIRED = "SIGNUP_REQUIRED"
    }
}
