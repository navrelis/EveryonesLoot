#!/usr/bin/env python3
"""Everyone's Loot title logo, mod icon and pack icons, in the ringglow style.

    py art/make_logo.py

Needs Pillow and the ringglow skill (RINGGLOW_SCRIPTS overrides where its scripts are). The icon is
drawn from the mod's own sealed chest sheet, read at run time. Everything is nearest neighbour.
"""
import glob, os, shutil, sys, tempfile
from PIL import Image

sys.path.insert(0, os.environ.get('RINGGLOW_SCRIPTS', os.path.expanduser('~/.claude/skills/ringglow/scripts')))
import frame, textured as tx, title  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HUE = '#18cdbb'     # the teal of the seal gem: backdrop and first title line
EDGE = '#1c0f0b'

sheet = Image.open(glob.glob(os.path.join(ROOT, 'common/src/main/resources/assets/*/textures/chest.png'))[0]).convert('RGBA')


def face(x, y, w, h):
    im = sheet.crop((x, y, x + w, y + h)).transpose(Image.FLIP_TOP_BOTTOM)  # chest sheets are stored upside down
    return lambda a, b: im.getpixel((min(w - 1, a), min(h - 1, b)))


def flat(c):
    return lambda a, b: c


brass = (216, 173, 56, 255)
boxes = [
    tx.Box(0, 0, 0, 14, 14, 10, flat((27, 19, 25, 255)), face(42, 33, 14, 10), face(28, 33, 14, 10), edge=EDGE),
    tx.Box(0, 0, 10, 14, 14, 5, face(28, 0, 14, 14), face(42, 14, 14, 5), face(28, 14, 14, 5), edge=EDGE),
    tx.Box(6, 14, 7, 2, 1, 4, flat(brass), face(1, 1, 2, 4), face(0, 1, 1, 4), edge=EDGE),
]


def path(p):
    return os.path.join(ROOT, p)


with tempfile.TemporaryDirectory() as tmp:
    frame.SIZES = frame.SIZES + [('logo_native.png', 32, 32, 1)]
    tx.write(tmp, boxes, HUE)
    im = {f: Image.open(os.path.join(tmp, f)).convert('RGBA') for f, *_ in frame.SIZES}
    if '--sheet' in sys.argv:
        for f in im:
            shutil.copy(os.path.join(tmp, f), sys.argv[sys.argv.index('--sheet') + 1])

up = lambda i, k: i.resize((i.width * k, i.height * k), Image.NEAREST)  # noqa: E731
out = {
    'art/logo/title.png': title.title([("EVERYONE'S", HUE), ('LOOT', title.GOLD, 1.3)]),
    'art/logo/logo_native.png': im['logo_native.png'],
    'art/logo/logo_512.png': up(im['icon_64.png'], 8),
    'fabric/src/main/resources/icon.png': up(im['icon_64.png'], 2),
    'neoforge/src/main/resources/icon.png': up(im['icon_64.png'], 4),
    'datapacks/lootr_no_advancements/pack.png': im['icon_64.png'],
    'datapacks/lootr_no_suspicious_blocks/pack.png': im['icon_64.png'],
}
for p, i in out.items():
    i.save(path(p))
    print(p, i.size)
