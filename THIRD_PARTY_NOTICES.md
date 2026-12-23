# Third-party notices

## FFmpeg

`ffmpeg/ffmpeg.exe` and `ffmpeg/ffprobe.exe` are a minimal build of [FFmpeg](https://ffmpeg.org) 7.1, licensed under the [GNU LGPL 2.1 or later](https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html). No GPL or non-free components are enabled.

- Source: https://ffmpeg.org/releases/ffmpeg-7.1.tar.xz
- Build configuration: [`build_ffmpeg.sh`](build_ffmpeg.sh)

FFmpeg is a trademark of Fabrice Bellard, originator of the FFmpeg project.

## LAME and mpg123

The FFmpeg build is statically linked with [LAME](https://lame.sourceforge.io) (MP3 encoder) and [mpg123](https://www.mpg123.de) (MP3 decoding, required by LAME), both licensed under the [GNU LGPL 2.0 or later](https://www.gnu.org/licenses/old-licenses/lgpl-2.0.html). They come from the MSYS2 packages `mingw-w64-ucrt-x86_64-lame` and `mingw-w64-ucrt-x86_64-mpg123`.

## yt-dlp

[yt-dlp](https://github.com/yt-dlp/yt-dlp) is released under [The Unlicense](https://github.com/yt-dlp/yt-dlp/blob/master/LICENSE) and is bundled in `Pastr.exe`.

## Python and PyInstaller

`Pastr.exe` contains the Python runtime ([PSF License](https://docs.python.org/3/license.html)) and the PyInstaller bootloader ([GPL 2.0 with a bootloader exception](https://github.com/pyinstaller/pyinstaller/blob/develop/COPYING.txt) that allows distributing bundled apps under any license).

## Android app

The APKs include [youtubedl-android](https://github.com/yausername/youtubedl-android) 0.18.1, licensed under the [GNU GPL 3.0](android/LICENSE). It bundles yt-dlp, Python, FFmpeg and QuickJS. Because of it, the APKs as a whole are distributed under the GPL 3.0; Pastr's own source code stays MIT.

- Source: https://github.com/yausername/youtubedl-android
