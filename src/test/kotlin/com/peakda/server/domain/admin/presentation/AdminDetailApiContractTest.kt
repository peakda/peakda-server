package com.peakda.server.domain.admin.presentation

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.peakda.server.common.security.jwt.JwtTokenGenerator
import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalHighlight
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalHighlightRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Season
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.user.entity.SignupChannel
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.entity.UserStatus
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRun
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRunRepository
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant
import java.util.UUID

/**
 * 관리자 상세·수정 응답의 JSON 계약.
 *
 * 테스트 트랜잭션 없이 실제 요청처럼 커밋한다. open-in-view 가 꺼져 있어, 서비스 트랜잭션이 끝난 뒤
 * 응답을 만들며 지연 로딩을 시도하면(예: 식물의 계절 컬렉션) 요청이 실패한다. 만든 행은 [cleanUp] 에서 지운다.
 */
class AdminDetailApiContractTest : IntegrationTestSupport() {
    @Autowired lateinit var context: WebApplicationContext
    @Autowired lateinit var json: ObjectMapper
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var tokens: JwtTokenGenerator
    @Autowired lateinit var objectKeyUrlResolver: ObjectKeyUrlResolver
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var plants: PlantRepository
    @Autowired lateinit var jobs: SchedulerJobRunRepository
    @Autowired lateinit var festivals: FestivalRepository
    @Autowired lateinit var editorials: FestivalEditorialRepository
    @Autowired lateinit var highlights: FestivalHighlightRepository

    private lateinit var mvc: MockMvc
    private lateinit var admin: User
    private lateinit var adminToken: String
    private val suffix = UUID.randomUUID().toString().take(8)

    /** 지울 행. 만든 순서대로 쌓고 거꾸로 지워 참조하는 행을 먼저 지운다. */
    private val created = mutableListOf<Pair<String, Long>>()

