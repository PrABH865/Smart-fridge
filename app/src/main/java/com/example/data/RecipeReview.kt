package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipe_reviews")
data class RecipeReview(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val recipeName: String,
    val rating: Int, // 1 to 5 stars
    val reviewText: String,
    val timestamp: Long = System.currentTimeMillis()
)
