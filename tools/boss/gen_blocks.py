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
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); dr = ImageDraw.Draw(im)
    gold = (195, 154, 83, 255)
    pale_gold = (235, 206, 145, 255)
    violet = (108, 72, 143, 255)
    deep = (24, 15, 34, 255)
    crimson = (119, 34, 62, 255)
    dr.ellipse([2, 2, 29, 29], fill=deep, outline=gold, width=2)
    dr.ellipse([5, 5, 26, 26], outline=violet, width=1)
    dr.ellipse([8, 8, 23, 23], outline=gold, width=1)
    for angle in range(0, 360, 45):
        a = math.radians(angle)
        x0, y0 = 16 + round(11 * math.cos(a)), 16 + round(11 * math.sin(a))
        x1, y1 = 16 + round(13 * math.cos(a)), 16 + round(13 * math.sin(a))
        dr.line([x0, y0, x1, y1], fill=pale_gold if angle % 90 == 0 else violet)
    dr.polygon([(16, 8), (19, 13), (24, 16), (19, 19), (16, 24),
                (13, 19), (8, 16), (13, 13)], fill=crimson, outline=gold)
    dr.polygon([(16, 11), (20, 16), (16, 21), (12, 16)],
               fill=(62, 27, 69, 255), outline=pale_gold)
    dr.polygon([(16, 12), (18, 16), (16, 19), (14, 16)],
               fill=(177, 69, 93, 255))
    dr.point((15, 14), fill=(255, 195, 147, 255))
    for x, y in ((16, 4), (27, 16), (16, 27), (4, 16)):
        dr.point((x, y), fill=pale_gold)
    return im

def gui():
    W, H = 220, 244
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); dr = ImageDraw.Draw(im)
    BG = (12, 7, 26, 255); EDGE = (135, 76, 205, 255); BRIGHT = (224, 126, 255, 255)
    DIM = (69, 39, 108, 255); CYAN = (85, 220, 238, 255); GOLD = (226, 179, 93, 255)
    dr.rectangle([0, 0, W - 1, H - 1], fill=BG, outline=EDGE, width=2)
    dr.rectangle([4, 4, W - 5, H - 5], outline=DIM)
    for x, sx in ((7, 1), (W - 8, -1)):
        for y, sy in ((7, 1), (H - 8, -1)):
            dr.line([x, y, x + sx * 7, y], fill=BRIGHT)
            dr.line([x, y, x, y + sy * 7], fill=BRIGHT)
        for y in range(24, 138, 9):
            dr.point([x, y], fill=CYAN if y % 3 == 0 else DIM)
    dr.line([11, 23, W - 12, 23], fill=EDGE)
    dr.rectangle([11, 28, W - 12, 91], fill=(7, 5, 20, 255), outline=BRIGHT)
    dr.rectangle([14, 31, W - 15, 88], outline=DIM)
    for y in range(34, 87, 4):
        dr.line([16, y, W - 17, y], fill=(29, 18, 47, 255))
    # Slot wells are part of the background; the container screen only draws their contents.
    slot_edge = (7, 4, 17, 255)
    slot_fill = (22, 14, 35, 255)
    slot_light = (79, 56, 103, 255)
    slot_shadow = (37, 25, 52, 255)
    cx, cy = 110, 120
    for radius, color in ((25, DIM), (22, EDGE), (19, (30, 17, 50, 255)), (17, DIM)):
        dr.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], outline=color)
    dr.ellipse([cx - 13, cy - 13, cx + 13, cy + 13], outline=BRIGHT)
    dr.ellipse([cx - 8, cy - 8, cx + 8, cy + 8], fill=slot_fill, outline=slot_light)
    for angle in range(0, 360, 45):
        x0 = cx + int(21 * math.cos(math.radians(angle)))
        y0 = cy + int(21 * math.sin(math.radians(angle)))
        x1 = cx + int(25 * math.cos(math.radians(angle)))
        y1 = cy + int(25 * math.sin(math.radians(angle)))
        dr.line([x0, y0, x1, y1], fill=CYAN if angle % 90 else GOLD)
    dr.line([11, 145, W - 12, 145], fill=EDGE)
    dr.line([11, 151, W - 12, 151], fill=DIM)
    dr.rectangle([14, 154, W - 15, 234], fill=(14, 9, 30, 255), outline=DIM)
    for y in (158, 176, 194, 216):
        for column in range(9):
            x = 30 + column * 18
            dr.rectangle([x - 1, y - 1, x + 16, y + 16], fill=slot_edge)
            dr.rectangle([x, y, x + 15, y + 15], fill=slot_fill)
            dr.line([x, y, x + 15, y], fill=slot_light)
            dr.line([x, y, x, y + 15], fill=slot_light)
            dr.line([x, y + 15, x + 15, y + 15], fill=slot_shadow)
            dr.line([x + 15, y, x + 15, y + 15], fill=slot_shadow)
    dr.line([17, 238, W - 18, 238], fill=EDGE)
    for x in range(23, W - 22, 8):
        dr.point([x, 238], fill=GOLD if x % 4 == 3 else BRIGHT)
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
