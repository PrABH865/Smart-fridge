package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.MainViewModel
import com.example.ui.screens.FridgeRecipesScreen
import com.example.ui.screens.ShoppingListScreen
import com.example.ui.screens.StepByStepScreen
import com.example.ui.screens.PantryScreen
import androidx.compose.ui.graphics.Color
import com.example.ui.components.FrostedGlassBackground
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppLayout(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainAppLayout(viewModel: MainViewModel) {
    var currentTab by remember { mutableStateOf("scanner") }
    val selectedRecipe by viewModel.selectedRecipe.collectAsState()

    // Determine if we should show the bottom bar (hide it when in active cooking step-by-step mode for maximum immersion)
    val showBottomBar = selectedRecipe == null || currentTab != "scanner"

    FrostedGlassBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent, // Let frosted glass mesh gradient bleed through
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = Color(0xB3FFFFFF), // Transparent white (glass)
                        modifier = Modifier
                            .navigationBarsPadding()
                            .testTag("app_bottom_bar")
                    ) {
                        NavigationBarItem(
                            selected = currentTab == "scanner",
                            onClick = { currentTab = "scanner" },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == "scanner") Icons.Filled.Kitchen else Icons.Outlined.Kitchen,
                                    contentDescription = "Kitchen Scanner",
                                    tint = if (currentTab == "scanner") MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                )
                            },
                            label = { 
                                Text(
                                    "Fridge", 
                                    fontWeight = if (currentTab == "scanner") FontWeight.Bold else FontWeight.Normal,
                                    color = if (currentTab == "scanner") MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                ) 
                            },
                            modifier = Modifier.testTag("tab_scanner")
                        )

                        NavigationBarItem(
                            selected = currentTab == "pantry",
                            onClick = { currentTab = "pantry" },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == "pantry") Icons.Filled.Inventory else Icons.Outlined.Inventory,
                                    contentDescription = "Pantry Inventory",
                                    tint = if (currentTab == "pantry") MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                )
                            },
                            label = { 
                                Text(
                                    "Pantry", 
                                    fontWeight = if (currentTab == "pantry") FontWeight.Bold else FontWeight.Normal,
                                    color = if (currentTab == "pantry") MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                ) 
                            },
                            modifier = Modifier.testTag("tab_pantry")
                        )

                        NavigationBarItem(
                            selected = currentTab == "shopping_list",
                            onClick = { currentTab = "shopping_list" },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == "shopping_list") Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                                    contentDescription = "Shopping List",
                                    tint = if (currentTab == "shopping_list") MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                )
                            },
                            label = { 
                                Text(
                                    "Cart", 
                                    fontWeight = if (currentTab == "shopping_list") FontWeight.Bold else FontWeight.Normal,
                                    color = if (currentTab == "shopping_list") MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                ) 
                            },
                            modifier = Modifier.testTag("tab_shopping_list")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
            when (currentTab) {
                "scanner" -> {
                    if (selectedRecipe == null) {
                        FridgeRecipesScreen(
                            viewModel = viewModel,
                            onRecipeSelected = { recipe ->
                                viewModel.selectRecipe(recipe)
                            }
                        )
                    } else {
                        StepByStepScreen(
                            viewModel = viewModel,
                            onBack = {
                                viewModel.selectRecipe(null)
                            }
                        )
                    }
                }
                "pantry" -> {
                    PantryScreen(viewModel = viewModel)
                }
                "shopping_list" -> {
                    ShoppingListScreen(viewModel = viewModel)
                }
            }
          }
        }
    }
}
