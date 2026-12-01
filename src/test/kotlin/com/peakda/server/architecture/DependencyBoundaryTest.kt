package com.peakda.server.architecture

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.io.File

/**
 * `src/main/kotlin` 의 계층·도메인 의존 경계를 소스 텍스트로 검사한다.
 *
 * 검사하는 경계:
 * 1. application → presentation: 새 참조 금지. 기존 위반은 [DependencyBoundaryBaseline.applicationToPresentation].
 * 2. application → 스케줄러 인프라: 새 참조 금지. 수동 잡은 관리자 포트(`ManualJobLauncher`)로만 실행한다.
 *    기존 위반은 [DependencyBoundaryBaseline.applicationToScheduler].
 * 3. 관리자 도메인 밖 → 관리자 도메인: 감사 기록 계약의 정확한 FQCN 만 허용. 수동 잡 포트는 그 구현인 스케줄러 인프라만 참조한다.
 *
 * 외부 API·메일·푸시 클라이언트처럼 이번에 다루지 않은 domain → infrastructure 의존은 검사하지 않는다.
 * 리플렉션과 Spring 빈 연결은 보지 않으므로 `AdminOperationWiringIntegrationTest` 가 따로 확인한다.
 */
class DependencyBoundaryTest {

    @Test
    fun `검사 대상 소스를 모두 읽는다`() {
        assertThat(sources).hasSizeGreaterThan(300)
        assertThat(sources.map { it.path })
            .contains("domain/admin/application/SchedulerJobAdminService.kt", "infrastructure/scheduler/ManualJobRegistry.kt")
        assertThat(sources.filter { it.packageName.isBlank() }).isEmpty()
    }

    @Test
    fun `application 은 새 presentation 참조를 만들지 않는다`() {
        val actual = APPLICATION_TO_PRESENTATION.violations(sources)

        assertThat(BoundaryRule.compareWithBaseline(actual, DependencyBoundaryBaseline.applicationToPresentation)).isEmpty()
    }

    @Test
    fun `관리자 조회 결과를 분리한 유스케이스는 presentation 예외를 두지 않는다`() {
        val actual = APPLICATION_TO_PRESENTATION.violations(sources)

        assertThat(sources.map { it.path }).containsAll(SEPARATED_ADMIN_USE_CASES)
        assertThat(DependencyBoundaryBaseline.applicationToPresentation.keys).doesNotContainAnyElementsOf(SEPARATED_ADMIN_USE_CASES)
        assertThat(actual.keys).doesNotContainAnyElementsOf(SEPARATED_ADMIN_USE_CASES)
    }

    @Test
    fun `application 은 새 스케줄러 인프라 참조를 만들지 않는다`() {
        val actual = APPLICATION_TO_SCHEDULER.violations(sources)

        assertThat(BoundaryRule.compareWithBaseline(actual, DependencyBoundaryBaseline.applicationToScheduler)).isEmpty()
    }

    @Test
    fun `관리자 application 의 스케줄러 예외는 실행 이력 타입뿐이다`() {
        val adminExceptions = DependencyBoundaryBaseline.applicationToScheduler
            .filterKeys { it.startsWith("domain/admin/application/") }
            .values.flatten()

        assertThat(adminExceptions).isNotEmpty.allSatisfy { reference ->
            assertThat(reference).startsWith("$SCHEDULER_PACKAGE.history.")
        }
    }

    @Test
    fun `스케줄러 예외 목록에는 수동 잡 등록·실행 구현이 들어가지 않는다`() {
        val manualJobTypes = listOf("ManualJobRegistry", "ManualJobExecutor", "ManualTriggerableJob", "SchedulerManualJobLauncher")
            .map { "$SCHEDULER_PACKAGE.$it" }

        DependencyBoundaryBaseline.applicationToScheduler.values.flatten().forEach { reference ->
            assertThat(manualJobTypes).noneSatisfy { assertThat(reference).startsWith(it) }
        }
    }

    @Test
    fun `관리자 도메인 밖에서는 감사 기록 계약과 수동 잡 포트만 참조한다`() {
        assertThat(ADMIN_PORTS_ONLY.violations(sources)).isEmpty()
    }

    // ---- 검사기 자체의 동작: 메모리상의 위반 소스로 실패하는지 확인한다 ----

