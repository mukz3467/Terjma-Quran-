package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.CalligraphyCatalog
import com.example.data.model.HeadingColorMode
import com.example.data.model.HeadingOrnamentType
import com.example.data.model.QuranSurahCatalog

private fun isArabicDiacritic(ch: Char): Boolean {
    val code = ch.code
    return code in 0x064B..0x065F ||
        code == 0x0670 ||
        code in 0x06D6..0x06ED ||
        code in 0x0610..0x061A
}

private fun shouldHighlightHarakatGold(style: SurahHeadingStyleEntity): Boolean {
    if (style.colorMode == HeadingColorMode.METALLIC.id || style.colorMode == HeadingColorMode.RADIAL.id) return false
    val preset = CalligraphyCatalog.allStyles.firstOrNull { it.id == style.presetId }
    if (preset != null) return preset.colorPreset.highlightHarakatGold
    return (style.primaryColorArgb and 0xFFFFFFL) == 0xFFFFFFL &&
        (style.secondaryColorArgb and 0xFFFFFFL) != 0xFFFFFFL
}

private fun buildHarakatAnnotated(
    text: String,
    baseColor: Color,
    harakatColor: Color
): AnnotatedString = buildAnnotatedString {
    append(text)
    var i = 0
    while (i < text.length) {
        if (isArabicDiacritic(text[i])) {
            val start = i
            while (i < text.length && isArabicDiacritic(text[i])) i++
            addStyle(SpanStyle(color = harakatColor), start, i)
        } else {
            val start = i
            while (i < text.length && !isArabicDiacritic(text[i])) i++
            addStyle(SpanStyle(color = baseColor), start, i)
        }
    }
}

