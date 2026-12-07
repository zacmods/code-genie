"""Generates the Code Genie Bedrock add-on (behavior pack + resource pack for the cartridge item).

Usage: python3 build_packs.py <java_project_dir> <output_dir>
The output folder gets both pack folders and Code-Genie.mcaddon, ready to upload.
The cartridge texture (bedrock/textures/cartridge.png) is the mod's logo at 32x32, pixel for pixel.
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
RP = f"{OUT}/Code Genie RP"

VERSION = [1, 0, 0]
MIN_ENGINE = [1, 26, 60]
# Keep these UUIDs the same in every release, or worlds lose the pack.
BP_UUID = "523752d4-590d-443b-9630-776a66b955fc"
BP_DATA_UUID = "d2804cb0-9f42-4e5d-ab48-9f0a9b69568c"
RP_UUID = "7dd81dbe-23d8-47d8-9ccc-49df85d6bc24"
RP_DATA_UUID = "fb4f4888-248c-4904-b8e4-83a03715cc57"
BP_SCRIPT_UUID = "e5c1a6c4-9550-490b-b7ef-20a0a7c7188f"
SERVER_API = "2.11.0"
SERVER_UI_API = "2.3.0"

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


for d in (BP, RP):
    shutil.rmtree(d, ignore_errors=True)
os.makedirs(f"{BP}/scripts")

# The cartridge: use it to open the code screen, sneak + use for the codebook.
w(f"{BP}/items/cartridge.json", {
    "format_version": "1.26.50",
    "minecraft:item": {
        "description": {"identifier": "codegenie:cartridge", "menu_category": {"category": "items"}},
        "components": {
            "codegenie:cartridge": {},
            "minecraft:display_name": {"value": "Code Genie"},
            "minecraft:icon": "codegenie_cartridge",
            "minecraft:max_stack_size": 1,
            "minecraft:interact_button": "Enter Codes",
        },
    },
})
# Gold shell, a glass screen, a redstone circuit:  G P G  /  G R G
w(f"{BP}/recipes/cartridge.json", {
    "format_version": "1.20.10",
    "minecraft:recipe_shaped": {
        "description": {"identifier": "codegenie:cartridge"},
        "tags": ["crafting_table"],
        "pattern": ["GPG", "GRG"],
        "key": {"G": {"item": "minecraft:gold_ingot"}, "P": {"item": "minecraft:glass_pane"},
                "R": {"item": "minecraft:redstone"}},
        "unlock": [{"item": "minecraft:gold_ingot"}],
        "result": {"item": "codegenie:cartridge"},
    },
})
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
            {"uuid": RP_UUID, "version": VERSION},
            {"module_name": "@minecraft/server", "version": SERVER_API},
            {"module_name": "@minecraft/server-ui", "version": SERVER_UI_API}],
        "metadata": {"authors": ["ZacMods"], "license": "MIT"}}, f, indent=2)

# ---------------------------------------------------------------- resource pack
os.makedirs(f"{RP}/textures/items")
shutil.copy(f"{HERE}/textures/cartridge.png", f"{RP}/textures/items/codegenie_cartridge.png")
w(f"{RP}/textures/item_texture.json", {
    "resource_pack_name": "codegenie", "texture_name": "atlas.items",
    "texture_data": {"codegenie_cartridge": {"textures": "textures/items/codegenie_cartridge"}}})
shutil.copy(f"{JAVA}/src/main/resources/assets/codegenie/icon.png", f"{RP}/pack_icon.png")
w(f"{RP}/manifest.json", {
    "format_version": 2,
    "header": {"name": "Code Genie (Resources)", "description": "The Code Genie cartridge. By ZacMods.",
               "uuid": RP_UUID, "version": VERSION, "min_engine_version": MIN_ENGINE},
    "modules": [{"type": "resources", "uuid": RP_DATA_UUID, "version": VERSION}],
    "dependencies": [{"uuid": BP_UUID, "version": VERSION}],
    "metadata": {"authors": ["ZacMods"], "license": "MIT"}})

# ---------------------------------------------------------------- .mcaddon
addon = f"{OUT}/Code-Genie.mcaddon"
with zipfile.ZipFile(addon, "w", zipfile.ZIP_DEFLATED) as z:
    for pack in (BP, RP):
        for root, _, names in os.walk(pack):
            for n in sorted(names):
                full = os.path.join(root, n)
                z.write(full, os.path.relpath(full, OUT))
print(f"built {addon}")
