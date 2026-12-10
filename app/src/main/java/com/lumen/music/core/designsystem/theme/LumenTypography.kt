package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lumen.music.R

val LatoFamily =
    FontFamily(
        Font(R.font.lato_regular, FontWeight.Normal),
        Font(R.font.lato_medium, FontWeight.Medium),
        Font(R.font.lato_semibold, FontWeight.SemiBold),
        Font(R.font.lato_bold, FontWeight.Bold),
        Font(R.font.lato_black, FontWeight.Black),
    )

@Immutable
data class LumenTypography(
    val display: TextStyle,
    val heroTitle: TextStyle,
    val bigTitle: TextStyle,
    val sectionTitle: TextStyle,
    val rowTitle: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val caption: TextStyle,
    val captionSmall: TextStyle,
    val eyebrow: TextStyle,
    val button: TextStyle,
    val navLabel: TextStyle,
    val lead: TextStyle,
    val chipLarge: TextStyle,
)

private fun lato(
    size: Int,
    weight: FontWeight,
    lineHeight: Int = (size * LINE_HEIGHT_RATIO).toInt(),
) = TextStyle(
    fontFamily = LatoFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

val DefaultLumenTypography =
    LumenTypography(
        display = lato(64, FontWeight.Black, 68).copy(letterSpacing = (-0.02).em),
        heroTitle = lato(40, FontWeight.Bold, 46).copy(letterSpacing = (-0.01).em),
        bigTitle = lato(34, FontWeight.Bold, 40).copy(letterSpacing = (-0.01).em),
        sectionTitle = lato(22, FontWeight.SemiBold, 28),
        rowTitle = lato(17, FontWeight.SemiBold, 22),
        body = lato(15, FontWeight.Normal, 21),
        bodyStrong = lato(15, FontWeight.SemiBold, 21),
        caption = lato(13, FontWeight.Normal, 17),
        captionSmall = lato(12, FontWeight.Normal, 16),
        eyebrow = lato(12, FontWeight.Medium, 16).copy(letterSpacing = 0.15.em),
        button = lato(16, FontWeight.SemiBold, 20),
        navLabel = lato(12, FontWeight.Medium, 14),
        lead = lato(17, FontWeight.Normal, 24),
        chipLarge = lato(17, FontWeight.Medium, 22),
    )

private const val LINE_HEIGHT_RATIO = 1.3f
