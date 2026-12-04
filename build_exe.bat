@echo off
rem Builds dist\Pastr.exe (single file, no console) with the minimal ffmpeg bundled.
pip install -r requirements.txt || exit /b 1
python -m PyInstaller --onefile --noconsole --clean --name Pastr ^
  --add-binary "ffmpeg\ffmpeg.exe;ffmpeg" ^
  --add-binary "ffmpeg\ffprobe.exe;ffmpeg" ^
  --exclude-module numpy --exclude-module matplotlib --exclude-module PIL --exclude-module pygame ^
  pastr.pyw
