package com.alextos.thousand.domain.models

enum class DiceSkin(val storageId: String) {
    Standard("standard"),
    Inverted("inverted"),
    Wooden("wooden"),
    Red("red"),
    Starry("starry"),
    ;

    companion object {
        fun fromStorageId(value: String?): DiceSkin =
            entries.firstOrNull { it.storageId == value } ?: Standard
    }
}
