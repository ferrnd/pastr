"""Writes version_info.txt (Windows file properties for Pastr.exe) from a version like 1.2.0."""
import sys

v = (sys.argv[1] if len(sys.argv) > 1 else "0.0.0").lstrip("v")
nums = tuple(int(x) for x in (v.split(".") + ["0"] * 4)[:4])

open("version_info.txt", "w", encoding="utf-8").write(f"""VSVersionInfo(
  ffi=FixedFileInfo(filevers={nums}, prodvers={nums}),
  kids=[
    StringFileInfo([StringTable('040904B0', [
      StringStruct('ProductName', 'Pastr'),
      StringStruct('FileDescription', 'Pastr'),
      StringStruct('InternalName', 'Pastr'),
      StringStruct('OriginalFilename', 'Pastr.exe'),
      StringStruct('ProductVersion', '{v}'),
      StringStruct('FileVersion', '{v}'),
      StringStruct('LegalCopyright', 'MIT License'),
    ])]),
    VarFileInfo([VarStruct('Translation', [1033, 1200])])
  ]
)
""")
print(f"version_info.txt for {v}")
