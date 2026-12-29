package com.jarves.mh.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.Base64
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jarves.mh.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Payload emitted when a user taps Generate on a masked region inside the fullscreen image viewer. */
data class ImageGenerativeEditRequest(
    val sourceFile: File,
    val maskFile: File,
    val prompt: String,
    val voiceAudioFile: File? = null,
    val referenceImageFile: File? = null,
    val referenceImageUrl: String? = null,
)

/** Optional handler provided by ChatGPT / chat screens to receive AI inpainting/replace requests. */
val LocalImageGenerativeEditHandler = compositionLocalOf<((ImageGenerativeEditRequest) -> Unit)?>(defaultFactory = { null })

/**
 * Photoshop-grade on-device AI Object Selection using Google ML Kit Subject Segmentation.
 * Crops to the user's dragged box (with 12% context padding), runs ML Kit neural foreground segmentation,
 * maps the exact pixel-level confidence mask back to the grid, and keeps the primary object inside the box.
 * Returns null if Play Services model is still downloading or unavailable (caller falls back to objectSelectBox).
 */
private suspend fun segmentObjectWithMlKit(
    segmenter: SubjectSegmenter,
    sourceBitmap: Bitmap,
    grid: SelectionPixelGrid,
    x0: Int,
    y0: Int,
    x1: Int,
    y1: Int,
    existing: BooleanArray?,
    addToExisting: Boolean = true,
): BooleanArray? {
    val gw = grid.width
    val gh = grid.height
    val bw = sourceBitmap.width
    val bh = sourceBitmap.height
    val gLeft = min(x0, x1).coerceIn(0, gw - 1)
    val gRight = max(x0, x1).coerceIn(0, gw - 1)
    val gTop = min(y0, y1).coerceIn(0, gh - 1)
    val gBottom = max(y0, y1).coerceIn(0, gh - 1)
    val boxGw = gRight - gLeft + 1
    val boxGh = gBottom - gTop + 1
    if (boxGw < 3 || boxGh < 3) return null

    // Map grid box to full-resolution bitmap coordinates with 12% padding for clean neural context.
    val padX = ((boxGw * 0.12f) * bw / gw.toFloat()).roundToInt()
    val padY = ((boxGh * 0.12f) * bh / gh.toFloat()).roundToInt()
    val srcLeft = ((gLeft.toFloat() / gw) * bw).roundToInt().coerceIn(0, bw - 1)
    val srcRight = (((gRight + 1).toFloat() / gw) * bw).roundToInt().coerceIn(srcLeft + 1, bw)
    val srcTop = ((gTop.toFloat() / gh) * bh).roundToInt().coerceIn(0, bh - 1)
    val srcBottom = (((gBottom + 1).toFloat() / gh) * bh).roundToInt().coerceIn(srcTop + 1, bh)

    val cropLeft = (srcLeft - padX).coerceAtLeast(0)
    val cropTop = (srcTop - padY).coerceAtLeast(0)
    val cropRight = (srcRight + padX).coerceAtMost(bw)
    val cropBottom = (srcBottom + padY).coerceAtMost(bh)
    val cropW = (cropRight - cropLeft).coerceAtLeast(1)
    val cropH = (cropBottom - cropTop).coerceAtLeast(1)

    val cropBmp = withContext(Dispatchers.Default) {
        runCatching { Bitmap.createBitmap(sourceBitmap, cropLeft, cropTop, cropW, cropH) }.getOrNull()
    } ?: return null

    val confArray: FloatArray = try {
        suspendCancellableCoroutine { cont ->
            val input = InputImage.fromBitmap(cropBmp, 0)
            segmenter.process(input)
                .addOnSuccessListener { result ->
                    val buf = result.foregroundConfidenceMask
                    if (buf != null && buf.remaining() >= cropW * cropH) {
                        val arr = FloatArray(cropW * cropH)
                        buf.rewind()
                        buf.get(arr)
                        if (cont.isActive) cont.resume(arr)
                    } else {
                        if (cont.isActive) cont.resume(FloatArray(0))
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(FloatArray(0))
                }
        }
    } finally {
        if (!cropBmp.isRecycled) cropBmp.recycle()
    }

    if (confArray.size < cropW * cropH) return null

    return withContext(Dispatchers.Default) {
        // Sample the ML Kit neural confidence mask strictly inside the user's dragged box.
        val localSize = boxGw * boxGh
        val rawMask = BooleanArray(localSize)
        var rawCount = 0
        for (ly in 0 until boxGh) {
            val gy = gTop + ly
            val sy = (((gy + 0.5f) / gh) * bh).toInt().coerceIn(cropTop, cropBottom - 1) - cropTop
            val cropRow = sy * cropW
            val lRow = ly * boxGw
            for (lx in 0 until boxGw) {
                val gx = gLeft + lx
                val sx = (((gx + 0.5f) / gw) * bw).toInt().coerceIn(cropLeft, cropRight - 1) - cropLeft
                if (confArray[cropRow + sx] >= 0.45f) {
                    rawMask[lRow + lx] = true
                    rawCount++
                }
            }
        }
        if (rawCount < max(8, (localSize * 0.02f).toInt())) return@withContext null

        // Keep the primary subject component overlapping the box center (or largest component).
        val labels = IntArray(localSize)
        val compSizes = ArrayList<Int>().apply { add(0) }
        val compCenterHits = ArrayList<Int>().apply { add(0) }
        val queue = ArrayDeque<Int>()
        val cX0 = (boxGw * 0.3f).toInt()
        val cX1 = (boxGw * 0.7f).toInt()
        val cY0 = (boxGh * 0.3f).toInt()
        val cY1 = (boxGh * 0.7f).toInt()
        for (idx in 0 until localSize) {
            if (!rawMask[idx] || labels[idx] != 0) continue
            val lbl = compSizes.size
            var size = 0
            var centerHits = 0
            labels[idx] = lbl
            queue.add(idx)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                size++
                val cx = cur % boxGw
                val cy = cur / boxGw
                if (cx in cX0..cX1 && cy in cY0..cY1) centerHits++
                if (cx > 0 && rawMask[cur - 1] && labels[cur - 1] == 0) {
                    labels[cur - 1] = lbl
                    queue.add(cur - 1)
                }
                if (cx + 1 < boxGw && rawMask[cur + 1] && labels[cur + 1] == 0) {
                    labels[cur + 1] = lbl
                    queue.add(cur + 1)
                }
                if (cy > 0 && rawMask[cur - boxGw] && labels[cur - boxGw] == 0) {
                    labels[cur - boxGw] = lbl
                    queue.add(cur - boxGw)
                }
                if (cy + 1 < boxGh && rawMask[cur + boxGw] && labels[cur + boxGw] == 0) {
                    labels[cur + boxGw] = lbl
                    queue.add(cur + boxGw)
                }
            }
            compSizes.add(size)
            compCenterHits.add(centerHits)
        }
        var bestLabel = 1
        var bestScore = -1
        for (lbl in 1 until compSizes.size) {
            val score = compCenterHits[lbl] * 4 + compSizes[lbl]
            if (score > bestScore) {
                bestScore = score
                bestLabel = lbl
            }
        }
        val minKeep = max(12, (compSizes[bestLabel] * 0.15f).toInt())
        val cleaned = BooleanArray(localSize)
        for (idx in 0 until localSize) {
            val lbl = labels[idx]
            if (lbl == bestLabel || (lbl > 0 && compSizes[lbl] >= minKeep && compCenterHits[lbl] > 0)) {
                cleaned[idx] = true
            }
        }

        val out = if (addToExisting && existing != null && existing.size == gw * gh) {
            existing.copyOf()
        } else {
            BooleanArray(gw * gh)
        }
        for (ly in 0 until boxGh) {
            val imgRow = (gTop + ly) * gw + gLeft
            val lRow = ly * boxGw
            for (lx in 0 until boxGw) {
                if (cleaned[lRow + lx]) out[imgRow + lx] = true
            }
        }
        out
    }
}

