package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.network.Recipe
import com.example.ui.screens.RecipeCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val mockRecipe = Recipe(
        name = "Creamy Spinach Avocado Pasta",
        difficulty = "Easy",
        prepTime = "15 mins",
        calories = 420,
        allIngredients = listOf("Pasta", "Avocado", "Spinach", "Lemon", "Garlic"),
        missingIngredients = listOf("Pasta"),
        dietaryTags = listOf("Vegetarian"),
        steps = listOf("Boil pasta", "Blend sauce")
    )

    composeTestRule.setContent { 
      MyApplicationTheme { 
        RecipeCard(recipe = mockRecipe, onClick = {}) 
      } 
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
