package com.jarves.mh.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class ChatPluginSpec(
    val id: String,
    val name: String,
    val description: String,
    val accentColor: Color,
    val category: String = "Popular",
    val badgeText: String = name.take(1).uppercase(),
)

data class ChatPluginSection(
    val title: String,
    val plugins: List<ChatPluginSpec>,
)

val BUILT_IN_CHAT_PLUGINS = listOf(
    // Original built-ins (kept for existing saved plugin selections)
    ChatPluginSpec("web_search", "Web Search", "Search live web facts and links", Color(0xFF0EA5E9), "Built-in", "W"),
    ChatPluginSpec("image_studio", "Image Studio", "Generate & edit styled portraits", Color(0xFF10B981), "Built-in", "I"),
    ChatPluginSpec("voice_assistant", "Voice Assistant", "Tamil & English voice replies", Color(0xFF8B5CF6), "Built-in", "V"),
    ChatPluginSpec("code_runner", "Code Helper", "Write, explain & debug code", Color(0xFFF59E0B), "Built-in", "<>"),
    ChatPluginSpec("drive_sync", "Drive Sync", "Save & reference Google Drive files", Color(0xFF3B82F6), "Built-in", "D"),
    ChatPluginSpec("notes_bridge", "Notes Bridge", "Turn messages into saved notes", Color(0xFFEC4899), "Built-in", "N"),

    // Popular
    ChatPluginSpec("google_drive", "Google Drive", "Drive, Docs, Sheets or Slides", Color(0xFF34A853), "Popular", "GD"),
    ChatPluginSpec("google_calendar", "Google Calendar", "Manage Google Calendar events", Color(0xFF4285F4), "Popular", "31"),
    ChatPluginSpec("gmail", "Gmail", "Read and manage Gmail", Color(0xFFEA4335), "Popular", "M"),
    ChatPluginSpec("outlook_email", "Outlook Email", "Triage Outlook inboxes", Color(0xFF0078D4), "Popular", "O"),

    // New & Noteworthy
    ChatPluginSpec("shop", "Shop", "Shop millions of stores", Color(0xFF5A31F4), "New & Noteworthy", "S"),
    ChatPluginSpec("expedia", "Expedia", "Plan travel, flights & hotels", Color(0xFFFBBF24), "New & Noteworthy", "E"),
    ChatPluginSpec("booking_com", "Booking.com", "Find all best stays and more.", Color(0xFF003580), "New & Noteworthy", "B."),
    ChatPluginSpec("icloud_mail", "iCloud Mail", "Read and manage iCloud email", Color(0xFF0EA5E9), "New & Noteworthy", "iC"),

    // Small Business
    ChatPluginSpec("dropbox", "Dropbox", "Find, create, and take action", Color(0xFF0061FF), "Small Business", "DB"),
    ChatPluginSpec("hubspot", "HubSpot", "Insights to action in HubSpot", Color(0xFFFF7A59), "Small Business", "H"),
    ChatPluginSpec("stripe", "Stripe", "Accept payments, grow revenue.", Color(0xFF635BFF), "Small Business", "St"),
    ChatPluginSpec("canva", "Canva", "Editable designs, made in chat", Color(0xFF00C4CC), "Small Business", "Ca"),

    // Real Estate
    ChatPluginSpec("real_estate_agent", "Real Estate Agent", "Grow your real estate business", Color(0xFF38BDF8), "Real Estate", "RE"),
    ChatPluginSpec("follow_up_boss", "Follow Up Boss", "Your real estate CRM assistant", Color(0xFFEF4444), "Real Estate", "FB"),
    ChatPluginSpec("cloze", "Cloze", "AI-driven real estate platform", Color(0xFFF59E0B), "Real Estate", "Cz"),
    ChatPluginSpec("boldtrail", "BoldTrail", "Take action with BoldTrail", Color(0xFFD946EF), "Real Estate", "B"),

    // Productivity
    ChatPluginSpec("browser", "Browser", "Browse with ChatGPT", Color(0xFF64748B), "Productivity", "Br"),
    ChatPluginSpec("notion", "Notion", "Create docs, tasks, databases", Color(0xFF1F2937), "Productivity", "N"),
    ChatPluginSpec("sites", "Sites", "Build interactive site previews", Color(0xFF3B82F6), "Productivity", "Si"),
    ChatPluginSpec("firecrawl", "Firecrawl", "Search and access more data", Color(0xFFF97316), "Productivity", "FC"),

    // Communication
    ChatPluginSpec("slack", "Slack", "Read and manage Slack", Color(0xFF4A154B), "Communication", "#"),
    ChatPluginSpec("hostinger_mail", "Hostinger Mail", "Use Hostinger Mail", Color(0xFF673DE6), "Communication", "HM"),
    ChatPluginSpec("teams", "Teams", "Summarize Teams and follow up", Color(0xFF6264A7), "Communication", "T"),
    ChatPluginSpec("zoom", "Zoom", "Insights from Zoom", Color(0xFF2D8CFF), "Communication", "Z"),

    // Creativity (Canva shared across Small Business & Creativity)
    ChatPluginSpec("figma", "Figma", "Create designs, ship to code", Color(0xFFF24E1E), "Creativity", "Fi"),
    ChatPluginSpec("higgsfield", "Higgsfield", "Every image and video model", Color(0xFFA3E635), "Creativity", "Hf"),
    ChatPluginSpec("runway", "Runway", "Generate with every AI model", Color(0xFF334155), "Creativity", "R"),

    // Developer Tools
    ChatPluginSpec("supabase", "Supabase", "Manage and query databases", Color(0xFF3ECF8E), "Developer Tools", "⚡"),
    ChatPluginSpec("tinyfish", "TinyFish", "Automate web work, logins too", Color(0xFFFB923C), "Developer Tools", "TF"),
    ChatPluginSpec("vercel", "Vercel", "Build and deploy apps", Color(0xFF18181B), "Developer Tools", "▲"),
    ChatPluginSpec("remote_desktop_commander", "Remote Desktop Commander", "Use your computer from chat", Color(0xFF475569), "Developer Tools", "DC"),

    // Healthcare
    ChatPluginSpec("hevy", "Hevy", "Gym workout plans and insights", Color(0xFF1E293B), "Healthcare", "H"),
    ChatPluginSpec("coros", "COROS", "Know your training. Plan ahead", Color(0xFFE11D48), "Healthcare", "CO"),
    ChatPluginSpec("fitness_ai_connector", "Fitness AI Connector", "AI coach for your Garmin data", Color(0xFF06B6D4), "Healthcare", "FA"),
    ChatPluginSpec("tredict", "Tredict", "Analyze workouts, create plans", Color(0xFF0F766E), "Healthcare", "Tr"),

    // Finance
    ChatPluginSpec("finances", "Finances", "Personalized finance insights", Color(0xFF22C55E), "Finance", "$"),
    ChatPluginSpec("public_equity_investing", "Public Equity Investing", "Public equity research", Color(0xFF16A34A), "Finance", "PE"),
    ChatPluginSpec("interactive_brokers", "Interactive Brokers (IBKR)", "Analyze global markets", Color(0xFFDC2626), "Finance", "IB"),
    ChatPluginSpec("binance", "Binance", "Explore Binance market data", Color(0xFFF0B90B), "Finance", "Bn"),

    // Travel (Booking.com & Expedia shared across sections)
    ChatPluginSpec("skyscanner", "Skyscanner", "Find cheap flights", Color(0xFF0770E3), "Travel", "Sk"),
    ChatPluginSpec("trip_com", "Trip.com", "All-in-one Travel Companion", Color(0xFF2563EB), "Travel", "Tp"),

    // Entertainment
    ChatPluginSpec("spotify", "Spotify", "Music and podcasts for you", Color(0xFF1DB954), "Entertainment", "Sp"),
    ChatPluginSpec("daily_tarot", "Daily Tarot", "Draw cards and reflect", Color(0xFF312E81), "Entertainment", "DT"),
    ChatPluginSpec("flaim_fantasy", "Flaim Fantasy", "Your fantasy sports leagues", Color(0xFF64748B), "Entertainment", "FF"),
    ChatPluginSpec("apple_music", "Apple Music", "Build playlists and find music", Color(0xFFFA243C), "Entertainment", "♪"),

    // Education
    ChatPluginSpec("consensus", "Consensus", "Search peer-reviewed research", Color(0xFF0EA5E9), "Education", "C"),
    ChatPluginSpec("scispace", "SciSpace", "Find and cite research papers", Color(0xFFF97316), "Education", "SS"),
    ChatPluginSpec("zotero", "Zotero", "Find papers and add citations from Zotero", Color(0xFFCC2936), "Education", "Z"),
    ChatPluginSpec("scite", "Scite", "Search scientific literature", Color(0xFF2563EB), "Education", "S_"),

    // Sales
    ChatPluginSpec("sales", "Sales", "Practical workflows for sales", Color(0xFFEC4899), "Sales", "Sa"),
    ChatPluginSpec("actively", "Actively", "Per-Account Agents for GTM", Color(0xFF1F2937), "Sales", "A"),
    ChatPluginSpec("zoom_revenue_accelerator", "Zoom Revenue Accelerator", "Find sales insights", Color(0xFF2563EB), "Sales", "ZR"),
    ChatPluginSpec("apollo_io", "Apollo.io", "Find buyers and close deals", Color(0xFFEAB308), "Sales", "Ap"),

    // Marketing
    ChatPluginSpec("ahrefs", "Ahrefs", "Marketing, SEO & AI analytics", Color(0xFF2563EB), "Marketing", "a"),
    ChatPluginSpec("monday_com", "monday.com", "Manage projects, tasks & CRM", Color(0xFFFF3D57), "Marketing", "mo"),
    ChatPluginSpec("replit", "Replit", "Turn your ideas into real apps", Color(0xFFF26207), "Marketing", "Rp"),
    ChatPluginSpec("adspirer", "Adspirer", "Create, launch & analyze ads", Color(0xFF06B6D4), "Marketing", "AD"),

    // Legal
    ChatPluginSpec("mitratech_legal", "Mitratech Legal", "Powered by ARIES™", Color(0xFF1E3A8A), "Legal", "ML"),
    ChatPluginSpec("highq", "HighQ", "Search your matter data", Color(0xFFEA580C), "Legal", "HQ"),
    ChatPluginSpec("clio", "Clio", "Access Vincent in Clio", Color(0xFF0F172A), "Legal", "Cl"),
    ChatPluginSpec("relativity", "Relativity", "Administer Relativity aiR", Color(0xFFF97316), "Legal", "R"),

    // Accounting
    ChatPluginSpec("accounting", "Accounting", "Help with accounting, reporting, and audits.", Color(0xFFF43F5E), "Accounting", "Ac"),
    ChatPluginSpec("quickstart", "QuickStart", "Connect to NetSuite QuickStart", Color(0xFF38BDF8), "Accounting", "QS"),
    ChatPluginSpec("netsuite", "NetSuite", "Connect ChatGPT to NetSuite", Color(0xFF1E293B), "Accounting", "NS"),
    ChatPluginSpec("xero", "Xero", "Check your business finances", Color(0xFF13B5EA), "Accounting", "X"),

    // Business & Operations (Sales shared)
    ChatPluginSpec("shopify", "Shopify", "Create and manage your store", Color(0xFF95BF47), "Business & Operations", "Sh"),
    ChatPluginSpec("vidiq", "vidIQ", "Grow on YouTube, IG & TikTok", Color(0xFF1D4ED8), "Business & Operations", "iQ"),
    ChatPluginSpec("windsor_ai", "Windsor.ai", "Marketing reports, manage ads", Color(0xFF1E293B), "Business & Operations", "W."),

    // Data & Analytics
    ChatPluginSpec("data", "Data", "Answer questions with data", Color(0xFF60A5FA), "Data & Analytics", "Da"),
    ChatPluginSpec("gsc_wizard", "GSC Wizard - SEO analysis", "Search Console, Bing and GA4", Color(0xFF8B5CF6), "Data & Analytics", "GW"),
    ChatPluginSpec("semrush", "Semrush", "SEO and competitor data", Color(0xFFA855F7), "Data & Analytics", "Se"),
    ChatPluginSpec("posthog", "PostHog", "Analyze your product data", Color(0xFFF54E00), "Data & Analytics", "PH"),

    // Scientific Research
    ChatPluginSpec("undermind", "Undermind", "Find and read research papers", Color(0xFF2563EB), "Scientific Research", "μ"),
    ChatPluginSpec("life_sciences_literature", "Life Sciences Literature", "Find biomedical papers, preprints, and open-access full text", Color(0xFF3B82F6), "Scientific Research", "LS"),
    ChatPluginSpec("ngs_analysis_workbench", "NGS Analysis Workbench", "Analyze sequencing data", Color(0xFF0EA5E9), "Scientific Research", "NG"),
    ChatPluginSpec("life_sciences_databases", "Life Sciences Databases", "Query structured public life-science databases", Color(0xFF10B981), "Scientific Research", "LD"),

    // Security
    ChatPluginSpec("codex_security", "Codex Security", "Security scanning for your codebase", Color(0xFF3B82F6), "Security", "CS"),
    ChatPluginSpec("malwarebytes", "Malwarebytes", "Verify links, domains, phones.", Color(0xFF0066FF), "Security", "Mb"),
    ChatPluginSpec("daybreak", "Daybreak", "Find and fix vulnerabilities", Color(0xFF334155), "Security", "Db"),
    ChatPluginSpec("privacyhawk", "PrivacyHawk", "Protect your personal data", Color(0xFFDC2626), "Security", "PH"),

    // Other
    ChatPluginSpec("linkedin", "LinkedIn", "Find the right professional", Color(0xFF0A66C2), "Other", "in"),
    ChatPluginSpec("kleinanzeigen", "Kleinanzeigen", "Echte Deals. Echte Menschen.", Color(0xFF84CC16), "Other", "Kl"),
    ChatPluginSpec("etsy", "Etsy", "Shop Home, Style & More", Color(0xFFF1641E), "Other", "E"),
    ChatPluginSpec("homey", "Homey", "A better smart home.", Color(0xFF10B981), "Other", "Hy"),
)

