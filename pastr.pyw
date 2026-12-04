import os, threading, tkinter as tk
from tkinter import ttk
import yt_dlp, imageio_ffmpeg

OUT = os.path.join(os.path.expanduser("~"), "Downloads")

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

def run(url):
    opts = {
        "format": "bestvideo*+bestaudio/best",
        "merge_output_format": "mp4",
        "outtmpl": os.path.join(OUT, "%(uploader|Download)s - %(title).60B [%(id)s].%(ext)s"),
        "ffmpeg_location": imageio_ffmpeg.get_ffmpeg_exe(),
        "progress_hooks": [hook],
        "noplaylist": True,
        "quiet": True,
    }
    try:
        with yt_dlp.YoutubeDL(opts) as ydl:
            info = ydl.extract_info(url)
            path = info["requested_downloads"][0]["filepath"]
        root.after(0, status.config, {"text": "Done! Opening..."})
        os.startfile(path)
    except Exception as e:
        root.after(0, status.config, {"text": f"Error: {e}"[:120]})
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
status = ttk.Label(root, text="Paste a link and click Download")
status.pack(pady=8)
root.mainloop()
