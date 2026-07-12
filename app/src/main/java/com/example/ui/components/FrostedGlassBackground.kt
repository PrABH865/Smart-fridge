package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun FrostedGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9F2)) // Light minty background specs
    ) {
        // Draw the soft ambient mesh gradient orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top-left: light green blur
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55A5D6A7), Color.Transparent),
                    center = Offset(width * -0.1f, height * -0.05f),
                    radius = width * 0.85f
                ),
                radius = width * 0.85f,
                center = Offset(width * -0.1f, height * -0.05f)
            )

            // Bottom-right: light teal blur
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4580CBC4), Color.Transparent),
                    center = Offset(width * 1.1f, height * 0.95f),
                    radius = width * 0.9f
                ),
                radius = width * 0.9f,
                center = Offset(width * 1.1f, height * 0.95f)
            )

            // Middle-left: light peach/orange warm blur
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4BFFE0B2), Color.Transparent),
                    center = Offset(width * 0.35f, height * 0.45f),
                    radius = width * 0.65f
                ),
                radius = width * 0.65f,
                center = Offset(width * 0.35f, height * 0.45f)
            )
        }

        // Render content on top
        content()
    }
}
