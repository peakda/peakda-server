package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.PartnerLinkClick
import com.peakda.server.domain.cardnews.exception.PartnerLinkNotFoundException
import com.peakda.server.domain.cardnews.repository.CardNewsPartnerLinkRepository
import com.peakda.server.domain.cardnews.repository.CardNewsRepository
import com.peakda.server.domain.cardnews.repository.PartnerLinkClickRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class PartnerLinkClickService(
    private val partnerLinkRepository: CardNewsPartnerLinkRepository,
    private val cardNewsRepository: CardNewsRepository,
    private val partnerLinkClickRepository: PartnerLinkClickRepository,
) {
    @Transactional
    fun click(linkId: Long, deviceId: String, clickedAt: Instant): String {
        val link = partnerLinkRepository.findById(linkId).orElse(null)?.takeIf { it.active }
            ?: throw PartnerLinkNotFoundException()
        cardNewsRepository.findById(link.cardNewsId).orElse(null)?.takeIf { it.status == CardNewsStatus.PUBLISHED }
            ?: throw PartnerLinkNotFoundException()
        partnerLinkClickRepository.save(PartnerLinkClick(linkId, link.cardNewsId, deviceId, clickedAt))
        return link.url
    }
}
