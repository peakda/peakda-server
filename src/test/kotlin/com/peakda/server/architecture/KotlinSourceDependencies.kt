package com.peakda.server.architecture

import java.io.File

/** 한 Kotlin 소스 파일의 패키지와, 이 프로젝트 타입·패키지에 대한 참조. */
internal data class KotlinSource(
    val path: String,
    val packageName: String,
    val references: Set<String>,
)

/**
 * Kotlin 소스를 텍스트로 읽어 프로젝트 내부 의존을 뽑는다.
 *
 * - `import`(별칭 `as` 포함)는 가져온 이름을, 와일드카드 import 는 `패키지.*` 를 참조로 본다.
 * - 코드 안의 `com.peakda.server.…` 완전한 이름(FQCN) 참조도 참조로 본다.
 * - 주석과 문자열 리터럴 안의 이름은 의존이 아니므로 제외한다.
 *
 * 컴파일러 수준의 해석이 아니라 소스 텍스트 검사다. 같은 패키지 참조, 리플렉션·빈 연결, 문자열 안의 이름
 * (`@Query` JPQL 의 `new com.peakda…`·enum FQCN, 문자열 템플릿 안의 코드), 백틱으로 감싼 import 는 보지 않는다.
 */
internal object KotlinSourceReader {
    private const val ROOT_PACKAGE = "com.peakda.server"
    private val PACKAGE = Regex("""^\s*package\s+([\w.]+)""")
    private val IMPORT = Regex("""^\s*import\s+(\w+(?:\.\w+)*(?:\.\*)?)""")
    private val QUALIFIED = Regex("""(?<![\w.])com\.peakda\.server(?:\.\w+)+""")

    fun readTree(root: File): List<KotlinSource> =
        root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .map { read(it.relativeTo(root).invariantSeparatorsPath, it.readText()) }
            .toList()

    fun read(path: String, text: String): KotlinSource {
        var packageName = ""
        val references = sortedSetOf<String>()
        stripCommentsAndStrings(text).lineSequence().forEach { line ->
            val packageMatch = PACKAGE.find(line)
            val importMatch = IMPORT.find(line)
            when {
                packageMatch != null -> packageName = packageMatch.groupValues[1]
                importMatch != null -> references += importMatch.groupValues[1]
                else -> QUALIFIED.findAll(line).forEach { references += it.value }
            }
        }
        return KotlinSource(path, packageName, references.filterTo(sortedSetOf()) { it.startsWith("$ROOT_PACKAGE.") })
    }

    /** 주석·문자열·문자 리터럴을 공백으로 바꾼다. 줄 구조는 유지한다. */
    fun stripCommentsAndStrings(text: String): String {
        val out = StringBuilder(text.length)
        var i = 0
        fun blank(until: Int) {
            while (i < until && i < text.length) {
                out.append(if (text[i] == '\n') '\n' else ' ')
                i++
            }
        }
        while (i < text.length) {
            val c = text[i]
            val next = text.getOrNull(i + 1)
            when {
                c == '/' && next == '/' -> blank(text.indexOf('\n', i).let { if (it < 0) text.length else it })
                c == '/' && next == '*' -> blank(blockCommentEnd(text, i))
                text.startsWith("\"\"\"", i) -> blank(rawStringEnd(text, i))
                c == '"' -> blank(quotedEnd(text, i, '"'))
                c == '\'' -> blank(quotedEnd(text, i, '\''))
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    /** 중첩된 블록 주석까지 포함한 끝 위치(배타). */
    private fun blockCommentEnd(text: String, start: Int): Int {
        var depth = 0
        var i = start
        while (i < text.length) {
            when {
                text.startsWith("/*", i) -> { depth++; i += 2 }
                text.startsWith("*/", i) -> { depth--; i += 2; if (depth == 0) return i }
                else -> i++
            }
        }
        return text.length
    }

    private fun rawStringEnd(text: String, start: Int): Int {
        val close = text.indexOf("\"\"\"", start + 3)
        if (close < 0) return text.length
        var end = close + 3
        while (text.getOrNull(end) == '"') end++
        return end
    }

    /** 한 줄 문자열·문자 리터럴의 끝 위치(배타). 줄을 넘기지 않아 잘못 읽어도 다음 줄에 번지지 않는다. */
    private fun quotedEnd(text: String, start: Int, quote: Char): Int {
        var i = start + 1
        while (i < text.length && text[i] != '\n') {
            when (text[i]) {
                '\\' -> i += 2
                quote -> return i + 1
                else -> i++
            }
        }
        return i
    }
}

/**
 * 소스 패키지 조건에 맞는 파일이 금지 대상 참조를 갖는지 본다.
 * [allowedFor] 는 소스 파일별로 허용하는 정확한 FQCN 목록이다. 그 타입의 중첩 멤버는 허용하지만 와일드카드 import 는 허용하지 않는다.
 */
internal class BoundaryRule(
    val name: String,
    private val appliesTo: (KotlinSource) -> Boolean,
    private val forbids: (String) -> Boolean,
    private val allowedFor: (KotlinSource) -> Set<String> = { emptySet() },
) {
    fun violations(sources: List<KotlinSource>): Map<String, Set<String>> =
        sources.filter(appliesTo)
            .associate { source ->
                val allowed = allowedFor(source)
                source.path to source.references.filterTo(sortedSetOf()) { forbids(it) && !isAllowed(it, allowed) }
            }
            .filterValues { it.isNotEmpty() }
            .toSortedMap()

    private fun isAllowed(reference: String, allowed: Set<String>): Boolean =
        !reference.endsWith(".*") && allowed.any { reference == it || reference.startsWith("$it.") }

    companion object {
        /** 참조(와일드카드 포함)가 [packageName] 또는 그 하위 패키지를 가리키는지. */
        fun inPackage(reference: String, packageName: String): Boolean {
            val target = reference.removeSuffix(".*")
            return target == packageName || target.startsWith("$packageName.")
        }

        /** 실제 위반과 파일별 baseline 의 차이. 새 위반과, 이미 정리돼 지워야 할 baseline 항목을 함께 알려 준다. */
        fun compareWithBaseline(
            actual: Map<String, Set<String>>,
            baseline: Map<String, Set<String>>,
        ): List<String> {
            val added = actual.mapNotNull { (path, refs) ->
                (refs - baseline[path].orEmpty()).takeIf { it.isNotEmpty() }?.let { "새 금지 의존 $path -> $it" }
            }
            val stale = baseline.mapNotNull { (path, refs) ->
                (refs - actual[path].orEmpty()).takeIf { it.isNotEmpty() }?.let { "정리된 baseline 항목(삭제 필요) $path -> $it" }
            }
            return added + stale
        }
    }
}
