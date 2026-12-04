#!/usr/bin/env bash
# Builds a minimal, static, remux-only ffmpeg/ffprobe for Windows (~1.6 MB each).
# Run inside an MSYS2 UCRT64 shell with: pacman -S mingw-w64-ucrt-x86_64-gcc make diffutils
# No codecs are enabled (no GPL parts), so the result is LGPL 2.1+.
set -euo pipefail

VERSION=7.1
curl -sL "https://ffmpeg.org/releases/ffmpeg-$VERSION.tar.xz" | tar xJ
cd "ffmpeg-$VERSION"

./configure \
  --disable-everything --disable-autodetect --disable-x86asm \
  --enable-w32threads --enable-small --enable-static --disable-shared --extra-ldflags=-static \
  --disable-doc --disable-network --disable-ffplay \
  --disable-avdevice --disable-swscale --disable-postproc --disable-swresample \
  --enable-protocol=file,pipe \
  --enable-demuxer=mov,matroska,mpegts,aac,mp3,ogg,flv,m4v,h264,hevc \
  --enable-muxer=mp4,mov,ipod,matroska,webm,mp3,adts,ogg,opus,null \
  --enable-parser=h264,hevc,vp8,vp9,av1,aac,aac_latm,opus,vorbis,mpegaudio \
  --enable-bsf=aac_adtstoasc,h264_mp4toannexb,hevc_mp4toannexb,vp9_superframe,vp9_superframe_split,extract_extradata,av1_frame_merge

make -j"$(nproc)"
strip ffmpeg.exe ffprobe.exe
mkdir -p ../ffmpeg && cp ffmpeg.exe ffprobe.exe ../ffmpeg/
echo "Done: ffmpeg/ffmpeg.exe ffmpeg/ffprobe.exe"
