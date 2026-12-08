package com.morsefa.app

import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioTrack
import android.media.AudioRecord
import android.media.AudioFormat
import android.media.MediaRecorder
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.Locale

private val Teal = Color(0xFF28C2B2)
private val Coral = Color(0xFFFF686D)
private val Gold = Color(0xFFFFD166)
private val Navy = Color(0xFF0D191A)
private val Panel = Color(0xFF1A292B)
private val Muted = Color(0xFF9FB2B3)

private val latin = linkedMapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--", 'Z' to "--..",
    '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
    '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
    '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '!' to "-.-.--",
    '\'' to ".----.", '"' to ".-..-.", ':' to "---...", ';' to "-.-.-.",
    '/' to "-..-.", '-' to "-....-", '(' to "-.--.", ')' to "-.--.-",
    '&' to ".-...", '=' to "-...-", '+' to ".-.-.", '@' to ".--.-.",
    ' ' to "/"
)

// Persian extension alphabet: unique MorseFa-local codes, editable from Code Studio.
// These are explicitly an app-defined extension, not claimed as a universal standard.
// MorseFa Persian extension: a reversible app-defined namespace, not an international standard.
private val persian = linkedMapOf<Char, String>().apply {
    val alphabet = "ابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"
    alphabet.forEachIndexed { index, letter ->
        val suffix = index.toString(2).padStart(5, '0').map { if (it == '0') '.' else '-' }.joinToString("")
        put(letter, "..--" + suffix)
    }
}

private fun normalize(c: Char) = when (c) {
    'ي' -> 'ی'; 'ك' -> 'ک'; 'ۀ', 'ة' -> 'ه'; 'ؤ' -> 'و'; 'أ', 'إ', 'آ' -> 'ا'
    else -> c
}
private fun encode(input: String): String = input.map { raw ->
    val c = normalize(raw)
    (persian[c] ?: latin[c.uppercaseChar()] ?: if (c.isWhitespace()) "/" else "�")
}.joinToString(" ")

private fun decode(input: String): String {
    val reverse = (latin + persian).entries.associate { it.value to it.key }
    return input.trim().split(Regex("\\s+")).joinToString("") { token ->
        if (token == "/") " " else reverse[token]?.toString() ?: "�"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MorseFaApp() }
    }
}

