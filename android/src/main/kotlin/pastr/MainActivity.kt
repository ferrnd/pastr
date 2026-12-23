package pastr

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.util.Log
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
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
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
        link = EditText(this).apply {
            hint = "Paste a link..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ -> button.performClick(); true }
        }
        quality = Spinner(this).apply {
            contentDescription = "Quality"
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, QUALITIES)
        }
        button = Button(this).apply {
            text = "Download"
            setOnClickListener { download() }
        }
        val help = Button(this).apply {
            text = "?"
            contentDescription = "Help"
            setOnClickListener {
                AlertDialog.Builder(context).setTitle("Readme").setMessage(README)
                    .setPositiveButton("OK", null).show()
            }
        }
        val row = LinearLayout(this).apply {
            addView(quality, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT))
            addView(button, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(help, LinearLayout.LayoutParams((56 * dp).toInt(), WRAP_CONTENT))
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * dp).toInt()
            setPadding(pad, pad, pad, pad)
            addView(link, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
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
            val saved = try {
                fetch(url, choice)
            } catch (e: Exception) {
                Log.e("Pastr", "download failed", e)
                emptyList()
            }
            runOnUiThread {
                button.text = if (saved.isEmpty()) "Failed" else "Download"
                button.isEnabled = true
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (saved.isNotEmpty()) open(saved)
            }
        }
    }

    private fun fetch(url: String, choice: String): List<Uri> {
        val dir = File(cacheDir, "download")
        dir.deleteRecursively()
        try {
            val request = YoutubeDLRequest(url)
            request.addOption("-o", "$dir/%(uploader|Download)s - %(title).60B [%(id)s].%(ext)s")
            if ("youtu" in url) {
                request.addOption("--no-playlist")
                // The embedded player still works on videos where YouTube asks to "confirm you're not a bot"
                request.addOption("--extractor-args", "youtube:player_client=default,web_embedded")
            }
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

// Apps share links inside other text. Always returns http(s), so text can't be read as a yt-dlp option.
private fun findUrl(text: String) =
    Regex("https?://\\S+").find(text)?.value ?: "https://${text.trim()}"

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
Stories and private posts need a login, so they only work in the Windows version."""