    @Test
    fun `별칭 import 와 와일드카드 import 도 금지 의존으로 잡는다`() {
        val aliased = source(
            "domain/spot/application/Aliased.kt",
            """
            package com.peakda.server.domain.spot.application

            import com.peakda.server.domain.spot.presentation.response.SpotResponse as Out
            """,
        )
        val wildcard = source(
            "domain/admin/application/Wildcard.kt",
            """
            package com.peakda.server.domain.admin.application

            import com.peakda.server.infrastructure.scheduler.*
            """,
        )

        assertThat(APPLICATION_TO_PRESENTATION.violations(listOf(aliased)))
            .containsEntry(aliased.path, setOf("com.peakda.server.domain.spot.presentation.response.SpotResponse"))
        assertThat(APPLICATION_TO_SCHEDULER.violations(listOf(wildcard)))
            .containsEntry(wildcard.path, setOf("$SCHEDULER_PACKAGE.*"))
    }

    @Test
    fun `코드 안의 완전한 이름 참조는 잡고 주석과 문자열 안의 이름은 무시한다`() {
        val inline = source(
            "domain/admin/application/Inline.kt",
            """
            package com.peakda.server.domain.admin.application

            /** com.peakda.server.infrastructure.scheduler.ManualJobExecutor 를 쓰지 않는다. */
            class Inline(context: Any) {
                // com.peakda.server.infrastructure.scheduler.ManualJobExecutor
                val note = "com.peakda.server.infrastructure.scheduler.ManualJobExecutor"
                val quote = '"'
                val type = com.peakda.server.infrastructure.scheduler.ManualJobRegistry::class
            }
            """,
        )

        assertThat(inline.references).containsExactly("$SCHEDULER_PACKAGE.ManualJobRegistry")
        assertThat(APPLICATION_TO_SCHEDULER.violations(listOf(inline)))
            .containsEntry(inline.path, setOf("$SCHEDULER_PACKAGE.ManualJobRegistry"))
    }

    @Test
    fun `중첩 주석·원시 문자열·이스케이프 문자·문자열 템플릿 뒤의 코드 참조도 정확히 읽는다`() {
        val tricky = source(
            "domain/admin/application/Tricky.kt",
            "package com.peakda.server.domain.admin.application\n\n" +
                "/* 바깥 /* 안쪽 com.peakda.server.infrastructure.scheduler.A */ 여전히 주석 com.peakda.server.infrastructure.scheduler.B */\n" +
                "val raw = \"\"\"\n  com.peakda.server.infrastructure.scheduler.C\n\"\"\"\n" +
                "val apostrophe = '\\''\n" +
                "val template = \"${'$'}{listOf(\"x\")} com.peakda.server.infrastructure.scheduler.D\"\n" +
                "val real = com.peakda.server.infrastructure.scheduler.ManualJobExecutor::class\n",
        )

        assertThat(tricky.references).containsExactly("$SCHEDULER_PACKAGE.ManualJobExecutor")
    }

    @Test
    fun `수동 잡 포트는 스케줄러 인프라만 참조할 수 있다`() {
        val launcherImport = "import com.peakda.server.domain.admin.application.ManualJobLauncher"
        val adapter = source("infrastructure/scheduler/Adapter.kt", "package com.peakda.server.infrastructure.scheduler\n\n$launcherImport")
        val bypass = source("domain/spot/application/Bypass.kt", "package com.peakda.server.domain.spot.application\n\n$launcherImport")

        assertThat(ADMIN_PORTS_ONLY.violations(listOf(adapter, bypass))).containsOnlyKeys(bypass.path)
    }

    @Test
    fun `허용 FQCN 은 정확히 일치할 때만 통과하고 비슷한 패키지 이름은 대상이 아니다`() {
        val caller = source(
            "domain/report/application/Caller.kt",
            """
            package com.peakda.server.domain.report.application

            import com.peakda.server.domain.admin.application.AdminAuditRecorder
            import com.peakda.server.domain.admin.entity.AdminAuditAction.REPORT_RESOLVE
            import com.peakda.server.domain.admin.application.JpaAdminAuditRecorder
            import com.peakda.server.domain.admin.repository.AdminAuditLogRepository
            import com.peakda.server.domain.admin.application.*
            import com.peakda.server.domain.report.presentationx.Lookalike
            """,
        )

        assertThat(ADMIN_PORTS_ONLY.violations(listOf(caller))).containsEntry(
            caller.path,
            setOf(
                "com.peakda.server.domain.admin.application.*",
                "com.peakda.server.domain.admin.application.JpaAdminAuditRecorder",
                "com.peakda.server.domain.admin.repository.AdminAuditLogRepository",
            ),
        )
        assertThat(APPLICATION_TO_PRESENTATION.violations(listOf(caller))).isEmpty()
    }

