#!/usr/bin/env python3
"""Regenerate the 720px-wide JPG previews used by the promo docs."""
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parent.parent
RENDERS = ROOT / "renders"

for scene in ("reading", "shelf", "discover", "music"):
    image = Image.open(RENDERS / f"promo-{scene}.png").convert("RGB")
    image.resize((720, 900), Image.Resampling.LANCZOS).save(
        RENDERS / f"preview-{scene}.jpg", quality=88, optimize=True
    )
    print(f"wrote renders/preview-{scene}.jpg")

image = Image.open(RENDERS / "promo-fourfold.png").convert("RGB")
image.resize((720, 960), Image.Resampling.LANCZOS).save(
    RENDERS / "preview-fourfold.jpg", quality=88, optimize=True
)
print("wrote renders/preview-fourfold.jpg")

image = Image.open(RENDERS / "promo-turbo.png").convert("RGB")
image.resize((720, 960), Image.Resampling.LANCZOS).save(
    RENDERS / "preview-turbo.jpg", quality=88, optimize=True
)
print("wrote renders/preview-turbo.jpg")
