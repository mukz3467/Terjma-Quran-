package com.example.video

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.local.CaptionSegmentEntity
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.BackgroundAsset
import com.example.data.model.BackgroundType
import com.example.data.model.QuranSurahCatalog
import com.example.ui.components.ArabicHeadingBitmapDrawer
import com.example.ui.components.UrduCaptionBitmapDrawer
import com.example.ui.theme.UrduFontChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.random.Random

data class ExportRequest(
    val title: String,
    val surahNumber: Int,
    val audioUri: Uri,
    val audioDurationMs: Long,
    val background: BackgroundAsset,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val audioTrimStartMs: Long = 0L,
    val audioTrimEndMs: Long = 0L,
    val audioVolume: Float,
    val backgroundVolume: Float,
    val showCaptions: Boolean,
    val showHeading: Boolean = true,
    val captions: List<CaptionSegmentEntity>,
    val captionStyle: CaptionStyleEntity,
    val headingStyle: SurahHeadingStyleEntity = SurahHeadingStyleEntity.defaultFor(surahNumber),
    val is1080p: Boolean
)

data class ExportOutcome(
    val outputFile: File,
    val durationMs: Long,
    val resolutionLabel: String,
    val fileSizeBytes: Long
)

/**
 * Genuine vertical 9:16 MP4 renderer powered by AndroidX Media3 Transformer.
 * - Burns synchronized Urdu Nastaliq captions with full RTL shaping via StaticLayout + bundled TTF.
 * - Mixes actual Urdu Quran translation audio with selected background video/image/scene.
 * - Supports trimming background video and low-RAM 720x1280 preset (ideal for 4GB RAM devices).
 */
@OptIn(UnstableApi::class)
class TarjumaVideoExporter(private val context: Context) {

    @Volatile
    private var activeTransformer: Transformer? = null

    fun cancelExport() {
        activeTransformer?.cancel()
        activeTransformer = null
    }