@Composable
private fun MorseFaApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("morsefa", Context.MODE_PRIVATE) }
    var english by remember { mutableStateOf(prefs.getBoolean("english", false)) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
    var tab by remember { mutableStateOf("home") }
    var message by remember { mutableStateOf("سلام MorseFa") }
    var morse by remember { mutableStateOf(encode(message)) }
    var customLetter by remember { mutableStateOf("") }
    var customCode by remember { mutableStateOf("") }
    var customMap by remember { mutableStateOf(prefs.getString("custom", "") ?: "") }
    var speed by remember { mutableFloatStateOf(prefs.getFloat("speed", 15f)) }
    var tone by remember { mutableFloatStateOf(prefs.getFloat("tone", 600f)) }
    var audioOn by remember { mutableStateOf(true) }
    var hapticOn by remember { mutableStateOf(true) }
    var flashOn by remember { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            playMorse(context, morse, speed, tone, audioOn, hapticOn, flashOn)
        }
    }
    val bg = if (dark) Navy else Color(0xFFF2F7F6)
    val panel = if (dark) Panel else Color.White
    val fg = if (dark) Color(0xFFF3FAF9) else Color(0xFF142526)

    MaterialTheme(colorScheme = if (dark) darkColorScheme(
        primary = Teal, secondary = Gold, background = Navy, surface = Panel,
        onPrimary = Navy, onBackground = Color.White, onSurface = Color.White
    ) else lightColorScheme(primary = Teal, secondary = Gold, background = bg, surface = panel)) {
        CompositionLocalProvider(LocalLayoutDirection provides if (english) LayoutDirection.Ltr else LayoutDirection.Rtl) {
        Column(Modifier.fillMaxSize().background(bg)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●", color = Teal, fontSize = 22.sp)
                    Text(" — ", color = Coral, fontSize = 22.sp)
                    Text("MorseFa", color = fg, fontSize = 23.sp, fontWeight = FontWeight.Black)
                }
                Text(if (english) "FA" else "EN", color = Gold, modifier = Modifier
                    .background(panel, RoundedCornerShape(18.dp)).clickable {
                        english = !english; prefs.edit().putBoolean("english", english).apply()
                    }.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    "home" -> HomeScreen(english, panel, fg, { tab = it })
                    "translator" -> TranslatorScreen(
                        english, panel, fg, message, { message = it; morse = encode(it) },
                        morse, { morse = it }, { message = decode(it) },
                        audioOn, hapticOn, flashOn, speed, tone,
                        onTransmit = {
                            if (flashOn && androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                cameraPermission.launch(android.Manifest.permission.CAMERA)
                            } else playMorse(context, morse, speed, tone, audioOn, hapticOn, flashOn)
                        },
                        onDecode = { message = decode(morse) }
                    )
                    "alphabet" -> AlphabetScreen(english, panel, fg)
                    "learn" -> LearnScreen(english, panel, fg)
                    "studio" -> StudioScreen(english, panel, fg, customLetter, { customLetter = it },
                        customCode, { customCode = it }, customMap, { customMap = it; prefs.edit().putString("custom", it).apply() })
                    "cipher" -> CipherScreen(english, panel, fg, customMap)
                    "decoder" -> DecoderScreen(english, panel, fg)
                    "keyer" -> KeyerScreen(english, panel, fg, speed)
                    "settings" -> SettingsScreen(english, panel, fg, dark, { dark = it; prefs.edit().putBoolean("dark", it).apply() },
                        speed, { speed = it; prefs.edit().putFloat("speed", it).apply() },
                        tone, { tone = it; prefs.edit().putFloat("tone", it).apply() },
                        audioOn, { audioOn = it }, hapticOn, { hapticOn = it }, flashOn, { flashOn = it })
                }
            }
            NavigationBar(containerColor = if (dark) Color(0xFF172527) else Color(0xFFE5EFED)) {
                val items = listOf("home" to Icons.Default.Home, "learn" to Icons.Default.School,
                    "translator" to Icons.Default.Translate, "settings" to Icons.Default.Settings)
                items.forEach { (key, icon) ->
                    NavigationBarItem(selected = tab == key, onClick = { tab = key },
                        icon = { Icon(icon, null) },
                        label = { Text(when(key) {
                            "home" -> if (english) "Home" else "خانه"
                            "learn" -> if (english) "Learn" else "آموزش"
                            "translator" -> if (english) "Translate" else "مترجم"
                            else -> if (english) "Settings" else "تنظیمات"
                        }, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Teal, selectedTextColor = Teal,
                            unselectedIconColor = Muted, unselectedTextColor = Muted,
                            indicatorColor = if (dark) Panel else Color(0xFFD8EFEB)))
                }
            }
        }
        }
    }
}

