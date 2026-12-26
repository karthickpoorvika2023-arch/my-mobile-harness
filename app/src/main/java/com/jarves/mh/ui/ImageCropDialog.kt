package com.jarves.mh.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jarves.mh.R
import com.jarves.mh.model.ChatAttachment
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Normalized crop region expressed as fractions [0f..1f] of the source image dimensions. */
data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val isFullImage: Boolean
        get() = left <= 0.002f && top <= 0.002f && right >= 0.998f && bottom >= 0.998f

    fun clamped(minSize: Float = MIN_CROP_FRACTION): NormalizedCropRect {
        val safeMin = minSize.coerceIn(0.01f, 0.5f)
        val l = left.coerceIn(0f, 1f - safeMin)
        val t = top.coerceIn(0f, 1f - safeMin)
        val r = right.coerceIn(l + safeMin, 1f)
        val b = bottom.coerceIn(t + safeMin, 1f)
        return NormalizedCropRect(l, t, r, b)
    }

    fun toPixelBounds(imageWidth: Int, imageHeight: Int): PixelCropBounds {
        val w = imageWidth.coerceAtLeast(1)
        val h = imageHeight.coerceAtLeast(1)
        val safe = clamped(0.01f)
        val pxLeft = (safe.left * w).roundToInt().coerceIn(0, w - 1)
        val pxTop = (safe.top * h).roundToInt().coerceIn(0, h - 1)
        val pxRight = (safe.right * w).roundToInt().coerceIn(pxLeft + 1, w)
        val pxBottom = (safe.bottom * h).roundToInt().coerceIn(pxTop + 1, h)
        return PixelCropBounds(
            left = pxLeft,
            top = pxTop,
            width = pxRight - pxLeft,
            height = pxBottom - pxTop,
        )
    }

    companion object {
        const val MIN_CROP_FRACTION = 0.08f
        val Full = NormalizedCropRect(0f, 0f, 1f, 1f)
    }
}

data class PixelCropBounds(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

/** Image rectangle inside a container when drawn with [ContentScale.Fit]. */
data class ImageDisplayBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val isValid: Boolean get() = width > 1f && height > 1f
}

internal enum class CropHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
    INSIDE,
}

internal fun computeFittedImageBounds(
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Float,
    imageHeight: Float,
): ImageDisplayBounds {
    if (containerWidth <= 0f || containerHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) {
        return ImageDisplayBounds(0f, 0f, 0f, 0f)
    }
    val containerAspect = containerWidth / containerHeight
    val imageAspect = imageWidth / imageHeight
    val drawWidth: Float
    val drawHeight: Float
    if (imageAspect > containerAspect) {
        drawWidth = containerWidth
        drawHeight = containerWidth / imageAspect
    } else {
        drawHeight = containerHeight
        drawWidth = containerHeight * imageAspect
    }
    return ImageDisplayBounds(
        left = (containerWidth - drawWidth) / 2f,
        top = (containerHeight - drawHeight) / 2f,
        width = drawWidth,
        height = drawHeight,
    )
}

internal fun hitTestCropHandle(
    touchX: Float,
    touchY: Float,
    cropRect: NormalizedCropRect,
    imageBounds: ImageDisplayBounds,
    cornerRadiusPx: Float,
    edgeSlopPx: Float,
): CropHandle? {
    if (!imageBounds.isValid) return null
    val l = imageBounds.left + cropRect.left * imageBounds.width
    val t = imageBounds.top + cropRect.top * imageBounds.height
    val r = imageBounds.left + cropRect.right * imageBounds.width
    val b = imageBounds.top + cropRect.bottom * imageBounds.height

    val corners = listOf(
        CropHandle.TOP_LEFT to hypot(touchX - l, touchY - t),
        CropHandle.TOP_RIGHT to hypot(touchX - r, touchY - t),
        CropHandle.BOTTOM_LEFT to hypot(touchX - l, touchY - b),
        CropHandle.BOTTOM_RIGHT to hypot(touchX - r, touchY - b),
    )
    val nearestCorner = corners.minByOrNull { it.second }
    if (nearestCorner != null && nearestCorner.second <= cornerRadiusPx) {
        return nearestCorner.first
    }

    val withinVertical = touchY >= t - edgeSlopPx && touchY <= b + edgeSlopPx
    val withinHorizontal = touchX >= l - edgeSlopPx && touchX <= r + edgeSlopPx
    val nearLeft = withinVertical && abs(touchX - l) <= edgeSlopPx
    val nearRight = withinVertical && abs(touchX - r) <= edgeSlopPx
    val nearTop = withinHorizontal && abs(touchY - t) <= edgeSlopPx
    val nearBottom = withinHorizontal && abs(touchY - b) <= edgeSlopPx

    return when {
        nearLeft -> CropHandle.LEFT
        nearRight -> CropHandle.RIGHT
        nearTop -> CropHandle.TOP
        nearBottom -> CropHandle.BOTTOM
        touchX in l..r && touchY in t..b -> CropHandle.INSIDE
        else -> null
    }
}