    suspend fun exportMp4(
        request: ExportRequest,
        onProgress: (Int) -> Unit
    ): Result<ExportOutcome> {
        val outWidth = if (request.is1080p) 1080 else 720
        val outHeight = if (request.is1080p) 1920 else 1280
        val resolutionLabel = "${outWidth}x${outHeight}"

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = "tarjuma_surah_${request.surahNumber}_${System.currentTimeMillis()}.mp4"
        val outputFile = File(exportsDir, safeName)

        // Prepare source background media URI (rasterize bundled image or atmospheric scene to cache PNG)
        val preparedBgFile = withContext(Dispatchers.IO) {
            if (request.background.type == BackgroundType.BUNDLED_IMAGE ||
                request.background.type == BackgroundType.ATMOSPHERIC_SCENE
            ) {
                renderBackgroundToPng(request.background, outWidth, outHeight)
            } else {
                null
            }
        }

        val safeAudioTrimStart = request.audioTrimStartMs.coerceAtLeast(0L)
        val effectiveAudioTrimEnd = if (request.audioTrimEndMs > safeAudioTrimStart + 500L) {
            request.audioTrimEndMs.coerceAtMost(request.audioDurationMs.coerceAtLeast(safeAudioTrimStart + 1000L))
        } else {
            request.audioDurationMs.coerceAtLeast(safeAudioTrimStart + 3000L)
        }
        val exportedDurationMs = (effectiveAudioTrimEnd - safeAudioTrimStart).coerceAtLeast(3000L)
        val durationUs = exportedDurationMs * 1000L
        val fontChoice = UrduFontChoice.fromId(request.captionStyle.fontId)
        val typeface = ResourcesCompat.getFont(context, fontChoice.resId) ?: Typeface.DEFAULT

        val captionOverlay = if (request.showCaptions || request.showHeading) {
            UrduCaptionBitmapOverlay(
                context = context,
                width = outWidth,
                height = outHeight,
                surahNumber = request.surahNumber,
                captions = request.captions,
                captionStyle = request.captionStyle,
                headingStyle = request.headingStyle,
                showCaptions = request.showCaptions,
                showHeading = request.showHeading,
                captionTimeOffsetMs = safeAudioTrimStart,
                typeface = typeface
            )
        } else {
            null
        }

        val videoEffects = buildList<Effect> {
            add(Presentation.createForWidthAndHeight(outWidth, outHeight, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP))
            if (captionOverlay != null) {
                add(OverlayEffect(listOf(captionOverlay)))
            }
        }

        val videoEditedItem = when (request.background.type) {
            BackgroundType.LOCAL_VIDEO -> {
                val uri = Uri.parse(request.background.localUri ?: "")
                val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(request.trimStartMs.coerceAtLeast(0L))
                if (request.trimEndMs > request.trimStartMs + 500L) {
                    clippingBuilder.setEndPositionMs(request.trimEndMs)
                }
                val item = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(clippingBuilder.build())
                    .build()
                EditedMediaItem.Builder(item)
                    .setRemoveAudio(request.backgroundVolume <= 0.01f)
                    .setEffects(Effects(emptyList<AudioProcessor>(), videoEffects))
                    .build()
            }

            BackgroundType.LOCAL_IMAGE -> {
                val item = MediaItem.Builder()
                    .setUri(Uri.parse(request.background.localUri ?: ""))
                    .setImageDurationMs(exportedDurationMs)
                    .build()
                EditedMediaItem.Builder(item)
                    .setFrameRate(24)
                    .setEffects(Effects(emptyList<AudioProcessor>(), videoEffects))
                    .build()
            }

            else -> {
                val bgUri = Uri.fromFile(preparedBgFile!!)
                val item = MediaItem.Builder()
                    .setUri(bgUri)
                    .setImageDurationMs(exportedDurationMs)
                    .build()
                EditedMediaItem.Builder(item)
                    .setFrameRate(24)
                    .setEffects(Effects(emptyList<AudioProcessor>(), videoEffects))
                    .build()
            }
        }

        val audioMediaItemBuilder = MediaItem.Builder().setUri(request.audioUri)
        if (safeAudioTrimStart > 0L || (request.audioTrimEndMs > safeAudioTrimStart + 500L)) {
            val audioClip = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(safeAudioTrimStart)
            if (request.audioTrimEndMs > safeAudioTrimStart + 500L) {
                audioClip.setEndPositionMs(effectiveAudioTrimEnd)
            }
            audioMediaItemBuilder.setClippingConfiguration(audioClip.build())
        }
        val audioEditedItem = EditedMediaItem.Builder(audioMediaItemBuilder.build())
            .setRemoveVideo(true)
            .build()

        val composition = Composition.Builder(
            listOf(
                EditedMediaItemSequence.Builder(listOf(videoEditedItem)).build(),
                EditedMediaItemSequence.Builder(listOf(audioEditedItem)).build()
            )
        ).build()

        val result = withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine<Result<ExportOutcome>> { continuation ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            activeTransformer = null
                            preparedBgFile?.delete()
                            if (continuation.isActive) {
                                continuation.resume(
                                    Result.success(
                                        ExportOutcome(
                                            outputFile = outputFile,
                                            durationMs = durationUs / 1000L,
                                            resolutionLabel = resolutionLabel,
                                            fileSizeBytes = outputFile.length()
                                        )
                                    )
                                )
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            activeTransformer = null
                            preparedBgFile?.delete()
                            outputFile.delete()
                            if (continuation.isActive) {
                                continuation.resume(Result.failure(exportException))
                            }
                        }
                    })
                    .build()

                activeTransformer = transformer
                continuation.invokeOnCancellation {
                    transformer.cancel()
                    activeTransformer = null
                    preparedBgFile?.delete()
                }
                transformer.start(composition, outputFile.absolutePath)

