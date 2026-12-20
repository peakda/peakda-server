package com.peakda.server.domain.festival.landmark.entity

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import java.time.DayOfWeek

abstract class CommaSeparatedEnumSetConverter<E : Enum<E>>(
    private val parse: (String) -> E,
) : AttributeConverter<Set<E>, String?> {

    override fun convertToDatabaseColumn(attribute: Set<E>?): String? =
        attribute?.takeIf { it.isNotEmpty() }?.sortedBy { it.ordinal }?.joinToString(",") { it.name }

    override fun convertToEntityAttribute(dbData: String?): Set<E> =
        dbData?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)?.map(parse)?.toSet().orEmpty()
}

@Converter
class DayOfWeekSetConverter : CommaSeparatedEnumSetConverter<DayOfWeek>(DayOfWeek::valueOf)

@Converter
class LandmarkUsageConditionSetConverter :
    CommaSeparatedEnumSetConverter<LandmarkUsageCondition>(LandmarkUsageCondition::valueOf)