@Composable
private fun HomeScreen(en: Boolean, panel: Color, fg: Color, go: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Teal), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(if (en) "YOUR MORSE WORKSPACE" else "کارگاه اختصاصی مورس", color = Navy, fontWeight = FontWeight.Bold)
                    Text(if (en) "Ready to transmit?" else "آماده ارسال پیام هستی؟", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text(if (en) "Translate • Learn • Create" else "ترجمه • یادگیری • خلاقیت", color = Navy)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { go("translator") }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy)) {
                        Text(if (en) "OPEN TRANSLATOR" else "ورود به مترجم")
                    }
                }
            }
        }
        item { Text(if (en) "EXPLORE" else "امکانات مرس‌فا", color = fg, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
        val cards = listOf(
            Triple("learn", if (en) "Tutorial & Practice" else "آموزش و تمرین", if (en) "Learn step by step" else "یادگیری مرحله‌ای"),
            Triple("translator", if (en) "Morse Translator" else "مترجم مورس", if (en) "Text ↔ Morse" else "تبدیل دوطرفه متن و مورس"),
            Triple("alphabet", if (en) "Alphabet" else "جدول الفبا", if (en) "Letters, numbers & symbols" else "حروف، اعداد و علائم"),
            Triple("studio", if (en) "Private Code Studio" else "آزمایشگاه رمز شخصی", if (en) "Create your own codebook" else "ساخت و نگهداری کد اختصاصی"),
            Triple("cipher", if (en) "Personal Cipher" else "رمزگذاری اختصاصی", if (en) "Encode and decode with your key" else "رمزگذاری و رمزگشایی با کلید شما"),
            Triple("decoder", if (en) "Audio Decoder" else "دریافت مورس با میکروفون", if (en) "Listen to Morse signals" else "تبدیل صدای مورس به متن"),
            Triple("keyer", if (en) "Morse Touch Key" else "کلید لمسی مورس", if (en) "Tap and hold to send dots and dashes" else "با لمس و نگه‌داشتن، نقطه و خط بسازید"),
            Triple("settings", if (en) "Settings" else "تنظیمات", if (en) "Language, theme & signal" else "زبان، پوسته و سیگنال")
        )
        items(cards) { c ->
            Card(Modifier.fillMaxWidth().clickable { go(c.first) }, colors = CardDefaults.cardColors(containerColor = panel),
                shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("●—", color = Teal, fontSize = 22.sp, modifier = Modifier.width(58.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.second, color = fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(c.third, color = Muted, fontSize = 13.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Teal)
                }
            }
        }
    }
}

@Composable
private fun TranslatorScreen(en: Boolean, panel: Color, fg: Color, message: String, onMessage: (String) -> Unit,
                             morse: String, onMorse: (String) -> Unit, decodeToText: () -> Unit,
                             audio: Boolean, haptic: Boolean, flash: Boolean, speed: Float, tone: Float,
                             onTransmit: () -> Unit, onDecode: () -> Unit) {
    var mode by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (en) "Translator & Telegraph" else "مترجم و تلگراف", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !mode, onClick = { mode = false }, label = { Text(if (en) "TRANSLATE" else "مترجم") })
            FilterChip(selected = mode, onClick = { mode = true }, label = { Text(if (en) "TELEGRAPH" else "تلگراف") })
        }
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(if (en) "YOUR MESSAGE" else "متن پیام", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                BasicTextField(value = message, onValueChange = { onMessage(it) },
                    modifier = Modifier.fillMaxWidth().height(100.dp), textStyle = MaterialTheme.typography.titleLarge.copy(color = fg),
                    decorationBox = { inner -> if (message.isEmpty()) Text(if (en) "Type a message..." else "پیام خود را بنویسید...", color = Muted); inner() })
            }
        }
        Button(onClick = { onMorse(encode(message)) }, modifier = Modifier.align(Alignment.CenterHorizontally),
            colors = ButtonDefaults.buttonColors(containerColor = Teal)) { Icon(Icons.Default.SwapVert, null); Text(if (en) " CONVERT" else " تبدیل") }
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(if (en) "MORSE CODE" else "کد مورس", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                BasicTextField(value = morse, onValueChange = onMorse,
                    modifier = Modifier.fillMaxWidth().height(100.dp), textStyle = MaterialTheme.typography.titleLarge.copy(color = Teal))
            }
        }
        OutlinedButton(onClick = onDecode, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Translate, null); Text(if (en) " Decode Morse to text" else " رمزگشایی مورس به متن")
        }
        Button(onClick = onTransmit, modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color.White)) {
            Icon(Icons.Default.Send, null); Text(if (en) "  TRANSMIT SIGNAL" else "  ارسال سیگنال", fontWeight = FontWeight.Bold)
        }
        Text(if (en) "Signal settings are available in Settings." else "تنظیمات سرعت و خروجی سیگنال در بخش تنظیمات قرار دارد.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun AlphabetScreen(en: Boolean, panel: Color, fg: Color) {
    val entries = (latin.entries.map { it.key.toString() to it.value } + persian.entries.map { it.key.toString() to it.value })
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text(if (en) "Morse alphabet" else "جدول الفبای مورس", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        item { Text(if (en) "Persian letters use the editable MorseFa extension set." else "برای حروف فارسی از مجموعه تکمیلی مرس‌فا استفاده شده که قابل ویرایش است.", color = Muted, fontSize = 12.sp) }
        items(entries) { (letter, code) ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(letter, color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(code.replace(".", "•").replace("-", "━"), color = Teal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LearnScreen(en: Boolean, panel: Color, fg: Color) {
    var selected by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf("") }
    var score by remember { mutableIntStateOf(0) }
    val questions = listOf("A" to ".-", "E" to ".", "S" to "...", "O" to "---", "T" to "-", "سلام" to encode("سلام"))
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(if (en) "Learning path" else "مسیر یادگیری", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { (selected.toFloat() / questions.size).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth(), color = Teal)
        Text(if (en) "Practice • Listen • Improve" else "تمرین کن • تشخیص بده • پیشرفت کن", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (en) "WHAT DOES THIS CODE MEAN?" else "این کد مورس چه حرفی است؟", color = Muted, fontSize = 12.sp)
                Text(questions[selected].second.replace(".", "•").replace("-", "━"), color = Teal, fontSize = 34.sp, fontWeight = FontWeight.Black)
                OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text(if (en) "Your answer" else "پاسخ شما") })
                Button(onClick = {
                    if (answer.trim().equals(questions[selected].first, true)) score++
                    selected = (selected + 1) % questions.size; answer = ""
                }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy)) {
                    Text(if (en) "CHECK & NEXT" else "بررسی و سؤال بعدی")
                }
                Text((if (en) "Score: " else "امتیاز: ") + score, color = fg)
            }
        }
        Text(if (en) "Beginner path" else "دوره مقدماتی", color = fg, fontWeight = FontWeight.Bold)
        listOf("نقطه و خط", "حروف پرکاربرد", "اعداد و علائم", "شنیدن و ارسال", "آزمون سرعت").forEachIndexed { i, title ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i+1}", color = Teal, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(14.dp)); Text(if (en) listOf("Dots and dashes","Common letters","Numbers & symbols","Listen and send","Speed test")[i] else title, color = fg)
            }
        }
    }
}

