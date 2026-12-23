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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
private const val FB_HOME = "https://www.facebook.com/"

data class FbLine(val text: String, val color: Color)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FumaxFacebookApp() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FumaxFacebookApp() {
    var cmdInput by remember { mutableStateOf("") }
    var showPanel by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val clipboard = LocalClipboardManager.current

    val lines = remember {
        mutableStateListOf(
            FbLine("=== fumax v8.0 (أوامر فيسبوك) ===", FbBlue),
            FbLine("[ناجح] سجّل دخولك ثم اكتب: فحص / جلب / اصدقاء", OkGreen)
        )
    }

    fun classify(s: String): Color {
        val l = s.lowercase()
        return when {
            l.contains("ناجح") || l.contains("آمن") -> OkGreen
            l.contains("فاشل") || l.contains("خطر") || l.contains("خطأ") -> DangerRed
            l.contains("تحذير") || l.contains("تحميل") || l.contains("تنبيه") -> WarnOrange
            l.startsWith("===") || l.startsWith("[معلومة]") -> FbBlue
            else -> Color.White
        }
    }

    fun push(text: String, forceColor: Color? = null) {
        text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach {
            lines.add(0, FbLine(it, forceColor ?: classify(it)))
        }
        if (lines.size > 200) {
            lines.removeRange(200, lines.size)
        }
    }

    fun decodeJs(raw: String?): String {
        return try {
            if (raw.isNullOrBlank() || raw == "null") "[فاشل] لا توجد معلومات ظاهرة في هذه الصفحة"
            else JSONTokener(raw).nextValue().toString()
        } catch (_: Exception) {
            raw ?: "[خطأ] تعذر قراءة الصفحة"
        }
    }

    fun runFbCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        val lower = cmd.lowercase()
        val wv = webViewRef ?: return

