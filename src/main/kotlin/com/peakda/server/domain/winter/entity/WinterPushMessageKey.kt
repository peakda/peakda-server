package com.peakda.server.domain.winter.entity

/** @property placeholder 본문에 넣으면 보낼 때 값으로 바뀌는 자리. 쓸 수 있는 것이 없으면 null */
enum class WinterPushMessageKey(val linkPath: String, val placeholder: String? = null) {
    TOGETHER_COMPLETED("/winter/bingo", "{친구}"),
    FIRST_LINE("/winter/bingo"),
    ALL_CLEAR("/winter/bingo"),
    DEADLINE_BINGO("/winter/bingo", "{마감일}"),
    DEADLINE_COUPON("/winter/coupon", "{마감일}"),
    COUPON_ANNOUNCED("/winter/coupon/result"),
}
