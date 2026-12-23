package com.fumax.app

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONTokener

private val ColorBlue = Color(0xFF1877F2)
private val ColorGreen = Color(0xFF16A34A)
private val ColorOrange = Color(0xFFF97316)
private val ColorRed = Color(0xFFEF4444)
private val ColorDarkBg = Color(0xFF0D1117)
private val ColorDarkSurface = Color(0xFF161B22)
private val ColorLightBg = Color(0xFFF4F6F9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FumaxScreen()
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FumaxScreen() {
    var commandText by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var isDarkMode by remember { mutableStateOf(true) }
    var textZoom by remember { mutableIntStateOf(100) }
    var statusMessage by remember { mutableStateOf("جاهز - اكتب (دخول) أو (اوامر)") }
    var statusColor by remember { mutableStateOf(ColorBlue) }
    var resultTitle by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    val bgColor = if (isDarkMode) ColorDarkBg else ColorLightBg
    val barColor = if (isDarkMode) ColorDarkSurface else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)

    fun applyWebViewDarkMode(wv: WebView, dark: Boolean) {
        val js = if (dark) {
            """
            (function(){
              try {
                document.documentElement.style.filter = 'invert(0.92) hue-rotate(180deg)';
                document.querySelectorAll('img, video').forEach(el => {
                  el.style.filter = 'invert(1) hue-rotate(180deg)';
                });
              } catch(e) {}
            })();
            """.trimIndent()
        } else {
            """
            (function(){
              try {
                document.documentElement.style.filter = 'none';
                document.querySelectorAll('img, video').forEach(el => {
                  el.style.filter = 'none';
                });
              } catch(e) {}
            })();
            """.trimIndent()
        }
        wv.evaluateJavascript(js, null)
    }

    fun showJsResult(title: String, jsCode: String, accent: Color) {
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
            statusColor = accent
            resultText = decoded.ifBlank { "لا توجد نتائج." }
        }
    }

    fun commandsGuide(): String = """
        [التنقل]
        - دخول / فيسبوك / الرئيسية
        - رسائل / اشعارات / تحديث / رجوع
        - نزل / فوق / رابط [url] / بحث [كلمة]

        [الفحص والجلب]
        - فحص : تقرير شامل للصفحة والحالة
        - جلب : استخلاص منظم للبيانات كلها
        - ارقام : استخراج أرقام الهواتف
        - ايميلات : استخراج البريد الإلكتروني
        - روابط : استخراج الروابط
        - صور : استخراج روابط الصور
        - نصوص : استخراج النصوص
        - حساب : معلومات الصفحة الحالية

        [التعديل والمظهر]
        - تعديل [نص] : إضافة شريط تعديل ملون أعلى الصفحة
        - تلوين : تمييز الروابط والأرقام بالألوان
        - ازالة_اعلانات : إخفاء العناصر الدعائية
        - تكبير / تصغير : تغيير حجم الخط
        - داكن / فاتح : تبديل الوضع
        - نسخ_الكل : نسخ كامل نصوص الصفحة
        - مسح_النتائج : تصفير نافذة النتائج
    """.trimIndent()

    fun executeCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        val lower = cmd.lowercase()
        val wv = webViewRef ?: return

        when {
            lower == "اوامر" || lower == "help" -> {
                statusColor = ColorBlue
                resultTitle = "دليل أوامر fumax"
                resultText = commandsGuide()
            }
            lower == "مسح_النتائج" -> {
                resultText = null
                statusMessage = "تم مسح النتائج"
                statusColor = ColorGreen
            }
            lower == "نسخ_الكل" -> {
                statusMessage = "جاري نسخ نصوص الصفحة..."
                statusColor = ColorGreen
                wv.evaluateJavascript("(function(){return document.body.innerText;})()") { raw ->
                    val decoded = try {
                        if (raw.isNullOrBlank() || raw == "null") "" else JSONTokener(raw).nextValue().toString()
                    } catch (_: Exception) { raw ?: "" }
                    clipboard.setText(AnnotatedString(decoded))
                    statusMessage = "تم نسخ كامل نصوص الصفحة"
                    statusColor = ColorGreen
                }
            }
            lower == "دخول" || lower == "login" || lower == "فيسبوك" -> {
                statusMessage = "فتح صفحة تسجيل الدخول..."
                statusColor = ColorBlue
                wv.loadUrl("https://m.facebook.com/login.php")
            }
            lower == "الرئيسية" || lower == "home" -> {
                statusMessage = "فتح الرئيسية..."
                statusColor = ColorBlue
                wv.loadUrl("https://m.facebook.com/")
            }
            lower == "رسائل" || lower == "msg" -> {
                statusMessage = "فتح الرسائل..."
                statusColor = ColorGreen
                wv.loadUrl("https://m.facebook.com/messages/")
            }
            lower == "اشعارات" || lower == "إشعارات" -> {
                statusMessage = "فتح الإشعارات..."
                statusColor = ColorOrange
                wv.loadUrl("https://m.facebook.com/notifications.php")
            }
            lower == "داكن" || lower == "dark" -> {
                isDarkMode = true
                applyWebViewDarkMode(wv, true)
                statusMessage = "الوضع الداكن مفعّل"
                statusColor = ColorGreen
            }
            lower == "فاتح" || lower == "light" -> {
                isDarkMode = false
                applyWebViewDarkMode(wv, false)
                statusMessage = "الوضع الفاتح مفعّل"
                statusColor = ColorOrange
            }
            lower == "تكبير" -> {
                textZoom = (textZoom + 15).coerceAtMost(180)
                wv.settings.textZoom = textZoom
                statusMessage = "تكبير الخط: $textZoom%"
                statusColor = ColorBlue
            }
            lower == "تصغير" -> {
                textZoom = (textZoom - 15).coerceAtLeast(70)
                wv.settings.textZoom = textZoom
                statusMessage = "تصغير الخط: $textZoom%"
                statusColor = ColorOrange
            }
            lower == "تلوين" -> {
                statusMessage = "تمييز العناصر بالألوان..."
                statusColor = ColorGreen
                wv.evaluateJavascript(
                    """
                    (function(){
                      document.querySelectorAll('a').forEach(e => e.style.outline = '2px solid #1877F2');
                      document.querySelectorAll('button, [role=button]').forEach(e => e.style.outline = '2px solid #16A34A');
                      document.querySelectorAll('img').forEach(e => e.style.outline = '2px solid #F97316');
                    })();
                    """.trimIndent(),
                    null
                )
            }
            lower == "ازالة_اعلانات" -> {
                statusMessage = "إخفاء العناصر الدعائية..."
                statusColor = ColorRed
                wv.evaluateJavascript(
                    """
                    (function(){
                      const kw = ['sponsored','ممول','إعلان','ad '];
                      document.querySelectorAll('article, div').forEach(el => {
                        const t = (el.innerText || '').toLowerCase();
                        if (t.length < 400 && kw.some(k => t.includes(k))) {
                          el.style.display = 'none';
                        }
                      });
                    })();
                    """.trimIndent(),
                    null
                )
            }
            lower.startsWith("تعديل ") -> {
                val note = cmd.removePrefix("تعديل ").trim().replace("'", "\\'")
                statusMessage = "تطبيق التعديل..."
                statusColor = ColorOrange
                wv.evaluateJavascript(
                    """
                    (function(){
                      document.title = '$note';
                      let b = document.getElementById('fumax-banner');
                      if (!b) {
                        b = document.createElement('div');
                        b.id = 'fumax-banner';
                        b.style.cssText = 'position:sticky;top:0;z-index:99999;background:#1877F2;color:#fff;padding:8px;font-weight:bold;text-align:center;';
                        document.body.prepend(b);
                      }
                      b.textContent = 'FUMAX: $note';
                    })();
                    """.trimIndent(),
                    null
                )
            }
            lower == "فحص" -> {
                statusMessage = "فحص شامل للصفحة..."
                statusColor = ColorBlue
                showJsResult(
                    "تقرير الفحص الشامل",
                    """
                    (function(){
                      const links = document.querySelectorAll('a[href]').length;
                      const imgs = document.querySelectorAll('img[src]').length;
                      const forms = document.querySelectorAll('form').length;
                      const btns = document.querySelectorAll('button,[role=button]').length;
                      const textLen = (document.body.innerText || '').length;
                      const hasCookie = document.cookie.length > 0;
                      return [
                        'العنوان: ' + document.title,
                        'الرابط: ' + location.href,
                        'اللغة: ' + (document.documentElement.lang || 'غير محددة'),
                        'كوكيز نشطة: ' + (hasCookie ? 'نعم' : 'لا'),
                        'الروابط: ' + links,
                        'الصور: ' + imgs,
                        'النماذج: ' + forms,
                        'الأزرار: ' + btns,
                        'طول النص: ' + textLen
                      ].join('\\n');
                    })()
                    """.trimIndent(),
                    ColorBlue
                )
            }
            lower == "جلب" -> {
                statusMessage = "جلب كل البيانات..."
                statusColor = ColorGreen
                showJsResult(
                    "جلب البيانات الكاملة",
                    """
                    (function(){
                      const bodyText = document.body.innerText || '';
                      const phones = [...new Set((bodyText.match(/(\+?\d[\d\s\-]{7,14}\d)/g) || []))].slice(0,25);
                      const emails = [...new Set((bodyText.match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi) || []))].slice(0,25);
                      const links = [...new Set(Array.from(document.querySelectorAll('a[href]')).map(e=>e.href).filter(h=>h.startsWith('http')))].slice(0,25);
                      const imgs = [...new Set(Array.from(document.querySelectorAll('img[src]')).map(e=>e.src).filter(s=>s.startsWith('http')))].slice(0,20);
                      return [
                        '=== معلومات ===',
                        document.title + ' | ' + location.href,
                        '=== أرقام ===',
                        phones.join('\\n') || 'لا يوجد',
                        '=== إيميلات ===',
                        emails.join('\\n') || 'لا يوجد',
                        '=== روابط ===',
                        links.join('\\n') || 'لا يوجد',
                        '=== صور ===',
                        imgs.join('\\n') || 'لا يوجد',
                        '=== مقتطف نصوص ===',
                        bodyText.slice(0, 1500)
                      ].join('\\n');
                    })()
                    """.trimIndent(),
                    ColorGreen
                )
            }
            lower == "ايميلات" || lower == "بريد" -> {
                showJsResult(
                    "البريد الإلكتروني",
                    "(function(){const t=document.body.innerText||'';const m=t.match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}/gi)||[];return [...new Set(m)].join('\\n')||'لم يتم العثور على بريد';})()",
                    ColorOrange
                )
            }
            lower == "روابط" || lower == "links" -> {
                showJsResult(
                    "الروابط المستخلصة",
                    "(function(){var a=Array.from(document.querySelectorAll('a[href]')).map(e=>e.href).filter(h=>h.startsWith('http'));return [...new Set(a)].slice(0,80).join('\\n');})()",
                    ColorBlue
                )
            }
            lower == "صور" || lower == "images" -> {
                showJsResult(
                    "روابط الصور",
                    "(function(){var i=Array.from(document.querySelectorAll('img[src]')).map(e=>e.src).filter(s=>s.startsWith('http'));return [...new Set(i)].slice(0,60).join('\\n');})()",
                    ColorOrange
                )
            }
            lower == "نصوص" || lower == "text" -> {
                showJsResult(
                    "نصوص الصفحة",
                    "(function(){return document.body.innerText.slice(0, 5000);})()",
                    ColorGreen
                )
            }
            lower == "ارقام" || lower == "أرقام" || lower == "phones" -> {
                showJsResult(
                    "أرقام الهواتف",
                    "(function(){var t=document.body.innerText;var m=t.match(/(\\+?\\d[\\d\\s\\-]{7,14}\\d)/g)||[];return [...new Set(m)].join('\\n')||'لم يتم العثور على أرقام';})()",
                    ColorRed
                )
            }
            lower == "حساب" || lower == "info" -> {
                showJsResult(
                    "معلومات الصفحة",
                    "(function(){return 'العنوان: ' + document.title + '\\nالرابط: ' + window.location.href;})()",
                    ColorBlue
                )
            }
            lower == "نزل" || lower == "تحت" || lower == "down" -> {
                wv.evaluateJavascript("window.scrollBy({top: 700, behavior: 'smooth'});", null)
            }
            lower == "فوق" || lower == "اصعد" || lower == "up" -> {
                wv.evaluateJavascript("window.scrollBy({top: -700, behavior: 'smooth'});", null)
            }
            lower == "تحديث" || lower == "refresh" -> {
                wv.reload()
            }
            lower == "رجوع" || lower == "back" -> {
                if (wv.canGoBack()) wv.goBack()
            }
            lower.startsWith("رابط ") -> {
                val target = cmd.removePrefix("رابط ").trim()
                val finalUrl = if (target.startsWith("http")) target else "https://$target"
                wv.loadUrl(finalUrl)
            }
            lower.startsWith("بحث ") -> {
                val query = Uri.encode(cmd.removePrefix("بحث ").trim())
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
            containerColor = barColor,
            title = { Text(resultTitle, color = statusColor) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(resultText ?: "", color = textColor)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(resultText ?: ""))
                        resultText = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ColorGreen)
                ) {
                    Text("نسخ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { resultText = null }) {
                    Text("إغلاق", color = ColorRed)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(ColorBlue, ColorGreen, ColorOrange, ColorRed)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(barColor)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = statusMessage,
                color = statusColor,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = { executeCommand("دخول") },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text("دخول", color = ColorBlue)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "فحص" to ColorBlue,
                "جلب" to ColorGreen,
                "تلوين" to ColorOrange,
                "ازالة_اعلانات" to ColorRed,
                "اوامر" to ColorBlue
            ).forEach { (label, col) ->
                Button(
                    onClick = { executeCommand(label) },
                    colors = ButtonDefaults.buttonColors(containerColor = col),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(label, color = Color.White)
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = ColorBlue,
                trackColor = ColorDarkSurface
            )
        }

        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.setSupportMultipleWindows(true)
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.textZoom = textZoom
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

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
                            val transport = resultMsg?.obj as? WebView.WebViewTransport
                            transport?.webView = view
                            resultMsg?.sendToTarget()
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            statusMessage = "تحميل: ${url ?: "فيسبوك"}"
                            statusColor = ColorOrange
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            statusMessage = "متصل: ${url ?: "فيسبوك"}"
                            statusColor = ColorGreen
                            if (view != null) {
                                applyWebViewDarkMode(view, isDarkMode)
                            }
                        }
                    }

                    loadUrl("https://m.facebook.com/login.php")
                    webViewRef = this
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(barColor)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("أمر (فحص، جلب، تعديل، ارقام، اوامر)", color = ColorOrange) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ColorBlue,
                    unfocusedBorderColor = ColorGreen,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    cursorColor = ColorRed
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { executeCommand(commandText) })
            )
            Button(
                onClick = { executeCommand(commandText) },
                modifier = Modifier.alignByBaseline(),
                colors = ButtonDefaults.buttonColors(containerColor = ColorBlue)
            ) {
                Text("تنفيذ", color = Color.White)
            }
        }
    }
}
