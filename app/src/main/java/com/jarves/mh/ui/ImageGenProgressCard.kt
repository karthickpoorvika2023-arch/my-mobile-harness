package com.jarves.mh.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Contextual metadata supplied by chat screens (such as ChatGptScreen) to inline generated images
 * so they render the ChatGPT-style original-photo badge, quick Share overlay, Copy / Like / Dislike
 * / More (⋮) action row, and full Time + Date + Year timestamp.
 */
data class MarkdownImageContextMeta(
    val originalSourceFile: File? = null,
    val onPreviewOriginal: ((File) -> Unit)? = null,
    val timestampMillis: Long? = null,
    val reaction: String? = null, // "like" | "dislike" | null
    val onSetReaction: ((String?) -> Unit)? = null,
    val promptText: String? = null,
    val onRefineImage: ((File) -> Unit)? = null,
    val onRegenerate: (() -> Unit)? = null,
    val onBranchInNewChat: (() -> Unit)? = null,
)

val LocalMarkdownImageMeta = compositionLocalOf<MarkdownImageContextMeta?> { null }

/**
 * Formats a timestamp with mandatory Month, Date, Year, and Time (e.g. "Dec 28, 2026 · 10:46 PM").
 */
fun formatFullImageTimestamp(millis: Long): String =
    SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(millis))

/**
 * Formats a relative timestamp for the 3-dot popup menu header matching ChatGPT:
 * - Today -> "Today, 10:46 PM"
 * - Yesterday -> "Yesterday, 10:46 PM"
 * - Older -> "Dec 25, 2026, 10:46 PM"
 */
fun formatRelativeMenuTimestamp(millis: Long): String {
    val timeOnly = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = millis }
    val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
    val dayDiff = if (sameYear) {
        nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR)
    } else {
        val nowDay = nowCal.clone() as Calendar
        nowDay.set(Calendar.HOUR_OF_DAY, 0)
        nowDay.set(Calendar.MINUTE, 0)
        nowDay.set(Calendar.SECOND, 0)
        nowDay.set(Calendar.MILLISECOND, 0)
        val tgtDay = targetCal.clone() as Calendar
        tgtDay.set(Calendar.HOUR_OF_DAY, 0)
        tgtDay.set(Calendar.MINUTE, 0)
        tgtDay.set(Calendar.SECOND, 0)
        tgtDay.set(Calendar.MILLISECOND, 0)
        ((nowDay.timeInMillis - tgtDay.timeInMillis) / 86_400_000L).toInt()
    }
    return when (dayDiff) {
        0 -> "Today, $timeOnly"
        1 -> "Yesterday, $timeOnly"
        else -> SimpleDateFormat("MMM d, yyyy, h:mm a", Locale.getDefault()).format(Date(millis))
    }
}

/**
 * Detects whether a runtime status label indicates image generation tooling is running.
 */
fun isImageGenToolStatus(status: String?): Boolean {
    if (status.isNullOrBlank()) return false
    val s = status.lowercase(Locale.ROOT)
    return s.contains("image") ||
        s.contains("imagen") ||
        s.contains("banana") ||
        s.contains("draw") ||
        s.contains("render") ||
        s.contains("dalle") ||
        s.contains("photo") ||
        s.contains("picture")
}

/**
 * Heuristic check to detect image generation / image edit requests in both Images Hub
 * and normal chat conversations (English, Tamil, and Tanglish).
 */
fun isImageGenerationPrompt(text: String, hasImageAttachment: Boolean): Boolean {
    val clean = text.trim()
    if (clean.isEmpty()) return false
    if (clean.contains("[FAST_IMAGE_GEN]")) return true
    val lower = clean.lowercase(Locale.ROOT)
    val strongKeywords = listOf(
        "generate image",
        "generate a image",
        "generate an image",
        "create image",
        "create an image",
        "make an image",
        "make image",
        "draw a ",
        "draw an ",
        "draw me",
        "generate photo",
        "create photo",
        "edit this image",
        "edit image",
        "edit selected area",
        "change background",
        "remove background",
        "remove glasses",
        "remove sunglasses",
        "face match",
        "image-generator",
        "portrait of",
        "retro 80s",
        "1980s",
        "1990s",
        "90s photo",
        "80s photo",
        "wallpaper",
        "poster",
        "logo design",
        "avatar",
        "sticker",
        "illustration",
        "cartoon",
        "anime style",
        "படம் உருவாக்கு",
        "படம் போடு",
        "போட்டோ எடிட்",
        "போட்டோ மாற்று",
        "இமேஜ் ஜெனரேட்",
        "இமேஜ் உருவாக்கு",
        "வரைந்து",
        "கண்ணாடி வேணாம்",
        "பேக்கிரவுண்ட் மாற்று",
    )
    if (strongKeywords.any { lower.contains(it) }) return true
    if (hasImageAttachment) {
        val editKeywords = listOf(
            "style", "retro", "vintage", "90s", "80s", "edit", "change", "remove", "replace",
            "background", "outfit", "dress", "glasses", "hair", "beard", "smile", "face",
            "portrait", "filter", "look like", "make me", "turn into", "convert",
            "மாற்று", "வேணாம்", "வைத்து", "மாதிரி", "ஃபேஸ்", "கண்ணாடி", "போட்டோ", "படம்", "கலர்",
        )
        if (editKeywords.any { lower.contains(it) }) return true
    }
    return false
}