/** Shared helper to download direct image URLs or resolve og:image/twitter:image from Pinterest/Behance/web links. */
internal fun downloadSharedImageUrl(context: Context, rawUrl: String): Triple<File, ImageBitmap, String>? {
    val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
    fun fetchBytes(urlStr: String, maxBytes: Long = 15L * 1024L * 1024L): Pair<String, ByteArray>? {
        var current = urlStr
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return null
                    current = if (loc.startsWith("http", true)) loc else URL(URL(current), loc).toString()
                    return@repeat
                }
                if (code !in 200..299) return null
                val cType = conn.contentType.orEmpty().lowercase()
                val out = java.io.ByteArrayOutputStream()
                var total = 0L
                conn.inputStream.buffered().use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > maxBytes) return null
                        out.write(buf, 0, n)
                    }
                }
                return cType to out.toByteArray()
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    val fetched = fetchBytes(rawUrl) ?: return null
    val (cType, bytes) = fetched
    if (cType.startsWith("image/")) {
        val ext = when {
            cType.contains("png") -> "png"
            cType.contains("webp") -> "webp"
            else -> "jpg"
        }
        val dest = File(dir, "ref_share_${System.currentTimeMillis()}.$ext")
        dest.writeBytes(bytes)
        val bmp = BitmapFactory.decodeFile(dest.absolutePath)
        return if (bmp != null) Triple(dest, bmp.asImageBitmap(), rawUrl) else {
            dest.delete()
            null
        }
    }
    val html = bytes.toString(Charsets.UTF_8)
    val metaRegex = Regex(
        """<meta[^>]+(?:property|name)=["'](?:og:image|twitter:image)["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    val altMetaRegex = Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:image|twitter:image)["']""",
        RegexOption.IGNORE_CASE,
    )
    val rawImgUrl = (metaRegex.find(html)?.groupValues?.getOrNull(1)
        ?: altMetaRegex.find(html)?.groupValues?.getOrNull(1))
        ?.replace("&amp;", "&")
        ?.trim()
        ?.takeIf { it.startsWith("http", ignoreCase = true) }
        ?: return null
    val imgBytes = fetchBytes(rawImgUrl)?.second ?: return null
    val ext = if (rawImgUrl.contains(".png", true)) "png" else if (rawImgUrl.contains(".webp", true)) "webp" else "jpg"
    val dest = File(dir, "ref_share_${System.currentTimeMillis()}.$ext")
    dest.writeBytes(imgBytes)
    val bmp = BitmapFactory.decodeFile(dest.absolutePath)
    return if (bmp != null) Triple(dest, bmp.asImageBitmap(), rawUrl) else {
        dest.delete()
        null
    }
}

/** Routes incoming Android shares (Pinterest / gallery) directly into the open Magic Image Editor instead of showing the global share chooser. */
internal object ImageMagicShareBridge {
    @Volatile
    var activeHandler: ((uris: List<Uri>, text: String?) -> Unit)? = null
}

internal enum class MagicSelectionTool {
    NONE,
    MAGIC_WAND,
    OBJECT_SELECT,
    BRUSH_ADD,
    BRUSH_ERASE,
}

/** Pure ARGB grid container used for fast, unit-testable Magic Wand & Object Selection. */
internal class SelectionPixelGrid(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
)

private fun colorDistance(c1: Int, c2: Int): Float {
    val r1 = (c1 shr 16) and 0xFF
    val r2 = (c2 shr 16) and 0xFF
    val dr = r1 - r2
    val dg = ((c1 shr 8) and 0xFF) - ((c2 shr 8) and 0xFF)
    val db = (c1 and 0xFF) - (c2 and 0xFF)
    val rMean = (r1 + r2) * 0.5f
    val wr = 2f + rMean / 256f
    val wg = 4f
    val wb = 2f + (255f - rMean) / 256f
    return sqrt(wr * dr * dr + wg * dg * dg + wb * db * db) * 0.58f
}

/**
 * Photoshop-style Magic Wand flood-fill selection.
 * Returns a new BooleanArray mask with the connected similar-color region selected.
 */
internal fun magicWandSelect(
    grid: SelectionPixelGrid,
    seedX: Int,
    seedY: Int,
    tolerance: Float,
    existing: BooleanArray? = null,
    addToExisting: Boolean = true,
): BooleanArray {
    val w = grid.width
    val h = grid.height
    val out = if (addToExisting && existing != null && existing.size == w * h) {
        existing.copyOf()
    } else {
        BooleanArray(w * h)
    }
    if (seedX !in 0 until w || seedY !in 0 until h) return out

    val seedIdx = seedY * w + seedX
    val seedColor = grid.pixels[seedIdx]
    val maxDist = tolerance.coerceIn(5f, 160f) * 2.1f
    val visited = BooleanArray(w * h)
    val queue = ArrayDeque<Int>()
    visited[seedIdx] = true
    out[seedIdx] = true
    queue.add(seedIdx)

    while (queue.isNotEmpty()) {
        val idx = queue.removeFirst()
        val x = idx % w
        val y = idx / w
        if (x > 0) {
            val n = idx - 1
            if (!visited[n] && colorDistance(grid.pixels[n], seedColor) <= maxDist) {
                visited[n] = true
                out[n] = true
                queue.add(n)
            }
        }
        if (x + 1 < w) {
            val n = idx + 1
            if (!visited[n] && colorDistance(grid.pixels[n], seedColor) <= maxDist) {
                visited[n] = true
                out[n] = true
                queue.add(n)
            }
        }
        if (y > 0) {
            val n = idx - w
            if (!visited[n] && colorDistance(grid.pixels[n], seedColor) <= maxDist) {
                visited[n] = true
                out[n] = true
                queue.add(n)
            }
        }
        if (y + 1 < h) {
            val n = idx + w
            if (!visited[n] && colorDistance(grid.pixels[n], seedColor) <= maxDist) {
                visited[n] = true
                out[n] = true
                queue.add(n)
            }
        }
    }
    return out
}

/**
 * Smart Object Selection inside a user-dragged bounding box:
 * samples the box perimeter as background colors and selects the contrasting foreground object
 * inside the box, with a gentle morphological smooth pass and elliptical fallback.
 */
