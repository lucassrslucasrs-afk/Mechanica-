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

TIERS = {'primitive': ramp('3a2a18 5a4124 7a5a32 9c7a48 c0a070'), 'industrial': COPPER, 'advanced': BLUE, 'high_density': ramp('12302a 1d4c40 2b6e5a 3f9378 63b99b'),
         'quantum': ramp('1c1530 2e2350 463a78 6a5aa8 a596dc'), 'aux': GREEN}

def battery(band, glow=GLOW):
    k = {'o': DARK[0], 'd': DARK[2], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'W': STEEL[4],
         'b': band[1], 'B': band[2], 'C': band[3], 'K': band[4], 'g': glow[3], 'r': RED[3], 'y': BRASS[3]}
    rows = [
        '................',
        '....oo....oo....',
        '...oyyo..oWWo...',
        '..oooooooooooo..',
        '..oLLLLLLLLLSo..',
        '..oLSSSSSSSSso..',
        '..oCKKKKKKKKBo..',
        '..oCBBBBBBBBbo..',
        '..oCBBBBBBBBbo..',
        '..obbbbbbbbbbo..',
        '..oLSSSSSSSSso..',
        '..oLSgggggdSso..',
        '..oLSSSSSSSSso..',
        '..oSssssssssso..',
        '..oooooooooooo..',
        '................',
    ]
    return Tex().art(0, 0, rows, k)

def lantern():
    k = {'o': DARK[0], 'd': DARK[2], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'c': COPPER[1], 'C': COPPER[2], 'K': COPPER[3],
         'y': YELLOW[2], 'Y': YELLOW[4], 'w': CREAM[4]}
    rows = [
        '................',
        '................',
        '.....oooooo.....',
        '....oKKKKKCo....',
        '...oKCCCCCCco...',
        '..ooooooooooo...',
        '..oSwwYYYYySo...',
        '..oSwYYYYYySo...',
        '..oSYYYYYyySo...',
        '..oSyyyyyyySo...',
        '..ooooooooooo...',
        '....oLdddSo.....',
        '....osssssso....',
        '.....oo..oo.....',
        '................',
        '................',
    ]
    return Tex().art(0, 0, rows, k)

def magnetizer():
    k = {'o': DARK[0], 'r': RED[2], 'R': RED[3], 'S': STEEL[2], 'W': STEEL[4], 'c': COPPER[1], 'C': COPPER[2], 'K': COPPER[3]}
    rows = [
        '................',
        '...oooo..oooo...',
        '...oRRo..oSWo...',
        '...oRRo..oSWo...',
        '...oKCo..oKCo...',
        '...ocKo..ocKo...',
        '...oKCo..oKCo...',
        '...ocKo..ocKo...',
        '...oKCo..oKCo...',
        '...oRro..oSSo...',
        '...oRRoooSSSo...',
        '...orRRRSSSSo...',
        '....orrrSSSo....',
        '.....oooooo.....',
        '................',
        '................',
    ]
    return Tex().art(0, 0, rows, k)

def charger_top():
    t = panel(STEEL, 71)
    for i, (x0, y0) in enumerate(((2, 2), (9, 2), (2, 9), (9, 9))):
        t.rect(x0, y0, x0 + 4, y0 + 4, DARK[0])
        t.rect(x0 + 1, y0 + 1, x0 + 3, y0 + 3, DARK[2])
        t.px(x0 + 2, y0 + 2, GLOW[3])
    return t

def charger_side():
    t = panel(STEEL, 72)
    t.rect(2, 3, 13, 8, DARK[1])
    for x in range(3, 13):
        t.px(x, 5, GLOW[3] if x < 9 else DARK[3])
    t.rect(6, 11, 9, 13, COPPER[2])
    t.px(7, 12, COPPER[4])
    return t

def module(kind):
    k = {'o': DARK[0], 'd': DARK[2], 'D': DARK[3], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3], 'W': STEEL[4],
         'c': COPPER[1], 'C': COPPER[2], 'K': COPPER[3], 'b': BRASS[2], 'B': BRASS[3], 'f': FIRE[2], 'F': FIRE[3],
         'e': BLUE[3], 'E': BLUE[4], 'g': GLOW[3], 'r': RED[3], 'z': ramp('1c1530 2e2350 463a78 6a5aa8 a596dc')[3]}
    rows = {
        'steam': ['................', '.....oooooo.....', '....oKKKKKCo....', '...oKCCCCCCco...', '...oCCbBBCCco...', '...oCCBrBCCco...',
                  '...oCCbBBCCco...', '...occccccccо...', '..ooSoooooSoo...', '..oKSo....oSKo..', '..oCSo....oSCo..', '..oCSo....oSCo..',
                  '.oLLLLo..oLLLLo.', '.oSddSo..oSddSo.', '.ooooo....ooooo.', '................'],
        'electric': ['................', '..oooooo.oooooo.', '.oLSSSSooLSSSSo.', '.oSeddeSoSeddeSo', '.oSdEEdSoSdEEdSo', '.oSdEEdSoSdEEdSo',
                     '.oSeddeSoSeddeSo', '.oSSSSSooSSSSSo.', '..oooooooooooo..', '....oSgSSgSo....', '....oSSSSSSo....', '....ocKKKKco....',
                     '.....occcco.....', '......oooo......', '................', '................'],
        'fuel': ['................', '...oooooooo.....', '..oLLLLLLLSo....', '.oLSSdDDSSSSo...', '.oSSdDDdSSSSSo..', '.oSSdDDdSSSSSSoo',
                 '.oSSdDDdSSSSSSod', '.oSSdDDdSSSSSSoo', '.oSSdDDSSSSSSo..', '..oSSSSSSSSSo...', '...oooooooooFf..', '...........FfF..',
                 '............f...', '................', '................', '................'],
        'hybrid': ['................', '..oooooo.ooooo..', '.oLSSSSooLLLSSo.', '.oSeddeSoSdDDSSo', '.oSdEEdSoSdDDdSoo', '.oSdEEdSoSdDDdSSod',
                   '.oSeddeSoSdDDSSoo', '.oSSSSSooSSSSSo..', '..oooooooooooo..', '....ozSSSSzo....', '....oSSgSSSo....', '....ozzzzzzo.Ff.',
                   '.....oooooo..fF.', '..............f.', '................', '................'],
    }[kind]
    rows = [r.replace('о', 'o')[:16].ljust(16, '.') for r in rows]
    return Tex().art(0, 0, rows, k)

