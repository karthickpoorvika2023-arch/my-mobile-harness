package com.jarves.mh.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Saves a bitmap directly into the device Gallery (Pictures/MH Custom). */
internal suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    displayName: String,
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val safeName = displayName.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .let { if (it.endsWith(".jpg", true) || it.endsWith(".jpeg", true) || it.endsWith(".png", true)) it else "$it.png" }
        val isJpeg = safeName.endsWith(".jpg", true) || safeName.endsWith(".jpeg", true)
        val mime = if (isJpeg) "image/jpeg" else "image/png"
        val format = if (isJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MH Custom")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
        val ok = resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(format, if (isJpeg) 95 else 100, out)
        } ?: false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        ok
    }.getOrDefault(false)
}

/** Saves an existing image file directly into the device Gallery (Pictures/MH Custom). */
internal suspend fun saveImageFileToGallery(
    context: Context,
    file: File,
    displayName: String = file.name,
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        if (!file.isFile) return@runCatching false
        val ext = file.extension.lowercase()
        val mime = when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            else -> "image/png"
        }
        val safeName = displayName.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { file.name }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MH Custom")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
        resolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { it.copyTo(out) }
        } ?: return@runCatching false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}

private enum class RedactTool(val label: String) {
    MULTI_CROP("Crop+"),
    SOLID_BOX("Box"),
    EYEDROPPER("Pick"),
    BRUSH("Brush"),
    BLUR("Blur"),
}

private sealed interface RedactOperation {
    data class SolidRect(val rect: NormalizedCropRect, val colorArgb: Int) : RedactOperation
    data class PixelateRect(val rect: NormalizedCropRect) : RedactOperation
    data class BrushStroke(val points: List<Pair<Float, Float>>, val colorArgb: Int, val widthFraction: Float) : RedactOperation
}

/**
 * Renders all redaction ops (solid box, brush, irreversible heavy mosaic pixelation)
 * and optional multi-crop vertical stitching onto a brand-new Bitmap.
 */
private fun renderEditedBitmap(
    source: Bitmap,
    ops: List<RedactOperation>,
    cropRegions: List<NormalizedCropRect>,
): Bitmap {
    val srcArgb = source.copy(Bitmap.Config.ARGB_8888, true)
    val w = srcArgb.width
    val h = srcArgb.height
    val canvas = AndroidCanvas(srcArgb)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    for (op in ops) {
        when (op) {
            is RedactOperation.SolidRect -> {
                val px = op.rect.toPixelBounds(w, h)
                paint.style = Paint.Style.FILL
                paint.color = op.colorArgb
                canvas.drawRect(px.left.toFloat(), px.top.toFloat(), (px.left + px.width).toFloat(), (px.top + px.height).toFloat(), paint)
            }
            is RedactOperation.BrushStroke -> {
                if (op.points.size < 2) continue
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = op.colorArgb
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = (op.widthFraction * min(w, h)).coerceAtLeast(6f)
                }
                val p = AndroidPath()
                val first = op.points.first()
                p.moveTo(first.first * w, first.second * h)
                for (i in 1 until op.points.size) {
                    val pt = op.points[i]
                    p.lineTo(pt.first * w, pt.second * h)
                }
                canvas.drawPath(p, strokePaint)
            }
            is RedactOperation.PixelateRect -> {
                // Irreversible heavy redaction: replace each block with its average color
                // AND fill with a solid opaque quantized color so original details are destroyed.
                val px = op.rect.toPixelBounds(w, h)
                val x0 = px.left.coerceIn(0, w - 1)
                val y0 = px.top.coerceIn(0, h - 1)
                val x1 = (px.left + px.width).coerceIn(x0 + 1, w)
                val y1 = (px.top + px.height).coerceIn(y0 + 1, h)
                val blockSize = (min(x1 - x0, y1 - y0) / 8).coerceIn(18, 56)
                val pixels = IntArray((x1 - x0) * (y1 - y0))
                srcArgb.getPixels(pixels, 0, x1 - x0, x0, y0, x1 - x0, y1 - y0)
                val rw = x1 - x0
                val rh = y1 - y0
                var by = 0
                while (by < rh) {
                    var bx = 0
                    while (bx < rw) {
                        val bw = min(blockSize, rw - bx)
                        val bh = min(blockSize, rh - by)
                        var rSum = 0L
                        var gSum = 0L
                        var bSum = 0L
                        var count = 0L
                        for (yy in by until by + bh) {
                            val rowOff = yy * rw
                            for (xx in bx until bx + bw) {
                                val c = pixels[rowOff + xx]
                                rSum += (c shr 16) and 0xFF
                                gSum += (c shr 8) and 0xFF
                                bSum += c and 0xFF
                                count++
                            }
                        }
                        val avgR = ((rSum / count) / 24L * 24L).coerceIn(0, 255).toInt()
                        val avgG = ((gSum / count) / 24L * 24L).coerceIn(0, 255).toInt()
                        val avgB = ((bSum / count) / 24L * 24L).coerceIn(0, 255).toInt()
                        val blockColor = (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB
                        for (yy in by until by + bh) {
                            val rowOff = yy * rw
                            for (xx in bx until bx + bw) {
                                pixels[rowOff + xx] = blockColor
                            }
                        }
                        bx += blockSize
                    }
                    by += blockSize
                }
                srcArgb.setPixels(pixels, 0, rw, x0, y0, rw, rh)
            }
        }
    }

    if (cropRegions.isEmpty()) return srcArgb

    val slices = cropRegions.map { r ->
        val px = r.toPixelBounds(w, h)
        val sw = px.width.coerceIn(1, w - px.left)
        val sh = px.height.coerceIn(1, h - px.top)
        Bitmap.createBitmap(srcArgb, px.left, px.top, sw, sh)
    }
    if (slices.size == 1) return slices.first()

    val gapPx = max(4, (min(w, h) * 0.008f).roundToInt())
    val outW = slices.maxOf { it.width }
    val outH = slices.sumOf { it.height } + gapPx * (slices.size - 1)
    val merged = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val mCanvas = AndroidCanvas(merged)
    mCanvas.drawColor(android.graphics.Color.WHITE)
    var yCursor = 0
    for (slice in slices) {
        val leftOffset = (outW - slice.width) / 2
        mCanvas.drawBitmap(slice, AndroidRect(0, 0, slice.width, slice.height), AndroidRect(leftOffset, yCursor, leftOffset + slice.width, yCursor + slice.height), null)
        yCursor += slice.height + gapPx
    }
    return merged
}

