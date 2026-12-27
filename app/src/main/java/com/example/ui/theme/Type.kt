package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.example.R

val NotoNastaliqUrduFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal)
)

val GulzarUrduFamily = FontFamily(
    Font(R.font.gulzar, FontWeight.Normal)
)

val AmiriUrduFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val CormorantGaramondFamily = FontFamily(
    Font(R.font.cormorant_garamond, FontWeight.Normal),
    Font(R.font.cormorant_garamond, FontWeight.SemiBold),
    Font(R.font.cormorant_garamond, FontWeight.Bold)
)

enum class UrduFontChoice(
    val id: String,
    val displayName: String,
    val urduSample: String,
    val composeFamily: FontFamily,
    val resId: Int,
    val lineHeightMultiplier: Float
) {
    NOTO_NASTALIQ(
        id = "noto_nastaliq",
        displayName = "Noto Nastaliq Urdu",
        urduSample = "نستعلیق",
        composeFamily = NotoNastaliqUrduFamily,
        resId = R.font.noto_nastaliq_urdu,
        lineHeightMultiplier = 2.15f
    ),
    GULZAR(
        id = "gulzar",
        displayName = "Gulzar Nastaliq",
        urduSample = "گلزار",
        composeFamily = GulzarUrduFamily,
        resId = R.font.gulzar,
        lineHeightMultiplier = 2.05f
    ),
    AMIRI(
        id = "amiri",
        displayName = "Amiri Classical",
        urduSample = "امیری",
        composeFamily = AmiriUrduFamily,
        resId = R.font.amiri,
        lineHeightMultiplier = 1.65f
    ),
    SCHEHERAZADE(
        id = "scheherazade",
        displayName = "Scheherazade Naskh",
        urduSample = "شہر زاد",
        composeFamily = FontFamily(Font(R.font.scheherazade_new, FontWeight.Normal)),
        resId = R.font.scheherazade_new,
        lineHeightMultiplier = 1.75f
    ),
    MIRZA(
        id = "mirza",
        displayName = "Mirza Flowing",
        urduSample = "مرزا",
        composeFamily = FontFamily(Font(R.font.mirza, FontWeight.Normal)),
        resId = R.font.mirza,
        lineHeightMultiplier = 1.65f
    ),
    LATEEF(
        id = "lateef",
        displayName = "Lateef Clear",
        urduSample = "لطیف",
        composeFamily = FontFamily(Font(R.font.lateef, FontWeight.Normal)),
        resId = R.font.lateef,
        lineHeightMultiplier = 1.65f
    ),
    MARKAZI_TEXT(
        id = "markazi",
        displayName = "Markazi Naskh",
        urduSample = "مرکزی",
        composeFamily = FontFamily(Font(R.font.markazi_text, FontWeight.Normal)),
        resId = R.font.markazi_text,
        lineHeightMultiplier = 1.50f
    ),
    NOTO_KUFI(
        id = "noto_kufi",
        displayName = "Noto Kufi Bold",
        urduSample = "کوفی",
        composeFamily = FontFamily(Font(R.font.noto_kufi_arabic, FontWeight.Normal)),
        resId = R.font.noto_kufi_arabic,
        lineHeightMultiplier = 1.55f
    ),
    EL_MESSIRI(
        id = "el_messiri",
        displayName = "El Messiri",
        urduSample = "المسیری",
        composeFamily = FontFamily(Font(R.font.el_messiri, FontWeight.Normal)),
        resId = R.font.el_messiri,
        lineHeightMultiplier = 1.55f
    ),
    CAIRO_MODERN(
        id = "cairo",
        displayName = "Cairo Modern",
        urduSample = "قاہرہ",
        composeFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal)),
        resId = R.font.cairo,
        lineHeightMultiplier = 1.50f
    ),
    HARMATTAN(
        id = "harmattan",
        displayName = "Harmattan Flowing",
        urduSample = "ہارمٹن",
        composeFamily = FontFamily(Font(R.font.harmattan, FontWeight.Normal)),
        resId = R.font.harmattan,
        lineHeightMultiplier = 1.65f
    ),
    NOTO_NASKH(
        id = "noto_naskh",
        displayName = "Noto Naskh Classic",
        urduSample = "نسخ",
        composeFamily = FontFamily(Font(R.font.noto_naskh_arabic, FontWeight.Normal)),
        resId = R.font.noto_naskh_arabic,
        lineHeightMultiplier = 1.70f
    );

    companion object {
        fun fromId(id: String): UrduFontChoice =
            entries.firstOrNull { it.id == id } ?: NOTO_NASTALIQ
    }
}

fun urduTextStyle(
    fontChoice: UrduFontChoice,
    fontSizeSp: Float,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified
): TextStyle = TextStyle(
    fontFamily = fontChoice.composeFamily,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * fontChoice.lineHeightMultiplier).sp,
    textDirection = TextDirection.Rtl,
    color = color
)

val TarjumaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)