@Composable
private fun StudioScreen(en: Boolean, panel: Color, fg: Color, letter: String, setLetter: (String)->Unit,
                         code: String, setCode: (String)->Unit, saved: String, setSaved: (String)->Unit) {
    val context = LocalContext.current
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val imported = rawText.substringAfter("\n", rawText).split(";").mapNotNull { row ->
                    val key = row.substringBefore("=", "").trim(); val value = row.substringAfter("=", "").trim()
                    if (key.length == 1 && value.isNotEmpty() && value.all { it == '.' || it == '-' }) "$key=$value" else null
                }
                if (imported.isNotEmpty()) setSaved((saved.split(";").filter { it.isNotBlank() } + imported).distinct().joinToString(";"))
            } catch (_: Exception) { }
        }
    }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (en) "Private Code Studio" else "آزمایشگاه رمز شخصی", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(if (en) "Create a personal mapping. Stored on this device." else "برای هر نویسه کد دلخواه بسازید؛ اطلاعات روی همین دستگاه ذخیره می‌شود.", color = Muted)
        OutlinedTextField(value = letter, onValueChange = setLetter, label = { Text(if (en) "Character" else "حرف یا نشانه") }, singleLine = true)
        OutlinedTextField(value = code, onValueChange = setCode, label = { Text(if (en) "Morse pattern (dots and dashes)" else "الگوی مورس (نقطه و خط)") }, singleLine = true)
        val normalizedLetter = letter.trim()
        val duplicateCode = saved.split(";").any { row ->
            row.substringAfter("=", "") == code && row.substringBefore("=", "") != normalizedLetter
        }
        Button(onClick = {
            if (normalizedLetter.length == 1 && code.isNotBlank() && code.all { it == '.' || it == '-' } && !duplicateCode) {
                val row = "$normalizedLetter=$code"
                val rest = saved.split(";").filter { it.isNotBlank() && !it.startsWith("$normalizedLetter=") }
                setSaved((rest + row).joinToString(";")); setLetter(""); setCode("")
            }
        }, enabled = normalizedLetter.length == 1 && code.isNotBlank() && code.all { it == '.' || it == '-' } && !duplicateCode,
            colors = ButtonDefaults.buttonColors(containerColor = Teal)) { Icon(Icons.Default.Save, null); Text(if (en) " Save code" else " ذخیره کد") }
        if (duplicateCode) Text(if (en) "This code is already assigned to another character." else "این کد قبلاً برای نویسه دیگری استفاده شده است.", color = Coral, fontSize = 12.sp)
        Text(if (en) "Your codebook" else "دفترچه کدهای شما", color = fg, fontWeight = FontWeight.Bold)
        if (saved.isBlank()) Text(if (en) "No custom codes yet." else "هنوز کدی ذخیره نشده است.", color = Muted)
        saved.split(";").filter { it.contains("=") }.forEach { row ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.substringBefore("="), color = fg); Text(row.substringAfter("="), color = Teal)
                Text("×", color = Coral, modifier = Modifier.clickable {
                    setSaved(saved.split(";").filterNot { it == row }.joinToString(";"))
                })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val payload = "MorseFa codebook\n" + saved
                val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, payload)
                }
                context.startActivity(android.content.Intent.createChooser(share, if (en) "Export codebook" else "خروجی دفترچه رمز"))
            }, colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                Icon(Icons.Default.Share, null); Text(if (en) " Export" else " خروجی")
            }
            OutlinedButton(onClick = { importPicker.launch("text/*") }) {
                Icon(Icons.Default.FileOpen, null); Text(if (en) " Import" else " واردکردن")
            }
        }
        Text(if (en) "Codebook stays on this device unless you share an export." else "دفترچه روی دستگاه شما می‌ماند؛ فقط در صورت اشتراک‌گذاری، نسخه‌ای از آن ارسال می‌شود.", color = Muted, fontSize = 12.sp)
    }
}


