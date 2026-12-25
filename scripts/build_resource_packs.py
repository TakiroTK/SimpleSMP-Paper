#!/usr/bin/env python3
"""Generate four standalone SimpleSMP Java resource packs for 26.1–26.4."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import json, zipfile, hashlib

ROOT = Path("src/main/resources/simplesmp/packs")
VERSIONS = {"26.1": 84, "26.2": 88, "26.3": [97, 1], "26.4": 104}
FONT_FILES = {
    "ui": "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "elegant": "/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf",
    "mono": "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
    "techno": "/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf",
    "clean": "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "italic": "/usr/share/fonts/truetype/dejavu/DejaVuSans-Oblique.ttf",
    "serif": "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf",
}
GLYPHS = "".join(dict.fromkeys(
    "".join(chr(i) for i in range(32, 127)) +
    "áàâãäéêëíìóôõöúùüçÁÀÂÃÄÉÊËÍÌÓÔÕÖÚÙÜÇñÑºª°•◆◇★✦✓✕→←↑↓♟⚡◉♛◆❖⚠│✧⬡➜⌂▣⚒✺⚙▤⚿▢♥⚔⛏⊙◷▦♜✥◈▰✉⌁◎♨⟳＋－✔✖ⓘ"
))
CELL, COLS = 16, 16

def make_atlas(path, font_file):
    rows = (len(GLYPHS) + COLS - 1) // COLS
    atlas = Image.new("RGBA", (COLS * CELL, rows * CELL), (0, 0, 0, 0))
    draw = ImageDraw.Draw(atlas)
    font = ImageFont.truetype(font_file, 11)
    for i, glyph in enumerate(GLYPHS):
        x, y = (i % COLS) * CELL, (i // COLS) * CELL
        if glyph == " ":
            # An almost transparent marker gives the bitmap provider a natural
            # five-pixel advance for spaces instead of collapsing word gaps.
            atlas.putpixel((x + 4, y + 8), (255, 255, 255, 1))
            continue
        bounds = draw.textbbox((0, 0), glyph, font=font, stroke_width=0)
        w, h = bounds[2] - bounds[0], bounds[3] - bounds[1]
        # Bitmap providers infer each glyph's advance from its rightmost pixel.
        # Centering glyphs in a fixed 16px cell makes every letter almost full-width,
        # which caused the excessive tracking visible in the in-game screenshots.
        # Left-align each glyph so Minecraft can infer a natural proportional width.
        px = x + 1 - bounds[0]
        py = y + (CELL - h) // 2 - bounds[1]
        draw.text((px + 1, py + 1), glyph, font=font, fill=(55, 8, 22, 190))
        draw.text((px, py), glyph, font=font, fill=(255, 248, 248, 255))
    atlas.save(path, optimize=True)

def make_icon(path):
    icon = Image.new("RGBA", (64, 64), (24, 10, 38, 255))
    d = ImageDraw.Draw(icon)
    d.rounded_rectangle((3, 3, 60, 60), radius=11, fill=(35, 13, 51, 255), outline=(204, 35, 75, 255), width=3)
    d.rounded_rectangle((10, 10, 54, 54), radius=8, outline=(116, 49, 150, 255), width=2)
    f = ImageFont.truetype(FONT_FILES["ui"], 34)
    b = d.textbbox((0, 0), "S", font=f)
    d.text(((64-(b[2]-b[0]))//2, (64-(b[3]-b[1]))//2-b[1]-1), "S", font=f, fill=(255, 245, 255, 255))
    icon.save(path, optimize=True)

def main():
    ROOT.mkdir(parents=True, exist_ok=True)
    rows = [GLYPHS[i:i+COLS].ljust(COLS) for i in range(0, len(GLYPHS), COLS)]
    for version, fmt in VERSIONS.items():
        staging = ROOT / ("staging-" + version)
        staging.mkdir(parents=True, exist_ok=True)
        (staging / "assets/simplesmp/font").mkdir(parents=True, exist_ok=True)
        (staging / "assets/simplesmp/textures/font").mkdir(parents=True, exist_ok=True)
        meta = {"pack": {"description": f"§4SimpleSMP §c• §fScarlet Fonts {version}", "min_format": fmt, "max_format": fmt}}
        (staging / "pack.mcmeta").write_text(json.dumps(meta, ensure_ascii=False, indent=2) + "\n")
        for font_name, font_file in FONT_FILES.items():
            definition = {"providers": [{
                "type": "bitmap", "file": f"simplesmp:font/{font_name}.png",
                "ascent": 12, "height": 14, "chars": rows
            }]}
            (staging / f"assets/simplesmp/font/{font_name}.json").write_text(
                json.dumps(definition, ensure_ascii=False, indent=2) + "\n"
            )
            make_atlas(staging / f"assets/simplesmp/textures/font/{font_name}.png", font_file)
        make_icon(staging / "pack.png")
        (staging / "README.txt").write_text(
            f"SimpleSMP Scarlet font pack for Minecraft Java {version}.\n"
            "Fonts: ui, elegant, mono, techno, clean, italic and serif. Includes Portuguese accents and UI symbols.\n"
        )
        target = ROOT / f"pack-{version}.zip"
        # Stable ZIP metadata makes embedded and public mirror bytes identical.
        with zipfile.ZipFile(target, "w") as z:
            for file in sorted(staging.rglob("*")):
                if file.is_file():
                    info = zipfile.ZipInfo(
                        file.relative_to(staging).as_posix(),
                        date_time=(2020, 1, 1, 0, 0, 0)
                    )
                    info.compress_type = zipfile.ZIP_DEFLATED
                    info.create_system = 3
                    info.external_attr = (0o100644 & 0xFFFF) << 16
                    z.writestr(
                        info,
                        file.read_bytes(),
                        compress_type=zipfile.ZIP_DEFLATED,
                        compresslevel=9
                    )
        for file in sorted(staging.rglob("*"), reverse=True):
            if file.is_file(): file.unlink()
            elif file.is_dir(): file.rmdir()
        staging.rmdir()
        print(f"{version}: SHA-1={hashlib.sha1(target.read_bytes()).hexdigest()} SHA-256={hashlib.sha256(target.read_bytes()).hexdigest()}")

if __name__ == "__main__":
    main()
