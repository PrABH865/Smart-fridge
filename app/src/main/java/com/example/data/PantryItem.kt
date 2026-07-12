package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_items")
data class PantryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val quantity: Double = 1.0,
    val unit: String = "pcs",
    val barcode: String? = null,
    val expirationDate: Long? = null, // Epoch timestamp in ms, null if none
    val isStaple: Boolean = false,
    val isFromFridgePhoto: Boolean = false,
    val nutritionalScore: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)
