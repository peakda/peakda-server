package com.peakda.server.domain.winter.entity

import com.fasterxml.jackson.annotation.JsonValue

enum class WinterTogetherRole(@get:JsonValue val code: String) {
    INVITER("inviter"),
    INVITEE("invitee"),
}
