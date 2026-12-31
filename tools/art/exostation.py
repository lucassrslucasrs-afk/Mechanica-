"""Estacao de engenharia (modelo do bloco) e os icones das ligas e da bateria quantica.

Uso: python3 tools/art/exostation.py
"""
import json, os
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/assets/mechanica'))
DATA = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/data'))
VERID = ramp('12302a 1d4c40 2b6e5a 3f9378 63b99b')
ZENIT = ramp('1c1530 2e2350 463a78 6a5aa8 a596dc')
LILAC = ramp('3a2a6e 5c45a8 8a6fe0 b79cff e3d6ff')
CYAN = ramp('0a3a44 0f6676 19a3b8 4fd6e6 b5f6fb')

def cube(a, b, tex, top=None, side=None):
    faces = {}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        t = top if f in ('up', 'down') and top else side if side and f not in ('up', 'down') else tex
        if f in ('north', 'south'):
            uv = [a[0], 16 - b[1], b[0], 16 - a[1]]
        elif f in ('east', 'west'):
            uv = [a[2], 16 - b[1], b[2], 16 - a[1]]
        else:
            uv = [a[0], a[2], b[0], b[2]]
        faces[f] = {'texture': t, 'uv': uv}
    return {'from': list(a), 'to': list(b), 'faces': faces}

def station():
    els = [
        cube((0, 0, 0), (16, 3, 16), '#dark'),                       # base
        cube((1, 3, 1), (4, 11, 4), '#steel'), cube((12, 3, 1), (15, 11, 4), '#steel'),
        cube((1, 3, 12), (4, 11, 15), '#steel'), cube((12, 3, 12), (15, 11, 15), '#steel'),   # pernas
        cube((0, 11, 0), (16, 13, 16), '#steel', top='#grate'),     # tampo
        cube((5, 13, 5), (11, 14, 11), '#brass'),                    # prato giratorio
        cube((6, 14, 6), (10, 18, 10), '#dark'),                     # suporte da peca
        cube((13, 13, 6), (15, 22, 8), '#steel'),                    # braco do manipulador
        cube((9, 20, 6), (13, 22, 8), '#steel'),
        cube((9, 18, 6.5), (10.5, 20, 7.5), '#brass'),               # ponta
        cube((1, 13, 11), (5, 17, 15), '#dark', side='#screen'),     # painel
        cube((4, 3, 4), (12, 9, 12), '#dark', side='#grate'),        # caixa do motor
    ]
    return {'parent': 'minecraft:block/block',
            'textures': {'particle': 'mechanica:block/casing_dark', 'dark': 'mechanica:block/casing_dark', 'steel': 'mechanica:block/casing_steel',
                         'grate': 'mechanica:block/ind_grate', 'brass': 'mechanica:block/casing_brass', 'screen': 'mechanica:block/exo_station_screen'},
            'elements': els}

def screen():
    t = Tex()
    for y in range(16):
        for x in range(16):
            t.px(x, y, DARK[1] if 1 <= x <= 14 and 1 <= y <= 14 else STEEL[2])
    for x in range(3, 13):
        t.px(x, 4, CYAN[3])
    for x, y in ((3, 8), (4, 7), (5, 9), (6, 6), (7, 8), (8, 7), (9, 10), (10, 8), (11, 7), (12, 9)):
        t.px(x, y, CYAN[4])
    for x in range(3, 9):
        t.px(x, 12, GLOW[3])
    return t

def ingot(r):
    t = Tex()
    for y in range(6, 11):
        for x in range(3 + (10 - y) // 2, 13 - (10 - y) // 2):
            t.px(x, y, r[3] if y == 6 else r[1] if y == 10 or x == 12 - (10 - y) // 2 else r[2])
    t.px(5, 7, r[4]).px(6, 7, r[4])
    return t

def plate(r):
    t = Tex()
    for y in range(3, 13):
        for x in range(3, 13):
            t.px(x, y, r[3] if y == 3 or x == 3 else r[1] if y == 12 or x == 12 else r[2])
    for p in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.px(*p, r[4])
    return t

def quantum():
    t = Tex()
    for y in range(2, 14):
        for x in range(4, 12):
            t.px(x, y, ZENIT[3] if x == 4 else ZENIT[1] if x == 11 or y == 13 else ZENIT[2])
    for y in range(4, 12):
        t.px(7, y, LILAC[4]).px(8, y, LILAC[3])
    t.px(6, 1, STEEL[3]).px(9, 1, STEEL[3])
    return t

if __name__ == '__main__':
    json.dump(station(), open(f'{ASSETS}/models/block/exo_station.json', 'w'), indent=1)
    json.dump({'variants': {'': {'model': 'mechanica:block/exo_station'}}}, open(f'{ASSETS}/blockstates/exo_station.json', 'w'))
    json.dump({'parent': 'mechanica:block/exo_station'}, open(f'{ASSETS}/models/item/exo_station.json', 'w'))
    screen().im.save(f'{ASSETS}/textures/block/exo_station_screen.png')
    json.dump({'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'mechanica:exo_station'}],
               'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}, open(f'{DATA}/mechanica/loot_table/blocks/exo_station.json', 'w'))
    for name, tex in (('veridium_ingot', ingot(VERID)), ('veridium_plate', plate(VERID)), ('zenithium_ingot', ingot(ZENIT)), ('zenithium_plate', plate(ZENIT)),
                      ('exo_quantum_cell', quantum())):
        tex.im.save(f'{ASSETS}/textures/item/{name}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{name}'}}, open(f'{ASSETS}/models/item/{name}.json', 'w'))
    print('estacao e 5 icones')