private fun buildHarakatSpannable(
    text: String,
    baseColor: Int,
    harakatColor: Int
): SpannableString = SpannableString(text).apply {
    var i = 0
    while (i < text.length) {
        if (isArabicDiacritic(text[i])) {
            val start = i
            while (i < text.length && isArabicDiacritic(text[i])) i++
            setSpan(ForegroundColorSpan(harakatColor), start, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        } else {
            val start = i
            while (i < text.length && !isArabicDiacritic(text[i])) i++
            setSpan(ForegroundColorSpan(baseColor), start, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}

/**
 * Self-contained, mathematically centered viral Islamic Reel "Al-Quran Crest":
 * - Glowing crescent moon atop the upper star vertex
 * - Regal 8-point Rub el Hizb star with thick beveled gold borders & deep midnight fill
 * - Dead-center crisp white "القرآن" calligraphy
 * - Bold white open-book V-cradle hugging the bottom vertices
 * - Balanced gold side wings terminating in double hollow diamonds
 */
@Composable
fun AlQuranCrestEmblem(
    accentColor: Color,
    quranFont: FontFamily,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val s = scale.coerceIn(0.58f, 1.35f)
    val emblemW = (176f * s).dp
    val emblemH = (64f * s).dp

    Box(
        modifier = modifier.size(width = emblemW, height = emblemH),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.56f
            val r = (19.5f * s).dp.toPx()
            val goldStroke = (2.3f * s).dp.toPx()
            val thinGold = (1.1f * s).dp.toPx()
            val wingStroke = (1.6f * s).dp.toPx()
            val innerFill = Color(0xFF0A121C)

            // Warm luminous radial aura behind the crest
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.42f), accentColor.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 2.15f
                ),
                radius = r * 2.15f,
                center = Offset(cx, cy)
            )

            // Symmetrical golden side wings with double hollow diamond finials
            val wingStartOffset = r * 1.18f
            val wingLength = r * 1.95f
            val dOuter = (7.0f * s).dp.toPx()
            val dInner = (3.4f * s).dp.toPx()

            fun drawDiamondWing(direction: Float) {
                val startX = cx + direction * wingStartOffset
                val endX = cx + direction * (wingStartOffset + wingLength)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = if (direction < 0f) listOf(accentColor, accentColor.copy(alpha = 0.72f))
                        else listOf(accentColor.copy(alpha = 0.72f), accentColor),
                        startX = minOf(startX, endX),
                        endX = maxOf(startX, endX)
                    ),
                    start = Offset(startX, cy),
                    end = Offset(endX - direction * dOuter * 0.9f, cy),
                    strokeWidth = wingStroke,
                    cap = StrokeCap.Round
                )
                // Small bead node near star
                drawCircle(
                    color = accentColor,
                    radius = (1.8f * s).dp.toPx(),
                    center = Offset(startX + direction * (3.5f * s).dp.toPx(), cy)
                )
                // Outer hollow diamond
                val dcx = endX
                val outerDiamond = ComposePath().apply {
                    moveTo(dcx, cy - dOuter)
                    lineTo(dcx + dOuter, cy)
                    lineTo(dcx, cy + dOuter)
                    lineTo(dcx - dOuter, cy)
                    close()
                }
                drawPath(outerDiamond, color = innerFill.copy(alpha = 0.72f), style = Fill)
                drawPath(outerDiamond, color = accentColor, style = Stroke(width = wingStroke, join = StrokeJoin.Round))
                // Inner hollow diamond
                val innerDiamond = ComposePath().apply {
                    moveTo(dcx, cy - dInner)
                    lineTo(dcx + dInner, cy)
                    lineTo(dcx, cy + dInner)
                    lineTo(dcx - dInner, cy)
                    close()
                }
                drawPath(innerDiamond, color = accentColor.copy(alpha = 0.95f), style = Stroke(width = thinGold, join = StrokeJoin.Round))
            }

            drawDiamondWing(-1f)
            drawDiamondWing(1f)

            // 8-pointed Rub el Hizb star (two overlapped beveled squares with double gold border)
            val sqSide = r * 1.44f
            val sqTopLeft = Offset(cx - sqSide / 2f, cy - sqSide / 2f)
            val sqSize = Size(sqSide, sqSide)
            val innerSide = sqSide * 0.80f
            val innerTopLeft = Offset(cx - innerSide / 2f, cy - innerSide / 2f)
            val innerSize = Size(innerSide, innerSide)

            drawRect(innerFill, sqTopLeft, sqSize, style = Fill)
            rotate(45f, Offset(cx, cy)) {
                drawRect(innerFill, sqTopLeft, sqSize, style = Fill)
            }
            // Crisp dark outer shadow border
            drawRect(Color.Black.copy(alpha = 0.65f), sqTopLeft, sqSize, style = Stroke(width = goldStroke * 1.7f, join = StrokeJoin.Round))
            rotate(45f, Offset(cx, cy)) {
                drawRect(Color.Black.copy(alpha = 0.65f), sqTopLeft, sqSize, style = Stroke(width = goldStroke * 1.7f, join = StrokeJoin.Round))
            }
            // Primary gold border
            drawRect(accentColor, sqTopLeft, sqSize, style = Stroke(width = goldStroke, join = StrokeJoin.Round))
            rotate(45f, Offset(cx, cy)) {
                drawRect(accentColor, sqTopLeft, sqSize, style = Stroke(width = goldStroke, join = StrokeJoin.Round))
            }
            // Subtle inner gold filigree border
            drawRect(accentColor.copy(alpha = 0.45f), innerTopLeft, innerSize, style = Stroke(width = thinGold))
            rotate(45f, Offset(cx, cy)) {
                drawRect(accentColor.copy(alpha = 0.45f), innerTopLeft, innerSize, style = Stroke(width = thinGold))
            }

            // Bold crisp white open-book chevron cradle hugging lower bevel
            val bookY = cy + r * 0.72f
            val bookW = r * 1.24f
            val bookDepth = r * 0.42f
            val bookPath = ComposePath().apply {
                moveTo(cx - bookW, bookY - bookDepth * 0.36f)
                quadraticTo(cx - bookW * 0.46f, bookY + bookDepth * 0.24f, cx, bookY + bookDepth)
                quadraticTo(cx + bookW * 0.46f, bookY + bookDepth * 0.24f, cx + bookW, bookY - bookDepth * 0.36f)
            }
            drawPath(
                bookPath,
                color = Color.Black.copy(alpha = 0.65f),
                style = Stroke(width = (4.0f * s).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                bookPath,
                color = Color.White,
                style = Stroke(width = (2.4f * s).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crisp crescent moon perched cleanly above top star point
            val moonY = cy - r * 1.26f
            val mr = (4.6f * s).dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, moonY),
                    radius = mr * 2.1f
                ),
                radius = mr * 2.1f,
                center = Offset(cx, moonY)
            )
            drawCircle(accentColor, radius = mr, center = Offset(cx, moonY))
            drawCircle(innerFill, radius = mr * 0.76f, center = Offset(cx + mr * 0.36f, moonY - mr * 0.14f))
        }

        // Dead-center crisp white "القرآن" label inside the star (never drifts or clips)
        Text(
            text = "القرآن",
            style = TextStyle(
                fontFamily = quranFont,
                fontSize = (12.5f * s).sp,
                lineHeight = (14f * s).sp,
                textDirection = TextDirection.Rtl,
                color = Color(0xFFFFFCF0),
                shadow = Shadow(Color.Black.copy(alpha = 0.95f), Offset(0f, 1.5f), 5f)
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(top = (7.5f * s).dp)
        )
    }
}

/**
 * High-impact Jetpack Compose renderer for viral Arabic Surah calligraphy headings:
 * - Self-contained Al-Quran Crest & double-diamond wings
 * - Properly dp-scaled dark outer Stroke with StrokeJoin.Round for sculpted Thuluth/Reels look
 * - Multi-layer 3D drop relief & luminous radial halo
 * - Vibrant gold-colored harakat/tashkeel over crisp pearl-white letters
 */
