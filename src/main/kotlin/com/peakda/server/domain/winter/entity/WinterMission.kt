package com.peakda.server.domain.winter.entity

import com.fasterxml.jackson.annotation.JsonValue

/** 빙고판에 놓이는 순서(왼쪽 위부터 가로로)다. 순서를 바꾸면 줄 판정이 달라진다. */
enum class WinterMission(@get:JsonValue val key: String) {
    WINTER_TEST("wintertest"),
    SAVE_SPOT("save_spot"),
    TOGETHER_TEST("together_test"),
    TOGETHER_RECOMMEND("together_recommend"),
    RECORD_WINTER("record_winter"),
    RECORD_TREE("record_tree"),
    RECORD_SNOW("record_snow"),
    RECORD_SUNRISE("record_sunrise"),
    RECORD_TWO_SPOTS("record_two_spots"),
    ;

    companion object {
        private val LINES = listOf(
            listOf(0, 1, 2),
            listOf(3, 4, 5),
            listOf(6, 7, 8),
            listOf(0, 3, 6),
            listOf(1, 4, 7),
            listOf(2, 5, 8),
            listOf(0, 4, 8),
            listOf(2, 4, 6),
        ).map { cells -> cells.map { entries[it] } }

        fun countLines(completed: Set<WinterMission>): Int = LINES.count(completed::containsAll)
    }
}
