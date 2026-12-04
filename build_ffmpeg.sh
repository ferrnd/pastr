#!/usr/bin/env bash
# Builds a minimal, static ffmpeg/ffprobe for Windows: remux video + audio, and convert audio to MP3.
# Run inside an MSYS2 UCRT64 shell with:
#   pacman -S mingw-w64-ucrt-x86_64-gcc mingw-w64-ucrt-x86_64-lame make diffutils
# Only audio decoders and LAME (LGPL) are enabled, no GPL parts, so the result is LGPL 2.1+.
set -euo pipefail

VERSION=7.1
[ -f "ffmpeg-$VERSION.tar.xz" ] || curl -fL -o "ffmpeg-$VERSION.tar.xz" "https://ffmpeg.org/releases/ffmpeg-$VERSION.tar.xz"
tar xf "ffmpeg-$VERSION.tar.xz"
cd "ffmpeg-$VERSION"

./configure \
  --disable-everything --disable-autodetect --disable-x86asm \
  --enable-w32threads --enable-small --enable-static --disable-shared --extra-ldflags=-static --extra-libs="-lmpg123 -lshlwapi" \
  --disable-doc --disable-network --disable-ffplay \
  --disable-avdevice --disable-swscale --disable-postproc \
  --enable-libmp3lame --enable-encoder=libmp3lame \
  --enable-decoder=aac,aac_latm,opus,vorbis,mp3,mp3float,flac,pcm_s16le \
  --enable-filter=aresample,aformat,anull,abuffer,abuffersink \
  --enable-protocol=file,pipe \
  --enable-demuxer=mov,matroska,mpegts,aac,mp3,ogg,flv,m4v,h264,hevc,wav,flac \
  --enable-muxer=mp4,mov,ipod,matroska,webm,mp3,adts,ogg,opus,null \
  --enable-parser=h264,hevc,vp8,vp9,av1,aac,aac_latm,opus,vorbis,mpegaudio \
  --enable-bsf=aac_adtstoasc,h264_mp4toannexb,hevc_mp4toannexb,vp9_superframe,vp9_superframe_split,extract_extradata,av1_frame_merge

make -j"$(nproc)"
strip ffmpeg.exe ffprobe.exe
mkdir -p ../ffmpeg && cp ffmpeg.exe ffprobe.exe ../ffmpeg/
echo "Done: ffmpeg/ffmpeg.exe ffmpeg/ffprobe.exe"
