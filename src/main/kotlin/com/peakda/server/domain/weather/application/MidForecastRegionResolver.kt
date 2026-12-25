package com.peakda.server.domain.weather.application

import com.peakda.server.infrastructure.external.kma.midfcst.MidRegionCode

/**
 * 명소의 법정동 코드(행정구역 개편 후)나 주소로 중기예보 구역을 정한다.
 * 반환값은 `weather_mid_forecasts.region_code` 에 저장되는 [MidRegionCode] 이름이다.
 */
object MidForecastRegionResolver {
    /** 강원 영동 시군구(강릉·동해·태백·속초·삼척·고성·양양). 나머지 강원은 영서. */
    private val GANGWON_YEONGDONG_SUFFIXES = setOf("150", "170", "190", "210", "230", "820", "830")

    /** 전남광주통합특별시(12) 가운데 옛 광주광역시 자치구(동·서·남·북·광산구). 나머지는 옛 전남. */
    private val GWANGJU_DISTRICTS = setOf("12210", "12240", "12270", "12300", "12330")

    private val GANGWON_NAMES = setOf("강원", "강원도", "강원특별자치도")
    private val GANGWON_YEONGDONG_NAMES = listOf("강릉", "동해", "태백", "속초", "삼척", "고성", "양양")
    private val GANGWON_YEONGSEO_NAMES = listOf("춘천", "원주", "홍천", "횡성", "영월", "평창", "정선", "철원", "화천", "양구", "인제")
    private val GWANGJU_DISTRICT_NAMES = setOf("동구", "서구", "남구", "북구", "광산구")
    private val WHITESPACE = Regex("\\s+")

    // `광주시`는 경기도의 시일 수도 있어 넣지 않는다.
    private val BY_SIDO_NAME: Map<String, MidRegionCode> = mapOf(
        MidRegionCode.SEOUL to listOf("서울", "서울시", "서울특별시"),
        MidRegionCode.BUSAN to listOf("부산", "부산시", "부산광역시"),
        MidRegionCode.DAEGU to listOf("대구", "대구시", "대구광역시"),
        MidRegionCode.INCHEON to listOf("인천", "인천시", "인천광역시"),
        MidRegionCode.GWANGJU to listOf("광주", "광주광역시"),
        MidRegionCode.DAEJEON to listOf("대전", "대전시", "대전광역시"),
        MidRegionCode.ULSAN to listOf("울산", "울산시", "울산광역시"),
        MidRegionCode.SEJONG to listOf("세종", "세종시", "세종특별자치시"),
        MidRegionCode.GYEONGGI to listOf("경기", "경기도"),
        MidRegionCode.CHUNGBUK to listOf("충북", "충청북도"),
        MidRegionCode.CHUNGNAM to listOf("충남", "충청남도"),
        MidRegionCode.JEONBUK to listOf("전북", "전라북도", "전북특별자치도"),
        MidRegionCode.JEONNAM to listOf("전남", "전라남도"),
        MidRegionCode.GYEONGBUK to listOf("경북", "경상북도"),
        MidRegionCode.GYEONGNAM to listOf("경남", "경상남도"),
        MidRegionCode.JEJU to listOf("제주", "제주도", "제주시", "제주특별자치도"),
    ).flatMap { (region, names) -> names.map { it to region } }.toMap()

    private val BY_AREA: Map<String, MidRegionCode> = mapOf(
        "11" to MidRegionCode.SEOUL,
        "26" to MidRegionCode.BUSAN,
        "27" to MidRegionCode.DAEGU,
        "28" to MidRegionCode.INCHEON,
        "29" to MidRegionCode.GWANGJU,
        "30" to MidRegionCode.DAEJEON,
        "31" to MidRegionCode.ULSAN,
        "36" to MidRegionCode.SEJONG,
        "41" to MidRegionCode.GYEONGGI,
        "43" to MidRegionCode.CHUNGBUK,
        "44" to MidRegionCode.CHUNGNAM,
        "45" to MidRegionCode.JEONBUK,
        "52" to MidRegionCode.JEONBUK,
        "46" to MidRegionCode.JEONNAM,
        "47" to MidRegionCode.GYEONGBUK,
        "48" to MidRegionCode.GYEONGNAM,
        "50" to MidRegionCode.JEJU,
    )

    fun resolve(legalDongAreaCode: String?, legalDongSigunguCode: String?): String? {
        val area = legalDongAreaCode ?: legalDongSigunguCode?.take(2) ?: return null
        val region = when (area) {
            "42", "51" -> if (legalDongSigunguCode?.drop(2) in GANGWON_YEONGDONG_SUFFIXES) {
                MidRegionCode.GANGWON_YEONGDONG
            } else {
                MidRegionCode.GANGWON_YEONGSEO
            }
            "12" -> if (legalDongSigunguCode in GWANGJU_DISTRICTS) MidRegionCode.GWANGJU else MidRegionCode.JEONNAM
            else -> BY_AREA[area]
        }
        return region?.name
    }

    /** `강원특별자치도 강릉시 …`·`제주 서귀포시`처럼 시도로 시작하는 주소의 구역. 시도나 강원 시군을 알 수 없으면 null. */
    fun resolveByAddress(address: String?): String? {
        val tokens = address?.trim()?.split(WHITESPACE).orEmpty()
        val sido = tokens.firstOrNull() ?: return null
        val sigungu = tokens.getOrNull(1)
        val region = when {
            sido in GANGWON_NAMES -> when {
                sigungu == null -> null
                GANGWON_YEONGDONG_NAMES.any(sigungu::startsWith) -> MidRegionCode.GANGWON_YEONGDONG
                GANGWON_YEONGSEO_NAMES.any(sigungu::startsWith) -> MidRegionCode.GANGWON_YEONGSEO
                else -> null
            }
            sido == "전남광주통합특별시" -> when (sigungu) {
                null -> null
                in GWANGJU_DISTRICT_NAMES -> MidRegionCode.GWANGJU
                else -> MidRegionCode.JEONNAM
            }
            else -> BY_SIDO_NAME[sido]
        }
        return region?.name
    }
}
