package com.peakda.server.common.address

enum class Province(val shortName: String, private val aliases: Set<String>) {
    SEOUL("서울", setOf("서울특별시", "서울시")),
    BUSAN("부산", setOf("부산광역시", "부산시")),
    DAEGU("대구", setOf("대구광역시", "대구시")),
    INCHEON("인천", setOf("인천광역시", "인천시")),
    GWANGJU("광주", setOf("광주광역시")),
    DAEJEON("대전", setOf("대전광역시", "대전시")),
    ULSAN("울산", setOf("울산광역시", "울산시")),
    SEJONG("세종", setOf("세종특별자치시", "세종시")),
    GYEONGGI("경기", setOf("경기도")),
    GANGWON("강원", setOf("강원특별자치도", "강원도")),
    CHUNGBUK("충북", setOf("충청북도")),
    CHUNGNAM("충남", setOf("충청남도")),
    JEONBUK("전북", setOf("전북특별자치도", "전라북도")),
    JEONNAM("전남", setOf("전라남도")),
    GYEONGBUK("경북", setOf("경상북도")),
    GYEONGNAM("경남", setOf("경상남도")),
    JEJU("제주", setOf("제주특별자치도", "제주도")),
    ;

    companion object {
        private val byName: Map<String, Province> = entries
            .flatMap { province -> (province.aliases + province.shortName).map { it to province } }
            .toMap()

        fun ofAddress(address: String?): Province? = tokens(address).firstOrNull()?.let(byName::get)

        fun shortRegion(address: String?): String? {
            val tokens = tokens(address)
            val province = tokens.firstOrNull()?.let(byName::get) ?: return null
            val district = tokens.getOrNull(1)?.takeIf { it.endsWith("시") || it.endsWith("군") || it.endsWith("구") }
            return listOfNotNull(province.shortName, district).joinToString(" ")
        }

        private fun tokens(address: String?): List<String> =
            address?.trim()?.split(Regex("\\s+"))?.filter { it.isNotBlank() }.orEmpty()
    }
}
