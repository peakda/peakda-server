package com.peakda.server.domain.festival.landmark.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Entity
@Table(name = "festival_landmarks")
class FestivalLandmark(
    @Column(name = "festival_id", nullable = false, updatable = false)
    val festivalId: Long,

    @Column(name = "region_label", columnDefinition = "TEXT")
    var regionLabel: String? = null,

    @Column(name = "tour_api_content_id", columnDefinition = "TEXT")
    var tourApiContentId: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "place_type", columnDefinition = "TEXT")
    var placeType: LandmarkPlaceType? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "store_type", columnDefinition = "TEXT")
    var storeType: LandmarkStoreType? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "end_date_status", columnDefinition = "TEXT")
    var endDateStatus: LandmarkEndDateStatus? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "lighting_status", columnDefinition = "TEXT")
    var lightingStatus: LandmarkLightingStatus? = null,

    @Column(name = "lights_on_at")
    var lightsOnAt: LocalTime? = null,

    @Column(name = "lights_off_at")
    var lightsOffAt: LocalTime? = null,

    @Column(name = "lighting_note", columnDefinition = "TEXT")
    var lightingNote: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "pre_dawn_entry", columnDefinition = "TEXT")
    var preDawnEntry: LandmarkPreDawnEntry? = null,

    @Convert(converter = DayOfWeekSetConverter::class)
    @Column(name = "closed_weekdays", columnDefinition = "TEXT")
    var closedWeekdays: Set<DayOfWeek> = emptySet(),

    @Column(name = "closed_days_note", columnDefinition = "TEXT")
    var closedDaysNote: String? = null,

    @Column(name = "free_admission", nullable = false)
    var freeAdmission: Boolean = false,

    @Convert(converter = LandmarkUsageConditionSetConverter::class)
    @Column(name = "usage_conditions", columnDefinition = "TEXT")
    var usageConditions: Set<LandmarkUsageCondition> = emptySet(),

    @Column(name = "parking_name", columnDefinition = "TEXT")
    var parkingName: String? = null,

    @Column(name = "parking_address", columnDefinition = "TEXT")
    var parkingAddress: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "parking_fee", columnDefinition = "TEXT")
    var parkingFee: LandmarkParkingFee? = null,

    @Column(name = "parking_note", columnDefinition = "TEXT")
    var parkingNote: String? = null,

    @Column(name = "photo_credit", columnDefinition = "TEXT")
    var photoCredit: String? = null,

    @Column(name = "last_verified_on")
    var lastVerifiedOn: LocalDate? = null,

    @Column(name = "spot_id")
    var spotId: Long? = null,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