private fun customEntries(raw: String): Map<Char, String> = raw.split(";").mapNotNull { row ->
    val key = row.substringBefore("=", "").trim()
    val value = row.substringAfter("=", "").trim()
    if (key.length == 1 && value.isNotEmpty() && value.all { it == '.' || it == '-' }) key[0] to value else null
}.toMap()

private fun cipherEncode(text: String, raw: String): String {
    val map = customEntries(raw)
    if (map.isEmpty()) return ""
    return text.map { c -> if (c.isWhitespace()) "/" else (map[normalize(c)] ?: map[c.uppercaseChar()] ?: "?") }.joinToString(" ")
}

private fun cipherDecode(code: String, raw: String): String {
    val reverse = customEntries(raw).entries.associate { it.value to it.key }
    if (reverse.isEmpty()) return ""
    return code.trim().split(Regex("\\s+")).joinToString("") { if (it == "/") " " else reverse[it]?.toString() ?: "�" }
}


@Composable
private fun KeyerScreen(en: Boolean, panel: Color, fg: Color, speed: Float) {
    var pattern by remember { mutableStateOf("") }
    var lastText by remember { mutableStateOf("") }
    val unit = (1200f / speed).toLong().coerceIn(35, 250)
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (en) "Morse Touch Key" else "کلید لمسی مورس", color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(if (en) "Tap briefly for a dot; hold for a dash." else "برای نقطه کوتاه لمس کنید و برای خط، انگشت را نگه دارید.", color = Muted, textAlign = TextAlign.Center)
        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(pattern.replace(".", "•").replace("-", "━").ifBlank { "· · ·" }, color = Teal, fontSize = 34.sp, fontWeight = FontWeight.Black)
                Text(if (en) "CURRENT LETTER" else "کد حرف فعلی", color = Muted, fontSize = 11.sp)
            }
        }
        Box(Modifier.size(230.dp).background(Color(0xFF273638), RoundedCornerShape(120.dp)).padding(18.dp)
            .background(Gold, RoundedCornerShape(120.dp)).pointerInput(speed) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = down.uptimeMillis
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        val held = up.uptimeMillis - start
                        pattern += if (held < unit * 2) "." else "-"
                    }
                }
            }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.TouchApp, null, tint = Navy, modifier = Modifier.size(44.dp))
                Text(if (en) "PRESS" else "لمس کنید", color = Navy, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text(if (en) "DOT / DASH" else "نقطه / خط", color = Navy, fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { if (pattern.isNotBlank()) { lastText += decode(pattern) ; pattern = "" } }) { Text(if (en) "Finish letter" else "ثبت حرف") }
            OutlinedButton(onClick = { pattern = ""; lastText = "" }) { Text(if (en) "Clear" else "پاک‌کردن") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = panel), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(if (en) "DECODED MESSAGE" else "پیام رمزگشایی‌شده", color = Muted, fontSize = 11.sp)
                Text(lastText.ifBlank { "—" }, color = fg, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun CipherScreen(en: Boolean, panel: Color, fg: Color, custom: String) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var decodeMode by remember { mutableStateOf(false) }
    val hasKey = customEntries(custom).isNotEmpty()
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (en) "Personal Cipher" else "رمزگذاری اختصاصی", color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(if (en) "Uses the mappings saved in your Code Studio. This is a substitution code, not modern cryptographic encryption." else "از نگاشت‌هایی استفاده می‌کند که در آزمایشگاه رمز ذخیره کرده‌اید. این روش یک رمز جایگزینی شخصی است و رمزنگاری امنِ استاندارد محسوب نمی‌شود.", color = Muted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !decodeMode, onClick = { decodeMode = false; output = "" }, label = { Text(if (en) "Encode" else "رمزگذاری") })
            FilterChip(selected = decodeMode, onClick = { decodeMode = true; output = "" }, label = { Text(if (en) "Decode" else "رمزگشایی") })
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth().height(130.dp), label = { Text(if (decodeMode) if (en) "Cipher text" else "کد رمز" else if (en) "Message" else "پیام") })
        Button(onClick = { output = if (decodeMode) cipherDecode(input, custom) else cipherEncode(input, custom) }, enabled = hasKey && input.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
            Text(if (decodeMode) if (en) "DECODE" else "رمزگشایی" else if (en) "ENCODE" else "رمزگذاری")
        }
        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(if (en) "RESULT" else "خروجی", color = Muted, fontSize = 12.sp)
                Text(output.ifBlank { if (en) "Your result will appear here." else "نتیجه اینجا نمایش داده می‌شود." }, color = Teal, fontSize = 18.sp)
            }
        }
        if (!hasKey) Text(if (en) "Add at least one mapping in Private Code Studio first." else "ابتدا در آزمایشگاه رمز شخصی، حداقل یک نگاشت تعریف کنید.", color = Coral)
    }
}