                // Poll progress smoothly
                val holder = ProgressHolder()
                val progressRunnable = object : Runnable {
                    override fun run() {
                        val active = activeTransformer ?: return
                        val state = active.getProgress(holder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress.coerceIn(0, 99))
                        }
                        if (activeTransformer != null) {
                            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this, 250)
                        }
                    }
                }
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(progressRunnable, 250)
            }
        }
        if (result.isSuccess) onProgress(100)
        return result
    }

    private fun renderBackgroundToPng(
        bg: BackgroundAsset,
        width: Int,
        height: Int
    ): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (bg.drawableRes != null) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, bg.drawableRes, opts)
            opts.inSampleSize = calculateInSampleSize(opts, width, height)
            opts.inJustDecodeBounds = false
            val src = BitmapFactory.decodeResource(context.resources, bg.drawableRes, opts)
            if (src != null) {
                val srcRatio = src.width.toFloat() / src.height.toFloat()
                val dstRatio = width.toFloat() / height.toFloat()
                val srcRect = if (srcRatio > dstRatio) {
                    val cropW = (src.height * dstRatio).toInt()
                    val x = (src.width - cropW) / 2
                    Rect(x, 0, x + cropW, src.height)
                } else {
                    val cropH = (src.width / dstRatio).toInt()
                    val y = (src.height - cropH) / 2
                    Rect(0, y, src.width, y + cropH)
                }
                canvas.drawBitmap(src, srcRect, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
                src.recycle()
            }
            // Subtle dark vignette for legible Urdu typography
            val scrim = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(
                        Color.argb(120, 4, 14, 12),
                        Color.argb(75, 4, 14, 12),
                        Color.argb(155, 4, 14, 12)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrim)
        } else {
            val colors = bg.sceneColors.ifEmpty { listOf(0xFF041411L, 0xFF0D3A30L, 0xFF061512L) }
                .map { it.toInt() }.toIntArray()
            val paint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width * 0.4f, height.toFloat(),
                    colors, null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

            val rng = Random(bg.id.hashCode())
            when (bg.sceneEffect) {
                "stars" -> {
                    val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    repeat(110) {
                        starPaint.color = Color.argb(rng.nextInt(80, 220), 245, 232, 198)
                        canvas.drawCircle(
                            rng.nextFloat() * width,
                            rng.nextFloat() * height * 0.85f,
                            rng.nextFloat() * 2.6f + 0.8f,
                            starPaint
                        )
                    }
                }
                "rain" -> {
                    val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(55, 200, 225, 240)
                        strokeWidth = 1.8f
                    }
                    repeat(85) {
                        val x = rng.nextFloat() * width
                        val y = rng.nextFloat() * height
                        canvas.drawLine(x, y, x - 6f, y + rng.nextFloat() * 48f + 24f, rainPaint)
                    }
                }
                "glow", "mist" -> {
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (bg.sceneEffect == "glow") {
                            Color.argb(40, 229, 191, 115)
                        } else {
                            Color.argb(38, 124, 232, 199)
                        }
                    }
                    canvas.drawCircle(width * 0.5f, height * 0.35f, width * 0.42f, glowPaint)
                    glowPaint.alpha = 20
                    canvas.drawCircle(width * 0.5f, height * 0.35f, width * 0.65f, glowPaint)
                }
            }
        }

        val file = File(context.cacheDir, "bg_${bg.id}_${width}x${height}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        return file
    }

    private fun calculateInSampleSize(opts: BitmapFactory.Options, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (opts.outHeight > reqH || opts.outWidth > reqW) {
            val halfH = opts.outHeight / 2
            val halfW = opts.outWidth / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    companion object {
        suspend fun saveToGallery(context: Context, sourceFile: File, title: String): Result<Uri> =
            withContext(Dispatchers.IO) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, "${title.replace(" ", "_")}_${System.currentTimeMillis()}.mp4")
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Tarjuma Studio")
                            put(MediaStore.Video.Media.IS_PENDING, 1)
                        }
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore entry."))

                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Video.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    }
                    Result.success(uri)
                } catch (t: Throwable) {
                    Result.failure(t)
                }
            }

        fun shareVideo(context: Context, file: File, title: String) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "$title\n${QuranSurahCatalog.TRANSLATION_AUTHOR} • Voice: ${QuranSurahCatalog.NARRATOR_NAME}\nCreated with Tarjuma Studio"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Islamic Video"))
        }
    }
}

