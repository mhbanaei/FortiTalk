"""Render the FortiTalk launcher icon to PNG.

The vector layers in app/src/main/res/drawable are the source of truth for the
adaptive icon; this script draws the same geometry with Pillow so that legacy
mipmap densities, the round variant and the store listing icon match it.

Geometry is expressed on the 108 x 108 adaptive-icon viewport and mirrors
ic_launcher_foreground.xml / ic_launcher_background.xml.
"""

from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw

# --- palette (matches docs/branding and ui/Components.kt) ---------------
LAPIS_TOP = (49, 87, 214)     # #3157D6
LAPIS_MID = (30, 58, 138)     # #1E3A8A
LAPIS_BOTTOM = (14, 22, 56)   # #0E1638
GOLD = (232, 199, 102)        # #E8C766
GOLD_DARK = (201, 162, 39)    # #C9A227
TURQUOISE = (46, 196, 182)    # #2EC4B6
CLEAR = (0, 0, 0, 0)

SUPERSAMPLE = 4


def bubble_outline() -> list[tuple[float, float]]:
    """Vertex list of the castellated speech bubble in viewport units."""
    pts: list[tuple[float, float]] = [
        (32, 44),
        (34, 44), (34, 34), (43, 34), (43, 44),
        (49, 44), (49, 34), (58, 34), (58, 44),
        (64, 44), (64, 34), (73, 34), (73, 44),
        (76, 44),
        (76, 64),
    ]
    # bottom-right corner: centre (68,64), 0deg -> 90deg
    for i in range(1, 25):
        a = math.radians(90 * i / 24)
        pts.append((68 + 8 * math.cos(a), 64 + 8 * math.sin(a)))
    pts += [(56, 72), (46, 81), (46, 72), (40, 72)]
    # bottom-left corner: centre (40,64), 90deg -> 180deg
    for i in range(1, 25):
        a = math.radians(90 + 90 * i / 24)
        pts.append((40 + 8 * math.cos(a), 64 + 8 * math.sin(a)))
    return pts


BARS = [(43.5, 53, 48.5, 63), (51.5, 49, 56.5, 67), (59.5, 53, 64.5, 63)]


def background_layer(size: int) -> Image.Image:
    """Diagonal lapis gradient, matching ic_launcher_background.xml."""
    grad = Image.new("RGB", (size, size))
    px = grad.load()
    denom = 2 * (size - 1)
    for y in range(size):
        for x in range(size):
            t = (x + y) / denom
            if t < 0.5:
                a, b, u = LAPIS_TOP, LAPIS_MID, t / 0.5
            else:
                a, b, u = LAPIS_MID, LAPIS_BOTTOM, (t - 0.5) / 0.5
            px[x, y] = tuple(round(a[i] + (b[i] - a[i]) * u) for i in range(3))
    return grad.convert("RGBA")


def rounded_rect_mask(size: int, radius: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    return mask


def circle_mask(size: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
    return mask


def draw_mark(size: int, content_ratio: float) -> Image.Image:
    """Draw the fort/bubble mark, centred, filling `content_ratio` of the canvas."""
    big = size * SUPERSAMPLE
    layer = Image.new("RGBA", (big, big), CLEAR)
    draw = ImageDraw.Draw(layer)

    # The mark's own bounding box in viewport units, so scaling is exact.
    span = big * content_ratio
    mark_w, mark_h = 44.0, 47.0  # x 32..76, y 34..81
    scale = min(span / mark_w, span / mark_h)
    cx, cy = 54.0, 57.5
    ox = big / 2 - cx * scale
    oy = big / 2 - cy * scale

    def tx(points):
        return [((x * scale) + ox, (y * scale) + oy) for x, y in points]

    draw.polygon(tx(bubble_outline()), fill=GOLD)
    for x0, y0, x1, y1 in BARS:
        draw.rounded_rectangle(
            [x0 * scale + ox, y0 * scale + oy, x1 * scale + ox, y1 * scale + oy],
            radius=1.2 * scale,
            fill=TURQUOISE,
        )
    return layer.resize((size, size), Image.LANCZOS)


def compose(size: int, shape: str, content_ratio: float = 0.86, ring: bool = False) -> Image.Image:
    base = background_layer(size)
    if shape == "circle":
        mask = circle_mask(size)
    elif shape == "rounded":
        mask = rounded_rect_mask(size, radius=round(size * 0.18))
    else:
        mask = None

    canvas = Image.new("RGBA", (size, size), CLEAR)
    canvas.paste(base, (0, 0), mask)
    canvas.alpha_composite(draw_mark(size, content_ratio))
    if ring and mask is not None:
        outline = Image.new("RGBA", (size, size), CLEAR)
        ImageDraw.Draw(outline).rounded_rectangle(
            (1, 1, size - 2, size - 2),
            radius=round(size * 0.18),
            outline=GOLD_DARK + (255,),
            width=max(1, size // 48),
        )
        canvas.alpha_composite(Image.composite(outline, Image.new("RGBA", (size, size), CLEAR), mask))
    return canvas


def main() -> None:
    repo = Path(__file__).resolve().parents[1]
    res = repo / "app" / "src" / "main" / "res"
    out_dir = repo / "docs" / "branding"
    out_dir.mkdir(parents=True, exist_ok=True)

    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, size in densities.items():
        target = res / f"mipmap-{name}"
        target.mkdir(parents=True, exist_ok=True)
        compose(size, "rounded", ring=True).save(target / "ic_launcher.png")
        compose(size, "circle", ring=True).save(target / "ic_launcher_round.png")

    compose(512, "none", content_ratio=0.78).save(out_dir / "icon-512.png")
    compose(512, "circle", content_ratio=0.78).save(out_dir / "icon-512-round.png")
    compose(432, "rounded", ring=True, content_ratio=0.72).save(out_dir / "icon-adaptive-preview.png")

    # Contact sheet: full-size shapes plus the mark at real launcher sizes.
    sheet = Image.new("RGBA", (880, 220), (18, 16, 12, 255))
    sheet.alpha_composite(compose(160, "circle", ring=True), (24, 30))
    sheet.alpha_composite(compose(160, "rounded", ring=True), (208, 30))
    sheet.alpha_composite(compose(160, "none"), (392, 30))
    for i, d in enumerate([24, 36, 48, 72]):
        tile = compose(d, "rounded", ring=True)
        box = Image.new("RGBA", (88, 88), CLEAR)
        box.alpha_composite(tile, ((88 - d) // 2, (88 - d) // 2))
        sheet.alpha_composite(box, (600 + i * 68, 66))
    sheet.save(out_dir / "icon-contact-sheet.png")
    print("wrote icons to", res, "and", out_dir)


if __name__ == "__main__":
    main()