@Composable
private fun DecoderScreen(en: Boolean, panel: Color, fg: Color) {
    val context = LocalContext.current
    var listening by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(if (en) "Microphone is idle" else "میکروفون آماده است") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listening = true else status = if (en) "Microphone permission denied" else "اجازه میکروفون داده نشد"
    }
    LaunchedEffect(listening) {
        if (listening) {
            status = if (en) "Listening… send a steady Morse tone" else "در حال شنیدن… سیگنال مورس را پخش کنید"
            val sampleRate = 8000
            val minSize = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (minSize <= 0) { status = if (en) "Audio input unavailable" else "ورودی صوتی در دسترس نیست"; listening = false; return@LaunchedEffect }
            val recorder = try { AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minSize, 2048)) } catch (_: Exception) { null }
            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                status = if (en) "Could not open microphone" else "بازکردن میکروفون ناموفق بود"; listening = false; return@LaunchedEffect
            }
            val decoded = StringBuilder()
            val symbols = StringBuilder()
            val buffer = ShortArray(160)
            var toneMs = 0L; var silenceMs = 0L; var inTone = false
            val unit = 80L // initial timing reference; adjustable by real signal cadence in later calibration
            val reverse = (latin + persian).entries.associate { it.value to it.key }
            try {
                recorder.startRecording()
                while (listening) {
                    val count = withContext(Dispatchers.IO) { recorder.read(buffer, 0, buffer.size) }
                    if (count > 0) {
                        var sum = 0.0
                        for (i in 0 until count) { val v = buffer[i].toDouble(); sum += v * v }
                        val rms = kotlin.math.sqrt(sum / count)
                        val loud = rms > 850.0
                        if (loud) { toneMs += 20; silenceMs = 0; inTone = true }
                        else {
                            if (inTone) {
                                symbols.append(if (toneMs < unit * 2) '.' else '-')
                                toneMs = 0; inTone = false
                            }
                            silenceMs += 20
                            if (silenceMs in 220L..259L && symbols.isNotEmpty()) {
                                decoded.append(reverse[symbols.toString()] ?: '�'); symbols.clear()
                            } else if (silenceMs in 540L..599L && decoded.isNotEmpty() && decoded.last() != ' ') decoded.append(' ')
                        }
                        result = decoded.toString() + (if (symbols.isNotEmpty()) "  [${symbols}]" else "")
                    }
                    delay(1)
                }
            } catch (_: SecurityException) { status = if (en) "Microphone permission required" else "اجازه میکروفون لازم است" }
            finally { try { recorder.stop() } catch (_: Exception) {}; recorder.release() }
            if (symbols.isNotEmpty()) decoded.append(reverse[symbols.toString()] ?: '�')
            result = decoded.toString()
            status = if (en) "Listening stopped" else "شنود متوقف شد"
        }
    }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(if (en) "Live Audio Decoder" else "رمزگشای زنده صوتی", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(if (en) "Keep the phone near the Morse audio source. Best results need clean beeps and short background noise." else "گوشی را نزدیک منبع صدای مورس نگه دارید. برای نتیجه بهتر، بوق واضح و نویز محیط کم باشد.", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = panel)) { Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(status, color = if (listening) Teal else Muted, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(result.ifBlank { "—" }, color = fg, fontSize = 22.sp)
        } }
        Button(onClick = {
            if (listening) listening = false
            else if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) listening = true
            else permission.launch(android.Manifest.permission.RECORD_AUDIO)
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (listening) Coral else Teal)) {
            Icon(if (listening) Icons.Default.Stop else Icons.Default.Mic, null)
            Text(if (listening) if (en) " STOP LISTENING" else " توقف شنود" else if (en) " START LISTENING" else " شروع شنود")
        }
        Text(if (en) "Prototype decoder: timing and noise calibration vary by device; review the output before relying on it." else "رمزگشای آزمایشی: زمان‌بندی و آستانه تشخیص به میکروفون دستگاه وابسته است؛ متن خروجی را بررسی کنید.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SettingsScreen(en: Boolean, panel: Color, fg: Color, dark: Boolean, setDark: (Boolean)->Unit,
                           speed: Float, setSpeed: (Float)->Unit, tone: Float, setTone: (Float)->Unit,
                           audio: Boolean, setAudio: (Boolean)->Unit, haptic: Boolean, setHaptic: (Boolean)->Unit,
                           flash: Boolean, setFlash: (Boolean)->Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(if (en) "Settings" else "تنظیمات", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        item {
            SettingCard(panel, fg, if (en) "Appearance" else "ظاهر") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(if (en) "Dark theme" else "حالت تاریک", color = fg)
                    Switch(checked = dark, onCheckedChange = setDark)
                }
            }
        }
        item {
            SettingCard(panel, fg, if (en) "Timing" else "زمان‌بندی") {
                Text((if (en) "Speed: " else "سرعت: ") + speed.toInt() + " WPM", color = fg)
                Slider(value = speed, onValueChange = setSpeed, valueRange = 5f..35f)
                Text((if (en) "Tone: " else "فرکانس صدا: ") + tone.toInt() + " Hz", color = fg)
                Slider(value = tone, onValueChange = setTone, valueRange = 300f..1000f)
            }
        }
        item {
            SettingCard(panel, fg, if (en) "Signal output" else "خروجی سیگنال") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (en) "Audio" else "صدا", color = fg); Switch(audio, setAudio)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (en) "Vibration" else "لرزش", color = fg); Switch(haptic, setHaptic)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (en) "Camera flash" else "فلش دوربین", color = fg); Switch(flash, setFlash)
                }
            }
        }
        item { Text(if (en) "MorseFa • Version 1.1.0" else "مرس‌فا • نسخه ۱.۱.۰", color = Muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun SettingCard(panel: Color, fg: Color, title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Teal, fontWeight = FontWeight.Bold); content()
        }
    }
}

