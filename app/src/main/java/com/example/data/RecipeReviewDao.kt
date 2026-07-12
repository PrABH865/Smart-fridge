package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeReviewDao {
    @Query("SELECT * FROM recipe_reviews ORDER BY timestamp DESC")
    fun getAllReviews(): Flow<List<RecipeReview>>

    @Query("SELECT * FROM recipe_reviews WHERE recipeName = :recipeName ORDER BY timestamp DESC")
    fun getReviewsForRecipe(recipeName: String): Flow<List<RecipeReview>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: RecipeReview)

    @Query("DELETE FROM recipe_reviews WHERE id = :id")
    suspend fun deleteReviewById(id: Int)
}