internal fun dragCropRect(
    current: NormalizedCropRect,
    handle: CropHandle,
    deltaX: Float,
    deltaY: Float,
    minFraction: Float = NormalizedCropRect.MIN_CROP_FRACTION,
): NormalizedCropRect {
    val safeMin = minFraction.coerceIn(0.01f, 0.5f)
    return when (handle) {
        CropHandle.TOP_LEFT -> current.copy(
            left = (current.left + deltaX).coerceIn(0f, current.right - safeMin),
            top = (current.top + deltaY).coerceIn(0f, current.bottom - safeMin),
        )
        CropHandle.TOP_RIGHT -> current.copy(
            right = (current.right + deltaX).coerceIn(current.left + safeMin, 1f),
            top = (current.top + deltaY).coerceIn(0f, current.bottom - safeMin),
        )
        CropHandle.BOTTOM_LEFT -> current.copy(
            left = (current.left + deltaX).coerceIn(0f, current.right - safeMin),
            bottom = (current.bottom + deltaY).coerceIn(current.top + safeMin, 1f),
        )
        CropHandle.BOTTOM_RIGHT -> current.copy(
            right = (current.right + deltaX).coerceIn(current.left + safeMin, 1f),
            bottom = (current.bottom + deltaY).coerceIn(current.top + safeMin, 1f),
        )
        CropHandle.LEFT -> current.copy(
            left = (current.left + deltaX).coerceIn(0f, current.right - safeMin),
        )
        CropHandle.RIGHT -> current.copy(
            right = (current.right + deltaX).coerceIn(current.left + safeMin, 1f),
        )
        CropHandle.TOP -> current.copy(
            top = (current.top + deltaY).coerceIn(0f, current.bottom - safeMin),
        )
        CropHandle.BOTTOM -> current.copy(
            bottom = (current.bottom + deltaY).coerceIn(current.top + safeMin, 1f),
        )
        CropHandle.INSIDE -> {
            val w = current.right - current.left
            val h = current.bottom - current.top
            val newLeft = (current.left + deltaX).coerceIn(0f, (1f - w).coerceAtLeast(0f))
            val newTop = (current.top + deltaY).coerceIn(0f, (1f - h).coerceAtLeast(0f))
            NormalizedCropRect(newLeft, newTop, newLeft + w, newTop + h)
        }
    }
}

