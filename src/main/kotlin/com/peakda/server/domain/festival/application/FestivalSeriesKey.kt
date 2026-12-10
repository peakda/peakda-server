package com.peakda.server.domain.festival.application

import com.peakda.server.common.address.Province

object FestivalSeriesKey {
    private val year = Regex("(19|20)\\d{2}\\s*년?")
    private val ordinal = Regex("제?\\s*\\d+\\s*(회|번째|차)")
    private val symbols = Regex("[^0-9A-Za-z가-힣]")

    // 회차와 연도를 뺀 이름이 같고 시·도가 같으면 같은 축제의 다른 회차로 본다. 장소명은 해마다 조금씩 달라 쓰지 않는다.
    fun of(name: String, roadAddress: String?, landLotAddress: String?): String {
        val baseName = name.replace(year, "").replace(ordinal, "").replace(symbols, "").lowercase()
        val province = Province.ofAddress(roadAddress) ?: Province.ofAddress(landLotAddress)
        return "${province?.name.orEmpty()}:${baseName.ifBlank { name.trim() }}"
    }
}
