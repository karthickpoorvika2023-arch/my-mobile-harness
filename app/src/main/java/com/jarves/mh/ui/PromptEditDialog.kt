package com.jarves.mh.ui

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PromptEditCorrectionResult(
    val en: String,
    val ta: String,
    val appliedSummaries: List<String>,
)

private data class QuickPromptTweak(
    val label: String,
    val spokenTrigger: String,
)

private val QUICK_PROMPT_TWEAKS = listOf(
    QuickPromptTweak("கண்ணாடி வேணாம்", "no sunglasses"),
    QuickPromptTweak("Film grain குறை", "no film grain"),
    QuickPromptTweak("சட்டை மாற்றாதே", "keep original outfit"),
    QuickPromptTweak("முடி மாற்றாதே", "keep original hair"),
    QuickPromptTweak("Date stamp வேணாம்", "no date stamp"),
    QuickPromptTweak("Bright daylight", "bright daylight"),
    QuickPromptTweak("Natural smile", "natural smile"),
    QuickPromptTweak("100% Face match", "strict exact face match"),
)

/**
 * Applies spoken or quick-chip corrections directly inside both English and Tamil prompts
 * so exact clauses (sunglasses, 35mm film grain, hairstyle, outfit, date stamp, backdrop, etc.)
 * are replaced cleanly in place instead of contradicting each other.
 */