private suspend fun waitMs(ms: Long) { delay(ms.coerceAtLeast(30)) }

private fun playMorse(context: Context, code: String, wpm: Float, frequency: Float, audio: Boolean, haptic: Boolean, flash: Boolean) {
    val unit = (1200f / wpm).toLong().coerceIn(35, 250)
    val sampleRate = 22050
    val track = if (audio) try {
        AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(android.media.AudioFormat.Builder().setSampleRate(sampleRate).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(AudioTrack.getMinBufferSize(sampleRate, android.media.AudioFormat.CHANNEL_OUT_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096))
            .build().also { it.play() }
    } catch (_: Exception) { null } else null
    val camera = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val cameraId = try { camera.cameraIdList.firstOrNull() } catch (_: Exception) { null }
    val vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
    Thread {
        try {
            code.forEach { ch ->
                when (ch) {
                    '.', '-' -> {
                        val duration = if (ch == '.') unit else unit * 3
                        if (track != null) {
                            val count = (sampleRate * duration / 1000).toInt().coerceAtLeast(1)
                            val samples = ShortArray(count) { i ->
                                (kotlin.math.sin(2.0 * Math.PI * frequency * i / sampleRate) * 12000).toInt().toShort()
                            }
                            track.write(samples, 0, samples.size)
                        }
                        try {
                            if (haptic && vibrator.hasVibrator()) {
                                if (android.os.Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                                else vibrator.vibrate(duration)
                            }
                        } catch (_: Exception) {}
                        try { if (flash && cameraId != null) camera.setTorchMode(cameraId, true) } catch (_: Exception) {}
                        Thread.sleep(duration)
                        try { if (flash && cameraId != null) camera.setTorchMode(cameraId, false) } catch (_: Exception) {}
                        Thread.sleep(unit)
                    }
                    ' ' -> Thread.sleep(unit * 3)
                    '/' -> Thread.sleep(unit * 7)
                }
            }
        } catch (_: Exception) {
        } finally {
            try { track?.stop(); track?.release() } catch (_: Exception) {}
            try { if (flash && cameraId != null) camera.setTorchMode(cameraId, false) } catch (_: Exception) {}
        }
    }.start()
}
