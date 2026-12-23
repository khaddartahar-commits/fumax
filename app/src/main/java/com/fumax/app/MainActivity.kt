package com.fumax.app

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONTokener

private val FbBlue = Color(0xFF1877F2)
private val OkGreen = Color(0xFF16A34A)
private val WarnOrange = Color(0xFFF97316)
private val DangerRed = Color(0xFFEF4444)
private val DarkBg = Color(0xFF0D1117)
private val DarkBar = Color(0xFF161B22)

data class DevLine(val text: String, val color: Color)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FumaxOfficialShell() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FumaxOfficialShell() {
    var commandText by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("ناجح | جاهز - فيسبوك") }
    var statusColor by remember { mutableStateOf(OkGreen) }
    var consoleTitle by remember { mutableStateOf("") }
    var consoleLines by remember { mutableStateOf<List<DevLine>?>(null) }
    val clipboard = LocalClipboardManager.current

    fun classifyLine(line: String): Color {
        val l = line.lowercase()
        return when {
            l.contains("ناجح") || l.contains("آمن") || l.contains("ok") || l.contains("https://") -> OkGreen
            l.contains("فاشل") || l.contains("خطر") || l.contains("خطأ") || l.contains("fail") || l.contains("http://") -> DangerRed
            l.contains("تحذير") || l.contains("تنبيه") || l.contains("تحميل") || l.contains("warn") -> WarnOrange
            l.startsWith("[") || l.startsWith("===") -> FbBlue
            else -> Color.White
        }
    }

    fun runJsConsole(title: String, js: String) {
        val wv = webViewRef ?: return
        wv.evaluateJavascript(js) { raw ->
            val decoded = try {
                if (raw.isNullOrBlank() || raw == "null") "[فاشل] لا توجد بيانات"
                else JSONTokener(raw).nextValue().toString()
            } catch (_: Exception) {
                "[خطأ] تعذر فك نتيجة JS"
            }
            val lines = decoded.split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { DevLine(it, classifyLine(it)) }
            consoleTitle = title
            consoleLines = lines
        }
    }

    fun execCmd(rawCmd: String) {
        val cmd = rawCmd.trim()
        val lower = cmd.lowercase()
        val wv = webViewRef ?: return

        when {
            lower == "دخول" || lower == "الرئيسية" || lower == "فيسبوك" -> {
                statusText = "تحميل | فتح فيسبوك..."
                statusColor = WarnOrange
                wv.loadUrl("https://m.facebook.com/")
            }
            lower == "تحديث" -> {
                statusText = "تحميل | تحديث الصفحة..."
                statusColor = WarnOrange
                wv.reload()
            }
            lower == "رجوع" -> {
                if (wv.canGoBack()) wv.goBack()
            }
            lower == "فحص" -> {
                statusText = "فحص | تحليل الصفحة والأمان..."
                statusColor = FbBlue
                runJsConsole(
                    "وحدة الفحص البرمجي (فحص / آمن / خطر)",
                    """
                    (function(){
                      const https = location.protocol === 'https:';
                      const hasCookie = !!(document.cookie && document.cookie.length > 0);
                      const pwdInputs = document.querySelectorAll('input[type="password"]').length;
                      const scripts = document.scripts.length;
                      const iframes = document.querySelectorAll('iframe').length;
                      const forms = document.querySelectorAll('form').length;
                      const links = document.querySelectorAll('a[href]').length;
                      const textLen = (document.body.innerText || '').length;
                      return [
                        '=== حالة الأمان ===',
                        https ? '[آمن] بروتوكول HTTPS مفعل' : '[خطر] الاتصال غير مشفر HTTP',
                        hasCookie ? '[ناجح] جلسة الكوكيز نشطة' : '[فاشل] لا توجد كوكيز في المستند',
                        iframes > 2 ? '[تحذير] عدد الإطارات مرتفع: ' + iframes : '[آمن] عدد الإطارات: ' + iframes,
                        pwdInputs > 0 ? '[تنبيه] حقل كلمة مرور ظاهر في الصفحة' : '[آمن] لا توجد حقول كلمة مرور ظاهرة',
                        '=== فحص البنية البرمجية ===',
                        textLen > 30 ? '[ناجح] DOM محمّل (' + textLen + ' حرف)' : '[فاشل] DOM فارغ أو قيد التحميل',
                        '[معلومة] URL: ' + location.href,
                        '[معلومة] Title: ' + (document.title || 'بدون عنوان'),
                        '[معلومة] Scripts: ' + scripts + ' | Forms: ' + forms + ' | Links: ' + links
                      ].join('\n');
                    })()
                    """.trimIndent()
                )
            }
            lower == "جلب" -> {
                statusText = "جلب | استخراج البيانات..."
                statusColor = OkGreen
                runJsConsole(
                    "وحدة الجلب الكامل (جلب)",
                    """
                    (function(){
                      const txt = document.body.innerText || '';
                      const phones = [...new Set((txt.match(/(\+?\d[\d\s\-]{7,14}\d)/g) || []))].slice(0,25);
                      const mails = [...new Set((txt.match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi) || []))].slice(0,25);
                      const links = [...new Set(Array.from(document.querySelectorAll('a[href]')).map(e=>e.href).filter(h=>h.startsWith('http')))].slice(0,25);
                      const meta = Array.from(document.querySelectorAll('meta[name],meta[property]')).map(m=>(m.getAttribute('name')||m.getAttribute('property'))+': '+(m.getAttribute('content')||'')).slice(0,12);
                      return [
                        '=== Meta ===',
                        meta.join('\n') || '[فاشل] لا توجد وسوم Meta',
                        '=== أرقام ===',
                        phones.join('\n') || '[فاشل] لا يوجد أرقام',
                        '=== بريد ===',
                        mails.join('\n') || '[فاشل] لا يوجد بريد',
                        '=== روابط ===',
                        links.join('\n') || '[فاشل] لا يوجد روابط'
                      ].join('\n');
                    })()
                    """.trimIndent()
                )
            }
            lower.startsWith("تعديل ") -> {
                val val = cmd.removePrefix("تعديل ").trim().replace("\\", "\\\\").replace("'", "\\'")
                statusText = "تعديل | حقن JS في الصفحة..."
                statusColor = WarnOrange
                wv.evaluateJavascript(
                    """
                    (function(){
                      try {
                        document.title = '$val';
                        let bar = document.getElementById('fumax-dev-bar');
                        if (!bar) {
                          bar = document.createElement('div');
                          bar.id = 'fumax-dev-bar';
                          bar.style.cssText = 'position:sticky;top:0;z-index:999999;background:#1877F2;color:#fff;padding:6px 10px;font-size:12px;font-weight:bold;';
                          document.body.prepend(bar);
                        }
                        bar.textContent = '[ناجح] تعديل: $val';
                        return '[ناجح] تم التعديل في DOM';
                      } catch(e) {
                        return '[فاشل] ' + e.message;
                      }
                    })()
                    """.trimIndent()
                ) { res ->
                    val msg = try { JSONTokener(res ?: "").nextValue().toString() } catch (_: Exception) { res ?: "" }
                    statusText = msg
                    statusColor = if (msg.contains("ناجح")) OkGreen else DangerRed
                }
            }
            lower == "اوامر" || lower == "help" -> {
                consoleTitle = "أوامر البرمجة في fumax"
                consoleLines = listOf(
                    DevLine("دخول / الرئيسية / فيسبوك", FbBlue),
                    DevLine("فحص  -> [آمن] [خطر] [ناجح] [فاشل] [تحذير]", OkGreen),
                    DevLine("جلب  -> Meta, أرقام, بريد, روابط", OkGreen),
                    DevLine("تعديل [نص] -> حقن وتعديل DOM", WarnOrange),
                    DevLine("بحث [كلمة] / رابط [url] / تحديث / رجوع", FbBlue)
                )
            }
            lower.startsWith("رابط ") -> {
                val t = cmd.removePrefix("رابط ").trim()
                wv.loadUrl(if (t.startsWith("http")) t else "https://$t")
            }
            lower.startsWith("بحث ") -> {
                val q = Uri.encode(cmd.removePrefix("بحث ").trim())
                wv.loadUrl("https://m.facebook.com/search/top/?q=$q")
            }
            cmd.isNotEmpty() -> {
                val q = Uri.encode(cmd)
                wv.loadUrl("https://m.facebook.com/search/top/?q=$q")
            }
        }
        commandText = ""
    }

    if (consoleLines != null) {
        AlertDialog(
            onDismissRequest = { consoleLines = null },
            containerColor = DarkBar,
            title = { Text(consoleTitle, color = FbBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    consoleLines?.forEach { line ->
                        Text(line.text, color = line.color, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val plain = consoleLines?.joinToString("\n") { it.text } ?: ""
                        clipboard.setText(AnnotatedString(plain))
                        consoleLines = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OkGreen)
                ) { Text("نسخ", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { consoleLines = null }) {
                    Text("إغلاق", color = DangerRed)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg)) {
        // شريط علوي يشبه هوية فيسبوك مع حالة برمجية ملونة
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FbBlue)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("facebook", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(statusText, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
        }

        // شريط أوامر سريع مدمج
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkBar)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "فحص" to FbBlue,
                "جلب" to OkGreen,
                "تعديل fumax" to WarnOrange,
                "دخول" to FbBlue,
                "اوامر" to DangerRed
            ).forEach { (label, col) ->
                Button(
                    onClick = { execCmd(label) },
                    colors = ButtonDefaults.buttonColors(containerColor = col),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) { Text(label, color = Color.White, fontSize = 12.sp) }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = FbBlue,
                trackColor = DarkBar
            )
        }

        // واجهة التصفح الرئيسية
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { context ->
                WebView(context).apply {
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.setSupportMultipleWindows(true)
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean {
                            (resultMsg?.obj as? WebView.WebViewTransport)?.webView = view
                            resultMsg?.sendToTarget()
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            statusText = "تحميل | ${url ?: ""}"
                            statusColor = WarnOrange
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            statusText = "ناجح | متصل"
                            statusColor = OkGreen
                        }
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (request?.isForMainFrame == true) {
                                statusText = "فاشل | ${error?.description ?: "خطأ"}"
                                statusColor = DangerRed
                            }
                        }
                    }

                    loadUrl("https://m.facebook.com/")
                    webViewRef = this
                }
            }
        )

        // خانة الأوامر البرمجية في الأسفل
        Row(
            modifier = Modifier.fillMaxWidth().background(DarkBar).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("أمر (فحص، جلب، تعديل، اوامر)", color = WarnOrange) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FbBlue,
                    unfocusedBorderColor = OkGreen,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = DangerRed
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { execCmd(commandText) })
            )
            Button(
                onClick = { execCmd(commandText) },
                modifier = Modifier.alignByBaseline(),
                colors = ButtonDefaults.buttonColors(containerColor = FbBlue)
            ) { Text("تنفيذ", color = Color.White) }
        }
    }
}
