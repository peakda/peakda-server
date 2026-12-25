package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterEventState
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query

interface WinterEventStateRepository : JpaRepository<WinterEventState, Long> {

    /** 응모 저장과 확인·추첨·발표가 겹치지 않게 한 줄로 세운다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM WinterEventState s WHERE s.id = 1")
    fun findForUpdate(): WinterEventState

    @Query("SELECT s FROM WinterEventState s WHERE s.id = 1")
    fun find(): WinterEventState
}
