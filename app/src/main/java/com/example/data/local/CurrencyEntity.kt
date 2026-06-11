package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val charCode: String,
    val id: String,
    val numCode: String,
    val name: String,
    val nominal: Int,
    val value: Double,
    val previous: Double,
    val lastUpdated: Long
)
