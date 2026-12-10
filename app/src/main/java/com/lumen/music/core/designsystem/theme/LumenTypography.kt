package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lumen.music.R

val PoppinsFamily =
    FontFamily(
        Font(R.font.poppins_regular, FontWeight.Normal),
        Font(R.font.poppins_medium, FontWeight.Medium),
        Font(R.font.poppins_semibold, FontWeight.SemiBold),
        Font(R.font.poppins_bold, FontWeight.Bold),
        Font(R.font.poppins_black, FontWeight.Black),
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

private fun poppins(
    size: Int,
    weight: FontWeight,
    lineHeight: Int = (size * LINE_HEIGHT_RATIO).toInt(),
) = TextStyle(
    fontFamily = PoppinsFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

val DefaultLumenTypography =
    LumenTypography(
        display = poppins(64, FontWeight.Black, 68).copy(letterSpacing = (-0.02).em),
        heroTitle = poppins(40, FontWeight.Bold, 46).copy(letterSpacing = (-0.01).em),
        bigTitle = poppins(34, FontWeight.Bold, 40).copy(letterSpacing = (-0.01).em),
        sectionTitle = poppins(22, FontWeight.SemiBold, 28),
        rowTitle = poppins(17, FontWeight.SemiBold, 22),
        body = poppins(15, FontWeight.Normal, 21),
        bodyStrong = poppins(15, FontWeight.SemiBold, 21),
        caption = poppins(13, FontWeight.Normal, 17),
        captionSmall = poppins(12, FontWeight.Normal, 16),
        eyebrow = poppins(12, FontWeight.Medium, 16).copy(letterSpacing = 0.15.em),
        button = poppins(16, FontWeight.SemiBold, 20),
        navLabel = poppins(12, FontWeight.Medium, 14),
        lead = poppins(17, FontWeight.Normal, 24),
        chipLarge = poppins(17, FontWeight.Medium, 22),
    )

private const val LINE_HEIGHT_RATIO = 1.3f
