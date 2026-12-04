import os, threading, tkinter as tk
from tkinter import ttk
import yt_dlp, imageio_ffmpeg

OUT = os.path.join(os.path.expanduser("~"), "Downloads")
BROWSERS = ["firefox", "edge", "chrome", "brave", "opera"]  # login cookies for stories/private posts

def download():
    url = entry.get().strip()
    if not url:
        return
    btn.config(state="disabled")
    threading.Thread(target=run, args=(url,), daemon=True).start()

def hook(d):
    if d["status"] == "downloading":
        root.after(0, status.config, {"text": f"Downloading... {d.get('_percent_str', '').strip()}"})
    elif d["status"] == "finished":
        root.after(0, status.config, {"text": "Merging audio and video..."})

def say(t):
    root.after(0, status.config, {"text": t[:140]})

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
    err = None
    for browser in [None] + BROWSERS:
        try:
            say("Connecting..." if not browser else f"Trying with {browser} login...")
            paths = attempt(url, browser)
            if paths:
                say(f"Done! {len(paths)} file(s). Opening...")
                os.startfile(paths[0] if len(paths) == 1 else os.path.dirname(paths[0]))
                break
        except Exception as e:
            err = err or e
    else:
        say(f"Error: {err}")
    root.after(0, btn.config, {"state": "normal"})

root = tk.Tk()
root.title("Pastr")
root.geometry("480x130")
entry = ttk.Entry(root, width=60)
entry.pack(padx=12, pady=(14, 6), fill="x")
entry.bind("<Return>", lambda e: download())
entry.focus()
btn = ttk.Button(root, text="Download", command=download)
btn.pack()
status = ttk.Label(root, text="Paste a link and click Download", wraplength=460)
status.pack(pady=8)
root.mainloop()
