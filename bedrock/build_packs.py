"""Generates the Code Genie Bedrock add-on (a behavior pack; it adds no blocks or items).

Usage: python3 build_packs.py <java_project_dir> <output_dir>
The output folder gets the pack folder and Code-Genie.mcpack, ready to upload.
"""
import json
import os
import shutil
import sys
import zipfile

JAVA = sys.argv[1]
OUT = sys.argv[2]
HERE = os.path.dirname(os.path.abspath(__file__))
BP = f"{OUT}/Code Genie BP"

VERSION = [1, 0, 0]
MIN_ENGINE = [1, 26, 60]
# Keep these UUIDs the same in every release, or worlds lose the pack.
BP_UUID = "523752d4-590d-443b-9630-776a66b955fc"
BP_DATA_UUID = "d2804cb0-9f42-4e5d-ab48-9f0a9b69568c"
BP_SCRIPT_UUID = "e5c1a6c4-9550-490b-b7ef-20a0a7c7188f"
SERVER_API = "2.11.0"
SERVER_UI_API = "2.3.0"

shutil.rmtree(BP, ignore_errors=True)
os.makedirs(f"{BP}/scripts")
for name in ("main.js", "codebook.js"):
    shutil.copy(f"{HERE}/scripts/{name}", f"{BP}/scripts/{name}")
shutil.copy(f"{JAVA}/src/main/resources/assets/codegenie/icon.png", f"{BP}/pack_icon.png")
with open(f"{BP}/manifest.json", "w") as f:
    json.dump({
        "format_version": 2,
        "header": {"name": "Code Genie", "description": "A retro cheat cartridge: type famous old cheat codes. By ZacMods.",
                   "uuid": BP_UUID, "version": VERSION, "min_engine_version": MIN_ENGINE},
        "modules": [
            {"type": "data", "uuid": BP_DATA_UUID, "version": VERSION},
            {"type": "script", "language": "javascript", "uuid": BP_SCRIPT_UUID, "version": VERSION,
             "entry": "scripts/main.js"}],
        "dependencies": [
            {"module_name": "@minecraft/server", "version": SERVER_API},
            {"module_name": "@minecraft/server-ui", "version": SERVER_UI_API}],
        "metadata": {"authors": ["ZacMods"], "license": "MIT"}}, f, indent=2)

pack = f"{OUT}/Code-Genie.mcpack"
with zipfile.ZipFile(pack, "w", zipfile.ZIP_DEFLATED) as z:
    for root, _, names in os.walk(BP):
        for n in sorted(names):
            full = os.path.join(root, n)
            z.write(full, os.path.relpath(full, BP))
print(f"built {pack}")