private val PLUGINS_BY_ID: Map<String, ChatPluginSpec> = BUILT_IN_CHAT_PLUGINS.associateBy { it.id }

val CHAT_PLUGIN_SECTIONS: List<ChatPluginSection> = listOf(
    ChatPluginSection("Popular", listOfNotNull(
        PLUGINS_BY_ID["google_drive"], PLUGINS_BY_ID["google_calendar"],
        PLUGINS_BY_ID["gmail"], PLUGINS_BY_ID["outlook_email"],
    )),
    ChatPluginSection("New & Noteworthy", listOfNotNull(
        PLUGINS_BY_ID["shop"], PLUGINS_BY_ID["expedia"],
        PLUGINS_BY_ID["booking_com"], PLUGINS_BY_ID["icloud_mail"],
    )),
    ChatPluginSection("Small Business", listOfNotNull(
        PLUGINS_BY_ID["dropbox"], PLUGINS_BY_ID["hubspot"],
        PLUGINS_BY_ID["stripe"], PLUGINS_BY_ID["canva"],
    )),
    ChatPluginSection("Real Estate", listOfNotNull(
        PLUGINS_BY_ID["real_estate_agent"], PLUGINS_BY_ID["follow_up_boss"],
        PLUGINS_BY_ID["cloze"], PLUGINS_BY_ID["boldtrail"],
    )),
    ChatPluginSection("Productivity", listOfNotNull(
        PLUGINS_BY_ID["browser"], PLUGINS_BY_ID["notion"],
        PLUGINS_BY_ID["sites"], PLUGINS_BY_ID["firecrawl"],
    )),
    ChatPluginSection("Communication", listOfNotNull(
        PLUGINS_BY_ID["slack"], PLUGINS_BY_ID["hostinger_mail"],
        PLUGINS_BY_ID["teams"], PLUGINS_BY_ID["zoom"],
    )),
    ChatPluginSection("Creativity", listOfNotNull(
        PLUGINS_BY_ID["canva"], PLUGINS_BY_ID["figma"],
        PLUGINS_BY_ID["higgsfield"], PLUGINS_BY_ID["runway"],
    )),
    ChatPluginSection("Developer Tools", listOfNotNull(
        PLUGINS_BY_ID["supabase"], PLUGINS_BY_ID["tinyfish"],
        PLUGINS_BY_ID["vercel"], PLUGINS_BY_ID["remote_desktop_commander"],
    )),
    ChatPluginSection("Healthcare", listOfNotNull(
        PLUGINS_BY_ID["hevy"], PLUGINS_BY_ID["coros"],
        PLUGINS_BY_ID["fitness_ai_connector"], PLUGINS_BY_ID["tredict"],
    )),
    ChatPluginSection("Finance", listOfNotNull(
        PLUGINS_BY_ID["finances"], PLUGINS_BY_ID["public_equity_investing"],
        PLUGINS_BY_ID["interactive_brokers"], PLUGINS_BY_ID["binance"],
    )),
    ChatPluginSection("Travel", listOfNotNull(
        PLUGINS_BY_ID["booking_com"], PLUGINS_BY_ID["skyscanner"],
        PLUGINS_BY_ID["expedia"], PLUGINS_BY_ID["trip_com"],
    )),
    ChatPluginSection("Entertainment", listOfNotNull(
        PLUGINS_BY_ID["spotify"], PLUGINS_BY_ID["daily_tarot"],
        PLUGINS_BY_ID["flaim_fantasy"], PLUGINS_BY_ID["apple_music"],
    )),
    ChatPluginSection("Education", listOfNotNull(
        PLUGINS_BY_ID["consensus"], PLUGINS_BY_ID["scispace"],
        PLUGINS_BY_ID["zotero"], PLUGINS_BY_ID["scite"],
    )),
    ChatPluginSection("Sales", listOfNotNull(
        PLUGINS_BY_ID["sales"], PLUGINS_BY_ID["actively"],
        PLUGINS_BY_ID["zoom_revenue_accelerator"], PLUGINS_BY_ID["apollo_io"],
    )),
    ChatPluginSection("Marketing", listOfNotNull(
        PLUGINS_BY_ID["ahrefs"], PLUGINS_BY_ID["monday_com"],
        PLUGINS_BY_ID["replit"], PLUGINS_BY_ID["adspirer"],
    )),
    ChatPluginSection("Legal", listOfNotNull(
        PLUGINS_BY_ID["mitratech_legal"], PLUGINS_BY_ID["highq"],
        PLUGINS_BY_ID["clio"], PLUGINS_BY_ID["relativity"],
    )),
    ChatPluginSection("Accounting", listOfNotNull(
        PLUGINS_BY_ID["accounting"], PLUGINS_BY_ID["quickstart"],
        PLUGINS_BY_ID["netsuite"], PLUGINS_BY_ID["xero"],
    )),
    ChatPluginSection("Business & Operations", listOfNotNull(
        PLUGINS_BY_ID["shopify"], PLUGINS_BY_ID["vidiq"],
        PLUGINS_BY_ID["windsor_ai"], PLUGINS_BY_ID["sales"],
    )),
    ChatPluginSection("Data & Analytics", listOfNotNull(
        PLUGINS_BY_ID["data"], PLUGINS_BY_ID["gsc_wizard"],
        PLUGINS_BY_ID["semrush"], PLUGINS_BY_ID["posthog"],
    )),
    ChatPluginSection("Scientific Research", listOfNotNull(
        PLUGINS_BY_ID["undermind"], PLUGINS_BY_ID["life_sciences_literature"],
        PLUGINS_BY_ID["ngs_analysis_workbench"], PLUGINS_BY_ID["life_sciences_databases"],
    )),
    ChatPluginSection("Security", listOfNotNull(
        PLUGINS_BY_ID["codex_security"], PLUGINS_BY_ID["malwarebytes"],
        PLUGINS_BY_ID["daybreak"], PLUGINS_BY_ID["privacyhawk"],
    )),
    ChatPluginSection("Other", listOfNotNull(
        PLUGINS_BY_ID["linkedin"], PLUGINS_BY_ID["kleinanzeigen"],
        PLUGINS_BY_ID["etsy"], PLUGINS_BY_ID["homey"],
    )),
    ChatPluginSection("Built-in", listOfNotNull(
        PLUGINS_BY_ID["web_search"], PLUGINS_BY_ID["image_studio"],
        PLUGINS_BY_ID["voice_assistant"], PLUGINS_BY_ID["code_runner"],
        PLUGINS_BY_ID["drive_sync"], PLUGINS_BY_ID["notes_bridge"],
    )),
)

val CHAT_PERSONALITY_OPTIONS = listOf(
    "Default" to "Balanced, clear, helpful replies",
    "Friendly" to "Warm, casual, encouraging tone",
    "Concise" to "Short, direct answers with no fluff",
    "Tutor" to "Step-by-step teaching with examples",
    "Tamil Expert" to "Natural, fluent Tamil explanations",
    "Coder" to "Technical, precise code-first responses",
)

data class MemoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class VaultPasswordEntry(
    val id: String = UUID.randomUUID().toString(),
    val site: String,
    val username: String,
    val secret: String,
)

data class ScheduledTaskEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val prompt: String,
    val timeLabel: String,
    val repeatLabel: String,
    val enabled: Boolean = true,
    val status: String = if (enabled) "active" else "paused",
    val emoji: String = "⏰",
    val language: String = "ta", // "ta" = தமிழ், "en" = English
)

