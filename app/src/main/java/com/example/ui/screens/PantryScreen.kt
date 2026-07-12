package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PantryItem
import com.example.ui.MainViewModel
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.GlassBorder
import java.text.SimpleDateFormat
import java.util.*

fun calculateNutritionalScore(name: String): Int {
    val lower = name.lowercase()
    return when {
        lower.contains("spinach") || lower.contains("kale") || lower.contains("lettuce") || lower.contains("broccoli") -> 98
        lower.contains("blueberry") || lower.contains("blueberries") || lower.contains("strawberry") || lower.contains("berries") || lower.contains("apple") || lower.contains("orange") || lower.contains("fruit") -> 95
        lower.contains("garlic") || lower.contains("ginger") || lower.contains("onion") -> 92
        lower.contains("tofu") || lower.contains("chicken breast") || lower.contains("salmon") || lower.contains("fish") -> 88
        lower.contains("pasta") || lower.contains("rice") || lower.contains("bread") || lower.contains("grain") -> {
            if (lower.contains("whole") || lower.contains("brown")) 80 else 60
        }
        lower.contains("oil") -> {
            if (lower.contains("virgin") || lower.contains("olive")) 75 else 55
        }
        lower.contains("sauce") || lower.contains("soy") -> 48
        lower.contains("butter") || lower.contains("cheese") || lower.contains("cream") -> 35
        lower.contains("sugar") || lower.contains("salt") || lower.contains("candy") -> 15
        else -> {
            val hash = name.hashCode().coerceAtLeast(0)
            30 + (hash % 65)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val pantryItems by viewModel.pantryList.collectAsState()
    val expirationThreshold by viewModel.expirationTimeframeDays.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    // Add form states
    var nameInput by remember { mutableStateOf("") }
    var quantityInput by remember { mutableStateOf("1.0") }
    var unitInput by remember { mutableStateOf("pcs") }
    var barcodeInput by remember { mutableStateOf("") }
    var isStapleInput by remember { mutableStateOf(false) }
    var expirationDaysInput by remember { mutableStateOf("7") } // Days to expire
    var nutritionalScoreInput by remember { mutableStateOf("") }

    val context = LocalContext.current

    val isDark = isSystemInDarkTheme()
    val inputTextColor = if (isDark) Color.White else Color.Black
    val inputPlaceholderColor = if (isDark) Color.LightGray else Color.Gray

    // Helper formatting methods
    fun formatExpirationDate(epochMs: Long?): String {
        if (epochMs == null) return "Stays fresh"
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }

    fun getRemainingDays(epochMs: Long?): Long {
        if (epochMs == null) return Long.MAX_VALUE
        val diffMs = epochMs - System.currentTimeMillis()
        return diffMs / (24L * 60 * 60 * 1000)
    }

    // Filtered items based on search query
    val filteredItems = pantryItems.filter {
        it.name.contains(searchQuery, ignoreCase = true) || 
        (it.barcode ?: "").contains(searchQuery)
    }

    // Compute active notifications/expiring soon items
    val now = System.currentTimeMillis()
    val thresholdMs = now + expirationThreshold * 24L * 60 * 60 * 1000
    val expiringSoonItems = pantryItems.filter { item ->
        item.expirationDate != null && item.expirationDate in now..thresholdMs
    }

    // Mock products for barcode simulation
    val mockProducts = listOf(
        Triple("Organic Soy Sauce", "ml", Pair(500.0, 120)),
        Triple("Extra Firm Tofu", "g", Pair(400.0, 5)),
        Triple("Unsalted Butter", "pcs", Pair(1.0, 15)),
        Triple("Whole Wheat Pasta", "g", Pair(500.0, 180)),
        Triple("Extra Virgin Olive Oil", "ml", Pair(750.0, 360)),
        Triple("Fresh Spinach Pack", "g", Pair(250.0, 2)),
        Triple("Greek Olive Oil", "ml", Pair(500.0, 300)),
        Triple("Fresh Blueberries", "g", Pair(150.0, 3)),
        Triple("Organic Garlic Pack", "pcs", Pair(3.0, 30))
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Pantry Header Card (Glass)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x66FFFFFF)),
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.5.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Smart Pantry",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = CharcoalText
                            )
                            Text(
                                text = "Manage your ingredients and staples",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CharcoalText.copy(alpha = 0.6f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Inventory,
                            contentDescription = "Pantry",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Customizable threshold controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x3DFFFFFF))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alert Threshold",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = CharcoalText
                            )
                            Text(
                                text = "$expirationThreshold Days",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = expirationThreshold.toFloat(),
                            onValueChange = { viewModel.setExpirationTimeframe(it.toInt()) },
                            valueRange = 1f..14f,
                            steps = 13,
                            modifier = Modifier.testTag("expiration_slider")
                        )
                    }
                }
            }
        }

        // 2. Active Expiration Warnings / Notification Center (Conditional)
        if (expiringSoonItems.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)), // Light clean soft red
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Alert",
                                tint = Color(0xFFDC2626)
                            )
                            Text(
                                text = "Expiration Notifications",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF991B1B)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        expiringSoonItems.forEach { item ->
                            val days = getRemainingDays(item.expirationDate)
                            val dayText = if (days <= 0) "expires TODAY" else "expires in $days ${if (days == 1L) "day" else "days"}"
                            Text(
                                text = "• ${item.name} ($dayText) — recipes using this item are prioritized!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF7F1D1D)
                            )
                        }
                    }
                }
            }
        }

        // 3. Search and Quick Add buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search pantry...", color = inputPlaceholderColor) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = inputTextColor,
                        unfocusedTextColor = inputTextColor,
                        focusedContainerColor = if (isDark) Color(0x33000000) else Color(0x73FFFFFF),
                        unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color(0x3DFFFFFF),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = GlassBorder
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pantry_search"),
                    singleLine = true
                )

                IconButton(
                    onClick = { showAddForm = !showAddForm },
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (showAddForm) MaterialTheme.colorScheme.primary 
                            else Color(0x66FFFFFF)
                        )
                        .size(56.dp)
                        .testTag("toggle_add_item_pantry")
                ) {
                    Icon(
                        imageVector = if (showAddForm) Icons.Filled.Close else Icons.Filled.Add,
                        contentDescription = "Toggle Add",
                        tint = if (showAddForm) Color.White else CharcoalText
                    )
                }
            }
        }

        // 4. Expandable Form to Add New Items (Manually or Barcode Scan simulation)
        if (showAddForm) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x8CFFFFFF)),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.5.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Add Item to Pantry",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CharcoalText
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Simulated Barcode Scanner Trigger Button
                        Button(
                            onClick = {
                                val randomProduct = mockProducts.random()
                                val randomBarcode = (1000000000 + Random().nextInt(900000000)).toString()
                                nameInput = randomProduct.first
                                unitInput = randomProduct.second
                                quantityInput = randomProduct.third.first.toString()
                                expirationDaysInput = randomProduct.third.second.toString()
                                barcodeInput = randomBarcode
                                val score = calculateNutritionalScore(randomProduct.first)
                                nutritionalScoreInput = score.toString()
                                Toast.makeText(context, "Barcode scanned: ${randomProduct.first}! (Nutritional Rating: $score/100)", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("pantry_barcode_scan")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                              ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan")
                                Text("Simulate Barcode Scan")
                            }
                        }

                        // Form Fields
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Ingredient Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inputTextColor,
                                unfocusedTextColor = inputTextColor,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = if (isDark) Color(0x33000000) else Color.Transparent,
                                unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pantry_input_name"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = quantityInput,
                                onValueChange = { quantityInput = it },
                                label = { Text("Quantity") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = inputTextColor,
                                    unfocusedTextColor = inputTextColor,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedContainerColor = if (isDark) Color(0x33000000) else Color.Transparent,
                                    unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color.Transparent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pantry_input_qty"),
                                singleLine = true
                            )

                            // Simple Unit Dropdown/Field
                            OutlinedTextField(
                                value = unitInput,
                                onValueChange = { unitInput = it },
                                label = { Text("Unit (pcs/g/ml)") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = inputTextColor,
                                    unfocusedTextColor = inputTextColor,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedContainerColor = if (isDark) Color(0x33000000) else Color.Transparent,
                                    unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color.Transparent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pantry_input_unit"),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = expirationDaysInput,
                            onValueChange = { expirationDaysInput = it },
                            label = { Text("Expires in (Days)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("e.g. 7, leave empty for none", color = inputPlaceholderColor) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inputTextColor,
                                unfocusedTextColor = inputTextColor,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = if (isDark) Color(0x33000000) else Color.Transparent,
                                unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pantry_input_expiration"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = barcodeInput,
                            onValueChange = { barcodeInput = it },
                            label = { Text("Barcode (Optional)") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inputTextColor,
                                unfocusedTextColor = inputTextColor,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = if (isDark) Color(0x33000000) else Color.Transparent,
                                unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pantry_input_barcode"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = nutritionalScoreInput,
                            onValueChange = { 
                                if (it.isEmpty()) {
                                    nutritionalScoreInput = ""
                                } else {
                                    val num = it.toIntOrNull()
                                    if (num != null && num in 1..100) {
                                        nutritionalScoreInput = it
                                    }
                                }
                            },
                            label = { Text("Nutritional Rating (1-100)") },
                            placeholder = { Text("Auto-calculated on scan", color = inputPlaceholderColor) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inputTextColor,
                                unfocusedTextColor = inputTextColor,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = if (isDark) Color(0x33000000) else Color.Transparent,
                                unfocusedContainerColor = if (isDark) Color(0x1A000000) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pantry_input_nutritional_score"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { isStapleInput = !isStapleInput }
                        ) {
                            Checkbox(
                                checked = isStapleInput,
                                onCheckedChange = { isStapleInput = it },
                                modifier = Modifier.testTag("pantry_checkbox_staple")
                            )
                            Text("Mark as Staple Ingredient (e.g. Salt, Butter, Oil)", color = CharcoalText)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (nameInput.isBlank()) {
                                    Toast.makeText(context, "Please enter an ingredient name", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val qty = quantityInput.toDoubleOrNull() ?: 1.0
                                val expDays = expirationDaysInput.toLongOrNull()
                                val expirationTimestamp = if (expDays != null) {
                                    System.currentTimeMillis() + expDays * 24L * 60 * 60 * 1000
                                } else {
                                    null
                                }

                                val scoreInt = nutritionalScoreInput.toIntOrNull() ?: if (barcodeInput.isNotBlank()) calculateNutritionalScore(nameInput) else null

                                viewModel.savePantryItem(
                                    PantryItem(
                                        name = nameInput,
                                        quantity = qty,
                                        unit = unitInput.ifBlank { "pcs" },
                                        barcode = barcodeInput.ifBlank { null },
                                        expirationDate = expirationTimestamp,
                                        isStaple = isStapleInput,
                                        nutritionalScore = scoreInt
                                    )
                                )

                                // Clear fields
                                nameInput = ""
                                quantityInput = "1.0"
                                unitInput = "pcs"
                                barcodeInput = ""
                                expirationDaysInput = "7"
                                nutritionalScoreInput = ""
                                isStapleInput = false
                                showAddForm = false
                                Toast.makeText(context, "Added to pantry!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pantry_save_button")
                        ) {
                            Text("Save to Pantry", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5. Empty State or Pantry List
        if (filteredItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory,
                            contentDescription = "Empty",
                            tint = CharcoalText.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No ingredients match search" else "Pantry is empty",
                            fontWeight = FontWeight.SemiBold,
                            color = CharcoalText.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add staple items to prioritize recipes!",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalText.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val remainingDays = getRemainingDays(item.expirationDate)
                val isExpiringSoon = item.expirationDate != null && remainingDays <= expirationThreshold

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isExpiringSoon) Color(0xFFFFF5F5) else Color(0x66FFFFFF)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        width = if (isExpiringSoon) 1.5.dp else 1.dp,
                        color = if (isExpiringSoon) Color(0xFFFECACA) else GlassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pantry_item_${item.id}"),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = item.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = CharcoalText
                                )
                                if (item.isStaple) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            "Staple",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Quantity label
                            Text(
                                text = "In Stock: ${item.quantity} ${item.unit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CharcoalText.copy(alpha = 0.7f)
                            )

                            if (item.barcode != null) {
                                Text(
                                    text = "Barcode: ${item.barcode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CharcoalText.copy(alpha = 0.5f)
                                )
                            }

                            if (item.nutritionalScore != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val score = item.nutritionalScore
                                val (color, label, desc) = when {
                                    score >= 80 -> Triple(Color(0xFF10B981), "A", "Excellent Nutrition")
                                    score >= 50 -> Triple(Color(0xFFF59E0B), "B", "Good Nutrition")
                                    else -> Triple(Color(0xFFEF4444), "C", "Moderate Nutrition")
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(color)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Score: $score/100",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = "Grade $label • $desc",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Expiration date
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isExpiringSoon) Icons.Filled.CalendarToday else Icons.Outlined.CalendarToday,
                                    contentDescription = "Expiration",
                                    tint = if (isExpiringSoon) Color(0xFFDC2626) else CharcoalText.copy(alpha = 0.5f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isExpiringSoon) "Expires in $remainingDays days!" else formatExpirationDate(item.expirationDate),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isExpiringSoon) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isExpiringSoon) Color(0xFFDC2626) else CharcoalText.copy(alpha = 0.6f)
                                )
                            }
                        }

                        // Quantity adjustment buttons & Delete button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Decrement quantity button
                            IconButton(
                                onClick = {
                                    if (item.quantity > 1.0) {
                                        viewModel.savePantryItem(item.copy(quantity = item.quantity - 1))
                                    } else {
                                        viewModel.deletePantryItem(item)
                                        Toast.makeText(context, "${item.name} removed from pantry", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x3DFFFFFF))
                                    .size(36.dp)
                                    .testTag("pantry_qty_minus_${item.id}")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Minus", modifier = Modifier.size(16.dp))
                            }

                            // Increment quantity button
                            IconButton(
                                onClick = {
                                    viewModel.savePantryItem(item.copy(quantity = item.quantity + 1))
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x3DFFFFFF))
                                    .size(36.dp)
                                    .testTag("pantry_qty_plus_${item.id}")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Plus", modifier = Modifier.size(16.dp))
                            }

                            // Delete button
                            IconButton(
                                onClick = {
                                    viewModel.deletePantryItem(item)
                                    Toast.makeText(context, "${item.name} deleted", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x1ADB2727))
                                    .size(36.dp)
                                    .testTag("pantry_delete_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
