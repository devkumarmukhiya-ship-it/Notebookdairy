package com.devkumar.notebookdiary

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiaryPage(
    val id: Long,
    var title: String,
    var body: String = "",
    var photos: MutableList<String> = mutableListOf(),
    var updatedAt: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NotebookDiaryApp(this) }
    }
}

private fun stamp(time: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(time))

private fun hashPin(pin: String): String =
    MessageDigest.getInstance("SHA-256").digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }

private fun copyUriToPrivateFile(context: Context, uri: Uri): File? {
    return try {
        val folder = File(context.filesDir, "diary_photos").apply { mkdirs() }
        val target = File(folder, "photo_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        }
        target
    } catch (_: Exception) { null }
}

private fun saveBitmap(context: Context, bitmap: Bitmap): File? {
    return try {
        val folder = File(context.filesDir, "diary_photos").apply { mkdirs() }
        val target = File(folder, "camera_${System.currentTimeMillis()}.jpg")
        FileOutputStream(target).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        target
    } catch (_: Exception) { null }
}

@Composable
private fun NotebookDiaryApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("notebook_diary", Context.MODE_PRIVATE) }
    val gson = remember { Gson() }
    val listType = remember { object : TypeToken<MutableList<DiaryPage>>() {}.type }
    fun loadPages(): MutableList<DiaryPage> = try {
        gson.fromJson<MutableList<DiaryPage>>(prefs.getString("pages", "[]"), listType) ?: mutableListOf()
    } catch (_: Exception) { mutableListOf() }

    var pages by remember { mutableStateOf(loadPages()) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var pinHash by remember { mutableStateOf(prefs.getString("pin_hash", null)) }
    var unlocked by remember { mutableStateOf(pinHash == null) }
    var pinInput by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPages by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }
    var ocrScript by remember { mutableStateOf("नेपाली") }
    var notice by remember { mutableStateOf("") }

    fun persist() {
        pages.forEach { it.updatedAt = System.currentTimeMillis() }
        prefs.edit().putString("pages", gson.toJson(pages)).apply()
    }
    val current = pages.firstOrNull { it.id == selectedId }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && current != null) {
            val file = copyUriToPrivateFile(context, uri)
            if (file != null) {
                current.photos.add(file.absolutePath)
                persist()
                pages = pages.toMutableList()
                notice = "फोटो यो पानामा सुरक्षित भयो।"
            } else notice = "फोटो सुरक्षित गर्न सकिएन।"
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null && current != null) {
            val file = saveBitmap(context, bitmap)
            if (file != null) {
                current.photos.add(file.absolutePath)
                persist()
                pages = pages.toMutableList()
                notice = "क्यामेराको फोटो यो पानामा सुरक्षित भयो।"
            } else notice = "फोटो सुरक्षित गर्न सकिएन।"
        }
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF7F0E2)) {
            if (!unlocked) {
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔒 Notebook Diary", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(pinInput, { pinInput = it.take(8) }, label = { Text("PIN हाल्नुहोस्") })
                    Button(onClick = {
                        if (pinHash != null && hashPin(pinInput) == pinHash) { unlocked = true; pinInput = "" }
                        else notice = "PIN मिलेन।"
                    }) { Text("Unlock") }
                    Text(notice, color = Color.Red)
                }
            } else if (current == null) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Text("MY NOTEBOOK", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5B4636))
                    Text("मेरो व्यक्तिगत डायरी", color = Color(0xFF806B59))
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val p = DiaryPage(System.currentTimeMillis(), "नयाँ पाना ${pages.size + 1}")
                            pages.add(0, p); persist(); pages = pages.toMutableList(); selectedId = p.id
                        }) { Text("+ नयाँ पाना") }
                        OutlinedButton(onClick = { showPages = true }) { Text("पानाहरू") }
                        OutlinedButton(onClick = { showPinSetup = true }) { Text("PIN") }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (pages.isEmpty()) {
                        Text("तपाईंको डायरी खाली छ। + नयाँ पाना थिचेर सुरु गर्नुहोस्।")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pages, key = { it.id }) { page ->
                                Card(Modifier.fillMaxWidth().clickable { selectedId = page.id }, colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(page.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        Text(stamp(page.updatedAt), fontSize = 12.sp, color = Color.Gray)
                                        Text(page.body.take(90), maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("‹", fontSize = 30.sp, modifier = Modifier.clickable { persist(); selectedId = null })
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(current.title, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text(stamp(current.updatedAt), fontSize = 11.sp, color = Color.Gray)
                        }
                        Text("⋮", fontSize = 25.sp, modifier = Modifier.clickable { renameText = current.title; showRename = true })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { camera.launch(null) }) { Text("📷") }
                        OutlinedButton(onClick = { gallery.launch("image/*") }) { Text("🖼️") }
                        OutlinedButton(onClick = { showPages = true }) { Text("पाना") }
                        OutlinedButton(onClick = { showDelete = true }) { Text("मेट्नु") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("OCR भाषा:")
                        Spacer(Modifier.width(8.dp))
                        FilterChip(selected = ocrScript == "नेपाली", onClick = { ocrScript = "नेपाली" }, label = { Text("नेपाली") })
                        Spacer(Modifier.width(6.dp))
                        FilterChip(selected = ocrScript == "English", onClick = { ocrScript = "English" }, label = { Text("English") })
                    }
                    Text("फोटोबाट लेखाइ निकाल्न फोटोमुनिको OCR बटन थिच्नुहोस्।", fontSize = 12.sp, color = Color.Gray)
                    Spacer(Modifier.height(6.dp))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        current.photos.toList().forEach { path ->
                            val bitmap = remember(path) { BitmapFactory.decodeFile(path) }
                            if (bitmap != null) {
                                Image(bitmap.asImageBitmap(), contentDescription = "डायरी फोटो", modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp), alignment = Alignment.Center)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { runOcr(context, path, ocrScript) { text ->
                                        current.body = (current.body + if (current.body.isBlank()) "" else "\\n\\n" + text).trim()
                                        persist(); pages = pages.toMutableList()
                                        notice = if (text.isBlank()) "लेखाइ भेटिएन; फोटो स्पष्ट पारेर फेरि प्रयास गर्नुहोस्।" else "निकालिएको लेखाइ डायरीमा थपियो।"
                                    } }) { Text("OCR → Text") }
                                    TextButton(onClick = {
                                        current.photos.remove(path); File(path).delete(); persist(); pages = pages.toMutableList()
                                    }) { Text("फोटो हटाउनुहोस्") }
                                }
                            }
                        }
                        BasicTextField(
                            value = current.body,
                            onValueChange = { current.body = it; current.updatedAt = System.currentTimeMillis(); persist(); pages = pages.toMutableList() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp).background(Color.White, RoundedCornerShape(10.dp)).padding(14.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, color = Color(0xFF33291F), fontFamily = FontFamily.Cursive, lineHeight = 27.sp),
                            decorationBox = { inner ->
                                Box {
                                    if (current.body.isEmpty()) Text("यहाँ आफ्नो कुरा लेख्नुहोस्…", color = Color.Gray, fontSize = 17.sp)
                                    inner()
                                }
                            }
                        )
                    }
                    Text(notice, color = Color(0xFF47734B), fontSize = 12.sp)
                }
            }
        }
    }

    if (showPages) {
        AlertDialog(onDismissRequest = { showPages = false }, title = { Text("डायरीका पानाहरू") },
            text = { LazyColumn { items(pages, key = { it.id }) { p ->
                TextButton(onClick = { selectedId = p.id; showPages = false }) { Text(p.title) }
            } } },
            confirmButton = { TextButton(onClick = { showPages = false }) { Text("बन्द") } })
    }
    if (showRename && current != null) {
        AlertDialog(onDismissRequest = { showRename = false }, title = { Text("पानाको नाम") },
            text = { OutlinedTextField(renameText, { renameText = it }, label = { Text("नाम") }) },
            confirmButton = { TextButton(onClick = { current.title = renameText.ifBlank { current.title }; persist(); pages = pages.toMutableList(); showRename = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("रद्द") } })
    }
    if (showDelete && current != null) {
        AlertDialog(onDismissRequest = { showDelete = false }, title = { Text("पाना मेटाउने?") },
            text = { Text("यो पाना र यसका फोटोहरू मेटिनेछन्।") },
            confirmButton = { TextButton(onClick = {
                current.photos.forEach { File(it).delete() }
                pages.removeAll { it.id == current.id }; persist(); pages = pages.toMutableList()
                selectedId = null; showDelete = false
            }) { Text("मेटाउनुहोस्") } },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("रद्द") } })
    }
    if (showPinSetup) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { showPinSetup = false }, title = { Text("PIN सेट गर्नुहोस्") },
            text = { OutlinedTextField(newPin, { newPin = it.filter(Char::isDigit).take(8) }, label = { Text("४–८ अंकको PIN") }) },
            confirmButton = { TextButton(onClick = {
                if (newPin.length in 4..8) {
                    pinHash = hashPin(newPin); prefs.edit().putString("pin_hash", pinHash).apply()
                    notice = "PIN सेट भयो। एप फेरि खोल्दा PIN मागिनेछ।"
                    showPinSetup = false
                } else notice = "PIN ४ देखि ८ अंकको हुनुपर्छ।"
            }) { Text("Save PIN") } },
            dismissButton = { TextButton(onClick = { showPinSetup = false }) { Text("रद्द") } })
    }
}

private fun runOcr(context: Context, path: String, script: String, onDone: (String) -> Unit) {
    try {
        val image = InputImage.fromFilePath(context, Uri.fromFile(File(path)))
        val recognizer = if (script == "नेपाली") {
            TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
        } else {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }
        recognizer.process(image)
            .addOnSuccessListener { result -> onDone(result.text) }
            .addOnFailureListener { onDone("") }
            .addOnCompleteListener { recognizer.close() }
    } catch (_: Exception) { onDone("") }
}
