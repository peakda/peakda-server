package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class WinterSummaryService(
    private val testResultRepository: WinterTestResultRepository,
    private val bingoService: WinterBingoService,
    private val couponService: WinterCouponService,
    private val properties: WinterEventProperties,
) {

    fun get(userId: Long): WinterSummaryView {
        val result = testResultRepository.findByUserId(userId)
        return WinterSummaryView(
            winterType = result?.winterType,
            testedAt = result?.testedAt,
            bingo = bingoService.get(userId),
            couponStatus = couponService.get(userId)?.status,
            endsAt = properties.endsAt,
        )
    }
}
