package pastr

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.MimeTypeMap
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import io.github.ferrnd.pastr.R
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

private val QUALITIES = listOf("Best", "4K", "1440p", "1080p", "720p", "480p", "360p", "MP3")

// One thread for the whole app: setup runs first, and downloads never overlap
private val worker = Executors.newSingleThreadExecutor()

class MainActivity : Activity() {
    private lateinit var link: EditText
    private lateinit var quality: Spinner
    private lateinit var button: Button

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val dp = resources.displayMetrics.density
        fun px(size: Int) = (size * dp).toInt()
        link = EditText(this).apply {
            hint = "Paste a link..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 16f
            setBackgroundResource(R.drawable.field)
            setPadding(px(12), 0, px(12), 0)
            setOnEditorActionListener { _, _, _ -> button.performClick(); true }
        }
        quality = Spinner(this).apply {
            contentDescription = "Quality"
            setBackgroundResource(R.drawable.dropdown)
            setPadding(px(4), 0, px(24), 0)
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, QUALITIES).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }
        button = Button(this).apply {
            text = "Download"
            // Shrinks instead of being cut off when the phone uses a very large font
            setAutoSizeTextTypeUniformWithConfiguration(10, 16, 1, TypedValue.COMPLEX_UNIT_SP)
            setOnClickListener { download() }
        }
        val help = Button(this).apply {
            text = "?"
            contentDescription = "Help"
            setOnClickListener {
                AlertDialog.Builder(context).setTitle("Readme").setMessage(README)
                    .setPositiveButton("OK", null)
                    .apply { if (TikTokLogin.isLoggedIn) setNeutralButton("Log out of TikTok") { _, _ -> TikTokLogin.logOut() } }
                    .show()
            }
        }
        val row = LinearLayout(this).apply {
            isBaselineAligned = false
            addView(quality, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
            addView(button, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply { setMargins(px(8), 0, px(8), 0) })
            addView(help, LinearLayout.LayoutParams(px(48), MATCH_PARENT))
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(titleBar("Pastr"), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(link, LinearLayout.LayoutParams(MATCH_PARENT, px(52)).apply { setMargins(px(16), px(16), px(16), px(8)) })
            addView(row, LinearLayout.LayoutParams(MATCH_PARENT, px(52)).apply { setMargins(px(16), 0, px(16), 0) })
        })
        takeSharedLink(intent)
        worker.execute(::setUp)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeSharedLink(intent)
    }

    private fun takeSharedLink(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND)
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { link.setText(findUrl(it)) }
    }

    private fun setUp() {
        try {
            YoutubeDL.init(applicationContext)
            FFmpeg.init(applicationContext)
            // Sites change often, so always run the latest yt-dlp
            YoutubeDL.updateYoutubeDL(applicationContext)
        } catch (e: Exception) {
            Log.w("Pastr", "setup or yt-dlp update failed", e) // offline: keep the version we have
        }
    }

    // shortcut: no foreground service, so Android may pause a download while the app is in
    // the background; add one if long downloads get interrupted
    private fun download() {
        if (link.text.isBlank()) return
        val url = findUrl(link.text.toString())
        val choice = quality.selectedItem as String
        button.isEnabled = false
        button.text = "..."
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        worker.execute {
            var askLogin = false
            val saved = try {
                try {
                    fetch(url, choice)
                } catch (e: YoutubeDLException) {
                    if (!needsTikTokLogin(url, e) || !TikTokLogin.isLoggedIn) throw e
                    fetch(url, choice, withLogin = true)
                }
            } catch (e: Exception) {
                Log.e("Pastr", "download failed", e)
                askLogin = needsTikTokLogin(url, e)
                emptyList()
            }
            runOnUiThread {
                button.text = if (saved.isEmpty()) "Failed" else "Download"
                button.isEnabled = true
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (saved.isNotEmpty()) open(saved)
                if (askLogin && !isFinishing) offerLogin()
            }
        }
    }

    private fun offerLogin() {
        AlertDialog.Builder(this)
            .setTitle("TikTok login needed")
            .setMessage(
                if (TikTokLogin.isLoggedIn) "TikTok didn't show this video to your account. Log in again?"
                else "TikTok only shows this video to people who are logged in. Log in on TikTok's page and the download starts again."
            )
            .setPositiveButton("Log in") { _, _ -> startActivityForResult(Intent(this, LoginActivity::class.java), 0) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @Deprecated("Still the way to do it without AndroidX")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (TikTokLogin.isLoggedIn) download()
    }

    private fun fetch(url: String, choice: String, withLogin: Boolean = false): List<Uri> {
        val dir = File(cacheDir, "download")
        val session = File(cacheDir, "session.txt")
        dir.deleteRecursively()
        try {
            val request = YoutubeDLRequest(url)
            request.addOption("-o", "$dir/%(uploader|Download)s - %(title).60B [%(id)s].%(ext)s")
            if ("youtu" in url) {
                request.addOption("--no-playlist")
                // The embedded player still works on videos where YouTube asks to "confirm you're not a bot"
                request.addOption("--extractor-args", "youtube:player_client=default,web_embedded")
            }
            if (withLogin) TikTokLogin.addTo(request, session, this)
            if (choice == "MP3") {
                request.addOption("-f", "ba/b")
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "320K")
            } else {
                request.addOption("-S", formatSort(choice))
                request.addOption("--merge-output-format", "mp4")
            }
            YoutubeDL.execute(request, null) { percent, _, _ ->
                if (percent > 0) runOnUiThread { button.text = "${percent.toInt()}%" }
            }
            return dir.listFiles().orEmpty().map(::saveToDownloads)
        } finally {
            session.delete()
            dir.deleteRecursively()
        }
    }

    private fun saveToDownloads(file: File): Uri {
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.name)
            put(MediaStore.Downloads.MIME_TYPE, MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension))
        }) ?: throw IOException("can't create ${file.name} in Downloads")
        try {
            contentResolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
        } catch (e: Exception) {
            contentResolver.delete(uri, null, null) // don't leave half a file behind
            throw e
        }
        return uri
    }

    private fun open(saved: List<Uri>) {
        val intent = if (saved.size == 1)
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(saved[0], contentResolver.getType(saved[0]))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        else Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Log.w("Pastr", "no app to open the file", e) // it's saved anyway
        }
    }
}

