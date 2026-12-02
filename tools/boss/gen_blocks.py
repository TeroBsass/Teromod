"""Generates block/item/GUI textures for the abyssal temple. Run: python3 gen_blocks.py <resources/assets/teromod>"""
import sys, random, math
from PIL import Image, ImageDraw
A = sys.argv[1] if len(sys.argv) > 1 else '.'
random.seed(7)
def sh(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)
BASE = (34, 22, 52); VEIN = (150, 70, 220); DARK = (14, 9, 24); LIGHT = (66, 44, 98)

def bricks():
    im = Image.new('RGBA', (16, 16), sh(BASE, 1)); d = im.load()
    for y in range(16):
        for x in range(16):
            n = random.random()
            d[x, y] = sh(BASE, 0.85 + n * 0.35)
    for row in range(4):
        y = row * 4 + 3
        for x in range(16): d[x, y] = sh(DARK, 1)
        off = 0 if row % 2 == 0 else 4
        for x in (off, off + 8):
            for yy in range(row * 4, row * 4 + 3): d[x % 16, yy] = sh(DARK, 1)
    for y in range(16):
        for x in range(16):
            if d[x, y][:3] != DARK and (x % 8 < 7) and y % 4 == 0: d[x, y] = sh(LIGHT, 1.1)
    # glowing cracks
    for (x, y) in [(2, 1), (3, 2), (3, 1), (10, 5), (11, 5), (11, 6), (5, 9), (5, 10), (6, 10), (13, 13), (12, 12)]:
        d[x, y] = VEIN + (255,)
    return im

def pillar_side():
    im = Image.new('RGBA', (16, 16)); d = im.load()
    for y in range(16):
        for x in range(16):
            f = 1.0
            if x in (0, 15): f = 0.55
            elif x in (1, 14): f = 0.8
            elif 6 <= x <= 9: f = 1.25
            d[x, y] = sh((28, 18, 44), f * (0.9 + random.random() * 0.2))
    for y in (0, 1, 14, 15):
        for x in range(16): d[x, y] = sh((90, 60, 130), 0.7 if y in (0, 15) else 1.0)
    for y in range(3, 13):
        if y % 3 == 0: d[7, y] = VEIN + (255,); d[8, y] = (200, 120, 255, 255)
    return im

def pillar_top():
    im = Image.new('RGBA', (16, 16), sh(BASE, 1)); dr = ImageDraw.Draw(im)
    dr.rectangle([0, 0, 15, 15], outline=sh((90, 60, 130), 1)); dr.rectangle([2, 2, 13, 13], outline=sh(DARK, 1))
    dr.ellipse([5, 5, 10, 10], fill=sh(DARK, 1), outline=VEIN + (255,)); dr.point((7, 7), (230, 140, 255, 255)); dr.point((8, 8), (230, 140, 255, 255))
    return im

def altar_side():
    im = bricks(); d = im.load()
    for x in range(16):
        d[x, 0] = (110, 70, 160, 255); d[x, 15] = sh(DARK, 1)
    # rune row
    for x in range(2, 14, 3):
        d[x, 8] = (200, 110, 255, 255); d[x + 1, 7] = (200, 110, 255, 255); d[x + 1, 9] = (200, 110, 255, 255)
    return im

def altar_top(active):
    im = Image.new('RGBA', (16, 16), sh(BASE, 0.9)); d = im.load(); dr = ImageDraw.Draw(im)
    dr.rectangle([0, 0, 15, 15], outline=(110, 70, 160, 255)); dr.rectangle([1, 1, 14, 14], outline=sh(DARK, 1))
    c = (255, 90, 200) if active else (170, 80, 240)
    dr.ellipse([2, 2, 13, 13], outline=c + (255,))
    dr.ellipse([4, 4, 11, 11], outline=sh(c, 0.7))
    # dragon eye
    for dx in range(-3, 4):
        h = int(2 - abs(dx) * 0.6)
        for dy in range(-h, h + 1): d[7 + dx + (1 if dx > 0 else 0), 7 + dy] = sh(c, 1.3 if abs(dy) < 1 else 0.8)
    for dy in range(-2, 3): d[7, 7 + dy] = (10, 0, 20, 255); d[8, 7 + dy] = (10, 0, 20, 255)
    for k in (0, 7, 8, 15):
        d[k, 2] = d[2, k] = d[k, 13] = d[13, k] = c + (255,)
    return im

def altar_base():
    im = Image.new('RGBA', (16, 16)); d = im.load()
    for y in range(16):
        for x in range(16):
            d[x, y] = sh((20, 13, 32), 0.8 + random.random() * 0.4)
    for x in range(16): d[x, 0] = d[x, 15] = (90, 60, 130, 255)
    return im

