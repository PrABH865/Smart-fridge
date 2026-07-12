package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null,
    val maxOutputTokens: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

// --- Domain/App Specific Models returned from Gemini ---

@JsonClass(generateAdapter = true)
data class Recipe(
    val name: String,
    val difficulty: String, // Easy, Medium, Hard
    val prepTime: String, // e.g. "15 mins"
    val calories: Int,
    val allIngredients: List<String>,
    val missingIngredients: List<String>,
    val dietaryTags: List<String>, // e.g. ["Vegetarian", "Keto", "Gluten-Free", "Vegan"]
    val steps: List<String>
)

@JsonClass(generateAdapter = true)
data class FridgeAnalysisResult(
    val ingredients: List<String>,
    val recipes: List<Recipe>
)
