package com.peakda.server.domain.spot.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Season

data class UpdatePlantCommand(
    val name: String? = null,
    val sortOrder: Int? = null,
    val status: PlantStatus? = null,
    val bloomCategory: BloomCategory? = null,
    val collectionFlower: CollectionFlower? = null,
    val flowerKey: FlowerKey? = null,
    val clearBloomCategory: Boolean = false,
    val clearCollectionFlower: Boolean = false,
    val clearFlowerKey: Boolean = false,
    val seasons: Set<Season>? = null,
)