@Composable
internal fun ImageRedactEditorDialog(
    sourceBitmap: ImageBitmap,
    defaultFileName: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val androidSource = remember(sourceBitmap) { sourceBitmap.asAndroidBitmap() }
    val presetColors = remember {
        listOf(
            Color.White,
            Color.Black,
            Color(0xFF1A1A1E),
            Color(0xFFD93025),
            Color(0xFFF9AB00),
            Color(0xFF188038),
            Color(0xFF1A73E8),
        )
    }
    var activeTool by remember { mutableStateOf(RedactTool.SOLID_BOX) }
    var selectedColor by remember { mutableStateOf(Color.Black) }
    var brushWidthFraction by remember { mutableFloatStateOf(0.045f) }
    val operations = remember { mutableStateListOf<RedactOperation>() }
    val cropSlices = remember { mutableStateListOf<NormalizedCropRect>() }
    val undoStack = remember { mutableStateListOf<Pair<List<RedactOperation>, List<NormalizedCropRect>>>() }
    val redoStack = remember { mutableStateListOf<Pair<List<RedactOperation>, List<NormalizedCropRect>>>() }

    val hasAnyEdits = operations.isNotEmpty() || cropSlices.isNotEmpty()
    val canUndo = undoStack.isNotEmpty()
    val canRedo = redoStack.isNotEmpty()

    var draftRect by remember { mutableStateOf<NormalizedCropRect?>(null) }
    var draftStart by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var draftStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var working by remember { mutableStateOf(false) }
    var showSaveChooser by remember { mutableStateOf(false) }

    fun captureState(): Pair<List<RedactOperation>, List<NormalizedCropRect>> =
        operations.toList() to cropSlices.toList()

    fun applyState(snapshot: Pair<List<RedactOperation>, List<NormalizedCropRect>>) {
        operations.clear()
        operations.addAll(snapshot.first)
        cropSlices.clear()
        cropSlices.addAll(snapshot.second)
        draftRect = null
        draftStart = null
        draftStroke = emptyList()
    }

    fun recordUndoPoint() {
        undoStack.add(captureState())
        redoStack.clear()
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        redoStack.add(captureState())
        val previous = undoStack.removeAt(undoStack.lastIndex)
        applyState(previous)
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        undoStack.add(captureState())
        val next = redoStack.removeAt(redoStack.lastIndex)
        applyState(next)
    }

    fun performClearAll() {
        if (!hasAnyEdits && draftRect == null && draftStroke.isEmpty()) return
        recordUndoPoint()
        operations.clear()
        cropSlices.clear()
        draftRect = null
        draftStart = null
        draftStroke = emptyList()
    }

    val baseName = remember(defaultFileName) {
        val stem = defaultFileName.substringAfterLast('/').substringBeforeLast('.').ifBlank { "edited" }
        "${stem}-edited.png"
    }

    val saveToFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { destUri ->
        if (destUri == null) return@rememberLauncherForActivityResult
        working = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val merged = renderEditedBitmap(androidSource, operations.toList(), cropSlices.toList())
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        merged.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: false
                }.getOrDefault(false)
            }
            working = false
            Toast.makeText(
                context,
                if (ok) "Saved to selected folder!" else "Save failed",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun normFromOffset(offset: Offset, bounds: ImageDisplayBounds): Pair<Float, Float>? {
        if (!bounds.isValid) return null
        val nx = ((offset.x - bounds.left) / bounds.width).coerceIn(0f, 1f)
        val ny = ((offset.y - bounds.top) / bounds.height).coerceIn(0f, 1f)
        return nx to ny
    }

    fun sampleColorAt(offset: Offset, bounds: ImageDisplayBounds) {
        val (nx, ny) = normFromOffset(offset, bounds) ?: return
        val px = (nx * (androidSource.width - 1)).roundToInt().coerceIn(0, androidSource.width - 1)
        val py = (ny * (androidSource.height - 1)).roundToInt().coerceIn(0, androidSource.height - 1)
        selectedColor = Color(androidSource.getPixel(px, py))
        activeTool = RedactTool.SOLID_BOX
        Toast.makeText(context, "Picked background color!", Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = { if (!working) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0B0D))
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(Modifier.fillMaxSize()) {
                // Top bar: Close, title + count, Undo, Clear, Save/Share
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { if (!working) onDismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Edit / Hide Info", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                append(if (cropSlices.isEmpty()) "Full image" else "${cropSlices.size} crop slice(s)")
                                if (operations.isNotEmpty()) append(" · ${operations.size} mask(s)")
                            },
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(
                        enabled = !working && canUndo,
                        onClick = { performUndo() },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f),
                        )
                    }
                    IconButton(
                        enabled = !working && canRedo,
                        onClick = { performRedo() },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.3f),
                        )
                    }
                    IconButton(
                        enabled = !working && hasAnyEdits,
                        onClick = { performClearAll() },
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Clear",
                            tint = if (hasAnyEdits) Color.White else Color.White.copy(alpha = 0.3f),
                        )
                    }
                }

                // Canvas area
                val imageBounds = remember(containerSize, sourceBitmap.width, sourceBitmap.height) {
                    computeFittedImageBounds(
                        containerWidth = containerSize.width.toFloat(),
                        containerHeight = containerSize.height.toFloat(),
                        imageWidth = sourceBitmap.width.toFloat(),
                        imageHeight = sourceBitmap.height.toFloat(),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .onSizeChanged { containerSize = it }
                        .pointerInput(activeTool, selectedColor, brushWidthFraction, imageBounds) {
                            if (activeTool == RedactTool.EYEDROPPER) {
                                detectTapGestures { offset -> sampleColorAt(offset, imageBounds) }
                            } else {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val pt = normFromOffset(start, imageBounds) ?: return@detectDragGestures
                                        if (activeTool == RedactTool.BRUSH) {
                                            draftStroke = listOf(pt)
                                        } else {
                                            draftStart = pt
                                            draftRect = NormalizedCropRect(pt.first, pt.second, pt.first, pt.second)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pt = normFromOffset(change.position, imageBounds) ?: return@detectDragGestures
                                        if (activeTool == RedactTool.BRUSH) {
                                            draftStroke = draftStroke + pt
                                        } else {
                                            val st = draftStart ?: return@detectDragGestures
                                            draftRect = NormalizedCropRect(
                                                left = min(st.first, pt.first),
                                                top = min(st.second, pt.second),
                                                right = max(st.first, pt.first),
                                                bottom = max(st.second, pt.second),
                                            )
                                        }
                                    },
                                    onDragEnd = {
                                        if (activeTool == RedactTool.BRUSH) {
                                            if (draftStroke.size >= 2) {
                                                recordUndoPoint()
                                                operations += RedactOperation.BrushStroke(
                                                    points = draftStroke,
                                                    colorArgb = selectedColor.toArgb(),
                                                    widthFraction = brushWidthFraction,
                                                )
                                            }
                                            draftStroke = emptyList()
                                        } else {
                                            val r = draftRect
                                            if (r != null && r.width >= 0.02f && r.height >= 0.02f) {
                                                when (activeTool) {
                                                    RedactTool.MULTI_CROP -> {
                                                        recordUndoPoint()
                                                        cropSlices += r
                                                    }
                                                    RedactTool.SOLID_BOX -> {
                                                        recordUndoPoint()
                                                        operations += RedactOperation.SolidRect(r, selectedColor.toArgb())
                                                    }
                                                    RedactTool.BLUR -> {
                                                        recordUndoPoint()
                                                        operations += RedactOperation.PixelateRect(r)
                                                    }
                                                    else -> Unit
                                                }
                                            }
                                            draftRect = null
                                            draftStart = null
                                        }
                                    },
                                    onDragCancel = {
                                        draftRect = null
                                        draftStart = null
                                        draftStroke = emptyList()
                                    },
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val opSnapshot = operations.toList()
                    val previewBitmapLive = remember(androidSource, opSnapshot) {
                        if (opSnapshot.isEmpty()) sourceBitmap
                        else renderEditedBitmap(androidSource, opSnapshot, emptyList()).asImageBitmap()
                    }
                    Image(
                        bitmap = previewBitmapLive,
                        contentDescription = defaultFileName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (!imageBounds.isValid) return@Canvas
                        fun drawRectOp(r: NormalizedCropRect, fill: Color, stroke: Color? = null) {
                            val l = imageBounds.left + r.left * imageBounds.width
                            val t = imageBounds.top + r.top * imageBounds.height
                            val cw = (r.width * imageBounds.width).coerceAtLeast(1f)
                            val ch = (r.height * imageBounds.height).coerceAtLeast(1f)
                            drawRect(fill, Offset(l, t), Size(cw, ch))
                            if (stroke != null) {
                                drawRect(stroke, Offset(l, t), Size(cw, ch), style = Stroke(width = 3f))
                            }
                        }
                        cropSlices.forEach { slice ->
                            drawRectOp(slice, Color(0xFF1A73E8).copy(alpha = 0.16f), stroke = Color(0xFFFF9800))
                        }
                        draftRect?.let { r ->
                            val (fill, stroke) = when (activeTool) {
                                RedactTool.MULTI_CROP -> Color(0xFFFF9800).copy(alpha = 0.22f) to Color(0xFFFF9800)
                                RedactTool.SOLID_BOX -> selectedColor.copy(alpha = 0.85f) to Color.White
                                RedactTool.BLUR -> Color.Cyan.copy(alpha = 0.30f) to Color.Cyan
                                else -> Color.Transparent to Color.White
                            }
                            drawRectOp(r, fill, stroke)
                        }
                        if (draftStroke.size >= 2) {
                            val p = Path()
                            p.moveTo(
                                imageBounds.left + draftStroke[0].first * imageBounds.width,
                                imageBounds.top + draftStroke[0].second * imageBounds.height,
                            )
                            for (i in 1 until draftStroke.size) {
                                p.lineTo(
                                    imageBounds.left + draftStroke[i].first * imageBounds.width,
                                    imageBounds.top + draftStroke[i].second * imageBounds.height,
                                )
                            }
                            drawPath(
                                path = p,
                                color = selectedColor,
                                style = Stroke(
                                    width = (brushWidthFraction * min(imageBounds.width, imageBounds.height)).coerceAtLeast(6f),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }
                    if (activeTool == RedactTool.EYEDROPPER) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                        ) {
                            Text("Tap image to pick exact color", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    } else if (activeTool == RedactTool.MULTI_CROP) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                        ) {
                            Text(
                                if (cropSlices.isEmpty()) "Drag region 1 to keep" else "Drag region ${cropSlices.size + 1} to merge below",
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Bottom tool controls
                Surface(color = Color(0xFF141418), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Color palette + pinned Clear button on the right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (activeTool == RedactTool.SOLID_BOX || activeTool == RedactTool.BRUSH || activeTool == RedactTool.EYEDROPPER) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    presetColors.forEach { c ->
                                        val isSel = c == selectedColor
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color(0xFFFF9800) else Color.White.copy(alpha = 0.4f), CircleShape)
                                                .clickable { selectedColor = c },
                                        )
                                    }
                                    if (presetColors.none { it == selectedColor }) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(selectedColor)
                                                .border(2.5.dp, Color(0xFFFF9800), CircleShape),
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (activeTool == RedactTool.MULTI_CROP) {
                                        if (cropSlices.isEmpty()) "Original image" else "${cropSlices.size} crop slice(s)"
                                    } else {
                                        "Drag to blur / pixelate"
                                    },
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.weight(1f).padding(start = 2.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (hasAnyEdits) Color(0xFFE53935).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f),
                                border = androidx.compose.foundation.BorderStroke(
                                    0.8.dp,
                                    if (hasAnyEdits) Color(0xFFEF5350).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.18f),
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable(enabled = !working && hasAnyEdits) { performClearAll() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Clear all edits",
                                        tint = if (hasAnyEdits) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        "Clear",
                                        color = if (hasAnyEdits) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.3f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        if (activeTool == RedactTool.BRUSH) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Size", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                Slider(
                                    value = brushWidthFraction,
                                    onValueChange = { brushWidthFraction = it },
                                    valueRange = 0.015f..0.12f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(24.dp),
                                )
                            }
                        }

                        // Tool buttons
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RedactTool.values().forEach { tool ->
                                val selected = activeTool == tool
                                val icon = when (tool) {
                                    RedactTool.MULTI_CROP -> Icons.Default.Crop
                                    RedactTool.SOLID_BOX -> Icons.Default.CropSquare
                                    RedactTool.EYEDROPPER -> Icons.Default.Colorize
                                    RedactTool.BRUSH -> Icons.Default.Brush
                                    RedactTool.BLUR -> Icons.Default.GridOn
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFFFF9800) else Color.White.copy(alpha = 0.1f),
                                    modifier = Modifier.clickable { activeTool = tool },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(icon, null, tint = if (selected) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                                        Text(tool.label, color = if (selected) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }

                        // Folder / Share / Undo / Redo / Save actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !working) { saveToFolderLauncher.launch(baseName) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = "Folder", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("Folder", color = Color.White, fontSize = 10.sp)
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !working) {
                                        working = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    val merged = renderEditedBitmap(androidSource, operations.toList(), cropSlices.toList())
                                                    val outDir = File(context.cacheDir, "camera").apply { mkdirs() }
                                                    val outFile = File(outDir, baseName)
                                                    FileOutputStream(outFile).use { merged.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", outFile)
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "image/png"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    withContext(Dispatchers.Main) {
                                                        context.startActivity(Intent.createChooser(intent, "Share edited image"))
                                                    }
                                                    true
                                                }.getOrDefault(false)
                                            }
                                            working = false
                                            if (!ok) Toast.makeText(context, "Share failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("Share", color = Color.White, fontSize = 10.sp)
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !working && canUndo) { performUndo() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    "Undo",
                                    color = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f),
                                    fontSize = 10.sp,
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !working && canRedo) { performRedo() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = "Redo",
                                    tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    "Redo",
                                    color = if (canRedo) Color.White else Color.White.copy(alpha = 0.3f),
                                    fontSize = 10.sp,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                enabled = !working,
                                onClick = { showSaveChooser = true },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                if (working) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
                                } else {
                                    Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(5.dp))
                                Text("Save", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveChooser) {
        AlertDialog(
            onDismissRequest = { showSaveChooser = false },
            containerColor = Color(0xFF18181B),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Save Image") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showSaveChooser = false
                            saveToFolderLauncher.launch(baseName)
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Folder / Location…", fontSize = 13.sp)
                    }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showSaveChooser = false
                            working = true
                            scope.launch {
                                val merged = withContext(Dispatchers.IO) {
                                    renderEditedBitmap(androidSource, operations.toList(), cropSlices.toList())
                                }
                                val saved = saveBitmapToGallery(context, merged, baseName)
                                working = false
                                Toast.makeText(
                                    context,
                                    if (saved) "Saved to Gallery (Pictures/MH Custom)" else "Failed to save",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                    ) {
                        Icon(Icons.Default.Download, null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Gallery (Pictures/MH Custom)", color = Color(0xFFFF9800), fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSaveChooser = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
            },
        )
    }
}