fun Context.titleBar(name: String) = TextView(this).apply {
    fun px(size: Int) = (size * resources.displayMetrics.density).toInt()
    text = name
    textSize = 18f
    setTextColor(Color.WHITE)
    setBackgroundResource(R.color.title_bar)
    gravity = Gravity.CENTER_VERTICAL
    setPadding(px(16), px(12), px(16), px(12))
    val icon = getDrawable(R.mipmap.icon)!!.apply { setBounds(0, 0, px(28), px(28)) }
    setCompoundDrawablesRelative(icon, null, null, null)
    compoundDrawablePadding = px(12)
}

// Apps share links inside other text. Always returns http(s), so text can't be read as a yt-dlp option.
private fun findUrl(text: String) =
    Regex("https?://\\S+").find(text)?.value ?: "https://${text.trim()}"

// yt-dlp suggests --cookies when the site wants a login
private fun needsTikTokLogin(url: String, e: Exception) =
    ".${Uri.parse(url).host}".endsWith(".tiktok.com") && "--cookies" in e.message.orEmpty()

// Highest resolution up to the choice, then H.264/AAC because every phone and chat app plays them
private fun formatSort(choice: String): String {
    val res = when (choice) {
        "Best" -> "res"
        "4K" -> "res:2160"
        else -> "res:" + choice.removeSuffix("p")
    }
    return "$res,fps,vcodec:h264,acodec:aac"
}

private const val README = """HOW TO USE
Paste a link and tap Download. Or tap Share in another app and pick Pastr.
The file is saved in your Downloads folder and opens when done.

QUALITY & MP3
Best: highest quality available
4K ... 360p: best quality up to that resolution
MP3: audio only

BUTTON STATUS
...: connecting (the first time takes longer)
45%: downloading
Failed: check the link and your connection

GOOD TO KNOW
Keep Pastr open while it downloads.
Some TikTok videos need a login. Pastr opens TikTok's page for that and keeps the session on your phone. To log out, open this Readme again.
Stories and private posts on other sites only work in the Windows version."""
