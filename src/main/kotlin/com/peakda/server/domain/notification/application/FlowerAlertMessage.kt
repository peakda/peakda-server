package com.peakda.server.domain.notification.application

import com.peakda.server.domain.collection.entity.CollectionFlower

object FlowerAlertMessage {
    fun title(flower: CollectionFlower): String =
        "${flower.displayName}${subjectMarker(flower.displayName)} 피기 시작했어요 🌸"

    fun body(flower: CollectionFlower): String =
        "이번 시즌 첫 ${flower.displayName} 기록이 올라왔어요. 지금 보러 가볼까요?"

    private fun subjectMarker(word: String): String {
        val last = word.lastOrNull() ?: return "가"
        if (last !in '가'..'힣') return "가"
        return if ((last.code - HANGUL_BASE) % JONGSEONG_COUNT == 0) "가" else "이"
    }

    private const val HANGUL_BASE = 0xAC00
    private const val JONGSEONG_COUNT = 28
}