/**
 * Computes a smooth, realistic asymptotic percentage (4%..96%) matching ChatGPT's pacing
 * (reaches ~48% around 15 seconds and gently slows without hitting 100% until finished).
 */
private fun computeDraftProgressPercent(elapsedSec: Long): Int {
    val t = elapsedSec.coerceAtLeast(0L).toInt()
    return when {
        t <= 3 -> 6 + t * 4            // 6% .. 18%
        t <= 15 -> 18 + ((t - 3) * 30) / 12 // 18% .. 48%
        t <= 35 -> 48 + ((t - 15) * 30) / 20 // 48% .. 78%
        t <= 75 -> 78 + ((t - 35) * 14) / 40 // 78% .. 92%
        else -> (92 + ((t - 75) / 15)).coerceAtMost(96)
    }
}

/**
 * Safely shares a generated image via Android's ACTION_SEND sheet.
 * Copies into cacheDir/camera/ when necessary so FileProvider always succeeds.
 */
fun shareGeneratedImage(
    context: Context,
    localFile: File?,
    bitmap: Bitmap?,
    filename: String,
    caption: String? = null,
) {
    val safeName = filename
        .substringAfterLast('/')
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .ifBlank { "mh-generated-${System.currentTimeMillis()}.png" }
    val shareDir = File(context.cacheDir, "camera").apply { mkdirs() }
    val targetFile = runCatching {
        val outFile = File(shareDir, safeName)
        when {
            localFile != null && localFile.isFile -> {
                localFile.copyTo(outFile, overwrite = true)
                outFile
            }
            bitmap != null -> {
                FileOutputStream(outFile).use { out ->
                    val format = if (safeName.endsWith(".jpg", true) || safeName.endsWith(".jpeg", true)) {
                        Bitmap.CompressFormat.JPEG
                    } else {
                        Bitmap.CompressFormat.PNG
                    }
                    bitmap.compress(format, 95, out)
                }
                outFile
            }
            else -> null
        }
    }.getOrNull()

    if (targetFile == null || !targetFile.isFile) {
        Toast.makeText(context, "Unable to share image", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val mime = when (targetFile.extension.lowercase(Locale.ROOT)) {
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            else -> "image/png"
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", targetFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            if (!caption.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share image"))
    }.onFailure {
        Toast.makeText(context, "Share failed", Toast.LENGTH_SHORT).show()
    }
}

/**
 * ChatGPT-style animated image generation progress card:
 * - Phase 1 (0–3s): "Creating image" soft shimmer placeholder card.
 * - Phase 2 (4s+): "Making the first draft" + live seconds counter + animated pulsing blue halftone
 *   dot matrix fading gracefully left-to-right + floating rounded percentage pill (e.g. "48%").
 */
