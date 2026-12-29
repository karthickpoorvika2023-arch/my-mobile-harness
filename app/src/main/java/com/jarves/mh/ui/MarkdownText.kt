package com.jarves.mh.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.launch
import com.jarves.mh.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.res.stringResource
import com.jarves.mh.R
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.ui.theme.PocketOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalActiveProject = compositionLocalOf<Project?> { null }
val LocalMarkdownImageDeleter = compositionLocalOf<((String) -> Unit)?> { null }

internal fun removeMarkdownImageReference(markdown: String, targetSource: String): String {
    val cleanTarget = targetSource.trim().removePrefix("<").removeSuffix(">")
    val targetLeaf = cleanTarget.substringBefore('?').substringBefore('#').substringAfterLast('/').trim()
    fun matchesTarget(candidateRaw: String): Boolean {
        val candidate = candidateRaw.trim().removePrefix("<").removeSuffix(">")
        if (candidate.equals(cleanTarget, ignoreCase = true)) return true
        if (targetLeaf.isNotBlank()) {
            val candPath = candidate.substringBefore('?').substringBefore('#')
            val candLeaf = candPath.substringAfterLast('/')
            if (candLeaf.equals(targetLeaf, ignoreCase = true)) return true
        }
        return false
    }

    var result = markdown
    result = MARKDOWN_IMAGE_REGEX.replace(result) { m ->
        if (matchesTarget(m.groupValues[2])) "" else m.value
    }
    result = MARKDOWN_IMAGE_LINK_REGEX.replace(result) { m ->
        if (matchesTarget(m.groupValues[2])) "" else m.value
    }
    result = result.lines().mapNotNull { line ->
        val trimmed = line.trim().removeSurrounding("`")
        if (trimmed.isNotEmpty() && matchesTarget(trimmed)) {
            null
        } else {
            var updatedLine = line
            if (targetLeaf.isNotBlank()) {
                updatedLine = BARE_IMAGE_FILENAME_REGEX.replace(updatedLine) { m ->
                    if (matchesTarget(m.groupValues[1])) "" else m.value
                }
            }
            updatedLine.trimEnd()
        }
    }.joinToString("\n")
    return result.replace(Regex("\n{3,}"), "\n\n").trim()
}

private val MARKDOWN_IMAGE_REGEX = Regex("""!\[([^\]]*)]\(([^)]+)\)""")
private val MARKDOWN_IMAGE_LINK_REGEX = Regex("""(?<!\!)\[([^\]]*)]\(([^)]+)\)""")
private val BARE_IMAGE_FILENAME_REGEX = Regex("""(?<![A-Za-z0-9_./:-])([A-Za-z0-9_.-]+\.(?:png|jpe?g|webp|gif|bmp))(?![A-Za-z0-9_])""", setOf(RegexOption.IGNORE_CASE))
private val INLINE_IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")

private fun extractEmbeddedImageRefs(text: String): List<Pair<String, String>> {
    val found = mutableListOf<Pair<String, String>>()
    val seen = mutableSetOf<String>()
    fun addIfImage(label: String, rawTarget: String) {
        val cleaned = rawTarget.trim().removePrefix("<").removeSuffix(">")
        val pathOnly = cleaned.substringBefore('?').substringBefore('#')
        val ext = pathOnly.substringAfterLast('.', "").lowercase()
        if (ext in INLINE_IMAGE_EXTENSIONS && seen.add(cleaned)) {
            found += (label.ifBlank { pathOnly.substringAfterLast('/') }) to cleaned
        }
    }
    MARKDOWN_IMAGE_LINK_REGEX.findAll(text).forEach { m ->
        addIfImage(m.groupValues[1], m.groupValues[2])
    }
    BARE_IMAGE_FILENAME_REGEX.findAll(text).forEach { m ->
        val filename = m.groupValues[1]
        if (seen.none { it.endsWith(filename, ignoreCase = true) }) {
            addIfImage(filename, filename)
        }
    }
    return found
}

private val inlineMarkdownImageCache = object : LruCache<String, ImageBitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        (value.width * value.height * 4).coerceAtLeast(1)
}

