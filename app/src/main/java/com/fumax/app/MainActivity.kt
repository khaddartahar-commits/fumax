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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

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

    fun executeCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        val lower = cmd.lowercase()
        val wv = webViewRef ?: return

        when {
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
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { executeCommand("down") },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(4.dp)
            ) { Text("تحت") }

            Button(
                onClick = { executeCommand("up") },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(4.dp)
            ) { Text("فوق") }

            Button(
                onClick = { executeCommand("home") },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(4.dp)
            ) { Text("الرئيسية") }

            Button(
                onClick = { executeCommand("msg") },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(4.dp)
            ) { Text("رسائل") }
        }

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
                placeholder = { Text("أمر (مثال: بحث تقنية، نزل، رسائل)") },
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
