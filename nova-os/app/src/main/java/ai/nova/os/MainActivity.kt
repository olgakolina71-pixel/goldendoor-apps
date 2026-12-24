package ai.nova.os

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import java.util.concurrent.Executors

private data class SavedApp(val name: String, val html: String)
private data class NovaUpdate(val version: String, val downloadUrl: String, val notes: String)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("nova", MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(12, 15, 24)
        window.navigationBarColor = android.graphics.Color.rgb(12, 15, 24)
        setContent {
            var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "") ?: "") }
            var apiKey by remember { mutableStateOf(prefs.getString("key", "") ?: "") }
            var model by remember { mutableStateOf(prefs.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini") }
            var prompt by remember { mutableStateOf("") }
            var busy by remember { mutableStateOf(false) }
            var error by remember { mutableStateOf("") }
            var preview by remember { mutableStateOf<String?>(null) }
            var previewName by remember { mutableStateOf("Новый проект") }
            var showSettings by remember { mutableStateOf(endpoint.isBlank()) }
            var saved by remember { mutableStateOf(loadApps()) }
            var update by remember { mutableStateOf<NovaUpdate?>(null) }
            var checkingUpdate by remember { mutableStateOf(false) }
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF9B8CFF), background = Color(0xFF0C0F18),
                surface = Color(0xFF171C2A), onSurface = Color(0xFFF4F3FA)
            )) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF0C0F18)) {
                    if (update != null) {
                        AlertDialog(
                            onDismissRequest = { update = null },
                            title = { Text("Доступно обновление NOVA OS") },
                            text = { Text("Новая версия: " + update!!.version + "\n\n" + update!!.notes.take(700) + "\n\nСкачать обновление? Android отдельно попросит подтвердить установку.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    val link = update!!.downloadUrl
                                    update = null
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                                }) { Text("Скачать и установить") }
                            },
                            dismissButton = { TextButton(onClick = { update = null }) { Text("Позже") } }
                        )
                    }
                    if (preview != null) {
                        Column(Modifier.fillMaxSize().padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(previewName, style = MaterialTheme.typography.titleLarge)
                                TextButton(onClick = { preview = null }) { Text("Закрыть") }
                            }
                            AndroidView(Modifier.weight(1f).fillMaxWidth(), factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = WebViewClient()
                                    webChromeClient = WebChromeClient()
                                    loadDataWithBaseURL("https://nova.local/", preview!!, "text/html", "UTF-8", null)
                                }
                            }, update = { it.loadDataWithBaseURL("https://nova.local/", preview!!, "text/html", "UTF-8", null) })
                            Button(onClick = {
                                val name = previewName.ifBlank { "Приложение ${saved.size + 1}" }
                                saved = saved + SavedApp(name, preview!!)
                                persistApps(saved)
                                preview = null
                            }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить приложение") }
                        }
                    } else if (showSettings) {
                        Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Настройка NOVA AI", style = MaterialTheme.typography.headlineMedium)
                            Text("Укажи адрес своего AI API. Поддерживается формат OpenAI Chat Completions.")
                            OutlinedTextField(endpoint, { endpoint = it }, label = { Text("API URL") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(model, { model = it }, label = { Text("Модель") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                prefs.edit().putString("endpoint", endpoint.trim()).putString("key", apiKey).putString("model", model).apply()
                                showSettings = false
                            }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить") }
                        }
                    } else {
                        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("NOVA OS", style = MaterialTheme.typography.headlineMedium)
                                    Text("AI BUILDER · ONLINE READY", color = Color(0xFF9B8CFF))
                                    Text("Версия " + (packageManager.getPackageInfo(packageName, 0).versionName ?: "?"), color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                }
                                Column {
                                    TextButton(enabled = !checkingUpdate, onClick = {
                                        checkingUpdate = true
                                        Executors.newSingleThreadExecutor().execute {
                                            try {
                                                val found = checkForUpdate()
                                                runOnUiThread {
                                                    update = found
                                                    checkingUpdate = false
                                                    if (found == null) error = "У тебя последняя версия NOVA OS."
                                                }
                                            } catch (e: Exception) {
                                                runOnUiThread { error = e.message ?: "Не удалось проверить обновления"; checkingUpdate = false }
                                            }
                                        }
                                    }) { Text(if (checkingUpdate) "Проверка..." else "Обновления") }
                                    TextButton(onClick = { showSettings = true }) { Text("Настройки") }
                                }
                            }
                            Text("Опиши, что нужно создать", style = MaterialTheme.typography.titleLarge)
                            OutlinedTextField(prompt, { prompt = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), placeholder = { Text("Например: создай рабочий стол с виджетами, браузером и настройками...") })
                            Button(enabled = !busy && prompt.isNotBlank(), onClick = {
                                busy = true; error = ""
                                val p = prompt
                                Executors.newSingleThreadExecutor().execute {
                                    try {
                                        val result = generate(endpoint, apiKey, model, p)
                                        runOnUiThread {
                                            previewName = p.take(36)
                                            preview = result
                                            busy = false
                                        }
                                    } catch (e: Exception) {
                                        runOnUiThread { error = e.message ?: "Ошибка сети"; busy = false }
                                    }
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Создаю..." else "✦ Создать приложение") }
                            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                            Text("Твои приложения", style = MaterialTheme.typography.titleMedium)
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(saved) { app ->
                                    Card(onClick = { previewName = app.name; preview = app.html }, shape = RoundedCornerShape(16.dp)) {
                                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(app.name)
                                            Text("Открыть", color = Color(0xFFB4A9FF))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun checkForUpdate(): NovaUpdate? {
        val url = URL("https://api.github.com/repos/olgakolina71-pixel/goldendoor-apps/releases/latest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "NOVA-OS-Android")
        }
        if (conn.responseCode != 200) error("GitHub вернул HTTP " + conn.responseCode)
        val release = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val tag = release.optString("tag_name").removePrefix("v")
        val current = packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
        fun parts(value: String) = value.split(".").map { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(tag)
        val b = parts(current)
        var comparison = 0
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) { comparison = x.compareTo(y); break }
        }
        if (comparison <= 0) return null
        val assets = release.optJSONArray("assets") ?: JSONArray()
        var apkUrl = ""
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url")
                break
            }
        }
        if (apkUrl.isBlank()) error("Релиз найден, но APK-файл ещё не опубликован.")
        return NovaUpdate(tag, apkUrl, release.optString("body", ""))
    }

    private fun generate(endpoint: String, key: String, model: String, prompt: String): String {
        require(endpoint.startsWith("https://")) { "Укажи HTTPS API URL в настройках." }
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 30000; readTimeout = 90000
            doOutput = true; setRequestProperty("Content-Type", "application/json")
            if (key.isNotBlank()) setRequestProperty("Authorization", "Bearer $key")
        }
        val system = "You are the creative system builder for NOVA OS. Generate any requested software interface: desktop, browser, settings, file manager, game, widget, or complete app. Return ONLY a complete self-contained HTML document with inline CSS and JavaScript. Make every visible button functional. Use localStorage for app preferences. Use fetch() for requested public internet APIs; explain API-key requirements instead of inventing keys. No external script tags or markdown fences. Build a polished responsive interface."
        val body = JSONObject().put("model", model).put("messages", JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", prompt))).put("temperature", 0.7)
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        if (conn.responseCode !in 200..299) error("API ${conn.responseCode}: ${response.take(500)}")
        val content = JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        return content.removePrefix("```html").removePrefix("```").removeSuffix("```").trim()
    }

    private fun loadApps(): List<SavedApp> = try {
        val file = File(filesDir, "nova-apps.json")
        val raw = if (file.exists()) file.readText() else (prefs.getString("apps", "[]") ?: "[]")
        val a = JSONArray(raw)
        (0 until a.length()).map { SavedApp(a.getJSONObject(it).getString("name"), a.getJSONObject(it).getString("html")) }
    } catch (_: Exception) { emptyList() }

    private fun persistApps(apps: List<SavedApp>) {
        val a = JSONArray()
        apps.forEach { a.put(JSONObject().put("name", it.name).put("html", it.html)) }
        val target = File(filesDir, "nova-apps.json")
        val temp = File(filesDir, "nova-apps.json.tmp")
        temp.writeText(a.toString())
        if (!temp.renameTo(target)) {
            target.writeText(temp.readText())
            temp.delete()
        }
        prefs.edit().putString("apps", a.toString()).apply()
    }
}
