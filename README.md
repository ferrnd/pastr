# Pastr

![Pastr window: a link box, a quality dropdown and a Download button](docs/screenshot.png)

Paste a link, click **Download**, done. Pastr grabs videos from YouTube, Instagram, TikTok, X and 1000+ other sites in the best quality available, then opens the file for you.

- One text box, one button. That's the whole app.
- Best quality: video and audio are merged into a single MP4.
- Pick a resolution (4K down to 360p) or grab just the audio as a 320 kbps MP3.
- Instagram stories and private posts work using the login already saved in your browser.
- Tiny: an 18 MB single `.exe`, no Python or install needed.

## Download

Grab `Pastr.exe` from the [Releases](../../releases/latest) page and double-click it.

> Windows may show "Windows protected your PC" the first time, because the app isn't code-signed. Click **More info** → **Run anyway**.

## Usage

1. Paste a link.
2. Optionally pick a quality in the dropdown: **Best** (default), **4K**, **1440p**, **1080p**, **720p**, **480p**, **360p** or **MP3**. If a video doesn't have the chosen resolution, the best one available is used.
3. Press **Download** (or Enter).
4. The file is saved to your **Downloads** folder and opens automatically. Links with several items (like stories) open the folder instead.

The button doubles as the status: `...` connecting, `45%` downloading, `Download` done, `Failed` something went wrong. The small **?** button shows a quick help.

You can also start a download from the command line:

```
Pastr.exe "https://www.youtube.com/watch?v=..."
Pastr.exe "https://www.youtube.com/watch?v=..." 720p
Pastr.exe "https://www.youtube.com/watch?v=..." MP3
```

## Supported sites

YouTube, Instagram (reels, posts, stories), TikTok, X/Twitter, Facebook, Reddit, Kwai, Pinterest, Twitch, Vimeo, Threads, Bluesky, SoundCloud and [everything else yt-dlp supports](https://github.com/yt-dlp/yt-dlp/blob/master/supportedsites.md).

### Stories and private posts

These need you to be logged in. Pastr tries the cookies saved in Firefox, Edge, Chrome, Brave and Opera, in that order. Firefox or Edge work best; Chrome often blocks cookie access. If it fails, close the browser and try again.

## Why is it so small?

A normal ffmpeg build is about 80 MB. Pastr only needs ffmpeg for two things: *remuxing* (copying the video and audio streams into one file, without re-encoding) and turning audio into MP3. So it ships a custom ffmpeg build with every video codec, filter and device stripped out, keeping just the MP4/WebM/MKV/TS containers, the audio decoders and the LAME MP3 encoder. Result: **2.8 MB**. See [`build_ffmpeg.sh`](build_ffmpeg.sh).

## Run from source

```
pip install -r requirements.txt
python pastr.pyw
```

## Build the .exe

```
build_exe.bat
```

The output is `dist\Pastr.exe`. To rebuild the minimal ffmpeg, run `build_ffmpeg.sh` in an MSYS2 UCRT64 shell.

## License

Pastr is MIT licensed. It bundles [yt-dlp](https://github.com/yt-dlp/yt-dlp) (Unlicense) and a minimal [FFmpeg](https://ffmpeg.org) build (LGPL 2.1+). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Only download content you have the right to download.
