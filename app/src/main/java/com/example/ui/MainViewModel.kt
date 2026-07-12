package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.ShoppingItem
import com.example.data.ShoppingRepository
import com.example.data.PantryItem
import com.example.data.PantryRepository
import com.example.data.RecipeReview
import com.example.data.RecipeReviewRepository
import com.example.data.Substitution
import com.example.data.SubstitutionData
import com.example.network.Content
import com.example.network.FridgeAnalysisResult
import com.example.network.GenerateContentRequest
import com.example.network.GenerationConfig
import com.example.network.InlineData
import com.example.network.Part
import com.example.network.Recipe
import com.example.network.RetrofitClient
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private data class RecipeScore(
    val recipe: Recipe,
    val avgRating: Double,
    val reviewsCount: Int,
    val matchScore: Int
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val shoppingDao = AppDatabase.getDatabase(application).shoppingDao()
    private val shoppingRepository = ShoppingRepository(shoppingDao)

    private val pantryDao = AppDatabase.getDatabase(application).pantryDao()
    private val pantryRepository = PantryRepository(pantryDao)

    private val recipeReviewDao = AppDatabase.getDatabase(application).recipeReviewDao()
    private val recipeReviewRepository = RecipeReviewRepository(recipeReviewDao)

    // Shopping List Flow
    val shoppingList: StateFlow<List<ShoppingItem>> = shoppingRepository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Pantry List Flow
    val pantryList: StateFlow<List<PantryItem>> = pantryRepository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Recipe Reviews Flow
    val recipeReviews: StateFlow<List<RecipeReview>> = recipeReviewRepository.allReviews
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // User-customizable expiration timeframe (default 3 days)
    private val _expirationTimeframeDays = MutableStateFlow(3)
    val expirationTimeframeDays: StateFlow<Int> = _expirationTimeframeDays.asStateFlow()

    // Active sorting mode: "Match" or "Rating"
    private val _recipeSortMode = MutableStateFlow("Match") // "Match" or "Rating"
    val recipeSortMode: StateFlow<String> = _recipeSortMode.asStateFlow()

    // Applied substitutions for currently selected recipe: Map of (originalIngredientName -> Selected Substitution)
    private val _activeSubstitutions = MutableStateFlow<Map<String, Substitution>>(emptyMap())
    val activeSubstitutions: StateFlow<Map<String, Substitution>> = _activeSubstitutions.asStateFlow()

    // Selected photo bitmap
    private val _selectedImage = MutableStateFlow<Bitmap?>(null)
    val selectedImage: StateFlow<Bitmap?> = _selectedImage.asStateFlow()

    // Ingredients identified by AI
    private val _identifiedIngredients = MutableStateFlow<List<String>>(emptyList())
    val identifiedIngredients: StateFlow<List<String>> = _identifiedIngredients.asStateFlow()

    // Suggested recipes returned by AI (raw list)
    private val _rawSuggestedRecipes = MutableStateFlow<List<Recipe>>(emptyList())

    // Enriched & Sorted suggested recipes based on pantry items, expiring items, and sorting mode
    val suggestedRecipes: StateFlow<List<Recipe>> = combine(
        _rawSuggestedRecipes,
        pantryList,
        recipeReviews,
        _expirationTimeframeDays,
        _recipeSortMode
    ) { rawRecipes, pantry, reviews, timeframeDays, sortMode ->
        val now = System.currentTimeMillis()
        val thresholdMs = now + timeframeDays * 24L * 60 * 60 * 1000

        // Expiring items set
        val expiringIngredients = pantry.filter { item ->
            item.expirationDate != null && item.expirationDate in now..thresholdMs
        }.map { it.name.lowercase() }.toSet()

        // Map recipes to their scores/ratings
        val scoredRecipes = rawRecipes.map { recipe ->
            // Average rating
            val recipeReviewsList = reviews.filter { it.recipeName.equals(recipe.name, ignoreCase = true) }
            val avgRating = if (recipeReviewsList.isNotEmpty()) {
                recipeReviewsList.map { it.rating }.average()
            } else {
                0.0
            }

            // Count pantry matches (positive quantity)
            val pantryMatchesCount = recipe.allIngredients.count { ing ->
                pantry.any { pItem -> pItem.quantity > 0 && (ing.contains(pItem.name, ignoreCase = true) || pItem.name.contains(ing, ignoreCase = true)) }
            }

            // Count expiring matches
            val expiringMatchesCount = recipe.allIngredients.count { ing ->
                expiringIngredients.any { expIng -> ing.contains(expIng, ignoreCase = true) }
            }

            // Scoring logic
            val matchScore = pantryMatchesCount * 10 + expiringMatchesCount * 100

            RecipeScore(
                recipe = recipe,
                avgRating = avgRating,
                reviewsCount = recipeReviewsList.size,
                matchScore = matchScore
            )
        }

        // Sort based on sort mode
        val sortedScored = if (sortMode == "Rating") {
            scoredRecipes.sortedWith(
                compareByDescending<RecipeScore> { it.avgRating }
                    .thenByDescending { it.matchScore }
            )
        } else {
            // Sort by match score (including expiring ingredients)
            scoredRecipes.sortedWith(
                compareByDescending<RecipeScore> { it.matchScore }
                    .thenByDescending { it.avgRating }
            )
        }

        sortedScored.map { it.recipe }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Active screen state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Error messages
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Selected dietary filters
    private val _activeFilters = MutableStateFlow<Set<String>>(emptySet())
    val activeFilters: StateFlow<Set<String>> = _activeFilters.asStateFlow()

    // Selected recipe for step-by-step
    private val _selectedRecipe = MutableStateFlow<Recipe?>(null)
    val selectedRecipe: StateFlow<Recipe?> = _selectedRecipe.asStateFlow()

    // Step-by-step active step index
    private val _currentStepIndex = MutableStateFlow(0)
    val currentStepIndex: StateFlow<Int> = _currentStepIndex.asStateFlow()

    // Selected preset name
    private val _selectedPresetName = MutableStateFlow<String?>(null)
    val selectedPresetName: StateFlow<String?> = _selectedPresetName.asStateFlow()

    // Is API Key Warning Active (If apiKey is placeholder or empty)
    val isDemoMode: Boolean = BuildConfig.GEMINI_API_KEY.isEmpty() || 
            BuildConfig.GEMINI_API_KEY == "MY_GEMINI_API_KEY" || 
            BuildConfig.GEMINI_API_KEY.contains("placeholder", ignoreCase = true)

    init {
        // Load default mock data for standard initial presentation
        loadPresetLocalMock("Vegetarian Harvest")
    }

    fun setExpirationTimeframe(days: Int) {
        _expirationTimeframeDays.value = days
    }

    fun setRecipeSortMode(mode: String) {
        _recipeSortMode.value = mode
    }

    // Insert/update pantry item
    fun savePantryItem(item: PantryItem) {
        viewModelScope.launch(Dispatchers.IO) {
            pantryRepository.insert(item)
        }
    }

    // Delete pantry item
    fun deletePantryItem(item: PantryItem) {
        viewModelScope.launch(Dispatchers.IO) {
            pantryRepository.deleteById(item.id)
        }
    }

    // Clear all pantry items
    fun clearPantry() {
        viewModelScope.launch(Dispatchers.IO) {
            pantryRepository.clearAll()
        }
    }

    // Add recipe review
    fun addRecipeReview(recipeName: String, rating: Int, reviewText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            recipeReviewRepository.insertReview(
                RecipeReview(
                    recipeName = recipeName,
                    rating = rating,
                    reviewText = reviewText
                )
            )
        }
    }

    fun getAverageRating(recipeName: String): Double {
        val list = recipeReviews.value.filter { it.recipeName.equals(recipeName, ignoreCase = true) }
        return if (list.isNotEmpty()) list.map { it.rating }.average() else 0.0
    }

    fun getReviewsCount(recipeName: String): Int {
        return recipeReviews.value.count { it.recipeName.equals(recipeName, ignoreCase = true) }
    }

    fun getReviewsForRecipeList(recipeName: String): List<RecipeReview> {
        return recipeReviews.value.filter { it.recipeName.equals(recipeName, ignoreCase = true) }
    }

    // Manage substitutions
    fun applySubstitution(original: String, substitution: Substitution) {
        val current = _activeSubstitutions.value.toMutableMap()
        current[original] = substitution
        _activeSubstitutions.value = current
    }

    fun removeSubstitution(original: String) {
        val current = _activeSubstitutions.value.toMutableMap()
        current.remove(original)
        _activeSubstitutions.value = current
    }

    fun clearSubstitutions() {
        _activeSubstitutions.value = emptyMap()
    }

    // Deduct pantry items when a recipe is finished cooking
    fun deductRecipePantryItems(recipe: Recipe) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val currentPantry = pantryRepository.allItems.first()
                recipe.allIngredients.forEach { ingredientName ->
                    val matchedItem = currentPantry.find { pantryItem ->
                        ingredientName.contains(pantryItem.name, ignoreCase = true) ||
                        pantryItem.name.contains(ingredientName, ignoreCase = true)
                    }
                    if (matchedItem != null) {
                        if (matchedItem.quantity > 1) {
                            pantryRepository.insert(matchedItem.copy(quantity = matchedItem.quantity - 1))
                        } else {
                            pantryRepository.deleteById(matchedItem.id)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error deducting pantry items", e)
            }
        }
    }

    fun selectPreset(presetName: String, image: Bitmap) {
        _selectedImage.value = image
        _selectedPresetName.value = presetName
        analyzeCurrentPhoto()
    }

    fun setImage(bitmap: Bitmap) {
        _selectedImage.value = bitmap
        _selectedPresetName.value = null
        analyzeCurrentPhoto()
    }

    fun toggleFilter(filter: String) {
        val current = _activeFilters.value.toMutableSet()
        if (current.contains(filter)) {
            current.remove(filter)
        } else {
            current.add(filter)
        }
        _activeFilters.value = current
    }

    fun selectRecipe(recipe: Recipe?) {
        _selectedRecipe.value = recipe
        _currentStepIndex.value = 0
    }

    fun nextStep() {
        _selectedRecipe.value?.let { recipe ->
            if (_currentStepIndex.value < recipe.steps.size - 1) {
                _currentStepIndex.value += 1
            }
        }
    }

    fun previousStep() {
        if (_currentStepIndex.value > 0) {
            _currentStepIndex.value -= 1
        }
    }

    // Add missing ingredient to persistent shopping list
    fun addToShoppingList(ingredient: String, recipeName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            shoppingRepository.insert(
                ShoppingItem(
                    name = ingredient,
                    recipeName = recipeName
                )
            )
        }
    }

    // Toggle shopping item check state
    fun toggleShoppingItem(item: ShoppingItem) {
        viewModelScope.launch(Dispatchers.IO) {
            shoppingRepository.update(item.copy(isChecked = !item.isChecked))
        }
    }

    // Delete item from shopping list
    fun deleteShoppingItem(item: ShoppingItem) {
        viewModelScope.launch(Dispatchers.IO) {
            shoppingRepository.deleteById(item.id)
        }
    }

    // Clear all shopping list items
    fun clearShoppingList() {
        viewModelScope.launch(Dispatchers.IO) {
            shoppingRepository.clearAll()
        }
    }

    // Add manual item to shopping list
    fun addManualShoppingItem(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            shoppingRepository.insert(
                ShoppingItem(
                    name = name,
                    recipeName = "Manual Addition"
                )
            )
        }
    }

    fun analyzeCurrentPhoto() {
        val bitmap = _selectedImage.value
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                if (isDemoMode) {
                    // Fallback to local high-fidelity generator when API Key is missing or placeholder
                    withContext(Dispatchers.Default) {
                        Thread.sleep(1500) // Simulate network delay
                    }
                    val preset = _selectedPresetName.value ?: "Vegetarian Harvest"
                    loadPresetLocalMock(preset)
                } else {
                    // Call the real Gemini API with image and prompt
                    val prompt = """
                        Analyze this fridge image. 
                        1. Identify the prominent visible ingredients.
                        2. Generate 3 creative and distinct recipes that can be made primarily with these ingredients (along with common pantry staples).
                        3. For each recipe, provide:
                           - name: String
                           - difficulty: "Easy", "Medium", or "Hard"
                           - prepTime: String (e.g. "20 mins")
                           - calories: Int
                           - allIngredients: List of all ingredients needed for this recipe.
                           - missingIngredients: List of ingredients from 'allIngredients' that are NOT visible or likely not in the fridge.
                           - dietaryTags: List of applicable dietary tags like "Vegetarian", "Keto", "Gluten-Free", "Vegan", "Dairy-Free".
                           - steps: List of step-by-step cooking instructions (clean, concise text).
                        
                        Respond STRICTLY with a valid JSON matching this schema:
                        {
                          "ingredients": ["identified_ingredient_1", "identified_ingredient_2"],
                          "recipes": [
                            {
                              "name": "Recipe Name",
                              "difficulty": "Easy",
                              "prepTime": "15 mins",
                              "calories": 300,
                              "allIngredients": ["ingredient_1", "ingredient_2"],
                              "missingIngredients": ["ingredient_2"],
                              "dietaryTags": ["Vegetarian"],
                              "steps": ["Step 1...", "Step 2..."]
                            }
                          ]
                        }
                    """.trimIndent()

                    val base64Image = bitmap?.let { compressAndBase64(it) }
                    
                    val request = if (base64Image != null) {
                        GenerateContentRequest(
                            contents = listOf(
                                Content(
                                    parts = listOf(
                                        Part(text = prompt),
                                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                                    )
                                )
                            ),
                            generationConfig = GenerationConfig(
                                responseMimeType = "application/json",
                                temperature = 0.4f
                            )
                        )
                    } else {
                        // Text-only fallback request if no image was provided
                        GenerateContentRequest(
                            contents = listOf(
                                Content(
                                    parts = listOf(Part(text = "Analyze a generic healthy kitchen fridge. $prompt"))
                                )
                            ),
                            generationConfig = GenerationConfig(
                                responseMimeType = "application/json",
                                temperature = 0.4f
                            )
                        )
                    }

                    val response = withContext(Dispatchers.IO) {
                        RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, request)
                    }

                    val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (responseText != null) {
                        val adapter = RetrofitClient.moshi.adapter(FridgeAnalysisResult::class.java)
                        val result = withContext(Dispatchers.Default) {
                            adapter.fromJson(responseText)
                        }
                        if (result != null) {
                            _identifiedIngredients.value = result.ingredients
                            _rawSuggestedRecipes.value = result.recipes
                        } else {
                            throw Exception("Failed to parse recipe response.")
                        }
                    } else {
                        throw Exception("Received empty response from culinary assistant.")
                    }
                }
            } catch (e: Exception) {
                Log.e("SmartFridge", "Analysis failed", e)
                _errorMessage.value = "AI Analysis failed: ${e.localizedMessage ?: e.message}. Using backup local presets."
                // Safe fallback to local presets so the app remains fully interactive
                val preset = _selectedPresetName.value ?: "Vegetarian Harvest"
                loadPresetLocalMock(preset)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun compressAndBase64(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val outputStream = ByteArrayOutputStream()
        // Resize bitmap to max 800x800 for efficient networking and tokens
        val scale = Math.min(800f / bitmap.width, 800f / bitmap.height)
        val finalBitmap = if (scale < 1.0f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else {
            bitmap
        }
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        android.util.Base64.encodeToString(outputStream.toByteArray(), android.util.Base64.NO_WRAP)
    }

    // Loads high-quality hand-crafted mock data matching the selected preset
    private fun loadPresetLocalMock(presetName: String) {
        when (presetName) {
            "Vegetarian Harvest" -> {
                _identifiedIngredients.value = listOf("Avocado", "Spinach", "Tomatoes", "Bell Peppers", "Greek Yogurt", "Tofu", "Lemon")
                _rawSuggestedRecipes.value = listOf(
                    Recipe(
                        name = "Creamy Spinach Avocado Pasta",
                        difficulty = "Easy",
                        prepTime = "15 mins",
                        calories = 420,
                        allIngredients = listOf("Pasta", "Avocado", "Spinach", "Lemon Juice", "Garlic", "Cherry Tomatoes", "Olive Oil"),
                        missingIngredients = listOf("Pasta", "Garlic"),
                        dietaryTags = listOf("Vegetarian", "Vegan"),
                        steps = listOf(
                            "Boil your pasta in salted water according to package instructions.",
                            "Blend the ripe avocado, spinach, fresh lemon juice, garlic, and a splash of olive oil into a smooth, creamy green sauce.",
                            "Drain the pasta, reserving a small cup of pasta water.",
                            "Toss the hot pasta with the green spinach-avocado sauce. Add halved cherry tomatoes and thin with pasta water if too thick."
                        )
                    ),
                    Recipe(
                        name = "Crispy Garlic Tofu Stir-Fry",
                        difficulty = "Medium",
                        prepTime = "20 mins",
                        calories = 310,
                        allIngredients = listOf("Tofu", "Bell Peppers", "Soy Sauce", "Garlic", "Ginger", "Sesame Oil", "Spinach"),
                        missingIngredients = listOf("Soy Sauce", "Ginger", "Sesame Oil"),
                        dietaryTags = listOf("Vegetarian", "Vegan", "Gluten-Free", "Keto"),
                        steps = listOf(
                            "Press the tofu to extract excess moisture, then cut into bite-sized cubes.",
                            "Pan-fry the tofu cubes in a pan with a splash of sesame oil until all sides are golden brown and crispy.",
                            "Add sliced bell peppers, minced garlic, and grated ginger to the pan, stir-frying for 3-4 minutes.",
                            "Toss in spinach leaves and soy sauce. Cook until spinach is wilted and sauce coats the tofu perfectly."
                        )
                    ),
                    Recipe(
                        name = "Lemon Herb Salad with Yogurt Drizzle",
                        difficulty = "Easy",
                        prepTime = "10 mins",
                        calories = 190,
                        allIngredients = listOf("Spinach", "Tomatoes", "Bell Peppers", "Greek Yogurt", "Lemon Juice", "Dill", "Salt & Pepper"),
                        missingIngredients = listOf("Dill"),
                        dietaryTags = listOf("Vegetarian", "Gluten-Free", "Keto"),
                        steps = listOf(
                            "Chop tomatoes and bell peppers into bite-sized chunks.",
                            "Assemble a base of fresh baby spinach in a large serving bowl and top with the chopped veggies.",
                            "Prepare the dressing by whisking Greek yogurt, lemon juice, chopped dill, salt, and pepper in a small bowl.",
                            "Drizzle the creamy yogurt dressing over the salad and toss gently to serve."
                        )
                    )
                )
            }
            "Keto Delight" -> {
                _identifiedIngredients.value = listOf("Eggs", "Bacon", "Butter", "Cheddar Cheese", "Avocado", "Heavy Cream", "Mushrooms")
                _rawSuggestedRecipes.value = listOf(
                    Recipe(
                        name = "Fluffy Bacon Cheddar Omelette",
                        difficulty = "Easy",
                        prepTime = "12 mins",
                        calories = 490,
                        allIngredients = listOf("Eggs", "Bacon", "Cheddar Cheese", "Butter", "Salt & Pepper", "Spinach"),
                        missingIngredients = listOf("Spinach"),
                        dietaryTags = listOf("Keto", "Gluten-Free"),
                        steps = listOf(
                            "Cook bacon in a skillet until perfectly crispy, then crumble it into small pieces.",
                            "Whisk eggs with a pinch of salt, pepper, and a splash of heavy cream in a bowl.",
                            "Melt a generous pat of butter in a non-stick pan over medium heat, then pour in the egg mixture.",
                            "Once the edges set, sprinkle crumbled bacon and shredded cheddar cheese on one half. Fold over, melt the cheese, and serve hot."
                        )
                    ),
                    Recipe(
                        name = "Garlic Butter Mushroom Sauté",
                        difficulty = "Easy",
                        prepTime = "10 mins",
                        calories = 280,
                        allIngredients = listOf("Mushrooms", "Butter", "Garlic", "Parsley", "Heavy Cream"),
                        missingIngredients = listOf("Garlic", "Parsley"),
                        dietaryTags = listOf("Vegetarian", "Keto", "Gluten-Free"),
                        steps = listOf(
                            "Wipe mushrooms clean with a damp paper towel, then slice them evenly.",
                            "Melt butter in a heavy skillet over medium-high heat.",
                            "Sauté mushrooms until golden brown, allowing their natural moisture to evaporate.",
                            "Add minced garlic and stir for 1 minute until fragrant. Stir in a splash of heavy cream and garnish with chopped parsley."
                        )
                    ),
                    Recipe(
                        name = "Baked Egg-in-Avocado Boat",
                        difficulty = "Medium",
                        prepTime = "18 mins",
                        calories = 360,
                        allIngredients = listOf("Avocado", "Eggs", "Cheddar Cheese", "Bacon Bits", "Chives"),
                        missingIngredients = listOf("Chives"),
                        dietaryTags = listOf("Keto", "Gluten-Free"),
                        steps = listOf(
                            "Preheat your oven to 400°F (200°C).",
                            "Slice the avocado in half, remove the pit, and scoop out a little extra flesh to make room for the egg.",
                            "Place avocado halves in a baking dish. Crack an egg into each hollow boat.",
                            "Bake for 12-15 minutes until egg whites are set. Top with shredded cheddar cheese, crispy bacon bits, and chopped chives."
                        )
                    )
                )
            }
            "High Protein Gym" -> {
                _identifiedIngredients.value = listOf("Chicken Breast", "Egg Whites", "Broccoli", "Sweet Potatoes", "Peanut Butter", "Almond Milk")
                _rawSuggestedRecipes.value = listOf(
                    Recipe(
                        name = "Sesame Chicken & Broccoli Bowls",
                        difficulty = "Medium",
                        prepTime = "20 mins",
                        calories = 380,
                        allIngredients = listOf("Chicken Breast", "Broccoli", "Soy Sauce", "Sesame Seeds", "Honey", "Rice"),
                        missingIngredients = listOf("Soy Sauce", "Sesame Seeds", "Honey", "Rice"),
                        dietaryTags = listOf("Dairy-Free"),
                        steps = listOf(
                            "Cut chicken breast into small, uniform cubes.",
                            "Sauté chicken in a pan until cooked through and lightly browned.",
                            "Steam broccoli florets in a separate pot or microwave with a splash of water until bright green.",
                            "Whisk soy sauce and honey in a small bowl. Pour over chicken and broccoli in the pan, cooking until the sauce glazes the dish. Serve over rice."
                        )
                    ),
                    Recipe(
                        name = "Sweet Potato Chicken Hash",
                        difficulty = "Medium",
                        prepTime = "25 mins",
                        calories = 450,
                        allIngredients = listOf("Sweet Potatoes", "Chicken Breast", "Eggs", "Olive Oil", "Paprika", "Onions"),
                        missingIngredients = listOf("Onions", "Paprika"),
                        dietaryTags = listOf("Gluten-Free", "Dairy-Free"),
                        steps = listOf(
                            "Peel and dice sweet potatoes into tiny cubes so they cook quickly and evenly.",
                            "Heat olive oil in a skillet and cook sweet potato cubes with a pinch of paprika and salt until tender and crisp.",
                            "Stir in pre-cooked shredded chicken breast and chopped onions, sautéing for 5 minutes.",
                            "Make hollows in the hash, crack eggs directly into them, cover the skillet, and cook until egg whites are fully set."
                        )
                    ),
                    Recipe(
                        name = "High-Protein Peanut Butter Oats",
                        difficulty = "Easy",
                        prepTime = "8 mins",
                        calories = 340,
                        allIngredients = listOf("Oats", "Almond Milk", "Peanut Butter", "Banana", "Egg Whites", "Cinnamon"),
                        missingIngredients = listOf("Oats", "Banana", "Cinnamon"),
                        dietaryTags = listOf("Vegetarian", "Dairy-Free"),
                        steps = listOf(
                            "Combine rolled oats and almond milk in a small saucepan and heat over medium heat.",
                            "As the oats thicken, slowly whisk in egg whites continuously to add high protein without lumps.",
                            "Stir in a generous spoonful of creamy peanut butter and a dash of ground cinnamon.",
                            "Top with sliced banana and serve warm."
                        )
                    )
                )
            }
            "Sweet & Berry Basics" -> {
                _identifiedIngredients.value = listOf("Strawberries", "Blueberries", "Bananas", "Rolled Oats", "Maple Syrup", "Milk", "Chia Seeds")
                _rawSuggestedRecipes.value = listOf(
                    Recipe(
                        name = "Classic Maple Berry Oatmeal",
                        difficulty = "Easy",
                        prepTime = "10 mins",
                        calories = 290,
                        allIngredients = listOf("Rolled Oats", "Milk", "Strawberries", "Blueberries", "Maple Syrup", "Walnuts"),
                        missingIngredients = listOf("Walnuts"),
                        dietaryTags = listOf("Vegetarian"),
                        steps = listOf(
                            "Bring milk and oats to a gentle simmer in a saucepan over medium heat.",
                            "Stir frequently until oatmeal reaches a creamy, thick consistency.",
                            "Pour oatmeal into a serving bowl, then top with fresh sliced strawberries and plump blueberries.",
                            "Drizzle with sweet maple syrup and sprinkle with toasted walnuts for crunch."
                        )
                    ),
                    Recipe(
                        name = "Strawberry Banana Smoothie",
                        difficulty = "Easy",
                        prepTime = "5 mins",
                        calories = 220,
                        allIngredients = listOf("Bananas", "Strawberries", "Milk", "Greek Yogurt", "Honey"),
                        missingIngredients = listOf("Greek Yogurt", "Honey"),
                        dietaryTags = listOf("Vegetarian", "Gluten-Free"),
                        steps = listOf(
                            "Peel the banana and slice into chunks.",
                            "Add banana chunks, fresh strawberries, milk, Greek yogurt, and a drizzle of honey to a blender.",
                            "Blend on high speed until completely smooth and creamy.",
                            "Pour into a tall glass and garnish with a strawberry slice."
                        )
                    ),
                    Recipe(
                        name = "Chia Berry Power Pudding",
                        difficulty = "Easy",
                        prepTime = "12 mins",
                        calories = 210,
                        allIngredients = listOf("Chia Seeds", "Milk", "Maple Syrup", "Blueberries", "Vanilla Extract"),
                        missingIngredients = listOf("Vanilla Extract"),
                        dietaryTags = listOf("Vegetarian", "Gluten-Free", "Keto"),
                        steps = listOf(
                            "In a mason jar, vigorously whisk chia seeds, milk, maple syrup, and a drop of vanilla extract.",
                            "Let sit for 5 minutes, then stir again to prevent clumping.",
                            "Place in the fridge to set for at least 2 hours (or overnight) until a pudding-like texture forms.",
                            "Stir in fresh blueberries and serve cold."
                        )
                    )
                )
            }
        }
    }
}