private fun formatScheduledPromptForRun(prompt: String, language: String): String {
    val clean = prompt.trim()
    if (clean.isEmpty()) return clean
    return when {
        language.equals("ta", ignoreCase = true) -> {
            if (clean.contains("தமிழில் பதில்", ignoreCase = true)) clean
            else "$clean\n\n(தயவுசெய்து இயல்பான, தெளிவான தமிழில் பதில் சொல்லவும்.)"
        }
        clean.any { it in '\u0B80'..'\u0BFF' } -> {
            if (clean.contains("reply in clear English", ignoreCase = true)) clean
            else "$clean\n\n(Please understand the Tamil request above and reply in clear English.)"
        }
        else -> clean
    }
}

data class ScheduledTemplateSpec(
    val emoji: String,
    val title: String,
    val prompt: String,
    val defaultTime: String = "09:00 AM",
    val defaultRepeat: String = "Weekly",
)

val RECOMMENDED_SCHEDULED_TEMPLATES = listOf(
    ScheduledTemplateSpec("🎬", "Suggest what to watch", "Suggest 5 great movies or series I should watch this weekend based on trending picks.", "07:00 PM", "Weekly"),
    ScheduledTemplateSpec("🎲", "Help me learn a language", "Give me a fun 10-minute language lesson with 5 useful phrases, pronunciation, and a quick quiz.", "08:00 AM", "Daily"),
    ScheduledTemplateSpec("🧹", "Help me tidy my home", "Give me one quick 15-minute home tidying mission to make my space cleaner today.", "10:00 AM", "Weekly"),
    ScheduledTemplateSpec("🏋️", "Plan workouts that fit my goals", "Create a balanced workout plan for this week with sets, reps, and rest tips.", "06:30 AM", "Weekly"),
    ScheduledTemplateSpec("📗", "Set up my monthly budget", "Help me review income, expenses, and savings targets for this month's budget.", "09:00 AM", "Monthly"),
    ScheduledTemplateSpec("📰", "Update me on the news", "Summarize today's top world, tech, and India news stories in clear bullet points.", "08:00 AM", "Daily"),
    ScheduledTemplateSpec("👕", "Outfit ideas based on my closet", "Suggest 3 clean, stylish outfit combinations for today's weather and plans.", "07:30 AM", "Daily"),
    ScheduledTemplateSpec("🎉", "Find something fun for my weekend", "Suggest 5 fun local activities, outings, or relaxing ideas for this weekend.", "06:00 PM", "Weekly"),
    ScheduledTemplateSpec("🎁", "Help me plan ahead for birthdays", "Remind me to plan thoughtful gifts and wishes for upcoming birthdays next week.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("📖", "Find me a great weekend read", "Recommend 3 engaging books or long-form articles worth reading this weekend.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("🔎", "Find new research worth my time", "Share 3 interesting recent research papers or breakthroughs summarized simply.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("🥗", "Plan my dinners for the week", "Create a simple 7-day dinner meal plan with an organized grocery list.", "11:00 AM", "Weekly"),
    ScheduledTemplateSpec("🎟️", "Find concerts I'd love to see", "Highlight upcoming concerts, live shows, or music events worth checking out.", "05:00 PM", "Weekly"),
    ScheduledTemplateSpec("🏷️", "Find discounts at stores I love", "Check for notable deals, seasonal sales, and coupon tips for my favorite categories.", "10:00 AM", "Weekly"),
    ScheduledTemplateSpec("💼", "Find my next job", "Curate fresh job opportunities, skill tips, and interview prep ideas for my profile.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("☀️", "Help me plan around the weather", "Give me today's weather-aware planning tips for commute, outfits, and errands.", "07:00 AM", "Daily"),
    ScheduledTemplateSpec("📈", "Keep me updated on my industry", "Summarize the biggest updates, launches, and trends in my industry this week.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("🔔", "Keep me updated on a topic", "Send me a crisp update on the topic I'm following with key takeaways.", "08:30 AM", "Daily"),
    ScheduledTemplateSpec("🏷️", "Tell me when the price drops", "Remind me to check price trends and best buying timing for items on my wishlist.", "10:00 AM", "Daily"),
    ScheduledTemplateSpec("📊", "Track company news", "Summarize important announcements, earnings, and product news for the companies I track.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("🎂", "Never forget a birthday", "Help me review upcoming birthdays and suggest short, warm birthday messages.", "08:00 AM", "Monthly"),
    ScheduledTemplateSpec("🛒", "Help me choose what to buy", "Compare top value-for-money options for what I'm planning to buy next.", "11:00 AM", "Weekly"),
    ScheduledTemplateSpec("📩", "Clean up my inbox", "Give me a quick checklist to triage, archive, and unsubscribe from inbox clutter.", "09:30 AM", "Weekly"),
    ScheduledTemplateSpec("📬", "Show me what needs my attention", "Help me list urgent emails, pending replies, and top priorities for today.", "09:00 AM", "Daily"),
    ScheduledTemplateSpec("⏰", "Remind me before my free trial ends", "Check my active free trials and remind me which ones to keep or cancel soon.", "10:00 AM", "Weekly"),
    ScheduledTemplateSpec("🚀", "Keep me up on my competitors", "Summarize notable competitor moves, feature launches, and pricing updates.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("📋", "Keep my job search organized", "Review my applications, follow-up reminders, and next interview prep steps.", "09:00 AM", "Weekly"),
    ScheduledTemplateSpec("📅", "Help me stay ahead of deadlines", "List upcoming deadlines for the next 7 days and break down today's must-do steps.", "08:30 AM", "Daily"),
    ScheduledTemplateSpec("📦", "Keep my orders and returns on track", "Remind me to check delivery ETAs, pending refunds, and return windows.", "10:00 AM", "Weekly"),
    ScheduledTemplateSpec("🎟️", "Find deals in my inbox worth using", "Highlight promo codes and reward offers worth using before they expire.", "12:00 PM", "Weekly"),
    ScheduledTemplateSpec("📝", "Turn family emails into a to-do list", "Turn recent family messages and plans into a simple, clear action checklist.", "07:00 PM", "Daily"),
)

class ChatGptCustomizeStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEnabledPluginIds(): Set<String> {
        val saved = prefs.getStringSet(KEY_PLUGINS, null)
        return saved?.toSet() ?: setOf("web_search", "image_studio", "voice_assistant")
    }

    fun saveEnabledPluginIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_PLUGINS, ids.toSet()).apply()
    }

    fun loadPluginAccounts(): Map<String, String> {
        val raw = prefs.getString(KEY_PLUGIN_ACCOUNTS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val email = obj.optString(key).trim()
                    if (email.isNotEmpty()) put(key, email)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePluginAccounts(accounts: Map<String, String>) {
        val obj = JSONObject()
        accounts.forEach { (key, value) ->
            if (value.isNotBlank()) obj.put(key, value.trim())
        }
        prefs.edit().putString(KEY_PLUGIN_ACCOUNTS, obj.toString()).apply()
    }

    fun loadPersonality(): String =
        prefs.getString(KEY_PERSONALITY, "Default")?.takeIf(String::isNotBlank) ?: "Default"

    fun savePersonality(name: String) {
        prefs.edit().putString(KEY_PERSONALITY, name).apply()
    }

    fun loadMemories(): List<MemoryEntry> {
        val raw = prefs.getString(KEY_MEMORIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val text = obj.optString("text").trim()
                if (text.isEmpty()) return@mapNotNull null
                MemoryEntry(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    text = text,
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMemories(items: List<MemoryEntry>) {
        val arr = JSONArray()
        items.forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("text", m.text).put("updatedAt", m.updatedAt))
        }
        prefs.edit().putString(KEY_MEMORIES, arr.toString()).apply()
    }

    fun loadConnectorValue(key: String): String =
        prefs.getString("conn_$key", "")?.trim().orEmpty()

    fun saveConnectorValue(key: String, value: String) {
        if (value.isBlank()) prefs.edit().remove("conn_$key").apply()
        else prefs.edit().putString("conn_$key", value.trim()).apply()
    }

    fun loadPasswords(): List<VaultPasswordEntry> {
        val raw = prefs.getString(KEY_PASSWORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val site = obj.optString("site").trim()
                if (site.isEmpty()) return@mapNotNull null
                VaultPasswordEntry(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    site = site,
                    username = obj.optString("username").trim(),
                    secret = obj.optString("secret"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePasswords(items: List<VaultPasswordEntry>) {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("site", p.site)
                    .put("username", p.username)
                    .put("secret", p.secret),
            )
        }
        prefs.edit().putString(KEY_PASSWORDS, arr.toString()).apply()
    }

    fun loadScheduledTasks(): List<ScheduledTaskEntry> {
        val raw = prefs.getString(KEY_SCHEDULED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                val prompt = obj.optString("prompt").trim()
                if (title.isEmpty() && prompt.isEmpty()) return@mapNotNull null
                val enabledFlag = obj.optBoolean("enabled", true)
                val statusVal = obj.optString("status").takeIf(String::isNotBlank)
                    ?: if (enabledFlag) "active" else "paused"
                ScheduledTaskEntry(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = title.ifBlank { prompt.take(28) },
                    prompt = prompt,
                    timeLabel = obj.optString("timeLabel", "09:00 AM"),
                    repeatLabel = obj.optString("repeatLabel", "Daily"),
                    enabled = statusVal == "active",
                    status = statusVal,
                    emoji = obj.optString("emoji").ifBlank { "⏰" },
                    language = obj.optString("language").takeIf { it == "ta" || it == "en" } ?: "ta",
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveScheduledTasks(items: List<ScheduledTaskEntry>) {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("prompt", t.prompt)
                    .put("timeLabel", t.timeLabel)
                    .put("repeatLabel", t.repeatLabel)
                    .put("enabled", t.status == "active")
                    .put("status", t.status)
                    .put("emoji", t.emoji)
                    .put("language", t.language),
            )
        }
        prefs.edit().putString(KEY_SCHEDULED, arr.toString()).apply()
    }

    fun loadRemoteEnabled(): Boolean = prefs.getBoolean(KEY_REMOTE_ENABLED, false)
    fun saveRemoteEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_REMOTE_ENABLED, enabled).apply() }

    fun loadRemoteHostUrl(): String = prefs.getString(KEY_REMOTE_URL, "")?.trim().orEmpty()
    fun saveRemoteHostUrl(url: String) { prefs.edit().putString(KEY_REMOTE_URL, url.trim()).apply() }

    fun loadCustomRefSites(): List<CustomRefSite> {
        val raw = prefs.getString(KEY_CUSTOM_REF_SITES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = obj.optString("url").trim()
                if (url.isBlank()) return@mapNotNull null
                val name = obj.optString("name").trim().ifBlank { deriveRefSiteName(url) }
                CustomRefSite(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    name = name,
                    url = url,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomRefSites(sites: List<CustomRefSite>) {
        val arr = JSONArray()
        sites.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("url", s.url),
            )
        }
        prefs.edit().putString(KEY_CUSTOM_REF_SITES, arr.toString()).apply()
    }

    fun buildContextPrefix(): String {
        val personality = loadPersonality()
        val memories = loadMemories()
        val location = loadConnectorValue("location")
        val parts = mutableListOf<String>()
        if (personality != "Default") {
            val desc = CHAT_PERSONALITY_OPTIONS.firstOrNull { it.first == personality }?.second.orEmpty()
            parts += "Preferred style/personality: $personality ($desc)."
        }
        if (memories.isNotEmpty()) {
            parts += "Remembered user preferences:\n" + memories.take(12).joinToString("\n") { "- ${it.text}" }
        }
        if (location.isNotBlank()) {
            parts += "User location context: $location."
        }
        return if (parts.isEmpty()) "" else "[Customize Context]\n" + parts.joinToString("\n") + "\n\n"
    }

    companion object {
        private const val PREFS_NAME = "cgpt_customize_prefs"
        private const val KEY_PLUGINS = "enabled_plugins"
        private const val KEY_PLUGIN_ACCOUNTS = "plugin_accounts_json"
        private const val KEY_PERSONALITY = "personality"
        private const val KEY_MEMORIES = "memories_json"
        private const val KEY_PASSWORDS = "vault_passwords_json"
        private const val KEY_SCHEDULED = "scheduled_tasks_json"
        private const val KEY_REMOTE_ENABLED = "remote_enabled"
        private const val KEY_REMOTE_URL = "remote_url"
        private const val KEY_CUSTOM_REF_SITES = "custom_ref_sites_json"
    }
}

data class CustomRefSite(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
)

internal fun deriveRefSiteName(url: String): String {
    val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        .removePrefix("www.")
        .substringBefore('.')
    return host.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        .ifBlank { "Site" }
}

private fun formatMemoryAge(memories: List<MemoryEntry>): String {
    val latest = memories.maxOfOrNull { it.updatedAt } ?: return "Not set"
    val diffDays = ((System.currentTimeMillis() - latest) / 86_400_000L).coerceAtLeast(0L)
    return when {
        diffDays == 0L -> "Today"
        diffDays == 1L -> "Yesterday"
        else -> "$diffDays days ago"
    }
}

/**
 * Fullscreen ChatGPT-style Customize screen matching screenshot 1000130464.jpg:
 * - Card 1: Plugins (count), Memory (relative age), Personality (mode)
 * - Card 2: Email, Calendar, Contacts, Passwords (count)
 * - Card 3: Location
 */
@Composable
fun ChatGptCustomizeDialog(
    store: ChatGptCustomizeStore,
    onDismiss: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val pageBg = if (isDark) Color(0xFF0E0E10) else Color(0xFFF6F6F8)
    val cardBg = if (isDark) Color(0xFF1C1C20) else Color.White
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    var enabledPlugins by remember { mutableStateOf(store.loadEnabledPluginIds()) }
    var memories by remember { mutableStateOf(store.loadMemories()) }
    var personality by remember { mutableStateOf(store.loadPersonality()) }
    var passwords by remember { mutableStateOf(store.loadPasswords()) }
    var emailValue by remember { mutableStateOf(store.loadConnectorValue("email")) }
    var calendarValue by remember { mutableStateOf(store.loadConnectorValue("calendar")) }
    var contactsValue by remember { mutableStateOf(store.loadConnectorValue("contacts")) }
    var locationValue by remember { mutableStateOf(store.loadConnectorValue("location")) }

    var showPlugins by remember { mutableStateOf(false) }
    var showMemory by remember { mutableStateOf(false) }
    var showPersonality by remember { mutableStateOf(false) }
    var showPasswords by remember { mutableStateOf(false) }
    var editingConnector by remember { mutableStateOf<Triple<String, String, String>?>(null) } // key, label, hint

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBg)
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            // Top bar with circular Back button & centered Customize title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = "Customize",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Card Group 1: Plugins, Memory, Personality
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(0.8.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        CustomizeRowItem(
                            icon = Icons.Outlined.Extension,
                            iconTint = Color(0xFF10B981),
                            label = "Plugins",
                            valueText = "${enabledPlugins.size} added",
                            valueAccent = false,
                            onClick = { showPlugins = true },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.MenuBook,
                            iconTint = Color(0xFFF59E0B),
                            label = "Memory",
                            valueText = formatMemoryAge(memories),
                            valueAccent = false,
                            onClick = { showMemory = true },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.SentimentSatisfied,
                            iconTint = Color(0xFF38BDF8),
                            label = "Personality",
                            valueText = personality,
                            valueAccent = false,
                            onClick = { showPersonality = true },
                        )
                    }
                }

                // Card Group 2: Email, Calendar, Contacts, Passwords
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(0.8.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        CustomizeRowItem(
                            icon = Icons.Outlined.Email,
                            iconTint = Color(0xFF9CA3AF),
                            label = "Email",
                            valueText = if (emailValue.isBlank()) "Connect" else "Connected",
                            valueAccent = emailValue.isBlank(),
                            onClick = { editingConnector = Triple("email", "Email", "you@gmail.com") },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.CalendarToday,
                            iconTint = Color(0xFF60A5FA),
                            label = "Calendar",
                            valueText = if (calendarValue.isBlank()) "Connect" else "Connected",
                            valueAccent = calendarValue.isBlank(),
                            onClick = { editingConnector = Triple("calendar", "Calendar", "Calendar name or sync note") },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.Person,
                            iconTint = Color(0xFF2563EB),
                            label = "Contacts",
                            valueText = if (contactsValue.isBlank()) "Connect" else "Connected",
                            valueAccent = contactsValue.isBlank(),
                            onClick = { editingConnector = Triple("contacts", "Contacts", "Contacts group or label") },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.Lock,
                            iconTint = Color(0xFF9333EA),
                            label = "Passwords",
                            valueText = if (passwords.size == 1) "1 item" else "${passwords.size} items",
                            valueAccent = false,
                            onClick = { showPasswords = true },
                        )
                    }
                }

                // Card Group 3: Location
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(0.8.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CustomizeRowItem(
                        icon = Icons.Outlined.LocationOn,
                        iconTint = Color(0xFF22C55E),
                        label = "Location",
                        valueText = if (locationValue.isBlank()) "Connect" else locationValue,
                        valueAccent = locationValue.isBlank(),
                        onClick = { editingConnector = Triple("location", "Location", "e.g. Chennai, Tamil Nadu") },
                    )
                }
            }
        }
    }

    if (showPlugins) {
        ChatGptPluginsDialog(
            enabledIds = enabledPlugins,
            onToggle = { id ->
                val next = if (id in enabledPlugins) enabledPlugins - id else enabledPlugins + id
                enabledPlugins = next
                store.saveEnabledPluginIds(next)
            },
            onSetEnabled = { next ->
                enabledPlugins = next
                store.saveEnabledPluginIds(next)
            },
            onDismiss = { showPlugins = false },
        )
    }

    if (showMemory) {
        MemoryManagerDialog(
            memories = memories,
            onUpdate = { next ->
                memories = next
                store.saveMemories(next)
            },
            onDismiss = { showMemory = false },
        )
    }

    if (showPersonality) {
        PersonalityPickerDialog(
            selected = personality,
            onSelect = { next ->
                personality = next
                store.savePersonality(next)
                showPersonality = false
            },
            onDismiss = { showPersonality = false },
        )
    }

    if (showPasswords) {
        VaultPasswordsDialog(
            items = passwords,
            onUpdate = { next ->
                passwords = next
                store.savePasswords(next)
            },
            onDismiss = { showPasswords = false },
        )
    }

    editingConnector?.let { (key, label, hint) ->
        val current = when (key) {
            "email" -> emailValue
            "calendar" -> calendarValue
            "contacts" -> contactsValue
            "location" -> locationValue
            else -> ""
        }
        var draft by remember(key, current) { mutableStateOf(current) }
        AlertDialog(
            onDismissRequest = { editingConnector = null },
            title = { Text("Connect $label") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(hint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val saved = draft.trim()
                    store.saveConnectorValue(key, saved)
                    when (key) {
                        "email" -> emailValue = saved
                        "calendar" -> calendarValue = saved
                        "contacts" -> contactsValue = saved
                        "location" -> locationValue = saved
                    }
                    editingConnector = null
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (current.isNotBlank()) {
                        TextButton(onClick = {
                            store.saveConnectorValue(key, "")
                            when (key) {
                                "email" -> emailValue = ""
                                "calendar" -> calendarValue = ""
                                "contacts" -> contactsValue = ""
                                "location" -> locationValue = ""
                            }
                            editingConnector = null
                        }) { Text("Disconnect", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { editingConnector = null }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun CustomizeRowItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    valueText: String,
    valueAccent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valueText,
            fontSize = 14.sp,
            fontWeight = if (valueAccent) FontWeight.Medium else FontWeight.Normal,
            color = if (valueAccent) Color(0xFF2563EB) else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

private val BUILT_IN_TOOL_PLUGIN_IDS: Set<String> = setOf(
    "web_search",
    "image_studio",
    "voice_assistant",
    "code_runner",
    "drive_sync",
    "notes_bridge",
)

private val GOOGLE_PLUGIN_IDS: List<String> = listOf(
    "google_drive",
    "gmail",
    "google_calendar",
)

private val PLUGIN_LOGIN_URLS: Map<String, String> = mapOf(
    // Google Workspace
    "google_drive" to "https://accounts.google.com/",
    "google_calendar" to "https://accounts.google.com/",
    "gmail" to "https://accounts.google.com/",
    // Popular & New
    "outlook_email" to "https://login.live.com/",
    "shop" to "https://shop.app/",
    "expedia" to "https://www.expedia.com/login",
    "booking_com" to "https://account.booking.com/sign-in",
    "icloud_mail" to "https://www.icloud.com/mail",
    // Small Business
    "dropbox" to "https://www.dropbox.com/login",
    "hubspot" to "https://app.hubspot.com/login",
    "stripe" to "https://dashboard.stripe.com/login",
    "canva" to "https://www.canva.com/login/",
    // Real Estate
    "real_estate_agent" to "https://www.realtor.com/",
    "follow_up_boss" to "https://app.followupboss.com/login",
    "cloze" to "https://www.cloze.com/app",
    "boldtrail" to "https://www.insiderealestate.com/",
    // Productivity
    "browser" to "https://www.google.com/",
    "notion" to "https://www.notion.so/login",
    "sites" to "https://sites.google.com/",
    "firecrawl" to "https://www.firecrawl.dev/signin",
    // Communication
    "slack" to "https://slack.com/signin",
    "hostinger_mail" to "https://mail.hostinger.com/",
    "teams" to "https://teams.microsoft.com/",
    "zoom" to "https://zoom.us/signin",
    // Creativity
    "figma" to "https://www.figma.com/login",
    "higgsfield" to "https://higgsfield.ai/",
    "runway" to "https://app.runwayml.com/login",
    // Developer Tools
    "supabase" to "https://supabase.com/dashboard/sign-in",
    "tinyfish" to "https://www.tinyfish.io/",
    "vercel" to "https://vercel.com/login",
    "remote_desktop_commander" to "https://remotedesktop.google.com/",
    // Healthcare
    "hevy" to "https://hevy.com/login",
    "coros" to "https://training.coros.com/login",
    "fitness_ai_connector" to "https://connect.garmin.com/signin/",
    "tredict" to "https://www.tredict.com/",
    // Finance
    "finances" to "https://www.google.com/finance/",
    "public_equity_investing" to "https://www.morningstar.com/",
    "interactive_brokers" to "https://www.interactivebrokers.com/sso/Login",
    "binance" to "https://accounts.binance.com/en/login",
    // Travel
    "skyscanner" to "https://www.skyscanner.com/",
    "trip_com" to "https://www.trip.com/account/signin",
    // Entertainment
    "spotify" to "https://accounts.spotify.com/login",
    "daily_tarot" to "https://labyrinthos.co/",
    "flaim_fantasy" to "https://www.flaim.ai/",
    "apple_music" to "https://music.apple.com/",
    // Education
    "consensus" to "https://consensus.app/",
    "scispace" to "https://typeset.io/login",
    "zotero" to "https://www.zotero.org/user/login/",
    "scite" to "https://scite.ai/login",
    // Sales
    "sales" to "https://www.salesforce.com/login/",
    "actively" to "https://www.actively.ai/",
    "zoom_revenue_accelerator" to "https://zoom.us/signin",
    "apollo_io" to "https://app.apollo.io/#/login",
    // Marketing
    "ahrefs" to "https://app.ahrefs.com/user/login",
    "monday_com" to "https://auth.monday.com/login",
    "replit" to "https://replit.com/login",
    "adspirer" to "https://www.adspirer.com/",
    // Legal
    "mitratech_legal" to "https://mitratech.com/",
    "highq" to "https://www.thomsonreuters.com/en/products-services/legal/highq.html",
    "clio" to "https://app.clio.com/",
    "relativity" to "https://www.relativity.com/",
    // Accounting
    "accounting" to "https://quickbooks.intuit.com/login/",
    "quickstart" to "https://system.netsuite.com/pages/customerlogin.jsp",
    "netsuite" to "https://system.netsuite.com/pages/customerlogin.jsp",
    "xero" to "https://login.xero.com/",
    // Business & Operations
    "shopify" to "https://accounts.shopify.com/login",
    "vidiq" to "https://app.vidiq.com/auth/login",
    "windsor_ai" to "https://onboard.windsor.ai/",
    // Data & Analytics
    "data" to "https://analytics.google.com/",
    "gsc_wizard" to "https://search.google.com/search-console",
    "semrush" to "https://www.semrush.com/login/",
    "posthog" to "https://app.posthog.com/login",
    // Scientific Research
    "undermind" to "https://www.undermind.ai/",
    "life_sciences_literature" to "https://pubmed.ncbi.nlm.nih.gov/",
    "ngs_analysis_workbench" to "https://usegalaxy.org/",
    "life_sciences_databases" to "https://www.ncbi.nlm.nih.gov/",
    // Security
    "codex_security" to "https://github.com/login",
    "malwarebytes" to "https://my.malwarebytes.com/login",
    "daybreak" to "https://www.daybreak.security/",
    "privacyhawk" to "https://app.privacyhawk.com/",
    // Other
    "linkedin" to "https://www.linkedin.com/login",
    "kleinanzeigen" to "https://www.kleinanzeigen.de/m-einloggen.html",
    "etsy" to "https://www.etsy.com/signin",
    "homey" to "https://homey.app/login",
)

private fun pluginLoginUrl(pluginId: String): String =
    PLUGIN_LOGIN_URLS[pluginId] ?: "https://www.google.com/"

private fun pluginHostLabel(url: String): String =
    runCatching { Uri.parse(url).host?.removePrefix("www.").orEmpty() }
        .getOrDefault("")
        .ifBlank { url }

private fun openInAppAuthPortal(context: Context, url: String, toolbarColorArgb: Int) {
    val uri = Uri.parse(url)
    val customTabIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        putExtras(Bundle().apply {
            putBinder("android.support.customtabs.extra.SESSION", null)
        })
        putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", toolbarColorArgb)
        putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
        putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(customTabIntent) }
        .onFailure {
            runCatching { context.startActivity(fallbackIntent) }
                .onFailure {
                    Toast.makeText(context, "Could not open login portal: ${pluginHostLabel(url)}", Toast.LENGTH_SHORT).show()
                }
        }
}

@Composable
fun ChatGptPluginsDialog(
    enabledIds: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
    onSetEnabled: ((Set<String>) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { ChatGptCustomizeStore(context) }
    val defaultSavedEmail = remember(store) { store.loadConnectorValue("email") }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) } // null = All, "__installed__" = Installed
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var pluginAccounts by remember { mutableStateOf(store.loadPluginAccounts()) }
    var connectingIds by remember { mutableStateOf(setOf<String>()) }
    var showGoogleSheet by remember { mutableStateOf(false) }
    var pendingConnectPlugins by remember { mutableStateOf<List<ChatPluginSpec>>(emptyList()) }
    var pendingConnectUrl by remember { mutableStateOf("") }
    var managingPlugin by remember { mutableStateOf<ChatPluginSpec?>(null) }

    val applyEnabledSet: (Set<String>) -> Unit = { next ->
        if (onSetEnabled != null) {
            onSetEnabled(next)
        } else {
            val toEnable = next - enabledIds
            val toDisable = enabledIds - next
            toEnable.forEach(onToggle)
            toDisable.forEach(onToggle)
        }
    }

    val saveConnectedPlugins: (List<ChatPluginSpec>, String) -> Unit = { plugins, emailInput ->
        val cleanEmail = emailInput.trim()
        val idsToEnable = plugins.map { it.id }.toSet()
        applyEnabledSet(enabledIds + idsToEnable)
        if (cleanEmail.isNotEmpty()) {
            val updatedAccounts = pluginAccounts.toMutableMap()
            idsToEnable.forEach { id -> updatedAccounts[id] = cleanEmail }
            pluginAccounts = updatedAccounts
            store.savePluginAccounts(updatedAccounts)
        }
        val label = if (plugins.size == 1) plugins.first().name else "${plugins.size} plugins"
        Toast.makeText(context, "$label connected", Toast.LENGTH_SHORT).show()
    }

    val disconnectPlugin: (ChatPluginSpec) -> Unit = { plugin ->
        applyEnabledSet(enabledIds - plugin.id)
        if (plugin.id in pluginAccounts) {
            val updatedAccounts = pluginAccounts - plugin.id
            pluginAccounts = updatedAccounts
            store.savePluginAccounts(updatedAccounts)
        }
        managingPlugin = null
        Toast.makeText(context, "${plugin.name} disconnected", Toast.LENGTH_SHORT).show()
    }

    val startExternalLogin: (List<ChatPluginSpec>, String) -> Unit = { plugins, url ->
        val ids = plugins.map { it.id }.toSet()
        if (ids.none { it in connectingIds }) {
            connectingIds = connectingIds + ids
            scope.launch {
                delay(450L)
                openInAppAuthPortal(context, url, colors.surface.toArgb())
                delay(150L)
                connectingIds = connectingIds - ids
                pendingConnectUrl = url
                pendingConnectPlugins = plugins
            }
        }
    }

    val handlePluginTap: (ChatPluginSpec) -> Unit = { plugin ->
        when {
            plugin.id in BUILT_IN_TOOL_PLUGIN_IDS -> onToggle(plugin.id)
            plugin.id in enabledIds -> managingPlugin = plugin
            plugin.id in GOOGLE_PLUGIN_IDS -> showGoogleSheet = true
            else -> startExternalLogin(listOf(plugin), pluginLoginUrl(plugin.id))
        }
    }

    val installedPlugins = remember(enabledIds) {
        BUILT_IN_CHAT_PLUGINS.filter { it.id in enabledIds }
    }

    val displayedSections = remember(searchQuery, selectedCategory, enabledIds) {
        val q = searchQuery.trim()
        when {
            selectedCategory == "__installed__" -> {
                val filtered = installedPlugins.filter { p ->
                    q.isEmpty() || p.name.contains(q, ignoreCase = true) ||
                        p.description.contains(q, ignoreCase = true) ||
                        p.category.contains(q, ignoreCase = true)
                }
                if (filtered.isEmpty()) emptyList() else listOf(ChatPluginSection("Installed", filtered))
            }
            selectedCategory != null -> {
                CHAT_PLUGIN_SECTIONS
                    .filter { it.title == selectedCategory }
                    .mapNotNull { sec ->
                        val filtered = sec.plugins.filter { p ->
                            q.isEmpty() || p.name.contains(q, ignoreCase = true) ||
                                p.description.contains(q, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) null else ChatPluginSection(sec.title, filtered)
                    }
            }
            q.isNotEmpty() -> {
                CHAT_PLUGIN_SECTIONS.mapNotNull { sec ->
                    val filtered = sec.plugins.filter { p ->
                        p.name.contains(q, ignoreCase = true) ||
                            p.description.contains(q, ignoreCase = true) ||
                            sec.title.contains(q, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) null else ChatPluginSection(sec.title, filtered)
                }
            }
            else -> CHAT_PLUGIN_SECTIONS
        }
    }

    val headerLabel = when (selectedCategory) {
        null -> "Plugins"
        "__installed__" -> "Installed"
        else -> selectedCategory.orEmpty()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top bar: circular Back button + centered "Plugins ▾" category switcher
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (selectedCategory != null) {
                                selectedCategory = null
                            } else {
                                onDismiss()
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(modifier = Modifier.align(Alignment.Center)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { categoryMenuOpen = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = headerLabel,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Filter category",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = categoryMenuOpen,
                        onDismissRequest = { categoryMenuOpen = false },
                        modifier = Modifier.heightIn(max = 380.dp),
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "All plugins (${BUILT_IN_CHAT_PLUGINS.size})",
                                    fontWeight = if (selectedCategory == null) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selectedCategory == null) colors.primary else colors.onSurface,
                                )
                            },
                            trailingIcon = if (selectedCategory == null) {
                                { Icon(Icons.Default.Check, null, tint = colors.primary, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                selectedCategory = null
                                categoryMenuOpen = false
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Installed (${installedPlugins.size})",
                                    fontWeight = if (selectedCategory == "__installed__") FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selectedCategory == "__installed__") colors.primary else colors.onSurface,
                                )
                            },
                            trailingIcon = if (selectedCategory == "__installed__") {
                                { Icon(Icons.Default.Check, null, tint = colors.primary, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                selectedCategory = "__installed__"
                                categoryMenuOpen = false
                            },
                        )
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                        CHAT_PLUGIN_SECTIONS.forEach { sec ->
                            val isSel = selectedCategory == sec.title
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${sec.title} (${sec.plugins.size})",
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSel) colors.primary else colors.onSurface,
                                    )
                                },
                                trailingIcon = if (isSel) {
                                    { Icon(Icons.Default.Check, null, tint = colors.primary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    selectedCategory = sec.title
                                    categoryMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }

            // Categorized scrollable plugin catalog
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Installed icon strip at top (matching screenshot 1000130465.jpg)
                if (selectedCategory == null && searchQuery.isBlank()) {
                    item(key = "installed-header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedCategory = "__installed__" }
                                .padding(top = 4.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Installed",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "(${installedPlugins.size})",
                                fontSize = 13.sp,
                                color = colors.onSurfaceVariant,
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    item(key = "installed-strip") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.52f),
                            border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable { selectedCategory = "__installed__" },
                        ) {
                            if (installedPlugins.isEmpty()) {
                                Text(
                                    text = "No plugins added yet — tap + below to add any plugin.",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    installedPlugins.forEach { plugin ->
                                        PluginMonogramBadge(
                                            plugin = plugin,
                                            sizeDp = 36,
                                            modifier = Modifier.clickable { handlePluginTap(plugin) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (displayedSections.isEmpty()) {
                    item(key = "plugins-empty") {
                        Text(
                            text = if (selectedCategory == "__installed__") {
                                "No installed plugins match your filter."
                            } else {
                                "No plugins found for \"$searchQuery\"."
                            },
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 28.dp),
                        )
                    }
                }

                displayedSections.forEach { section ->
                    item(key = "header-${section.title}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedCategory = if (selectedCategory == section.title) null else section.title
                                }
                                .padding(top = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = section.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    items(
                        items = section.plugins,
                        key = { plugin -> "${section.title}_${plugin.id}" },
                    ) { plugin ->
                        val enabled = plugin.id in enabledIds
                        val isConnecting = plugin.id in connectingIds
                        val linkedAccount = pluginAccounts[plugin.id].orEmpty()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                0.7.dp,
                                if (enabled) colors.primary.copy(alpha = 0.45f)
                                else colors.outlineVariant.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isConnecting) { handlePluginTap(plugin) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PluginMonogramBadge(plugin = plugin, sizeDp = 36)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = plugin.name,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = plugin.description,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (enabled && linkedAccount.isNotBlank()) {
                                        Text(
                                            text = "Connected · $linkedAccount",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (enabled && !isConnecting) colors.primary.copy(alpha = 0.16f) else Color.Transparent,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !isConnecting) { handlePluginTap(plugin) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isConnecting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.2.dp,
                                                color = colors.onSurfaceVariant,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (enabled) Icons.Default.Check else Icons.Default.Add,
                                                contentDescription = if (enabled) "Manage ${plugin.name}" else "Connect ${plugin.name}",
                                                tint = if (enabled) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "bottom-spacer") { Spacer(Modifier.height(10.dp)) }
            }

            // Bottom pill search bar (matching screenshot 1000130465–1000130475)
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(0.8.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.onSurface,
                            fontSize = 14.5.sp,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search plugins",
                                    fontSize = 14.5.sp,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            inner()
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Google multi-plugin connect bottom sheet (matching screenshot 1000130562.jpg)
    if (showGoogleSheet) {
        val googleSpecs = remember {
            GOOGLE_PLUGIN_IDS.mapNotNull { PLUGINS_BY_ID[it] }
        }
        GooglePluginsConnectSheet(
            plugins = googleSpecs,
            enabledIds = enabledIds,
            savedEmail = defaultSavedEmail,
            onConnect = { selectedPlugins ->
                showGoogleSheet = false
                if (selectedPlugins.isNotEmpty()) {
                    startExternalLogin(selectedPlugins, "https://accounts.google.com/")
                }
            },
            onDismiss = { showGoogleSheet = false },
        )
    }

    // Post-portal login confirmation dialog (lets user save connected email & mark ✓)
    if (pendingConnectPlugins.isNotEmpty()) {
        val pending = pendingConnectPlugins
        val portalUrl = pendingConnectUrl
        val prefillEmail = pending
            .mapNotNull { pluginAccounts[it.id]?.takeIf(String::isNotBlank) }
            .firstOrNull()
            ?: defaultSavedEmail
        PluginLoginConfirmDialog(
            plugins = pending,
            portalUrl = portalUrl,
            initialEmail = prefillEmail,
            onConfirm = { email ->
                saveConnectedPlugins(pending, email)
                pendingConnectPlugins = emptyList()
            },
            onRetryLogin = {
                openInAppAuthPortal(context, portalUrl, colors.surface.toArgb())
            },
            onDismiss = {
                pendingConnectPlugins = emptyList()
            },
        )
    }

    // Manage an already-connected external/Google plugin
    managingPlugin?.let { plugin ->
        val url = pluginLoginUrl(plugin.id)
        PluginManageDialog(
            plugin = plugin,
            connectedEmail = pluginAccounts[plugin.id].orEmpty().ifBlank { defaultSavedEmail },
            hasSavedPluginEmail = !pluginAccounts[plugin.id].isNullOrBlank(),
            portalHost = pluginHostLabel(url),
            onOpenPortal = {
                openInAppAuthPortal(context, url, colors.surface.toArgb())
            },
            onRelogin = {
                managingPlugin = null
                startExternalLogin(listOf(plugin), url)
            },
            onDisconnect = {
                disconnectPlugin(plugin)
            },
            onDismiss = { managingPlugin = null },
        )
    }
}

@Composable
internal fun GoogleGLogoTile(sizeDp: Int = 58) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(0.6.dp, Color.Black.copy(alpha = 0.08f)),
        modifier = Modifier.size(sizeDp.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.size((sizeDp * 0.62f).dp)) {
                val strokeWidth = size.minDimension * 0.19f
                val inset = strokeWidth / 2f + 1f
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                val strokeStyle = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

                // Red (top-left)
                drawArc(
                    color = Color(0xFFEA4335),
                    startAngle = 218f,
                    sweepAngle = 98f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle,
                )
                // Yellow (left)
                drawArc(
                    color = Color(0xFFFBBC05),
                    startAngle = 142f,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle,
                )
                // Green (bottom)
                drawArc(
                    color = Color(0xFF34A853),
                    startAngle = 52f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle,
                )
                // Blue (bottom-right)
                drawArc(
                    color = Color(0xFF4285F4),
                    startAngle = -6f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle,
                )
                // Blue horizontal crossbar
                val cy = size.height / 2f
                drawLine(
                    color = Color(0xFF4285F4),
                    start = Offset(size.width * 0.50f, cy),
                    end = Offset(size.width - 1f, cy),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Butt,
                )
            }
        }
    }
}

@Composable
private fun GooglePluginsConnectSheet(
    plugins: List<ChatPluginSpec>,
    enabledIds: Set<String>,
    savedEmail: String,
    onConnect: (List<ChatPluginSpec>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var selectedMap by remember(plugins, enabledIds) {
        mutableStateOf(plugins.associate { it.id to true })
    }
    val selectedList = plugins.filter { selectedMap[it.id] == true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = colors.surface,
                border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GoogleGLogoTile(sizeDp = 56)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Google plugins",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Connect to multiple Google plugins at once",
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (savedEmail.isNotBlank()) {
                            "Google Account · $savedEmail"
                        } else {
                            "Google Account · Official sign-in portal"
                        },
                        fontSize = 12.5.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))

                    plugins.forEach { plugin ->
                        val isChecked = selectedMap[plugin.id] == true
                        val alreadyConnected = plugin.id in enabledIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedMap = selectedMap + (plugin.id to !isChecked)
                                }
                                .padding(horizontal = 4.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PluginMonogramBadge(plugin = plugin, sizeDp = 36)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = plugin.name,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (alreadyConnected) {
                                    Text(
                                        text = "Already connected",
                                        fontSize = 11.5.sp,
                                        color = colors.primary,
                                    )
                                }
                            }
                            Switch(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedMap = selectedMap + (plugin.id to checked)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.surface,
                                    checkedTrackColor = colors.onSurface,
                                    uncheckedThumbColor = colors.surface,
                                    uncheckedTrackColor = colors.outlineVariant,
                                    uncheckedBorderColor = Color.Transparent,
                                ),
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { onConnect(selectedList) },
                        enabled = selectedList.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.onSurface,
                            contentColor = colors.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text(
                            text = "Connect to Google",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceVariant.copy(alpha = 0.8f),
                            contentColor = colors.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = "No thanks",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginLoginConfirmDialog(
    plugins: List<ChatPluginSpec>,
    portalUrl: String,
    initialEmail: String,
    onConfirm: (String) -> Unit,
    onRetryLogin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var emailInput by remember(initialEmail) { mutableStateOf(initialEmail) }
    val host = remember(portalUrl) { pluginHostLabel(portalUrl) }
    val titleText = if (plugins.size == 1) {
        "Finish connecting ${plugins.first().name}"
    } else {
        "Finish connecting Google plugins"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (plugins.size == 1) {
                    PluginMonogramBadge(plugin = plugins.first(), sizeDp = 34)
                } else {
                    GoogleGLogoTile(sizeDp = 38)
                }
                Text(
                    text = titleText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Official sign-in portal opened at $host. Complete login there, then tap Confirm to mark ${if (plugins.size == 1) plugins.first().name else "${plugins.size} plugins"} connected in MH Custom.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Account email / Gmail (optional)") },
                    placeholder = { Text("you@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = onRetryLogin,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Open login portal again ($host)", fontSize = 12.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(emailInput) },
                shape = CircleShape,
            ) {
                Text("Confirm connected")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun PluginManageDialog(
    plugin: ChatPluginSpec,
    connectedEmail: String,
    hasSavedPluginEmail: Boolean,
    portalHost: String,
    onOpenPortal: () -> Unit,
    onRelogin: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PluginMonogramBadge(plugin = plugin, sizeDp = 40)
                Column {
                    Text(
                        text = plugin.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = when {
                            hasSavedPluginEmail -> "Connected · $connectedEmail"
                            else -> "Connected in MH Custom"
                        },
                        fontSize = 12.sp,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = plugin.description,
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenPortal,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Language, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open $portalHost")
                }
                OutlinedButton(
                    onClick = onRelogin,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Person, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Switch account / Re-login")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDisconnect) {
                Text("Disconnect", color = colors.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private val pluginIconCache = LruCache<String, ImageBitmap>(110)

@Composable
private fun rememberPluginBrandBitmap(pluginId: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(pluginId) {
        pluginIconCache.get(pluginId) ?: runCatching {
            context.assets.open("plugin_icons/$pluginId.png").use { input ->
                BitmapFactory.decodeStream(input)?.asImageBitmap()
            }
        }.getOrNull()?.also { bmp ->
            pluginIconCache.put(pluginId, bmp)
        }
    }
}

@Composable
private fun PluginMonogramBadge(
    plugin: ChatPluginSpec,
    sizeDp: Int,
    modifier: Modifier = Modifier,
) {
    val brandBitmap = rememberPluginBrandBitmap(plugin.id)
    val cornerRadius = (sizeDp * 0.24f).dp
    if (brandBitmap != null) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = Color.White,
            border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
            modifier = modifier.size(sizeDp.dp),
        ) {
            Image(
                bitmap = brandBitmap,
                contentDescription = plugin.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }
    val builtInIcon = when (plugin.id) {
        "web_search" -> Icons.Outlined.Language
        "image_studio" -> Icons.Outlined.Image
        "voice_assistant" -> Icons.Outlined.Mic
        "code_runner" -> Icons.Outlined.Code
        "drive_sync" -> Icons.Outlined.Cloud
        "notes_bridge" -> Icons.Outlined.Description
        else -> Icons.Outlined.Extension
    }
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = plugin.accentColor,
        modifier = modifier.size(sizeDp.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = builtInIcon,
                contentDescription = plugin.name,
                tint = if (plugin.accentColor.luminance() > 0.55f) Color(0xFF111827) else Color.White,
                modifier = Modifier.size((sizeDp * 0.56f).dp),
            )
        }
    }
}

@Composable
private fun MemoryManagerDialog(
    memories: List<MemoryEntry>,
    onUpdate: (List<MemoryEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("e.g. Reply in Tamil by default", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    IconButton(
                        enabled = draft.isNotBlank(),
                        onClick = {
                            onUpdate(listOf(MemoryEntry(text = draft.trim())) + memories)
                            draft = ""
                        },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add memory")
                    }
                }
                if (memories.isEmpty()) {
                    Text(
                        "No memories yet. Add facts or preferences you want ChatGPT to remember.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(memories, key = { it.id }) { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(m.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { onUpdate(memories.filterNot { it.id == m.id }) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun PersonalityPickerDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Personality") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CHAT_PERSONALITY_OPTIONS.forEach { (name, desc) ->
                    val isSelected = name == selected
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(name) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun VaultPasswordsDialog(
    items: List<VaultPasswordEntry>,
    onUpdate: (List<VaultPasswordEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var siteDraft by remember { mutableStateOf("") }
    var userDraft by remember { mutableStateOf("") }
    var secretDraft by remember { mutableStateOf("") }
    var revealIds by remember { mutableStateOf(emptySet<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Passwords (${items.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = siteDraft,
                    onValueChange = { siteDraft = it },
                    label = { Text("Site / App") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = userDraft,
                    onValueChange = { userDraft = it },
                    label = { Text("Username / Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = secretDraft,
                        onValueChange = { secretDraft = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        enabled = siteDraft.isNotBlank() && secretDraft.isNotBlank(),
                        onClick = {
                            onUpdate(
                                listOf(
                                    VaultPasswordEntry(
                                        site = siteDraft.trim(),
                                        username = userDraft.trim(),
                                        secret = secretDraft,
                                    ),
                                ) + items,
                            )
                            siteDraft = ""
                            userDraft = ""
                            secretDraft = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) { Text("Add") }
                }
                if (items.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items, key = { it.id }) { p ->
                            val revealed = p.id in revealIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.site, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        if (p.username.isNotBlank()) {
                                            Text(p.username, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(if (revealed) p.secret else "••••••••", fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            revealIds = if (revealed) revealIds - p.id else revealIds + p.id
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            null,
                                            Modifier.size(16.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(p.secret))
                                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onUpdate(items.filterNot { it.id == p.id }) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun ChatGptScheduledDialog(
    store: ChatGptCustomizeStore,
    onRunPromptNow: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var tasks by remember { mutableStateOf(store.loadScheduledTasks()) }
    var selectedTab by remember { mutableStateOf("active") } // "active", "paused", "completed"

    // Task create/edit modal state
    val scope = rememberCoroutineScope()
    val voiceRecorder = remember(context) { ChatVoiceRecorder(context) }
    var isRecordingPrompt by remember { mutableStateOf(false) }
    var recordPromptSeconds by remember { mutableStateOf(0L) }
    var isTranscribingPrompt by remember { mutableStateOf(false) }
    var showTaskEditor by remember { mutableStateOf(false) }
    var editingTaskId by remember { mutableStateOf<String?>(null) }
    var emojiDraft by remember { mutableStateOf("⏰") }
    var titleDraft by remember { mutableStateOf("") }
    var promptDraft by remember { mutableStateOf("") }
    var timeDraft by remember { mutableStateOf("09:00 AM") }
    var repeatDraft by remember { mutableStateOf("Daily") }
    var languageDraft by remember { mutableStateOf("ta") } // "ta" = தமிழ், "en" = English

    DisposableEffect(voiceRecorder) {
        onDispose { voiceRecorder.cancel() }
    }
    LaunchedEffect(isRecordingPrompt) {
        if (isRecordingPrompt) {
            val startedAt = SystemClock.elapsedRealtime()
            recordPromptSeconds = 0L
            while (isRecordingPrompt) {
                delay(1_000L)
                recordPromptSeconds = (SystemClock.elapsedRealtime() - startedAt) / 1_000L
            }
        }
    }

    val startVoiceRecord: () -> Unit = {
        voiceRecorder.start().onSuccess {
            isRecordingPrompt = true
        }.onFailure {
            Toast.makeText(context, "Could not start voice recording", Toast.LENGTH_SHORT).show()
        }
    }

    val recordPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startVoiceRecord()
        else Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
    }

    val sttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (spoken.isNotEmpty()) {
            promptDraft = if (promptDraft.isBlank()) spoken else "$promptDraft $spoken"
        }
    }

    val launchSpeakToText: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (languageDraft == "ta") "ta-IN" else "en-IN")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (languageDraft == "ta") "தமிழில் அல்லது English-இல் பேசுங்கள்…" else "Speak your task prompt…",
            )
        }
        runCatching { sttLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, "Voice typing unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    val toggleVoiceRecord: () -> Unit = {
        if (isRecordingPrompt) {
            val recorded = voiceRecorder.stop()
            isRecordingPrompt = false
            if (recorded != null) {
                isTranscribingPrompt = true
                val langTag = if (languageDraft == "ta") "ta-IN" else "en-IN"
                scope.launch {
                    try {
                        val transcript = VoiceNoteTranscriber.transcribeAudioFile(context, recorded, langTag)
                        if (!transcript.isNullOrBlank()) {
                            promptDraft = if (promptDraft.isBlank()) transcript else "$promptDraft $transcript"
                        } else {
                            Toast.makeText(context, "Could not transcribe voice note — try Speak", Toast.LENGTH_SHORT).show()
                        }
                    } finally {
                        runCatching { recorded.delete() }
                        isTranscribingPrompt = false
                    }
                }
            } else {
                Toast.makeText(context, "Voice note too short", Toast.LENGTH_SHORT).show()
            }
        } else {
            val hasPerm = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) startVoiceRecord()
            else recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openNewTask(
        emoji: String = "⏰",
        title: String = "",
        prompt: String = "",
        time: String = "09:00 AM",
        repeat: String = "Daily",
        language: String = "ta",
    ) {
        voiceRecorder.cancel()
        isRecordingPrompt = false
        editingTaskId = null
        emojiDraft = emoji
        titleDraft = title
        promptDraft = prompt
        timeDraft = time
        repeatDraft = repeat
        languageDraft = language
        showTaskEditor = true
    }

    fun openEditTask(task: ScheduledTaskEntry) {
        voiceRecorder.cancel()
        isRecordingPrompt = false
        editingTaskId = task.id
        emojiDraft = task.emoji
        titleDraft = task.title
        promptDraft = task.prompt
        timeDraft = task.timeLabel
        repeatDraft = task.repeatLabel
        languageDraft = task.language
        showTaskEditor = true
    }

    fun updateTasks(next: List<ScheduledTaskEntry>) {
        tasks = next
        store.saveScheduledTasks(next)
    }

    val filteredTasks = remember(tasks, selectedTab) {
        tasks.filter { it.status.equals(selectedTab, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar: circular Back button + centered "Scheduled" title
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = "Scheduled",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Segmented filter tabs: Active | Paused | Completed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        "active" to "Active",
                        "paused" to "Paused",
                        "completed" to "Completed",
                    ).forEach { (key, label) ->
                        val isSel = selectedTab == key
                        val count = tasks.count { it.status.equals(key, ignoreCase = true) }
                        Surface(
                            shape = CircleShape,
                            color = if (isSel) colors.surfaceVariant else Color.Transparent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedTab = key },
                        ) {
                            Text(
                                text = if (count > 0 && !isSel) "$label ($count)" else label,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // User's tasks for the selected tab
                    if (filteredTasks.isNotEmpty()) {
                        items(filteredTasks, key = { it.id }) { task ->
                            var menuOpen by remember(task.id) { mutableStateOf(false) }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.58f),
                                border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { openEditTask(task) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Text(text = task.emoji, fontSize = 24.sp)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${task.timeLabel} · ${task.repeatLabel} · ${if (task.language == "ta") "தமிழ்" else "EN"}",
                                            fontSize = 13.sp,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { menuOpen = true }) {
                                            Icon(
                                                Icons.Default.MoreVert,
                                                contentDescription = "Task options",
                                                tint = colors.onSurfaceVariant,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false },
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp), tint = colors.primary) },
                                                text = { Text("Run now") },
                                                onClick = {
                                                    menuOpen = false
                                                    onDismiss()
                                                    onRunPromptNow(formatScheduledPromptForRun(task.prompt, task.language))
                                                },
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(17.dp)) },
                                                text = { Text("Edit") },
                                                onClick = {
                                                    menuOpen = false
                                                    openEditTask(task)
                                                },
                                            )
                                            if (task.status != "paused") {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Default.Pause, null, Modifier.size(17.dp)) },
                                                    text = { Text("Pause") },
                                                    onClick = {
                                                        menuOpen = false
                                                        updateTasks(tasks.map {
                                                            if (it.id == task.id) it.copy(status = "paused", enabled = false) else it
                                                        })
                                                    },
                                                )
                                            }
                                            if (task.status != "active") {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Default.PlayArrow, null, Modifier.size(17.dp)) },
                                                    text = { Text("Resume") },
                                                    onClick = {
                                                        menuOpen = false
                                                        updateTasks(tasks.map {
                                                            if (it.id == task.id) it.copy(status = "active", enabled = true) else it
                                                        })
                                                    },
                                                )
                                            }
                                            if (task.status != "completed") {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Default.Check, null, Modifier.size(17.dp)) },
                                                    text = { Text("Mark completed") },
                                                    onClick = {
                                                        menuOpen = false
                                                        updateTasks(tasks.map {
                                                            if (it.id == task.id) it.copy(status = "completed", enabled = false) else it
                                                        })
                                                    },
                                                )
                                            }
                                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(17.dp), tint = colors.error) },
                                                text = { Text("Delete", color = colors.error) },
                                                onClick = {
                                                    menuOpen = false
                                                    updateTasks(tasks.filterNot { it.id == task.id })
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (selectedTab != "active") {
                        item(key = "empty-$selectedTab") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.38f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (selectedTab == "paused") {
                                        "No paused tasks yet."
                                    } else {
                                        "No completed tasks yet."
                                    },
                                    fontSize = 14.sp,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }

                    // Recommended templates section (shown on Active tab, matching screenshots)
                    if (selectedTab == "active") {
                        item(key = "recommended-header") {
                            Text(
                                text = "Recommended",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp),
                            )
                        }
                        items(
                            items = RECOMMENDED_SCHEDULED_TEMPLATES,
                            key = { tpl -> "tpl-${tpl.title}" },
                        ) { tpl ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        openNewTask(
                                            emoji = tpl.emoji,
                                            title = tpl.title,
                                            prompt = tpl.prompt,
                                            time = tpl.defaultTime,
                                            repeat = tpl.defaultRepeat,
                                        )
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Text(text = tpl.emoji, fontSize = 20.sp)
                                    Text(
                                        text = tpl.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating blue pill "New task" button (bottom-right, matching screenshots)
            Surface(
                shape = CircleShape,
                color = Color(0xFF2563EB),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .clip(CircleShape)
                    .clickable { openNewTask() },
            ) {
                Text(
                    text = "New task",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                )
            }
        }
    }

    if (showTaskEditor) {
        AlertDialog(
            onDismissRequest = {
                voiceRecorder.cancel()
                isRecordingPrompt = false
                showTaskEditor = false
            },
            title = {
                Text(if (editingTaskId == null) "New task" else "Edit task")
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = emojiDraft,
                            onValueChange = { emojiDraft = it.take(2) },
                            label = { Text("Icon") },
                            singleLine = true,
                            modifier = Modifier.width(68.dp),
                            shape = RoundedCornerShape(12.dp),
                        )
                        OutlinedTextField(
                            value = titleDraft,
                            onValueChange = { titleDraft = it },
                            label = { Text("Task title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }

                    // Reply language toggle: தமிழ் | English
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Language",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariant,
                        )
                        listOf("ta" to "தமிழ்", "en" to "English").forEach { (code, label) ->
                            val isSel = languageDraft == code
                            Surface(
                                shape = CircleShape,
                                color = if (isSel) colors.primary else colors.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isSel) colors.primary else colors.outlineVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { languageDraft = code },
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) colors.onPrimary else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = promptDraft,
                        onValueChange = { promptDraft = it },
                        label = {
                            Text(if (languageDraft == "ta") "Prompt (தமிழ் / English)" else "Prompt to run")
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )

                    // Voice input row: Speak (live voice-to-text) + Voice Note (record & auto-type)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable(enabled = !isRecordingPrompt && !isTranscribingPrompt) {
                                    launchSpeakToText()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Speak prompt",
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (languageDraft == "ta") "Speak (தமிழ்)" else "Speak (EN)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isRecordingPrompt) Color(0xFFEF4444).copy(alpha = 0.16f) else colors.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                0.8.dp,
                                if (isRecordingPrompt) Color(0xFFEF4444) else colors.outlineVariant.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable(enabled = !isTranscribingPrompt) {
                                    toggleVoiceRecord()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            ) {
                                when {
                                    isTranscribingPrompt -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.primary,
                                        )
                                        Text(
                                            text = "Typing…",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    isRecordingPrompt -> {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = "Stop recording",
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Stop (${recordPromptSeconds}s)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFEF4444),
                                            maxLines = 1,
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.Mic,
                                            contentDescription = "Record voice note",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Voice note",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = timeDraft,
                            onValueChange = { timeDraft = it },
                            label = { Text("Time") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        )
                        OutlinedTextField(
                            value = repeatDraft,
                            onValueChange = { repeatDraft = it },
                            label = { Text("Repeat") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                    // Quick repeat chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Daily", "Weekly", "Monthly", "Weekdays", "Once").forEach { opt ->
                            val isSel = repeatDraft.equals(opt, ignoreCase = true)
                            Surface(
                                shape = CircleShape,
                                color = if (isSel) colors.primary.copy(alpha = 0.16f) else colors.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    0.7.dp,
                                    if (isSel) colors.primary else colors.outlineVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { repeatDraft = opt },
                            ) {
                                Text(
                                    text = opt,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSel) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (promptDraft.isNotBlank()) {
                        TextButton(
                            onClick = {
                                voiceRecorder.cancel()
                                isRecordingPrompt = false
                                val formatted = formatScheduledPromptForRun(promptDraft, languageDraft)
                                showTaskEditor = false
                                onDismiss()
                                onRunPromptNow(formatted)
                            },
                        ) { Text("Run now") }
                    }
                    Button(
                        enabled = (promptDraft.isNotBlank() || titleDraft.isNotBlank()) && !isRecordingPrompt && !isTranscribingPrompt,
                        onClick = {
                            val resolvedTitle = titleDraft.trim().ifBlank { promptDraft.trim().take(32) }
                            val resolvedPrompt = promptDraft.trim().ifBlank { resolvedTitle }
                            val resolvedTime = timeDraft.trim().ifBlank { "09:00 AM" }
                            val resolvedRepeat = repeatDraft.trim().ifBlank { "Daily" }
                            val resolvedEmoji = emojiDraft.trim().ifBlank { "⏰" }
                            val editId = editingTaskId
                            if (editId == null) {
                                val entry = ScheduledTaskEntry(
                                    title = resolvedTitle,
                                    prompt = resolvedPrompt,
                                    timeLabel = resolvedTime,
                                    repeatLabel = resolvedRepeat,
                                    enabled = true,
                                    status = "active",
                                    emoji = resolvedEmoji,
                                    language = languageDraft,
                                )
                                updateTasks(listOf(entry) + tasks)
                                selectedTab = "active"
                                Toast.makeText(context, "Task scheduled", Toast.LENGTH_SHORT).show()
                            } else {
                                updateTasks(tasks.map {
                                    if (it.id == editId) {
                                        it.copy(
                                            title = resolvedTitle,
                                            prompt = resolvedPrompt,
                                            timeLabel = resolvedTime,
                                            repeatLabel = resolvedRepeat,
                                            emoji = resolvedEmoji,
                                            language = languageDraft,
                                        )
                                    } else it
                                })
                                Toast.makeText(context, "Task updated", Toast.LENGTH_SHORT).show()
                            }
                            showTaskEditor = false
                        },
                    ) { Text(if (editingTaskId == null) "Save" else "Update") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    voiceRecorder.cancel()
                    isRecordingPrompt = false
                    showTaskEditor = false
                }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun ChatGptRemoteDialog(
    store: ChatGptCustomizeStore,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var enabled by remember { mutableStateOf(store.loadRemoteEnabled()) }
    var hostUrl by remember { mutableStateOf(store.loadRemoteHostUrl()) }
    val accountEmail = remember { store.loadConnectorValue("email") }
    var showDesktopConfig by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            // Top bar matching screenshot 1000130476.jpg: circular two-line back/menu button + centered "Remote"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(colors.onSurface),
                            )
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(colors.onSurface),
                            )
                        }
                    }
                }
                Text(
                    text = "Remote",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            // Hero section + two info rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 28.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Iconic laptop + wireless dots emblem matching 1000130476.jpg
                Canvas(
                    modifier = Modifier
                        .size(72.dp)
                        .padding(bottom = 8.dp),
                ) {
                    val strokeW = size.width * 0.068f
                    val tint = colors.onSurface
                    // Laptop screen lid
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.10f),
                        size = Size(size.width * 0.56f, size.height * 0.36f),
                        cornerRadius = CornerRadius(size.width * 0.08f, size.width * 0.08f),
                        style = Stroke(width = strokeW),
                    )
                    // Laptop base line
                    drawLine(
                        color = tint,
                        start = Offset(size.width * 0.16f, size.height * 0.54f),
                        end = Offset(size.width * 0.84f, size.height * 0.54f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                    // Center upper dot + lower arc of 5 dots
                    val dotR = size.width * 0.048f
                    drawCircle(color = tint, radius = dotR, center = Offset(size.width * 0.50f, size.height * 0.68f))
                    val arcXs = listOf(0.18f, 0.34f, 0.50f, 0.66f, 0.82f)
                    val arcYs = listOf(0.80f, 0.85f, 0.87f, 0.85f, 0.80f)
                    for (i in arcXs.indices) {
                        drawCircle(color = tint, radius = dotR, center = Offset(size.width * arcXs[i], size.height * arcYs[i]))
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Set up Remote",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Use the power of ChatGPT desktop while on the go.",
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

                Spacer(Modifier.height(42.dp))

                // Info row 1: Desktop control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DesktopWindows,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp).size(24.dp),
                    )
                    Text(
                        text = "Control ChatGPT on your desktop computer to build software and do more ambitious work.",
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(28.dp))

                // Info row 2: Sign in note (shows saved connector email if set; never hardcoded)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp).size(24.dp),
                    )
                    val signInText = if (accountEmail.isNotBlank()) {
                        "To get started, sign into the ChatGPT desktop app with your account ($accountEmail)."
                    } else {
                        "To get started, sign into the ChatGPT desktop app with your account."
                    }
                    Text(
                        text = signInText,
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Bottom 2 full-width pill buttons matching screenshot 1000130476.jpg
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .clickable { showDesktopConfig = true },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (enabled && hostUrl.isNotBlank()) "Manage desktop connection" else "I’m signed in on desktop",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.surface,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .clickable {
                            val downloadUrl = "https://openai.com/chatgpt/download/"
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${Uri.encode(accountEmail)}")
                                putExtra(Intent.EXTRA_SUBJECT, "ChatGPT Desktop App Download Link")
                                putExtra(Intent.EXTRA_TEXT, "Download the ChatGPT desktop app here:\n$downloadUrl")
                            }
                            runCatching { context.startActivity(mailIntent) }.onFailure {
                                clipboard.setText(AnnotatedString(downloadUrl))
                                Toast.makeText(context, "Download link copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Email me a download link",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (showDesktopConfig) {
        AlertDialog(
            onDismissRequest = { showDesktopConfig = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.DesktopWindows, null, tint = colors.primary)
                    Text("Desktop Remote Setup")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Remote Companion", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                if (enabled) "Enabled — ready to connect" else "Disabled",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = {
                                enabled = it
                                store.saveRemoteEnabled(it)
                            },
                        )
                    }
                    OutlinedTextField(
                        value = hostUrl,
                        onValueChange = { hostUrl = it },
                        label = { Text("Desktop / Tailscale / LAN URL") },
                        placeholder = { Text("http://100.x.y.z:8080") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    store.saveRemoteHostUrl(hostUrl)
                    store.saveRemoteEnabled(enabled)
                    Toast.makeText(context, "Remote settings saved", Toast.LENGTH_SHORT).show()
                    showDesktopConfig = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showDesktopConfig = false }) { Text("Close") }
            },
        )
    }
}
