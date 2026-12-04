package com.ansk98.bottled.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Room representation of a category; archived rows remain available to history. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String,
    val icon: String? = null,
    @ColumnInfo(defaultValue = "0")
    val isArchived: Boolean = false,
)
