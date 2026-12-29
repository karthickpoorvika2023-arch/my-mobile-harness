package com.jarves.mh.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class ImageStylePreset(
    val id: String,
    val title: String,
    val prompt: String,
    val category: String, // "trending" | "templates"
    val colors: List<Color>,
    val emoji: String,
)

internal data class MyImageEntry(
    val path: String,
    val title: String,
    val createdAt: Long,
)

private const val MY_IMAGES_PREFS = "standalone_chatgpt_chats"
private const val MY_IMAGES_KEY = "my_images_json"

internal object ChatGptMyImagesStore {
    fun load(context: Context): List<MyImageEntry> {
        val prefs = context.getSharedPreferences(MY_IMAGES_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(MY_IMAGES_KEY, null)
        val saved = runCatching {
            if (raw.isNullOrBlank()) emptyList()
            else {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val path = o.optString("path").takeIf(String::isNotBlank) ?: return@mapNotNull null
                    if (!File(path).isFile) return@mapNotNull null
                    MyImageEntry(
                        path = path,
                        title = o.optString("title").ifBlank { "Image" },
                        createdAt = o.optLong("createdAt", 0L),
                    )
                }
            }
        }.getOrDefault(emptyList())

        // Also include recent image files stored inside standalone-chat/attachments so existing chat images appear here too.
        val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments")
        val diskImages = if (attachDir.isDirectory) {
            attachDir.listFiles()
                .orEmpty()
                .filter { f ->
                    f.isFile &&
                        !f.name.startsWith("mask_") &&
                        f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")
                }
                .map { f ->
                    MyImageEntry(
                        path = f.absolutePath,
                        title = f.nameWithoutExtension,
                        createdAt = f.lastModified(),
                    )
                }
        } else emptyList()

        return (saved + diskImages)
            .distinctBy { it.path }
            .sortedByDescending { it.createdAt }
            .take(60)
    }

    fun record(context: Context, file: File, title: String) {
        if (!file.isFile) return
        val prefs = context.getSharedPreferences(MY_IMAGES_PREFS, Context.MODE_PRIVATE)
        val existing = load(context).filterNot { it.path == file.absolutePath }
        val updated = (listOf(MyImageEntry(file.absolutePath, title, System.currentTimeMillis())) + existing).take(60)
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(
                JSONObject()
                    .put("path", e.path)
                    .put("title", e.title)
                    .put("createdAt", e.createdAt),
            )
        }
        prefs.edit().putString(MY_IMAGES_KEY, arr.toString()).apply()
    }
}