        when {
            lower == "حسابي" || lower == "ملفي" || lower == "profile" -> {
                push("[تحميل] فتح ملفك الشخصي...", WarnOrange)
                wv.loadUrl("https://www.facebook.com/me")
            }
            lower == "اصدقاء" || lower == "الأصدقاء" || lower == "friends" -> {
                push("[تحميل] فتح قائمة الأصدقاء...", WarnOrange)
                wv.loadUrl("https://www.facebook.com/me/friends")
            }
            lower == "حول" || lower == "about" -> {
                push("[تحميل] فتح قسم حول (المعلومات)...", WarnOrange)
                wv.loadUrl("https://www.facebook.com/me/about")
            }
            lower == "اعدادات" || lower == "الإعدادات" || lower == "settings" -> {
                push("[تحميل] فتح الإعدادات...", WarnOrange)
                wv.loadUrl("https://www.facebook.com/settings")
            }
            lower == "الرئيسية" || lower == "فيسبوك" -> {
                push("[تحميل] فتح الرئيسية...", WarnOrange)
                wv.loadUrl(FB_HOME)
            }
            lower == "فحص" -> {
                showPanel = true
                val js = "(function(){const u=location.href;const t=(document.title||'').replace(' | Facebook','').replace(' - Facebook','').trim();const body=(document.body&&document.body.innerText)||'';const phones=[...new Set((body.match(/(\\+?\\d[\\d\\s\\-]{7,14}\\d)/g)||[]))].slice(0,5);const mails=[...new Set((body.match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}/gi)||[]))].slice(0,5);const idMatch=u.match(/id=(\\d+)/)||body.match(/\"profile_id\":\"(\\d+)\"/);const friendsMatch=body.match(/(\\d[\\d,\\.]*)\\s*(أصدقاء|صديق|friends)/i);const followersMatch=body.match(/(\\d[\\d,\\.]*)\\s*(متابع|followers)/i);const out=['=== فحص الحساب / الصفحة ===',t?'[ناجح] الاسم: '+t:'[تحذير] الاسم غير ظاهر',idMatch?'[ناجح] المعرّف (ID): '+idMatch[1]:'[تحذير] المعرّف (ID): غير ظاهر في الرابط','[معلومة] الرابط: '+u,friendsMatch?'[ناجح] الأصدقاء: '+friendsMatch[0]:'[معلومة] عدد الأصدقاء: افتح تبويب حول/الأصدقاء',followersMatch?'[ناجح] المتابعون: '+followersMatch[0]:'[معلومة] المتابعون: غير ظاهر',phones.length?'[خطر] أرقام ظاهرة: '+phones.join(' , '):'[آمن] لا توجد أرقام ظاهرة للعامة',mails.length?'[خطر] بريد ظاهر: '+mails.join(' , '):'[آمن] لا يوجد بريد ظاهر للعامة'];return out.join('\\n');})()"
                wv.evaluateJavascript(js) { push(decodeJs(it)) }
            }
            lower == "جلب" -> {
                showPanel = true
                val js = "(function(){const anchors=Array.from(document.querySelectorAll('a[href]'));const seen=new Set();const friends=[];for(const a of anchors){const h=a.href||'';if(!h.includes('facebook.com/')) continue;if(h.match(/\\/(friends|groups|pages|watch|marketplace|gaming|events|settings|messages|notifications|login|help|privacy|policies|search|stories|reel)\\b/)) continue;const name=(a.innerText||'').replace(/\\s+/g,' ').trim();if(name.length<2 || name.length>45) continue;const clean=h.split('?')[0];if(seen.has(clean)) continue;seen.add(clean);friends.push(name+' -> '+clean);if(friends.length>=40) break;}const out=['=== جلب الأصدقاء / الحسابات الظاهرة ('+friends.length+') ==='];if(friends.length===0){out.push('[فاشل] افتح صفحة الأصدقاء (اكتب: اصدقاء) ثم اضغط جلب');}else{friends.forEach((f,i)=>out.push((i+1)+'. '+f));}return out.join('\\n');})()"
                wv.evaluateJavascript(js) { push(decodeJs(it)) }
            }
            lower == "نسخ" -> {
                val text = lines.reversed().joinToString("\n") { it.text }
                clipboard.setText(AnnotatedString(text))
                push("[ناجح] تم نسخ جميع السطور", OkGreen)
            }
            lower == "مسح" -> lines.clear()
            lower == "تحديث" -> wv.reload()
            lower == "رجوع" -> if (wv.canGoBack()) wv.goBack()
            lower.startsWith("بحث ") -> {
                val q = Uri.encode(cmd.removePrefix("بحث ").trim())
                wv.loadUrl("https://www.facebook.com/search/top/?q=$q")
            }
            cmd.isNotEmpty() -> {
                push("[تحذير] أوامر فيسبوك: فحص | جلب | حسابي | اصدقاء | حول | اعدادات | بحث [اسم] | نسخ | مسح", WarnOrange)
            }
        }
        cmdInput = ""
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(FbBlue).padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("facebook", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Button(
                onClick = { showPanel = !showPanel },
                colors = ButtonDefaults.buttonColors(containerColor = if (showPanel) OkGreen else DarkBar),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(if (showPanel) "إخفاء الأوامر" else "الأوامر", color = Color.White, fontSize = 12.sp)
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = OkGreen,
                trackColor = DarkBar
            )
        }

        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.setSupportMultipleWindows(true)
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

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
                            push("[تحميل] ${url ?: ""}", WarnOrange)
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            push("[ناجح] جاهز: ${url ?: ""}", OkGreen)
                        }
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (request?.isForMainFrame == true) {
                                push("[خطأ] ${error?.description ?: "تعذر الاتصال"}", DangerRed)
                            }
                        }
                    }

                    loadUrl(FB_HOME)
                    webViewRef = this
                }
            }
        )

        if (showPanel) {
            Row(
                modifier = Modifier.fillMaxWidth().background(DarkBar).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "فحص" to OkGreen,
                    "جلب" to FbBlue,
                    "اصدقاء" to FbBlue,
                    "حسابي" to WarnOrange,
                    "حول" to WarnOrange,
                    "نسخ" to OkGreen,
                    "مسح" to DangerRed
                ).forEach { (label, col) ->
                    Button(
                        onClick = { runFbCommand(label) },
                        colors = ButtonDefaults.buttonColors(containerColor = col),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) { Text(label, color = Color.White, fontSize = 12.sp) }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(150.dp).background(DarkBg).padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                items(lines) { line ->
                    Text(
                        text = line.text,
                        color = line.color,
                        fontSize = 12.sp,
                        fontWeight = if (line.text.startsWith("===")) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(DarkBar).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cmdInput,
                    onValueChange = { cmdInput = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("أمر فيسبوك (فحص، جلب، اصدقاء، حسابي)", color = WarnOrange) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FbBlue,
                        unfocusedBorderColor = OkGreen,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = DangerRed
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { runFbCommand(cmdInput) })
                )
                Button(
                    onClick = { runFbCommand(cmdInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = FbBlue)
                ) { Text("تنفيذ", color = Color.White) }
            }
        }
    }
}
