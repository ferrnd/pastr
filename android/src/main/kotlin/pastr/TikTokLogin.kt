package pastr

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

/** The user's own TikTok session, for videos TikTok only shows to logged in people. */
object TikTokLogin {
    private val cookies get() = CookieManager.getInstance().getCookie("https://www.tiktok.com").orEmpty().split("; ")

    val isLoggedIn get() = cookies.any { it.startsWith("sessionid=") && it != "sessionid=" }

    fun logOut(then: () -> Unit = {}) {
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies { CookieManager.getInstance().flush(); then() }
    }

    /** What Chrome sends for "Desktop site": yt-dlp can't read TikTok's mobile pages. */
    fun userAgent(context: Context): String {
        val chrome = Regex("Chrome/\\S+").find(WebSettings.getDefaultUserAgent(context))?.value ?: "Chrome/143.0.0.0"
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Safari/537.36"
    }

    /** [file] holds the session, so delete it after the download. */
    fun addTo(request: YoutubeDLRequest, file: File, context: Context) {
        file.writeText("# Netscape HTTP Cookie File\n" + cookies.filter { "=" in it }.joinToString("") {
            ".tiktok.com\tTRUE\t/\tTRUE\t0\t${it.substringBefore("=")}\t${it.substringAfter("=")}\n"
        })
        request.addOption("--cookies", file.path)
        // TikTok refuses the session if it comes from a different browser than the one that logged in
        request.addOption("--user-agent", userAgent(context))
    }
}

/** TikTok's own login page. Closes itself once the user is in. */
class LoginActivity : Activity() {
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val title = titleBar("tiktok.com")
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = TikTokLogin.userAgent(context)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = object : WebViewClient() {
                // Stay in this page instead of jumping to the TikTok app
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                    request.url.scheme != "https"

                override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                    title.text = Uri.parse(url).host
                    closeIfLoggedIn()
                }

                override fun onPageFinished(view: WebView, url: String) = closeIfLoggedIn()
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(title, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(web, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        })
        // Only opened when there is no session or TikTok refused it, so start clean
        TikTokLogin.logOut { web.loadUrl("https://www.tiktok.com/login/phone-or-email/email") }
    }

    private fun closeIfLoggedIn() {
        if (!TikTokLogin.isLoggedIn || isFinishing) return
        CookieManager.getInstance().flush()
        finish()
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