@Composable
fun ImageGenerationProgressCard(
    elapsedSeconds: Long,
    statusHint: String? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val showDotMatrix = elapsedSeconds >= 3L
    val targetPercent = computeDraftProgressPercent(elapsedSeconds)
    val smoothPercent by animateIntAsState(
        targetValue = targetPercent,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "img_gen_percent",
    )
    val elapsedLabel = if (elapsedSeconds >= 60L) {
        "${elapsedSeconds / 60L}m ${elapsedSeconds % 60L}s"
    } else {
        "${elapsedSeconds}s"
    }

    val infinite = rememberInfiniteTransition(label = "img_gen_halftone")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val shimmerOffset by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )

    val dotColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF3B82F6)
    val cardBg = if (isDark) Color(0xFF1A1D24) else Color(0xFFECEEEF)
    val pillBg = if (isDark) Color(0xFF1F2937).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val pillText = if (isDark) Color(0xFFE5E7EB) else Color(0xFF4B5563)
    val headerTextColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF6B7280)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showDotMatrix) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Making the first draft",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = headerTextColor,
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = 0.55f + 0.45f * (0.5f + 0.5f * sin(wavePhase)))),
                )
                Text(
                    text = elapsedLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = dotColor,
                )
            }
        }

        val cardModifier = Modifier
            .fillMaxWidth(if (showDotMatrix) 0.78f else 0.94f)
            .widthIn(min = 210.dp, max = 330.dp)
            .aspectRatio(if (showDotMatrix) 0.76f else 1.18f)
            .clip(RoundedCornerShape(22.dp))

        if (!showDotMatrix) {
            // Phase 1: "Creating image" shimmer placeholder matching Screenshot 2
            Box(
                modifier = cardModifier.background(cardBg),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerX = w * shimmerOffset
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f),
                                Color.Transparent,
                            ),
                            start = Offset(centerX - w * 0.45f, 0f),
                            end = Offset(centerX + w * 0.45f, h),
                        ),
                    )
                    // Subtle dot preview fading in
                    val cols = 16
                    val rows = 14
                    val spacingX = w / (cols + 1)
                    val spacingY = h / (rows + 1)
                    for (r in 1..rows) {
                        for (c in 1..cols) {
                            val nx = c.toFloat() / cols
                            val ny = r.toFloat() / rows
                            val alpha = (0.04f + 0.06f * (0.5f + 0.5f * sin(wavePhase + nx * 4f + ny * 2f)))
                            drawCircle(
                                color = dotColor.copy(alpha = alpha),
                                radius = (spacingX * 0.14f),
                                center = Offset(c * spacingX, r * spacingY),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Creating image",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color.White.copy(alpha = 0.88f) else Color.White,
                    )
                    Text(
                        text = elapsedLabel,
                        fontSize = 12.sp,
                        color = if (isDark) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        } else {
            // Phase 2: Pulsing blue halftone dot matrix matching Screenshot 1
            Box(
                modifier = cardModifier.background(
                    if (isDark) Color(0xFF0F131A) else Color.White,
                ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 18
                    val rows = 23
                    val padX = size.width * 0.03f
                    val padY = size.height * 0.03f
                    val stepX = (size.width - padX * 2f) / (cols - 1).coerceAtLeast(1)
                    val stepY = (size.height - padY * 2f) / (rows - 1).coerceAtLeast(1)
                    val maxRadius = minOf(stepX, stepY) * 0.28f

                    for (r in 0 until rows) {
                        val ny = r.toFloat() / (rows - 1).coerceAtLeast(1)
                        val cy = padY + r * stepY
                        // Gentle vertical fade near top/bottom edges
                        val vEdge = (sin(ny * PI).toFloat()).coerceIn(0.32f, 1f).pow(0.45f)
                        for (c in 0 until cols) {
                            val nx = c.toFloat() / (cols - 1).coerceAtLeast(1)
                            val cx = padX + c * stepX

                            // Left-to-right halftone fade (dense & bright on left, delicate fade to right)
                            val rightFade = (1f - nx).coerceIn(0f, 1f).pow(1.05f)
                            // Smooth organic wave sweeping diagonally across the dot grid
                            val wave1 = 0.5f + 0.5f * sin(wavePhase - nx * 4.4f - ny * 2.1f)
                            val wave2 = 0.5f + 0.5f * cos(wavePhase * 0.85f + ny * 3.6f - nx * 2.5f)
                            val pulse = 0.58f + 0.42f * (wave1 * 0.65f + wave2 * 0.35f)

                            // Soft shimmer band sweeping horizontally
                            val distToShimmer = kotlin.math.abs(nx - shimmerOffset)
                            val shimmerBoost = (1f - (distToShimmer / 0.28f)).coerceIn(0f, 1f) * 0.28f

                            // Round corners mask subtly
                            val dxCorner = maxOf(0f, kotlin.math.abs(nx - 0.5f) - 0.36f)
                            val dyCorner = maxOf(0f, kotlin.math.abs(ny - 0.5f) - 0.38f)
                            if (dxCorner * dxCorner + dyCorner * dyCorner > 0.032f) continue

                            val radius = maxRadius * (0.28f + 0.72f * (0.25f + 0.75f * rightFade)) * (0.68f + 0.32f * pulse + shimmerBoost * 0.45f)
                            val alpha = ((0.14f + 0.84f * rightFade) * vEdge * (0.62f + 0.38f * pulse) + shimmerBoost * rightFade)
                                .coerceIn(0.05f, 0.96f)

                            drawCircle(
                                color = dotColor.copy(alpha = alpha),
                                radius = radius.coerceAtLeast(1.1f),
                                center = Offset(cx, cy),
                            )
                        }
                    }
                }

                // Floating percentage pill at bottom-right matching Screenshot 1
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pillBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp)
                        .border(0.8.dp, pillBorder, RoundedCornerShape(999.dp)),
                ) {
                    Text(
                        text = "$smoothPercent%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = pillText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (!statusHint.isNullOrBlank() && isImageGenToolStatus(statusHint)) {
            Spacer(Modifier.height(0.dp))
            Text(
                text = "🎨 $statusHint",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }
    }
}
