package com.peakda.server.domain.cardnews.application

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class CardNewsWeek(val startsOn: LocalDate) {
    val endsOn: LocalDate get() = startsOn.plusDays(6)
    private val thursday: LocalDate get() = startsOn.plusDays(3)
    val year: Int get() = thursday.year
    val month: Int get() = thursday.monthValue
    val weekOfMonth: Int get() = (thursday.dayOfMonth - 1) / 7 + 1

    companion object {
        fun of(date: LocalDate) = CardNewsWeek(date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))

        fun firstOf(year: Int) = of(LocalDate.of(year, 1, 4))
    }
}
