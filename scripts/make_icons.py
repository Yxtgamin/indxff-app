#!/usr/bin/env python3
"""
Generates every icon size from YOUR logo. The logo is only resized, never redrawn.

Usage (from the project root):
    pip install pillow
    python3 scripts/make_icons.py [path/to/logo.png] [path/to/admin_logo.png]

If no path is given it reads core/src/main/res/drawable-nodpi/app_logo.png
(and admin_logo.png next to it; if that is missing, the user logo is reused).
"""
import os, sys
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CORE_RES = os.path.join(ROOT, "core/src/main/res")
ADMIN_RES = os.path.join(ROOT, "app-admin/src/main/res")
BG = (11, 18, 32, 255)  # keep equal to ic_launcher_background in colors.xml
DENS = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

def load(p):
    im = Image.open(p).convert("RGBA")
    if im.width != im.height or im.width < 512:
        print(f"WARNING: {p} should be square and at least 512x512 (is {im.width}x{im.height}).")
    return im

def legacy(logo, px, round_):
    base = Image.new("RGBA", (px, px), BG)
    m = int(px * 0.10)
    l = logo.resize((px - 2 * m, px - 2 * m), Image.LANCZOS)
    base.alpha_composite(l, (m, m))
    if round_:
        mask = Image.new("L", (px, px), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, px - 1, px - 1), fill=255)
        out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        out.paste(base, (0, 0), mask)
        return out
    return base

def silhouette(logo, px):
    """White silhouette for the notification small icon (alpha only matters)."""
    l = logo.resize((px, px), Image.LANCZOS)
    a = l.getchannel("A")
    lo, hi = a.getextrema()
    if lo == hi:  # logo has no transparency: use brightness as shape
        g = l.convert("L").point(lambda v: 255 if v > 110 else 0)
        a = g
    out = Image.new("RGBA", (px, px), (255, 255, 255, 0))
    out.putalpha(a)
    white = Image.new("RGBA", (px, px), (255, 255, 255, 255))
    white.putalpha(a)
    return white

def write_set(logo, res_dir, with_stat):
    for d, f in DENS.items():
        os.makedirs(f"{res_dir}/mipmap-{d}", exist_ok=True)
        px = int(48 * f)
        legacy(logo, px, False).save(f"{res_dir}/mipmap-{d}/ic_launcher.png")
        legacy(logo, px, True).save(f"{res_dir}/mipmap-{d}/ic_launcher_round.png")
        if with_stat:
            os.makedirs(f"{res_dir}/drawable-{d}", exist_ok=True)
            silhouette(logo, int(24 * f)).save(f"{res_dir}/drawable-{d}/ic_stat_notify.png")

def main():
    user_p = sys.argv[1] if len(sys.argv) > 1 else f"{CORE_RES}/drawable-nodpi/app_logo.png"
    admin_default = f"{CORE_RES}/drawable-nodpi/admin_logo.png"
    admin_p = sys.argv[2] if len(sys.argv) > 2 else (admin_default if os.path.exists(admin_default) else user_p)
    if not os.path.exists(user_p):
        sys.exit(f"Logo not found: {user_p}\nPut your logo at core/src/main/res/drawable-nodpi/app_logo.png")
    user, admin = load(user_p), load(admin_p)

    # user app + shared notification icon live in :core
    os.makedirs(f"{CORE_RES}/drawable-nodpi", exist_ok=True)
    user.save(f"{CORE_RES}/drawable-nodpi/app_logo.png")
    write_set(user, CORE_RES, with_stat=True)

    # admin app overrides the launcher icon only
    os.makedirs(f"{ADMIN_RES}/drawable-nodpi", exist_ok=True)
    os.makedirs(f"{ADMIN_RES}/drawable", exist_ok=True)
    admin.save(f"{ADMIN_RES}/drawable-nodpi/admin_logo.png")
    with open(f"{ADMIN_RES}/drawable/ic_launcher_foreground.xml", "w") as fh:
        fh.write('<?xml version="1.0" encoding="utf-8"?>\n'
                 '<inset xmlns:android="http://schemas.android.com/apk/res/android"\n'
                 '    android:drawable="@drawable/admin_logo"\n'
                 '    android:insetLeft="18%" android:insetTop="18%"\n'
                 '    android:insetRight="18%" android:insetBottom="18%" />\n')
    write_set(admin, ADMIN_RES, with_stat=False)
    print("Done. Icons generated for user and admin apps.")

if __name__ == "__main__":
    main()