private sealed interface MarkdownBlock {
    data class Header(val level: Int, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class BulletItem(val depth: Int, val text: String) : MarkdownBlock
    data class NumberedItem(val number: String, val text: String) : MarkdownBlock
    data class BlockQuote(val text: String) : MarkdownBlock
    data class Image(val alt: String, val source: String) : MarkdownBlock
    object HorizontalRule : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    onRunCode: ((String) -> Unit)? = null,
    onOpenUrl: ((String) -> Unit)? = LocalInAppBrowserOpener.current,
    project: Project? = LocalActiveProject.current,
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Header -> HeaderBlock(block, onOpenUrl)
                is MarkdownBlock.CodeBlock -> CodeSnippetBlock(block, onRunCode)
                is MarkdownBlock.BulletItem -> BulletBlock(block, color, onOpenUrl)
                is MarkdownBlock.NumberedItem -> NumberedBlock(block, color, onOpenUrl)
                is MarkdownBlock.BlockQuote -> QuoteBlock(block, onOpenUrl)
                is MarkdownBlock.Image -> InlineMarkdownImageBlock(block.alt, block.source, project)
                is MarkdownBlock.HorizontalRule -> HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdown(block.text, onOpenUrl),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = color,
                    )
                    val embeddedImages = remember(block.text) { extractEmbeddedImageRefs(block.text) }
                    embeddedImages.forEach { (alt, src) ->
                        InlineMarkdownImageBlock(alt, src, project)
                    }
                }
            }
        }
    }
}

private fun resolveMarkdownImageFile(context: Context, project: Project?, rawSource: String): File? {
    val cleaned = rawSource.trim().removePrefix("<").removeSuffix(">")
    if (cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true)) {
        return null
    }
    val pathPart = when {
        cleaned.startsWith("file://", ignoreCase = true) -> {
            runCatching { Uri.parse(cleaned).path.orEmpty() }.getOrDefault(cleaned.removePrefix("file://"))
        }
        else -> cleaned
    }
    if (pathPart.isBlank()) return null

    val leaf = pathPart.substringBefore('?').substringBefore('#').substringAfterLast('/').trim()
    val runtimeRoot = File(context.filesDir, "runtime/ubuntu")
    val agyAccountsDir = File(context.filesDir, "runtime/agy-accounts")
    val agyProfileDirs = runCatching {
        agyAccountsDir.listFiles()?.filter { it.isDirectory }.orEmpty()
    }.getOrDefault(emptyList())

    val candidates = buildList {
        if (pathPart.startsWith("/")) add(File(pathPart))
        if (project != null) {
            val base = File(context.filesDir, "workspaces/${project.id}")
            val root = if (project.rootPath.isBlank()) base else File(base, project.rootPath)
            add(File(root, pathPart.removePrefix("/")))
            add(File(base, pathPart.removePrefix("/")))
            if (leaf.isNotBlank()) {
                add(File(root, leaf))
                add(File(base, leaf))
                add(File(root, "images/$leaf"))
                add(File(root, "attachments/$leaf"))
                add(File(root, "generated/$leaf"))
                add(File(root, "library/$leaf"))
                add(File(base, "images/$leaf"))
                add(File(base, "attachments/$leaf"))
                add(File(base, "generated/$leaf"))
                add(File(base, "library/$leaf"))
            }
            val guestPrefix = "/workspace/${project.slug}/"
            if (pathPart.startsWith(guestPrefix)) {
                add(File(root, pathPart.removePrefix(guestPrefix)))
                add(File(base, pathPart.removePrefix(guestPrefix)))
            }
            if (pathPart.startsWith("/workspace/")) {
                val afterWorkspace = pathPart.removePrefix("/workspace/").substringAfter('/', "")
                if (afterWorkspace.isNotBlank()) {
                    add(File(root, afterWorkspace))
                    add(File(base, afterWorkspace))
                }
            }
        }
        // PRoot Linux guest paths (e.g. /root/.gemini/antigravity-cli/brain/<id>/<file>.jpg)
        if (pathPart.startsWith("/root/") || pathPart.startsWith("/home/") || pathPart.startsWith("/tmp/")) {
            add(File(runtimeRoot, pathPart.removePrefix("/")))
        }
        val agyGuestPrefix = "/root/.gemini/antigravity-cli/"
        if (pathPart.startsWith(agyGuestPrefix)) {
            val rel = pathPart.removePrefix(agyGuestPrefix)
            add(File(runtimeRoot, "root/.gemini/antigravity-cli/$rel"))
            agyProfileDirs.forEach { acctDir ->
                add(File(acctDir, "antigravity-cli/$rel"))
            }
        }
    }

    val filesRootPath = runCatching { context.filesDir.canonicalFile.toPath() }.getOrNull()
    val cacheRootPath = runCatching { context.cacheDir.canonicalFile.toPath() }.getOrNull()
    fun isAllowedFile(candidate: File): File? = runCatching {
        val canonical = candidate.canonicalFile
        val path = canonical.toPath()
        if (canonical.isFile && (
                (filesRootPath != null && path.startsWith(filesRootPath)) ||
                    (cacheRootPath != null && path.startsWith(cacheRootPath))
                )
        ) canonical else null
    }.getOrNull()

    candidates.firstNotNullOfOrNull(::isAllowedFile)?.let { return it }

    // Fallback: bounded search by filename inside Antigravity brain artifact dirs and standalone-chat dirs.
    if (leaf.isNotBlank() && leaf.substringAfterLast('.', "").lowercase() in INLINE_IMAGE_EXTENSIONS) {
        val searchRoots = buildList {
            if (project != null) {
                val base = File(context.filesDir, "workspaces/${project.id}")
                add(File(base, "attachments"))
                add(File(base, "images"))
                add(File(base, "generated"))
                add(File(base, "library"))
            }
            add(File(runtimeRoot, "root/.gemini/antigravity-cli/brain"))
            agyProfileDirs.forEach { acctDir ->
                add(File(acctDir, "antigravity-cli/brain"))
            }
        }
        for (dir in searchRoots) {
            if (!dir.isDirectory) continue
            val match = runCatching {
                dir.walkTopDown()
                    .maxDepth(3)
                    .firstOrNull { it.isFile && it.name.equals(leaf, ignoreCase = true) }
            }.getOrNull()
            if (match != null) {
                isAllowedFile(match)?.let { return it }
            }
        }
    }
    return null
}

