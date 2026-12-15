package com.chuica.catalogo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chuica.catalogo.R

val PlusJakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun jk(
    size: Int,
    weight: FontWeight,
    lineHeight: Int,
    letterSpacing: Double = 0.0,
) = TextStyle(
    fontFamily = PlusJakarta,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

val Typography = Typography(
    displayLarge = jk(52, FontWeight.ExtraBold, 58, -0.5),
    displayMedium = jk(44, FontWeight.ExtraBold, 50, -0.5),
    displaySmall = jk(36, FontWeight.ExtraBold, 42, -0.25),
    headlineLarge = jk(30, FontWeight.Bold, 36),
    headlineMedium = jk(26, FontWeight.Bold, 32),
    headlineSmall = jk(22, FontWeight.Bold, 28),
    titleLarge = jk(20, FontWeight.SemiBold, 26),
    titleMedium = jk(17, FontWeight.SemiBold, 24),
    titleSmall = jk(15, FontWeight.SemiBold, 20),
    bodyLarge = jk(16, FontWeight.Normal, 24),
    bodyMedium = jk(14, FontWeight.Normal, 21),
    bodySmall = jk(13, FontWeight.Normal, 19),
    labelLarge = jk(14, FontWeight.SemiBold, 20, 0.1),
    labelMedium = jk(12, FontWeight.SemiBold, 16, 0.2),
    labelSmall = jk(11, FontWeight.Medium, 15, 0.2),
)