    @Test
    fun `baseline 비교는 새 위반과 정리된 항목을 모두 알려 준다`() {
        val problems = BoundaryRule.compareWithBaseline(
            actual = mapOf("a.kt" to setOf("x.Old", "x.New")),
            baseline = mapOf("a.kt" to setOf("x.Old"), "b.kt" to setOf("x.Gone")),
        )

        assertThat(problems).containsExactlyInAnyOrder(
            "새 금지 의존 a.kt -> [x.New]",
            "정리된 baseline 항목(삭제 필요) b.kt -> [x.Gone]",
        )
    }

    private fun source(path: String, text: String) = KotlinSourceReader.read(path, text.trimIndent())

    companion object {
        private const val MAIN_SOURCE_ROOT = "src/main/kotlin/com/peakda/server"
        private const val SCHEDULER_PACKAGE = "com.peakda.server.infrastructure.scheduler"
        private const val ADMIN_PACKAGE = "com.peakda.server.domain.admin"

        private val APPLICATION_PACKAGE = Regex("""^com\.peakda\.server\.domain(\.\w+)*\.application(\..+)?$""")
        private val PRESENTATION_PACKAGE = Regex("""^com\.peakda\.server\.domain(\.\w+)*\.presentation(\..+)?$""")

        private val APPLICATION_TO_PRESENTATION = BoundaryRule(
            name = "application -> presentation",
            appliesTo = { APPLICATION_PACKAGE.matches(it.packageName) },
            forbids = { PRESENTATION_PACKAGE.matches(it.removeSuffix(".*")) },
        )

        private val APPLICATION_TO_SCHEDULER = BoundaryRule(
            name = "application -> infrastructure.scheduler",
            appliesTo = { APPLICATION_PACKAGE.matches(it.packageName) },
            forbids = { BoundaryRule.inPackage(it, SCHEDULER_PACKAGE) },
        )

        private val AUDIT_CONTRACT = setOf(
            "$ADMIN_PACKAGE.application.AdminAuditRecorder",
            "$ADMIN_PACKAGE.application.RecordAdminAuditCommand",
            "$ADMIN_PACKAGE.entity.AdminAuditAction",
            "$ADMIN_PACKAGE.entity.AdminAuditTargetType",
        )

        /**
         * 관리자 도메인이 밖으로 내놓는 계약. 감사 기록은 어디서나, 수동 잡 포트는 그 구현인 스케줄러 인프라만 참조한다.
         * 다른 도메인이 수동 잡 포트를 직접 쓰면 관리자 유스케이스의 감사·중복 실행 확인을 건너뛰게 된다.
         */
        private val ADMIN_PORTS_ONLY = BoundaryRule(
            name = "outside admin -> admin ports",
            appliesTo = { !BoundaryRule.inPackage(it.packageName, ADMIN_PACKAGE) },
            forbids = { BoundaryRule.inPackage(it, ADMIN_PACKAGE) },
            allowedFor = { source ->
                if (BoundaryRule.inPackage(source.packageName, SCHEDULER_PACKAGE)) {
                    AUDIT_CONTRACT + "$ADMIN_PACKAGE.application.ManualJobLauncher"
                } else {
                    AUDIT_CONTRACT
                }
            },
        )

        /** 소스 트리는 테스트마다 다시 읽지 않고 한 번만 읽는다. */
        private val sources: List<KotlinSource> by lazy { KotlinSourceReader.readTree(File(MAIN_SOURCE_ROOT)) }

        /** 관리자 조회 결과와 응답 매핑을 분리한 유스케이스. presentation 예외를 다시 두지 않는다. */
        private val SEPARATED_ADMIN_USE_CASES = listOf(
            "domain/user/application/UserAdminService.kt",
            "domain/admin/application/AdminAuditQueryService.kt",
            "domain/admin/application/SchedulerJobAdminService.kt",
            "domain/location/application/LocationUsageQueryService.kt",
            "domain/spot/application/PlantAdminService.kt",
            "domain/festival/application/FestivalEditorialAdminService.kt",
        )
    }
}
