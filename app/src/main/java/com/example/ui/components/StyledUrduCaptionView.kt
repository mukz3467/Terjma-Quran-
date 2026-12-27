package com.example.ui.components

import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CaptionStyleEntity
import com.example.data.model.CaptionBoxStyle
import com.example.ui.theme.UrduFontChoice

/**
 * Live Jetpack Compose renderer for all 1,920 trending Urdu Auto-Caption style presets.
 * Features borderless Viral Floating Glow & Gold Hairline Underline matching viral Islamic reels,
 * plus glass, gold frame, outline, glow, manuscript, and parchment options.
 */
@Composable
fun StyledUrduCaptionBox(
    text: String,
    style: CaptionStyleEntity,
    modifier: Modifier = Modifier,
    fontSizeScale: Float = 0.72f,
    maxLines: Int = 4
) {
    val fontChoice = UrduFontChoice.fromId(style.fontId)
    val boxStyle = CaptionBoxStyle.fromId(style.boxStyle)
    val density = LocalDensity.current
    val c1 = Color(style.colorArgb)
    val c2 = Color(style.secondaryColorArgb)
    val accent = Color(style.accentColorArgb)

    val isBorderless = boxStyle == CaptionBoxStyle.FLOATING_REEL ||
        boxStyle == CaptionBoxStyle.GOLD_UNDERLINE ||
        boxStyle == CaptionBoxStyle.SUBTITLE_CINEMA

    val boxBg = Color(style.boxColorArgb).copy(
        alpha = when (boxStyle) {
            CaptionBoxStyle.FLOATING_REEL,
            CaptionBoxStyle.GOLD_UNDERLINE,
            CaptionBoxStyle.SUBTITLE_CINEMA -> 0f
            CaptionBoxStyle.GRADIENT_BAR -> (style.backgroundPillOpacity * 0.65f).coerceIn(0f, 0.75f)
            CaptionBoxStyle.LIGHT_PARCHMENT -> style.backgroundPillOpacity.coerceIn(0.65f, 0.96f)
            else -> style.backgroundPillOpacity.coerceIn(0f, 0.95f)
        }
    )

    val effectiveFontSp = (style.fontSizeSp * fontSizeScale).coerceIn(14f, 36f)
    val effectiveLineSp = effectiveFontSp * fontChoice.lineHeightMultiplier
    val hasGradient = (style.colorArgb and 0xFFFFFFL) != (style.secondaryColorArgb and 0xFFFFFFL)
    val textBrush = if (hasGradient && boxStyle != CaptionBoxStyle.LIGHT_PARCHMENT) {
        Brush.verticalGradient(listOf(c1, c2))
    } else null

    val cornerShape = RoundedCornerShape(
        when (boxStyle) {
            CaptionBoxStyle.DOUBLE_FRAME, CaptionBoxStyle.GOLD_BORDER -> 14.dp
            CaptionBoxStyle.LIGHT_PARCHMENT -> 12.dp
            else -> 16.dp
        }
    )

    val baseBoxModifier = modifier
        .clip(cornerShape)
        .let { m ->
            if (boxBg.alpha > 0.01f) m.background(boxBg) else m
        }
        .let { m ->
            when (boxStyle) {
                CaptionBoxStyle.GOLD_BORDER -> m.border(1.5.dp, accent.copy(alpha = 0.92f), cornerShape)
                CaptionBoxStyle.DOUBLE_FRAME -> m
                    .border(1.4.dp, accent.copy(alpha = 0.88f), cornerShape)
                    .padding(3.dp)
                    .border(0.9.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                CaptionBoxStyle.LIGHT_PARCHMENT -> m.border(1.1.dp, accent.copy(alpha = 0.72f), cornerShape)
                CaptionBoxStyle.SOFT_GLOW -> m.border(1.2.dp, accent.copy(alpha = 0.68f), cornerShape)
                else -> m
            }
        }

    Box(
        modifier = baseBoxModifier,
        contentAlignment = Alignment.Center
    ) {
        if (boxStyle == CaptionBoxStyle.GRADIENT_BAR ||
            boxStyle == CaptionBoxStyle.SOFT_GLOW ||
            boxStyle == CaptionBoxStyle.GOLD_UNDERLINE
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                when (boxStyle) {
                    CaptionBoxStyle.GOLD_UNDERLINE -> {
                        val barY = size.height - 2.dp.toPx()
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, accent.copy(alpha = 0.98f), Color.Transparent)
                            ),
                            start = Offset(size.width * 0.14f, barY),
                            end = Offset(size.width * 0.86f, barY),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    CaptionBoxStyle.GRADIENT_BAR -> {
                        val barH = 2.2.dp.toPx()
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.Transparent)),
                            start = Offset(size.width * 0.1f, barH),
                            end = Offset(size.width * 0.9f, barH),
                            strokeWidth = barH,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.Transparent)),
                            start = Offset(size.width * 0.1f, size.height - barH),
                            end = Offset(size.width * 0.9f, size.height - barH),
                            strokeWidth = barH,
                            cap = StrokeCap.Round
                        )
                    }
                    else -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.34f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = (size.width * 0.55f).coerceAtLeast(24f)
                            ),
                            radius = (size.width * 0.55f).coerceAtLeast(24f),
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                    }
                }
            }
        }

        val boldStrokePx = with(density) { (style.outlineWidth.coerceAtLeast(2.8f) * fontSizeScale).dp.toPx() }
        val softOutlinePx = with(density) { (2.0f * fontSizeScale).dp.toPx() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isBorderless) 8.dp else 14.dp, vertical = if (isBorderless) 5.dp else 9.dp),
            contentAlignment = Alignment.Center
        ) {
            if (boxStyle == CaptionBoxStyle.OUTLINE_BOLD || style.outlineWidth > 0.5f) {
                Text(
                    text = text,
                    style = TextStyle(
                        fontFamily = fontChoice.composeFamily,
                        fontSize = effectiveFontSp.sp,
                        lineHeight = effectiveLineSp.sp,
                        textDirection = TextDirection.Rtl,
                        color = Color(0xFF040A0D),
                        drawStyle = Stroke(width = boldStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Crisp density-scaled dark backing stroke for borderless viral Reels legibility
            if (boxStyle == CaptionBoxStyle.FLOATING_REEL ||
                boxStyle == CaptionBoxStyle.GOLD_UNDERLINE ||
                boxStyle == CaptionBoxStyle.SUBTITLE_CINEMA
            ) {
                Text(
                    text = text,
                    style = TextStyle(
                        fontFamily = fontChoice.composeFamily,
                        fontSize = effectiveFontSp.sp,
                        lineHeight = effectiveLineSp.sp,
                        textDirection = TextDirection.Rtl,
                        color = Color.Black.copy(alpha = 0.72f),
                        drawStyle = Stroke(width = softOutlinePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val shadow = when {
                boxStyle == CaptionBoxStyle.FLOATING_REEL || boxStyle == CaptionBoxStyle.GOLD_UNDERLINE -> Shadow(
                    color = Color.Black.copy(alpha = 0.96f),
                    offset = Offset(0f, 3f),
                    blurRadius = 16f
                )
                boxStyle == CaptionBoxStyle.SOFT_GLOW || style.glowEnabled -> Shadow(
                    color = accent.copy(alpha = 0.92f),
                    offset = Offset.Zero,
                    blurRadius = 18f
                )
                boxStyle == CaptionBoxStyle.LIGHT_PARCHMENT -> null
                style.showShadow || isBorderless -> Shadow(
                    color = Color.Black.copy(alpha = 0.92f),
                    offset = Offset(0f, 2f),
                    blurRadius = 12f
                )
                else -> null
            }

            Text(
                text = text,
                style = if (textBrush != null) {
                    TextStyle(
                        fontFamily = fontChoice.composeFamily,
                        fontSize = effectiveFontSp.sp,
                        lineHeight = effectiveLineSp.sp,
                        textDirection = TextDirection.Rtl,
                        brush = textBrush,
                        shadow = shadow
                    )
                } else {
                    TextStyle(
                        fontFamily = fontChoice.composeFamily,
                        fontSize = effectiveFontSp.sp,
                        lineHeight = effectiveLineSp.sp,
                        textDirection = TextDirection.Rtl,
                        color = c1,
                        shadow = shadow
                    )
                },
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Native Android Canvas renderer used by TarjumaVideoExporter (Media3 Transformer)
 * so rendered MP4 captions match the selected 1,920 Urdu caption style presets
 * AND the exact user-dragged X/Y coordinates on screen!
 */
object UrduCaptionBitmapDrawer {
    fun drawOnCanvas(
        canvas: Canvas,
        width: Int,
        height: Int,
        text: String,
        captionStyle: CaptionStyleEntity,
        typeface: Typeface
    ) {
        val boxStyle = CaptionBoxStyle.fromId(captionStyle.boxStyle)
        val scale = width / 360f
        val textSizePx = (captionStyle.fontSizeSp * scale).coerceIn(32f, 130f)
        val textWidth = (width * 0.82f).toInt().coerceAtLeast(120)

        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = textSizePx
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, mainPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.25f)
            .setIncludePad(true)
            .build()

        val centerX = width * captionStyle.positionFractionX.coerceIn(0.18f, 0.82f)
        val targetCenterY = height * captionStyle.positionFractionY.coerceIn(0.14f, 0.88f)
        val leftX = (centerX - textWidth / 2f).coerceIn(14f, (width - textWidth - 14f).coerceAtLeast(14f))
        val topY = (targetCenterY - layout.height / 2f).coerceIn(height * 0.12f, height * 0.90f - layout.height)

        val padX = width * 0.042f
        val padY = height * 0.017f
        val rect = RectF(
            (leftX - padX).coerceAtLeast(10f),
            topY - padY,
            (leftX + textWidth + padX).coerceAtMost(width - 10f),
            topY + layout.height + padY
        )

        val accentInt = captionStyle.accentColorArgb.toInt()
        val boxBaseInt = captionStyle.boxColorArgb.toInt()
        val alphaInt = when (boxStyle) {
            CaptionBoxStyle.FLOATING_REEL,
            CaptionBoxStyle.GOLD_UNDERLINE,
            CaptionBoxStyle.SUBTITLE_CINEMA -> 0
            CaptionBoxStyle.GRADIENT_BAR -> (captionStyle.backgroundPillOpacity * 170).toInt().coerceIn(0, 190)
            CaptionBoxStyle.LIGHT_PARCHMENT -> (captionStyle.backgroundPillOpacity * 255).toInt().coerceIn(165, 245)
            else -> (captionStyle.backgroundPillOpacity * 255).toInt().coerceIn(0, 235)
        }

        if (alphaInt > 5) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(
                    alphaInt,
                    AndroidColor.red(boxBaseInt),
                    AndroidColor.green(boxBaseInt),
                    AndroidColor.blue(boxBaseInt)
                )
            }
            canvas.drawRoundRect(rect, 26f, 26f, fillPaint)
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * scale * 0.55f
            strokeCap = Paint.Cap.ROUND
        }
        when (boxStyle) {
            CaptionBoxStyle.GOLD_BORDER, CaptionBoxStyle.LIGHT_PARCHMENT, CaptionBoxStyle.SOFT_GLOW -> {
                canvas.drawRoundRect(rect, 26f, 26f, strokePaint)
            }
            CaptionBoxStyle.DOUBLE_FRAME -> {
                canvas.drawRoundRect(rect, 26f, 26f, strokePaint)
                val inner = RectF(rect.left + 10f, rect.top + 10f, rect.right - 10f, rect.bottom - 10f)
                strokePaint.strokeWidth = 1.6f * scale * 0.5f
                canvas.drawRoundRect(inner, 18f, 18f, strokePaint)
            }
            CaptionBoxStyle.GRADIENT_BAR -> {
                canvas.drawLine(rect.left + rect.width() * 0.1f, rect.top + 4f, rect.right - rect.width() * 0.1f, rect.top + 4f, strokePaint)
                canvas.drawLine(rect.left + rect.width() * 0.1f, rect.bottom - 4f, rect.right - rect.width() * 0.1f, rect.bottom - 4f, strokePaint)
            }
            CaptionBoxStyle.GOLD_UNDERLINE -> {
                canvas.drawLine(rect.left + rect.width() * 0.16f, rect.bottom - 4f, rect.right - rect.width() * 0.16f, rect.bottom - 4f, strokePaint)
            }
            else -> Unit
        }

        if (boxStyle == CaptionBoxStyle.OUTLINE_BOLD ||
            boxStyle == CaptionBoxStyle.FLOATING_REEL ||
            boxStyle == CaptionBoxStyle.GOLD_UNDERLINE ||
            boxStyle == CaptionBoxStyle.SUBTITLE_CINEMA ||
            captionStyle.outlineWidth > 0.5f
        ) {
            val outPaint = TextPaint(mainPaint).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                strokeWidth = when {
                    boxStyle == CaptionBoxStyle.OUTLINE_BOLD || captionStyle.outlineWidth > 0.5f ->
                        captionStyle.outlineWidth.coerceAtLeast(2.8f) * scale
                    else -> 2.0f * scale
                }
                color = AndroidColor.argb(if (boxStyle == CaptionBoxStyle.OUTLINE_BOLD) 245 else 185, 4, 10, 13)
            }
            val outLayout = StaticLayout.Builder.obtain(text, 0, text.length, outPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.25f)
                .setIncludePad(true)
                .build()
            canvas.save()
            canvas.translate(leftX, topY)
            outLayout.draw(canvas)
            canvas.restore()
        }

        val c1 = captionStyle.colorArgb.toInt()
        val c2 = captionStyle.secondaryColorArgb.toInt()
        if ((captionStyle.colorArgb and 0xFFFFFFL) != (captionStyle.secondaryColorArgb and 0xFFFFFFL) &&
            boxStyle != CaptionBoxStyle.LIGHT_PARCHMENT
        ) {
            mainPaint.shader = LinearGradient(0f, topY, 0f, topY + layout.height, intArrayOf(c1, c2), null, Shader.TileMode.CLAMP)
        } else {
            mainPaint.color = c1
        }

        when {
            boxStyle == CaptionBoxStyle.FLOATING_REEL || boxStyle == CaptionBoxStyle.GOLD_UNDERLINE ->
                mainPaint.setShadowLayer(16f, 0f, 3f, AndroidColor.argb(245, 0, 0, 0))
            boxStyle == CaptionBoxStyle.SOFT_GLOW || captionStyle.glowEnabled ->
                mainPaint.setShadowLayer(18f, 0f, 0f, accentInt)
            captionStyle.showShadow && boxStyle != CaptionBoxStyle.LIGHT_PARCHMENT ->
                mainPaint.setShadowLayer(12f, 0f, 3f, AndroidColor.argb(230, 0, 0, 0))
        }

        val finalLayout = StaticLayout.Builder.obtain(text, 0, text.length, mainPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.25f)
            .setIncludePad(true)
            .build()

        canvas.save()
        canvas.translate(leftX, topY)
        finalLayout.draw(canvas)
        canvas.restore()
    }
}
