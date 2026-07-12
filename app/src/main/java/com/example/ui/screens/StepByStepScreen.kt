package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.with
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Substitution
import com.example.data.SubstitutionData
import com.example.ui.MainViewModel
import com.example.ui.components.TtsHelper
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.GlassBorder

@OptIn(ExperimentalAnimationApi::class, ExperimentalLayoutApi::class)
@Composable
fun StepByStepScreen(viewModel: MainViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val recipe by viewModel.selectedRecipe.collectAsState()
    val currentStep by viewModel.currentStepIndex.collectAsState()
    val shoppingItems by viewModel.shoppingList.collectAsState()
    val activeSubs by viewModel.activeSubstitutions.collectAsState()

    // Initialize and dispose TTS helper safely
    val ttsHelper = remember { TtsHelper(context) }
    DisposableEffect(Unit) {
        onDispose {
            ttsHelper.shutdown()
        }
    }

    val currentRecipe = recipe ?: return

    var showStepsMode by remember { mutableStateOf(false) }

    // Dialog State for custom substitutions
    var selectedIngredientForSub by remember { mutableStateOf<String?>(null) }
    var availableSubsForSelected by remember { mutableStateOf<List<Substitution>>(emptyList()) }

    // Dialog State for Ratings & Reviews
    var showReviewForm by remember { mutableStateOf(false) }
    var userRatingChoice by remember { mutableStateOf(5) }
    var userReviewText by remember { mutableStateOf("") }

    // Dynamic calories calculator based on active substitutions
    val calorieModification = activeSubs.values.sumOf { it.calorieModifier }
    val dynamicCalories = currentRecipe.calories + calorieModification

    // Helper method to dynamically substitute ingredient names in cooking steps case-insensitively
    fun getAdjustedStepText(originalStep: String): String {
        var adjusted = originalStep
        activeSubs.forEach { (originalIng, sub) ->
            adjusted = adjusted.replace(originalIng, sub.replacement, ignoreCase = true)
            // also replace plural forms
            if (originalIng.endsWith("s", ignoreCase = true)) {
                adjusted = adjusted.replace(originalIng.dropLast(1), sub.replacement, ignoreCase = true)
            } else {
                adjusted = adjusted.replace(originalIng + "s", sub.replacement, ignoreCase = true)
            }
        }
        return adjusted
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Custom Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    viewModel.clearSubstitutions()
                    onBack()
                },
                modifier = Modifier.testTag("recipe_detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back to recipes",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = currentRecipe.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
        }

        if (!showStepsMode) {
            // RECIPE OVERVIEW MODE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Feature tags card (Premium Glass)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x66FFFFFF)),
                    shape = RoundedCornerShape(32.dp),
                    border = BorderStroke(1.5.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Difficulty
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Star, contentDescription = "Difficulty", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(currentRecipe.difficulty, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Difficulty", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                        // Prep Time
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Schedule, contentDescription = "Prep Time", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(currentRecipe.prepTime, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Prep Time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                        // Calories (DYNAMICS CALORIES SATISFIES NUTRITIONAL ADJUSTMENT)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = "Calories", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$dynamicCalories kcal", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = if (calorieModification != 0) MaterialTheme.colorScheme.primary else CharcoalText)
                            Text("Calories", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Dietary tags list
                if (currentRecipe.dietaryTags.isNotEmpty()) {
                    Text("Dietary Suitability", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        currentRecipe.dietaryTags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Custom Substitution Notice Banner
                if (activeSubs.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Tune, contentDescription = "Customized", tint = MaterialTheme.colorScheme.primary)
                                Text("Recipe Customized!", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Dynamic calories: $dynamicCalories kcal (modification: ${if (calorieModification >= 0) "+$calorieModification" else calorieModification} kcal). Cooking instructions have been dynamically adapted.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Ingredients block with interactive substitutions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ingredients List", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (activeSubs.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearSubstitutions() }) {
                            Text("Reset Customizations", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                Text(
                    "Tap ingredients with ⚙️ icon to customize substitutions & update calories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                currentRecipe.allIngredients.forEach { ingredient ->
                    val isMissing = currentRecipe.missingIngredients.any { it.equals(ingredient, ignoreCase = true) }
                    val isAlreadyInCart = shoppingItems.any { it.name.equals(ingredient, ignoreCase = true) && !it.isChecked }

                    // Check if there is an active substitute applied
                    val appliedSub = activeSubs.entries.find { it.key.equals(ingredient, ignoreCase = true) }?.value
                    val possibleSubs = SubstitutionData.getSubstitutionsFor(ingredient)

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (appliedSub != null)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else if (isMissing)
                                Color(0x4DFFCDD2) // Soft glass translucent red
                            else
                                Color(0x73FFFFFF) // Soft glass translucent white
                        ),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            width = if (appliedSub != null) 1.5.dp else 1.dp,
                            color = if (appliedSub != null) MaterialTheme.colorScheme.primary else GlassBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(enabled = possibleSubs.isNotEmpty()) {
                                selectedIngredientForSub = ingredient
                                availableSubsForSelected = possibleSubs
                            }
                            .testTag("recipe_ingredient_$ingredient")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (appliedSub != null)
                                            Icons.Default.CheckCircle
                                        else if (isMissing)
                                            Icons.Default.Schedule
                                        else
                                            Icons.Default.CheckCircle,
                                        contentDescription = "Status",
                                        tint = if (appliedSub != null)
                                            MaterialTheme.colorScheme.primary
                                        else if (isMissing)
                                            MaterialTheme.colorScheme.error
                                        else
                                            MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = appliedSub?.replacement ?: ingredient,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMissing && appliedSub == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (possibleSubs.isNotEmpty() && appliedSub == null) {
                                        Text("⚙️", fontSize = 12.sp) // small gear indicates customization available
                                    }
                                }

                                if (appliedSub != null) {
                                    Text(
                                        text = "Substituted for $ingredient (${appliedSub.calorieModifier} kcal)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (appliedSub != null) {
                                IconButton(onClick = { viewModel.removeSubstitution(ingredient) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove substitute", tint = MaterialTheme.colorScheme.error)
                                }
                            } else if (isMissing) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isAlreadyInCart) {
                                        Icon(
                                            imageVector = Icons.Default.PlaylistAddCheck,
                                            contentDescription = "In Cart",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "In Cart",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        IconButton(
                                            onClick = { viewModel.addToShoppingList(ingredient, currentRecipe.name) },
                                            modifier = Modifier.testTag("add_missing_button_$ingredient")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlaylistAdd,
                                                contentDescription = "Add to Shopping List",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    "In Fridge",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Launch Cooking button
                Button(
                    onClick = { showStepsMode = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("launch_cooking_button")
                ) {
                    Text(
                        "Start Cooking Guide",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        } else {
            // STEP-BY-STEP COOKING GUIDE MODE
            val stepTextRaw = currentRecipe.steps.getOrNull(currentStep) ?: "Congratulations, you are finished!"
            val isLastStep = currentStep >= currentRecipe.steps.size - 1

            // Dynamic Step adjustments applied case-insensitively
            val stepText = getAdjustedStepText(stepTextRaw)

            // See if any active substitutions match this step to provide inline hints
            val activeHintsForStep = activeSubs.values.filter { sub ->
                stepText.contains(sub.replacement, ignoreCase = true) ||
                stepTextRaw.contains(sub.originalIngredient, ignoreCase = true)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header & Step Indicator
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Hands-Free Guided Cooking",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Step ${currentStep + 1} of ${currentRecipe.steps.size}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )

                    // Progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        val progressFraction = (currentStep + 1).toFloat() / currentRecipe.steps.size
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }

                // Audio / Voice Assist Panel (Premium Glass)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x66FFFFFF)),
                    shape = RoundedCornerShape(32.dp),
                    border = BorderStroke(1.5.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconButton(
                            onClick = { ttsHelper.speak(stepText) },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("speak_step_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Read Aloud",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap to read aloud (hands-free assist)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Gigantic step description container (Premium Glass)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x8CFFFFFF)),
                    shape = RoundedCornerShape(32.dp),
                    border = BorderStroke(1.5.dp, GlassBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = stepText,
                            transitionSpec = {
                                slideInHorizontally(initialOffsetX = { x -> if (isLastStep) x else -x }) + fadeIn() with
                                        slideOutHorizontally(targetOffsetX = { x -> if (isLastStep) -x else x }) + fadeOut()
                            }
                        ) { targetText ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = targetText,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        lineHeight = 34.sp,
                                        fontSize = 22.sp
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Custom cooking instructions dynamic warnings for substitutions
                                if (activeHintsForStep.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(18.dp))
                                    activeHintsForStep.forEach { sub ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Info, contentDescription = "Substitution Step Adjustment Note", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                                    Text("Substitution Tip (${sub.replacement}):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(sub.instructionAdjustment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            ttsHelper.stop()
                            viewModel.previousStep()
                        },
                        enabled = currentStep > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("recipe_step_prev_button")
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Button(
                        onClick = {
                            ttsHelper.stop()
                            if (isLastStep) {
                                // Launch Star Rating Form
                                userRatingChoice = 5
                                userReviewText = ""
                                showReviewForm = true
                            } else {
                                viewModel.nextStep()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = if (isLastStep)
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary)
                        else
                            ButtonDefaults.buttonColors(),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("recipe_step_next_button")
                    ) {
                        Text(
                            text = if (isLastStep) "Finish!" else "Next",
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLastStep) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next")
                        }
                    }
                }
            }
        }
    }

    // 1. Substitutions Picker Dialog
    if (selectedIngredientForSub != null) {
        val ingredient = selectedIngredientForSub!!
        AlertDialog(
            onDismissRequest = { selectedIngredientForSub = null },
            title = {
                Text("Customize: $ingredient", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a suitable alternative ingredient. The calorie count and instruction steps will automatically adapt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalText
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    availableSubsForSelected.forEach { substitution ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0x3DFFFFFF)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.applySubstitution(ingredient, substitution)
                                    selectedIngredientForSub = null
                                    Toast.makeText(context, "Substituted ${substitution.replacement}!", Toast.LENGTH_SHORT).show()
                                }
                                .testTag("sub_option_${substitution.replacement}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(substitution.replacement, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    val isCalorieSaving = substitution.calorieModifier <= 0
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isCalorieSaving) Color(0xFFD1FAE5) else Color(0xFFFEF3C7))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (substitution.calorieModifier > 0) "+${substitution.calorieModifier} kcal" else "${substitution.calorieModifier} kcal",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCalorieSaving) Color(0xFF065F46) else Color(0xFF92400E)
                                        )
                                    }
                                }
                                Text(
                                    text = substitution.typicalUse,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalText.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = substitution.instructionAdjustment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalText.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedIngredientForSub = null }) {
                    Text("Close")
                }
            }
        )
    }

    // 2. Interactive Star Rating & Reviews Dialog
    if (showReviewForm) {
        AlertDialog(
            onDismissRequest = { /* Force response to complete cleanly */ },
            title = {
                Text("Rate & Review: ${currentRecipe.name}", fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Congratulations on finishing this delicious meal! How did it turn out?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalText
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Stars Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..5) {
                            Icon(
                                imageVector = if (i <= userRatingChoice) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Star $i",
                                tint = if (i <= userRatingChoice) Color(0xFFF59E0B) else CharcoalText.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable { userRatingChoice = i }
                                    .testTag("rate_star_$i")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val isDarkReview = isSystemInDarkTheme()
                    val inputReviewTextColor = if (isDarkReview) Color.White else Color.Black
                    val inputReviewPlaceholderColor = if (isDarkReview) Color.LightGray else Color.Gray

                    OutlinedTextField(
                        value = userReviewText,
                        onValueChange = { userReviewText = it },
                        label = { Text("Write your review / notes...") },
                        placeholder = { Text("How was the cooking process? Loved the substitutions?", color = inputReviewPlaceholderColor) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = inputReviewTextColor,
                            unfocusedTextColor = inputReviewTextColor,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = if (isDarkReview) Color(0x33000000) else Color.Transparent,
                            unfocusedContainerColor = if (isDarkReview) Color(0x1A000000) else Color.Transparent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("pantry_review_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // 1. Save Review to database
                        viewModel.addRecipeReview(currentRecipe.name, userRatingChoice, userReviewText)
                        // 2. Deduct used pantry stocks automatically
                        viewModel.deductRecipePantryItems(currentRecipe)
                        // 3. Clear active session & substitutions
                        viewModel.clearSubstitutions()
                        viewModel.selectRecipe(null)
                        showReviewForm = false
                        onBack()
                        Toast.makeText(context, "Review saved! Ingredients deducted from pantry stock.", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.testTag("submit_review_button")
                ) {
                    Text("Submit & Deduct Stocks", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        // Deduct stock anyway on skip
                        viewModel.deductRecipePantryItems(currentRecipe)
                        viewModel.clearSubstitutions()
                        viewModel.selectRecipe(null)
                        showReviewForm = false
                        onBack()
                        Toast.makeText(context, "Ingredients deducted from pantry stock.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("skip_review_button")
                ) {
                    Text("Skip")
                }
            }
        )
    }
}