internal fun objectSelectBox(
    grid: SelectionPixelGrid,
    x0: Int,
    y0: Int,
    x1: Int,
    y1: Int,
    existing: BooleanArray? = null,
    addToExisting: Boolean = true,
): BooleanArray {
    val w = grid.width
    val h = grid.height
    val out = if (addToExisting && existing != null && existing.size == w * h) {
        existing.copyOf()
    } else {
        BooleanArray(w * h)
    }
    val left = min(x0, x1).coerceIn(0, w - 1)
    val right = max(x0, x1).coerceIn(0, w - 1)
    val top = min(y0, y1).coerceIn(0, h - 1)
    val bottom = max(y0, y1).coerceIn(0, h - 1)
    val boxW = right - left + 1
    val boxH = bottom - top + 1
    if (boxW < 4 || boxH < 4) return out

    // 1) Collect background swatches from the 2px outer ring of the dragged box
    //    AND foreground swatches from the center 32%x32% region of the box (GrabCut-inspired).
    val stepX = max(1, boxW / 14)
    val stepY = max(1, boxH / 14)
    val borderColors = ArrayList<Int>(96)
    for (ring in 0..1) {
        val t = (top + ring).coerceAtMost(bottom)
        val b = (bottom - ring).coerceAtLeast(top)
        val l = (left + ring).coerceAtMost(right)
        val r = (right - ring).coerceAtLeast(left)
        var bx = l
        while (bx <= r) {
            borderColors += grid.pixels[t * w + bx]
            borderColors += grid.pixels[b * w + bx]
            bx += stepX
        }
        var by = t
        while (by <= b) {
            borderColors += grid.pixels[by * w + l]
            borderColors += grid.pixels[by * w + r]
            by += stepY
        }
    }

    fun quantize(colors: List<Int>, maxSwatches: Int, minDist: Float): ArrayList<Int> {
        val swatches = ArrayList<Int>(maxSwatches)
        for (c in colors) {
            if (swatches.size >= maxSwatches) break
            if (swatches.none { colorDistance(c, it) < minDist }) swatches += c
        }
        return swatches
    }

    var bgSwatches = quantize(borderColors, 24, 20f)
    val centerColors = ArrayList<Int>(96)
    val cTop = top + (boxH * 0.34f).roundToInt()
    val cBottom = top + (boxH * 0.66f).roundToInt()
    val cLeft = left + (boxW * 0.34f).roundToInt()
    val cRight = left + (boxW * 0.66f).roundToInt()
    val cStepX = max(1, (cRight - cLeft) / 8)
    val cStepY = max(1, (cBottom - cTop) / 8)
    var cySample = cTop
    while (cySample <= cBottom) {
        var cxSample = cLeft
        while (cxSample <= cRight) {
            centerColors += grid.pixels[cySample * w + cxSample]
            cxSample += cStepX
        }
        cySample += cStepY
    }
    var fgSwatches = quantize(centerColors, 24, 18f)

    // Estimate background variance so uniform wood/table grain never leaks speckles.
    val spreads = FloatArray(bgSwatches.size)
    for (i in bgSwatches.indices) {
        var nearest = Float.MAX_VALUE
        for (j in bgSwatches.indices) {
            if (i == j) continue
            val d = colorDistance(bgSwatches[i], bgSwatches[j])
            if (d < nearest) nearest = d
        }
        spreads[i] = if (nearest == Float.MAX_VALUE) 0f else nearest
    }
    spreads.sort()
    val medianSpread = if (spreads.isEmpty()) 0f else spreads[spreads.size / 2]
    val bgOnlyThreshold = (medianSpread * 1.25f + 22f).coerceIn(28f, 68f)

    // 2) Two-pass GrabCut-style color scoring strictly following the object silhouette.
    val localSize = boxW * boxH
    var fg = BooleanArray(localSize)
    val edgeMarginX = max(1, (boxW * 0.03f).roundToInt())
    val edgeMarginY = max(1, (boxH * 0.03f).roundToInt())

    fun scorePass(fgWeight: Float, bias: Float): Int {
        var count = 0
        for (ly in 0 until boxH) {
            val imgRow = (top + ly) * w + left
            val lRow = ly * boxW
            val nearBorder = ly < edgeMarginY || ly >= boxH - edgeMarginY
            for (lx in 0 until boxW) {
                val c = grid.pixels[imgRow + lx]
                var dBg = Float.MAX_VALUE
                for (i in bgSwatches.indices) {
                    val d = colorDistance(c, bgSwatches[i])
                    if (d < dBg) dBg = d
                }
                var dFg = Float.MAX_VALUE
                for (i in fgSwatches.indices) {
                    val d = colorDistance(c, fgSwatches[i])
                    if (d < dFg) dFg = d
                }
                val edgePenalty = if (nearBorder || lx < edgeMarginX || lx >= boxW - edgeMarginX) 10f else 0f
                val isForeground = (dBg - dFg * fgWeight - edgePenalty) > bias || dBg > bgOnlyThreshold * 1.45f
                fg[lRow + lx] = isForeground
                if (isForeground) count++
            }
        }
        return count
    }

    scorePass(fgWeight = 0.85f, bias = 6f)

    // Refine foreground/background swatches once from the initial contour for tight shape lock.
    val refinedFg = ArrayList<Int>(160)
    val refinedBg = ArrayList<Int>(160)
    val rStepY = max(1, boxH / 16)
    val rStepX = max(1, boxW / 16)
    var ry = 0
    while (ry < boxH) {
        var rx = 0
        while (rx < boxW) {
            val px = grid.pixels[(top + ry) * w + (left + rx)]
            if (fg[ry * boxW + rx]) refinedFg += px else refinedBg += px
            rx += rStepX
        }
        ry += rStepY
    }
    if (refinedFg.size >= 8 && refinedBg.size >= 8) {
        fgSwatches = quantize(refinedFg, 28, 16f)
        bgSwatches = quantize(refinedBg, 28, 18f)
        scorePass(fgWeight = 0.92f, bias = 4f)
    }

    // 3) Tight 1px morphological closing (preserves crisp exact curves of buns, lettuce, bowls, wedges).
    fun dilate(src: BooleanArray): BooleanArray {
        val dst = BooleanArray(localSize)
        for (ly in 0 until boxH) {
            val yMin = max(0, ly - 1)
            val yMax = min(boxH - 1, ly + 1)
            for (lx in 0 until boxW) {
                val xMin = max(0, lx - 1)
                val xMax = min(boxW - 1, lx + 1)
                var any = false
                outer@ for (ny in yMin..yMax) {
                    val row = ny * boxW
                    for (nx in xMin..xMax) {
                        if (src[row + nx]) {
                            any = true
                            break@outer
                        }
                    }
                }
                dst[ly * boxW + lx] = any
            }
        }
        return dst
    }

    fun erode(src: BooleanArray): BooleanArray {
        val dst = BooleanArray(localSize)
        for (ly in 0 until boxH) {
            val yMin = max(0, ly - 1)
            val yMax = min(boxH - 1, ly + 1)
            for (lx in 0 until boxW) {
                val xMin = max(0, lx - 1)
                val xMax = min(boxW - 1, lx + 1)
                var all = true
                outer@ for (ny in yMin..yMax) {
                    val row = ny * boxW
                    for (nx in xMin..xMax) {
                        if (!src[row + nx]) {
                            all = false
                            break@outer
                        }
                    }
                }
                dst[ly * boxW + lx] = all
            }
        }
        return dst
    }

    fg = erode(dilate(fg))

    // 4) Connected-component cleanup: keep largest object + major connected parts only (zero stray dots).
    val labels = IntArray(localSize)
    val compSizes = ArrayList<Int>()
    compSizes += 0 // label 0 unused
    val queue = ArrayDeque<Int>()
    var maxCompSize = 0
    for (idx in 0 until localSize) {
        if (!fg[idx] || labels[idx] != 0) continue
        val label = compSizes.size
        var size = 0
        labels[idx] = label
        queue.add(idx)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            size++
            val cx = cur % boxW
            val cy = cur / boxW
            if (cx > 0 && fg[cur - 1] && labels[cur - 1] == 0) {
                labels[cur - 1] = label
                queue.add(cur - 1)
            }
            if (cx + 1 < boxW && fg[cur + 1] && labels[cur + 1] == 0) {
                labels[cur + 1] = label
                queue.add(cur + 1)
            }
            if (cy > 0 && fg[cur - boxW] && labels[cur - boxW] == 0) {
                labels[cur - boxW] = label
                queue.add(cur - boxW)
            }
            if (cy + 1 < boxH && fg[cur + boxW] && labels[cur + boxW] == 0) {
                labels[cur + boxW] = label
                queue.add(cur + boxW)
            }
        }
        compSizes += size
        if (size > maxCompSize) maxCompSize = size
    }
    val minKeepSize = max(16, (maxCompSize * 0.16f).toInt())
    val cleaned = BooleanArray(localSize)
    for (idx in 0 until localSize) {
        val lbl = labels[idx]
        if (lbl > 0 && compSizes[lbl] >= minKeepSize) cleaned[idx] = true
    }

    // 5) Exterior flood-fill from box border to fill ALL interior holes cleanly.
    val exterior = BooleanArray(localSize)
    val bgQueue = ArrayDeque<Int>()
    for (lx in 0 until boxW) {
        val tIdx = lx
        val bIdx = (boxH - 1) * boxW + lx
        if (!cleaned[tIdx] && !exterior[tIdx]) {
            exterior[tIdx] = true
            bgQueue.add(tIdx)
        }
        if (!cleaned[bIdx] && !exterior[bIdx]) {
            exterior[bIdx] = true
            bgQueue.add(bIdx)
        }
    }
    for (ly in 0 until boxH) {
        val lIdx = ly * boxW
        val rIdx = ly * boxW + (boxW - 1)
        if (!cleaned[lIdx] && !exterior[lIdx]) {
            exterior[lIdx] = true
            bgQueue.add(lIdx)
        }
        if (!cleaned[rIdx] && !exterior[rIdx]) {
            exterior[rIdx] = true
            bgQueue.add(rIdx)
        }
    }
    while (bgQueue.isNotEmpty()) {
        val cur = bgQueue.removeFirst()
        val cx = cur % boxW
        val cy = cur / boxW
        if (cx > 0 && !cleaned[cur - 1] && !exterior[cur - 1]) {
            exterior[cur - 1] = true
            bgQueue.add(cur - 1)
        }
        if (cx + 1 < boxW && !cleaned[cur + 1] && !exterior[cur + 1]) {
            exterior[cur + 1] = true
            bgQueue.add(cur + 1)
        }
        if (cy > 0 && !cleaned[cur - boxW] && !exterior[cur - boxW]) {
            exterior[cur - boxW] = true
            bgQueue.add(cur - boxW)
        }
        if (cy + 1 < boxH && !cleaned[cur + boxW] && !exterior[cur + boxW]) {
            exterior[cur + boxW] = true
            bgQueue.add(cur + boxW)
        }
    }
    val filled = BooleanArray(localSize)
    for (idx in 0 until localSize) filled[idx] = !exterior[idx]

    // 6) Smooth 3x3 majority pass for a crisp, cohesive contour.
    var finalCount = 0
    for (ly in 0 until boxH) {
        val yMin = max(0, ly - 1)
        val yMax = min(boxH - 1, ly + 1)
        for (lx in 0 until boxW) {
            val xMin = max(0, lx - 1)
            val xMax = min(boxW - 1, lx + 1)
            var hits = 0
            var total = 0
            for (ny in yMin..yMax) {
                val row = ny * boxW
                for (nx in xMin..xMax) {
                    total++
                    if (filled[row + nx]) hits++
                }
            }
            if (hits * 2 >= total) {
                out[(top + ly) * w + (left + lx)] = true
                finalCount++
            }
        }
    }
    if (finalCount < localSize * 0.02f) {
        // No big fake oval fallback: fall back to the sharpest contrasting pixels inside the box.
        for (ly in 0 until boxH) {
            val lRow = ly * boxW
            for (lx in 0 until boxW) {
                if (fg[lRow + lx]) out[(top + ly) * w + (left + lx)] = true
            }
        }
    }
    return out
}

