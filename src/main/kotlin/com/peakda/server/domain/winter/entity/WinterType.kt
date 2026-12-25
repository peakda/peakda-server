package com.peakda.server.domain.winter.entity

import com.fasterxml.jackson.annotation.JsonValue

enum class WinterType(@get:JsonValue val code: String) {
    OPR("opr"),
    OPM("opm"),
    OFR("ofr"),
    OFM("ofm"),
    CPR("cpr"),
    CPM("cpm"),
    CFR("cfr"),
    CFM("cfm"),
}
