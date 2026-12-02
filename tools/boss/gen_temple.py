"""Generates data/teromod/structure/abyssal_temple.nbt (33 x 23+ x 45 church of the dragon god).
Local coords: floor y=3, altar block at (16,4,22). Roof starts at y=14 (= altar y + AbyssalSovereign.ROOF_REL_Y).
Run: python3 gen_temple.py <output.nbt>"""
import gzip, struct, os, sys, math
def s(x): b = x.encode(); return struct.pack('>H', len(b)) + b
def named(t, name, payload): return bytes([t]) + s(name) + payload
def i(v): return struct.pack('>i', v)
def tag_int(n, v): return named(3, n, i(v))
def tag_str(n, v): return named(8, n, s(v))
def tag_list(n, t, items): return named(9, n, bytes([t]) + i(len(items)) + b''.join(items))
def compound(fields): return b''.join(fields) + b'\x00'

SX, SY, SZ = 33, 24, 45
CX, CZ = 16, 22
FLOOR = 3
pal = []; blocks = {}
def P(name, props=None):
    k = (name, tuple(sorted((props or {}).items())))
    if k not in pal: pal.append(k)
    return pal.index(k)
def put(x, y, z, idx, nbt=None):
    if 0 <= x < SX and 0 <= y < SY and 0 <= z < SZ: blocks[(x, y, z)] = (idx, nbt)

