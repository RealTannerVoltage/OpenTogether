"""Generate the Windows .ico files from the official Android launcher icon.

Usage: python packaging/nsis/make_icons.py [--src PNG] [--out DIR]

The app icon lives with the Android app, in androidApp/src/main/res/. Android
wants .png, Windows installers want .ico, so somebody has to do the math. This
is somebody, and it is a script.

Writes three icons into --out:
  icon.ico            the plain app icon (shortcuts, add/remove programs)
  installer-icon.ico  app icon with an install-arrow badge (placeholder for
                      the real install graphic, swap via /DINSTALLER_ICON=...)
  uninstall-icon.ico  app icon with a trash can badge (the uninstaller)
"""

import argparse
from pathlib import Path

from PIL import Image, ImageDraw

SIZES = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
DEFAULT_SRC = "androidApp/src/main/res/mipmap-xxxhdpi/ic_launcher.png"
SIZE = 256
WHITE = (255, 255, 255, 255)
INSTALL_BLUE = (25, 118, 210, 255)
TRASH_GRAY = (69, 90, 100, 255)


def _new_badge(fill):
    scale = 4
    badge_d = int(SIZE * 0.40)
    pos = SIZE - badge_d - 10
    overlay = Image.new("RGBA", (SIZE * scale, SIZE * scale), (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    x0 = pos * scale
    x1 = (pos + badge_d) * scale
    draw.ellipse([x0, x0, x1, x1], fill=fill, outline=WHITE, width=4 * scale)
    return overlay, draw, x0, badge_d * scale


def _finish_badge(overlay, base):
    overlay = overlay.resize((SIZE, SIZE), Image.LANCZOS)
    badged = base.resize((SIZE, SIZE), Image.LANCZOS)
    badged.alpha_composite(overlay, (0, 0))
    return badged


def add_install_badge(base: Image.Image) -> Image.Image:
    overlay, draw, x0, bd = _new_badge(INSTALL_BLUE)
    cx = x0 + bd // 2
    top = x0
    shaft_w = int(bd * 0.16)
    draw.rectangle([cx - shaft_w // 2, top + int(bd * 0.20),
                    cx + shaft_w // 2, top + int(bd * 0.52)], fill=WHITE)
    head_half = int(bd * 0.22)
    draw.polygon([(cx - head_half, top + int(bd * 0.48)),
                  (cx + head_half, top + int(bd * 0.48)),
                  (cx, top + int(bd * 0.72))], fill=WHITE)
    tray_w = int(bd * 0.07)
    draw.arc([cx - int(bd * 0.30), top + int(bd * 0.52),
              cx + int(bd * 0.30), top + int(bd * 0.92)],
             start=0, end=180, fill=WHITE, width=tray_w)
    return _finish_badge(overlay, base)


def add_trash_badge(base: Image.Image) -> Image.Image:
    overlay, draw, x0, bd = _new_badge(TRASH_GRAY)
    cx = x0 + bd // 2
    top = x0
    draw.rectangle([cx - int(bd * 0.08), top + int(bd * 0.20),
                    cx + int(bd * 0.08), top + int(bd * 0.28)], fill=WHITE)
    draw.rectangle([cx - int(bd * 0.24), top + int(bd * 0.28),
                    cx + int(bd * 0.24), top + int(bd * 0.36)], fill=WHITE)
    draw.polygon([(cx - int(bd * 0.19), top + int(bd * 0.40)),
                  (cx + int(bd * 0.19), top + int(bd * 0.40)),
                  (cx + int(bd * 0.14), top + int(bd * 0.80)),
                  (cx - int(bd * 0.14), top + int(bd * 0.80))], fill=WHITE)
    for fx in (-0.07, 0.0, 0.07):
        x = cx + int(bd * fx)
        draw.line([x, top + int(bd * 0.46), x, top + int(bd * 0.74)],
                  fill=TRASH_GRAY, width=max(1, int(bd * 0.03)))
    return _finish_badge(overlay, base)


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--src", default=DEFAULT_SRC,
                        help="Android launcher icon PNG to use as the source")
    parser.add_argument("--out", default="packaging/nsis",
                        help="directory to write the .ico files into")
    args = parser.parse_args()

    out_dir = Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)

    base = Image.open(args.src).convert("RGBA")
    base.save(out_dir / "icon.ico", sizes=SIZES)
    add_install_badge(base).save(out_dir / "installer-icon.ico", sizes=SIZES)
    add_trash_badge(base).save(out_dir / "uninstall-icon.ico", sizes=SIZES)
    print(f"wrote icon.ico, installer-icon.ico, uninstall-icon.ico in {out_dir} from {args.src}")


if __name__ == "__main__":
    main()
