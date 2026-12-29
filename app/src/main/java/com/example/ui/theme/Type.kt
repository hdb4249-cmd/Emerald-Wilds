package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Declare only the real Normal weight per static TTF so Compose/Skia enables true Weight synthesis
// when FontWeight.Bold or FontWeight.ExtraBold is requested instead of suppressing bold styling!
val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal)
)

val CinzelDecorativeFontFamily = FontFamily(
    Font(R.font.cinzel_decorative, FontWeight.Normal)
)

val JakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

private val CarvedTitleShadow = Shadow(
    color = Color.Black.copy(alpha = 0.85f),
    offset = Offset(0f, 3f),
    blurRadius = 4f
)

private val CarvedLabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.80f),
    offset = Offset(0f, 2f),
    blurRadius = 3f
)

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = CinzelDecorativeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = 1.2.sp,
        shadow = CarvedTitleShadow
    ),
    displayMedium = TextStyle(
        fontFamily = CinzelDecorativeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = 1.0.sp,
        shadow = CarvedTitleShadow
    ),
    headlineMedium = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.8.sp,
        shadow = CarvedTitleShadow
    ),
    titleLarge = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.7.sp,
        shadow = CarvedTitleShadow
    ),
    titleMedium = TextStyle(
        fontFamily = JakartaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    titleSmall = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp,
        shadow = CarvedLabelShadow
    ),
    bodyLarge = TextStyle(
        fontFamily = JakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = JakartaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.9.sp,
        shadow = CarvedLabelShadow
    ),
    labelMedium = TextStyle(
        fontFamily = JakartaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JakartaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.Weight,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.5.sp
    )
)