private fun loadMarkdownImageBitmap(context: Context, project: Project?, rawSource: String): ImageBitmap? {
    val cacheKey = "${project?.id.orEmpty()}:${rawSource.trim()}"
    inlineMarkdownImageCache.get(cacheKey)?.let { return it }
    val bitmap = runCatching {
        val localFile = resolveMarkdownImageFile(context, project, rawSource)
        if (localFile != null) {
            val source = ImageDecoder.createSource(localFile)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > 1080) {
                    val scale = 1080f / longest.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }.asImageBitmap()
        } else if (rawSource.startsWith("http://", ignoreCase = true) || rawSource.startsWith("https://", ignoreCase = true)) {
            val conn = (URL(rawSource.trim()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } finally {
                conn.disconnect()
            }
        } else {
            null
        }
    }.getOrNull() ?: return null
    inlineMarkdownImageCache.put(cacheKey, bitmap)
    return bitmap
}

@Composable
private fun InlineMarkdownImageBlock(
    alt: String,
    source: String,
    project: Project?,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val onDeleteImage = LocalMarkdownImageDeleter.current
    val imageMeta = LocalMarkdownImageMeta.current
    var fullScreen by rememberSaveable(source) { mutableStateOf(false) }
    var showRedactEditor by rememberSaveable(source) { mutableStateOf(false) }
    var saveMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val originalSourceFile = imageMeta?.originalSourceFile?.takeIf { it.isFile }
    val originalThumbState = produceState<ImageBitmap?>(
        initialValue = null,
        key1 = originalSourceFile?.absolutePath,
    ) {
        val file = originalSourceFile ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 200) sample *= 2
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )?.asImageBitmap()
            }.getOrNull()
        }
    }
    val bitmapState = produceState<Pair<Boolean, ImageBitmap?>>(
        initialValue = false to null,
        key1 = project?.id,
        key2 = source,
    ) {
        val decoded = withContext(Dispatchers.IO) { loadMarkdownImageBitmap(context, project, source) }
        value = true to decoded
    }
    val (loaded, bitmap) = bitmapState.value
    val label = alt.ifBlank { source.substringAfterLast('/').substringBefore('?').ifBlank { "Image" } }
    val safeFilename = remember(label) {
        label.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "generated-image.png" }
    }
    val saveCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/*"),
    ) { destUri ->
        if (destUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val localFile = resolveMarkdownImageFile(context, project, source)
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        if (localFile != null && localFile.isFile) {
                            localFile.inputStream().use { it.copyTo(out) }
                        } else {
                            return@runCatching false
                        }
                    } ?: return@runCatching false
                    true
                }.getOrDefault(false)
            }
            if (saved) {
                Toast.makeText(context, context.getString(R.string.inline_image_saved, safeFilename), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val saveToProjectImages: () -> Unit = {
        val activeProject = project
        if (activeProject != null) {
            scope.launch {
                val destName = withContext(Dispatchers.IO) {
                    runCatching {
                        val localFile = resolveMarkdownImageFile(context, activeProject, source) ?: return@runCatching null
                        val base = File(context.filesDir, "workspaces/${activeProject.id}")
                        val root = if (activeProject.rootPath.isBlank()) base else File(base, activeProject.rootPath)
                        val imagesDir = File(root, "images").apply { mkdirs() }
                        var dest = File(imagesDir, safeFilename)
                        if (dest.canonicalFile != localFile.canonicalFile) {
                            localFile.copyTo(dest, overwrite = true)
                        }
                        "images/${dest.name}"
                    }.getOrNull()
                }
                if (destName != null) {
                    Toast.makeText(context, context.getString(R.string.inline_image_saved, destName), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (bitmap != null) {
        val shareCurrentImage: () -> Unit = {
            scope.launch {
                val localFile = withContext(Dispatchers.IO) { resolveMarkdownImageFile(context, project, source) }
                shareGeneratedImage(
                    context = context,
                    localFile = localFile,
                    bitmap = bitmap.asAndroidBitmap(),
                    filename = safeFilename,
                    caption = label.takeIf { it.isNotBlank() && it != "Image" },
                )
            }
        }
        val saveToGalleryNow: () -> Unit = {
            scope.launch {
                val localFile = withContext(Dispatchers.IO) { resolveMarkdownImageFile(context, project, source) }
                val saved = if (localFile != null && localFile.isFile) {
                    saveImageFileToGallery(context, localFile, safeFilename)
                } else {
                    saveBitmapToGallery(context, bitmap.asAndroidBitmap(), safeFilename)
                }
                Toast.makeText(
                    context,
                    if (saved) "Saved to Gallery (Pictures/MH Custom)" else "Failed to save",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (imageMeta != null) 20.dp else 12.dp))
                    .clickable { fullScreen = true },
                shape = RoundedCornerShape(if (imageMeta != null) 20.dp else 12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = if (imageMeta != null) 420.dp else 320.dp),
                            contentScale = ContentScale.Crop,
                        )
                        // Bottom-left circular original uploaded photo thumbnail (tap to view original)
                        val origThumb = originalThumbState.value
                        if (origThumb != null && originalSourceFile != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 12.dp, bottom = 12.dp)
                                    .size(44.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .border(2.dp, Color.White, CircleShape)
                                    .clickable {
                                        imageMeta?.onPreviewOriginal?.invoke(originalSourceFile)
                                    },
                            ) {
                                Image(
                                    bitmap = origThumb,
                                    contentDescription = "Original photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        // Bottom-right quick Share button overlay
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = 12.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable { shareCurrentImage() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share image",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    if (imageMeta == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box {
                                TextButton(onClick = { saveMenuOpen = true }) {
                                    Icon(Icons.Default.Download, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.inline_image_save), fontSize = 11.sp)
                                }
                                DropdownMenu(expanded = saveMenuOpen, onDismissRequest = { saveMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Save to Gallery") },
                                        onClick = { saveMenuOpen = false; saveToGalleryNow() },
                                    )
                                    if (project != null) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.inline_image_save_project)) },
                                            onClick = { saveMenuOpen = false; saveToProjectImages() },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.inline_image_save_choose)) },
                                        onClick = { saveMenuOpen = false; saveCopyLauncher.launch(safeFilename) },
                                    )
                                }
                            }
                            if (onDeleteImage != null) {
                                IconButton(
                                    onClick = { confirmDelete = true },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ChatGPT-style action row below generated image: Copy, Like, Dislike, More (⋮) + Time · Date · Year
            if (imageMeta != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = {
                            val toCopy = imageMeta.promptText?.takeIf(String::isNotBlank) ?: label
                            clipboard.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = if (imageMeta.reaction == "like") null else "like"
                            imageMeta.onSetReaction?.invoke(next)
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        val isLiked = imageMeta.reaction == "like"
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "Like",
                            tint = if (isLiked) Color(0xFF2563EB) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = if (imageMeta.reaction == "dislike") null else "dislike"
                            imageMeta.onSetReaction?.invoke(next)
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        val isDisliked = imageMeta.reaction == "dislike"
                        Icon(
                            imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                            contentDescription = "Dislike",
                            tint = if (isDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { moreMenuOpen = true },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = moreMenuOpen,
                            onDismissRequest = { moreMenuOpen = false },
                        ) {
                            imageMeta.timestampMillis?.let { ts ->
                                Text(
                                    text = formatRelativeMenuTimestamp(ts),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                            if (imageMeta.onBranchInNewChat != null) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Filled.CallSplit,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    },
                                    text = { Text("Branch in new chat", fontWeight = FontWeight.Medium) },
                                    onClick = {
                                        moreMenuOpen = false
                                        imageMeta.onBranchInNewChat.invoke()
                                    },
                                )
                            }
                            if (imageMeta.onRegenerate != null) {
                                if (imageMeta.onBranchInNewChat != null) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Refresh, null, Modifier.size(19.dp)) },
                                    text = { Text("Retry", fontWeight = FontWeight.Medium) },
                                    onClick = {
                                        moreMenuOpen = false
                                        imageMeta.onRegenerate.invoke()
                                    },
                                )
                            }
                            if (imageMeta.onBranchInNewChat != null || imageMeta.onRegenerate != null) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)) },
                                text = { Text("Share image") },
                                onClick = {
                                    moreMenuOpen = false
                                    shareCurrentImage()
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Download, null, Modifier.size(18.dp)) },
                                text = { Text("Save to Gallery") },
                                onClick = {
                                    moreMenuOpen = false
                                    saveToGalleryNow()
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.FolderOpen, null, Modifier.size(18.dp)) },
                                text = { Text(stringResource(R.string.inline_image_save_choose)) },
                                onClick = {
                                    moreMenuOpen = false
                                    saveCopyLauncher.launch(safeFilename)
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(18.dp)) },
                                text = { Text("Edit / Redact") },
                                onClick = {
                                    moreMenuOpen = false
                                    showRedactEditor = true
                                },
                            )
                            if (imageMeta.onRefineImage != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp)) },
                                    text = { Text("Refine / Voice edit") },
                                    onClick = {
                                        moreMenuOpen = false
                                        scope.launch {
                                            val localFile = withContext(Dispatchers.IO) {
                                                resolveMarkdownImageFile(context, project, source)
                                            }
                                            if (localFile != null && localFile.isFile) {
                                                imageMeta.onRefineImage.invoke(localFile)
                                            } else {
                                                Toast.makeText(context, "Image file not ready", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                )
                            }
                            if (originalSourceFile != null && imageMeta.onPreviewOriginal != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Image, null, Modifier.size(18.dp)) },
                                    text = { Text("View original photo") },
                                    onClick = {
                                        moreMenuOpen = false
                                        imageMeta.onPreviewOriginal.invoke(originalSourceFile)
                                    },
                                )
                            }
                            if (!imageMeta.promptText.isNullOrBlank()) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp)) },
                                    text = { Text("Copy prompt") },
                                    onClick = {
                                        moreMenuOpen = false
                                        clipboard.setText(AnnotatedString(imageMeta.promptText))
                                        Toast.makeText(context, "Prompt copied", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                            if (onDeleteImage != null) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error) },
                                    text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        moreMenuOpen = false
                                        confirmDelete = true
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    imageMeta.timestampMillis?.let { ts ->
                        Text(
                            text = formatFullImageTimestamp(ts),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (confirmDelete && onDeleteImage != null) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                title = { Text("Delete this image?") },
                text = { Text("Only \"$label\" will be removed. Other images and messages in this chat stay untouched.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        onDeleteImage(source)
                    }) {
                        Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
        if (showRedactEditor) {
            ImageRedactEditorDialog(
                sourceBitmap = bitmap,
                defaultFileName = safeFilename,
                onDismiss = { showRedactEditor = false },
            )
        }
        if (fullScreen) {
            MagicFullscreenImageViewer(
                bitmap = bitmap,
                label = label,
                safeFilename = safeFilename,
                onEditRedact = {
                    fullScreen = false
                    showRedactEditor = true
                },
                onSaveToGallery = {
                    scope.launch {
                        val localFile = withContext(Dispatchers.IO) { resolveMarkdownImageFile(context, project, source) }
                        val saved = if (localFile != null && localFile.isFile) {
                            saveImageFileToGallery(context, localFile, safeFilename)
                        } else {
                            saveBitmapToGallery(context, bitmap.asAndroidBitmap(), safeFilename)
                        }
                        Toast.makeText(
                            context,
                            if (saved) "Saved to Gallery (Pictures/MH Custom)" else "Failed to save",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onDismiss = { fullScreen = false },
            )
        }
    } else if (!loaded) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Image unavailable: $label",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onDeleteImage != null) {
                IconButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        if (confirmDelete && onDeleteImage != null) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                title = { Text("Delete this image?") },
                text = { Text("Only \"$label\" will be removed from this message.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        onDeleteImage(source)
                    }) {
                        Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
    }
}

private fun looksLikeStandaloneImageSource(line: String): Boolean {
    val trimmed = line.trim().removeSurrounding("`")
    if (trimmed.isEmpty() || trimmed.contains(' ')) return false
    val pathWithoutQuery = trimmed.substringBefore('?').substringBefore('#')
    val ext = pathWithoutQuery.substringAfterLast('.', "").lowercase()
    return ext in INLINE_IMAGE_EXTENSIONS && (
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true) ||
            trimmed.startsWith("/") ||
            trimmed.contains('/') ||
            BARE_IMAGE_FILENAME_REGEX.matches(trimmed)
        )
}

@Composable
private fun HeaderBlock(header: MarkdownBlock.Header, onOpenUrl: ((String) -> Unit)?) {
    val style = when (header.level) {
        1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp)
        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp)
        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
    Text(
        text = formatInlineMarkdown(header.text, onOpenUrl),
        style = style,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun BulletBlock(item: MarkdownBlock.BulletItem, color: Color, onOpenUrl: ((String) -> Unit)?) {
    val project = LocalActiveProject.current
    val embeddedImages = remember(item.text) { extractEmbeddedImageRefs(item.text) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (item.depth * 14).dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, end = 8.dp)
                    .size(5.dp)
                    .background(PocketOrange, CircleShape),
            )
            Text(
                text = formatInlineMarkdown(item.text, onOpenUrl),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = color,
                modifier = Modifier.weight(1f),
            )
        }
        embeddedImages.forEach { (alt, src) ->
            InlineMarkdownImageBlock(alt, src, project)
        }
    }
}

@Composable
private fun NumberedBlock(item: MarkdownBlock.NumberedItem, color: Color, onOpenUrl: ((String) -> Unit)?) {
    val project = LocalActiveProject.current
    val embeddedImages = remember(item.text) { extractEmbeddedImageRefs(item.text) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = item.number,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = PocketOrange),
                modifier = Modifier.padding(end = 6.dp),
            )
            Text(
                text = formatInlineMarkdown(item.text, onOpenUrl),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = color,
                modifier = Modifier.weight(1f),
            )
        }
        embeddedImages.forEach { (alt, src) ->
            InlineMarkdownImageBlock(alt, src, project)
        }
    }
}

@Composable
private fun QuoteBlock(quote: MarkdownBlock.BlockQuote, onOpenUrl: ((String) -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(24.dp)
                .background(PocketOrange, RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = formatInlineMarkdown(quote.text, onOpenUrl),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun CodeSnippetBlock(block: MarkdownBlock.CodeBlock, onRunCode: ((String) -> Unit)?) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF14171E),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF2A2E39), RoundedCornerShape(12.dp)),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1C202B))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = block.language.ifBlank { stringResource(R.string.ws_md_code_label) },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF9AA0A6),
                    fontFamily = FontFamily.Monospace,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val shellLanguage = block.language.lowercase() in setOf("", "bash", "sh", "shell", "zsh", "console", "terminal")
                    if (onRunCode != null && shellLanguage) {
                        IconButton(
                            onClick = { onRunCode(block.code.trim()) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.ws_md_run_in_terminal),
                                tint = PocketOrange,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(block.code))
                            copied = true
                            scope.launch {
                                delay(2000)
                                copied = false
                            }
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.ws_md_copy_code),
                            tint = if (copied) PocketOrange else Color(0xFF9AA0A6),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                Text(
                    text = block.code,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Color(0xFFE2E8F0),
                )
            }
        }
    }
}

private fun AnnotatedString.Builder.appendLink(
    label: String,
    url: String,
    linkStyle: SpanStyle,
    onOpenUrl: ((String) -> Unit)?,
) {
    val safeUrl = sanitizeClickableUrl(url)
    if (safeUrl != null && onOpenUrl != null) {
        pushLink(
            LinkAnnotation.Clickable(
                tag = "url",
                styles = TextLinkStyles(style = linkStyle),
                linkInteractionListener = { onOpenUrl(safeUrl) },
            ),
        )
        append(label)
        pop()
    } else {
        withStyle(linkStyle) {
            append(label)
        }
    }
}

private fun findClosingParen(text: String, openParen: Int): Int {
    var depth = 0
    for (idx in openParen until text.length) {
        when (text[idx]) {
            '(' -> depth++
            ')' -> {
                depth--
                if (depth == 0) return idx
            }
        }
    }
    return -1
}

@Composable
internal fun rememberLinkifiedPlainText(
    text: String,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    onOpenUrl: ((String) -> Unit)? = LocalInAppBrowserOpener.current,
): AnnotatedString {
    val linkStyle = remember(linkColor) {
        SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium,
        )
    }
    return remember(text, linkStyle, onOpenUrl) {
        val ranges = findUrlRanges(text)
        if (ranges.isEmpty()) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                var cursor = 0
                for (range in ranges) {
                    if (range.first > cursor) {
                        append(text.substring(cursor, range.first))
                    }
                    val url = text.substring(range.first, range.last + 1)
                    appendLink(label = url, url = url, linkStyle = linkStyle, onOpenUrl = onOpenUrl)
                    cursor = range.last + 1
                }
                if (cursor < text.length) {
                    append(text.substring(cursor))
                }
            }
        }
    }
}

@Composable
private fun formatInlineMarkdown(
    text: String,
    onOpenUrl: ((String) -> Unit)?,
): AnnotatedString {
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val codeColor = PocketOrange
    val primaryColor = MaterialTheme.colorScheme.primary

    return remember(text, codeBg, codeColor, primaryColor, onOpenUrl) {
        val linkStyle = SpanStyle(
            color = primaryColor,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium,
        )
        val bareUrlRanges = findUrlRanges(text)
        val bareUrlByStart = bareUrlRanges.associateBy { it.first }
        buildAnnotatedString {
            var i = 0
            val len = text.length

            while (i < len) {
                when {
                    // Inline Code: `code`
                    text[i] == '`' -> {
                        val end = text.indexOf('`', i + 1)
                        if (end != -1) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = FontFamily.Monospace,
                                    background = codeBg,
                                    color = codeColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            ) {
                                append(" ${text.substring(i + 1, end)} ")
                            }
                            i = end + 1
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    // Bold & Italic: ***text***
                    text.startsWith("***", i) -> {
                        val end = text.indexOf("***", i + 3)
                        if (end != -1) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                                append(text.substring(i + 3, end))
                            }
                            i = end + 3
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    // Bold: **text** or __text__
                    text.startsWith("**", i) -> {
                        val end = text.indexOf("**", i + 2)
                        if (end != -1) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(text.substring(i + 2, end))
                            }
                            i = end + 2
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    text.startsWith("__", i) -> {
                        val end = text.indexOf("__", i + 2)
                        if (end != -1) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(text.substring(i + 2, end))
                            }
                            i = end + 2
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    // Italic: *text* (avoiding single bullet at start)
                    text[i] == '*' -> {
                        val end = text.indexOf('*', i + 1)
                        if (end != -1 && end > i + 1) {
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                                append(text.substring(i + 1, end))
                            }
                            i = end + 1
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    // Strikethrough: ~~text~~
                    text.startsWith("~~", i) -> {
                        val end = text.indexOf("~~", i + 2)
                        if (end != -1) {
                            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                                append(text.substring(i + 2, end))
                            }
                            i = end + 2
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    // Link: [label](url)
                    text[i] == '[' -> {
                        val closeBracket = text.indexOf(']', i + 1)
                        val openParen = if (closeBracket != -1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') closeBracket + 1 else -1
                        val closeParen = if (openParen != -1) findClosingParen(text, openParen) else -1

                        if (closeBracket != -1 && openParen != -1 && closeParen != -1) {
                            val label = text.substring(i + 1, closeBracket)
                            val targetUrl = text.substring(openParen + 1, closeParen).trim()
                            appendLink(label = label, url = targetUrl, linkStyle = linkStyle, onOpenUrl = onOpenUrl)
                            i = closeParen + 1
                        } else {
                            append(text[i])
                            i++
                        }
                    }
                    // Bare URL: https://... or http://...
                    bareUrlByStart.containsKey(i) -> {
                        val urlRange = bareUrlByStart.getValue(i)
                        val url = text.substring(urlRange.first, urlRange.last + 1)
                        appendLink(label = url, url = url, linkStyle = linkStyle, onOpenUrl = onOpenUrl)
                        i = urlRange.last + 1
                    }
                    else -> {
                        append(text[i])
                        i++
                    }
                }
            }
        }
    }
}

private fun parseMarkdown(raw: String): List<MarkdownBlock> {
    val lines = raw.lines()
    val blocks = mutableListOf<MarkdownBlock>()
    var inCodeBlock = false
    var codeLang = ""
    val codeLines = mutableListOf<String>()
    val currentParagraphLines = mutableListOf<String>()

    fun flushParagraph() {
        if (currentParagraphLines.isNotEmpty()) {
            val text = currentParagraphLines.joinToString("\n").trim()
            if (text.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(text))
            }
            currentParagraphLines.clear()
        }
    }

    for (line in lines) {
        val trimmed = line.trim()

        if (trimmed.startsWith("```")) {
            if (inCodeBlock) {
                blocks.add(MarkdownBlock.CodeBlock(codeLang, codeLines.joinToString("\n")))
                codeLines.clear()
                codeLang = ""
                inCodeBlock = false
            } else {
                flushParagraph()
                inCodeBlock = true
                codeLang = trimmed.removePrefix("```").trim()
            }
            continue
        }

        if (inCodeBlock) {
            codeLines.add(line)
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            continue
        }

        // Markdown images: ![alt](path_or_url)
        val mdImgMatches = MARKDOWN_IMAGE_REGEX.findAll(trimmed).toList()
        if (mdImgMatches.isNotEmpty()) {
            flushParagraph()
            var cursor = 0
            mdImgMatches.forEach { match ->
                val before = trimmed.substring(cursor, match.range.first).trim()
                if (before.isNotEmpty()) blocks.add(MarkdownBlock.Paragraph(before))
                blocks.add(MarkdownBlock.Image(match.groupValues[1].trim(), match.groupValues[2].trim()))
                cursor = match.range.last + 1
            }
            val after = trimmed.substring(cursor).trim()
            if (after.isNotEmpty()) blocks.add(MarkdownBlock.Paragraph(after))
            continue
        }

        // Markdown image links: [label](image_path_or_url) -> render directly as image preview card
        val mdImgLinkMatches = MARKDOWN_IMAGE_LINK_REGEX.findAll(trimmed).filter { match ->
            val target = match.groupValues[2].trim().removePrefix("<").removeSuffix(">")
            val ext = target.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase()
            ext in INLINE_IMAGE_EXTENSIONS
        }.toList()
        if (mdImgLinkMatches.isNotEmpty()) {
            flushParagraph()
            var cursor = 0
            mdImgLinkMatches.forEach { match ->
                val before = trimmed.substring(cursor, match.range.first).trim()
                if (before.isNotEmpty()) blocks.add(MarkdownBlock.Paragraph(before))
                val label = match.groupValues[1].trim()
                val target = match.groupValues[2].trim().removePrefix("<").removeSuffix(">")
                blocks.add(MarkdownBlock.Image(label.ifBlank { target.substringAfterLast('/') }, target))
                cursor = match.range.last + 1
            }
            val after = trimmed.substring(cursor).trim()
            if (after.isNotEmpty()) blocks.add(MarkdownBlock.Paragraph(after))
            continue
        }

        // Standalone local or remote image path/URL line
        if (looksLikeStandaloneImageSource(trimmed)) {
            flushParagraph()
            val cleaned = trimmed.removeSurrounding("`")
            blocks.add(MarkdownBlock.Image(cleaned.substringAfterLast('/'), cleaned))
            continue
        }

        // Horizontal Rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            blocks.add(MarkdownBlock.HorizontalRule)
            continue
        }

        // Headings (#, ##, ###)
        if (trimmed.startsWith("#")) {
            flushParagraph()
            val level = trimmed.takeWhile { it == '#' }.length
            val text = trimmed.drop(level).trim()
            blocks.add(MarkdownBlock.Header(level, text))
            continue
        }

        // Blockquotes (> text)
        if (trimmed.startsWith(">")) {
            flushParagraph()
            val text = trimmed.removePrefix(">").trim()
            blocks.add(MarkdownBlock.BlockQuote(text))
            continue
        }

        // Unordered List (- item, * item, + item)
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ")) {
            flushParagraph()
            val indent = line.takeWhile { it.isWhitespace() }.length / 2
            val text = trimmed.substring(2).trim()
            blocks.add(MarkdownBlock.BulletItem(indent, text))
            continue
        }

        // Ordered List (1. item, 2. item)
        val orderedMatch = Regex("^([0-9]+[.)])\\s+(.*)").find(trimmed)
        if (orderedMatch != null) {
            flushParagraph()
            val num = orderedMatch.groupValues[1]
            val text = orderedMatch.groupValues[2]
            blocks.add(MarkdownBlock.NumberedItem(num, text))
            continue
        }

        // Normal paragraph text
        currentParagraphLines.add(line)
    }

    if (inCodeBlock) {
        blocks.add(MarkdownBlock.CodeBlock(codeLang, codeLines.joinToString("\n")))
    }
    flushParagraph()

    return blocks
}
