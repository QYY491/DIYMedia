"""Generate the module icons from one source PNG.

Usage: python make_icon.py <source.png> [preview.png]

Legacy ic_launcher.png (48..192 px) stays as a fallback, and an adaptive icon is generated so
launchers never draw the artwork on a white plate: a 108dp foreground canvas that holds the
artwork at ~78dp (so its rounded corners always sit under the launcher mask) plus a 108dp
full-bleed blurred background built from the artwork itself.
"""
import os
import sys

from PIL import Image

LEGACY = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

# 108dp adaptive-icon layers per density.
ADAPTIVE = {
    "mipmap-mdpi": 108,
    "mipmap-hdpi": 162,
    "mipmap-xhdpi": 216,
    "mipmap-xxhdpi": 324,
    "mipmap-xxxhdpi": 432,
}

# Fraction of the 108dp canvas covered by the artwork on the foreground layer.
FOREGROUND_SCALE = 78.0 / 108.0

ADAPTIVE_XML = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
"""


def square_artwork(source: str) -> Image.Image:
    """The visible artwork (alpha >= 128), stretched to a perfect square with alpha intact."""
    image = Image.open(source).convert("RGBA")
    solid = image.getchannel("A").point(lambda a: 255 if a >= 128 else 0)
    box = solid.getbbox()
    if box:
        image = image.crop(box)
    side = max(image.size)
    return image.resize((side, side), Image.LANCZOS)


def flat_square(art: Image.Image):
    """Same artwork with the transparent rounded corners filled by its own edge colour.

    The launcher mask then cuts a clean shape out of a full-bleed image, so no white plate and
    no seam between layers can appear. Returns the square image and the fill colour.
    """
    small = art.resize((96, 96), Image.LANCZOS)
    pixels = small.load()
    opaque = [(x, y) for y in range(96) for x in range(96) if pixels[x, y][3] >= 220]
    xs = [p[0] for p in opaque]
    ys = [p[1] for p in opaque]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    # Only the outer rim of the artwork: the plate colour must match the rounded-square edge,
    # not the white graphics in the middle.
    ring = [pixels[x, y] for (x, y) in opaque
            if x <= x0 + 2 or x >= x1 - 2 or y <= y0 + 2 or y >= y1 - 2]
    fill = tuple(sum(c[i] for c in ring) // len(ring) for i in range(3))
    base = Image.new("RGB", art.size, fill)
    base.paste(art.convert("RGB"), (0, 0), art)
    return base, fill


def foreground(flat: Image.Image, size: int) -> Image.Image:
    inner = max(1, round(size * FOREGROUND_SCALE))
    scaled = flat.resize((inner, inner), Image.LANCZOS).convert("RGBA")
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    offset = (size - inner) // 2
    canvas.paste(scaled, (offset, offset))
    return canvas


def background(fill, size: int) -> Image.Image:
    """Plain blue plate behind the foreground: never visible under a mask, but keeps the
    108dp canvas filled when a surface draws the adaptive icon unmasked."""
    return Image.new("RGBA", (size, size), fill + (255,))


def preview(fg: Image.Image, bg: Image.Image, path: str) -> None:
    """Compose the layers under the launcher mask: the visible viewport is the central 72dp of
    the 108dp canvas (a squircle here), exactly how an adaptive icon is shown."""
    size = fg.width
    from PIL import ImageDraw

    viewport = round(size * 72.0 / 108.0)
    offset = (size - viewport) // 2
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (offset, offset, offset + viewport - 1, offset + viewport - 1),
        radius=int(viewport * 0.26), fill=255)
    combined = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    combined.paste(bg, (0, 0))
    combined.alpha_composite(fg)
    out = Image.new("RGBA", (viewport, viewport), (0, 0, 0, 0))
    out.paste(combined.crop((offset, offset, offset + viewport, offset + viewport)),
              (0, 0), mask.crop((offset, offset, offset + viewport, offset + viewport)))
    out.save(path, format="PNG")
    print(f"preview -> {path}")


def main(source: str) -> None:
    res = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir, "app", "src", "main", "res")
    art = square_artwork(source)
    flat, fill = flat_square(art)

    for folder, size in LEGACY.items():
        target_dir = os.path.join(res, folder)
        os.makedirs(target_dir, exist_ok=True)
        flat.resize((size, size), Image.LANCZOS).save(
            os.path.join(target_dir, "ic_launcher.png"), format="PNG", optimize=True)
        print(f"{folder}: legacy {size}x{size}")

    for folder, size in ADAPTIVE.items():
        target_dir = os.path.join(res, folder)
        os.makedirs(target_dir, exist_ok=True)
        foreground(flat, size).save(
            os.path.join(target_dir, "ic_launcher_foreground.png"), format="PNG", optimize=True)
        background(fill, size).save(
            os.path.join(target_dir, "ic_launcher_background.png"), format="PNG", optimize=True)
        print(f"{folder}: adaptive layers {size}x{size}")

    anydpi = os.path.join(res, "mipmap-anydpi-v26")
    os.makedirs(anydpi, exist_ok=True)
    with open(os.path.join(anydpi, "ic_launcher.xml"), "w", encoding="utf-8") as handle:
        handle.write(ADAPTIVE_XML)

    if len(sys.argv) > 2:
        size = ADAPTIVE["mipmap-xxxhdpi"]
        preview(foreground(flat, size), background(fill, size), sys.argv[2])


if __name__ == "__main__":
    main(sys.argv[1])
