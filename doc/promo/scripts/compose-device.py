#!/usr/bin/env python3
"""Composite the H5 screen plates into the official RP DUO product render.

The official render is used only as the photoreal device base. All app pixels
come from the H5 screens rendered by render-screens.cjs.

Run from legado/doc/promo:
    PYTHONPATH=.../pillow:.../numpy python3 scripts/compose-device.py
"""
from collections import deque
from pathlib import Path
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter


ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets" / "device"
SOURCE = ASSETS / "official-render.webp"
SCREEN_DIR = ASSETS / "screens"
OUT_DIR = ASSETS

# Device-only crop of the 1200x1200 official render. The source logo and
# marketing copy are outside this crop and are intentionally discarded.
CROP = (250, 150, 1080, 930)
SCALE = 2

# Screen glass quads in the coordinate space of the original 1200x1200 render.
# Top: 16:9 panel. Bottom: 4:3 panel. They sit on the inner glass just inside
# the grey bezel, so a 1-2px black edge remains as the screen border.
QUADS = {
    # Fitted to the edges of the active 16:9 glass in the official render.
    "top": [(344.1, 407.5), (659.6, 248.8), (723.9, 456.2), (418.1, 623.1)],
    # Fitted to the active 4:3 display edge. The right/left edges run much
    # steeper than they do in the old outer-bezel estimate; keeping them
    # parallel to the base's depth vanishing point avoids a twisted screen.
    # Pulled 12px inward from the fitted active-display corners: the two top
    # corners also move down, the two lower corners move only toward the
    # horizontal center. This leaves the whole lower UI safely inside the
    # rounded glass instead of touching the bezel at its corners.
    "bottom": [(506.6, 683.4), (712.9, 548.1), (873.2, 662.0), (666.5, 799.7)],
}
# The original content covers the full active display. The lower UI plate is
# mapped onto the inset QUADS["bottom"] above, and the strip between the two is
# rebuilt as bezel from the surrounding grey frame instead of revealing the
# old orange wallpaper.
CLEAN_QUADS = {
    "top": QUADS["top"],
    "bottom": [(494.6, 671.4), (724.9, 536.1), (885.2, 662.0), (654.5, 799.7)],
}
SCENES = ["reading", "shelf", "discover", "music"]


def cutout_mask(rgb: Image.Image, threshold: int = 245) -> Image.Image:
    """Remove the white studio background connected to the crop border."""
    arr = np.asarray(rgb)
    cand = arr.min(axis=2) >= threshold
    h, w = cand.shape
    bg = np.zeros((h, w), dtype=bool)
    queue = deque()

    def seed(y, x):
        if cand[y, x] and not bg[y, x]:
            bg[y, x] = True
            queue.append((y, x))

    for x in range(w):
        seed(0, x)
        seed(h - 1, x)
    for y in range(h):
        seed(y, 0)
        seed(y, w - 1)

    while queue:
        y, x = queue.popleft()
        if y > 0 and cand[y - 1, x] and not bg[y - 1, x]:
            bg[y - 1, x] = True
            queue.append((y - 1, x))
        if y < h - 1 and cand[y + 1, x] and not bg[y + 1, x]:
            bg[y + 1, x] = True
            queue.append((y + 1, x))
        if x > 0 and cand[y, x - 1] and not bg[y, x - 1]:
            bg[y, x - 1] = True
            queue.append((y, x - 1))
        if x < w - 1 and cand[y, x + 1] and not bg[y, x + 1]:
            bg[y, x + 1] = True
            queue.append((y, x + 1))

    alpha = Image.fromarray(((~bg) * 255).astype(np.uint8), "L")
    # The official render is antialiased against white. A tiny erosion and
    # feather gets rid of the light halo when the device sits on a dark poster.
    alpha = alpha.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.55))
    return alpha


def homography(src, dst):
    a = []
    b = []
    for (x, y), (u, v) in zip(src, dst):
        a.append([x, y, 1, 0, 0, 0, -u * x, -u * y])
        b.append(u)
        a.append([0, 0, 0, x, y, 1, -v * x, -v * y])
        b.append(v)
    h = np.linalg.solve(np.asarray(a, dtype=float), np.asarray(b, dtype=float))
    return np.asarray([[h[0], h[1], h[2]], [h[3], h[4], h[5]], [h[6], h[7], 1.0]])


def rel_points(points):
    ox, oy = CROP[0], CROP[1]
    return [((x - ox) * SCALE, (y - oy) * SCALE) for x, y in points]


