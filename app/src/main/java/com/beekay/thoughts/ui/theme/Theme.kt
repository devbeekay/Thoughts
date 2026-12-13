package com.beekay.thoughts.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.beekay.thoughts.R

val Accent = Color(0xFFD81B60)
val DoneGreen = Color(0xFF3DA159)
val MissedRed = Color(0xFFE8416F)
val StarYellow = Color(0xFFF5B301)
val SelectTint = Color(0x308399FF)
val SearchTeal = Color(0xFF009688)

val RobotoSemiBold = FontFamily(Font(R.font.roboto_semibold))

private val Light = lightColorScheme(primary = Accent, onPrimary = Color.White, secondary = SearchTeal)
private val Dark = darkColorScheme(primary = Accent, onPrimary = Color.White, secondary = SearchTeal)

private val Type = Typography().let { base ->
    fun TextStyle.f() = copy(fontFamily = RobotoSemiBold)
    Typography(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f().copy(fontSize = 25.sp), titleMedium = base.titleMedium.f(), titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(), labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
}

@Composable
fun ThoughtsTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, content = content)
}
