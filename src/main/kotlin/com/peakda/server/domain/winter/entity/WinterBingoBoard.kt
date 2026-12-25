package com.peakda.server.domain.winter.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

@Entity
@Table(
    name = "winter_bingo_boards",
    uniqueConstraints = [UniqueConstraint(name = "uk_winter_bingo_boards_user", columnNames = ["user_id"])],
)
class WinterBingoBoard(
    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Column(name = "started_at", nullable = false)
    val startedAt: Instant,

    @Column(name = "seen_line_count", nullable = false)
    var seenLineCount: Int = 0,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