/**
 * Dynamic BitmapOverlay caching rendered frames by active caption ID to keep RAM & CPU usage minimal
 * while delivering authentic RTL Nastaliq Urdu ligatures via Android StaticLayout.
 */
@UnstableApi
private class UrduCaptionBitmapOverlay(
    private val context: Context,
    private val width: Int,
    private val height: Int,
    private val surahNumber: Int,
    private val captions: List<CaptionSegmentEntity>,
    private val captionStyle: CaptionStyleEntity,
    private val headingStyle: SurahHeadingStyleEntity,
    private val showCaptions: Boolean,
    private val showHeading: Boolean,
    private val captionTimeOffsetMs: Long,
    private val typeface: Typeface
) : BitmapOverlay() {

    private var cachedKey: String = "__init__"
    private var cachedBitmap: Bitmap? = null

    private val urduPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = captionStyle.colorArgb.toInt()
        this.typeface = this@UrduCaptionBitmapOverlay.typeface
        textSize = (captionStyle.fontSizeSp * (width / 360f)).coerceIn(32f, 130f)
        if (captionStyle.showShadow) {
            setShadowLayer(10f, 0f, 3f, Color.argb(200, 0, 0, 0))
        }
    }

    private val attributionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 240, 235, 220)
        textSize = (10f * (width / 360f))
        textAlign = Paint.Align.CENTER
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = (presentationTimeUs / 1000L) + captionTimeOffsetMs - captionStyle.syncOffsetMs
        val activeCaption = if (showCaptions && timeMs >= 0L) {
            captions.firstOrNull { timeMs in it.startMs..it.endMs }
        } else null
        val key = "${activeCaption?.id}_${activeCaption?.urduText}_${captionStyle.presetId}_${captionStyle.boxStyle}_${captionStyle.colorArgb}_${captionStyle.secondaryColorArgb}_${captionStyle.accentColorArgb}_${captionStyle.boxColorArgb}_${captionStyle.outlineWidth}_${captionStyle.syncOffsetMs}_${captionStyle.positionFractionX}_${captionStyle.positionFractionY}_${headingStyle.presetId}_${headingStyle.fontSizeSp}_${headingStyle.primaryColorArgb}_${headingStyle.positionFractionX}_${headingStyle.positionFractionY}_${showHeading}"

        if (key == cachedKey && cachedBitmap != null) {
            return cachedBitmap!!
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Authentic Arabic Calligraphy Surah Heading with gradient, outline, shadow/glow & Islamic ornament
        if (showHeading && captionStyle.showSurahHeader) {
            ArabicHeadingBitmapDrawer.drawOnCanvas(
                context = context,
                canvas = canvas,
                width = width,
                height = height,
                surahNumber = surahNumber,
                headingStyle = headingStyle
            )
        }

        // Active Styled Urdu Caption (supports all 1,280 presets)
        if (activeCaption != null && activeCaption.urduText.isNotBlank()) {
            UrduCaptionBitmapDrawer.drawOnCanvas(
                canvas = canvas,
                width = width,
                height = height,
                text = activeCaption.urduText,
                captionStyle = captionStyle,
                typeface = typeface
            )
        }

        // Discreet bottom attribution line
        canvas.drawText(
            QuranSurahCatalog.TRANSLATION_AUTHOR,
            width / 2f,
            height * 0.93f,
            attributionPaint
        )

        cachedBitmap?.recycle()
        cachedBitmap = bitmap
        cachedKey = key
        return bitmap
    }
}
