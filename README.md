# Pastr

Paste a link, click **Download**, done. Pastr grabs videos from YouTube, Instagram, TikTok, X and 1000+ other sites in the best quality available, then opens the file for you.

- One text box, one button. That's the whole app.
- Best quality: video and audio are merged into a single MP4.
- Instagram stories and private posts work using the login already saved in your browser.
- Tiny: an 18 MB single `.exe`, no Python or install needed.

## Download

Grab `Pastr.exe` from the [Releases](../../releases/latest) page and double-click it.

> Windows may show "Windows protected your PC" the first time, because the app isn't code-signed. Click **More info** → **Run anyway**.

## Usage

1. Paste a link.
2. Press **Download** (or Enter).
3. The file is saved to your **Downloads** folder and opens automatically. Links with several items (like stories) open the folder instead.

The button doubles as the status: `...` connecting, `45%` downloading, `Download` done, `Failed` something went wrong. The small **?** button shows a quick help.

You can also start a download from the command line:

```
Pastr.exe "https://www.youtube.com/watch?v=..."
```

## Supported sites

YouTube, Instagram (reels, posts, stories), TikTok, X/Twitter, Facebook, Reddit, Kwai, Pinterest, Twitch, Vimeo, Threads, Bluesky, SoundCloud and [everything else yt-dlp supports](https://github.com/yt-dlp/yt-dlp/blob/master/supportedsites.md).

### Stories and private posts

These need you to be logged in. Pastr tries the cookies saved in Firefox, Edge, Chrome, Brave and Opera, in that order. Firefox or Edge work best; Chrome often blocks cookie access. If it fails, close the browser and try again.

## Why is it so small?

A normal ffmpeg build is about 80 MB. Pastr only needs ffmpeg to *remux*: copy the video and audio streams into one file, without re-encoding. So it ships a custom ffmpeg build with every codec, filter and device stripped out, keeping just the MP4/WebM/MKV/TS containers and the parsers it needs. Result: **1.6 MB**. See [`build_ffmpeg.sh`](build_ffmpeg.sh).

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
