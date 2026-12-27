package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import coil.compose.AsyncImage
import com.example.audio.AudioPlaybackState
import com.example.captions.SubtitleParser
import com.example.data.local.CaptionSegmentEntity
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.BackgroundAsset
import com.example.data.model.BackgroundType
import com.example.data.model.QuranSurahCatalog
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NotoNastaliqUrduFamily
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.UrduFontChoice
import com.example.ui.theme.urduTextStyle
import kotlin.random.Random

@Composable
fun BackgroundVisualRenderer(
    asset: BackgroundAsset,
    modifier: Modifier = Modifier,
    animateEffects: Boolean = true
) {
    val previewPainter = if (LocalInspectionMode.current && asset.drawableRes != null) {
        painterResource(asset.drawableRes)
    } else null

    Box(modifier = modifier) {
        when (asset.type) {
            BackgroundType.BUNDLED_IMAGE -> {
                AsyncImage(
                    model = asset.drawableRes,
                    contentDescription = asset.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            BackgroundType.LOCAL_IMAGE, BackgroundType.LOCAL_VIDEO -> {
                AsyncImage(
                    model = asset.localUri,
                    contentDescription = asset.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            BackgroundType.ATMOSPHERIC_SCENE -> {
                AtmosphericCanvasScene(asset = asset, animate = animateEffects, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun AtmosphericCanvasScene(
    asset: BackgroundAsset,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "scene_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val effectivePhase = if (animate) phase else 0.25f
    val colors = asset.sceneColors.ifEmpty { listOf(0xFF0B0D12L, 0xFF172133L, 0xFF0D1118L) }.map { Color(it) }

    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(colors = colors)
        )
        val rng = Random(asset.id.hashCode())
        when (asset.sceneEffect) {
            "stars" -> {
                repeat(75) { idx ->
                    val x = rng.nextFloat() * size.width
                    val y = rng.nextFloat() * size.height * 0.85f
                    val twinkle = (0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin((effectivePhase * 6.28f) + idx)))
                    drawCircle(
                        color = Color(0xFFF5E8C6).copy(alpha = twinkle * 0.85f),
                        radius = rng.nextFloat() * 2.5f + 0.8f,
                        center = Offset(x, y)
                    )
                }
            }
            "rain" -> {
                repeat(55) { idx ->
                    val baseX = rng.nextFloat() * size.width
                    val baseY = (rng.nextFloat() * size.height + effectivePhase * size.height * 1.4f + idx * 17f) % size.height
                    drawLine(
                        color = Color(0xFFCDE2F0).copy(alpha = 0.26f),
                        start = Offset(baseX, baseY),
                        end = Offset(baseX - 4f, baseY + 28f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }
            "glow", "mist" -> {
                val glowColor = if (asset.sceneEffect == "glow") Color(0xFFE5BF73) else Color(0xFF7CE8C7)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * (0.33f + 0.04f * kotlin.math.sin(effectivePhase * 6.28f))),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.35f)
                )
            }
        }
    }
}

/**
 * Shared 9:16 live preview canvas displaying the selected background, Surah header,
 * and properly shaped RTL Nastaliq Urdu caption synchronized with playback time.
 */
@Composable
fun VerticalVideoPreviewCanvas(
    background: BackgroundAsset,
    surahNumber: Int,
    activeCaption: CaptionSegmentEntity?,
    captionStyle: CaptionStyleEntity,
    showCaptions: Boolean,
    showSafeZones: Boolean = false,
    headingStyle: SurahHeadingStyleEntity = SurahHeadingStyleEntity.defaultFor(surahNumber),
    showHeading: Boolean = true,
    enableDragPositioning: Boolean = false,
    onHeadingPositionChange: ((Float, Float) -> Unit)? = null,
    onCaptionPositionChange: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var draggingTarget by remember { mutableStateOf<String?>(null) } // "heading" | "caption" | null
    var liveHeadingX by remember(headingStyle.positionFractionX) { mutableFloatStateOf(headingStyle.positionFractionX.coerceIn(0.18f, 0.82f)) }
    var liveHeadingY by remember(headingStyle.positionFractionY) { mutableFloatStateOf(headingStyle.positionFractionY.coerceIn(0.11f, 0.82f)) }
    var liveCaptionX by remember(captionStyle.positionFractionX) { mutableFloatStateOf(captionStyle.positionFractionX.coerceIn(0.18f, 0.82f)) }
    var liveCaptionY by remember(captionStyle.positionFractionY) { mutableFloatStateOf(captionStyle.positionFractionY.coerceIn(0.14f, 0.88f)) }

    val latestHeadingCallback by rememberUpdatedState(onHeadingPositionChange)
    val latestCaptionCallback by rememberUpdatedState(onCaptionPositionChange)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            .semantics { contentDescription = "9:16 video preview canvas" }
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        BackgroundVisualRenderer(asset = background, modifier = Modifier.fillMaxSize())

        // Soft editorial dark gradient scrim for contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF06080C).copy(alpha = 0.42f),
                            Color(0xFF06080C).copy(alpha = 0.16f),
                            Color(0xFF06080C).copy(alpha = 0.52f)
                        )
                    )
                )
        )

        // Optional social safe-zone margins guide
        if (showSafeZones) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 38.dp)
                    .border(1.dp, GoldBright.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            )
        }

        // Magnetic vertical center alignment hairline while dragging
        val showCenterLine = (draggingTarget == "heading" && abs(liveHeadingX - 0.5f) < 0.015f) ||
            (draggingTarget == "caption" && abs(liveCaptionX - 0.5f) < 0.015f)
        if (showCenterLine) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = GoldBright.copy(alpha = 0.85f),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        // Draggable Styled Arabic Calligraphy Surah Heading
        if (showHeading && captionStyle.showSurahHeader) {
            val offsetX = ((liveHeadingX - 0.5f) * canvasWidthPx).roundToInt()
            val offsetY = ((liveHeadingY - 0.5f) * canvasHeightPx).roundToInt()
            val isDragging = draggingTarget == "heading"

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .align(Alignment.Center)
                    .offset { IntOffset(offsetX, offsetY) }
                    .let { base ->
                        if (isDragging) base.border(1.4.dp, GoldBright, RoundedCornerShape(12.dp))
                        else base
                    }
                    .let { base ->
                        if (enableDragPositioning) {
                            base.pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { draggingTarget = "heading" },
                                    onDragEnd = {
                                        draggingTarget = null
                                        latestHeadingCallback?.invoke(liveHeadingX, liveHeadingY)
                                    },
                                    onDragCancel = { draggingTarget = null },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val rawX = (liveHeadingX + dragAmount.x / canvasWidthPx).coerceIn(0.18f, 0.82f)
                                        liveHeadingX = if (abs(rawX - 0.5f) < 0.025f) 0.5f else rawX
                                        liveHeadingY = (liveHeadingY + dragAmount.y / canvasHeightPx).coerceIn(0.11f, 0.82f)
                                    }
                                )
                            }
                        } else base
                    }
                    .testTag("draggable_heading_overlay")
            ) {
                ArabicCalligraphyHeadingView(
                    surahNumber = surahNumber,
                    style = headingStyle,
                    previewScale = 0.72f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Draggable Synchronized Styled Urdu Caption
        if (showCaptions && activeCaption != null && activeCaption.urduText.isNotBlank()) {
            val offsetX = ((liveCaptionX - 0.5f) * canvasWidthPx).roundToInt()
            val offsetY = ((liveCaptionY - 0.5f) * canvasHeightPx).roundToInt()
            val isDragging = draggingTarget == "caption"

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .align(Alignment.Center)
                    .offset { IntOffset(offsetX, offsetY) }
                    .let { base ->
                        if (isDragging) base.border(1.4.dp, GoldBright, RoundedCornerShape(12.dp))
                        else base
                    }
                    .let { base ->
                        if (enableDragPositioning) {
                            base.pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { draggingTarget = "caption" },
                                    onDragEnd = {
                                        draggingTarget = null
                                        latestCaptionCallback?.invoke(liveCaptionX, liveCaptionY)
                                    },
                                    onDragCancel = { draggingTarget = null },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val rawX = (liveCaptionX + dragAmount.x / canvasWidthPx).coerceIn(0.18f, 0.82f)
                                        liveCaptionX = if (abs(rawX - 0.5f) < 0.025f) 0.5f else rawX
                                        liveCaptionY = (liveCaptionY + dragAmount.y / canvasHeightPx).coerceIn(0.14f, 0.88f)
                                    }
                                )
                            }
                        } else base
                    }
                    .testTag("draggable_caption_overlay")
            ) {
                StyledUrduCaptionBox(
                    text = activeCaption.urduText,
                    style = captionStyle,
                    fontSizeScale = 0.76f,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom attribution
        Text(
            text = QuranSurahCatalog.TRANSLATION_AUTHOR,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = Color(0xFFF2EDE3).copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        )
    }
}

@Composable
fun SurahBadge(number: Int, isImported: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isImported) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = 1.dp,
                color = if (isImported) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = if (isImported) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PersistentMiniPlayerBar(
    playbackState: AudioPlaybackState,
    activeCaptionText: String? = null,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surah = QuranSurahCatalog.byNumber(playbackState.currentSurahNumber)
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenAudio)
            .animateContentSize()
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column {
            if (!activeCaptionText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = activeCaptionText,
                        style = urduTextStyle(
                            fontChoice = UrduFontChoice.NOTO_NASTALIQ,
                            fontSizeSp = 13.5f,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mini_player_live_caption")
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(StudioTeal.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = StudioTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${surah.number}. ${surah.englishName}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = surah.urduName,
                            fontFamily = NotoNastaliqUrduFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${SubtitleParser.formatDurationSimple(playbackState.currentPositionMs)} / ${SubtitleParser.formatDurationSimple(playbackState.durationMs)} • ${QuranSurahCatalog.NARRATOR_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.testTag("mini_prev_button")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Surah",
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.testTag("mini_play_pause_button")) {
                    if (playbackState.isBuffering) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("mini_next_button")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Surah",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = StudioTeal,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            )
        }
    }
}
