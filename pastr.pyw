import os, sys, threading, tkinter as tk
from tkinter import ttk
import yt_dlp

# Minimal ffmpeg (remux + MP3 only) lives in ./ffmpeg, or inside the .exe when frozen
BASE = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
FFMPEG = os.path.join(BASE, "ffmpeg")

OUT = os.path.join(os.path.expanduser("~"), "Downloads")
BROWSERS = ["firefox", "edge", "chrome", "brave", "opera"]  # login cookies for stories/private posts
PH = "Paste a link..."
QUALITIES = {"Best": None, "4K": 2160, "1440p": 1440, "1080p": 1080, "720p": 720, "480p": 480, "360p": 360, "MP3": "mp3"}

def download():
    url = entry.get().strip()
    if not url or url == PH:
        return
    btn.config(state="disabled")
    threading.Thread(target=run, args=(url, quality.get()), daemon=True).start()

def say(t):
    root.after(0, btn.config, {"text": t})

def hook(d):
    if d["status"] == "downloading":
        say(d.get("_percent_str", "").strip() or "...")

def video_format(choice):
    h = QUALITIES[choice]
    if not isinstance(h, int):
        return "bestvideo*+bestaudio/best"
    # Best stream up to the chosen height; fall back to the best available if none fits
    return f"bestvideo*[height<={h}]+bestaudio/best[height<={h}]/bestvideo*+bestaudio/best"

def attempt(url, choice, browser=None):
    opts = {
        "format": video_format(choice),
        "merge_output_format": "mp4",
        "outtmpl": os.path.join(OUT, "%(uploader|Download)s - %(title).60B [%(id)s].%(ext)s"),
        "ffmpeg_location": FFMPEG,
        "progress_hooks": [hook],
        "noplaylist": "youtu" in url,
        "quiet": True,
        "no_warnings": True,
    }
    if choice == "MP3":
        opts["format"] = "bestaudio/best"
        opts["postprocessors"] = [{"key": "FFmpegExtractAudio", "preferredcodec": "mp3", "preferredquality": "320"}]
        del opts["merge_output_format"]
    if browser:
        opts["cookiesfrombrowser"] = (browser,)
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(url)
    entries = info.get("entries") or [info]
    return [r["filepath"] for e in entries if e for r in (e.get("requested_downloads") or [])]

def run(url, choice):
    ok = False
    for browser in [None] + BROWSERS:
        try:
            say("...")
            paths = attempt(url, choice, browser)
            if paths:
                os.startfile(paths[0] if len(paths) == 1 else os.path.dirname(paths[0]))
                ok = True
                break
        except Exception:
            pass
    say("Download" if ok else "Failed - try again")
    root.after(0, btn.config, {"state": "normal"})

def ph_in(_):
    if entry.get() == PH:
        entry.delete(0, "end"); entry.config(foreground="black")

def ph_out(_):
    if not entry.get():
        entry.insert(0, PH); entry.config(foreground="gray")

root = tk.Tk()
root.title("Pastr")
root.resizable(False, False)
entry = ttk.Entry(root, width=50, foreground="gray")
entry.insert(0, PH)
entry.bind("<FocusIn>", ph_in)
entry.bind("<FocusOut>", ph_out)
entry.bind("<Return>", lambda e: download())
entry.pack(side="left", padx=(12, 6), pady=12, ipady=3)
quality = ttk.Combobox(root, values=list(QUALITIES), width=6, state="readonly")
quality.set("Best")
quality.pack(side="left", padx=(0, 6))
btn = ttk.Button(root, text="Download", width=18, command=download)
btn.pack(side="left", padx=(0, 12), pady=12)
btn.focus()

README = """HOW TO USE
Paste a link and press Download (or Enter).
The file is saved in your Downloads folder in the best
quality available, and opens automatically when done.
If a link has several items (e.g. stories), the folder opens.

QUALITY & MP3
Use the dropdown next to the link box:
Best           highest quality available (default)
4K ... 360p    best quality up to that resolution
MP3            audio only, 320 kbps MP3
If a video doesn't have the chosen resolution, the best
available one is downloaded instead.

SUPPORTED SITES
YouTube, Instagram (reels, posts, stories), TikTok,
X/Twitter, Facebook, Reddit, Kwai, Pinterest, Twitch,
Vimeo, Threads, Bluesky, SoundCloud and 1000+ others.

STORIES & PRIVATE POSTS
These need you to be logged in. The app uses the login
saved in your browser (Firefox, Edge, Chrome, Brave, Opera).
Firefox or Edge work best. If it fails, close the browser
and try again.

BUTTON STATUS
...            connecting
45%            downloading
Download       done
Failed         couldn't download - check the link or login

TIPS
If a site stops working, download the newest
version from the GitHub Releases page."""

def show_readme():
    w = tk.Toplevel(root)
    w.title("Readme")
    w.resizable(False, False)
    tk.Label(w, text=README, justify="left", font=("Consolas", 9)).pack(padx=14, pady=12)

ttk.Button(root, text="?", width=3, command=show_readme).pack(side="left", padx=(0, 12))
if len(sys.argv) > 1:  # Pastr.exe <link> [quality] starts right away
    entry.delete(0, "end"); entry.insert(0, sys.argv[1]); entry.config(foreground="black")
    if len(sys.argv) > 2 and sys.argv[2] in QUALITIES:
        quality.set(sys.argv[2])
    download()
root.mainloop()
