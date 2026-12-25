package com.peakda.server.domain.winter.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "winter_push_messages")
class WinterPushMessage(
    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "message_key", columnDefinition = "TEXT")
    val key: WinterPushMessageKey,

    title: String,

    body: String,
) : BaseTimeEntity() {

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    var title: String = title
        protected set

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    var body: String = body
        protected set

    @Column(name = "updated_by")
    var updatedBy: Long? = null
        protected set

    fun change(title: String, body: String, adminId: Long) {
        this.title = title
        this.body = body
        updatedBy = adminId
    }
}