@Composable
internal fun AttachmentImagePreviewDialog(
    attachment: ChatAttachment,
    previewBitmap: ImageBitmap?,
    isPendingAttachment: Boolean,
    canCrop: Boolean,
    onDismiss: () -> Unit,
    onOpenExternal: (() -> Unit)?,
    onSaveCopy: (() -> Unit)? = null,
    onApplyCrop: ((NormalizedCropRect, () -> Unit) -> Unit)? = null,
) {
    var isCropping by remember(attachment.id, attachment.relativePath) { mutableStateOf(false) }
    var cropRect by remember(attachment.id, attachment.relativePath) { mutableStateOf(NormalizedCropRect.Full) }
    var cropSaving by remember(attachment.id, attachment.relativePath) { mutableStateOf(false) }
    var showRedactEditor by remember(attachment.id, attachment.relativePath) { mutableStateOf(false) }

    if (showRedactEditor && previewBitmap != null) {
        ImageRedactEditorDialog(
            sourceBitmap = previewBitmap,
            defaultFileName = attachment.displayName,
            onDismiss = { showRedactEditor = false },
        )
    }

    Dialog(
        onDismissRequest = { if (!cropSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(Modifier.fillMaxSize()) {
                // Top toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(start = 6.dp, end = 8.dp)) {
                        Text(
                            text = if (isCropping) stringResource(R.string.crop_title) else attachment.displayName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = if (isCropping && previewBitmap != null) {
                            val px = cropRect.toPixelBounds(previewBitmap.width, previewBitmap.height)
                            stringResource(R.string.crop_dimensions_hint, px.width, px.height)
                        } else {
                            formatPreviewSize(attachment.sizeBytes)
                        }
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                        )
                    }
                    if (!isCropping && canCrop && previewBitmap != null && onApplyCrop != null) {
                        IconButton(
                            onClick = {
                                cropRect = NormalizedCropRect.Full
                                isCropping = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = stringResource(R.string.crop_action),
                                tint = Color.White,
                            )
                        }
                    }
                    if (!isCropping && onSaveCopy != null) {
                        IconButton(onClick = onSaveCopy) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = stringResource(R.string.action_save),
                                tint = Color.White,
                            )
                        }
                    }
                    if (!isCropping && onOpenExternal != null) {
                        IconButton(onClick = onOpenExternal) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Launch,
                                contentDescription = stringResource(R.string.ws_open),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (isCropping && !cropSaving) {
                                isCropping = false
                                cropRect = NormalizedCropRect.Full
                            } else if (!cropSaving) {
                                onDismiss()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White,
                        )
                    }
                }

                // Image / interactive crop viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (isCropping) 16.dp else 12.dp, vertical = 10.dp)
                        .then(
                            if (!isCropping) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onDismiss,
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewBitmap != null) {
                        if (isCropping) {
                            InteractiveCropCanvas(
                                bitmap = previewBitmap,
                                contentDescription = attachment.displayName,
                                cropRect = cropRect,
                                onCropRectChange = { cropRect = it },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = attachment.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = attachment.displayName,
                            modifier = Modifier.size(48.dp),
                            tint = Color.White.copy(alpha = 0.6f),
                        )
                    }
                }

                // Bottom toolbar
                if (isCropping && previewBitmap != null && onApplyCrop != null) {
                    Surface(
                        color = Color(0xFF141416),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = { cropRect = NormalizedCropRect.Full },
                                enabled = !cropSaving && !cropRect.isFullImage,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (!cropSaving && !cropRect.isFullImage) Color.White else Color.White.copy(alpha = 0.35f),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stringResource(R.string.crop_reset),
                                    color = if (!cropSaving && !cropRect.isFullImage) Color.White else Color.White.copy(alpha = 0.35f),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    isCropping = false
                                    cropRect = NormalizedCropRect.Full
                                },
                                enabled = !cropSaving,
                            ) {
                                Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.85f))
                            }
                            Button(
                                onClick = {
                                    if (!cropSaving) {
                                        cropSaving = true
                                        onApplyCrop(cropRect) {
                                            cropSaving = false
                                            isCropping = false
                                            cropRect = NormalizedCropRect.Full
                                        }
                                    }
                                },
                                enabled = !cropSaving,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                if (cropSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(
                                        if (isPendingAttachment) R.string.crop_apply_replace else R.string.crop_apply_attach,
                                    ),
                                )
                            }
                        }
                    }
                } else if (previewBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    ) {
                        if (canCrop && onApplyCrop != null) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable {
                                    cropRect = NormalizedCropRect.Full
                                    isCropping = true
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Crop,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.crop_action),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                        Surface(
                            color = Color(0xFFFF9800).copy(alpha = 0.24f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { showRedactEditor = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB74D),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Edit / Hide",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveCropCanvas(
    bitmap: ImageBitmap,
    contentDescription: String,
    cropRect: NormalizedCropRect,
    onCropRectChange: (NormalizedCropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { 36.dp.toPx() }
    val edgeSlopPx = with(density) { 26.dp.toPx() }
    val handleLenPx = with(density) { 24.dp.toPx() }
    val handleStrokePx = with(density) { 4.dp.toPx() }
    val borderStrokePx = with(density) { 1.5.dp.toPx() }
    val gridStrokePx = with(density) { 0.8.dp.toPx() }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var activeHandle by remember { mutableStateOf<CropHandle?>(null) }
    var latestCropRect by remember { mutableStateOf(cropRect) }
    latestCropRect = cropRect

    val imageBounds = remember(containerSize, bitmap.width, bitmap.height) {
        computeFittedImageBounds(
            containerWidth = containerSize.width.toFloat(),
            containerHeight = containerSize.height.toFloat(),
            imageWidth = bitmap.width.toFloat(),
            imageHeight = bitmap.height.toFloat(),
        )
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .pointerInput(imageBounds) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        activeHandle = hitTestCropHandle(
                            touchX = startOffset.x,
                            touchY = startOffset.y,
                            cropRect = latestCropRect,
                            imageBounds = imageBounds,
                            cornerRadiusPx = cornerRadiusPx,
                            edgeSlopPx = edgeSlopPx,
                        )
                    },
                    onDragEnd = { activeHandle = null },
                    onDragCancel = { activeHandle = null },
                    onDrag = { change, dragAmount ->
                        val handle = activeHandle ?: return@detectDragGestures
                        if (!imageBounds.isValid) return@detectDragGestures
                        change.consume()
                        val updated = dragCropRect(
                            current = latestCropRect,
                            handle = handle,
                            deltaX = dragAmount.x / imageBounds.width,
                            deltaY = dragAmount.y / imageBounds.height,
                        )
                        latestCropRect = updated
                        onCropRectChange(updated)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!imageBounds.isValid) return@Canvas
            val cl = imageBounds.left + cropRect.left * imageBounds.width
            val ct = imageBounds.top + cropRect.top * imageBounds.height
            val cr = imageBounds.left + cropRect.right * imageBounds.width
            val cb = imageBounds.top + cropRect.bottom * imageBounds.height
            val cw = (cr - cl).coerceAtLeast(1f)
            val ch = (cb - ct).coerceAtLeast(1f)

            // Dimmed overlay outside the crop box (even-odd fill rule).
            val scrimPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(
                    Rect(
                        left = imageBounds.left,
                        top = imageBounds.top,
                        right = imageBounds.right,
                        bottom = imageBounds.bottom,
                    ),
                )
                addRect(Rect(left = cl, top = ct, right = cr, bottom = cb))
            }
            drawPath(path = scrimPath, color = Color.Black.copy(alpha = 0.6f))

            // Rule-of-thirds grid lines.
            val gridColor = Color.White.copy(alpha = 0.35f)
            for (i in 1..2) {
                val gx = cl + cw * (i / 3f)
                val gy = ct + ch * (i / 3f)
                drawLine(gridColor, Offset(gx, ct), Offset(gx, cb), strokeWidth = gridStrokePx)
                drawLine(gridColor, Offset(cl, gy), Offset(cr, gy), strokeWidth = gridStrokePx)
            }

            // Crisp border rectangle.
            drawRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(cl, ct),
                size = Size(cw, ch),
                style = Stroke(width = borderStrokePx),
            )

            // Touch-friendly corner L-brackets.
            val armW = handleLenPx.coerceAtMost(cw / 2.2f)
            val armH = handleLenPx.coerceAtMost(ch / 2.2f)
            val cornerColor = Color.White
            // Top-left
            drawLine(cornerColor, Offset(cl, ct), Offset(cl + armW, ct), handleStrokePx, StrokeCap.Square)
            drawLine(cornerColor, Offset(cl, ct), Offset(cl, ct + armH), handleStrokePx, StrokeCap.Square)
            // Top-right
            drawLine(cornerColor, Offset(cr, ct), Offset(cr - armW, ct), handleStrokePx, StrokeCap.Square)
            drawLine(cornerColor, Offset(cr, ct), Offset(cr, ct + armH), handleStrokePx, StrokeCap.Square)
            // Bottom-left
            drawLine(cornerColor, Offset(cl, cb), Offset(cl + armW, cb), handleStrokePx, StrokeCap.Square)
            drawLine(cornerColor, Offset(cl, cb), Offset(cl, cb - armH), handleStrokePx, StrokeCap.Square)
            // Bottom-right
            drawLine(cornerColor, Offset(cr, cb), Offset(cr - armW, cb), handleStrokePx, StrokeCap.Square)
            drawLine(cornerColor, Offset(cr, cb), Offset(cr, cb - armH), handleStrokePx, StrokeCap.Square)

            // Small midpoint edge ticks so users can see sides are draggable too.
            val tick = (handleLenPx * 0.65f).coerceAtMost(minOf(cw, ch) / 3f)
            val midX = (cl + cr) / 2f
            val midY = (ct + cb) / 2f
            drawLine(cornerColor, Offset(midX - tick / 2f, ct), Offset(midX + tick / 2f, ct), handleStrokePx * 0.85f, StrokeCap.Round)
            drawLine(cornerColor, Offset(midX - tick / 2f, cb), Offset(midX + tick / 2f, cb), handleStrokePx * 0.85f, StrokeCap.Round)
            drawLine(cornerColor, Offset(cl, midY - tick / 2f), Offset(cl, midY + tick / 2f), handleStrokePx * 0.85f, StrokeCap.Round)
            drawLine(cornerColor, Offset(cr, midY - tick / 2f), Offset(cr, midY + tick / 2f), handleStrokePx * 0.85f, StrokeCap.Round)
        }
    }
}

private fun formatPreviewSize(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> "%.1f KB".format(bytes / 1_024.0)
    else -> "%.1f MB".format(bytes / 1_048_576.0)
}
