package com.fumax.app

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONTokener

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                FumaxScreen()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FumaxScreen() {
    var commandText by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var resultTitle by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    fun showJsResult(title: String, jsCode: String) {
        val wv = webViewRef ?: return
        wv.evaluateJavascript(jsCode) { raw ->
            val decoded = try {
                if (raw.isNullOrBlank() || raw == "null") {
                    "لا توجد نتائج."
                } else {
                    JSONTokener(raw).nextValue().toString()
                }
            } catch (_: Exception) {
                raw ?: "خطأ في قراءة النتيجة."
            }
            resultTitle = title
            resultText = decoded.ifBlank { "لا توجد نتائج." }
        }
    }

    fun executeCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        val lower = cmd.lowercase()
        val wv = webViewRef ?: return

        when {
            lower == "روابط" || lower == "links" -> {
                showJsResult(
                    "الروابط المستخلصة",
                    "(function(){var a=Array.from(document.querySelectorAll('a[href]')).map(e=>e.href).filter(h=>h.startsWith('http'));return [...new Set(a)].slice(0,50).join('\\n');})()"
                )
            }
            lower == "صور" || lower == "images" -> {
                showJsResult(
                    "روابط الصور",
                    "(function(){var i=Array.from(document.querySelectorAll('img[src]')).map(e=>e.src).filter(s=>s.startsWith('http'));return [...new Set(i)].slice(0,40).join('\\n');})()"
                )
            }
            lower == "نصوص" || lower == "text" -> {
                showJsResult(
                    "نصوص الصفحة",
                    "(function(){return document.body.innerText.slice(0, 4000);})()"
                )
            }
            lower == "ارقام" || lower == "أرقام" || lower == "phones" -> {
                showJsResult(
                    "أرقام الهواتف في الصفحة",
                    "(function(){var t=document.body.innerText;var m=t.match(/(\\+?\\d[\\d\\s\\-]{7,14}\\d)/g)||[];return [...new Set(m)].join('\\n')||'لم يتم العثور على أرقام';})()"
                )
            }
            lower == "حساب" || lower == "info" -> {
                showJsResult(
                    "معلومات الصفحة الحالية",
                    "(function(){return 'العنوان: ' + document.title + '\\nالرابط: ' + window.location.href;})()"
                )
            }
            lower == "نزل" || lower == "تحت" || lower == "down" -> {
                wv.evaluateJavascript("window.scrollBy({top: 650, behavior: 'smooth'});", null)
            }
            lower == "فوق" || lower == "اصعد" || lower == "up" -> {
                wv.evaluateJavascript("window.scrollBy({top: -650, behavior: 'smooth'});", null)
            }
            lower == "الرئيسية" || lower == "home" -> {
                wv.loadUrl("https://m.facebook.com/")
            }
            lower == "رسائل" || lower == "msg" || lower == "messages" -> {
                wv.loadUrl("https://m.facebook.com/messages/")
            }
            lower == "اشعارات" || lower == "إشعارات" || lower == "notif" -> {
                wv.loadUrl("https://m.facebook.com/notifications.php")
            }
            lower == "تحديث" || lower == "refresh" || lower == "r" -> {
                wv.reload()
            }
            lower == "رجوع" || lower == "back" -> {
                if (wv.canGoBack()) wv.goBack()
            }
            lower.startsWith("بحث ") -> {
                val query = Uri.encode(cmd.removePrefix("بحث ").trim())
                wv.loadUrl("https://m.facebook.com/search/top/?q=$query")
            }
            lower.startsWith("search ") -> {
                val query = Uri.encode(cmd.removePrefix("search ").trim())
                wv.loadUrl("https://m.facebook.com/search/top/?q=$query")
            }
            cmd.isNotEmpty() -> {
                val query = Uri.encode(cmd)
                wv.loadUrl("https://m.facebook.com/search/top/?q=$query")
            }
        }
        commandText = ""
    }

    if (resultText != null) {
        AlertDialog(
            onDismissRequest = { resultText = null },
            title = { Text(resultTitle) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(resultText ?: "")
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(resultText ?: ""))
                    resultText = null
                }) {
                    Text("نسخ")
                }
            },
            dismissButton = {
                TextButton(onClick = { resultText = null }) {
                    Text("إغلاق")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {}
                    loadUrl("https://m.facebook.com/")
                    webViewRef = this
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("أمر (مثال: ارقام، روابط، نصوص، صور)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { executeCommand(commandText) })
            )
            Button(
                onClick = { executeCommand(commandText) },
                modifier = Modifier.alignByBaseline()
            ) {
                Text("تنفيذ")
            }
        }
    }
}
