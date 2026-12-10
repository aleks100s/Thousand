package com.alextos.thousand.domain.models

enum class DiceSkin(val storageId: String) {
    Standard("standard"),
    Inverted("inverted"),
    Wooden("wooden"),
    Red("red"),
    Starry("starry"),
    Winter("winter"),
    Roman("roman"),
    Digital("digital"),
    Spider("spider"),
    Space("space"),
    Brick("brick"),
    Cake("cake"),
    Brass("brass"),
    BuildingBlocks("building_blocks"),
    Fire("fire"),
    Iron("iron"),
    Rotten("rotten"),
    Shine("shine"),
    Monster("monster"),
    Classic("classic"),
    Mystic("mystic"),
    Fluffy("fluffy"),
    Plush("plush"),
    Bone("bone"),
    Toy("toy"),
    Glass("glass"),
    Transparent("transparent"),
    Love("love"),
    Flower("flower"),
    Mummy("mummy"),
    Luck("luck"),
    Leopard("leopard"),
    ;

    companion object {
        fun fromStorageId(value: String?): DiceSkin =
            entries.firstOrNull { it.storageId == value } ?: Standard
    }
}
