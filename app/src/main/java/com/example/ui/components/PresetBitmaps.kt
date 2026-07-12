package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

object PresetBitmaps {

    fun generatePresetBitmap(presetName: String): Bitmap {
        val bitmap = Bitmap.createBitmap(500, 500, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (presetName) {
            "Vegetarian Harvest" -> {
                // Vibrant Green Gradient-like background
                canvas.drawColor(Color.parseColor("#E8F5E9")) // Light Sage
                
                // Draw healthy greens / avocado
                paint.color = Color.parseColor("#2E7D32") // Dark Green spinach
                canvas.drawCircle(150f, 250f, 100f, paint)
                
                paint.color = Color.parseColor("#81C784") // Avocado core green
                canvas.drawCircle(150f, 250f, 70f, paint)
                
                paint.color = Color.parseColor("#C5E1A5") // Lime
                canvas.drawCircle(320f, 320f, 90f, paint)
                
                paint.color = Color.parseColor("#EF5350") // Tomato Red
                canvas.drawCircle(350f, 180f, 60f, paint)
                canvas.drawCircle(220f, 380f, 40f, paint)
            }
            "Keto Delight" -> {
                // Creamy yellow/gold theme
                canvas.drawColor(Color.parseColor("#FFFDE7")) // Butter Yellow
                
                // Draw eggs (yellow yolk + white)
                paint.color = Color.parseColor("#FFFFFF") // Egg White
                canvas.drawCircle(200f, 200f, 110f, paint)
                paint.color = Color.parseColor("#FFD54F") // Yolk
                canvas.drawCircle(200f, 200f, 50f, paint)
                
                // Bacon strips (brown/red)
                paint.color = Color.parseColor("#8D6E63") // Crispy brown
                canvas.drawRect(80f, 340f, 420f, 390f, paint)
                paint.color = Color.parseColor("#D32F2F") // Bacon red
                canvas.drawRect(120f, 355f, 380f, 375f, paint)
                
                // Cheese block (orange)
                paint.color = Color.parseColor("#FFB74D") // Orange Cheddar
                canvas.drawRect(300f, 100f, 440f, 220f, paint)
            }
            "High Protein Gym" -> {
                // Energizing orange and steel blue
                canvas.drawColor(Color.parseColor("#ECEFF1")) // Cool Steel
                
                // Roasted chicken breast (golden brown)
                paint.color = Color.parseColor("#A1887F") // Roast
                canvas.drawOval(100f, 150f, 380f, 320f, paint)
                
                // Broccoli (deep green florets)
                paint.color = Color.parseColor("#1B5E20") 
                canvas.drawCircle(150f, 380f, 75f, paint)
                canvas.drawCircle(220f, 380f, 65f, paint)
                
                // Sweet potato (amber orange)
                paint.color = Color.parseColor("#FF8A65") 
                canvas.drawOval(280f, 280f, 440f, 420f, paint)
            }
            "Sweet & Berry Basics" -> {
                // Gentle pink/purple berry tone
                canvas.drawColor(Color.parseColor("#FCE4EC")) // Pinkish cream
                
                // Bananas (curved yellow)
                paint.color = Color.parseColor("#FFF176") // Banana yellow
                canvas.drawCircle(200f, 200f, 120f, paint)
                paint.color = Color.parseColor("#FCE4EC") // Erase to make crescent
                canvas.drawCircle(170f, 200f, 120f, paint)
                
                // Strawberries & Blueberries
                paint.color = Color.parseColor("#E91E63") // Strawberry magenta
                canvas.drawCircle(300f, 320f, 65f, paint)
                
                paint.color = Color.parseColor("#3F51B5") // Blueberry indigo
                canvas.drawCircle(150f, 350f, 30f, paint)
                canvas.drawCircle(200f, 380f, 25f, paint)
                canvas.drawCircle(250f, 360f, 35f, paint)
            }
            else -> {
                // Default clean plate sketch
                canvas.drawColor(Color.parseColor("#F5F5F5"))
                paint.color = Color.parseColor("#E0E0E0")
                canvas.drawCircle(250f, 250f, 180f, paint)
            }
        }
        return bitmap
    }
}