internal fun paintMaskCircle(
    width: Int,
    height: Int,
    centerX: Int,
    centerY: Int,
    radius: Int,
    value: Boolean,
    existing: BooleanArray?,
): BooleanArray {
    val out = if (existing != null && existing.size == width * height) existing.copyOf() else BooleanArray(width * height)
    val r = radius.coerceAtLeast(1)
    val r2 = r * r
    val minX = (centerX - r).coerceAtLeast(0)
    val maxX = (centerX + r).coerceAtMost(width - 1)
    val minY = (centerY - r).coerceAtLeast(0)
    val maxY = (centerY + r).coerceAtMost(height - 1)
    for (y in minY..maxY) {
        val dy = y - centerY
        val row = y * width
        for (x in minX..maxX) {
            val dx = x - centerX
            if (dx * dx + dy * dy <= r2) {
                out[row + x] = value
            }
        }
    }
    return out
}

internal fun countSelectedPixels(mask: BooleanArray?): Int {
    if (mask == null) return 0
    var count = 0
    for (flag in mask) if (flag) count++
    return count
}

private fun buildSelectionOverlayBitmap(mask: BooleanArray, width: Int, height: Int): Bitmap {
    val pixels = IntArray(width * height)
    val fill = 0x66FF9800.toInt() // Translucent orange fill
    val edge = 0xFFFFFFFF.toInt() // Crisp white marching-style boundary
    val edgeDark = 0xCCFF6D00.toInt()
    for (y in 0 until height) {
        val row = y * width
        for (x in 0 until width) {
            val idx = row + x
            if (!mask[idx]) continue
            val isEdge = x == 0 || x == width - 1 || y == 0 || y == height - 1 ||
                !mask[idx - 1] || !mask[idx + 1] || !mask[idx - width] || !mask[idx + width]
            pixels[idx] = if (isEdge) {
                if (((x + y) / 4) % 2 == 0) edge else edgeDark
            } else {
                fill
            }
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun buildExportMaskBitmap(mask: BooleanArray, maskW: Int, maskH: Int, targetW: Int, targetH: Int): Bitmap {
    val smallPixels = IntArray(maskW * maskH)
    for (i in mask.indices) {
        smallPixels[i] = if (mask[i]) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
    }
    val small = Bitmap.createBitmap(smallPixels, maskW, maskH, Bitmap.Config.ARGB_8888)
    return if (maskW == targetW && maskH == targetH) small else Bitmap.createScaledBitmap(small, targetW, targetH, true)
}

private fun buildPixelGrid(bitmap: Bitmap, maxDim: Int = 360): SelectionPixelGrid {
    val scale = min(1f, maxDim.toFloat() / max(bitmap.width, bitmap.height).toFloat())
    val w = max(1, (bitmap.width * scale).roundToInt())
    val h = max(1, (bitmap.height * scale).roundToInt())
    val scaled = if (w == bitmap.width && h == bitmap.height) bitmap else Bitmap.createScaledBitmap(bitmap, w, h, true)
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)
    if (scaled !== bitmap) scaled.recycle()
    return SelectionPixelGrid(w, h, pixels)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MagicFullscreenImageViewer(
    bitmap: ImageBitmap,
    label: String,
    safeFilename: String,
    onEditRedact: () -> Unit,
    onSaveToGallery: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val editHandler = LocalImageGenerativeEditHandler.current
    val androidBitmap = remember(bitmap) { bitmap.asAndroidBitmap() }
    val pixelGrid = remember(androidBitmap) { buildPixelGrid(androidBitmap, maxDim = 340) }

    var activeTool by remember { mutableStateOf(MagicSelectionTool.NONE) }
    var tolerance by remember { mutableFloatStateOf(32f) }
    var mask by remember { mutableStateOf<BooleanArray?>(null) }
    var maskHistory by remember { mutableStateOf<List<BooleanArray?>>(emptyList()) }
    var overlayVersion by remember { mutableIntStateOf(0) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    // Generate / Replace sheet state
    var showGenerateBar by remember { mutableStateOf(false) }
    val promptState = rememberTextFieldState("")
    var refImageFile by remember { mutableStateOf<File?>(null) }
    var refImageUrl by remember { mutableStateOf<String?>(null) }
    var refImagePreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var showRefCropPreview by remember { mutableStateOf(false) }
    var refMenuOpen by remember { mutableStateOf(false) }
    var showPinterestPicker by remember { mutableStateOf(false) }
    var showStandaloneBrowser by remember { mutableStateOf(false) }
    var refBrowserSite by remember { mutableStateOf(RefBrowserSite.PINTEREST) }
    var isExporting by remember { mutableStateOf(false) }

    // Dual voice mode (matches ChatGPT tab: Record audio note OR Dictate text)
    val voiceRecorder = remember { ChatVoiceRecorder(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceFile by remember { mutableStateOf<File?>(null) }
    var voiceMenuOpen by remember { mutableStateOf(false) }
    var isDetectingObject by remember { mutableStateOf(false) }

    // On-device AI Subject Segmenter (Google ML Kit) for Photoshop-grade exact object shapes
    val subjectSegmenter = remember {
        val opts = SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .build()
        SubjectSegmentation.getClient(opts)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (voiceRecorder.isRecording) voiceRecorder.cancel()
            runCatching { subjectSegmenter.close() }
        }
    }

    val recordPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, context.getString(R.string.voice_permission_denied), Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        voiceRecorder.start()
            .onSuccess { isRecordingVoice = true }
            .onFailure { Toast.makeText(context, "Could not start recording", Toast.LENGTH_SHORT).show() }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            val current = promptState.text.toString()
            val updated = if (current.isBlank()) spoken else "$current $spoken"
            promptState.setTextAndPlaceCursorAtEnd(updated)
        }
    }

    val pickRefImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val ext = when {
                        mime.contains("png") -> "png"
                        mime.contains("webp") -> "webp"
                        else -> "jpg"
                    }
                    val dest = File(dir, "ref_${System.currentTimeMillis()}.$ext")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    val bmp = BitmapFactory.decodeFile(dest.absolutePath)
                    if (dest.isFile && dest.length() > 0L && bmp != null) dest to bmp.asImageBitmap() else null
                }.getOrNull()
            }
            if (saved != null) {
                refImageFile = saved.first
                refImageUrl = null
                refImagePreview = saved.second
                showGenerateBar = true
            } else {
                Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun copyUriToRefSync(uri: Uri, prefix: String = "ref_paste_"): Triple<File, ImageBitmap, String?>? {
        return runCatching {
            val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = when {
                mime.contains("png", true) -> "png"
                mime.contains("webp", true) -> "webp"
                mime.contains("gif", true) -> "gif"
                else -> "jpg"
            }
            val dest = File(dir, "${prefix}${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            val bmp = BitmapFactory.decodeFile(dest.absolutePath)
            if (dest.isFile && dest.length() > 0L && bmp != null) {
                Triple(dest, bmp.asImageBitmap(), null)
            } else {
                dest.delete()
                null
            }
        }.getOrNull()
    }

    val receiveContentListener = remember(context) {
        ReceiveContentListener { transferableContent ->
            val hasMedia = transferableContent.hasMediaType(MediaType.Image) ||
                transferableContent.clipEntry.clipData.let { data ->
                    (0 until data.itemCount).any { data.getItemAt(it)?.uri != null }
                }
            if (!hasMedia) return@ReceiveContentListener transferableContent
            val clipData = transferableContent.clipEntry.clipData
            var pasted: Triple<File, ImageBitmap, String?>? = null
            for (i in 0 until clipData.itemCount) {
                val uri = clipData.getItemAt(i)?.uri ?: continue
                // Copy immediately while IME commitContent temporary URI permission is guaranteed active.
                pasted = copyUriToRefSync(uri, prefix = "ref_kbd_")
                if (pasted != null) break
            }
            if (pasted != null) {
                refImageFile = pasted.first
                refImagePreview = pasted.second
                refImageUrl = pasted.third
                showGenerateBar = true
                Toast.makeText(context, "Reference image pasted", Toast.LENGTH_SHORT).show()
                null
            } else {
                Toast.makeText(context, "Could not paste image", Toast.LENGTH_SHORT).show()
                transferableContent
            }
        }
    }

    DisposableEffect(context) {
        val handler: (List<Uri>, String?) -> Unit = { uris, sharedText ->
            scope.launch {
                Toast.makeText(context, "Loading shared image…", Toast.LENGTH_SHORT).show()
                val loaded = withContext(Dispatchers.IO) {
                    val fromUri = uris.firstNotNullOfOrNull { copyUriToRefSync(it, prefix = "ref_share_") }
                    if (fromUri != null) return@withContext fromUri
                    val urlMatch = sharedText?.let {
                        Regex("""https?://\S+""").find(it)?.value?.trimEnd('.', ',', ')', ']')
                    } ?: return@withContext null
                    runCatching { downloadSharedImageUrl(context, urlMatch) }.getOrNull()
                }
                if (loaded != null) {
                    refImageFile = loaded.first
                    refImagePreview = loaded.second
                    refImageUrl = loaded.third
                    showGenerateBar = true
                    Toast.makeText(context, "Reference image attached", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not load image from share. Try copying the image or screenshot.", Toast.LENGTH_LONG).show()
                }
            }
        }
        ImageMagicShareBridge.activeHandler = handler
        onDispose {
            if (ImageMagicShareBridge.activeHandler === handler) {
                ImageMagicShareBridge.activeHandler = null
            }
        }
    }

    val overlayBitmap = remember(overlayVersion, mask) {
        val current = mask ?: return@remember null
        if (countSelectedPixels(current) == 0) return@remember null
        buildSelectionOverlayBitmap(current, pixelGrid.width, pixelGrid.height).asImageBitmap()
    }
    val selectedCount = remember(mask) { countSelectedPixels(mask) }
    val hasSelection = selectedCount > 0

    fun pushMask(next: BooleanArray?) {
        maskHistory = (maskHistory + listOf(mask)).takeLast(12)
        mask = next
        overlayVersion++
        val nowHasSelection = countSelectedPixels(next) > 0
        // Auto-open the Generate prompt/chat bar right after selecting an area.
        showGenerateBar = nowHasSelection
    }

    fun triggerVoiceRecordToggle() {
        if (isRecordingVoice) {
            val file = voiceRecorder.stop()
            isRecordingVoice = false
            if (file != null) {
                voiceFile = file
                showGenerateBar = true
            } else {
                Toast.makeText(context, context.getString(R.string.voice_too_short), Toast.LENGTH_SHORT).show()
            }
        } else {
            val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                voiceRecorder.start()
                    .onSuccess { isRecordingVoice = true }
                    .onFailure { Toast.makeText(context, "Could not start recording", Toast.LENGTH_SHORT).show() }
            } else {
                recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun dispatchGenerate() {
        val currentMask = mask
        if (currentMask == null || !hasSelection) {
            Toast.makeText(context, "Select an area first", Toast.LENGTH_SHORT).show()
            return
        }
        val cleanPrompt = promptState.text.toString().trim()
        if (cleanPrompt.isEmpty() && voiceFile == null && refImageFile == null && refImageUrl == null) {
            Toast.makeText(context, "Describe the edit, record voice, or pick a replacement image", Toast.LENGTH_SHORT).show()
            return
        }
        isExporting = true
        scope.launch {
            val exported = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                    val ts = System.currentTimeMillis()
                    val srcFile = File(dir, "source_$ts.png")
                    srcFile.outputStream().use { androidBitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }

                    val maskBitmap = buildExportMaskBitmap(
                        currentMask,
                        pixelGrid.width,
                        pixelGrid.height,
                        androidBitmap.width,
                        androidBitmap.height,
                    )
                    val maskFile = File(dir, "mask_$ts.png")
                    maskFile.outputStream().use { maskBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

                    val mountedVoice = voiceFile?.takeIf { it.isFile }?.let { src ->
                        val dest = File(dir, "voice_$ts.m4a")
                        src.copyTo(dest, overwrite = true)
                        dest
                    }
                    Triple(srcFile, maskFile, mountedVoice)
                }.getOrNull()
            }
            isExporting = false
            if (exported == null) {
                Toast.makeText(context, "Failed to export selection mask", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val request = ImageGenerativeEditRequest(
                sourceFile = exported.first,
                maskFile = exported.second,
                prompt = cleanPrompt,
                voiceAudioFile = exported.third,
                referenceImageFile = refImageFile,
                referenceImageUrl = refImageUrl,
            )
            if (editHandler != null) {
                onDismiss()
                editHandler(request)
            } else {
                Toast.makeText(
                    context,
                    "Saved mask (${exported.second.name}). Open from ChatGPT tab to regenerate.",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    if (showStandaloneBrowser) {
        val standaloneController = rememberInAppBrowserController(prefsName = STANDALONE_BROWSER_PREFS_NAME)
        Dialog(
            onDismissRequest = { showStandaloneBrowser = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "In-App Browser",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { showStandaloneBrowser = false }) {
                            Text("Close", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        InAppBrowserTab(controller = standaloneController, showLocalhostButton = false)
                    }
                }
            }
        }
    }

    if (showPinterestPicker) {
        ReferenceWebImagePickerDialog(
            site = refBrowserSite,
            initialQuery = promptState.text.toString().trim().ifBlank { label.substringBeforeLast('.').replace('_', ' ') },
            onImagePicked = { file, bmp, sourceUrl ->
                refImageFile = file
                refImagePreview = bmp
                refImageUrl = sourceUrl
                showPinterestPicker = false
                showGenerateBar = true
            },
            onDismiss = { showPinterestPicker = false },
        )
    }

    if (showRefCropPreview && refImagePreview != null) {
        val currentRefBmp = refImagePreview!!
        var isCroppingRef by remember(refImageFile?.absolutePath) { mutableStateOf(false) }
        var refCropRect by remember(refImageFile?.absolutePath) { mutableStateOf(NormalizedCropRect.Full) }
        Dialog(
            onDismissRequest = { showRefCropPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .navigationBarsPadding(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isCroppingRef) "Crop reference image" else "Reference image preview",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (!isCroppingRef) {
                            IconButton(onClick = {
                                refCropRect = NormalizedCropRect.Full
                                isCroppingRef = true
                            }) {
                                Icon(Icons.Default.Crop, contentDescription = "Crop", tint = Color.White)
                            }
                        }
                        IconButton(onClick = {
                            if (isCroppingRef) {
                                isCroppingRef = false
                                refCropRect = NormalizedCropRect.Full
                            } else {
                                showRefCropPreview = false
                            }
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isCroppingRef) {
                            InteractiveCropCanvas(
                                bitmap = currentRefBmp,
                                contentDescription = "Crop reference",
                                cropRect = refCropRect,
                                onCropRectChange = { refCropRect = it },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Image(
                                bitmap = currentRefBmp,
                                contentDescription = "Reference preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isCroppingRef) {
                            Button(
                                onClick = {
                                    val src = currentRefBmp.asAndroidBitmap()
                                    val bounds = refCropRect.toPixelBounds(src.width, src.height)
                                    scope.launch {
                                        val saved = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val cropped = Bitmap.createBitmap(
                                                    src,
                                                    bounds.left,
                                                    bounds.top,
                                                    bounds.width.coerceAtLeast(1),
                                                    bounds.height.coerceAtLeast(1),
                                                )
                                                val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                                                val dest = File(dir, "ref_crop_${System.currentTimeMillis()}.jpg")
                                                dest.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                                                dest to cropped.asImageBitmap()
                                            }.getOrNull()
                                        }
                                        if (saved != null) {
                                            refImageFile = saved.first
                                            refImagePreview = saved.second
                                            isCroppingRef = false
                                            showRefCropPreview = false
                                            Toast.makeText(context, "Reference image cropped", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Could not crop image", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF9800),
                                    contentColor = Color(0xFF1F1105),
                                ),
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Apply crop", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    refCropRect = NormalizedCropRect.Full
                                    isCroppingRef = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFFF9800)),
                            ) {
                                Icon(Icons.Default.Crop, null, tint = Color(0xFFFFB74D), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Crop image", color = Color(0xFFFFB74D), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
            ) {
                // Interactive image canvas with pixel-accurate Fit mapping
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 72.dp)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center,
                ) {
                    val density = LocalDensity.current
                    val containerW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val containerH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val imgW = androidBitmap.width.toFloat().coerceAtLeast(1f)
                    val imgH = androidBitmap.height.toFloat().coerceAtLeast(1f)
                    val scale = min(containerW / imgW, containerH / imgH)
                    val drawnW = imgW * scale
                    val drawnH = imgH * scale
                    val offsetX = (containerW - drawnW) / 2f
                    val offsetY = (containerH - drawnH) / 2f

                    fun toGridCoord(pos: Offset): Pair<Int, Int>? {
                        val rx = (pos.x - offsetX) / drawnW
                        val ry = (pos.y - offsetY) / drawnH
                        if (rx !in 0f..1f || ry !in 0f..1f) return null
                        return (rx * (pixelGrid.width - 1)).roundToInt().coerceIn(0, pixelGrid.width - 1) to
                            (ry * (pixelGrid.height - 1)).roundToInt().coerceIn(0, pixelGrid.height - 1)
                    }

                    var viewZoom by remember(bitmap) { mutableFloatStateOf(1f) }
                    var viewPan by remember(bitmap) { mutableStateOf(Offset.Zero) }
                    LaunchedEffect(activeTool) {
                        if (activeTool != MagicSelectionTool.NONE && (viewZoom != 1f || viewPan != Offset.Zero)) {
                            viewZoom = 1f
                            viewPan = Offset.Zero
                        }
                    }

                    fun clampViewPan(raw: Offset, curScale: Float): Offset {
                        if (curScale <= 1f) return Offset.Zero
                        val maxX = ((containerW * (curScale - 1f)) / 2f).coerceAtLeast(0f)
                        val maxY = ((containerH * (curScale - 1f)) / 2f).coerceAtLeast(0f)
                        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeTool, bitmap) {
                                if (activeTool == MagicSelectionTool.NONE) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (viewZoom > 1.05f) {
                                                viewZoom = 1f
                                                viewPan = Offset.Zero
                                            } else {
                                                viewZoom = 2.6f
                                                viewPan = Offset.Zero
                                            }
                                        },
                                    )
                                }
                            }
                            .pointerInput(activeTool, bitmap) {
                                if (activeTool == MagicSelectionTool.NONE) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextZoom = (viewZoom * zoom).coerceIn(1f, 6f)
                                        val nextPan = if (nextZoom <= 1.01f) {
                                            Offset.Zero
                                        } else {
                                            clampViewPan(viewPan + pan, nextZoom)
                                        }
                                        viewZoom = nextZoom
                                        viewPan = nextPan
                                    }
                                }
                            }
                            .pointerInput(activeTool, tolerance, mask) {
                                if (activeTool == MagicSelectionTool.MAGIC_WAND) {
                                    detectTapGestures { pos ->
                                        val coord = toGridCoord(pos) ?: return@detectTapGestures
                                        val next = magicWandSelect(
                                            grid = pixelGrid,
                                            seedX = coord.first,
                                            seedY = coord.second,
                                            tolerance = tolerance,
                                            existing = mask,
                                            addToExisting = true,
                                        )
                                        pushMask(next)
                                    }
                                }
                            }
                            .pointerInput(activeTool, mask) {
                                when (activeTool) {
                                    MagicSelectionTool.OBJECT_SELECT -> detectDragGestures(
                                        onDragStart = { pos ->
                                            dragStart = pos
                                            dragEnd = pos
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            dragEnd = change.position
                                        },
                                        onDragEnd = {
                                            val s = dragStart
                                            val e = dragEnd
                                            dragStart = null
                                            dragEnd = null
                                            if (s != null && e != null) {
                                                val p0 = Offset(
                                                    s.x.coerceIn(offsetX, offsetX + drawnW),
                                                    s.y.coerceIn(offsetY, offsetY + drawnH),
                                                )
                                                val p1 = Offset(
                                                    e.x.coerceIn(offsetX, offsetX + drawnW),
                                                    e.y.coerceIn(offsetY, offsetY + drawnH),
                                                )
                                                val g0 = toGridCoord(p0)
                                                val g1 = toGridCoord(p1)
                                                if (g0 != null && g1 != null &&
                                                    (abs(g1.first - g0.first) > 2 || abs(g1.second - g0.second) > 2)
                                                ) {
                                                    val prevMask = mask
                                                    isDetectingObject = true
                                                    scope.launch {
                                                        val aiMask = runCatching {
                                                            segmentObjectWithMlKit(
                                                                segmenter = subjectSegmenter,
                                                                sourceBitmap = androidBitmap,
                                                                grid = pixelGrid,
                                                                x0 = g0.first,
                                                                y0 = g0.second,
                                                                x1 = g1.first,
                                                                y1 = g1.second,
                                                                existing = prevMask,
                                                                addToExisting = true,
                                                            )
                                                        }.getOrNull()
                                                        isDetectingObject = false
                                                        if (aiMask != null) {
                                                            pushMask(aiMask)
                                                        } else {
                                                            Toast.makeText(
                                                                context,
                                                                "AI model downloading/unavailable — used basic selection",
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                            pushMask(
                                                                objectSelectBox(
                                                                    grid = pixelGrid,
                                                                    x0 = g0.first,
                                                                    y0 = g0.second,
                                                                    x1 = g1.first,
                                                                    y1 = g1.second,
                                                                    existing = prevMask,
                                                                    addToExisting = true,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            dragStart = null
                                            dragEnd = null
                                        },
                                    )
                                    MagicSelectionTool.BRUSH_ADD, MagicSelectionTool.BRUSH_ERASE -> {
                                        val paintValue = activeTool == MagicSelectionTool.BRUSH_ADD
                                        detectDragGestures(
                                            onDragStart = { pos ->
                                                val g = toGridCoord(pos) ?: return@detectDragGestures
                                                pushMask(
                                                    paintMaskCircle(
                                                        pixelGrid.width,
                                                        pixelGrid.height,
                                                        g.first,
                                                        g.second,
                                                        radius = 12,
                                                        value = paintValue,
                                                        existing = mask,
                                                    ),
                                                )
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val g = toGridCoord(change.position) ?: return@detectDragGestures
                                                mask = paintMaskCircle(
                                                    pixelGrid.width,
                                                    pixelGrid.height,
                                                    g.first,
                                                    g.second,
                                                    radius = 12,
                                                    value = paintValue,
                                                    existing = mask,
                                                )
                                                overlayVersion++
                                            },
                                        )
                                    }
                                    else -> Unit
                                }
                            },
                    ) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = label,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = viewZoom
                                    scaleY = viewZoom
                                    translationX = viewPan.x
                                    translationY = viewPan.y
                                },
                            contentScale = ContentScale.Fit,
                        )
                        if (viewZoom > 1.08f && activeTool == MagicSelectionTool.NONE) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp)
                                    .clickable {
                                        viewZoom = 1f
                                        viewPan = Offset.Zero
                                    },
                            ) {
                                Text(
                                    text = "${"%.1f".format(viewZoom)}x · Reset",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        overlayBitmap?.let { overlay ->
                            Image(
                                bitmap = overlay,
                                contentDescription = "Selection overlay",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        val s = dragStart
                        val e = dragEnd
                        if (s != null && e != null && activeTool == MagicSelectionTool.OBJECT_SELECT) {
                            Canvas(Modifier.fillMaxSize()) {
                                val topLeft = Offset(min(s.x, e.x), min(s.y, e.y))
                                val boxSize = Size(abs(e.x - s.x), abs(e.y - s.y))
                                drawRect(
                                    color = Color(0x33FF9800),
                                    topLeft = topLeft,
                                    size = boxSize,
                                )
                                drawRect(
                                    color = Color(0xFFFFB74D),
                                    topLeft = topLeft,
                                    size = boxSize,
                                    style = Stroke(width = 3f),
                                )
                            }
                        }
                    }
                }

                // Top-left active tool hint chip
                if (activeTool != MagicSelectionTool.NONE || hasSelection) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = when {
                                    isDetectingObject -> "AI detecting object…"
                                    activeTool == MagicSelectionTool.MAGIC_WAND -> "Tap color to select"
                                    activeTool == MagicSelectionTool.OBJECT_SELECT -> "Drag box around object"
                                    activeTool == MagicSelectionTool.BRUSH_ADD -> "Brush to add"
                                    activeTool == MagicSelectionTool.BRUSH_ERASE -> "Brush to erase"
                                    else -> "Area selected"
                                },
                                color = Color(0xFFFFB74D),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        if (maskHistory.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    mask = maskHistory.lastOrNull()
                                    maskHistory = maskHistory.dropLast(1)
                                    overlayVersion++
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color.Black.copy(alpha = 0.68f), CircleShape),
                            ) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo selection", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Top-right existing buttons (Edit / Hide, Save to Gallery, Close)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onEditRedact,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit / Hide", tint = Color(0xFFFFB74D))
                    }
                    IconButton(
                        onClick = onSaveToGallery,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Save to Gallery", tint = Color.White)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                    }
                }

                // Bottom Selection Dock + Expandable Generate Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Magic Wand tolerance slider
                    AnimatedVisibility(visible = activeTool == MagicSelectionTool.MAGIC_WAND && !showGenerateBar) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xE61A1A1A),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Tolerance", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                                Spacer(Modifier.width(10.dp))
                                Slider(
                                    value = tolerance,
                                    onValueChange = { tolerance = it },
                                    valueRange = 10f..90f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFFFF9800),
                                        activeTrackColor = Color(0xFFFF9800),
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Text("${tolerance.roundToInt()}", color = Color(0xFFFFB74D), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Expandable Generate / Replace panel (text + dual voice + reference image / Pinterest)
                    AnimatedVisibility(visible = showGenerateBar) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xF218181A),
                            border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Generate in selected area",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { showGenerateBar = false }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                    }
                                }

                                // Attached reference image / voice chips
                                if (refImagePreview != null || voiceFile != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        refImagePreview?.let { thumb ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color.White.copy(alpha = 0.1f),
                                                border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f)),
                                                modifier = Modifier.clickable { showRefCropPreview = true },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Image(
                                                        bitmap = thumb,
                                                        contentDescription = "Tap to preview or crop",
                                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)),
                                                        contentScale = ContentScale.Crop,
                                                    )
                                                    Column {
                                                        Text(
                                                            when {
                                                                refImageUrl?.contains("behance", true) == true -> "Behance ref"
                                                                refImageUrl != null -> "Pinterest ref"
                                                                else -> "Image ref"
                                                            },
                                                            color = Color.White,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                        Text(
                                                            "Tap to preview / crop",
                                                            color = Color(0xFFFFB74D).copy(alpha = 0.85f),
                                                            fontSize = 9.sp,
                                                        )
                                                    }
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove image",
                                                        tint = Color.White.copy(alpha = 0.75f),
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clickable {
                                                                refImageFile = null
                                                                refImageUrl = null
                                                                refImagePreview = null
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                        voiceFile?.let { audio ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0x33FF9800),
                                                border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.6f)),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Icon(Icons.Default.Mic, null, tint = Color(0xFFFFB74D), modifier = Modifier.size(14.dp))
                                                    Text(audio.name.take(18), color = Color.White, fontSize = 11.sp)
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove voice note",
                                                        tint = Color.White.copy(alpha = 0.75f),
                                                        modifier = Modifier.size(15.dp).clickable { voiceFile = null },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, Color(0xFFFF9800).copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (promptState.text.isEmpty()) {
                                        Text(
                                            "என்ன மாற்றணும்? (paste screenshot or type…)",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        state = promptState,
                                        textStyle = TextStyle(
                                            color = Color.White,
                                            fontSize = 13.sp,
                                        ),
                                        cursorBrush = SolidColor(Color(0xFFFF9800)),
                                        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 3),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .contentReceiver(receiveContentListener),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    // Dual Voice button (Record audio note OR Dictate live text)
                                    Box {
                                        IconButton(
                                            onClick = {
                                                if (isRecordingVoice) triggerVoiceRecordToggle()
                                                else voiceMenuOpen = true
                                            },
                                            modifier = Modifier
                                                .size(42.dp)
                                                .background(
                                                    if (isRecordingVoice) Color(0xFFD32F2F) else Color.White.copy(alpha = 0.12f),
                                                    CircleShape,
                                                ),
                                        ) {
                                            Icon(
                                                if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                                contentDescription = "Voice prompt options",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = voiceMenuOpen,
                                            onDismissRequest = { voiceMenuOpen = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.voice_record)) },
                                                leadingIcon = { Icon(Icons.Default.Mic, null) },
                                                onClick = {
                                                    voiceMenuOpen = false
                                                    triggerVoiceRecordToggle()
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.voice_dictate)) },
                                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                                onClick = {
                                                    voiceMenuOpen = false
                                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
                                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Tamil or English…")
                                                    }
                                                    runCatching { speechLauncher.launch(intent) }
                                                        .onFailure {
                                                            Toast.makeText(context, "Speech recognition unavailable", Toast.LENGTH_SHORT).show()
                                                        }
                                                },
                                            )
                                        }
                                    }

                                    // Reference Image button (Gallery OR Pinterest)
                                    Box {
                                        IconButton(
                                            onClick = { refMenuOpen = true },
                                            modifier = Modifier
                                                .size(42.dp)
                                                .background(
                                                    if (refImageFile != null) Color(0x44FF9800) else Color.White.copy(alpha = 0.12f),
                                                    CircleShape,
                                                ),
                                        ) {
                                            Icon(
                                                Icons.Default.AddPhotoAlternate,
                                                contentDescription = "Upload reference image or Pinterest",
                                                tint = if (refImageFile != null) Color(0xFFFFB74D) else Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = refMenuOpen,
                                            onDismissRequest = { refMenuOpen = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Upload image / screenshot") },
                                                leadingIcon = { Icon(Icons.Default.Image, null) },
                                                onClick = {
                                                    refMenuOpen = false
                                                    pickRefImageLauncher.launch("image/*")
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Pinterest") },
                                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                                onClick = {
                                                    refMenuOpen = false
                                                    val launched = runCatching {
                                                        val appIntent = context.packageManager.getLaunchIntentForPackage("com.pinterest")
                                                        if (appIntent != null) {
                                                            context.startActivity(appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                            true
                                                        } else {
                                                            false
                                                        }
                                                    }.getOrDefault(false)
                                                    if (!launched) {
                                                        refBrowserSite = RefBrowserSite.PINTEREST
                                                        showPinterestPicker = true
                                                    }
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Behance") },
                                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                                onClick = {
                                                    refMenuOpen = false
                                                    val launched = runCatching {
                                                        val appIntent = context.packageManager.getLaunchIntentForPackage("com.behance.behance")
                                                        if (appIntent != null) {
                                                            context.startActivity(appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                            true
                                                        } else {
                                                            false
                                                        }
                                                    }.getOrDefault(false)
                                                    if (!launched) {
                                                        refBrowserSite = RefBrowserSite.BEHANCE
                                                        showPinterestPicker = true
                                                    }
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Browser (Google)") },
                                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                                onClick = {
                                                    refMenuOpen = false
                                                    showStandaloneBrowser = true
                                                },
                                            )
                                        }
                                    }

                                    Spacer(Modifier.weight(1f))

                                    Button(
                                        onClick = ::dispatchGenerate,
                                        enabled = !isExporting && !isRecordingVoice,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFF9800),
                                            contentColor = Color(0xFF1F1105),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        if (isExporting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color(0xFF1F1105),
                                            )
                                        } else {
                                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("Generate", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Re-open pill when user manually collapsed the Generate bar while selection exists
                    AnimatedVisibility(visible = hasSelection && !showGenerateBar) {
                        Button(
                            onClick = { showGenerateBar = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF9800),
                                contentColor = Color(0xFF1F1105),
                            ),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate / Replace selected area", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Primary bottom Photoshop-style tool dock (non-scrolling — all buttons always visible!)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xE618181A),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MagicToolChip(
                                icon = Icons.Default.AutoFixHigh,
                                label = "Magic",
                                selected = activeTool == MagicSelectionTool.MAGIC_WAND,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    activeTool = if (activeTool == MagicSelectionTool.MAGIC_WAND) {
                                        MagicSelectionTool.NONE
                                    } else {
                                        MagicSelectionTool.MAGIC_WAND
                                    }
                                    if (!hasSelection) showGenerateBar = false
                                },
                            )
                            MagicToolChip(
                                icon = Icons.Default.CropFree,
                                label = "Object",
                                selected = activeTool == MagicSelectionTool.OBJECT_SELECT,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    activeTool = if (activeTool == MagicSelectionTool.OBJECT_SELECT) {
                                        MagicSelectionTool.NONE
                                    } else {
                                        MagicSelectionTool.OBJECT_SELECT
                                    }
                                    if (!hasSelection) showGenerateBar = false
                                },
                            )
                            if (hasSelection) {
                                MagicToolChip(
                                    icon = Icons.Default.Brush,
                                    label = "Add",
                                    selected = activeTool == MagicSelectionTool.BRUSH_ADD,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeTool = if (activeTool == MagicSelectionTool.BRUSH_ADD) {
                                            MagicSelectionTool.NONE
                                        } else {
                                            MagicSelectionTool.BRUSH_ADD
                                        }
                                    },
                                )
                                EraserToolChip(
                                    selected = activeTool == MagicSelectionTool.BRUSH_ERASE,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeTool = if (activeTool == MagicSelectionTool.BRUSH_ERASE) {
                                            MagicSelectionTool.NONE
                                        } else {
                                            MagicSelectionTool.BRUSH_ERASE
                                        }
                                    },
                                )
                                MagicToolChip(
                                    icon = Icons.Default.DeleteSweep,
                                    label = "Clear",
                                    selected = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        pushMask(null)
                                        showGenerateBar = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class RefBrowserSite(val label: String, val homeUrl: String) {
    PINTEREST("Pinterest", "https://www.pinterest.com/"),
    BEHANCE("Behance", "https://www.behance.net/"),
}

@Composable
private fun MagicToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0x33FF9800) else Color.White.copy(alpha = 0.08f),
        border = if (selected) BorderStroke(1.dp, Color(0xFFFF9800)) else null,
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFFFFB74D) else Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = if (selected) Color(0xFFFFB74D) else Color.White,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Custom Photoshop-style angled Eraser icon chip (replaces the confusing "− −"). */
@Composable
private fun EraserToolChip(
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (selected) Color(0xFFFFB74D) else Color.White
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0x33FF9800) else Color.White.copy(alpha = 0.08f),
        border = if (selected) BorderStroke(1.dp, Color(0xFFFF9800)) else null,
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val w = size.width
                val h = size.height
                // Angled rubber eraser body (top-right filled + bottom-left outlined)
                val body = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.46f)
                    lineTo(w * 0.46f, h * 0.86f)
                    lineTo(w * 0.18f, h * 0.86f)
                    lineTo(w * 0.08f, h * 0.72f)
                    close()
                }
                drawPath(path = body, color = tint, style = Stroke(width = 1.9f))
                val tip = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.46f)
                    lineTo(w * 0.62f, h * 0.70f)
                    lineTo(w * 0.30f, h * 0.38f)
                    close()
                }
                drawPath(path = tip, color = tint)
                // Ground erase baseline
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.87f),
                    end = Offset(w * 0.90f, h * 0.87f),
                    strokeWidth = 1.9f,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Erase",
                color = tint,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * In-app Pinterest & Behance browser picker:
 * - Toggle between Pinterest and Behance with one tap.
 * - Long-press any image to attach it directly as the generative replacement reference.
 * - Or tap "Paste URL" to download and attach a copied image link (or upload a screenshot via Gallery).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ReferenceWebImagePickerDialog(
    site: RefBrowserSite,
    initialQuery: String,
    onImagePicked: (File, ImageBitmap, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var activeSite by remember { mutableStateOf(site) }
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingImageUrl by remember { mutableStateOf<String?>(null) }
    var isDownloading by remember { mutableStateOf(false) }

    fun searchUrl(target: RefBrowserSite, q: String): String {
        val trimmed = q.trim()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return when (target) {
            RefBrowserSite.PINTEREST -> if (trimmed.isEmpty()) target.homeUrl
            else "https://www.pinterest.com/search/pins/?q=$encoded"
            RefBrowserSite.BEHANCE -> if (trimmed.isEmpty()) target.homeUrl
            else "https://www.behance.net/search/projects?search=$encoded"
        }
    }

    fun downloadAndAttach(rawUrl: String) {
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            Toast.makeText(context, "Copy a valid image URL first", Toast.LENGTH_SHORT).show()
            return
        }
        isDownloading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 20_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Android) AppleWebKit/537.36")
                    }
                    try {
                        val contentType = conn.contentType.orEmpty()
                        val ext = when {
                            contentType.contains("png", true) || cleanUrl.endsWith(".png", true) -> "png"
                            contentType.contains("webp", true) || cleanUrl.endsWith(".webp", true) -> "webp"
                            else -> "jpg"
                        }
                        val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                        val dest = File(dir, "pinterest_${System.currentTimeMillis()}.$ext")
                        conn.inputStream.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        val bmp = BitmapFactory.decodeFile(dest.absolutePath)
                            ?: error("URL did not return an image")
                        Triple(dest, bmp.asImageBitmap(), cleanUrl)
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            isDownloading = false
            result.onSuccess { (file, bmp, url) ->
                onImagePicked(file, bmp, url)
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Could not download image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    pendingImageUrl?.let { url ->
        AlertDialog(
            onDismissRequest = { pendingImageUrl = null },
            title = { Text("Use this ${activeSite.label} image?") },
            text = {
                Text(
                    "This image will be attached as the replacement reference for your selected region.",
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingImageUrl = null
                        downloadAndAttach(url)
                    },
                ) { Text("Use image") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImageUrl = null }) { Text("Cancel") }
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF121212)) {
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = Color.White)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search ${activeSite.label}…", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { webViewRef?.loadUrl(searchUrl(activeSite, searchQuery)) },
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    IconButton(onClick = { webViewRef?.loadUrl(searchUrl(activeSite, searchQuery)) }) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFFFFB74D))
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                }
                // One-tap switcher between Pinterest and Behance
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RefBrowserSite.entries.forEach { entry ->
                        val isActive = activeSite == entry
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isActive) Color(0x33FF9800) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, if (isActive) Color(0xFFFF9800) else Color.Transparent),
                            modifier = Modifier.clickable {
                                activeSite = entry
                                webViewRef?.loadUrl(searchUrl(entry, searchQuery))
                            },
                        ) {
                            Text(
                                text = entry.label,
                                color = if (isActive) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Long-press any image to use it, or paste an image link:",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val copied = clipboard.getText()?.text.orEmpty()
                            downloadAndAttach(copied)
                        },
                        enabled = !isDownloading,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.6.dp)
                        } else {
                            Icon(Icons.Default.ContentPaste, null, Modifier.size(13.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Paste URL", fontSize = 11.sp)
                    }
                }
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                            }
                            setOnLongClickListener { view ->
                                val hit = (view as? WebView)?.hitTestResult
                                val url = hit?.extra
                                if (url != null &&
                                    (hit.type == WebView.HitTestResult.IMAGE_TYPE ||
                                        hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)
                                ) {
                                    pendingImageUrl = url
                                    true
                                } else {
                                    false
                                }
                            }
                            loadUrl(searchUrl(activeSite, initialQuery))
                            webViewRef = this
                        }
                    },
                )
            }
        }
    }
}