internal val IMAGE_STYLE_PRESETS: List<ImageStylePreset> = listOf(
    // Featured / Trending
    ImageStylePreset(
        id = "anime_reaction",
        title = "Anime reaction GIF",
        prompt = "Transform the person in this photo into a vibrant, expressive anime reaction illustration with sparkling heart eyes, dynamic pastel starburst background, bold clean line art, and lively cel shading.",
        category = "trending",
        colors = listOf(Color(0xFFFFB7D5), Color(0xFFFF7A59), Color(0xFF4F46E5)),
        emoji = "😍",
    ),
    ImageStylePreset(
        id = "80s_flashback",
        title = "'80s flashback",
        prompt = "Recreate this photo as an authentic 1980s retro Indian studio portrait: vintage feathered hairstyle, colorful geometric '80s windbreaker/shirt, classic aviator sunglasses, warm analog 35mm film grain, soft muted studio backdrop.",
        category = "trending",
        colors = listOf(Color(0xFF7B1FA2), Color(0xFF00897B), Color(0xFF263238)),
        emoji = "🕶️",
    ),
    ImageStylePreset(
        id = "childhood_portrait",
        title = "Childhood Portrait",
        prompt = "Reimagine the subject of this photo as a joyful childhood portrait playing indoors with warm golden afternoon sunlight streaming through a window, candid natural smile, nostalgic Indian home atmosphere, photorealistic.",
        category = "trending",
        colors = listOf(Color(0xFFFFD54F), Color(0xFFE67E22), Color(0xFF5D4037)),
        emoji = "🧸",
    ),
    ImageStylePreset(
        id = "movie_poster",
        title = "Movie Poster",
        prompt = "Turn this photo into a cinematic Indian feature film poster with warm sunlit golden-hour color grading, confident hero pose, dramatic typography title space, soft coastal road backdrop, authentic theatrical poster finish.",
        category = "trending",
        colors = listOf(Color(0xFFFF8F00), Color(0xFF2E7D32), Color(0xFF1B5E20)),
        emoji = "🎬",
    ),
    ImageStylePreset(
        id = "rickshaw_selfie",
        title = "Rickshaw Selfie",
        prompt = "Place the subject of this photo in a joyful candid selfie inside a brightly decorated Indian auto-rickshaw with colorful interior lights, painted quotes, and bustling evening street lights outside.",
        category = "trending",
        colors = listOf(Color(0xFFFBC02D), Color(0xFFE64A19), Color(0xFF3E2723)),
        emoji = "🛺",
    ),
    ImageStylePreset(
        id = "comic_hero",
        title = "Comic Hero",
        prompt = "Transform this photo into a classic vintage illustrated adventure comic book cover with bold halftone textures, dynamic hand-inked lines, rich retro colors, and heroic storytelling composition.",
        category = "trending",
        colors = listOf(Color(0xFF0288D1), Color(0xFFF57C00), Color(0xFF1A237E)),
        emoji = "🪁",
    ),
    ImageStylePreset(
        id = "indian_mixtape",
        title = "Indian Mixtape",
        prompt = "Design a nostalgic 1990s Indian cassette mixtape album cover featuring the subject of this photo, vintage paper sleeve, handwritten tracklist card, clear audio cassette on a warm wooden desk at twilight.",
        category = "trending",
        colors = listOf(Color(0xFF1565C0), Color(0xFF6A1B9A), Color(0xFF3E2723)),
        emoji = "📼",
    ),
    ImageStylePreset(
        id = "good_morning",
        title = "Good morning",
        prompt = "Create a serene, photorealistic morning greeting scene inspired by this photo with steaming coffee mug on a wooden balcony, small white daisies, golden sunrise over misty hills, and warm peaceful mood.",
        category = "trending",
        colors = listOf(Color(0xFFFFB300), Color(0xFF8D6E63), Color(0xFF2E3B4E)),
        emoji = "☕",
    ),
    ImageStylePreset(
        id = "cricket_victory",
        title = "Join a cricket victory scene",
        prompt = "Place the person in this photo celebrating joyfully in a packed cricket stadium victory scene wearing a blue jersey, raised fist with batting glove, glowing stadium floodlights, confetti, and ecstatic crowd.",
        category = "trending",
        colors = listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF0A192F)),
        emoji = "🏏",
    ),
    ImageStylePreset(
        id = "luxe_collage",
        title = "Luxe collage",
        prompt = "Create a warm, editorial luxury collage portrait from this photo combining two expressive angles with blooming lilies, golden chiaroscuro lighting, rich textured paper layers, and refined magazine aesthetic.",
        category = "trending",
        colors = listOf(Color(0xFF8E24AA), Color(0xFFBF360C), Color(0xFF212121)),
        emoji = "🌸",
    ),
    ImageStylePreset(
        id = "aerial_view",
        title = "Aerial view",
        prompt = "Reimagine this photo from a dramatic high-angle top-down drone aerial perspective on lush sunlit green grass with crisp natural shadows and photorealistic clarity.",
        category = "trending",
        colors = listOf(Color(0xFF66BB6A), Color(0xFF2E7D32), Color(0xFF1B5E20)),
        emoji = "🛸",
    ),
    ImageStylePreset(
        id = "collectors_tin",
        title = "Collector's tin",
        prompt = "Turn the subject and mood of this photo into an adorable flat-lay vintage metal collector's tin filled with mini polaroids, a tiny plush figure, enamel pins, vintage camera, and travel keepsakes on soft sage background.",
        category = "templates",
        colors = listOf(Color(0xFFA5D6A7), Color(0xFF546E7A), Color(0xFF263238)),
        emoji = "🧰",
    ),
    ImageStylePreset(
        id = "caricature",
        title = "Caricature",
        prompt = "Turn the person in this photo into a charming, high-detail stylized 3D caricature with expressive oversized eyes, fun props matching their vibe, crisp sunlit sky backdrop, and playful artistic shading.",
        category = "trending",
        colors = listOf(Color(0xFF42A5F5), Color(0xFFFF7043), Color(0xFF1E3A8A)),
        emoji = "🎨",
    ),
    ImageStylePreset(
        id = "sketch",
        title = "Sketch",
        prompt = "Convert this photo into a clean, minimalist hand-drawn ink and colored-pencil doodle sketch on soft textured white sketchbook paper with charming imperfect lines.",
        category = "templates",
        colors = listOf(Color(0xFFE0E0E0), Color(0xFF9E9E9E), Color(0xFF424242)),
        emoji = "✏️",
    ),
    ImageStylePreset(
        id = "stickers",
        title = "Stickers",
        prompt = "Create a cute die-cut vinyl sticker sheet pack inspired by this photo with bold black outlines, thick white sticker borders, cheerful expressions, and bright solid color accents.",
        category = "templates",
        colors = listOf(Color(0xFFFFCA28), Color(0xFF4CAF50), Color(0xFFEF6C00)),
        emoji = "✨",
    ),
    ImageStylePreset(
        id = "photo_booth",
        title = "Photo booth",
        prompt = "Recreate this photo as a candid black-and-white classic photo booth portrait strip with rich film contrast, genuine laughter, crisp grain, and intimate lighting.",
        category = "templates",
        colors = listOf(Color(0xFF757575), Color(0xFF424242), Color(0xFF121212)),
        emoji = "📷",
    ),
    ImageStylePreset(
        id = "y2k_digicam",
        title = "Y2K digicam",
        prompt = "Transform this photo into an authentic early-2000s Y2K point-and-shoot digital camera flash portrait with nostalgic direct flash glow, metallic sunglasses, playful pastel tones, and crisp candid vibe.",
        category = "trending",
        colors = listOf(Color(0xFFEC407A), Color(0xFF7E57C2), Color(0xFF311B92)),
        emoji = "💿",
    ),
    ImageStylePreset(
        id = "anime",
        title = "Anime",
        prompt = "Redraw the subject of this photo in sleek modern anime character art style with crisp dynamic linework, expressive eyes, dramatic lighting, and deep moody gradient backdrop.",
        category = "trending",
        colors = listOf(Color(0xFF3F51B5), Color(0xFF1A237E), Color(0xFF0D1117)),
        emoji = "⚡",
    ),
    ImageStylePreset(
        id = "70s_portrait",
        title = "70s portrait",
        prompt = "Style this photo as a sun-drenched 1970s retro portrait: vintage printed collar shirt, suede jacket, tinted aviator shades, coastal palm backdrop, warm Kodachrome film grain.",
        category = "templates",
        colors = listOf(Color(0xFF8D6E63), Color(0xFF4FC3F7), Color(0xFF3E2723)),
        emoji = "🌅",
    ),
    ImageStylePreset(
        id = "impressionist",
        title = "Impressionist painting",
        prompt = "Repaint this photo as a luminous Impressionist oil painting with visible textured brushstrokes, golden sunset reflections, rich cobalt blues, and warm painterly atmosphere.",
        category = "templates",
        colors = listOf(Color(0xFFFFA726), Color(0xFF5C6BC0), Color(0xFF283593)),
        emoji = "🖌️",
    ),
    ImageStylePreset(
        id = "pin_collection",
        title = "Pin collection",
        prompt = "Convert the subject and elements of this photo into a charming set of glossy hard-enamel lapel pins laid neatly on a soft matte lavender backing card with subtle shadows.",
        category = "templates",
        colors = listOf(Color(0xFFB39DDB), Color(0xFF7E57C2), Color(0xFF4527A0)),
        emoji = "📌",
    ),
    ImageStylePreset(
        id = "underwater",
        title = "Underwater",
        prompt = "Reimagine this photo underwater with sunlit caustic light ripples dancing softly across the face, drifting crystal bubbles, deep emerald-teal ocean clarity, cinematic dreamy mood.",
        category = "trending",
        colors = listOf(Color(0xFF26A69A), Color(0xFF00695C), Color(0xFF00251A)),
        emoji = "🫧",
    ),
    ImageStylePreset(
        id = "3d_avatar",
        title = "3D avatar",
        prompt = "Turn the subject of this photo into an ultra-clean Pixar-style 3D animated avatar with soft subsurface skin lighting, stylish accessories, bright blue sky background, glossy eyes.",
        category = "trending",
        colors = listOf(Color(0xFF29B6F6), Color(0xFF0288D1), Color(0xFF01579B)),
        emoji = "🧑‍🎤",
    ),
    ImageStylePreset(
        id = "acrylic_painting",
        title = "Acrylic painting",
        prompt = "Repaint this photo as a bold, vibrant modern acrylic canvas painting with thick expressive palette-knife strokes, lively yellow and orange color blocks, and rich texture.",
        category = "templates",
        colors = listOf(Color(0xFFFFEE58), Color(0xFFFF7043), Color(0xFF455A64)),
        emoji = "🎨",
    ),
    ImageStylePreset(
        id = "felted_miniature",
        title = "Felted miniature",
        prompt = "Recreate the subject of this photo as an adorable handmade needle-felted wool miniature scene with soft fuzzy fibers, cozy miniature props, shallow depth of field, warm studio lighting.",
        category = "trending",
        colors = listOf(Color(0xFFD7CCC8), Color(0xFFA1887F), Color(0xFF4E342E)),
        emoji = "🧶",
    ),
    ImageStylePreset(
        id = "tarot_card",
        title = "Tarot card",
        prompt = "Illustrate this photo as a mystical vintage screen-printed tarot card featuring ornate celestial sun/star symbols, bold teal and emerald ink lines, textured antique cream paper border.",
        category = "templates",
        colors = listOf(Color(0xFF26A69A), Color(0xFF1B5E20), Color(0xFF263238)),
        emoji = "🔮",
    ),
    ImageStylePreset(
        id = "statue",
        title = "Statue",
        prompt = "Transform the subject of this photo into a breathtaking carved white marble museum sculpture standing on an ornate pedestal inside a grand sunlit classical gallery.",
        category = "templates",
        colors = listOf(Color(0xFFBCAAA4), Color(0xFF5D4037), Color(0xFF1C1917)),
        emoji = "🏛️",
    ),
    ImageStylePreset(
        id = "claymation",
        title = "Claymation world",
        prompt = "Reimagine this photo in a charming stop-motion claymation animation style with handcrafted plasticine fingerprints, expressive chunky proportions, warm bokeh city night lights.",
        category = "trending",
        colors = listOf(Color(0xFFFFB74D), Color(0xFF37474F), Color(0xFF102027)),
        emoji = "🎭",
    ),
    ImageStylePreset(
        id = "model_kit",
        title = "Model kit",
        prompt = "Turn the person and items in this photo into a glossy emerald-green plastic miniature sprue model kit neatly arranged inside a rectangular molding frame on a clean backdrop.",
        category = "templates",
        colors = listOf(Color(0xFF43A047), Color(0xFF1B5E20), Color(0xFF003300)),
        emoji = "🧩",
    ),
    ImageStylePreset(
        id = "16bit_arcade",
        title = "16-bit arcade",
        prompt = "Recreate this photo as a crisp 16-bit retro arcade pixel art fighting-game scene with glowing neon city lights, dramatic action pose, vibrant pixel shading.",
        category = "trending",
        colors = listOf(Color(0xFF7E57C2), Color(0xFF3949AB), Color(0xFF1A237E)),
        emoji = "🕹️",
    ),
    ImageStylePreset(
        id = "handwritten_style",
        title = "Handwritten style",
        prompt = "Enhance this photo with playful white handwritten doodle annotations, tiny stars, dashed arrows, and warm heartwarming scrapbook captions over a crisp bright sky backdrop.",
        category = "templates",
        colors = listOf(Color(0xFF42A5F5), Color(0xFF1E88E5), Color(0xFF0D47A1)),
        emoji = "✍️",
    ),
    ImageStylePreset(
        id = "makeup_guide",
        title = "Makeup guide",
        prompt = "Create a clean editorial beauty and makeup guide sheet from this portrait photo with close-up detail panels across the top (brows, eyes, complexion, lips) and polished studio portrait below.",
        category = "templates",
        colors = listOf(Color(0xFFBCAAA4), Color(0xFF8D6E63), Color(0xFF3E2723)),
        emoji = "💄",
    ),
    ImageStylePreset(
        id = "scribble",
        title = "Scribble",
        prompt = "Turn this photo into a hilarious, charmingly messy retro MS-Paint scribble cartoon drawing with wobbly black outlines and flat nostalgic colors.",
        category = "trending",
        colors = listOf(Color(0xFF78909C), Color(0xFF37474F), Color(0xFF263238)),
        emoji = "🖍️",
    ),
    ImageStylePreset(
        id = "bobblehead",
        title = "Your bobblehead",
        prompt = "Transform the subject of this photo into an adorable realistic collectible vinyl bobblehead figurine on a round black base standing on a sunlit city crosswalk with bokeh background.",
        category = "trending",
        colors = listOf(Color(0xFFEC407A), Color(0xFF546E7A), Color(0xFF212121)),
        emoji = "🪆",
    ),
    ImageStylePreset(
        id = "mini_me",
        title = "Mini me",
        prompt = "Create a playful surreal portrait where 4–5 tiny miniature versions of the person from this photo sit on their shoulders and play with tiny props on the wooden desk in front of them.",
        category = "trending",
        colors = listOf(Color(0xFF8D6E63), Color(0xFF4E342E), Color(0xFF212121)),
        emoji = "🧍",
    ),
    ImageStylePreset(
        id = "cross_section",
        title = "Cross-section",
        prompt = "Create an ultra-detailed technical cutaway cross-section diagram of the object in this photo revealing clean precision internal engineering layers with studio lighting and callout lines.",
        category = "templates",
        colors = listOf(Color(0xFF5C6BC0), Color(0xFF3949AB), Color(0xFF1A237E)),
        emoji = "🔬",
    ),
    ImageStylePreset(
        id = "enhance_photos",
        title = "Enhance photos",
        prompt = "Professionally enhance and restore this photo: sharper natural details, balanced exposure, richer true-to-life colors, reduced noise, crystal-clear DSLR quality while keeping faces 100% authentic.",
        category = "templates",
        colors = listOf(Color(0xFF29B6F6), Color(0xFFFFB74D), Color(0xFF263238)),
        emoji = "🪄",
    ),
    ImageStylePreset(
        id = "wanderlust",
        title = "Wanderlust",
        prompt = "Design a dreamy travel postcard collage featuring this photo tilted on a warm wooden table with handwritten travel notes, soft lavender sprigs, and coastal golden sunlight.",
        category = "templates",
        colors = listOf(Color(0xFFD7CCC8), Color(0xFF8D6E63), Color(0xFF455A64)),
        emoji = "🧳",
    ),
    ImageStylePreset(
        id = "nighttime_flash",
        title = "Nighttime flash",
        prompt = "Recreate this photo as a candid edgy 35mm nighttime direct-flash street photograph with crisp highlights, dramatic dark background shadow, and authentic film texture.",
        category = "trending",
        colors = listOf(Color(0xFF424242), Color(0xFF212121), Color(0xFF000000)),
        emoji = "📸",
    ),
    ImageStylePreset(
        id = "blueprint_poster",
        title = "Blueprint poster",
        prompt = "Convert the subject of this photo into a crisp architectural cyanotype blueprint poster with precise white technical dimension lines, cross-section detail, and deep blueprint grid.",
        category = "templates",
        colors = listOf(Color(0xFF1E88E5), Color(0xFF0D47A1), Color(0xFF002171)),
        emoji = "📐",
    ),
    ImageStylePreset(
        id = "color_analysis",
        title = "Color analysis",
        prompt = "Create a clean personal seasonal color analysis chart from this portrait with curated swatch circles, flattering outfit drape comparisons along the bottom, and modern studio layout.",
        category = "templates",
        colors = listOf(Color(0xFF6D4C41), Color(0xFF2E7D32), Color(0xFFD7CCC8)),
        emoji = "🎨",
    ),
    ImageStylePreset(
        id = "comic",
        title = "Comic",
        prompt = "Transform this photo into a vibrant retro pop-art comic panel with bold halftone shading, thick black ink outlines, saturated bright colors, and crisp speech bubble space.",
        category = "trending",
        colors = listOf(Color(0xFFFF7043), Color(0xFF0288D1), Color(0xFF1B5E20)),
        emoji = "💬",
    ),
    ImageStylePreset(
        id = "anime_comic",
        title = "Anime comic",
        prompt = "Convert this photo into a sleek 2-panel monochrome Japanese manga comic strip with crisp screentone shading, expressive character ink work, and clean speech bubbles.",
        category = "trending",
        colors = listOf(Color(0xFFBDBDBD), Color(0xFF616161), Color(0xFF212121)),
        emoji = "📖",
    ),
    ImageStylePreset(
        id = "fantasy_newspaper",
        title = "Fantasy newspaper",
        prompt = "Turn this photo into a dramatic vintage black-and-white broadsheet newspaper front page featuring bold masthead typography, halftone portrait print, and classic editorial texture.",
        category = "templates",
        colors = listOf(Color(0xFFD7CCC8), Color(0xFF616161), Color(0xFF1C1917)),
        emoji = "📰",
    ),
    ImageStylePreset(
        id = "film_strip",
        title = "Film strip",
        prompt = "Recreate this photo as a cinematic 2-frame stacked 35mm movie film strip with rich dramatic contrast, authentic grain, wide epic storytelling framing.",
        category = "templates",
        colors = listOf(Color(0xFF37474F), Color(0xFF263238), Color(0xFF000000)),
        emoji = "🎞️",
    ),
    ImageStylePreset(
        id = "hyperreal_wallpaper",
        title = "Hyperreal wallpaper",
        prompt = "Reimagine the essence and colors of this photo as a breathtaking ultra-macro hyperrealistic fine-art nature wallpaper with shallow depth of field and luminous morning light.",
        category = "trending",
        colors = listOf(Color(0xFF66BB6A), Color(0xFF33691E), Color(0xFF1B2E0D)),
        emoji = "🌿",
    ),
)

