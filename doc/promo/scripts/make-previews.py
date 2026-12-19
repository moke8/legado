#!/usr/bin/env python3
"""Regenerate the 720x900 JPG previews used by index.html."""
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
