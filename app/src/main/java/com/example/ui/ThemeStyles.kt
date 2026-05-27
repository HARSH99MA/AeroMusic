package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

object ThemeStyles {
    // Elegant colors
    val NeonCyan = Color(0xFF00F0FF)
    val NeonMagenta = Color(0xFFFF007F)
    val CyberPurple = Color(0xFF1E1035)
    
    val CassetteGold = Color(0xFFD4AF37)
    val CassetteDark = Color(0xFF1C1917)
    val CassetteGrey = Color(0xFF3E3E42)

    val AmoledBackground = Color(0xFF000000)
    val AmoledCard = Color(0xFF121212)

    val GlassBackground = Color(0x331E1E1E)
    val GlassBorder = Color(0x66FFFFFF)

    @Composable
    fun getBackgroundBrush(theme: AudioTheme): Brush {
        return when (theme) {
            AudioTheme.ATMOSPHERIC -> Brush.verticalGradient(
                colors = listOf(Color(0xFF070708), Color(0xFF101622), Color(0xFF030304))
            )
            AudioTheme.NEON_CYBERPUNK -> Brush.verticalGradient(
                colors = listOf(Color(0xFF0D0221), Color(0xFF1E1035), Color(0xFF000000))
            )
            AudioTheme.AMOLED_DARK -> Brush.verticalGradient(
                colors = listOf(Color(0xFF000000), Color(0xFF000000), Color(0xFF0F0F0F))
            )
            AudioTheme.RETRO_CASSETTE -> Brush.verticalGradient(
                colors = listOf(Color(0xFF2C2520), Color(0xFF1C1917), Color(0xFF0F0C0A))
            )
            AudioTheme.GLASSMORPHISM -> Brush.verticalGradient(
                colors = listOf(Color(0xFF1E3A42), Color(0xFF0F171A), Color(0xFF131C24))
            )
            AudioTheme.MATERIAL_YOU -> Brush.verticalGradient(
                colors = listOf(Color(0xFF1F1A24), Color(0xFF121212))
            )
        }
    }

    @Composable
    fun getAccentColor(theme: AudioTheme): Color {
        return when (theme) {
            AudioTheme.ATMOSPHERIC -> Color(0xFF38BDF8) // Tailwind Sky-400
            AudioTheme.NEON_CYBERPUNK -> NeonMagenta
            AudioTheme.AMOLED_DARK -> Color.White
            AudioTheme.RETRO_CASSETTE -> CassetteGold
            AudioTheme.GLASSMORPHISM -> NeonCyan
            AudioTheme.MATERIAL_YOU -> Color(0xFFD0BCFF)
        }
    }

    @Composable
    fun getSecondaryAccentColor(theme: AudioTheme): Color {
        return when (theme) {
            AudioTheme.ATMOSPHERIC -> Color(0xFF22D3EE) // Tailwind Cyan-400
            AudioTheme.NEON_CYBERPUNK -> NeonCyan
            AudioTheme.AMOLED_DARK -> Color(0xFF8E8E93)
            AudioTheme.RETRO_CASSETTE -> Color(0xFFA5B4FC)
            AudioTheme.GLASSMORPHISM -> Color(0xFF38BDF8)
            AudioTheme.MATERIAL_YOU -> Color(0xFFCCC2DC)
        }
    }

    @Composable
    fun getCardColor(theme: AudioTheme): Color {
        return when (theme) {
            AudioTheme.ATMOSPHERIC -> Color(0x19FFFFFF) // Translucent glass slate
            AudioTheme.NEON_CYBERPUNK -> Color(0xCC120A2C)
            AudioTheme.AMOLED_DARK -> AmoledCard
            AudioTheme.RETRO_CASSETTE -> Color(0xCC2E2620)
            AudioTheme.GLASSMORPHISM -> Color(0x1AFFFFFF)
            AudioTheme.MATERIAL_YOU -> Color(0xFF1C1B1F)
        }
    }

    fun Modifier.glassBorder(theme: AudioTheme, shape: androidx.compose.ui.graphics.Shape): Modifier {
        return if (theme == AudioTheme.ATMOSPHERIC) {
            this.border(1.dp, Brush.verticalGradient(listOf(Color(0x3338BDF8), Color(0x0CFFFFFF))), shape)
        } else if (theme == AudioTheme.GLASSMORPHISM) {
            this.border(1.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x13FFFFFF))), shape)
        } else if (theme == AudioTheme.NEON_CYBERPUNK) {
            this.border(1.dp, Brush.horizontalGradient(listOf(NeonMagenta, NeonCyan)), shape)
        } else {
            this.border(1.dp, Color(0x33FFFFFF), shape)
        }
    }
}