internal val IMAGE_PRESET_PROMPTS_TA: Map<String, String> = mapOf(
    "anime_reaction" to "இந்தப் போட்டோவில் உள்ளவரை பிரகாசமான, இதயம் போன்ற கண்கள், pastel starburst பின்னணி, சுத்தமான கோடுகள் மற்றும் வண்ணமயமான anime reaction ஓவியமாக மாற்று.",
    "80s_flashback" to "இந்தப் போட்டோவை 1980-களின் vintage இந்திய studio portrait ஆக உருவாக்கு: பழைய கால hairstyle, வண்ணமயமான '80s geometric சட்டை, aviator கண்ணாடி, warm 35mm film grain மற்றும் மங்கலான studio பின்னணி.",
    "childhood_portrait" to "இந்தப் போட்டோவில் உள்ளவரை பொன்னிற மாலை சூரிய ஒளி விழும் இந்திய வீட்டில் சந்தோஷமாக விளையாடும் இளமை/குழந்தைப் பருவ portrait ஆக யதார்த்தமாக மாற்று.",
    "movie_poster" to "இந்தப் போட்டோவை பொன்னிற golden-hour வண்ணம், கம்பீரமான hero pose, கடற்கரை சாலை பின்னணி மற்றும் title இடத்துடன் சினிமா movie poster ஆக மாற்று.",
    "rickshaw_selfie" to "இந்தப் போட்டோவில் உள்ளவரை வண்ண விளக்குகளும் ஓவியங்களும் நிறைந்த இந்திய auto-rickshaw உள்ளே, மாலை நகர வெளிச்சப் பின்னணியில் சிரிக்கும் candid selfie ஆக மாற்று.",
    "comic_hero" to "இந்தப் போட்டோவை தடித்த ink கோடுகள், halftone நிழல், பழைய கால வண்ணங்களுடன் adventure comic புத்தக cover ஆக மாற்று.",
    "indian_mixtape" to "இந்தப் போட்டோவில் உள்ளவரை 1990-களின் இந்திய cassette mixtape album cover ஆக உருவாக்கு: பழைய paper sleeve, கையால் எழுதிய பாடல் பட்டியல், மர மேசையில் audio cassette.",
    "good_morning" to "இந்தப் போட்டோவிலிருந்து ஆவி பறக்கும் coffee mug, சிறிய வெள்ளைப் பூக்கள், பனிமலை மீது உதயமாகும் தங்க சூரிய ஒளியுடன் அமைதியான காலை வணக்கப் படம் உருவாக்கு.",
    "cricket_victory" to "இந்தப் போட்டோவில் உள்ளவரை நீல cricket jersey அணிந்து, crowd நிறைந்த stadium floodlights மற்றும் confetti நடுவில் வெற்றி கொண்டாடும் காட்சியாக மாற்று.",
    "luxe_collage" to "இந்தப் போட்டோவை இரண்டு அழகான கோணங்கள், மலர்ந்த lily பூக்கள், தங்க ஒளி மற்றும் textured paper அடுக்குகளுடன் luxury magazine collage ஆக மாற்று.",
    "aerial_view" to "இந்தப் போட்டோவை பசுமையான புல்வெளியில் மேலிருந்து drone மூலம் எடுத்தது போன்ற இயற்கையான நிழலுடன் கூடிய top-down aerial காட்சியாக மாற்று.",
    "collectors_tin" to "இந்தப் போட்டோவின் கருப்பொருளை mini polaroid படங்கள், சிறிய பொம்மை, pins மற்றும் vintage camera நிறைந்த பழைய metal collector's tin ஆக உருவாக்கு.",
    "caricature" to "இந்தப் போட்டோவில் உள்ளவரை பெரிய அழகான கண்கள், வேடிக்கையான props மற்றும் தெளிவான வானப் பின்னணியுடன் stylized 3D caricature ஆக மாற்று.",
    "sketch" to "இந்தப் போட்டோவை வெள்ளை sketchbook காகிதத்தில் கையால் வரைந்த ink மற்றும் colored-pencil doodle ஓவியமாக மாற்று.",
    "stickers" to "இந்தப் போட்டோவிலிருந்து தடித்த கருப்பு மற்றும் வெள்ளை எல்லைகளுடன் கூடிய அழகான die-cut vinyl sticker தொகுப்பாக மாற்று.",
    "photo_booth" to "இந்தப் போட்டோவை சிரித்தபடி எடுத்த கருப்பு-வெள்ளை classic photo booth portrait strip ஆக film contrast உடன் மாற்று.",
    "y2k_digicam" to "இந்தப் போட்டோவை 2000-களின் ஆரம்ப Y2K digital camera direct-flash portrait ஆக metallic கண்ணாடி மற்றும் pastel வண்ணங்களுடன் மாற்று.",
    "anime" to "இந்தப் போட்டோவில் உள்ளவரை நவீன anime character art style-இல் கூர்மையான கோடுகள், உணர்ச்சிப்பூர்வமான கண்கள் மற்றும் moody பின்னணியுடன் வரை.",
    "70s_portrait" to "இந்தப் போட்டோவை 1970-களின் retro portrait ஆக உருவாக்கு: printed collar சட்டை, suede jacket, tinted aviator கண்ணாடி, பனைமர பின்னணி மற்றும் Kodachrome film grain.",
    "impressionist" to "இந்தப் போட்டோவை தெளிவான brush strokes, தங்க மாலை பிரதிபலிப்புகள் மற்றும் ஆழமான நீல வண்ணங்களுடன் Impressionist எண்ணெய் ஓவியமாக மாற்று.",
    "pin_collection" to "இந்தப் போட்டோவின் உருவத்தையும் பொருட்களையும் மென்மையான lavender அட்டையில் அடுக்கப்பட்ட glossy enamel lapel pins தொகுப்பாக மாற்று.",
    "underwater" to "இந்தப் போட்டோவை முகத்தில் சூரிய நீரலைகள், பளிங்கு குமிழ்கள் மற்றும் ஆழமான emerald-teal கடல் தெளிவுடன் underwater கனவுக் காட்சியாக மாற்று.",
    "3d_avatar" to "இந்தப் போட்டோவில் உள்ளவரை மென்மையான ஒளி, அழகான accessories மற்றும் நீல வானப் பின்னணியுடன் Pixar-style 3D avatar ஆக மாற்று.",
    "acrylic_painting" to "இந்தப் போட்டோவை தடித்த palette-knife strokes, துடிப்பான மஞ்சள் மற்றும் ஆரஞ்சு வண்ணத் தொகுதிகளுடன் நவீன acrylic canvas ஓவியமாக மாற்று.",
    "felted_miniature" to "இந்தப் போட்டோவில் உள்ளவரை கையால் செய்த பஞ்சு போன்ற wool needle-felted miniature பொம்மைக் காட்சியாக warm studio ஒளியுடன் உருவாக்கு.",
    "tarot_card" to "இந்தப் போட்டோவை சூரியன்/நட்சத்திர சின்னங்கள், teal மற்றும் emerald ink கோடுகள் மற்றும் பழைய cream காகித எல்லைகளுடன் mystical tarot card ஆக வரை.",
    "statue" to "இந்தப் போட்டோவில் உள்ளவரை சூரிய ஒளி படும் அருங்காட்சியகத்தில் பீடத்தின் மீது நிற்கும் வெள்ளை பளிங்கு (marble) சிற்பமாக மாற்று.",
    "claymation" to "இந்தப் போட்டோவை களிமண்ணால் செய்தது போன்ற stop-motion claymation கதாபாத்திரமாக இரவு நகர bokeh விளக்குகளுடன் மாற்று.",
    "model_kit" to "இந்தப் போட்டோவில் உள்ளவரையும் பொருட்களையும் emerald-green plastic miniature sprue model kit சட்டத்திற்குள் நேர்த்தியாக அடுக்கியவாறு மாற்று.",
    "16bit_arcade" to "இந்தப் போட்டோவை ஒளிரும் neon நகர விளக்குகள் மற்றும் சண்டை விளையாட்டு pose உடன் 16-bit retro arcade pixel art காட்சியாக மாற்று.",
    "handwritten_style" to "இந்தப் போட்டோவில் தெளிவான வானப் பின்னணியில் வெள்ளை கையெழுத்து doodles, சிறிய நட்சத்திரங்கள் மற்றும் இனிமையான scrapbook குறிப்புகளைச் சேர்.",
    "makeup_guide" to "இந்தப் போட்டோவிலிருந்து புருவம், கண்கள், முகம், உதடுகள் close-up படங்களுடன் நேர்த்தியான editorial beauty & makeup guide sheet உருவாக்கு.",
    "scribble" to "இந்தப் போட்டோவை நகைச்சுவையான பழைய MS-Paint பாணி wobbly கோடுகள் மற்றும் flat வண்ணங்களுடன் scribble கார்ட்டூனாக மாற்று.",
    "bobblehead" to "இந்தப் போட்டோவில் உள்ளவரை வட்டக் கருப்பு மேடையுடன் கூடிய collectible vinyl bobblehead பொம்மையாக நகர வீதி bokeh பின்னணியில் மாற்று.",
    "mini_me" to "இந்தப் போட்டோவில் உள்ளவரின் தோள்களிலும் மர மேசையிலும் 4–5 மிகச் சிறிய miniature உருவங்கள் விளையாடும் வேடிக்கையான surreal portrait உருவாக்கு.",
    "cross_section" to "இந்தப் போட்டோவில் உள்ள பொருளின் உள்ளே இருக்கும் துல்லியமான பாகங்களைக் காட்டும் technical cutaway cross-section வரைபடமாக உருவாக்கு.",
    "enhance_photos" to "இந்தப் போட்டோவின் இயற்கை முகத் தோற்றம் மாறாமல் கூர்மை, ஒளி, உண்மையான வண்ணம் மற்றும் DSLR தரத்துடன் மேம்படுத்து (enhance & restore).",
    "wanderlust" to "இந்தப் போட்டோவை மர மேசையில் சாய்த்து வைத்திருக்கும் travel postcard, கையெழுத்து குறிப்புகள் மற்றும் கடற்கரை தங்க ஒளியுடன் collage ஆக உருவாக்கு.",
    "nighttime_flash" to "இந்தப் போட்டோவை இரவு நேர direct-flash 35mm தெருப் புகைப்படமாக கூர்மையான ஒளியும் ஆழமான நிழலும் கொண்டு உருவாக்கு.",
    "blueprint_poster" to "இந்தப் போட்டோவின் பொருளை வெள்ளை தொழில்நுட்ப அளவுக் கோடுகள் மற்றும் ஆழமான நீல grid உடன் architectural blueprint poster ஆக மாற்று.",
    "color_analysis" to "இந்தப் போட்டோவிலிருந்து பொருத்தமான வண்ண swatch வட்டங்கள் மற்றும் உடை ஒப்பீடுகளுடன் கூடிய personal color analysis chart உருவாக்கு.",
    "comic" to "இந்தப் போட்டோவை தடித்த கருப்பு கோடுகள், halftone நிழல் மற்றும் பிரகாசமான வண்ணங்களுடன் retro pop-art comic panel ஆக மாற்று.",
    "anime_comic" to "இந்தப் போட்டோவை screentone நிழல் மற்றும் speech bubbles உடன் கூடிய 2-panel கருப்பு-வெள்ளை Japanese manga comic strip ஆக மாற்று.",
    "fantasy_newspaper" to "இந்தப் போட்டோவை பெரிய தலைப்பு எழுத்துக்கள் மற்றும் halftone புகைப்படத்துடன் பழைய கருப்பு-வெள்ளை செய்தித்தாள் (newspaper) முதல் பக்கமாக மாற்று.",
    "film_strip" to "இந்தப் போட்டோவை சினிமாத்தனமான contrast மற்றும் grain உடன் 2-frame stacked 35mm movie film strip ஆக மாற்று.",
    "hyperreal_wallpaper" to "இந்தப் போட்டோவின் வண்ணங்களையும் உணர்வையும் கொண்டு ultra-macro இயற்கை நுணுக்கங்களுடன் hyperrealistic wallpaper உருவாக்கு.",
)

