package com.peakda.server.domain.spot.entity

import com.peakda.server.domain.collection.entity.CollectionFlower

enum class FlowerKey {
    PLUM,
    CHERRY,
    FORSYTHIA,
    AZALEA_KR,
    AZALEA,
    CANOLA,
    TULIP,
    HYDRANGEA,
    LOTUS,
    SUNFLOWER,
    BUCKWHEAT,
    COSMOS,
    PINK_MUHLY,
    SILVERGRASS,
    CHRYSANTHEMUM,
    MAPLE,
    GINKGO,
    CAMELLIA,
    CHRISTMAS_TREE,
    DOUBLE_CHERRY,
    MAGNOLIA,
    LAVENDER,
    IRIS,
    ROSE,
    PEONY,
    DAISY,
    ICE_PLANT,
    PURPLETOP_VERVAIN,
    TRUMPET_CREEPER,
    CRAPE_MYRTLE,
    MARIGOLD,
    SULFUR_COSMOS,
    TATARIAN_ASTER,
    KOCHIA,
    RICE,
    COTTON,
    REED,
    PAMPAS_GRASS,
    METASEQUOIA,
    SNOW_FLOWER,
    ;

    companion object {
        fun of(flower: CollectionFlower): FlowerKey = valueOf(flower.name)
    }
}
