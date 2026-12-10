package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.application.RecordAdminAuditCommand
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.cardnews.entity.CardNews
import com.peakda.server.domain.cardnews.entity.CardNewsPartnerLink
import com.peakda.server.domain.cardnews.entity.CardNewsSlide
import com.peakda.server.domain.cardnews.entity.CardNewsSpot
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.exception.CardNewsInvalidException
import com.peakda.server.domain.cardnews.exception.CardNewsInvalidPeriodException
import com.peakda.server.domain.cardnews.exception.CardNewsNotFoundException
import com.peakda.server.domain.cardnews.exception.CardNewsSpotInvalidException
import com.peakda.server.domain.cardnews.exception.CardNewsSpotRequiredException
import com.peakda.server.domain.cardnews.exception.PartnerLinkNotFoundException
import com.peakda.server.domain.cardnews.repository.CardNewsPartnerLinkRepository
import com.peakda.server.domain.cardnews.repository.CardNewsRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSlideRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSpotRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class CardNewsAdminService(
    private val cardNewsRepository: CardNewsRepository,
    private val slideRepository: CardNewsSlideRepository,
    private val cardNewsSpotRepository: CardNewsSpotRepository,
    private val partnerLinkRepository: CardNewsPartnerLinkRepository,
    private val spotRepository: SpotRepository,
    private val assembler: CardNewsViewAssembler,
    private val adminAuditRecorder: AdminAuditRecorder,
) {
    @Transactional(readOnly = true)
    fun list(status: CardNewsStatus?, type: CardNewsType?, pageable: Pageable): Page<CardNewsCardView> =
        cardNewsRepository.findForAdmin(status, type, pageable).map(assembler::card)

    @Transactional(readOnly = true)
    fun detail(id: Long): CardNewsDetailView = assembler.detail(find(id), userId = null, forAdmin = true)

    @Transactional
    fun create(adminId: Long, command: SaveCardNewsCommand): Long {
        validate(command, existingLinkIds = emptySet())
        val cardNews = cardNewsRepository.save(
            command.toEntity().apply { publishedAt = if (status == CardNewsStatus.PUBLISHED) Instant.now() else null },
        )
        val cardNewsId = requireNotNull(cardNews.id)
        replaceChildren(cardNewsId, command, existingLinks = emptyMap())
        audit(adminId, AdminAuditAction.CARD_NEWS_CREATE, cardNewsId)
        return cardNewsId
    }

    @Transactional
    fun update(adminId: Long, id: Long, command: SaveCardNewsCommand) {
        val cardNews = find(id)
        val existingLinks = partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(id).associateBy { requireNotNull(it.id) }
        validate(command, existingLinks.keys)
        cardNews.applyCommand(command)
        replaceChildren(id, command, existingLinks)
        audit(adminId, AdminAuditAction.CARD_NEWS_UPDATE, id)
    }

    @Transactional
    fun delete(adminId: Long, id: Long) {
        val cardNews = find(id)
        slideRepository.deleteByCardNewsId(id)
        cardNewsSpotRepository.deleteByCardNewsId(id)
        partnerLinkRepository.deleteByCardNewsId(id)
        cardNewsRepository.delete(cardNews)
        audit(adminId, AdminAuditAction.CARD_NEWS_DELETE, id)
    }

    private fun find(id: Long): CardNews = cardNewsRepository.findById(id).orElseThrow { CardNewsNotFoundException() }

    private fun validate(command: SaveCardNewsCommand, existingLinkIds: Set<Long>) {
        if (command.slideImageKeys.any { it.isBlank() || it.length > MAX_IMAGE_KEY_LENGTH }) throw CardNewsInvalidException()
        if (command.partnerLinks.any { !PartnerLinkUrl.isValid(it.url) }) throw CardNewsInvalidException()
        val linkIds = command.partnerLinks.mapNotNull { it.linkId }
        if (linkIds.size != linkIds.toSet().size) throw CardNewsInvalidException()
        if (!existingLinkIds.containsAll(linkIds)) throw PartnerLinkNotFoundException()
        if (command.exposureEndsOn.isBefore(command.exposureStartsOn)) throw CardNewsInvalidPeriodException()
        val spotIds = command.spots.map { it.spotId }
        if (spotIds.size != spotIds.toSet().size) throw CardNewsSpotInvalidException()
        if (spotIds.isNotEmpty() && spotRepository.findAllById(spotIds).size != spotIds.size) throw CardNewsSpotInvalidException()
        if (command.type == CardNewsType.SPOT_RECOMMENDATION &&
            command.status == CardNewsStatus.PUBLISHED &&
            spotIds.isEmpty()
        ) {
            throw CardNewsSpotRequiredException()
        }
    }

    private fun CardNews.applyCommand(command: SaveCardNewsCommand) {
        type = command.type
        publishedAt = when (command.status) {
            CardNewsStatus.PUBLISHED -> publishedAt ?: Instant.now()
            CardNewsStatus.DRAFT -> null
        }
        status = command.status
        title = command.title
        caption = command.caption
        coverImageKey = command.coverImageKey
        sourceUrl = command.sourceUrl
        season = command.season
        exposureStartsOn = command.exposureStartsOn
        exposureEndsOn = command.exposureEndsOn
        representative = command.representative
        keepInArchive = command.keepInArchive
    }

    private fun replaceChildren(
        cardNewsId: Long,
        command: SaveCardNewsCommand,
        existingLinks: Map<Long, CardNewsPartnerLink>,
    ) {
        slideRepository.deleteByCardNewsId(cardNewsId)
        cardNewsSpotRepository.deleteByCardNewsId(cardNewsId)
        slideRepository.saveAll(
            command.slideImageKeys.mapIndexed { index, key -> CardNewsSlide(cardNewsId, index + 1, key) },
        )
        cardNewsSpotRepository.saveAll(
            command.spots.mapIndexed { index, spot ->
                CardNewsSpot(cardNewsId, index + 1, spot.spotId, spot.sourceNote, spot.checkedOn)
            },
        )
        replacePartnerLinks(cardNewsId, command.partnerLinks, existingLinks)
    }

    // 이미 공유한 /go/{id} 주소가 끊기지 않도록 남는 링크는 id 를 유지한 채 고친다.
    private fun replacePartnerLinks(
        cardNewsId: Long,
        commands: List<SaveCardNewsPartnerLinkCommand>,
        existing: Map<Long, CardNewsPartnerLink>,
    ) {
        val keptIds = commands.mapNotNull { it.linkId }.toSet()
        partnerLinkRepository.deleteAllByIdInBatch(existing.keys - keptIds)
        commands.forEachIndexed { index, command ->
            val link = command.linkId?.let(existing::getValue)
            if (link == null) {
                partnerLinkRepository.save(
                    CardNewsPartnerLink(
                        cardNewsId = cardNewsId,
                        sortOrder = index + 1,
                        name = command.name,
                        buttonText = command.buttonText,
                        url = command.url,
                        active = command.active,
                    ),
                )
            } else {
                link.sortOrder = index + 1
                link.name = command.name
                link.buttonText = command.buttonText
                link.url = command.url
                link.active = command.active
            }
        }
    }

    companion object {
        private const val MAX_IMAGE_KEY_LENGTH = 500
    }

    private fun audit(adminId: Long, action: AdminAuditAction, cardNewsId: Long) {
        adminAuditRecorder.record(
            RecordAdminAuditCommand(
                adminId = adminId,
                action = action,
                targetType = AdminAuditTargetType.CARD_NEWS,
                targetId = cardNewsId,
            ),
        )
    }
}