internal const val IDENTITY_LOCK_SUFFIX_EN =
    "CRITICAL: Preserve the exact same person from the attached reference photo — 100% identical face, eyes, eyebrows, nose, lips, jawline, beard/mustache, hairline, skin tone, expression, and exact body posture/pose/body language. Do NOT swap or alter the face or pose; change only the requested style, outfit, lighting, and background."

internal const val IDENTITY_LOCK_SUFFIX_TA =
    "முக்கியம்: போட்டோவில் உள்ள அதே நபரின் முகம் (கண்கள், புருவம், மூக்கு, உதடு, தாடை, தாடி/மீசை, முடி வரிசை, சரும நிறம், முகபாவனை) மற்றும் உடல் அமைப்பு/pose/body language 100% துல்லியமாக மாறாமல் அப்படியே இருக்க வேண்டும். உடை, ஒளி, பின்னணி மற்றும் கலை style மட்டுமே மாற வேண்டும்."

internal fun buildIdentityLockedPromptEn(preset: ImageStylePreset): String =
    if (preset.id == "childhood_portrait") {
        "${preset.prompt} CRITICAL: Keep the subject's unmistakable facial identity, eye shape, nose, smile, skin tone, and exact pose/body language recognizable from the reference photo while imagining them younger."
    } else {
        "${preset.prompt} $IDENTITY_LOCK_SUFFIX_EN"
    }

