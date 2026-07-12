package com.example.data

import kotlinx.coroutines.flow.Flow

class RecipeReviewRepository(private val recipeReviewDao: RecipeReviewDao) {
    val allReviews: Flow<List<RecipeReview>> = recipeReviewDao.getAllReviews()

    fun getReviewsForRecipe(recipeName: String): Flow<List<RecipeReview>> {
        return recipeReviewDao.getReviewsForRecipe(recipeName)
    }

    suspend fun insertReview(review: RecipeReview) {
        recipeReviewDao.insertReview(review)
    }

    suspend fun deleteReviewById(id: Int) {
        recipeReviewDao.deleteReviewById(id)
    }
}
