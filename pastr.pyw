import os, threading, tkinter as tk
from tkinter import ttk
import yt_dlp, imageio_ffmpeg

OUT = os.path.join(os.path.expanduser("~"), "Downloads")
BROWSERS = ["firefox", "edge", "chrome", "brave", "opera"]  # login cookies for stories/private posts
PH = "Paste a link..."

def download():
    url = entry.get().strip()
    if not url or url == PH:
        return
    btn.config(state="disabled")
    threading.Thread(target=run, args=(url,), daemon=True).start()

def say(t):
    root.after(0, btn.config, {"text": t})

def hook(d):
    if d["status"] == "downloading":
        say(d.get("_percent_str", "").strip() or "...")

def attempt(url, browser=None):
    opts = {
        "format": "bestvideo*+bestaudio/best",
        "merge_output_format": "mp4",
        "outtmpl": os.path.join(OUT, "%(uploader|Download)s - %(title).60B [%(id)s].%(ext)s"),
        "ffmpeg_location": imageio_ffmpeg.get_ffmpeg_exe(),
        "progress_hooks": [hook],
        "noplaylist": "youtu" in url,
        "quiet": True,
        "no_warnings": True,
    }
    if browser:
        opts["cookiesfrombrowser"] = (browser,)
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(url)
    entries = info.get("entries") or [info]
    return [r["filepath"] for e in entries if e for r in (e.get("requested_downloads") or [])]

def run(url):
    ok = False
    for browser in [None] + BROWSERS:
        try:
            say("...")
            paths = attempt(url, browser)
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
btn = ttk.Button(root, text="Download", width=18, command=download)
btn.pack(side="left", padx=(0, 12), pady=12)
btn.focus()

root.mainloop()
