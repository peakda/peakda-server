package com.peakda.server.common.security

import com.peakda.server.common.security.SecurityExceptionConfig
import com.peakda.server.common.security.filter.JwtAuthenticationFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.access.hierarchicalroles.RoleHierarchy
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
import org.springframework.security.web.header.writers.StaticHeadersWriter
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher
import org.springframework.security.web.util.matcher.NegatedRequestMatcher
import org.springframework.web.cors.CorsConfigurationSource

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig(
    private val securityExceptionConfig: SecurityExceptionConfig,
    private val corsConfigurationSource: CorsConfigurationSource,
    private val oAuth2SecurityConfig: OAuth2SecurityConfig,
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
) {

    companion object {
        private val PUBLIC_URLS = arrayOf(
            "/",
            "/favicon.ico",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/v3/api-docs.yaml",
            "/oauth2/**",
            "/login/oauth2/**",
            "/api/auth/refresh",
            "/api/auth/app/token",
            "/api/auth/app/token/refresh",
            "/api/auth/app/apple",
        )

        private const val CSP_HEADER = "Content-Security-Policy"
        private const val DEFAULT_CSP = "default-src 'self'; img-src 'self' data: https:; frame-ancestors 'self'"
        private const val MAIL_PREVIEW_CSP =
            "default-src 'none'; style-src 'unsafe-inline'; img-src https: data:; frame-ancestors 'self'"
        private val MAIL_PREVIEW_MATCHER =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/admin/launch-alerts/mail-template/preview")
    }

    @Bean
    fun roleHierarchy(): RoleHierarchy =
        RoleHierarchyImpl.fromHierarchy("ROLE_ADMIN > ROLE_USER")

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .cors { it.configurationSource(corsConfigurationSource) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .headers { header ->
                header
                    .frameOptions { it.sameOrigin() }
                    .contentTypeOptions(Customizer.withDefaults())
                    .cacheControl { it.disable() }
                    // 메일 미리보기만 인라인 스타일을 허용한다(메일 HTML 은 인라인 스타일이 필수). 스크립트는 모두 막는다.
                    .addHeaderWriter(
                        DelegatingRequestMatcherHeaderWriter(
                            MAIL_PREVIEW_MATCHER,
                            StaticHeadersWriter(CSP_HEADER, MAIL_PREVIEW_CSP),
                        ),
                    )
                    .addHeaderWriter(
                        DelegatingRequestMatcherHeaderWriter(
                            NegatedRequestMatcher(MAIL_PREVIEW_MATCHER),
                            StaticHeadersWriter(CSP_HEADER, DEFAULT_CSP),
                        ),
                    )
                    .referrerPolicy {
                        it.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)
                    }
                    .permissionsPolicyHeader {
                        it.policy("geolocation=(), microphone=(), camera=()")
                    }
            }
            .authorizeHttpRequests {
                it.requestMatchers(*PUBLIC_URLS).permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        // 탐색은 비로그인 허용. 개인 경로와 겹치지 않도록 상세 ID는 숫자로 제한한다.
                        "/api/home/suggestion",
                        "/api/explore",
                        "/api/explore/spots",
                        "/api/explore/festivals",
                        "/api/explore/festivals/past",
                        "/api/search/spots",
                        "/api/search/trending",
                        "/api/seasonal/blooms",
                        "/api/seasonal/blooms/peak",
                        "/api/seasonal/blooms/calendar",
                        "/api/plants",
                        "/api/plants/search",
                        "/api/collection/flowers",
                        "/api/spots/{id:[0-9]+}",
                        "/api/spots/preview",
                        "/api/spots/winter",
                        "/api/spots/records",
                        "/api/spots/records/{id:[0-9]+}",
                        "/api/feed",
                        "/api/feed/{id:[0-9]+}",
                        "/api/v2/feed",
                        "/api/v2/feed/{id:[0-9]+}",
                        "/api/v2/feed/season",
                        "/api/v2/feed/{id:[0-9]+}/reactions",
                        "/api/v2/feed/{id:[0-9]+}/reactions/users",
                        "/api/v2/reaction-emojis",
                        "/api/curations",
                        "/api/curations/**",
                        "/api/card-news",
                        "/api/card-news/{id:[0-9]+}",
                        "/api/card-news/peak-spots",
                        "/api/card-news/spot-recommendations/weekly",
                        "/api/card-news/partner-links/{linkId:[0-9]+}/go",
                        "/api/festivals/**",
                        "/api/sitemap",
                        // 새해 일출 이벤트 페이지(별도 도메인)가 비로그인으로 부른다.
                        "/api/sunrise/spots",
                        "/api/winter/invites/{code}",
                    ).permitAll()
                    // 랜딩 페이지의 앱 출시 알림 신청. 비회원이 쓰므로 인증 없이 받고 IP 별 횟수로 막는다.
                    .requestMatchers(HttpMethod.POST, "/api/launch-alerts").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/auth/signup/nickname/check")
                    .hasAnyRole("SIGNUP", "USER")
                    .requestMatchers(
                        "/api/auth/signup/complete",
                        "/api/auth/signup/profile-image",
                    ).hasRole("SIGNUP")
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    // health/readiness·health/liveness 는 컨테이너 헬스체크와 외부 감시가
                    // 인증 없이 호출한다. show-details 가 never 라 상태값만 노출된다.
                    .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                    // Alloy 가 컨테이너 네트워크(app:8080)로 30초마다 긁는다. 토큰을 쥐여줄 수 없다.
                    // 외부 차단은 Caddy 가 맡는다 — /actuator/* 를 health 만 남기고 404 로 막는다.
                    .requestMatchers("/actuator/prometheus").permitAll()
                    .requestMatchers("/actuator/**").hasRole("ADMIN")
                    .anyRequest().hasRole("USER")
            }
            .exceptionHandling { securityExceptionConfig.configure(it) }
            .oauth2Login { oAuth2SecurityConfig.configure(it) }
            .addFilterBefore(jwtAuthenticationFilter, OAuth2LoginAuthenticationFilter::class.java)

        return http.build()
    }
}
