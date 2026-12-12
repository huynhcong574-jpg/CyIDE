#!/usr/bin/env python3
"""Generates CyIDE branding assets (launcher icons, avatar, low-poly vector backgrounds).

Usage: python3 tools/gen_assets.py path/to/avatar.jpg
Requires Pillow. Output goes to app/src/main/res/.
"""
import math, os, random, sys
from PIL import Image, ImageDraw, ImageFilter

RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
AVATAR = sys.argv[1]

PALETTE = [(0x4C, 0x2F, 0xA8), (0x8B, 0x5C, 0xF6), (0x3B, 0x82, 0xF6), (0x0E, 0x7F, 0x8C)]


def lerp(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def grad(t):
    t = min(max(t, 0), 1) * (len(PALETTE) - 1)
    i = min(int(t), len(PALETTE) - 2)
    return lerp(PALETTE[i], PALETTE[i + 1], t - i)


def shade(c, s):
    return lerp(c, (255, 255, 255), s) if s >= 0 else lerp(c, (0, 0, 0), -s)


def mesh(w, h, cell, seed):
    """Return list of (triangle points, rgb) for a jittered, flat-shaded low-poly mesh."""
    rnd = random.Random(seed)
    cols, rows = max(1, math.ceil(w / cell)), max(1, math.ceil(h / cell))
    cw, ch = w / cols, h / rows
    pts = [[(c * cw + (0 if c in (0, cols) else (rnd.random() - .5) * cw * .7),
             r * ch + (0 if r in (0, rows) else (rnd.random() - .5) * ch * .7))
            for c in range(cols + 1)] for r in range(rows + 1)]
    tris = []

    def add(a, b, c):
        cx, cy = (a[0] + b[0] + c[0]) / 3, (a[1] + b[1] + c[1]) / 3
        col = shade(grad(cx / w * .65 + cy / h * .35), (rnd.random() - .5) * .28)
        tris.append(((a, b, c), tuple(int(round(v)) for v in col)))

    for r in range(rows):
        for c in range(cols):
            p00, p10, p01, p11 = pts[r][c], pts[r][c + 1], pts[r + 1][c], pts[r + 1][c + 1]
            if rnd.random() < .5:
                add(p00, p10, p11); add(p00, p11, p01)
            else:
                add(p00, p10, p01); add(p10, p11, p01)
    return tris


def mesh_image(size, cell, seed):
    S = 2  # supersample
    img = Image.new("RGB", (size * S, size * S))
    d = ImageDraw.Draw(img)
    for tri, col in mesh(size * S, size * S, cell * S, seed):
        d.polygon(tri, fill=col, outline=col)
    return img.resize((size, size), Image.LANCZOS)


def chamfer_mask(size, cut):
    S = 4
    m = Image.new("L", (size * S, size * S), 0)
    s, c = size * S, cut * S
    ImageDraw.Draw(m).polygon([(c, 0), (s - c, 0), (s, c), (s, s - c), (s - c, s), (c, s), (0, s - c), (0, c)], fill=255)
    return m.resize((size, size), Image.LANCZOS)


def avatar_square(size):
    im = Image.open(AVATAR).convert("RGB")
    side = min(im.size)
    im = im.crop(((im.width - side) // 2, 0, (im.width - side) // 2 + side, side))
    return im.resize((size, size), Image.LANCZOS)


def framed_avatar(size, cut_ratio=.23, border=.035):
    """Avatar in a chamfered frame with a cyan->purple facet border."""
    frame = mesh_image(size, size // 4, 99)
    frame = Image.blend(frame, Image.new("RGB", (size, size), (0x22, 0xC3, 0xD6)), .35)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cut = int(size * cut_ratio)
    out.paste(frame, (0, 0), chamfer_mask(size, cut))
    b = int(size * border)
    inner = size - 2 * b
    out.paste(avatar_square(inner), (b, b), chamfer_mask(inner, max(1, cut - b)))
    return out


def launcher_layers(px):
    """px = adaptive layer size (108dp)."""
    bg = mesh_image(px, int(px / 6), 5)
    fg = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    a = int(px * 60 / 108)
    fa = framed_avatar(a)
    fg.paste(fa, ((px - a) // 2, (px - a) // 2), fa)
    # drop shadow for depth
    sh = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    sh.paste((0, 0, 0, 110), ((px - a) // 2, (px - a) // 2 + max(1, px // 60)), chamfer_mask(a, int(a * .23)))
    sh = sh.filter(ImageFilter.GaussianBlur(px / 70))
    fg = Image.alpha_composite(sh, fg)
    return bg.convert("RGBA"), fg


def mono_layer(px):
    S = 4
    big = px * S
    im = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = cy = big / 2
    R = big * 24 / 108
    hexa = lambda r: [(cx + r * math.cos(math.radians(60 * i - 30)), cy + r * math.sin(math.radians(60 * i - 30))) for i in range(6)]
    d.polygon(hexa(R), fill=(255, 255, 255, 255))
    d.polygon(hexa(R * .72), fill=(0, 0, 0, 0))
    # faceted "C" opening: inner triangle
    t = R * .38
    d.polygon([(cx - t, cy), (cx + t * .9, cy - t * 1.05), (cx + t * .9, cy + t * 1.05)], fill=(255, 255, 255, 255))
    return im.resize((px, px), Image.LANCZOS)


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)


# ---- launcher icons -------------------------------------------------------
dens = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
for name, k in dens.items():
    d = os.path.join(RES, f"mipmap-{name}")
    layer = int(108 * k)
    bg, fg = launcher_layers(layer)
    save(bg.convert("RGB"), os.path.join(d, "ic_launcher_background.png"))
    save(fg, os.path.join(d, "ic_launcher_foreground.png"))
    save(mono_layer(layer), os.path.join(d, "ic_launcher_monochrome.png"))
    legacy = int(48 * k)
    comp = Image.alpha_composite(bg, fg).resize((int(layer * 72 / 108 * 1.0), int(layer * 72 / 108)), Image.LANCZOS) if False else None
    full = Image.alpha_composite(bg, fg)
    crop = full.crop((int(layer * 18 / 108), int(layer * 18 / 108), int(layer * 90 / 108), int(layer * 90 / 108))).resize((legacy, legacy), Image.LANCZOS)
    sq = Image.new("RGBA", (legacy, legacy), (0, 0, 0, 0))
    sq.paste(crop, (0, 0), chamfer_mask(legacy, max(2, legacy // 6)))
    save(sq, os.path.join(d, "ic_launcher.png"))
    rm = Image.new("L", (legacy * 4, legacy * 4), 0)
    ImageDraw.Draw(rm).ellipse((0, 0, legacy * 4 - 1, legacy * 4 - 1), fill=255)
    rm = rm.resize((legacy, legacy), Image.LANCZOS)
    rnd = Image.new("RGBA", (legacy, legacy), (0, 0, 0, 0))
    rnd.paste(crop, (0, 0), rm)
    save(rnd, os.path.join(d, "ic_launcher_round.png"))

# ---- in-app avatar --------------------------------------------------------
av = avatar_square(512)
os.makedirs(os.path.join(RES, "drawable-nodpi"), exist_ok=True)
av.save(os.path.join(RES, "drawable-nodpi", "cyide_avatar.webp"), "WEBP", quality=90, method=6)
# Play-store style preview (not packaged)
bg, fg = launcher_layers(512)
Image.alpha_composite(bg, fg).save(os.path.join(os.path.dirname(__file__), "icon_preview.png"))


# ---- low-poly vector drawables -------------------------------------------
def vector(path, w, h, cell, seed):
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             f'<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             f'    android:width="{w}dp" android:height="{h}dp"',
             f'    android:viewportWidth="{w}" android:viewportHeight="{h}">']
    for (a, b, c), col in mesh(w, h, cell, seed):
        pd = "M%.1f,%.1fL%.1f,%.1fL%.1f,%.1fZ" % (a + b + c)
        lines.append('    <path android:fillColor="#%02X%02X%02X" android:strokeColor="#%02X%02X%02X" android:strokeWidth="0.4" android:pathData="%s"/>' % (col + col + (pd,)))
    lines.append('</vector>')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w").write("\n".join(lines) + "\n")


vector(os.path.join(RES, "drawable", "bg_lowpoly_header.xml"), 320, 180, 40, 11)
vector(os.path.join(RES, "drawable", "bg_lowpoly_toolbar.xml"), 360, 56, 28, 3)
print("ok")