@Composable
fun ArabicCalligraphyHeadingView(
    surahNumber: Int,
    style: SurahHeadingStyleEntity,
    modifier: Modifier = Modifier,
    previewScale: Float = 1.0f,
    showSubtitleOverride: Boolean? = null
) {
    val surah = QuranSurahCatalog.byNumber(surahNumber)
    val fontDef = CalligraphyCatalog.fontById(style.fontFamilyId)
    val colorMode = HeadingColorMode.fromId(style.colorMode)
    val ornament = HeadingOrnamentType.fromId(style.ornamentType)
    val density = LocalDensity.current

    val headingText = if (style.showDiacritics) {
        "سُورَةُ ${surah.arabicTitle.removePrefix("سورة ").removePrefix("سُورَةُ ")}"
    } else {
        "سورة ${surah.urduName}"
    }

    val c1 = Color(style.primaryColorArgb).copy(alpha = style.opacity.coerceIn(0.25f, 1f))
    val c2 = Color(style.secondaryColorArgb).copy(alpha = style.opacity.coerceIn(0.25f, 1f))
    val c3 = Color(style.tertiaryColorArgb).copy(alpha = style.opacity.coerceIn(0.25f, 1f))
    val outlineColor = Color(style.outlineColorArgb)
    val shadowColor = Color(style.shadowColorArgb)
    val glowColor = Color(style.glowColorArgb)
    val showSub = showSubtitleOverride ?: style.showSubtitle
    val goldHarakat = shouldHighlightHarakatGold(style)
    val effectiveScale = previewScale.coerceIn(0.55f, 1.35f)

    val brush: Brush? = when (colorMode) {
        HeadingColorMode.SOLID -> null
        HeadingColorMode.LINEAR_2 -> Brush.verticalGradient(listOf(c1, c2))
        HeadingColorMode.LINEAR_3 -> Brush.linearGradient(listOf(c1, c2, c3))
        HeadingColorMode.RADIAL -> Brush.radialGradient(listOf(c1, c2, c3))
        HeadingColorMode.METALLIC -> Brush.linearGradient(listOf(c1, c2, c1.copy(alpha = 0.96f), c3))
    }

    val fontSizeSp = (style.fontSizeSp.coerceAtLeast(38f) * effectiveScale).coerceIn(22f, 66f)
    val lineHeightSp = (fontSizeSp * fontDef.lineHeightScale.coerceAtMost(1.85f)).coerceAtLeast(fontSizeSp * 1.28f)
    val quranWordFont = remember { CalligraphyCatalog.fontById("amiri_quran").composeFontFamily }
    val harakatGold = if (goldHarakat && (style.secondaryColorArgb and 0xFFFFFFL) != 0xFFFFFFL) {
        Color(style.secondaryColorArgb)
    } else {
        Color(0xFFFFD84D)
    }
    val annotatedHeading = remember(headingText, c1, harakatGold, goldHarakat) {
        if (goldHarakat) buildHarakatAnnotated(headingText, c1, harakatGold) else null
    }

    // Properly convert outline width to density-scaled pixels so bold dark borders POP on high-DPI phones
    val effectiveOutlineDp = when {
        ornament == HeadingOrnamentType.METALLIC_OUTLINE -> style.outlineWidth.coerceAtLeast(4.4f)
        ornament == HeadingOrnamentType.QURAN_CREST || goldHarakat -> style.outlineWidth.coerceAtLeast(3.6f)
        else -> style.outlineWidth.coerceAtLeast(2.2f)
    } * effectiveScale
    val outlineStrokePx = with(density) { effectiveOutlineDp.dp.toPx() }
    val embossDepthDp = when {
        ornament == HeadingOrnamentType.EMBOSSED_3D -> style.embossDepth.coerceAtLeast(3.0f)
        ornament == HeadingOrnamentType.QURAN_CREST || goldHarakat -> style.embossDepth.coerceAtLeast(1.4f)
        else -> style.embossDepth
    } * effectiveScale

    val accent = if (goldHarakat) harakatGold else Color(style.primaryColorArgb)
    val secondaryAccent = Color(style.secondaryColorArgb)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Background ornament frames & halos
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            if (style.backdropAlpha > 0.02f) {
                drawRoundRect(
                    color = Color(0xFF061310).copy(alpha = style.backdropAlpha.coerceIn(0f, 0.85f)),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
            }

            when (ornament) {
                HeadingOrnamentType.QURAN_CREST -> {
                    // Subtle cinematic backlight behind the calligraphy title
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(cx, h * 0.62f),
                            radius = (w * 0.45f).coerceAtLeast(32f)
                        ),
                        radius = (w * 0.45f).coerceAtLeast(32f),
                        center = Offset(cx, h * 0.62f)
                    )
                }
                HeadingOrnamentType.RADIAL_HALO -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.56f), glowColor.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(cx, h * 0.52f),
                            radius = (w * 0.46f).coerceAtLeast(36f)
                        ),
                        radius = (w * 0.46f).coerceAtLeast(36f),
                        center = Offset(cx, h * 0.52f)
                    )
                }
                HeadingOrnamentType.GOLD_FRAME -> {
                    val pad = 6.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.88f),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                    listOf(
                        Offset(pad + 6.dp.toPx(), pad + 6.dp.toPx()),
                        Offset(w - pad - 6.dp.toPx(), pad + 6.dp.toPx()),
                        Offset(pad + 6.dp.toPx(), h - pad - 6.dp.toPx()),
                        Offset(w - pad - 6.dp.toPx(), h - pad - 6.dp.toPx())
                    ).forEach { pt ->
                        drawCircle(accent, radius = 3.2.dp.toPx(), center = pt)
                    }
                }
                HeadingOrnamentType.DOUBLE_BORDER -> {
                    val p1 = 4.dp.toPx()
                    val p2 = 9.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.85f),
                        topLeft = Offset(p1, p1),
                        size = Size(w - p1 * 2, h - p1 * 2),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawRoundRect(
                        color = secondaryAccent.copy(alpha = 0.68f),
                        topLeft = Offset(p2, p2),
                        size = Size(w - p2 * 2, h - p2 * 2),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                }
                HeadingOrnamentType.CRESCENT_STAR -> {
                    val moonY = 14.dp.toPx() * effectiveScale
                    val r = 7.2.dp.toPx() * effectiveScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(cx, moonY),
                            radius = r * 2.4f
                        ),
                        radius = r * 2.4f,
                        center = Offset(cx, moonY)
                    )
                    drawCircle(accent, radius = r, center = Offset(cx, moonY))
                    drawCircle(Color(0xFF0A141B), radius = r * 0.78f, center = Offset(cx + r * 0.34f, moonY - r * 0.12f))
                    drawCircle(accent, radius = r * 0.25f, center = Offset(cx + r * 0.72f, moonY - r * 0.38f))
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.85f))),
                        start = Offset(cx - w * 0.34f, moonY),
                        end = Offset(cx - r * 2.0f, moonY),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), Color.Transparent)),
                        start = Offset(cx + r * 2.0f, moonY),
                        end = Offset(cx + w * 0.34f, moonY),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                HeadingOrnamentType.FLORAL_ARCH -> {
                    val archStroke = 1.9.dp.toPx()
                    val path = ComposePath().apply {
                        moveTo(w * 0.12f, h * 0.30f)
                        quadraticTo(cx, -h * 0.04f, w * 0.88f, h * 0.30f)
                    }
                    drawPath(path, color = accent.copy(alpha = 0.85f), style = Stroke(width = archStroke, cap = StrokeCap.Round))
                    listOf(0.28f, 0.50f, 0.72f).forEach { frac ->
                        drawCircle(accent, radius = 3.0.dp.toPx(), center = Offset(w * frac, if (frac == 0.50f) h * 0.13f else h * 0.19f))
                    }
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.85f), Color.Transparent)),
                        start = Offset(w * 0.16f, h - 6.dp.toPx()),
                        end = Offset(w * 0.84f, h - 6.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                HeadingOrnamentType.GEOMETRIC_DIAMOND -> {
                    val d = 8.5.dp.toPx() * effectiveScale
                    val topY = 4.dp.toPx()
                    val topDiamond = ComposePath().apply {
                        moveTo(cx, topY)
                        lineTo(cx + d, topY + d * 0.65f)
                        lineTo(cx, topY + d * 1.3f)
                        lineTo(cx - d, topY + d * 0.65f)
                        close()
                    }
                    drawPath(topDiamond, color = accent, style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round))
                    drawLine(accent.copy(alpha = 0.75f), Offset(w * 0.12f, topY + d * 0.65f), Offset(cx - d * 1.45f, topY + d * 0.65f), 1.3.dp.toPx())
                    drawLine(accent.copy(alpha = 0.75f), Offset(cx + d * 1.45f, topY + d * 0.65f), Offset(w * 0.88f, topY + d * 0.65f), 1.3.dp.toPx())
                    drawLine(accent.copy(alpha = 0.65f), Offset(w * 0.20f, h - 5.dp.toPx()), Offset(w * 0.80f, h - 5.dp.toPx()), 1.3.dp.toPx())
                }
                HeadingOrnamentType.SOFT_DIVIDER -> {
                    val y = h - 7.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.95f), Color.Transparent)),
                        start = Offset(w * 0.10f, y),
                        end = Offset(w * 0.90f, y),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val d = 4.2.dp.toPx()
                    val centerDiamond = ComposePath().apply {
                        moveTo(cx, y - d)
                        lineTo(cx + d, y)
                        lineTo(cx, y + d)
                        lineTo(cx - d, y)
                        close()
                    }
                    drawPath(centerDiamond, accent, style = Fill)
                }
                HeadingOrnamentType.PLAIN,
                HeadingOrnamentType.EMBOSSED_3D,
                HeadingOrnamentType.METALLIC_OUTLINE -> Unit
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 10.dp,
                    end = 10.dp,
                    top = when (ornament) {
                        HeadingOrnamentType.QURAN_CREST -> 2.dp
                        HeadingOrnamentType.CRESCENT_STAR -> (20f * effectiveScale).dp
                        HeadingOrnamentType.FLORAL_ARCH,
                        HeadingOrnamentType.GEOMETRIC_DIAMOND -> (14f * effectiveScale).dp
                        else -> 8.dp
                    },
                    bottom = if (showSub) 6.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (ornament == HeadingOrnamentType.QURAN_CREST) {
                AlQuranCrestEmblem(
                    accentColor = accent,
                    quranFont = quranWordFont,
                    scale = effectiveScale * 0.96f
                )
            }

            Box(contentAlignment = Alignment.Center) {
                // Layer 1: Sculpted 3D relief drop shadow
                if (embossDepthDp > 0.3f) {
                    Text(
                        text = headingText,
                        style = TextStyle(
                            fontFamily = fontDef.composeFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            textDirection = TextDirection.Rtl,
                            color = Color.Black.copy(alpha = 0.72f),
                            drawStyle = Stroke(width = outlineStrokePx * 1.1f, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = embossDepthDp.dp, start = (embossDepthDp * 0.55f).dp)
                    )
                }

                // Layer 2: Bold rounded outer stroke (density-scaled px!) so white/gold letters pop dramatically
                if (outlineStrokePx > 1f) {
                    Text(
                        text = headingText,
                        style = TextStyle(
                            fontFamily = fontDef.composeFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            textDirection = TextDirection.Rtl,
                            color = outlineColor,
                            drawStyle = Stroke(width = outlineStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Layer 3: Primary crisp calligraphy fill with golden harakat or metallic gradient + luminous shadow
                if (annotatedHeading != null) {
                    Text(
                        text = annotatedHeading,
                        style = TextStyle(
                            fontFamily = fontDef.composeFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            textDirection = TextDirection.Rtl,
                            shadow = Shadow(
                                color = shadowColor,
                                offset = Offset(0f, 3f),
                                blurRadius = style.shadowRadius.coerceAtLeast(16f)
                            )
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = headingText,
                        style = if (brush != null) {
                            TextStyle(
                                fontFamily = fontDef.composeFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = lineHeightSp.sp,
                                textDirection = TextDirection.Rtl,
                                brush = brush,
                                shadow = Shadow(
                                    color = if (ornament == HeadingOrnamentType.RADIAL_HALO) glowColor else shadowColor,
                                    offset = Offset(0f, 3f),
                                    blurRadius = style.shadowRadius.coerceAtLeast(14f)
                                )
                            )
                        } else {
                            TextStyle(
                                fontFamily = fontDef.composeFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = lineHeightSp.sp,
                                textDirection = TextDirection.Rtl,
                                color = c1,
                                shadow = Shadow(
                                    color = shadowColor,
                                    offset = Offset(0f, 3f),
                                    blurRadius = style.shadowRadius.coerceAtLeast(14f)
                                )
                            )
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (showSub) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "${surah.number}. ${surah.englishName} • ${QuranSurahCatalog.NARRATOR_NAME}",
                    fontSize = (9.5f * effectiveScale).coerceIn(7.5f, 13f).sp,
                    color = Color(0xFFFFF8E8).copy(alpha = 0.90f),
                    style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 6f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Native Android Canvas renderer used by TarjumaVideoExporter (Media3 Transformer)
 * so exported MP4 videos match the EXACT upgraded viral Al-Quran Crest, bold rounded stroke,
 * golden harakat, fonts, colors, AND user-dragged X/Y position!
 */
object ArabicHeadingBitmapDrawer {
    fun drawOnCanvas(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        surahNumber: Int,
        headingStyle: SurahHeadingStyleEntity
    ) {
        val surah = QuranSurahCatalog.byNumber(surahNumber)
        val fontDef = CalligraphyCatalog.fontById(headingStyle.fontFamilyId)
        val typeface = ResourcesCompat.getFont(context, fontDef.resId) ?: Typeface.DEFAULT
        val mode = HeadingColorMode.fromId(headingStyle.colorMode)
        val ornament = HeadingOrnamentType.fromId(headingStyle.ornamentType)
        val goldHarakat = shouldHighlightHarakatGold(headingStyle)

        val headingText = if (headingStyle.showDiacritics) {
            "سُورَةُ ${surah.arabicTitle.removePrefix("سورة ").removePrefix("سُورَةُ ")}"
        } else {
            "سورة ${surah.urduName}"
        }

        val scale = width / 360f
        val textSizePx = (headingStyle.fontSizeSp.coerceAtLeast(38f) * scale).coerceIn(44f, 165f)
        val maxBoxWidth = (width * 0.86f).toInt()
        val centerX = width * headingStyle.positionFractionX.coerceIn(0.18f, 0.82f)
        val centerY = height * headingStyle.positionFractionY.coerceIn(0.11f, 0.82f)

        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = textSizePx
            alpha = (headingStyle.opacity * 255).toInt().coerceIn(60, 255)
        }

        val layout = StaticLayout.Builder.obtain(headingText, 0, headingText.length, mainPaint, maxBoxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.15f)
            .setIncludePad(true)
            .build()

        val boxPadX = width * 0.055f
        val boxPadY = height * 0.022f
        val topY = (centerY - layout.height / 2f).coerceIn(height * 0.09f, height * 0.88f - layout.height)
        val rect = RectF(
            (centerX - maxBoxWidth / 2f - boxPadX * 0.4f).coerceAtLeast(16f),
            topY - boxPadY,
            (centerX + maxBoxWidth / 2f + boxPadX * 0.4f).coerceAtMost(width - 16f),
            topY + layout.height + boxPadY
        )

        val harakatGoldInt = if (goldHarakat && (headingStyle.secondaryColorArgb and 0xFFFFFFL) != 0xFFFFFFL) {
            headingStyle.secondaryColorArgb.toInt()
        } else {
            AndroidColor.rgb(255, 216, 77)
        }
        val accent = if (goldHarakat) harakatGoldInt else headingStyle.primaryColorArgb.toInt()
        val primaryInt = headingStyle.primaryColorArgb.toInt()
        val secondary = headingStyle.secondaryColorArgb.toInt()
        val tertiary = headingStyle.tertiaryColorArgb.toInt()

        if (headingStyle.backdropAlpha > 0.02f) {
            val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb((headingStyle.backdropAlpha * 255).toInt().coerceIn(0, 220), 6, 19, 16)
            }
            canvas.drawRoundRect(rect, 28f, 28f, platePaint)
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (ornament) {
            HeadingOrnamentType.QURAN_CREST -> {
                val r = 24f * scale
                val crestY = (topY - r * 1.45f).coerceAtLeast(r * 1.9f)
                val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(10, 18, 28) }
                val wingPaint = Paint(strokePaint).apply { strokeWidth = 1.9f * scale }

                // Warm radial aura
                val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        centerX, crestY, r * 2.2f,
                        intArrayOf(
                            AndroidColor.argb(120, AndroidColor.red(accent), AndroidColor.green(accent), AndroidColor.blue(accent)),
                            AndroidColor.TRANSPARENT
                        ),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(centerX, crestY, r * 2.2f, auraPaint)

                // Balanced double-diamond side wings
                val wingGap = r * 1.18f
                val wingLen = r * 1.95f
                val dOut = 8.4f * scale
                val dIn = 4.2f * scale
                for (dir in listOf(-1f, 1f)) {
                    val sx = centerX + dir * wingGap
                    val ex = centerX + dir * (wingGap + wingLen)
                    canvas.drawLine(sx, crestY, ex - dir * dOut * 0.9f, crestY, wingPaint)
                    canvas.drawCircle(sx + dir * 4f * scale, crestY, 2.2f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                    val outD = Path().apply {
                        moveTo(ex, crestY - dOut)
                        lineTo(ex + dOut, crestY)
                        lineTo(ex, crestY + dOut)
                        lineTo(ex - dOut, crestY)
                        close()
                    }
                    canvas.drawPath(outD, Paint(innerFill).apply { alpha = 190 })
                    canvas.drawPath(outD, wingPaint)
                    val inD = Path().apply {
                        moveTo(ex, crestY - dIn)
                        lineTo(ex + dIn, crestY)
                        lineTo(ex, crestY + dIn)
                        lineTo(ex - dIn, crestY)
                        close()
                    }
                    canvas.drawPath(inD, Paint(wingPaint).apply { strokeWidth = 1.2f * scale })
                }

                // 8-point Rub el Hizb star with beveled dark outline + double gold border
                val sqHalf = r * 0.72f
                val shadowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(175, 0, 0, 0)
                    style = Paint.Style.STROKE
                    strokeWidth = 4.6f * scale
                    strokeJoin = Paint.Join.ROUND
                }
                val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    style = Paint.Style.STROKE
                    strokeWidth = 2.7f * scale
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawRect(centerX - sqHalf, crestY - sqHalf, centerX + sqHalf, crestY + sqHalf, innerFill)
                canvas.save(); canvas.rotate(45f, centerX, crestY)
                canvas.drawRect(centerX - sqHalf, crestY - sqHalf, centerX + sqHalf, crestY + sqHalf, innerFill)
                canvas.restore()

                canvas.drawRect(centerX - sqHalf, crestY - sqHalf, centerX + sqHalf, crestY + sqHalf, shadowStroke)
                canvas.save(); canvas.rotate(45f, centerX, crestY)
                canvas.drawRect(centerX - sqHalf, crestY - sqHalf, centerX + sqHalf, crestY + sqHalf, shadowStroke)
                canvas.restore()

                canvas.drawRect(centerX - sqHalf, crestY - sqHalf, centerX + sqHalf, crestY + sqHalf, goldStroke)
                canvas.save(); canvas.rotate(45f, centerX, crestY)
                canvas.drawRect(centerX - sqHalf, crestY - sqHalf, centerX + sqHalf, crestY + sqHalf, goldStroke)
                canvas.restore()

                val quranTypeface = ResourcesCompat.getFont(context, R.font.amiri_quran) ?: typeface
                val crestTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = quranTypeface
                    color = AndroidColor.rgb(255, 252, 240)
                    textSize = 15.5f * scale
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(6f, 0f, 2f, AndroidColor.BLACK)
                }
                canvas.drawText("القرآن", centerX, crestY + 5.8f * scale, crestTextPaint)

                // White open-book chevron cradle
                val bookY = crestY + r * 0.72f
                val bookW = r * 1.24f
                val bookDepth = r * 0.42f
                val bookPath = Path().apply {
                    moveTo(centerX - bookW, bookY - bookDepth * 0.36f)
                    quadTo(centerX - bookW * 0.46f, bookY + bookDepth * 0.24f, centerX, bookY + bookDepth)
                    quadTo(centerX + bookW * 0.46f, bookY + bookDepth * 0.24f, centerX + bookW, bookY - bookDepth * 0.36f)
                }
                val bookShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(175, 0, 0, 0)
                    style = Paint.Style.STROKE
                    strokeWidth = 4.8f * scale
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val bookWhite = Paint(bookShadow).apply {
                    color = AndroidColor.WHITE
                    strokeWidth = 2.9f * scale
                }
                canvas.drawPath(bookPath, bookShadow)
                canvas.drawPath(bookPath, bookWhite)

                // Glowing crescent moon perched above crest
                val moonY = crestY - r * 1.26f
                val mr = 5.6f * scale
                canvas.drawCircle(centerX, moonY, mr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                canvas.drawCircle(centerX + mr * 0.36f, moonY - mr * 0.14f, mr * 0.76f, innerFill)
            }
            HeadingOrnamentType.RADIAL_HALO -> {
                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        centerX, centerY, width * 0.44f,
                        intArrayOf(AndroidColor.argb(135, AndroidColor.red(accent), AndroidColor.green(accent), AndroidColor.blue(accent)), AndroidColor.TRANSPARENT),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(centerX, centerY, width * 0.44f, haloPaint)
            }
            HeadingOrnamentType.GOLD_FRAME -> canvas.drawRoundRect(rect, 28f, 28f, strokePaint)
            HeadingOrnamentType.DOUBLE_BORDER -> {
                canvas.drawRoundRect(rect, 24f, 24f, strokePaint)
                val inner = RectF(rect.left + 12f, rect.top + 12f, rect.right - 12f, rect.bottom - 12f)
                strokePaint.color = secondary
                strokePaint.strokeWidth = 1.6f * scale
                canvas.drawRoundRect(inner, 18f, 18f, strokePaint)
            }
            HeadingOrnamentType.CRESCENT_STAR -> {
                val moonY = rect.top + 4f * scale
                val r = 8f * scale
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawCircle(centerX, moonY, r, fill)
                fill.color = AndroidColor.argb(235, 10, 20, 27)
                canvas.drawCircle(centerX + r * 0.34f, moonY - r * 0.12f, r * 0.78f, fill)
                fill.color = accent
                canvas.drawCircle(centerX + r * 0.72f, moonY - r * 0.38f, r * 0.25f, fill)
                canvas.drawLine(rect.left + 20f, moonY, centerX - r * 2.2f, moonY, strokePaint)
                canvas.drawLine(centerX + r * 2.2f, moonY, rect.right - 20f, moonY, strokePaint)
            }
            HeadingOrnamentType.FLORAL_ARCH -> {
                val p = Path().apply {
                    moveTo(rect.left + rect.width() * 0.12f, rect.top + 28f)
                    quadTo(centerX, rect.top - 16f, rect.right - rect.width() * 0.12f, rect.top + 28f)
                }
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(rect.left + rect.width() * 0.18f, rect.bottom - 8f, rect.right - rect.width() * 0.18f, rect.bottom - 8f, strokePaint)
            }
            HeadingOrnamentType.GEOMETRIC_DIAMOND -> {
                val d = 10f * scale
                val diamond = Path().apply {
                    moveTo(centerX, rect.top - 6f)
                    lineTo(centerX + d, rect.top + d * 0.65f)
                    lineTo(centerX, rect.top + d * 1.3f)
                    lineTo(centerX - d, rect.top + d * 0.65f)
                    close()
                }
                canvas.drawPath(diamond, strokePaint)
                canvas.drawLine(rect.left + 20f, rect.bottom - 8f, rect.right - 20f, rect.bottom - 8f, strokePaint)
            }
            HeadingOrnamentType.SOFT_DIVIDER -> {
                val y = rect.bottom - 8f
                canvas.drawLine(rect.left + rect.width() * 0.12f, y, rect.right - rect.width() * 0.12f, y, strokePaint)
                canvas.drawCircle(centerX, y, 4.5f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            }
            else -> Unit
        }

        val effectiveOutlinePx = when {
            ornament == HeadingOrnamentType.METALLIC_OUTLINE -> headingStyle.outlineWidth.coerceAtLeast(4.4f)
            ornament == HeadingOrnamentType.QURAN_CREST || goldHarakat -> headingStyle.outlineWidth.coerceAtLeast(3.6f)
            else -> headingStyle.outlineWidth.coerceAtLeast(2.2f)
        } * scale

        val embossPx = when {
            ornament == HeadingOrnamentType.EMBOSSED_3D -> headingStyle.embossDepth.coerceAtLeast(3.0f)
            ornament == HeadingOrnamentType.QURAN_CREST || goldHarakat -> headingStyle.embossDepth.coerceAtLeast(1.4f)
            else -> headingStyle.embossDepth
        } * scale

        if (embossPx > 0.4f) {
            val embossPaint = TextPaint(mainPaint).apply {
                shader = null
                style = Paint.Style.STROKE
                strokeWidth = effectiveOutlinePx * 1.1f
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                color = AndroidColor.argb(190, 0, 0, 0)
            }
            val embossLayout = StaticLayout.Builder.obtain(headingText, 0, headingText.length, embossPaint, maxBoxWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(4f, 1.15f)
                .setIncludePad(true)
                .build()
            canvas.save()
            canvas.translate(centerX - maxBoxWidth / 2f + embossPx * 0.55f, topY + embossPx)
            embossLayout.draw(canvas)
            canvas.restore()
        }

        if (effectiveOutlinePx > 1f) {
            val outPaint = TextPaint(mainPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = effectiveOutlinePx
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                color = headingStyle.outlineColorArgb.toInt()
                shader = null
            }
            val outLayout = StaticLayout.Builder.obtain(headingText, 0, headingText.length, outPaint, maxBoxWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(4f, 1.15f)
                .setIncludePad(true)
                .build()
            canvas.save()
            canvas.translate(centerX - maxBoxWidth / 2f, topY)
            outLayout.draw(canvas)
            canvas.restore()
        }

        mainPaint.setShadowLayer(headingStyle.shadowRadius.coerceAtLeast(14f), 0f, 3f, headingStyle.shadowColorArgb.toInt())

        val finalText: CharSequence = if (goldHarakat) {
            mainPaint.color = primaryInt
            buildHarakatSpannable(headingText, primaryInt, harakatGoldInt)
        } else {
            when (mode) {
                HeadingColorMode.SOLID -> mainPaint.color = primaryInt
                HeadingColorMode.LINEAR_2 -> mainPaint.shader = LinearGradient(0f, topY, 0f, topY + layout.height, intArrayOf(primaryInt, secondary), null, Shader.TileMode.CLAMP)
                HeadingColorMode.LINEAR_3 -> mainPaint.shader = LinearGradient(rect.left, topY, rect.right, topY + layout.height, intArrayOf(primaryInt, secondary, tertiary), null, Shader.TileMode.CLAMP)
                HeadingColorMode.RADIAL -> mainPaint.shader = RadialGradient(centerX, centerY, (maxBoxWidth * 0.5f).coerceAtLeast(40f), intArrayOf(primaryInt, secondary, tertiary), null, Shader.TileMode.CLAMP)
                HeadingColorMode.METALLIC -> mainPaint.shader = LinearGradient(rect.left, topY, rect.right, topY + layout.height, intArrayOf(primaryInt, secondary, primaryInt, tertiary), null, Shader.TileMode.CLAMP)
            }
            headingText
        }

        val finalLayout = StaticLayout.Builder.obtain(finalText, 0, finalText.length, mainPaint, maxBoxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.15f)
            .setIncludePad(true)
            .build()

        canvas.save()
        canvas.translate(centerX - maxBoxWidth / 2f, topY)
        finalLayout.draw(canvas)
        canvas.restore()

        if (headingStyle.showSubtitle) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(235, 255, 248, 232)
                textSize = 11f * scale
                textAlign = Paint.Align.CENTER
                setShadowLayer(7f, 0f, 2f, AndroidColor.argb(235, 0, 0, 0))
            }
            canvas.drawText(
                "${surah.number}. ${surah.englishName} • ${QuranSurahCatalog.NARRATOR_NAME}",
                centerX,
                topY + layout.height + 16f * scale * 0.8f,
                subPaint
            )
        }
    }
}
