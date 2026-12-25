package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterPushMessage
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import org.springframework.data.jpa.repository.JpaRepository

interface WinterPushMessageRepository : JpaRepository<WinterPushMessage, WinterPushMessageKey>