    @BeforeEach
    fun setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply<DefaultMockMvcBuilder>(springSecurity()).build()
        admin = saveUser("관$suffix", role = UserRole.ADMIN)
        adminToken = accessToken(admin)
    }

    @AfterEach
    fun cleanUp() {
        // 한 삭제가 실패해도 나머지 행은 지우고, 첫 실패를 마지막에 던진다(공유 DB 에 커밋된 행을 남기지 않는다).
        val failures = mutableListOf<Throwable>()
        fun delete(sql: String, id: Long) {
            runCatching { jdbc.update(sql, id) }.onFailure(failures::add)
        }
        if (::admin.isInitialized) delete("delete from admin_audit_logs where admin_id = ?", requireNotNull(admin.id))
        created.asReversed().forEach { (table, id) ->
            if (table == "plants") delete("delete from plant_seasons where plant_id = ?", id)
            delete("delete from $table where id = ?", id)
        }
        failures.firstOrNull()?.let { throw it }
    }

    @Test
    fun `사용자 상태 변경은 바뀐 사용자를 응답한다`() {
        val target = saveUser("대$suffix", channel = SignupChannel.APP, email = "target-$suffix@example.test")
        fixTimestamps("users", target.id!!)

        val data = ok(
            patch("$USERS/${target.id}/status").json("""{"status":"SUSPENDED","memo":"반복 신고"}"""),
        )

        assertJson(data, """
            {"id":${target.id},"nickname":"대$suffix","email":"target-$suffix@example.test","provider":"KAKAO",
             "status":"SUSPENDED","role":"USER","signupChannel":"APP","createdAt":"$AT"}
        """)
    }

    @Test
    fun `식물 수정과 목록은 트랜잭션 밖에서도 계절과 제안자 닉네임을 응답한다`() {
        val plant = save("plants", plants.saveAndFlush(
            Plant("응답검증식물-$suffix", 3, PlantStatus.PENDING, admin.id, seasons = mutableSetOf(Season.SPRING)),
        ).id)
        fixTimestamps("plants", plant)

        val updated = ok(
            // 관리자 화면(peakda-admin 식물 검수)이 보내는 모양 그대로: 이름·정렬·상태·카테고리·도감 항목·계절 전체.
            patch("$PLANTS/$plant").json(
                """{"name":"응답검증식물-$suffix","sortOrder":3,"status":"ACTIVE","bloomCategory":null,"collectionFlower":"TULIP","seasons":["AUTUMN_WINTER","SPRING"]}""",
            ),
        )
        // updatedAt 은 기존 동작대로 저장(flush) 전 값이다.
        val expected = """
            {"id":$plant,"name":"응답검증식물-$suffix","sortOrder":3,"status":"ACTIVE",
             "suggestedByUserId":${admin.id},"suggestedByNickname":"관$suffix","approvedAt":null,
             "bloomCategory":null,"collectionFlower":"TULIP","flowerKey":null,"seasons":["SPRING","AUTUMN_WINTER"],"createdAt":"$AT","updatedAt":"$AT"}
        """
        assertJson(updated, expected)

        fixTimestamps("plants", plant)
        val listed = ok(get(PLANTS).param("status", "ACTIVE").param("size", "50")).path("content")
        assertJson(listed.single { it.path("id").longValue() == plant }, expected)
    }

    @Test
    fun `잡 목록은 잡마다 최근 실행 요약을 이름순으로, 실행 상세는 오류 스택까지 응답한다`() {
        val jobName = "contract-job-$suffix"
        save("scheduler_job_runs", jobs.saveAndFlush(
            SchedulerJobRun(jobName, AT.minusSeconds(60), AT.minusSeconds(59), SchedulerJobStatus.COMPLETED),
        ).id)
        val latest = save("scheduler_job_runs", jobs.saveAndFlush(
            SchedulerJobRun(
                jobName = jobName,
                startedAt = AT,
                finishedAt = AT.plusSeconds(1),
                status = SchedulerJobStatus.FAILED,
                processedCount = 3,
                totalCount = 5,
                errorMessage = "fixture error",
                errorStack = "java.lang.IllegalStateException: fixture",
            ),
        ).id)
        val summary = """
            "id":$latest,"jobName":"$jobName","startedAt":"$AT","finishedAt":"${AT.plusSeconds(1)}","status":"FAILED",
            "processedCount":3,"totalCount":5,"errorMessage":"fixture error"
        """

        val jobList = ok(get(JOBS))
        val names = jobList.map { it.path("jobName").textValue() }
        assertThat(names).doesNotHaveDuplicates().isSorted()
        assertJson(
            jobList.single { it.path("jobName").textValue() == jobName },
            """{"jobName":"$jobName","latestRun":{$summary,"skipReason":null}}""",
        )

        assertJson(
            ok(get("$JOBS/runs/$latest")),
            """{$summary,"errorStack":"java.lang.IllegalStateException: fixture","skipReason":null}""",
        )
    }

    @Test
    fun `에디토리얼 상세는 미리보기 URL과 정렬된 주요 볼거리를 응답한다`() {
        val festival = save("festivals", festivals.saveAndFlush(Festival("응답검증축제-$suffix", "fixture", "2026-01-01")).id)
        val heroKey = "festivals/$suffix/hero.webp"
        val editorial = save("festival_editorials", editorials.saveAndFlush(
            FestivalEditorial(
                festivalId = festival,
                hook = "한 줄 소개",
                periodNote = "기간 메모",
                admissionFee = "무료",
                caution = "우천 시 취소",
                directionsTransit = "지하철",
                heroImageUrl = heroKey,
                status = FestivalEditorialStatus.PUBLISHED,
                publishedAt = AT,
                pinnedAt = AT.plusSeconds(5),
            ),
        ).id)
        save("festival_highlights", highlights.saveAndFlush(FestivalHighlight(editorial, 2, "두 번째", "본문2")).id)
        save("festival_highlights", highlights.saveAndFlush(FestivalHighlight(editorial, 1, "첫 번째", "본문1")).id)

        val detail = ok(get("$FESTIVALS/$festival/editorial")) as ObjectNode
        // presigned URL 은 서명 시각이 초 단위로 바뀌므로 쿼리를 뺀 객체 경로만 비교한다.
        val previewUrl = detail.remove("heroImagePreviewUrl").textValue()
        assertThat(previewUrl.substringBefore('?'))
            .isEqualTo(requireNotNull(objectKeyUrlResolver.resolve(heroKey)).substringBefore('?'))
            .endsWith(heroKey)
        assertJson(detail, """
            {"editorialId":$editorial,"festivalId":$festival,"hook":"한 줄 소개","periodNote":"기간 메모",
             "placeNote":null,"admissionFee":"무료","admissionFeeNote":null,"operatingHours":null,
             "operatingHoursNote":null,"caution":"우천 시 취소","cautionNote":null,"directionsTransit":"지하철",
             "directionsCar":null,"heroImageKey":"$heroKey",
             "status":"PUBLISHED","publishedAt":"$AT","pinnedAt":"${AT.plusSeconds(5)}",
             "highlights":[{"sortOrder":1,"title":"첫 번째","body":"본문1"},{"sortOrder":2,"title":"두 번째","body":"본문2"}]}
        """)
    }

    @Test
    fun `식물 개화 카테고리와 도감 항목은 해제 표시로 비울 수 있고 값과 함께 보내면 거절한다`() {
        val plant = save("plants", plants.saveAndFlush(
            Plant(
                "해제검증식물-$suffix", 3, PlantStatus.ACTIVE,
                bloomCategory = BloomCategory.CHERRY, collectionFlower = CollectionFlower.CHERRY,
            ),
        ).id)

        // 백오피스 화면이 '없음'을 골랐을 때 보내는 모양: 값은 null, 해제 표시는 true.
        val cleared = ok(
            patch("$PLANTS/$plant").json(
                """{"name":"해제검증식물-$suffix","sortOrder":3,"status":"ACTIVE","bloomCategory":null,"clearBloomCategory":true,"collectionFlower":null,"clearCollectionFlower":true,"seasons":[]}""",
            ),
        )
        assertThat(cleared.path("bloomCategory").isNull).isTrue()
        assertThat(cleared.path("collectionFlower").isNull).isTrue()

        // 해제 표시 없이 null 만 보내면 기존처럼 바꾸지 않는다.
        val kept = ok(patch("$PLANTS/$plant").json("""{"name":"해제검증식물-$suffix","bloomCategory":"SUNFLOWER","collectionFlower":"SUNFLOWER"}"""))
        assertThat(kept.path("bloomCategory").textValue()).isEqualTo("SUNFLOWER")
        val unchanged = ok(patch("$PLANTS/$plant").json("""{"name":"해제검증식물-$suffix","bloomCategory":null,"collectionFlower":null}"""))
        assertThat(unchanged.path("bloomCategory").textValue()).isEqualTo("SUNFLOWER")
        assertThat(unchanged.path("collectionFlower").textValue()).isEqualTo("SUNFLOWER")

        mvc.perform(
            patch("$PLANTS/$plant").json("""{"name":"해제검증식물-$suffix","bloomCategory":"CHERRY","clearBloomCategory":true}""")
                .header("Authorization", "Bearer $adminToken"),
        ).andExpect(status().isBadRequest)
        mvc.perform(
            patch("$PLANTS/$plant").json("""{"name":"해제검증식물-$suffix","collectionFlower":"CHERRY","clearCollectionFlower":true}""")
                .header("Authorization", "Bearer $adminToken"),
        ).andExpect(status().isBadRequest)
    }

    /** 성공 envelope 를 확인하고 data 를 돌려준다. */
    private fun ok(request: MockHttpServletRequestBuilder): JsonNode {
        val result: MvcResult = mvc.perform(request.header("Authorization", "Bearer $adminToken"))
            .andExpect(status().isOk)
            .andReturn()
        val body = json.readTree(result.response.getContentAsString(UTF_8))
        assertThat(body.path("status").intValue()).isEqualTo(200)
        assertThat(body.path("code").textValue()).isEqualTo("SUCCESS")
        assertThat(body.path("message").textValue()).isEqualTo("OK")
        return body.path("data")
    }

    private fun MockHttpServletRequestBuilder.json(body: String) =
        contentType(MediaType.APPLICATION_JSON).content(body)

    /** 값과 함께 객체 키 순서까지 비교한다(JsonNode 동등 비교는 키 순서를 보지 않는다). */
    private fun assertJson(actual: JsonNode, expected: String) {
        val expectedNode = json.readTree(expected.trimIndent())
        assertThat(actual).isEqualTo(expectedNode)
        assertThat(keyOrder(actual)).isEqualTo(keyOrder(expectedNode))
    }

    private fun keyOrder(node: JsonNode, path: String = "$"): List<String> = when {
        node.isObject -> node.properties().flatMap { (key, child) -> listOf("$path.$key") + keyOrder(child, "$path.$key") }
        node.isArray -> node.flatMapIndexed { index, child -> keyOrder(child, "$path[$index]") }
        else -> emptyList()
    }

    private fun save(table: String, id: Long?): Long = requireNotNull(id).also { created += table to it }

    private fun saveUser(
        nickname: String,
        role: UserRole = UserRole.USER,
        channel: SignupChannel = SignupChannel.UNKNOWN,
        email: String? = null,
    ): User = users.saveAndFlush(
        User(OAuth2LoginType.KAKAO, "fixture-$nickname", nickname,
            email = email, status = UserStatus.ACTIVE, role = role, signupChannel = channel),
    ).also { save("users", it.id) }

    private fun fixTimestamps(table: String, id: Long) {
        jdbc.update("update $table set created_at = cast(? as timestamptz), updated_at = cast(? as timestamptz) where id = ?",
            AT.toString(), AT.toString(), id)
    }

    private fun accessToken(user: User): String = tokens.generateToken(
        userId = user.id!!,
        email = user.email,
        authorities = listOf("ROLE_${user.role.name}"),
        sessionId = UUID.randomUUID(),
        refreshTokenValidityInSeconds = 3600,
    ).accessToken

    companion object {
        private val AT = Instant.parse("2026-01-02T03:04:05Z")
        private const val USERS = "/api/admin/users"
        private const val PLANTS = "/api/admin/plants"
        private const val JOBS = "/api/admin/jobs"
        private const val FESTIVALS = "/api/admin/festivals"
    }
}
