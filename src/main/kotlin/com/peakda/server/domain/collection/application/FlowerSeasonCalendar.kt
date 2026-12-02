package com.peakda.server.domain.collection.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import java.time.LocalDate

/**
 * 꽃별 "이번 시즌" 기간을 평년 절정 기간([CollectionFlower.typicalPeakRange])으로 정한다.
 *
 * 이번 시즌은 올해 시작하는 시즌이다. 아직 시작 전이면 다가올 기간을, 이미 끝났으면 올해 끝난 기간을 준다.
 * 동백처럼 해를 넘기는 기간(12/1~3/15)은 오늘이 연초 꼬리(~3/15)에 있으면 작년에 시작한 시즌이 이번 시즌이다.
 * 평년 기간 데이터가 없는 꽃은 null이다.
 */
object FlowerSeasonCalendar {

    fun currentSeason(flower: CollectionFlower, today: LocalDate): FlowerSeasonWindow? {
        val range = flower.typicalPeakRange ?: return null
        val year = today.year
        if (range.from <= range.to) {
            return FlowerSeasonWindow(range.from.atYear(year), range.to.atYear(year))
        }
        val tailEnd = range.to.atYear(year)
        return if (!today.isAfter(tailEnd)) {
            FlowerSeasonWindow(range.from.atYear(year - 1), tailEnd)
        } else {
            FlowerSeasonWindow(range.from.atYear(year), range.to.atYear(year + 1))
        }
    }
}