def extend_bezel(rgb, mask):
    """Diffuse the bezel colours inward across the screen mask.

    The unknown pixels take their value from the frame just outside the mask,
    so the removed lower screen turns into a continuous grey bezel. Only the
    outer strip is visible; the inset UI covers the middle of the mask.
    """
    arr = np.asarray(rgb).astype(np.float32)
    unknown = np.asarray(mask) > 0
    known = ~unknown
    arr[unknown] = arr[known].mean(axis=0)
    for _ in range(600):
        padded = np.pad(arr, ((1, 1), (1, 1), (0, 0)), mode="edge")
        avg = (
            padded[:-2, 1:-1]
            + padded[2:, 1:-1]
            + padded[1:-1, :-2]
            + padded[1:-1, 2:]
        ) * 0.25
        arr[unknown] = avg[unknown]
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB")


def build_base():
    source = Image.open(SOURCE).convert("RGB")
    cropped = source.crop(CROP)
    alpha = cutout_mask(cropped)
    rgb = cropped.copy()

    # Remove the old screen content before upscaling.
    draw = ImageDraw.Draw(rgb)
    top_pts = [(x - CROP[0], y - CROP[1]) for x, y in CLEAN_QUADS["top"]]
    draw.polygon(top_pts, fill=(3, 4, 6))
    # A centred stroke grows the dark backing a few pixels outside the quad.
    # Without it a trace of the old orange wallpaper can survive at the
    # bottom-left of the upper panel. The expanded part reads as the black
    # inner border of the display.
    draw.line(top_pts + [top_pts[0]], fill=(3, 4, 6), width=5, joint="curve")

    bottom_pts = [(x - CROP[0], y - CROP[1]) for x, y in CLEAN_QUADS["bottom"]]
    bottom_mask = Image.new("L", rgb.size, 0)
    ImageDraw.Draw(bottom_mask).polygon(bottom_pts, fill=255)
    rgb = extend_bezel(rgb, bottom_mask)

    rgb = rgb.resize((rgb.width * SCALE, rgb.height * SCALE), Image.Resampling.LANCZOS)
    alpha = alpha.resize((alpha.width * SCALE, alpha.height * SCALE), Image.Resampling.LANCZOS)
    rgb = rgb.filter(ImageFilter.UnsharpMask(radius=1.25, percent=65, threshold=2))
    base = rgb.convert("RGBA")
    base.putalpha(alpha)
    return base


def paste_screen(base: Image.Image, plate_path: Path, dest_quad, seed: str):
    plate = Image.open(plate_path).convert("RGB")
    sw, sh = plate.size
    src = [(0, 0), (sw, 0), (sw, sh), (0, sh)]
    dst = rel_points(dest_quad)
    h = homography(src, dst)
    hinv = np.linalg.inv(h)
    coeffs = (
        hinv[0, 0], hinv[0, 1], hinv[0, 2],
        hinv[1, 0], hinv[1, 1], hinv[1, 2],
        hinv[2, 0], hinv[2, 1],
    )
    warped = plate.transform(base.size, Image.Transform.PERSPECTIVE, coeffs, Image.Resampling.BICUBIC, fillcolor=(3, 4, 6))

    mask = Image.new("L", base.size, 0)
    md = ImageDraw.Draw(mask)
    md.polygon(dst, fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(0.35))
    base.paste(warped, (0, 0), mask)

    # A whisper of glass: a diagonal highlight clipped to the screen.
    glass = Image.new("RGBA", base.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glass)
    xs = [p[0] for p in dst]
    ys = [p[1] for p in dst]
    x0, x1 = min(xs), max(xs)
    y0, y1 = min(ys), max(ys)
    gd.polygon(
        [(x0, y0 + (y1 - y0) * 0.08), (x0 + (x1 - x0) * 0.42, y0), (x0 + (x1 - x0) * 0.2, y1), (x0, y1)],
        fill=(255, 255, 255, 15),
    )
    glass = glass.filter(ImageFilter.GaussianBlur(max(4, base.width * 0.006)))
    base.alpha_composite(Image.composite(glass, Image.new("RGBA", base.size, (0, 0, 0, 0)), mask))


def main():
    base = build_base()
    alpha = base.getchannel("A")
    bbox = alpha.getbbox()
    pad = 18
    x0 = max(0, bbox[0] - pad)
    y0 = max(0, bbox[1] - pad)
    x1 = min(base.width, bbox[2] + pad)
    y1 = min(base.height, bbox[3] + pad)

    requested = [s for s in sys.argv[1:] if s in SCENES]
    for scene in requested or SCENES:
        device = base.copy()
        paste_screen(device, SCREEN_DIR / f"{scene}-top.png", QUADS["top"], f"{scene}-top")
        paste_screen(device, SCREEN_DIR / f"{scene}-bottom.png", QUADS["bottom"], f"{scene}-bottom")
        device = device.crop((x0, y0, x1, y1))
        out = OUT_DIR / f"rpduo-{scene}.png"
        device.save(out, optimize=True)
        print(f"wrote {out.relative_to(ROOT)} {device.size}")


if __name__ == "__main__":
    main()
