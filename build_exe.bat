@echo off
rem Builds dist\Pastr.exe (single file, no console) with the minimal ffmpeg bundled.
rem Optional: build_exe.bat 1.2.0  sets the version shown in the file properties.
pip install -r requirements.txt || exit /b 1
python version_info.py %1 || exit /b 1
python -m PyInstaller --onefile --noconsole --clean --name Pastr ^
  --version-file version_info.txt ^
  --add-binary "ffmpeg\ffmpeg.exe;ffmpeg" ^
  --add-binary "ffmpeg\ffprobe.exe;ffmpeg" ^
  --exclude-module numpy --exclude-module matplotlib --exclude-module PIL --exclude-module pygame ^
  pastr.pyw