SHULK = ramp('2e1a3c 4a2a5e 6e4288 9a64b0 c89ade')

def shulker_module():
    k = {'o': DARK[0], 'p': SHULK[1], 'P': SHULK[2], 'Q': SHULK[3], 'W': SHULK[4], 's': STEEL[1], 'S': STEEL[2], 'L': STEEL[3],
         'z': ramp('1c1530 2e2350 463a78 6a5aa8 a596dc')[3], 'g': ramp('0a3a44 0f6676 19a3b8 4fd6e6 b5f6fb')[4], 'y': BRASS[3]}
    rows = ['................', '..oooooooooooo..', '.oWQQQQQQQQQQPo.', '.oQPPPPPPPPPPpo.', '.oooooooooooooo.', '.oLSSSSyySSSSso.',
            '.oSzzzzggzzzzso.', '.oSzPPPggPPPzso.', '.oSzPPPggPPPzso.', '.oSzzzzggzzzzso.', '.oSSSSSSSSSSSso.', '.oQPPPPPPPPPPpo.',
            '.oPPPPPPPPPPPpo.', '.oppppppppppppo.', '..oooooooooooo..', '................']
    return Tex().art(0, 0, rows, k)

def lattice():
    k = {'o': DARK[0], 'p': SHULK[1], 'P': SHULK[2], 'Q': SHULK[3], 'W': SHULK[4], 'z': ramp('1c1530 2e2350 463a78 6a5aa8 a596dc')[2]}
    rows = ['................', '.oooooooooooooo.', '.oQzQzQzQzQzQzo.', '.ozPzPzPzPzPzPo.', '.oQzWzQzQzWzQzo.', '.ozPzPzPzPzPzPo.',
            '.oQzQzQzQzQzQzo.', '.ozPzPzWzPzPzPo.', '.oQzQzQzQzQzQzo.', '.ozPzPzPzPzPzPo.', '.oQzWzQzQzWzQzo.', '.ozPzPzPzPzPzPo.',
            '.oQzQzQzQzQzQzo.', '.oooooooooooooo.', '................', '................']
    return Tex().art(0, 0, rows, k)

def core():
    t = Tex()
    C = ramp('0a3a44 0f6676 19a3b8 4fd6e6 b5f6fb')
    t.ring(8, 8, 5.2, 7.0, SHULK)
    t.disc(8, 8, 4.0, SHULK[0])
    t.disc(8, 8, 3.0, C[2])
    t.disc(8, 8, 1.8, C[4])
    for p in ((8, 1), (8, 14), (1, 8), (14, 8)):
        t.px(*p, BRASS[4])
    return t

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
    for tier, band in TIERS.items():
        name = 'backpack_aux_battery' if tier == 'aux' else 'backpack_battery_' + tier
        battery(band).im.save(f'{ASSETS}/textures/item/{name}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{name}'}}, open(f'{ASSETS}/models/item/{name}.json', 'w'))
    for name, tex in (('backpack_lantern', lantern()), ('backpack_magnetizer', magnetizer())):
        tex.im.save(f'{ASSETS}/textures/item/{name}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{name}'}}, open(f'{ASSETS}/models/item/{name}.json', 'w'))
    for kind in ('steam', 'electric', 'fuel', 'hybrid'):
        name = f'backpack_{kind}_module'
        module(kind).im.save(f'{ASSETS}/textures/item/{name}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{name}'}}, open(f'{ASSETS}/models/item/{name}.json', 'w'))
    for name, tex in (('shulker_storage_module', shulker_module()), ('shulker_lattice', lattice()), ('dimensional_core', core())):
        tex.im.save(f'{ASSETS}/textures/item/{name}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{name}'}}, open(f'{ASSETS}/models/item/{name}.json', 'w'))
    charger_top().im.save(f'{ASSETS}/textures/block/backpack_charger_top.png')
    charger_side().im.save(f'{ASSETS}/textures/block/backpack_charger_side.png')
    json.dump({'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': 'mechanica:block/backpack_charger_top', 'bottom': 'mechanica:block/casing_dark',
               'side': 'mechanica:block/backpack_charger_side'}}, open(f'{ASSETS}/models/block/backpack_charger.json', 'w'), indent=1)
    json.dump({'variants': {'': {'model': 'mechanica:block/backpack_charger'}}}, open(f'{ASSETS}/blockstates/backpack_charger.json', 'w'))
    json.dump({'parent': 'mechanica:block/backpack_charger'}, open(f'{ASSETS}/models/item/backpack_charger.json', 'w'))
    json.dump({'variants': {'': {'model': 'minecraft:block/air'}}}, open(f'{ASSETS}/blockstates/backpack_light.json', 'w'))
    json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'minecraft:item/light_15'}}, open(f'{ASSETS}/models/item/backpack_light.json', 'w'))
    print('estacao, carregador e icones da mochila')
