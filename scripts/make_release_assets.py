"""Generate the mod icon (jar logo + store icons) and release banner.

Usage: python scripts/make_release_assets.py
Requires Pillow. Uses only our own block-front texture (MIT, derived from
Mekanism's infusing factory front) and Windows fonts; no third-party art.
Outputs:
  src/main/resources/icon.png      256x256 jar logo (mods.toml logoFile)
  docs/release/icon-256.png        256x256 store icon
  docs/release/icon-512.png        512x512 store icon (CurseForge avatar / Modrinth icon)
  docs/release/banner-1280x720.png 1280x720 banner/gallery image
Run from the repository root.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
FRONT = ROOT / 'src/main/resources/assets/mekanism_powah/textures/block/factory/body/factory_front_active.png'
OUT = ROOT / 'docs/release'
FONT_BOLD = r'C:\Windows\Fonts\segoeuib.ttf'
FONT_REGULAR = r'C:\Windows\Fonts\segoeui.ttf'
GOLD = (246, 207, 116, 255)
CREAM = (250, 235, 196, 255)


def background(size):
    w, h = size
    img = Image.new('RGB', (w, h), (12, 16, 26))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = y / max(1, h - 1)
            u = x / max(1, w - 1)
            band = max(0.0, 1.0 - abs(((x + y * 0.55) / w) - 0.62) * 4.0)
            r = int(11 + 13 * t + 5 * u + 10 * band)
            g = int(15 + 16 * t + 7 * u + 9 * band)
            b = int(26 + 24 * t + 10 * u + 5 * band)
            px[x, y] = (min(255, r), min(255, g), min(255, b))
    return img


def glow(size, box, color, blur):
    layer = Image.new('RGBA', size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse(box, fill=color)
    return layer.filter(ImageFilter.GaussianBlur(blur))


def make_icon():
    s = 512
    bg = background((s, s)).convert('RGBA')
    bg.alpha_composite(glow((s, s), (76, 34, 436, 388), (255, 196, 72, 85), 46))
    plate = ImageDraw.Draw(bg)
    plate.rounded_rectangle((78, 40, 434, 386), radius=34, fill=(24, 30, 44, 255), outline=(246, 207, 116, 210), width=4)
    plate.rounded_rectangle((88, 50, 424, 376), radius=28, outline=(255, 255, 255, 36), width=2)
    shadow = Image.new('RGBA', (s, s), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((100, 76, 412, 378), radius=10, fill=(0, 0, 0, 170))
    bg.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(12)))
    front = Image.open(FRONT).convert('RGBA').resize((320, 320), Image.Resampling.NEAREST)
    bg.alpha_composite(front, (96, 56))
    d = ImageDraw.Draw(bg)
    d.rectangle((93, 53, 418, 378), outline=(12, 16, 26, 210), width=3)
    # title block
    d.rounded_rectangle((s // 2 - 116, 404, s // 2 + 116, 407), radius=2, fill=GOLD)
    title_font = ImageFont.truetype(FONT_BOLD, 44)
    title = 'MEKANISM POWAH'
    b = d.textbbox((0, 0), title, font=title_font)
    d.text(((s - (b[2] - b[0])) / 2 - b[0], 420), title, font=title_font, fill=CREAM,
           stroke_width=2, stroke_fill=(0, 0, 0, 175))
    sub_font = ImageFont.truetype(FONT_BOLD, 17)
    sub = 'POWAH ENERGIZING × MEKANISM FACTORIES'
    b2 = d.textbbox((0, 0), sub, font=sub_font)
    d.text(((s - (b2[2] - b2[0])) / 2 - b2[0], 478), sub, font=sub_font, fill=(151, 178, 210, 255))
    return bg.convert('RGB')


def make_banner():
    w, h = 1280, 720
    bg = background((w, h)).convert('RGBA')
    bg.alpha_composite(glow((w, h), (30, 60, 560, 600), (255, 196, 72, 70), 70))
    d = ImageDraw.Draw(bg)
    d.rounded_rectangle((86, 126, 546, 586), radius=44, fill=(23, 29, 43, 255), outline=(246, 207, 116, 215), width=5)
    front = Image.open(FRONT).convert('RGBA').resize((360, 360), Image.Resampling.NEAREST)
    bg.alpha_composite(front, (136, 156))
    d = ImageDraw.Draw(bg)
    d.rectangle((133, 153, 491, 513), outline=(12, 16, 26, 215), width=3)
    x = 610
    f1 = ImageFont.truetype(FONT_BOLD, 64)
    f2 = ImageFont.truetype(FONT_BOLD, 30)
    f3 = ImageFont.truetype(FONT_REGULAR, 27)
    f4 = ImageFont.truetype(FONT_BOLD, 23)
    d.text((x, 156), 'MEKANISM', font=f1, fill=CREAM, stroke_width=2, stroke_fill=(0, 0, 0, 170))
    d.text((x, 226), 'POWAH', font=ImageFont.truetype(FONT_BOLD, 84), fill=GOLD,
           stroke_width=3, stroke_fill=(0, 0, 0, 180))
    d.rounded_rectangle((x, 338, x + 128, 342), radius=2, fill=GOLD)
    d.text((x, 363), 'Powah energizing meets Mekanism factories.', font=f2, fill=(232, 238, 248, 255))
    lines = [
        'Two machine families across nine tiers',
        'Stackable inputs, auto-split and Stack batches',
        'Energy-Saving + Capacity Expansion upgrades',
        'Single-input & multi-input Powah energizing',
    ]
    y = 430
    for text in lines:
        d.ellipse((x, y + 11, x + 9, y + 20), fill=GOLD)
        d.text((x + 24, y), text, font=f3, fill=(188, 204, 226, 255))
        y += 41
    chip_text = 'NeoForge 1.21.1  •  Java 21  •  MIT'
    chip_w = d.textbbox((0, 0), chip_text, font=f4)[2] + 46
    d.rounded_rectangle((x, 604, x + chip_w, 650), radius=23, fill=(38, 47, 66, 255), outline=(246, 207, 116, 160), width=2)
    d.text((x + 23, 613), chip_text, font=f4, fill=GOLD)
    return bg.convert('RGB')


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    icon512 = make_icon()
    icon512.save(OUT / 'icon-512.png', optimize=True)
    icon256 = icon512.resize((256, 256), Image.Resampling.LANCZOS)
    icon256.save(OUT / 'icon-256.png', optimize=True)
    icon256.save(ROOT / 'src/main/resources/icon.png', optimize=True)
    make_banner().save(OUT / 'banner-1280x720.png', optimize=True)
    print('wrote icon-512.png, icon-256.png, banner-1280x720.png and src/main/resources/icon.png')


if __name__ == '__main__':
    main()