fun applySpokenCorrectionsToPrompt(
    promptEn: String,
    promptTa: String,
    spoken: String,
): PromptEditCorrectionResult {
    val cleanSpoken = spoken.trim()
    if (cleanSpoken.isEmpty()) {
        return PromptEditCorrectionResult(promptEn, promptTa, emptyList())
    }
    var en = promptEn
    var ta = promptTa
    val lower = cleanSpoken.lowercase(Locale.ROOT)
    val applied = mutableListOf<String>()

    fun matchesAny(vararg tokens: String): Boolean = tokens.any { lower.contains(it) }

    // 1. Sunglasses / Eyewear removal
    val wantsNoGlasses = matchesAny(
        "no glass", "no sunglass", "remove glass", "remove sunglass", "without glass",
        "glasses venam", "glass venam", "kannadi venam", "kannadi vendam", "kannadi illa",
        "கண்ணாடி வேணாம்", "கண்ணாடி வேண்டாம்", "கண்ணாடி இல்லை", "கண்ணாடியை நீக்கு", "கூலிங் கிளாஸ் வேணாம்",
    )
    if (wantsNoGlasses) {
        en = en.replace(Regex("""classic aviator sunglasses,?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""aviator sunglasses,?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""sunglasses,?\s*""", RegexOption.IGNORE_CASE), "")
        if (ta.isNotBlank()) {
            ta = ta.replace(Regex("""aviator\s*கண்ணாடி,?\s*""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""கூலிங்\s*கிளாஸ்,?\s*""", RegexOption.IGNORE_CASE), "")
        }
        if (!en.contains("no sunglasses", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". No sunglasses or eyewear; show natural eyes clearly."
        }
        if (ta.isNotBlank() && !ta.contains("கண்ணாடி வேண்டாம்")) {
            ta = ta.trimEnd(' ', '.', ',') + ". கண்ணாடி வேண்டாம்; இயற்கையான கண்கள் தெளிவாகத் தெரிய வேண்டும்."
        }
        applied += "Removed sunglasses"
    }

    // 2. Film grain / 35mm sharpness cleanup
    val wantsCleanGrain = matchesAny(
        "no film grain", "less grain", "remove grain", "no grain", "grain venam", "35mm",
        "clean photo", "clear photo", "sharp photo", "sharpness", "hd quality",
        "கிரெயின்", "grain வேணாம்", "படம் தெளிவா", "தெளிவான",
    )
    if (wantsCleanGrain) {
        val enReplaced = en.replace(
            Regex("""warm analog 35mm film grain|warm 35mm film grain|analog 35mm film grain|analog film grain|35mm film grain|subtle film grain|film grain""", RegexOption.IGNORE_CASE),
            "clean sharp high-resolution natural photo quality (no heavy film grain)",
        )
        en = if (enReplaced != en) {
            enReplaced
        } else if (!en.contains("no heavy film grain", ignoreCase = true)) {
            en.trimEnd(' ', '.', ',') + ". Clean sharp natural photo quality with minimal/no film grain."
        } else en
        if (ta.isNotBlank()) {
            val taReplaced = ta.replace(
                Regex("""warm\s*35mm\s*film\s*grain|analog\s*35mm\s*film\s*grain|35mm\s*film\s*grain|film\s*grain""", RegexOption.IGNORE_CASE),
                "தெளிவான இயற்கை HD புகைப்படத் தரம் (film grain இல்லாமல்)",
            )
            ta = if (taReplaced != ta) taReplaced else "$ta. தெளிவான HD தரம், film grain குறைவாக."
        }
        applied += "Clean sharp / reduced film grain"
    }

    // 3. Keep original hairstyle
    val wantsSameHair = matchesAny(
        "keep original hair", "same hair", "keep hair", "natural hair", "don't change hair",
        "hair mathadha", "hair venam", "mudi mathadha", "முடி மாற்றாதே", "முடியை மாற்றாதே", "அதே முடி",
    )
    if (wantsSameHair) {
        en = en.replace(
            Regex("""vintage feathered hairstyle,?\s*|retro hairstyle,?\s*|feathered hairstyle,?\s*""", RegexOption.IGNORE_CASE),
            "exact original hairstyle unchanged, ",
        )
        if (!en.contains("exact original hairstyle", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". Keep the exact original hairstyle unchanged."
        }
        if (ta.isNotBlank()) {
            ta = ta.replace(Regex("""பழைய கால hairstyle,?\s*""", RegexOption.IGNORE_CASE), "ஒரிஜினல் hairstyle மாறாமல், ")
            if (!ta.contains("ஒரிஜினல் hairstyle")) {
                ta = ta.trimEnd(' ', '.', ',') + ". முடியை மாற்ற வேண்டாம்."
            }
        }
        applied += "Kept original hairstyle"
    }

    // 4. Keep original outfit / shirt / dress
    val wantsSameOutfit = matchesAny(
        "keep original outfit", "same outfit", "keep outfit", "same shirt", "keep shirt", "don't change shirt",
        "same dress", "keep dress", "shirt mathadha", "dress mathadha", "sattai mathadha",
        "சட்டை மாற்றாதே", "உடை மாற்றாதே", "அதே சட்டை", "அதே உடை", "டிரஸ் மாற்றாதே",
    )
    if (wantsSameOutfit) {
        en = en.replace(
            Regex("""colorful geometric '80s windbreaker/shirt,?\s*|'80s windbreaker/shirt,?\s*|geometric '80s windbreaker/shirt,?\s*""", RegexOption.IGNORE_CASE),
            "exact original clothing and outfit unchanged, ",
        )
        if (!en.contains("exact original clothing", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". Keep the exact original shirt/outfit unchanged."
        }
        if (ta.isNotBlank()) {
            ta = ta.replace(
                Regex("""வண்ணமயமான '80s geometric சட்டை,?\s*""", RegexOption.IGNORE_CASE),
                "ஒரிஜினல் சட்டை/உடை மாறாமல், ",
            )
            if (!ta.contains("ஒரிஜினல் சட்டை")) {
                ta = ta.trimEnd(' ', '.', ',') + ". சட்டை/உடையை மாற்ற வேண்டாம்."
            }
        }
        applied += "Kept original outfit"
    }

    // 5. Remove date stamp
    val wantsNoDate = matchesAny(
        "no date stamp", "remove date", "no date", "date venam", "date vendam",
        "தேதி வேணாம்", "தேதி வேண்டாம்", "தேதி முத்திரை வேணாம்",
    )
    if (wantsNoDate) {
        en = en.replace(
            Regex("""Add a period-accurate 1980s red-orange date stamp in the lower corner\.?\s*""", RegexOption.IGNORE_CASE),
            "",
        )
        if (!en.contains("no date stamp", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". No date stamp or text overlay anywhere."
        }
        if (ta.isNotBlank() && !ta.contains("தேதி முத்திரை வேண்டாம்")) {
            ta = ta.trimEnd(' ', '.', ',') + ". தேதி முத்திரை/எழுத்து எதுவும் வேண்டாம்."
        }
        applied += "Removed date stamp"
    }

    // 6. Bright natural daylight
    val wantsBright = matchesAny(
        "bright daylight", "more light", "brighter", "daylight",
        "வெளிச்சம்", "ஒளி அதிகம்", "பிரகாசமா",
    )
    if (wantsBright) {
        if (!en.contains("bright natural daylight", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". Use bright natural daylight illumination with balanced exposure."
        }
        if (ta.isNotBlank() && !ta.contains("பிரகாசமான இயற்கை")) {
            ta = ta.trimEnd(' ', '.', ',') + ". பிரகாசமான இயற்கை வெளிச்சத்தில் உருவாக்கு."
        }
        applied += "Bright daylight"
    }

    // 7. Natural smile
    val wantsSmile = matchesAny("natural smile", "gentle smile", "smile", "புன்னகை", "சிரிப்பு", "சிரிக்க")
    if (wantsSmile) {
        if (!en.contains("natural smile", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". Give a subtle, gentle natural smile while keeping the exact same face."
        }
        if (ta.isNotBlank() && !ta.contains("இயற்கையான புன்னகை")) {
            ta = ta.trimEnd(' ', '.', ',') + ". அதே முகத்துடன் இயற்கையான புன்னகை."
        }
        applied += "Natural smile"
    }

    // 8. Strict face match reinforcement
    val wantsFaceMatch = matchesAny("face match", "exact face", "same face", "முகம்", "ஃபேஸ்", "face")
    if (wantsFaceMatch) {
        if (!en.contains("STRICT FACE MATCH", ignoreCase = true)) {
            en = en.trimEnd(' ', '.', ',') + ". STRICT FACE MATCH: Do NOT alter eyes, nose, lips, jawline, beard, skin tone, or age."
        }
        if (ta.isNotBlank() && !ta.contains("முகம் 100% மாறாமல்")) {
            ta = ta.trimEnd(' ', '.', ',') + ". முகம் 100% மாறாமல் துல்லியமாக இருக்க வேண்டும்."
        }
        applied += "Reinforced face match"
    }

    // Always preserve the user's exact custom spoken wording when it wasn't just one of the quick preset triggers.
    val isPurePresetTrigger = QUICK_PROMPT_TWEAKS.any { it.spokenTrigger.equals(cleanSpoken, ignoreCase = true) }
    if (!isPurePresetTrigger && applied.isEmpty()) {
        en = en.trimEnd(' ', '.', ',') + ". User correction: $cleanSpoken."
        if (ta.isNotBlank()) {
            ta = ta.trimEnd(' ', '.', ',') + ". திருத்தம்: $cleanSpoken."
        }
        applied += "Added custom correction"
    } else if (!isPurePresetTrigger) {
        // Keep nuanced custom parts alongside matched structured edits.
        en = en.trimEnd(' ', '.', ',') + " (Requested correction: $cleanSpoken)"
    }

    en = en.replace(Regex("\\s{2,}"), " ").replace(Regex(",\\s*,"), ",").trim()
    ta = ta.replace(Regex("\\s{2,}"), " ").replace(Regex(",\\s*,"), ",").trim()

    return PromptEditCorrectionResult(en = en, ta = ta, appliedSummaries = applied)
}

/**
 * Interactive editor modal for Image Hub / standalone image prompts:
 * - Shows original photo thumbnail.
 * - Provides 1-tap quick correction chips & native Tamil/English voice dictation (`RecognizerIntent`).
 * - Applies spoken corrections straight inside BOTH English & Tamil prompts instantaneously.
 * - Lets user Save OR immediately Send & Generate with the edited prompt & original photo.
 */
@Composable
fun PromptEditRegenerateDialog(
    title: String,
    initialPromptEn: String,
    initialPromptTa: String,
    sourcePhotoFile: File?,
    onDismiss: () -> Unit,
    onSaveOnly: (newEn: String, newTa: String) -> Unit,
    onSendAndGenerate: (newEn: String, newTa: String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draftEn by remember(initialPromptEn) { mutableStateOf(initialPromptEn) }
    var draftTa by remember(initialPromptTa) { mutableStateOf(initialPromptTa) }
    var lastAppliedBanner by remember { mutableStateOf<String?>(null) }

    val thumbState = produceState<ImageBitmap?>(initialValue = null, key1 = sourcePhotoFile?.absolutePath) {
        val f = sourcePhotoFile?.takeIf { it.isFile } ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 240) sample *= 2
                BitmapFactory.decodeFile(
                    f.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )?.asImageBitmap()
            }.getOrNull()
        }
    }

    val applyCorrection: (String) -> Unit = { spoken ->
        val res = applySpokenCorrectionsToPrompt(draftEn, draftTa, spoken)
        draftEn = res.en
        draftTa = res.ta
        lastAppliedBanner = if (res.appliedSummaries.isNotEmpty()) {
            "Applied: ${res.appliedSummaries.joinToString(", ")}"
        } else {
            null
        }
    }

    val voiceEditLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                applyCorrection(spoken)
                Toast.makeText(context, "Prompt updated!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val startVoiceEdit: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "திருத்தங்களைச் சொல்லுங்கள் (தமிழ் / English)…")
        }
        runCatching {
            voiceEditLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(context, "Speech recognition unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val thumb = thumbState.value
                    if (thumb != null) {
                        Image(
                            bitmap = thumb,
                            contentDescription = "Source photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Edit Prompt (திருத்து)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = title.ifBlank { "Image prompt" },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Voice Edit bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { startVoiceEdit() },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = "Voice edit",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "குரலில் திருத்து (Voice Edit)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "எ.கா: \"கண்ணாடி வேணாம், film grain குறை\"",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            )
                        }
                    }
                }

                // Quick tweak chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(QUICK_PROMPT_TWEAKS) { tweak ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { applyCorrection(tweak.spokenTrigger) },
                        ) {
                            Text(
                                text = "+ ${tweak.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                lastAppliedBanner?.let { banner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = banner,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = draftTa,
                        onValueChange = { draftTa = it },
                        label = { Text("தமிழ் Prompt", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = draftEn,
                        onValueChange = { draftEn = it },
                        label = { Text("English Prompt (used by AI)", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(draftEn))
                            Toast.makeText(context, "Prompt copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy prompt", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveOnly(draftEn.trim(), draftTa.trim())
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Save", fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        enabled = draftEn.isNotBlank(),
                        onClick = {
                            onSendAndGenerate(draftEn.trim(), draftTa.trim())
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Send", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
