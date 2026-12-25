package com.peakda.server.common.security

import com.peakda.server.common.security.filter.JwtAuthenticationFilter
import com.peakda.server.common.security.cookie.CookieProperties
import com.peakda.server.common.security.jwt.JwtTokenProvider
import com.peakda.server.domain.auth.session.application.AuthSessionCache
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.feed.application.FeedReactionService
import com.peakda.server.domain.feed.application.FeedService
import com.peakda.server.domain.feed.entity.FeedFilter
import com.peakda.server.domain.feed.presentation.FeedController
import com.peakda.server.domain.auth.signup.application.SignupSessionService
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.spot.presentation.response.SpotRecordSummaryResponse
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.context.annotation.Import
import org.springframework.http.ResponseEntity
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.cors.CorsConfigurationSource

@WebMvcTest(useDefaultFilters = false)
@Import(
    SecurityConfig::class,
    SecurityExceptionConfig::class,
    JwtAuthenticationFilter::class,
    com.peakda.server.common.exception.GlobalExceptionHandler::class,
    FeedController::class,
    com.peakda.server.domain.feed.presentation.v2.FeedV2Controller::class,
    com.peakda.server.domain.feed.presentation.v2.EmojiCatalogController::class,
    com.peakda.server.domain.feed.application.EmojiCatalog::class,
    SecurityConfigMockMvcTest.SecurityProbeController::class,
)
class SecurityConfigMockMvcTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean(name = "corsConfigurationSource")
    lateinit var corsConfigurationSource: CorsConfigurationSource

    @MockitoBean
    lateinit var clientRegistrationRepository: org.springframework.security.oauth2.client.registration.ClientRegistrationRepository

    @MockitoBean
    lateinit var oAuth2SecurityConfig: OAuth2SecurityConfig

    @MockitoBean
    lateinit var jwtTokenProvider: JwtTokenProvider

    @MockitoBean
    lateinit var cookieProperties: CookieProperties

    @MockitoBean
    lateinit var userRepository: UserRepository

    @MockitoBean
    lateinit var signupSessionService: SignupSessionService

    @MockitoBean
    lateinit var authSessionCache: AuthSessionCache

    @MockitoBean
    lateinit var feedService: FeedService

    @MockitoBean
    lateinit var feedReactionService: FeedReactionService

    @MockitoBean
    lateinit var feedReactionUserService: com.peakda.server.domain.feed.application.FeedReactionUserService

    @MockitoBean
    lateinit var flowerAlertSubscriptionService: com.peakda.server.domain.notification.application.FlowerAlertSubscriptionService

    @org.junit.jupiter.api.BeforeEach
    fun setUp() {
        `when`(feedService.list(null, FeedFilter.ALL, PageRequest()))
            .thenReturn(PageResponse(emptyList<com.peakda.server.domain.spot.application.SpotRecordView>(), 0, 20, 0, 0, false))
        `when`(feedService.season(com.peakda.server.domain.collection.entity.CollectionFlower.CHERRY))
            .thenReturn(
                com.peakda.server.domain.feed.application.FeedSeasonView(
                    com.peakda.server.domain.collection.entity.CollectionFlower.CHERRY,
                    java.time.LocalDate.of(2026, 12, 2),
                    window = null,
                    hasCurrentSeasonRecords = null,
                ),
            )
        `when`(feedReactionService.list(123L, null, null, 50, false))
            .thenReturn(com.peakda.server.domain.feed.application.ReactionPage(emptyList(), false, null))
        `when`(feedReactionUserService.list(123L, null, PageRequest()))
            .thenReturn(PageResponse(emptyList(), 0, 20, 0, 0, false))
    }

    @Test
    fun `anonymous users can browse v2 feeds catalog and reaction counts`() {
        mockMvc.get("/api/v2/feed").andExpect { status { isOk() } }
        mockMvc.get("/api/v2/reaction-emojis").andExpect { status { isOk() } }
        mockMvc.get("/api/v2/feed/123/reactions").andExpect { status { isOk() } }
        mockMvc.get("/api/v2/feed/123/reactions/users").andExpect { status { isOk() } }
        mockMvc.get("/api/v2/feed/season?flower=CHERRY").andExpect { status { isOk() } }
    }

    @Test
    fun `anonymous v2 reaction writes require authentication`() {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v2/feed/123/reactions/u:1f44d"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized)
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v2/feed/123/reactions/u:1f44d"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized)
        mockMvc.get("/api/v2/feed/drafts").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `anonymous users can browse public detail pages`() {
        mockMvc.get("/api/spots/123")
            .andExpect { status { isOk() } }
        mockMvc.get("/api/spots/records/123")
            .andExpect { status { isOk() } }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = [
        "/api/home/suggestion", "/api/explore", "/api/explore/spots", "/api/explore/festivals",
        "/api/explore/festivals/past",
        "/api/card-news", "/api/card-news/12", "/api/card-news/partner-links/7/go",
        "/api/card-news/peak-spots", "/api/card-news/spot-recommendations/weekly",
        "/api/search/spots", "/api/search/trending", "/api/seasonal/blooms",
        "/api/seasonal/blooms/peak", "/api/seasonal/blooms/calendar", "/api/plants",
        "/api/plants/search", "/api/spots/preview", "/api/spots/winter", "/api/spots/records", "/api/sitemap",
        "/api/collection/flowers", "/api/sunrise/spots", "/api/festivals/12", "/api/festivals/12/timing",
    ])
    fun `public browsing GET routes are permitted`(path: String) {
        mockMvc.get(path).andExpect { status { isOk() } }
        mockMvc.post(path).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `anonymous users can open a winter invite but cannot accept it or read a board`() {
        mockMvc.get("/api/winter/invites/abc_-123").andExpect { status { isOk() } }
        mockMvc.post("/api/winter/invites/abc_-123/accept").andExpect { status { isUnauthorized() } }
        mockMvc.post("/api/winter/invites").andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/winter/bingo").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `anonymous users can sign in with apple from the ios app`() {
        mockMvc.post("/api/auth/app/apple").andExpect { status { isOk() } }
    }

    @Test
    fun `anonymous users can subscribe to launch alerts but cannot manage them`() {
        mockMvc.post("/api/launch-alerts").andExpect { status { isOk() } }
        mockMvc.get("/api/launch-alerts").andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/admin/launch-alerts").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `mail preview allows inline styles but every other response keeps the strict policy`() {
        mockMvc.get("/api/admin/launch-alerts/mail-template/preview").andExpect {
            header { string("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; img-src https: data:; frame-ancestors 'self'") }
        }
        mockMvc.get("/api/feed").andExpect {
            header { string("Content-Security-Policy", "default-src 'self'; img-src 'self' data: https:; frame-ancestors 'self'") }
        }
    }

    @Test
    fun `invalid bearer token still allows browsing but cannot access personal data`() {
        mockMvc.get("/api/feed") { header("Authorization", "Bearer invalid") }
            .andExpect { status { isOk() } }
        mockMvc.get("/api/users/me") { header("Authorization", "Bearer invalid") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `public feed binds a null principal for anonymous requests`() {
        mockMvc.get("/api/feed").andExpect { status { isOk() } }

        verify(feedService).list(null, FeedFilter.ALL, PageRequest())
    }

    @Test
    fun `detail matcher only permits numeric ids`() {
        mockMvc.get("/api/spots/not-a-number")
            .andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/spots/records/me")
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `anonymous users cannot access personal or mutation endpoints`() {
        mockMvc.get("/api/users/me")
            .andExpect { status { isUnauthorized() } }
        for (path in listOf("/api/spots/favorites", "/api/search/users", "/api/users/me/blocks")) {
            mockMvc.get(path).andExpect { status { isUnauthorized() } }
        }
        mockMvc.post("/api/spots/records").andExpect { status { isUnauthorized() } }
        mockMvc.post("/api/spots/favorites")
            .andExpect { status { isUnauthorized() } }
        mockMvc.post("/api/feed/123/reactions")
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `authenticated users can access personal endpoints`() {
        mockMvc.get("/api/users/me")
            .andExpect { status { isOk() } }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `regular users cannot access admin endpoints`() {
        mockMvc.get("/api/admin/ping")
            .andExpect { status { isForbidden() } }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `admins can access admin endpoints`() {
        mockMvc.get("/api/admin/ping")
            .andExpect { status { isOk() } }
    }

    @RestController
    @RequestMapping
    class SecurityProbeController {

        @GetMapping(
            "/api/home/suggestion", "/api/explore", "/api/explore/spots", "/api/explore/festivals",
            "/api/explore/festivals/past",
            "/api/card-news", "/api/card-news/12", "/api/card-news/partner-links/7/go",
            "/api/card-news/peak-spots", "/api/card-news/spot-recommendations/weekly",
            "/api/search/spots", "/api/search/trending", "/api/seasonal/blooms",
            "/api/seasonal/blooms/peak", "/api/seasonal/blooms/calendar", "/api/plants",
            "/api/plants/search", "/api/spots/preview", "/api/spots/winter", "/api/spots/records", "/api/sitemap",
            "/api/collection/flowers", "/api/sunrise/spots", "/api/festivals/12", "/api/festivals/12/timing",
        )
        fun browse(): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @GetMapping("/api/spots/{id}")
        fun spot(@PathVariable id: String): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @GetMapping("/api/spots/records/{id}")
        fun record(@PathVariable id: String): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @GetMapping("/api/winter/invites/{code}")
        fun winterInvite(@PathVariable code: String): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @GetMapping("/api/users/me", "/api/auth/me")
        fun me(): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @PostMapping("/api/launch-alerts")
        fun launchAlert(): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @PostMapping("/api/auth/app/apple")
        fun appleLogin(): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @PostMapping("/api/spots/favorites")
        fun mutate(): ResponseEntity<Unit> = ResponseEntity.ok().build()

        @GetMapping("/api/admin/ping")
        fun admin(): ResponseEntity<Unit> = ResponseEntity.ok().build()
    }
}
