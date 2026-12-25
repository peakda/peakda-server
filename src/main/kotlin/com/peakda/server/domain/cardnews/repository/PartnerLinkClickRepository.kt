package com.peakda.server.domain.cardnews.repository

import com.peakda.server.domain.cardnews.entity.PartnerLinkClick
import org.springframework.data.jpa.repository.JpaRepository

interface PartnerLinkClickRepository : JpaRepository<PartnerLinkClick, Long>
