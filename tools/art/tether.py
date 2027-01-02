"""Olhal, guincho e os icones do cabo de aco, da barra de reboque e da mola pesada.

Uso: python3 tools/art/tether.py
"""
import json, os
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/assets/mechanica'))

def cube(a, b, tex):
    faces = {}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        if f in ('north', 'south'):
            uv = [a[0], 16 - b[1], b[0], 16 - a[1]]
        elif f in ('east', 'west'):
            uv = [a[2], 16 - b[1], b[2], 16 - a[1]]
        else:
            uv = [a[0], a[2], b[0], b[2]]
        faces[f] = {'texture': tex, 'uv': [max(0, min(16, v)) for v in uv]}
    return {'from': list(a), 'to': list(b), 'faces': faces}

def anchor():
    """Virado para o norte (o blockstate gira): chapa no sul, anel saindo para o norte."""
    els = [
        cube((3, 3, 14), (13, 13, 16), '#plate'),                 # chapa
        cube((6, 6, 12), (10, 10, 14), '#steel'),                 # pe do anel
        cube((5, 5, 9), (11, 6.5, 12), '#ring'), cube((5, 9.5, 9), (11, 11, 12), '#ring'),
        cube((5, 6.5, 9), (6.5, 9.5, 12), '#ring'), cube((9.5, 6.5, 9), (11, 9.5, 12), '#ring'),
    ]
    return {'parent': 'minecraft:block/block', 'textures': {'particle': 'mechanica:block/anchor_plate', 'plate': 'mechanica:block/anchor_plate',
            'steel': 'mechanica:block/casing_steel', 'ring': 'mechanica:block/anchor_ring'}, 'elements': els,
            'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}}}

def winch():
    els = [
        cube((0, 0, 0), (16, 3, 16), '#base'),                    # base
        cube((0, 3, 2), (2, 14, 14), '#side'), cube((14, 3, 2), (16, 14, 14), '#side'),   # laterais
        cube((2, 5, 4), (14, 13, 12), '#drum'),                   # tambor com cabo
        cube((2, 4, 3), (3, 14, 13), '#flange'), cube((13, 4, 3), (14, 14, 13), '#flange'),
        cube((7, 13, 7), (9, 16, 9), '#cable'),                   # ponta do cabo subindo
    ]
    return {'parent': 'minecraft:block/block', 'textures': {'particle': 'mechanica:block/winch_side', 'base': 'mechanica:block/casing_dark',
            'side': 'mechanica:block/winch_side', 'drum': 'mechanica:block/winch_drum', 'flange': 'mechanica:block/casing_brass',
            'cable': 'mechanica:block/winch_drum'}, 'elements': els}

def plate_tex():
    t = panel(STEEL, 71, rivets=False)
    n = nine(DARK)
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        t.px(x, y, n[1]).px(x + 1, y, n[3]).px(x, y + 1, n[3]).px(x + 1, y + 1, n[6])   # parafusos fundos
    return t

def ring_tex():
    t = Tex(fill=STEEL[2]).grain(STEEL, 72, .3)
    for y in range(16):
        t.px(0, y, STEEL[4]).px(15, y, STEEL[0])
    return t

def winch_side():
    t = panel(ramp('1f3a2c 2d5540 3f7456 5a9470 80b894'), 73)   # verde industrial
    n = nine(DARK)
    for y in range(5, 11):
        for x in range(5, 11):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 7:
                t.px(x, y, n[3] if x + y < 15 else n[1])
    t.px(7, 7, STEEL[4]).px(8, 8, STEEL[1])
    return t

def drum_tex():
    """Voltas de cabo enroladas: fios diagonais, brilho em cima."""
    t = Tex(fill=DARK[3])
    for y in range(16):
        for x in range(16):
            k = (x + y * 2) % 4
            t.px(x, y, [STEEL[0], STEEL[1], STEEL[2], STEEL[1]][k] if y % 4 else DARK[1])
    return t

def cable_icon():
    t = Tex(); k = STEEL; d = DARK
    # rolo de cabo: anel com o fim solto
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7) ** 2) ** .5
            if 3.2 <= r <= 6.6:
                band = int(r * 2) % 2
                t.px(x, y, (k[3] if x + y < 14 else k[1]) if band else (k[2] if x + y < 14 else d[3]))
    for i in range(5):
        t.px(11 + i // 2, 11 + i, k[2]).px(12 + i // 2, 11 + i, d[3])
    t.px(13, 15, BRASS[3]).px(14, 15, BRASS[2])
    return t

def bar_icon():
    t = Tex(); w = ramp('3a2410 5c3a18 85561f b07a2c d8a448'); k = STEEL
    for i in range(2, 14):
        t.px(i, 15 - i, w[3]).px(i + 1, 15 - i, w[2]).px(i, 16 - i, w[1])
    for cx, cy in ((2, 13), (13, 2)):
        t.ring(cx, cy, 1.2, 2.3, k)
    return t

def spring_icon():
    t = Tex(); k = STEEL
    for turn in range(5):
        y0 = 2 + turn * 2.6
        for x in range(3, 13):
            y = int(y0 + (x - 3) * 0.28)
            t.px(x, y, k[4] if x < 6 else k[3] if x < 10 else k[1])
            t.px(x, y + 1, k[0])
    t.rect(2, 1, 13, 1, BRASS[2]).rect(2, 15, 13, 15, BRASS[1])
    return t

def save(t, path):
    full = os.path.join(ASSETS, 'textures', path + '.png'); os.makedirs(os.path.dirname(full), exist_ok=True); t.im.save(full)

def write(rel, obj):
    full = os.path.join(ASSETS, rel); os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w') as f: json.dump(obj, f, indent=2); f.write('\n')

save(plate_tex(), 'block/anchor_plate'); save(ring_tex(), 'block/anchor_ring')
save(winch_side(), 'block/winch_side'); save(drum_tex(), 'block/winch_drum')
save(cable_icon(), 'item/steel_cable'); save(bar_icon(), 'item/tow_bar'); save(spring_icon(), 'item/heavy_spring')
write('models/block/anchor.json', anchor()); write('models/block/winch.json', winch())
write('models/item/anchor.json', {'parent': 'mechanica:block/anchor'}); write('models/item/winch.json', {'parent': 'mechanica:block/winch'})
for i in ('steel_cable', 'tow_bar', 'heavy_spring'):
    write('models/item/%s.json' % i, {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'mechanica:item/' + i}})
rot = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
write('blockstates/anchor.json', {'variants': {'facing=' + f: dict({'model': 'mechanica:block/anchor'}, **r) for f, r in rot.items()}})
write('blockstates/winch.json', {'variants': {'': {'model': 'mechanica:block/winch'}}})
print('ok')