def sigil():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 255)); d = im.load()
    # TL: crystal
    for y in range(8):
        for x in range(8):
            t = (x + y) / 14
            c = (int(90 + 100 * t), int(30 + 40 * t), int(170 + 70 * t))
            if (x - y) % 5 == 0: c = (230, 190, 255)
            d[x, y] = c + (255,)
    # TR: obsidian with veins
    for y in range(8):
        for x in range(8, 16):
            d[x, y] = sh((24, 16, 38), 0.8 + random.random() * 0.5)
    for (x, y) in [(9, 1), (10, 2), (10, 3), (12, 4), (13, 4), (14, 6), (11, 6)]: d[x, y] = (170, 80, 240, 255)
    # BL: lavender metal
    for y in range(8, 16):
        for x in range(8):
            d[x, y] = sh((170, 150, 210), 0.8 + 0.3 * ((x + y) % 3) / 2)
    # BR: dragon eye
    for y in range(8, 16):
        for x in range(8, 16):
            dist = math.hypot(x - 11.5, y - 11.5)
            d[x, y] = (255, int(60 + 80 * max(0, 1 - dist / 5)), 200, 255) if dist < 4.5 else (60, 10, 90, 255)
    for y in range(9, 15): d[11, y] = d[12, y] = (8, 0, 14, 255)
    return im

def gui():
    W, H = 176, 222
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0)); d = im.load(); dr = ImageDraw.Draw(im)
    for y in range(H):
        for x in range(W):
            g = 0.75 + 0.25 * (y / H)
            d[x, y] = sh((22, 14, 36), g * (0.95 + random.random() * 0.1))
    PUR = (150, 80, 220, 255); DK = (8, 4, 16, 255); LT = (200, 130, 255, 255)
    dr.rectangle([0, 0, W - 1, H - 1], outline=DK); dr.rectangle([1, 1, W - 2, H - 2], outline=PUR)
    dr.rectangle([2, 2, W - 3, H - 3], outline=sh((60, 30, 90), 1))
    for (cx, cy) in [(3, 3), (W - 4, 3), (3, H - 4), (W - 4, H - 4)]: dr.rectangle([cx - 1, cy - 1, cx + 1, cy + 1], fill=LT)
    # screen 10,10 156x70
    dr.rectangle([9, 9, 166, 80], fill=DK, outline=PUR)
    dr.rectangle([10, 10, 165, 79], fill=(6, 3, 14, 255))
    for y in range(10, 80, 2): dr.line([10, y, 165, y], fill=(14, 8, 28, 255))
    for (x, y) in [(10, 10), (165, 10), (10, 79), (165, 79)]: dr.rectangle([x - 1, y - 1, x + 1, y + 1], fill=LT)
    # runic ring around the slot, centered at (88,110)
    cx, cy = 88, 110
    dr.ellipse([cx - 24, cy - 24, cx + 24, cy + 24], outline=sh(PUR, 0.6))
    dr.ellipse([cx - 20, cy - 20, cx + 20, cy + 20], outline=sh(PUR, 0.9))
    for a in range(0, 360, 30):
        r = 22; x = cx + r * math.cos(math.radians(a)); y = cy + r * math.sin(math.radians(a))
        dr.rectangle([x - 1, y - 1, x + 1, y + 1], fill=LT)
    for a in (0, 90, 180, 270):
        x = cx + 30 * math.cos(math.radians(a)); y = cy + 30 * math.sin(math.radians(a))
        dr.polygon([(x, y - 3), (x + 3, y), (x, y + 3), (x - 3, y)], fill=PUR)
    dr.line([10, 108, cx - 32, 108], fill=PUR); dr.line([cx + 32, 108, 165, 108], fill=PUR)
    # slot frame 18x18 at (79,101)
    dr.rectangle([79, 101, 96, 118], fill=(10, 5, 20, 255), outline=LT)
    dr.rectangle([80, 102, 95, 117], fill=(4, 2, 10, 255))
    # inventory slots
    def slot(x, y):
        dr.rectangle([x, y, x + 17, y + 17], fill=(12, 7, 22, 255), outline=sh((90, 50, 140), 1))
        dr.rectangle([x + 1, y + 1, x + 16, y + 16], fill=(4, 2, 10, 255))
    for r in range(3):
        for c in range(9): slot(7 + 18 * c, 139 + 18 * r)
    for c in range(9): slot(7 + 18 * c, 197)
    dr.line([8, 134, W - 9, 134], fill=sh(PUR, 0.5)); dr.line([8, 192, W - 9, 192], fill=sh(PUR, 0.5))
    return im

def save(im, path): im.save(f'{A}/{path}')
save(bricks(), 'textures/block/abyssal_bricks.png')
save(pillar_side(), 'textures/block/abyssal_pillar.png')
save(pillar_top(), 'textures/block/abyssal_pillar_top.png')
save(altar_side(), 'textures/block/dragon_altar_side.png')
save(altar_top(False), 'textures/block/dragon_altar_top.png')
save(altar_top(True), 'textures/block/dragon_altar_top_active.png')
save(altar_base(), 'textures/block/dragon_altar_base.png')
save(sigil(), 'textures/item/abyssal_sigil.png')
import os; os.makedirs(f'{A}/textures/gui', exist_ok=True)
save(gui(), 'textures/gui/dragon_altar_gui.png')
print('ok')
