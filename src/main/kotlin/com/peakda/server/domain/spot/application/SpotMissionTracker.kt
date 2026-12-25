package com.peakda.server.domain.spot.application

/** 찜·기록과 같은 트랜잭션에서 이벤트 미션을 채운다. 스팟 도메인이 기간 한정 이벤트를 알지 않도록 이벤트 쪽이 구현한다. */
interface SpotMissionTracker {
    fun onFavoriteAdded(userId: Long, spotId: Long)

    /** 이번 게시로 새로 채운 미션 키. */
    fun onRecordPublished(userId: Long, spotId: Long): List<String>
}