AIR = P('minecraft:air')
BR = P('teromod:abyssal_bricks'); PIL = P('teromod:abyssal_pillar', {'axis': 'y'}); PILX = P('teromod:abyssal_pillar', {'axis': 'x'})
OBS = P('minecraft:obsidian'); CRY = P('minecraft:crying_obsidian'); AM = P('minecraft:amethyst_block')
PUR = P('minecraft:purpur_block'); PURP = P('minecraft:purpur_pillar', {'axis': 'y'})
ROOF = P('minecraft:polished_blackstone_bricks'); FRAME = P('minecraft:polished_blackstone')
PURPZ = P('minecraft:purpur_pillar', {'axis': 'z'})
GLASS = P('minecraft:purple_stained_glass'); BLK = P('minecraft:black_stained_glass')
P_TERRA = P('minecraft:purple_terracotta'); GRAY_TERRA = P('minecraft:gray_terracotta'); BLACK_TERRA = P('minecraft:black_terracotta')
MAG_TERRA = P('minecraft:magenta_terracotta'); CYAN_TERRA = P('minecraft:cyan_terracotta')
MAG_GLASS = P('minecraft:magenta_stained_glass'); CYAN_GLASS = P('minecraft:cyan_stained_glass')
GOLD = P('minecraft:gold_block'); SEA = P('minecraft:sea_lantern')
PURPLE_CARPET = P('minecraft:purple_carpet'); MAG_CARPET = P('minecraft:magenta_carpet'); CYAN_CARPET = P('minecraft:cyan_carpet')
ROD = P('minecraft:end_rod', {'facing': 'up'})
CHAIN = P('minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
LANT = P('minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
CANDLE = P('minecraft:purple_candle', {'candles': '4', 'lit': 'true', 'waterlogged': 'false'})
CLUS = P('minecraft:amethyst_cluster', {'facing': 'up', 'waterlogged': 'false'})
ALTAR = P('teromod:dragon_altar', {'active': 'false'})
def stair(f): return P('minecraft:purpur_stairs', {'facing': f, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
def chest(f): return P('minecraft:chest', {'facing': f, 'type': 'single', 'waterlogged': 'false'})
def head(r): return P('minecraft:dragon_head', {'rotation': str(r), 'powered': 'false'})

# 1. clear the whole box (replaces terrain), foundation below the floor
for x in range(SX):
    for z in range(SZ):
        for y in range(SY): put(x, y, z, AIR)
        for y in range(0, FLOOR): put(x, y, z, BR)
        edge = x in (0, SX - 1) or z in (0, SZ - 1)
        put(x, FLOOR, z, FRAME if edge and (x + z) % 4 == 0 else PUR if (x + z) % 2 == 0 else BR)

# 2. floor patterns: central nave strip + circle around altar
for x in range(SX):
    for z in range(SZ):
        d = math.hypot(x - CX, z - CZ)
        if d <= 7.5 and d > 6.5: put(x, FLOOR, z, FRAME if (x + z) % 2 else CRY)
        elif d <= 6.5 and d > 4.5: put(x, FLOOR, z, PUR if (x + z) % 2 else AM)
        elif d <= 4.5: put(x, FLOOR, z, AM if d > 3.5 else OBS)
for z in range(3, SZ - 3):
    if math.hypot(CX - CX, z - CZ) > 7.5:
        for x in range(CX - 1, CX + 2):
            put(x, FLOOR, z, GLASS if x == CX and z % 4 == 0 else PUR if x == CX else GLASS if z % 4 == 0 else OBS)

# 3. walls
for y in range(FLOOR + 1, 14):
    for z in range(SZ):
        for x in (0, 1, SX - 2, SX - 1): put(x, y, z, BR)
    for x in range(SX):
        for z in (0, 1, SZ - 2, SZ - 1): put(x, y, z, BR)
# wall buttress pillars on the inside
for z in range(6, SZ - 5, 6):
    for y in range(FLOOR + 1, 14):
        put(2, y, z, PIL); put(SX - 3, y, z, PIL)
    put(2, 14, z, CRY); put(SX - 3, 14, z, CRY)
# 4. violet stained-glass windows in the long walls
for zc in (9, 15, 29, 35):
    for dz in (-1, 0, 1):
        for y in range(6, 12):
            col = CYAN_GLASS if dz == -1 else MAG_GLASS if dz == 1 else GLASS
            for x in (0, 1, SX - 2, SX - 1): put(x, y, zc + dz, col)
        for x in (0, 1, SX - 2, SX - 1): put(x, 12, zc, GLASS)
# Dark-stone mullions frame each window and break up the brick walls.
for zc in (9, 15, 29, 35):
    for y in range(5, 13):
        put(2, y, zc - 2, FRAME); put(2, y, zc + 2, FRAME)
        put(SX - 3, y, zc - 2, FRAME); put(SX - 3, y, zc + 2, FRAME)
# Restrained mosaics turn the inner brick walls into ceremonial panels.
for zc in (4, 20, 24, 40):
    for wall_x in (2, SX - 3):
        for dz in range(-2, 3):
            for y in range(6, 13):
                if abs(dz) == 2 or y in (6, 12):
                    material = FRAME
                elif dz == 0 and y in (8, 9, 10):
                    material = MAG_TERRA if y == 8 else GOLD if y == 9 else CYAN_TERRA
                elif abs(dz) == 1 and y in (7, 11):
                    material = CYAN_TERRA if dz == -1 else MAG_TERRA
                else:
                    material = BLACK_TERRA if (dz + y) % 2 else P_TERRA
                put(wall_x, y, zc + dz, material)
# Carry the interior's restrained purple masonry onto the exterior nave walls.
for zc in (4, 20, 24, 40):
    for wall_x in (0, SX - 1):
        for y in range(5, 14):
            put(wall_x, y, zc, PURP)
        put(wall_x, 6, zc - 1, PUR); put(wall_x, 6, zc + 1, PUR)
        put(wall_x, 12, zc - 1, AM); put(wall_x, 12, zc + 1, AM)
# Dark-stone surrounds and violet mullions frame the side windows.
for zc in (9, 15, 29, 35):
    for wall_x in (0, SX - 1):
        for dz in (-2, 2):
            for y in range(5, 13): put(wall_x, y, zc + dz, FRAME)
        for dz in (-1, 0, 1):
            put(wall_x, 5, zc + dz, PURP); put(wall_x, 12, zc + dz, PURP)
        put(wall_x, 8, zc - 1, CYAN_TERRA)
        put(wall_x, 8, zc + 1, MAG_TERRA)
        put(wall_x, 9, zc, GOLD)
# The south entrance receives a framed portal, twin stained-glass panels, and a stepped gable.
for window_cx in (7, 25):
    for dx in range(-3, 4):
        for y in range(6, 12):
            material = GLASS
            for z in (0, 1): put(window_cx + dx, y, z, material)
    for x in (window_cx - 4, window_cx + 4):
        for y in range(5, 13): put(x, y, 0, PURP)
        put(x, 13, 0, PUR)
    for x in range(window_cx - 3, window_cx + 4):
        put(x, 5, 0, FRAME); put(x, 12, 0, FRAME)
for x in (12, 13, 19, 20):
    for y in range(4, 11): put(x, y, 0, PURP)
    put(x, 11, 0, PUR)
for x in range(CX - 2, CX + 3):
    put(x, 10, 0, AM if x == CX else FRAME)
    put(x, 11, 0, PUR if x == CX else PURP)
    put(x, 12, 0, GLASS if x == CX else BR)
put(CX - 3, 10, 0, CYAN_TERRA)
put(CX + 3, 10, 0, MAG_TERRA)
put(CX - 2, 11, 0, GOLD)
put(CX + 2, 11, 0, GOLD)
# Contrasting corner pilasters break up the broad exterior brick elevations.
for z in (0, SZ - 1):
    for x in (3, 4, SX - 5, SX - 4):
        for y in range(4, 14):
            put(x, y, z, PURP)
        put(x, 14, z, PUR)
# A restrained altar-side frieze adds detail across the nave.
for x in range(4, SX - 4):
    if x not in (9, 23):
        put(x, 12, 18, CYAN_TERRA if x % 3 == 0 else MAG_TERRA if x % 3 == 1 else GOLD)
        put(x, 12, 26, MAG_TERRA if x % 3 == 0 else CYAN_TERRA if x % 3 == 1 else GOLD)
for x in (8, 24):
    for y in range(7, 13):
        put(x, y, 18, PURP); put(x, y, 26, PURP)
# 5. main door in the south gable (z=0,1)
for x in range(CX - 2, CX + 3):
    for y in range(FLOOR + 1, FLOOR + 7):
        arch = abs(x - CX) == 2 and y == FLOOR + 6
        if not arch:
            for z in (0, 1): put(x, y, z, AIR)
for y in range(FLOOR + 1, FLOOR + 8):
    put(CX - 3, y, 0, FRAME); put(CX + 3, y, 0, FRAME)
put(CX - 3, FLOOR + 8, 0, ROD); put(CX + 3, FLOOR + 8, 0, ROD)
# 6. dragon-eye window on the north wall (z=SZ-2..SZ-1)
ey = 9
for x in range(SX):
    for y in range(FLOOR + 1, 14):
        d = math.hypot(x - CX, y - ey)
        if d <= 5.2 and d > 4.2:
            for z in (SZ - 2, SZ - 1): put(x, y, z, CRY)
        elif d <= 4.2:
            for z in (SZ - 2, SZ - 1):
                put(x, y, z, BLK if abs(x - CX) <= 0 else GLASS)
# 7. roof: stepped gabled shell (y>=14) + gables
for k in range(0, 9):
    y = 14 + k
    for z in range(SZ):
        for x in (2 * k, 2 * k + 1, SX - 1 - 2 * k, SX - 2 - 2 * k):
            put(x, y, z, ROOF if k < 8 else PUR)
    for x in range(2 * k, SX - 2 * k):
        for z in (0, 1, SZ - 2, SZ - 1):
            put(x, y, z, ROOF)
# Inset purple ribs and restrained amethyst markers break up the roof's broad blackstone planes.
for z in range(2, SZ - 2):
    for x in (2, 3, SX - 4, SX - 3):
        put(x, 14, z, PURPZ if z % 9 == 0 else ROOF)
for k in range(0, 9):
    y = 14 + k
    left, right = 2 * k, SX - 1 - 2 * k
    for z in (0, 1, SZ - 2, SZ - 1):
        material = PUR if k in (0, 4, 8) else ROOF
        put(left, y, z, material); put(right, y, z, material)
    if k in (3, 6):
        for z in (0, 1, SZ - 2, SZ - 1): put(CX, y, z, AM)
for z in range(2, SZ - 2):
    put(CX, 22, z, PURPZ if z % 9 == 0 else ROOF)
for z in (6, 12, 32, 38, CZ):
    put(CX, 22, z, AM)
# keep the gable dragon-eye and door openings clear of roof (they are below y=14) - nothing to do
# 8. nave columns, purple capitals and suspended lights
for z in (6, 12, 32, 38):
    for x in (9, 23):
        for y in range(FLOOR + 1, 13):
            put(x, y, z, PIL if y % 3 else (GRAY_TERRA if (x + z) % 2 else BLACK_TERRA))
        put(x, 13, z, PUR if z in (12, 32) else AM)
# Ceiling beams and lanterns add subdued light accents.
for z in (6, 12, 32, 38, CZ):
    for x in range(2, SX - 2): put(x, 13, z, PILX)
    for x in (CX, 9, 23):
        put(x, 12, z, CHAIN); put(x, 11, z, LANT); put(x, 10, z, CRY)
# 9. pews
for z in (5, 7, 9, 11):
    for x in list(range(10, 14)) + list(range(19, 23)): put(x, FLOOR + 1, z, stair('south'))
for z in (33, 35, 37, 39):
    for x in list(range(10, 14)) + list(range(19, 23)): put(x, FLOOR + 1, z, stair('north'))
# 10. dark-purple aisle carpet
for z in range(2, SZ - 2):
    if math.hypot(CX - CX, z - CZ) > 8:
        for x in (CX - 1, CX, CX + 1):
            if x == CX:
                put(x, FLOOR + 1, z, PURPLE_CARPET)
            else:
                put(x, FLOOR + 1, z, MAG_CARPET if x == CX - 1 else CYAN_CARPET)
# 11. altar + candles + amethyst + braziers
put(CX, FLOOR + 1, CZ, ALTAR)
for dx, dz in ((4, 4), (-4, 4), (4, -4), (-4, -4)):
    put(CX + dx, FLOOR + 1, CZ + dz, CANDLE)
put(CX - 4, FLOOR + 1, CZ - 4, CLUS)
put(CX + 4, FLOOR + 1, CZ + 4, CLUS)
put(CX - 4, FLOOR + 1, CZ + 4, SEA)
put(CX + 4, FLOOR + 1, CZ - 4, SEA)
for dx, dz in ((5, 0), (-5, 0), (0, 5), (0, -5)):
    put(CX + dx, FLOOR + 1, CZ + dz, CRY)
for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
    put(CX + dx, FLOOR + 1, CZ + dz, CLUS)
for dx, dz in ((6, 0), (-6, 0), (0, 6), (0, -6)):
    for y in range(FLOOR + 1, FLOOR + 4): put(CX + dx, y, CZ + dz, PURP)
    put(CX + dx, FLOOR + 4, CZ + dz, ROD)
# 12. loot chests at the north end
put(4, FLOOR + 1, SZ - 4, chest('south'), {'id': 'minecraft:chest', 'LootTable': 'teromod:chests/abyssal_temple'})
put(SX - 5, FLOOR + 1, SZ - 4, chest('south'), {'id': 'minecraft:chest', 'LootTable': 'teromod:chests/abyssal_temple'})
# 13. corner spires with dragon heads
for (x, z, r) in ((0, 0, 12), (SX - 2, 0, 4), (0, SZ - 2, 12), (SX - 2, SZ - 2, 4)):
    for y in range(14, 20):
        for dx in (0, 1):
            for dz in (0, 1):
                material = PURP if y in (14, 18) else ROOF
                if dx == 1 and dz == 1 and y in (15, 17): material = PUR
                if dx == 1 and dz == 1 and y == 16: material = AM
                put(x + dx, y, z + dz, material)
        put(x, 16, z + 1, GOLD)
        put(x + 1, 16, z, CYAN_TERRA)
    put(x, 20, z, head(r)); put(x + 1, 20, z + 1, CLUS)

palette = []
for name, props in pal:
    f = [tag_str('Name', name)]
    if props: f.append(named(10, 'Properties', compound([tag_str(k, v) for k, v in props])))
    palette.append(compound(f))
bl = []
for (x, y, z), (idx, nbt) in sorted(blocks.items()):
    f = [tag_list('pos', 3, [i(x), i(y), i(z)]), tag_int('state', idx)]
    if nbt: f.append(named(10, 'nbt', compound([tag_str(k, v) for k, v in nbt.items()])))
    bl.append(compound(f))
root = compound([tag_list('size', 3, [i(SX), i(SY), i(SZ)]), tag_list('entities', 10, []), tag_list('blocks', 10, bl),
                 tag_list('palette', 10, palette), tag_int('DataVersion', 4440)])
out = sys.argv[1]
os.makedirs(os.path.dirname(out) or '.', exist_ok=True)
open(out, 'wb').write(gzip.compress(bytes([10]) + s('') + root))
print(len(blocks), 'blocks,', len(pal), 'palette entries')
