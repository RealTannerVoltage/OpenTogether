"""Generate the Windows .ico files from the official Android launcher icon.

Usage: python packaging/nsis/make_icons.py [--src PNG] [--out DIR]

The app icon lives with the Android app, in androidApp/src/main/res/. Android
wants .png, Windows installers want .ico, so somebody has to do the math. This
is somebody, and it is a script. The installer icon is the same icon with a
blue install-arrow badge in the bottom right corner as a placeholder; drop in
a real install graphic by passing --installer-icon when compiling makensis.
"""

import argparse
from pathlib import Path

from PIL import Image, ImageDraw

SIZES = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
DEFAULT_SRC = "androidApp/src/main/res/mipmap-xxxhdpi/ic_launcher.png"


def add_install_badge(base: Image.Image) -> Image.Image:
    scale = 4
    size = 256
    badge_d = int(size * 0.40)
    margin = 10
    pos = size - badge_d - margin

    overlay = Image.new("RGBA", (size * scale, size * scale), (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)

    x0, y0 = pos * scale, pos * scale
    x1, y1 = (pos + badge_d) * scale, (pos + badge_d) * scale
    cx = (x0 + x1) // 2

    draw.ellipse([x0, y0, x1, y1], fill=(25, 118, 210, 255),
                 outline=(255, 255, 255, 255), width=4 * scale)

    bd = badge_d * scale
    top = y0
    shaft_w = int(bd * 0.16)
    draw.rectangle([cx - shaft_w // 2, top + int(bd * 0.20),
                    cx + shaft_w // 2, top + int(bd * 0.52)], fill=(255, 255, 255, 255))

    head_half = int(bd * 0.22)
    draw.polygon([(cx - head_half, top + int(bd * 0.48)),
                  (cx + head_half, top + int(bd * 0.48)),
                  (cx, top + int(bd * 0.72))], fill=(255, 255, 255, 255))

    tray_w = int(bd * 0.07)
    draw.arc([cx - int(bd * 0.30), top + int(bd * 0.52),
              cx + int(bd * 0.30), top + int(bd * 0.92)],
             start=0, end=180, fill=(255, 255, 255, 255), width=tray_w)

    overlay = overlay.resize((size, size), Image.LANCZOS)
    badged = base.resize((size, size), Image.LANCZOS)
    badged.alpha_composite(overlay, (0, 0))
    return badged


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--src", default=DEFAULT_SRC,
                        help="Android launcher icon PNG to use as the source")
    parser.add_argument("--out", default="packaging/nsis",
                        help="directory to write icon.ico and installer-icon.ico into")
    args = parser.parse_args()

    out_dir = Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)

    base = Image.open(args.src).convert("RGBA")
    base.save(out_dir / "icon.ico", sizes=SIZES)
    add_install_badge(base).save(out_dir / "installer-icon.ico", sizes=SIZES)
    print(f"wrote {out_dir / 'icon.ico'} and {out_dir / 'installer-icon.ico'} from {args.src}")


if __name__ == "__main__":
    main()
