package com.ansk98.bottled.domain.model

/** A spending category that can be archived without losing historical references. */
data class Category(
    val id: Long,
    val name: String,
    val colorHex: String,
    val icon: String?,
    val isArchived: Boolean,
)
