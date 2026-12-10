package com.ansk98.bottled.domain.model

/** A spending category shared by expenses and templates. */
data class Category(
    val id: Long,
    val name: String,
    val colorHex: String,
    val icon: String?,
)