internal fun buildIdentityLockedPromptTa(preset: ImageStylePreset): String? {
    val baseTa = IMAGE_PRESET_PROMPTS_TA[preset.id] ?: return null
    return "$baseTa $IDENTITY_LOCK_SUFFIX_TA"
}

@Composable
internal fun ChatGptImagesHubDialog(
    onDismiss: () -> Unit,
    onSubmitImagePrompt: (prompt: String, imageFile: File?, mime: String, displayTitle: String?, promptTa: String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf("trending") }
    var selectedPresetForPhoto by remember { mutableStateOf<ImageStylePreset?>(null) }
    var pendingPresetForCamera by remember { mutableStateOf<ImageStylePreset?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var composerPrompt by remember { mutableStateOf("") }
    var composerPhotoFile by remember { mutableStateOf<File?>(null) }
    var composerPhotoPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var myImages by remember { mutableStateOf(ChatGptMyImagesStore.load(context)) }
    var previewMyImage by remember { mutableStateOf<MyImageEntry?>(null) }

    fun saveUriToAttachment(uri: Uri, prefix: String = "img_hub_"): File? = runCatching {
        val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
        val tempFile = File(dir, "tmp_${System.currentTimeMillis()}.bin")
        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        }
        if (!tempFile.isFile || tempFile.length() == 0L) return@runCatching null
        // Resize & compress large camera/gallery photos to max 1024px JPEG (~80-150 KB)
        // so AI upload and image generation start dramatically faster.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
        val outW = bounds.outWidth
        val outH = bounds.outHeight
        if (outW > 0 && outH > 0) {
            var sample = 1
            val maxDim = maxOf(outW, outH)
            while (maxDim / sample > 1400) sample *= 2
            val decoded = BitmapFactory.decodeFile(
                tempFile.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
            if (decoded != null) {
                val scale = minOf(1f, 1024f / maxOf(decoded.width, decoded.height).toFloat())
                val finalBmp = if (scale < 0.99f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    decoded
                }
                val dest = File(dir, "${prefix}${System.currentTimeMillis()}.jpg")
                dest.outputStream().use { out ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                if (finalBmp !== decoded) finalBmp.recycle()
                decoded.recycle()
                tempFile.delete()
                if (dest.isFile && dest.length() > 0L) return@runCatching dest
            }
        }
        val dest = File(dir, "${prefix}${System.currentTimeMillis()}.jpg")
        tempFile.renameTo(dest)
        dest.takeIf { it.isFile && it.length() > 0L }
    }.getOrNull()

    fun mimeFor(file: File): String = when (file.extension.lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    val presetPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val preset = pendingPresetForCamera
        pendingPresetForCamera = null
        if (uri == null || preset == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { saveUriToAttachment(uri, "style_${preset.id}_") }
            if (saved != null) {
                ChatGptMyImagesStore.record(context, saved, preset.title)
                onSubmitImagePrompt(
                    buildIdentityLockedPromptEn(preset),
                    saved,
                    mimeFor(saved),
                    preset.title,
                    buildIdentityLockedPromptTa(preset),
                )
            } else {
                Toast.makeText(context, "Could not load selected photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val presetCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val preset = pendingPresetForCamera
        val file = pendingCameraFile
        pendingPresetForCamera = null
        pendingCameraUri = null
        pendingCameraFile = null
        if (!ok || preset == null || file == null || !file.isFile || file.length() == 0L) return@rememberLauncherForActivityResult
        ChatGptMyImagesStore.record(context, file, preset.title)
        onSubmitImagePrompt(
            buildIdentityLockedPromptEn(preset),
            file,
            mimeFor(file),
            preset.title,
            buildIdentityLockedPromptTa(preset),
        )
    }

    val composerPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                val f = saveUriToAttachment(uri, "img_prompt_") ?: return@withContext null
                val bmp = BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
                if (bmp != null) f to bmp else null
            }
            if (saved != null) {
                composerPhotoFile = saved.first
                composerPhotoPreview = saved.second
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            composerPrompt = if (composerPrompt.isBlank()) spoken else "$composerPrompt $spoken"
        }
    }

    val displayedPresets = remember(activeTab) {
        if (activeTab == "templates") {
            IMAGE_STYLE_PRESETS.filter { it.category == "templates" }
        } else {
            IMAGE_STYLE_PRESETS
        }
    }
    val presetRows = remember(displayedPresets) { displayedPresets.chunked(2) }
    val myImageRows = remember(myImages) { myImages.chunked(3) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val bg = MaterialTheme.colorScheme.background
        val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
        val onBg = MaterialTheme.colorScheme.onBackground
        val onMuted = MaterialTheme.colorScheme.onSurfaceVariant

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = surfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.CenterStart)
                            .clickable(onClick = onDismiss),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = onBg,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = "Images",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onBg,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Filter tabs: Trending / Templates
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("trending" to "Trending", "templates" to "Templates").forEach { (id, label) ->
                        val selected = activeTab == id
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) onBg.copy(alpha = 0.14f) else Color.Transparent,
                            modifier = Modifier.clickable { activeTab = id },
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) onBg else onMuted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Scrollable grid of style presets + My images section
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(presetRows) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { preset ->
                                ImagePresetCard(
                                    preset = preset,
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedPresetForPhoto = preset },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    // My images section (matches screenshot 1000130322.jpg)
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "My images",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onBg,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            if (myImages.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Your created and used images will appear here.",
                                        fontSize = 13.sp,
                                        color = onMuted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (myImageRows.isNotEmpty()) {
                        items(myImageRows) { triple ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                triple.forEach { entry ->
                                    MyImageGridTile(
                                        entry = entry,
                                        modifier = Modifier.weight(1f),
                                        onClick = { previewMyImage = entry },
                                    )
                                }
                                repeat(3 - triple.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                // Bottom sticky composer bar ("Describe an image")
                Surface(
                    color = bg,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        composerPhotoPreview?.let { thumb ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, onBg.copy(alpha = 0.14f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)),
                                    )
                                    Text("Photo attached", fontSize = 12.sp, color = onBg)
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove photo",
                                        tint = onMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                composerPhotoFile = null
                                                composerPhotoPreview = null
                                            },
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = surfaceVariant.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, onBg.copy(alpha = 0.1f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        composerPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Pick photo", tint = onBg, modifier = Modifier.size(21.dp))
                                }
                                Box(
                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (composerPrompt.isEmpty()) {
                                        Text(
                                            "Describe an image",
                                            fontSize = 15.sp,
                                            color = onMuted,
                                        )
                                    }
                                    BasicTextField(
                                        value = composerPrompt,
                                        onValueChange = { composerPrompt = it },
                                        textStyle = TextStyle(color = onBg, fontSize = 15.sp),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe an image…")
                                        }
                                        runCatching { speechLauncher.launch(intent) }
                                            .onFailure {
                                                Toast.makeText(context, "Speech recognition unavailable", Toast.LENGTH_SHORT).show()
                                            }
                                    },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voice prompt", tint = onBg, modifier = Modifier.size(21.dp))
                                }
                                val canSend = composerPrompt.isNotBlank() || composerPhotoFile != null
                                Surface(
                                    shape = CircleShape,
                                    color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clickable(enabled = canSend) {
                                            val f = composerPhotoFile
                                            if (f != null) ChatGptMyImagesStore.record(context, f, composerPrompt.take(28).ifBlank { "Image" })
                                            val promptText = composerPrompt.trim().ifBlank { "Generate an image based on this photo." }
                                            onSubmitImagePrompt(promptText, f, f?.let(::mimeFor) ?: "image/jpeg", null, null)
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = "Generate",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Exact "Choose how you'd like to add a photo." dialog from screenshot 1000130326.jpg
    selectedPresetForPhoto?.let { preset ->
        Dialog(onDismissRequest = { selectedPresetForPhoto = null }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = preset.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Choose how you'd like to add a photo.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = {
                            selectedPresetForPhoto = null
                            pendingPresetForCamera = preset
                            presetPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text("Choose photo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            selectedPresetForPhoto = null
                            val dir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                            val file = File(dir, "cam_${preset.id}_${System.currentTimeMillis()}.jpg")
                            val uri = runCatching {
                                FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                            }.getOrNull()
                            if (uri != null) {
                                pendingPresetForCamera = preset
                                pendingCameraFile = file
                                pendingCameraUri = uri
                                runCatching { presetCameraLauncher.launch(uri) }
                                    .onFailure {
                                        Toast.makeText(context, "Camera unavailable", Toast.LENGTH_SHORT).show()
                                    }
                            } else {
                                Toast.makeText(context, "Could not start camera", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text("Take photo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = { selectedPresetForPhoto = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Cancel",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    // Fullscreen preview for a tile in "My images"
    previewMyImage?.let { entry ->
        var bmp by remember(entry.path) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(entry.path) {
            bmp = withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                    BitmapFactory.decodeFile(entry.path, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }
        Dialog(
            onDismissRequest = { previewMyImage = null },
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
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = entry.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp).clickable { previewMyImage = null },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        val img = bmp
                        if (img != null) {
                            Image(
                                bitmap = img,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Button(
                            onClick = {
                                val f = File(entry.path)
                                previewMyImage = null
                                onSubmitImagePrompt("", f, mimeFor(f), null, null)
                            },
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Icon(Icons.Default.Image, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Use in chat", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private val PresetAssetBitmapCache = LruCache<String, ImageBitmap>(50)

@Composable
private fun ImagePresetCard(
    preset: ImageStylePreset,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val assetKey = "image_presets/${preset.id}.jpg"
    var previewBmp by remember(assetKey) {
        mutableStateOf(PresetAssetBitmapCache.get(assetKey))
    }
    LaunchedEffect(assetKey) {
        if (previewBmp != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(assetKey).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (loaded != null) {
            PresetAssetBitmapCache.put(assetKey, loaded)
            previewBmp = loaded
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(0.84f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(colors = preset.colors))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        val img = previewBmp
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = preset.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Subtle fallback only while loading or if an asset is missing
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
            )
            Text(
                text = preset.emoji,
                fontSize = 54.sp,
                modifier = Modifier.align(Alignment.Center).padding(bottom = 14.dp),
            )
        }
        // Bottom gradient scrim for crisp readable white title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                    ),
                ),
        )
        Text(
            text = preset.title,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 19.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun MyImageGridTile(
    entry: MyImageEntry,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var bmp by remember(entry.path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(entry.path) {
        bmp = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(entry.path, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 360) sample *= 2
                BitmapFactory.decodeFile(entry.path, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val img = bmp
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                Icons.Default.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
        }
    }
}
