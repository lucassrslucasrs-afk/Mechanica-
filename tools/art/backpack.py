"""Mochila Mecanica: icone da mochila e das pecas, e o bloco da Estacao de Montagem Mecanica.

Uso: python3 tools/art/backpack.py
"""
import json, os
from kit import *
from exostation import cube

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/assets/mechanica'))

def backpack():
    # vista de frente: quadro de aco, compartimento central com tampa, bolsos laterais de cobre, painel com luzes, alca no topo
    k = {'o': DARK[0], 'd': DARK[2], 'D': DARK[3], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'W': STEEL[4],
         'c': COPPER[1], 'C': COPPER[2], 'K': COPPER[3], 'b': BRASS[2], 'B': BRASS[3], 'h': HIDE[2], 'H': HIDE[3],
         'g': GLOW[3], 'G': GLOW[4], 'r': RED[3], 'y': YELLOW[3]}
    rows = [
        '.....oooooo.....',
        '....oSLLLLSo....',
        '....oS....So....',
        '..ooosssssssooo.',
        '.oLLLLLLLLLLLLso',
        'ocKoSSSSSSSSSoKc',
        'oCKoSdddddddSoKc',
        'oCCoSdgDyDrdSoCc',
        'oCCoSdddddddSoCc',
        'oCKoSbSSSSSbSoKc',
        'oCCoSSSHHSSSSoCc',
        'oCCoSSShhSSSSoCc',
        'occoSSSSSSSSSocc',
        '.oooLsssssssLoo.',
        '..oWdo.....oDWo.',
        '...oo.......oo..',
    ]
    return Tex().art(0, 0, rows, k)

def frame():
    k = {'o': DARK[0], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'W': STEEL[4], 'b': BRASS[3]}
    rows = [
        '................',
        '...oooooooooo...',
        '...oWLLLLLLSo...',
        '...oLo....oSo...',
        '...oLo....oSo...',
        '.ooobSSSSSSbooo.',
        '.oWLLo....oSSso.',
        '...oLo....oSo...',
        '...oLo....oSo...',
        '.ooobSSSSSSbooo.',
        '.oWLLo....oSSso.',
        '...oLo....oSo...',
        '...oLo....oSo...',
        '...obSSSSSSbo...',
        '...oooooooooo...',
        '................',
    ]
    return Tex().art(0, 0, rows, k)

def compartment():
    k = {'o': DARK[0], 'd': DARK[3], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'W': STEEL[4], 'b': BRASS[2], 'B': BRASS[4]}
    rows = [
        '................',
        '................',
        '..oooooooooooo..',
        '..oWLLLLLLLLSo..',
        '..oLSSSSSSSSso..',
        '..oooooBBooooo..',
        '..oLSSSbbSSSso..',
        '..oLSSSSSSSSso..',
        '..oLddddddddso..',
        '..oLSSSSSSSSso..',
        '..oLSSSSSSSSso..',
        '..oLddddddddso..',
        '..oSsssssssssо..'.replace('о', 'o'),
        '..oooooooooooo..',
        '................',
        '................',
    ]
    return Tex().art(0, 0, rows, k)

def panel_icon():
    k = {'o': DARK[0], 'd': DARK[1], 'D': DARK[2], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'W': STEEL[4],
         'c': TEAL[4], 'C': TEAL[3], 'g': GLOW[3], 'r': RED[3], 'y': YELLOW[3], 'b': BRASS[3]}
    rows = [
        '................',
        '................',
        '.oooooooooooooo.',
        '.oWLLLLLLLLLLSo.',
        '.oLoooooooooSSo.',
        '.oLoddddddCoSSo.',
        '.oLodcdccdCoSSo.',
        '.oLoCdCddCdoSSo.',
        '.oLoddddddCoSSo.',
        '.oLoooooooooSSo.',
        '.oLSSSSSSSSSSSo.',
        '.oLSgSySrSbSbSo.',
        '.oSsssssssssssо.'.replace('о', 'o'),
        '.oooooooooooooo.',
        '................',
        '................',
    ]
    return Tex().art(0, 0, rows, k)

def screen():
    t = Tex()
    for y in range(16):
        for x in range(16):
            t.px(x, y, DARK[1] if 1 <= x <= 14 and 1 <= y <= 14 else STEEL[2])
    t.art(4, 3, ['.LLLLLL.', 'LS....SL', 'LS.gg.SL', 'LS....SL', 'LSSSSSSL', 'LSbSSbSL', '.LLLLLL.'],
          {'L': TEAL[4], 'S': TEAL[2], 'g': GLOW[4], 'b': BRASS[3]})
    for x in range(3, 13):
        t.px(x, 12, GLOW[3] if x < 9 else DARK[3])
    return t

def station():
    els = [
        cube((0, 0, 0), (16, 3, 16), '#dark'),
        cube((1, 3, 1), (4, 12, 4), '#steel'), cube((12, 3, 1), (15, 12, 4), '#steel'),
        cube((1, 3, 12), (4, 12, 15), '#steel'), cube((12, 3, 12), (15, 12, 15), '#steel'),
        cube((4, 3, 4), (12, 9, 12), '#dark', side='#grate'),          # caixa do redutor
        cube((0, 12, 0), (16, 14, 16), '#steel', top='#grate'),        # tampo
        cube((3, 14, 5), (9, 15, 11), '#brass'),                       # gabarito da mochila
        cube((4, 15, 6), (8, 20, 10), '#dark'),                        # mochila no gabarito
        cube((4.5, 16, 5.5), (7.5, 19, 6), '#steel'),
        cube((2, 14, 1), (4, 24, 3), '#steel'),                        # portico
        cube((2, 22, 1), (14, 24, 3), '#steel'),
        cube((9, 19, 1.5), (11, 22, 2.5), '#brass'),                   # parafusadeira
        cube((12, 14, 10), (15, 19, 15), '#dark', side='#screen'),     # painel
    ]
    return {'parent': 'minecraft:block/block',
            'textures': {'particle': 'mechanica:block/casing_dark', 'dark': 'mechanica:block/casing_dark', 'steel': 'mechanica:block/casing_steel',
                         'grate': 'mechanica:block/ind_grate', 'brass': 'mechanica:block/casing_brass', 'screen': 'mechanica:block/backpack_station_screen'},
            'elements': els}

if __name__ == '__main__':
    json.dump(station(), open(f'{ASSETS}/models/block/backpack_station.json', 'w'), indent=1)
    json.dump({'variants': {'': {'model': 'mechanica:block/backpack_station'}}}, open(f'{ASSETS}/blockstates/backpack_station.json', 'w'))
    json.dump({'parent': 'mechanica:block/backpack_station'}, open(f'{ASSETS}/models/item/backpack_station.json', 'w'))
    screen().im.save(f'{ASSETS}/textures/block/backpack_station_screen.png')
    for name, tex in (('mechanical_backpack', backpack()), ('backpack_frame', frame()), ('backpack_compartment', compartment()), ('backpack_control_panel', panel_icon())):
        tex.im.save(f'{ASSETS}/textures/item/{name}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{name}'}}, open(f'{ASSETS}/models/item/{name}.json', 'w'))
    print('estacao e 4 icones da mochila')
