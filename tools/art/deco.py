"""Blocos de decoracao: construcao, fabrica e motor, veiculo e fazenda.

Fonte unica: daqui saem texturas, modelos, estados, item na mao, drops, receitas, nomes, ferramenta, as entradas do catalogo
e o registro em Java (DecoBlocks.java). Escreve so os proprios arquivos (prefixo da lista), sem apagar nada.
Uso: python3 tools/art/deco.py
"""
import json, os, random, colorsys
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.normpath(os.path.join(HERE, '..', '..'))
ASSETS = f'{MOD}/src/main/resources/assets/mechanica'
DATA = f'{MOD}/src/main/resources/data'
JAVA = f'{MOD}/src/main/java/com/mechanica/decoration/DecoBlocks.java'

TEX = {}
def tex(name, t):
    TEX[name] = t
    return 'mechanica:block/' + name

def mix(a, b, k): return tuple(int(a[i] + (b[i] - a[i]) * k) for i in range(3))
def shade(c, f): return tuple(max(0, min(255, int(v * f))) for v in c)
def from_color(hexc):
    """Rampa de cinco tons a partir de uma cor, com a sombra puxando para o azul e a luz para o amarelo."""
    c = tuple(int(hexc[i:i + 2], 16) for i in (0, 2, 4))
    dark, light = mix(c, (20, 24, 40), .55), mix(c, (255, 245, 210), .35)
    return [dark, mix(dark, c, .55), c, mix(c, light, .5), light]

RUST = ramp('4a1e10 74351a 9c5126 c0743a dc9a5a')
PATINA = ramp('1c4a40 2c6a58 3f8c72 5fae8e 8fd1b0')
ASPH = ramp('17181b 222327 2d2f33 3a3c41 4a4c52')
CONC = ramp('6a6a68 838381 9c9c99 b3b3af c8c7c2')
SOOT = ramp('1e1512 2f211b 47302a 5e3f34 744f40')
REDWOOD = ramp('3d1210 5e1d18 7f2a20 9c3a2a b85340')
BURLAP = ramp('5a4630 7a6142 9a7d56 b59a6c cfb789')
LEATHER = ramp('120e0d 1d1715 2a221f 3a2f2a 4b3e37')
CHROME = ramp('5d6670 8a949e b6c0c8 d9e1e6 f4f8fa')
GLASSR = ramp('2f3f46 45606a 6f8e98 a3c0c8 d8eef2')

# ======================================================================== texturas
def t_ind_bricks():
    r = ramp('2a1714 5a2a22 70352a 874233 9c513c')
    t = Tex(fill=r[0])
    g = random.Random(41)
    for row in range(4):
        off = 0 if row % 2 else 6
        for k in range(-1, 2):
            x0 = k * 12 + off; tone = g.choice([2, 2, 1, 3])
            for y in range(3):
                for x in range(11):
                    c = tone + (1 if y == 0 else -1 if y == 2 else 0)
                    if g.random() < .08: c -= 1
                    t.px(x0 + x, row * 4 + y, r[max(1, min(4, c))])
    return t

def t_sooty():
    t = bricks(SOOT, 77); g = random.Random(78)
    for _ in range(26):
        x, y = g.randrange(16), g.randrange(16)
        t.px(x, y, DARK[1])
    return t

def t_concrete():
    t = Tex(fill=CONC[2]).grain(CONC, 501, .3)
    for x in range(16): t.px(x, 0, CONC[3]); t.px(x, 15, CONC[0])
    for y in range(16): t.px(0, y, CONC[3]); t.px(15, y, CONC[0])
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.px(x, y, CONC[0]).px(x + 1, y, CONC[1]).px(x, y + 1, CONC[1])
    return t

def t_tiles():
    t = Tex(fill=CONC[3]).grain(CONC, 502, .18)
    for i in range(16):
        for k in (7, 15): t.px(i, k, CONC[0]); t.px(k, i, CONC[0])
        for k in (0, 8): t.px(i, k, CONC[4]); t.px(k, i, CONC[4])
    return t

def t_asphalt():
    t = Tex(fill=ASPH[2]).grain(ASPH, 601, .55)
    g = random.Random(602)
    for _ in range(10): t.px(g.randrange(16), g.randrange(16), STONE[2])
    return t

def t_asphalt_line():
    t = t_asphalt()
    for y in range(16):
        if y % 8 < 6:
            for x in (7, 8): t.px(x, y, YELLOW[3] if x == 7 else YELLOW[2])
    return t

def t_crossing():
    t = t_asphalt()
    for y in range(16):
        for x in range(16):
            if x % 8 < 5 and 1 <= x % 8: t.px(x, y, CREAM[4] if x % 8 == 1 else CREAM[3])
    return t

def t_riveted():
    return panel(STEEL, 701)

def t_tread():
    t = Tex(fill=STEEL[1]).grain(STEEL, 702, .15)
    for y in range(0, 16, 4):
        for x in range(0, 16, 4):
            if (x // 4 + y // 4) % 2 == 0:
                t.px(x + 1, y + 2, STEEL[3]).px(x + 2, y + 1, STEEL[4]).px(x + 3, y, STEEL[3]).px(x + 2, y + 2, STEEL[0])
            else:
                t.px(x + 1, y + 1, STEEL[3]).px(x + 2, y + 2, STEEL[4]).px(x + 3, y + 3, STEEL[3]).px(x + 2, y + 1, STEEL[0])
    return t

def blotch(t, r, seed, n, size):
    g = random.Random(seed)
    for _ in range(n):
        cx, cy = g.randrange(16), g.randrange(16)
        for y in range(cy - size, cy + size + 1):
            for x in range(cx - size, cx + size + 1):
                if (x - cx) ** 2 + (y - cy) ** 2 <= size * size and g.random() < .75 and 0 <= x < 16 and 0 <= y < 16:
                    t.px(x, y, r[g.choice((1, 2, 2, 3))])
    return t

def t_rusty():
    return blotch(panel(STEEL, 703), RUST, 704, 7, 2)

def t_copper():
    t = panel(COPPER, 705, rivets=False)
    for y in range(2, 14): t.px(8, y, COPPER[1]); t.px(9, y, COPPER[3])
    return t.rivet(COPPER, (2, 2), (13, 2), (2, 13), (13, 13))

def t_patina():
    return blotch(t_copper(), PATINA, 706, 8, 2)

def stripes(a, b, seed):
    t = Tex(fill=a[2])
    for y in range(16):
        for x in range(16):
            band = ((x + y) // 4) % 2
            r = a if band else b
            edge = (x + y) % 4
            t.px(x, y, r[3] if edge == 0 else r[1] if edge == 3 else r[2])
    return t

def t_grate():
    t = Tex()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15): t.px(x, y, SLATE[3] if x == 0 or y == 0 else SLATE[1])
            elif x % 3 == 0 or y % 3 == 0: t.px(x, y, SLATE[2] if (x + y) % 2 else SLATE[3])
    return t

def t_beam_side():
    t = Tex(fill=SLATE[1])
    for y in range(16):
        for x in range(16):
            if x <= 2 or x >= 13: t.px(x, y, SLATE[3] if x in (0, 13) else SLATE[2] if x in (1, 14) else SLATE[1])
            else: t.px(x, y, SLATE[1] if x not in (3, 12) else SLATE[0])
    for y in (3, 12):
        t.px(7, y, SLATE[4]).px(8, y + 1, SLATE[0])
    return t

def t_beam_end():
    t = Tex(fill=DARK[1])
    for x in range(16):
        for y in (0, 1, 2, 13, 14, 15): t.px(x, y, SLATE[3] if y in (0, 13) else SLATE[2])
    for y in range(3, 13):
        for x in (6, 7, 8, 9): t.px(x, y, SLATE[3] if x == 6 else SLATE[2])
    return t

def t_vent():
    t = Tex(fill=SLATE[2])
    t.frame(0, 0, 15, 15, SLATE[3], SLATE[0])
    for y in range(2, 14):
        k = (y - 2) % 3
        for x in range(2, 14): t.px(x, y, DARK[1] if k == 2 else SLATE[3] if k == 0 else SLATE[1])
    return t.rivet(SLATE, (1, 1), (13, 1), (1, 13), (13, 13))

def t_railing():
    t = Tex()
    for x in range(16):
        for y in (1, 2): t.px(x, y, STEEL[3] if y == 1 else STEEL[1])
        for y in (13, 14): t.px(x, y, STEEL[2] if y == 13 else STEEL[0])
    for x in (2, 7, 12):
        for y in range(3, 13): t.px(x, y, STEEL[3]); t.px(x + 1, y, STEEL[1])
    return t

def t_railing_edge():
    t = Tex()
    for y in range(16):
        for x in (7, 8): t.px(x, y, STEEL[2] if x == 7 else STEEL[1])
    return t

def t_glass():
    t = Tex()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15): t.px(x, y, SLATE[2] if x == 0 or y == 0 else SLATE[1])
            elif (x + y) % 6 == 0 or (x - y) % 6 == 0: t.px(x, y, DARK[3] + (210,))
            else: t.px(x, y, GLASSR[3] + (70,))
    for k in range(2, 6): t.px(k, 7 - k, GLASSR[4] + (160,))
    return t

def t_glass_edge():
    t = Tex()
    for y in range(16):
        for x in (7, 8): t.px(x, y, SLATE[2])
    return t

def t_lamp(r):
    t = Tex(fill=r[3])
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            t.px(x, y, r[4] if d < 5 else r[3] if d < 9 else r[2])
    for k in range(16):
        for b in (0, 15): t.px(k, b, SLATE[1]); t.px(b, k, SLATE[1])
        for b in (5, 10): t.px(k, b, SLATE[2]); t.px(b, k, SLATE[2])
    return t

def t_lamp_top():
    t = panel(SLATE, 801, rivets=False)
    t.disc(8, 8, 3, SLATE[3]).disc(8, 8, 1, SLATE[1])
    return t

def t_gauges():
    t = panel(SLATE, 802)
    for cx, cy, a in ((4.5, 5.5, 1), (11.5, 5.5, -1)):
        t.disc(cx, cy, 3.2, BRASS[1]).disc(cx, cy, 2.4, CREAM[4])
        x, y = int(cx), int(cy)
        t.px(x, y, DARK[0]).px(x + a, y - 1, RED[2]).px(x - 1, y + 1, CREAM[2]).px(x + 1, y + 1, CREAM[2])
        t.px(x - 2, y, DARK[3]).px(x + 2, y, DARK[3]).px(x, y - 2, DARK[3])
    for x in range(3, 13): t.px(x, 11, DARK[1]); t.px(x, 12, DARK[1])
    t.px(4, 11, GLOW[3]).px(4, 12, GLOW[2]).px(7, 11, YELLOW[3]).px(7, 12, YELLOW[2]).px(10, 11, RED[3]).px(10, 12, RED[2])
    return t

def t_pipes():
    t = Tex(fill=DARK[2])
    for x0 in (1, 6, 11):
        for y in range(16):
            for i, c in enumerate((1, 3, 4, 2)):
                t.px(x0 + i, y, COPPER[c])
    for y in (3, 11):
        for x in range(16): t.px(x, y, SLATE[3] if x % 5 else SLATE[1])
    return t

def t_pipes_end():
    t = Tex(fill=DARK[1])
    for cx in (2.5, 7.5, 12.5):
        t.ring(cx, 7.5, 1.3, 2.3, COPPER).disc(cx, 7.5, 1.0, DARK[0])
    return t

def t_painted(r, seed):
    t = Tex(fill=r[2]).grain(r, seed, .12)
    t.frame(0, 0, 15, 15, r[3], r[0])
    for y in range(1, 15): t.px(8, y, r[1])
    for y in range(1, 15): t.px(9, y, r[3])
    t.px(2, 2, r[3]).px(13, 2, r[3]).px(2, 13, r[1]).px(13, 13, r[1])
    return t

def t_radiator():
    t = Tex(fill=CHROME[2])
    t.frame(0, 0, 15, 15, CHROME[4], CHROME[0]).frame(1, 1, 14, 14, CHROME[3], CHROME[1])
    for y in range(3, 13):
        for x in range(3, 13): t.px(x, y, DARK[0] if y % 2 else CHROME[3] if x < 8 else CHROME[2])
    return t

def t_chrome():
    t = Tex(fill=CHROME[2]).grain(CHROME, 901, .1)
    for k in range(16):
        t.px(k, (k + 3) % 16, CHROME[4]).px(k, (k + 4) % 16, CHROME[3]).px(k, (k + 11) % 16, CHROME[3])
    t.frame(0, 0, 15, 15, CHROME[3], CHROME[0])
    return t

def t_upholstery():
    t = Tex(fill=LEATHER[2])
    for y in range(16):
        for x in range(16):
            u, v = (x + y) % 8, (x - y) % 8
            if u == 0 or v == 0: t.px(x, y, LEATHER[0])
            elif u == 1 or v == 1: t.px(x, y, LEATHER[3])
    for x, y in ((4, 0), (0, 4), (8, 4), (4, 8), (12, 8), (8, 12), (12, 0), (0, 12)):
        t.px(x, y, BRASS[3])
    return t

def t_reinforced_planks():
    t = planks(WOOD, 1001)
    for y in (2, 13):
        for x in range(16): t.px(x, y, SLATE[2]); t.px(x, y + 1 if y == 2 else y - 1, SLATE[1])
        for x in (2, 8, 13): t.px(x, y, SLATE[4])
    return t

def t_corrugated():
    t = Tex()
    for y in range(16):
        for x in range(16):
            t.px(x, y, STEEL[[1, 2, 3, 4, 3, 2][x % 6] - (1 if x % 6 in (2, 3) and y % 7 == 3 else 0)])
    return t.grain(STEEL, 1002, .06)

def t_barn():
    t = planks(REDWOOD, 1003, across=False)
    return t

def t_barn_top():
    return planks(REDWOOD, 1004)

def t_crate():
    t = Tex(fill=WOOD[2])
    planks_t = planks(WOOD, 1005)
    t.im.paste(planks_t.im)
    t.frame(0, 0, 15, 15, WOOD[3], WOOD[0]).frame(1, 1, 14, 14, WOOD[3], WOOD[1])
    for k in range(2, 14):
        t.px(k, k, WOOD[3]).px(k + 1, k, WOOD[1]) if k < 13 else None
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)): t.px(x, y, SLATE[3])
    return t

def t_sacks():
    t = Tex(fill=BURLAP[0])
    for row, y0 in enumerate((0, 8)):
        for x0 in ((0, 8) if row == 0 else (-4, 4, 12)):
            for y in range(7):
                for x in range(7):
                    xx = x0 + x
                    if 0 <= xx < 16:
                        c = 2 + (1 if y < 2 else -1 if y > 4 else 0)
                        if (x + y) % 3 == 0: c -= 1
                        t.px(xx, y0 + y, BURLAP[max(1, min(4, c))])
    return t

def t_sacks_top():
    t = Tex(fill=BURLAP[2]).grain(BURLAP, 1006, .35)
    for cx, cy in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.px(cx, cy, BURLAP[0]).px(cx + 1, cy, CREAM[2]).px(cx, cy + 1, CREAM[1])
    return t

def t_fence():
    return panel(SLATE, 1007, rivets=False, grain=.12)

def t_drum():
    t = Tex(fill=RED[2])
    for y in range(16):
        for x in range(16):
            t.px(x, y, RED[[1, 2, 3, 3, 2, 2, 2, 1][x % 8] if x not in (0, 15) else 0])
    for y in (1, 6, 9, 14):
        for x in range(16): t.px(x, y, RED[4] if y in (1, 9) else RED[0])
    for x in range(3, 13):
        for y in (7, 8): t.px(x, y, YELLOW[3])
    return t

def t_drum_top():
    t = Tex(fill=RED[2])
    t.ring(7.5, 7.5, 6.5, 7.6, RED).disc(4.5, 4.5, 1.2, SLATE[3]).disc(11, 11, .8, SLATE[2])
    return t

# ======================================================================== familias
# forma: block, stairs, slab, wall, fence, pane, pillar, facing, axis
DYES = [('white', 'f3f4f2', 'branca', 'White'), ('orange', 'e2701a', 'laranja', 'Orange'), ('magenta', 'b84cb2', 'magenta', 'Magenta'),
        ('light_blue', '3fa9d6', 'azul-clara', 'Light Blue'), ('yellow', 'f2c22c', 'amarela', 'Yellow'), ('lime', '76bb22', 'verde-limão', 'Lime'),
        ('pink', 'e48aa6', 'rosa', 'Pink'), ('gray', '50565b', 'cinza', 'Gray'), ('light_gray', '9a9a94', 'cinza-clara', 'Light Gray'),
        ('cyan', '178a92', 'ciano', 'Cyan'), ('purple', '7531a8', 'roxa', 'Purple'), ('blue', '343ea0', 'azul', 'Blue'),
        ('brown', '734a2a', 'marrom', 'Brown'), ('green', '4f6b20', 'verde', 'Green'), ('red', 'a52a24', 'vermelha', 'Red'), ('black', '1c1c21', 'preta', 'Black')]

FAM = []
def fam(id, pt, de, en, shapes, tex, sound='metal', group='factory', recipe=None, text=('', ''), light=0, cutout=False, glass=False, color='METAL'):
    """{@code de}: o nome depois de "de" nas variantes (escada de ..., laje de ...)."""
    FAM.append(dict(id=id, pt=pt, de=de, en=en, shapes=shapes, tex=tex, sound=sound, group=group, recipe=recipe, text=text, light=light,
                    cutout=cutout, glass=glass, color=color))

def R(pattern, key, count): return dict(pattern=pattern, key=key, count=count)
I = lambda s: s if ':' in s or s.startswith('#') else 'minecraft:' + s
M = lambda s: 'mechanica:' + s

# ---------- construcao
fam('industrial_bricks', 'Tijolos industriais', 'tijolos industriais', 'Industrial Bricks', ('block', 'stairs', 'slab', 'wall'), {'all': t_ind_bricks()},
    'stone', 'build', R(['BN', 'NB'], {'B': I('bricks'), 'N': I('iron_nugget')}, 2), color='COLOR_RED',
    text=('Tijolos compridos e escuros de galpão e chaminé.', 'Long, dark bricks for sheds and chimneys.'))
fam('sooty_bricks', 'Tijolos com fuligem', 'tijolos com fuligem', 'Sooty Bricks', ('block', 'stairs', 'slab', 'wall'), {'all': t_sooty()},
    'stone', 'build', R(['BC', 'CB'], {'B': I('bricks'), 'C': I('coal')}, 2), color='COLOR_BROWN',
    text=('Tijolos escurecidos pela fumaça: bons perto de fornos e caldeiras.', 'Bricks darkened by smoke: good near furnaces and boilers.'))
fam('concrete_block', 'Concreto industrial', 'concreto industrial', 'Industrial Concrete', ('block', 'stairs', 'slab', 'wall'), {'all': t_concrete()},
    'stone', 'build', R(['SG', 'GS'], {'S': I('stone'), 'G': I('gravel')}, 4), color='STONE',
    text=('Placa de concreto com os furos da fôrma. Paredes e pisos de fábrica.', 'Concrete slab with the formwork holes. Factory walls and floors.'))
fam('concrete_tiles', 'Ladrilho de concreto', 'ladrilho de concreto', 'Concrete Tiles', ('block', 'stairs', 'slab'), {'all': t_tiles()},
    'stone', 'build', R(['CC', 'CC'], {'C': M('concrete_block')}, 4), color='STONE',
    text=('Piso de ladrilhos em quadros.', 'A floor of square tiles.'))
fam('asphalt', 'Asfalto', 'asfalto', 'Asphalt', ('block', 'stairs', 'slab'), {'all': t_asphalt()},
    'stone', 'build', R(['GC', 'CG'], {'G': I('gravel'), 'C': I('coal')}, 4), color='COLOR_BLACK',
    text=('Asfalto para ruas, pistas e pátios de veículos.', 'Asphalt for streets, tracks and vehicle yards.'))
fam('asphalt_line', 'Asfalto com faixa', None, 'Asphalt with Line', ('axis',), {'top': t_asphalt_line(), 'side': t_asphalt()},
    'stone', 'build', R(['AAA', 'ADA', 'AAA'], {'A': M('asphalt'), 'D': I('yellow_dye')}, 8), color='COLOR_BLACK',
    text=('Faixa amarela no meio da rua. Gira com o lado em que você olha ao pôr.', 'A yellow line down the road. It turns to the way you face when placing it.'))
fam('asphalt_crossing', 'Faixa de pedestres', None, 'Pedestrian Crossing', ('axis',), {'top': t_crossing(), 'side': t_asphalt()},
    'stone', 'build', R(['AAA', 'ADA', 'AAA'], {'A': M('asphalt'), 'D': I('white_dye')}, 8), color='COLOR_BLACK',
    text=('Listras brancas de faixa de pedestres.', 'White pedestrian crossing stripes.'))

# ---------- fabrica e motor
fam('riveted_steel', 'Chapa de aço rebitada', 'chapa de aço rebitada', 'Riveted Steel Plating', ('block', 'stairs', 'slab'), {'all': t_riveted()},
    group='factory', recipe=R(['PP', 'PP'], {'P': M('steel_plate')}, 4), color='METAL',
    text=('Chapa de aço com rebites: casca de motor, cabine e máquina.', 'Riveted steel plating: engine casings, cabins and machines.'))
fam('tread_plate', 'Chapa xadrez', 'chapa xadrez', 'Tread Plate', ('block', 'stairs', 'slab'), {'all': t_tread()},
    group='factory', recipe=R(['SS', 'SS'], {'S': M('riveted_steel')}, 4), color='METAL',
    text=('Chapa antiderrapante para pisos, degraus e caçambas.', 'Non-slip plate for floors, steps and truck beds.'))
fam('rusty_steel', 'Chapa enferrujada', 'chapa enferrujada', 'Rusty Plating', ('block', 'stairs', 'slab'), {'all': t_rusty()},
    group='factory', recipe=R(['SSS', 'SWS', 'SSS'], {'S': M('riveted_steel'), 'W': I('dirt')}, 8), color='COLOR_ORANGE',
    text=('Chapa velha e enferrujada, para fábricas abandonadas e sucata.', 'Old rusty plating, for abandoned factories and scrap.'))
fam('copper_sheet', 'Chapa de cobre', 'chapa de cobre', 'Copper Sheet', ('block', 'stairs', 'slab'), {'all': t_copper()},
    'copper', group='factory', recipe=R(['PP', 'PP'], {'P': M('copper_plate')}, 4), color='COLOR_ORANGE',
    text=('Chapa de cobre com emenda no meio.', 'Copper sheet with a seam in the middle.'))
fam('patina_copper_sheet', 'Chapa de cobre com azinhavre', 'chapa de cobre com azinhavre', 'Weathered Copper Sheet', ('block', 'stairs', 'slab'), {'all': t_patina()},
    'copper', group='factory', recipe=R(['SSS', 'SWS', 'SSS'], {'S': M('copper_sheet'), 'W': I('dried_kelp')}, 8), color='WARPED_NYLIUM',
    text=('Cobre esverdeado pelo tempo. Não muda sozinho: fica como está.', 'Copper turned green by time. It does not change on its own.'))
fam('hazard_stripes', 'Faixa de perigo', 'faixa de perigo', 'Hazard Stripes', ('block', 'slab'), {'all': stripes(YELLOW, DARK, 1)},
    group='factory', recipe=R(['SY', 'KS'], {'S': M('riveted_steel'), 'Y': I('yellow_dye'), 'K': I('black_dye')}, 2), color='COLOR_YELLOW',
    text=('Listras amarelas e pretas: marque prensas, eixos que giram e beiradas.', 'Yellow and black stripes: mark presses, spinning shafts and edges.'))
fam('warning_stripes', 'Faixa de alerta', 'faixa de alerta', 'Warning Stripes', ('block', 'slab'), {'all': stripes(RED, CREAM, 2)},
    group='factory', recipe=R(['SR', 'WS'], {'S': M('riveted_steel'), 'R': I('red_dye'), 'W': I('white_dye')}, 2), color='COLOR_RED',
    text=('Listras vermelhas e brancas de saída e obstáculo.', 'Red and white stripes for exits and obstacles.'))
fam('steel_grate', 'Grade de piso', 'grade de piso', 'Steel Grating', ('block', 'slab'), {'all': t_grate()},
    group='factory', recipe=R(['BB', 'BB'], {'B': I('iron_bars')}, 4), cutout=True, color='METAL',
    text=('Piso vazado de passarela: dá para ver por baixo. A laje faz passarelas finas.', 'Open walkway floor you can see through. The slab makes thin catwalks.'))
fam('steel_beam', 'Viga de aço', None, 'Steel Beam', ('pillar',), {'side': t_beam_side(), 'end': t_beam_end()},
    group='factory', recipe=R(['P', 'R', 'P'], {'P': M('steel_plate'), 'R': M('steel_rod')}, 3), color='METAL',
    text=('Viga em I. Fica em pé ou deitada, como um tronco.', 'An I-beam. It stands or lies down, like a log.'))
fam('vent_grille', 'Respiro de ventilação', None, 'Vent Grille', ('block',), {'all': t_vent()},
    group='factory', recipe=R(['SB'], {'S': M('riveted_steel'), 'B': I('iron_bars')}, 2), color='METAL',
    text=('Grelha de respiro para paredes de casa de máquinas.', 'Vent grille for engine room walls.'))
fam('steel_railing', 'Guarda-corpo de aço', None, 'Steel Railing', ('pane',), {'pane': t_railing(), 'edge': t_railing_edge()},
    group='factory', recipe=R(['RRR', 'RRR'], {'R': M('steel_rod')}, 12), cutout=True, color='METAL',
    text=('Guarda-corpo para passarelas e escadas. Liga com os vizinhos como uma vidraça.', 'Railing for catwalks and stairs. Joins its neighbours like a glass pane.'))
fam('reinforced_glass', 'Vidro aramado', None, 'Wired Glass', ('block',), {'all': t_glass()},
    'glass', group='factory', recipe=R(['GN', 'NG'], {'G': I('glass'), 'N': I('iron_nugget')}, 2), cutout=True, glass=True, color='NONE',
    text=('Vidro com tela de arame, de janela de fábrica.', 'Glass with wire mesh, for factory windows.'))
fam('reinforced_glass_pane', 'Vidraça aramada', None, 'Wired Glass Pane', ('pane',), {'pane': t_glass(), 'edge': t_glass_edge()},
    'glass', group='factory', recipe=R(['GGG', 'GGG'], {'G': M('reinforced_glass')}, 16), cutout=True, color='NONE',
    text=('Vidraça de vidro aramado.', 'A pane of wired glass.'))
fam('factory_lamp', 'Luminária de fábrica', None, 'Factory Lamp', ('column',), {'side': t_lamp(YELLOW), 'end': t_lamp_top()},
    group='factory', recipe=R(['P', 'G', 'R'], {'P': M('iron_plate'), 'G': I('glass'), 'R': I('redstone')}, 2), light=15, color='COLOR_YELLOW',
    text=('Luz de gaiola, sempre acesa e sem gastar energia.', 'A caged light, always on and using no power.'))
fam('warning_lamp', 'Lâmpada de alerta', None, 'Warning Lamp', ('column',), {'side': t_lamp(ORANGE), 'end': t_lamp_top()},
    group='factory', recipe=R(['PDP', 'GRG'], {'P': M('iron_plate'), 'D': I('orange_dye'), 'G': I('glass'), 'R': I('redstone')}, 2), light=11, color='COLOR_ORANGE',
    text=('Luz laranja de alerta para portões e máquinas.', 'An orange warning light for gates and machines.'))
fam('gauge_panel', 'Painel de manômetros', None, 'Gauge Panel', ('facing',), {'front': t_gauges(), 'side': panel(SLATE, 1101), 'top': panel(SLATE, 1102, rivets=False)},
    group='factory', recipe=R(['PGP', 'PRP'], {'P': M('iron_plate'), 'G': I('glass_pane'), 'R': I('redstone')}, 2), color='COLOR_GRAY',
    text=('Só enfeite: manômetros e luzes para salas de controle. Não lê nada; para ler a máquina use o painel industrial.', 'Decoration only: gauges and lights for control rooms. It reads nothing; to read a machine use the industrial panel.'))
fam('pipe_column', 'Coluna de canos', None, 'Pipe Column', ('pillar',), {'side': t_pipes(), 'end': t_pipes_end()},
    'copper', group='factory', recipe=R(['P', 'P', 'P'], {'P': M('copper_plate')}, 2), color='COLOR_ORANGE',
    text=('Feixe de canos de cobre presos por abraçadeiras. Só enfeite: não leva fluido.', 'A bundle of copper pipes held by clamps. Decoration only: carries no fluid.'))

# ---------- veiculo
for dye, hexc, ptc, enc in DYES:
    fam(f'{dye}_painted_sheet', f'Chapa pintada {ptc}', f'chapa pintada {ptc}', f'{enc} Painted Sheet', ('block', 'slab'), {'all': t_painted(from_color(hexc), 1200 + len(FAM))},
        group='vehicle', recipe=R(['PPP', 'PDP', 'PPP'], {'P': M('iron_plate'), 'D': I(f'{dye}_dye')}, 8), color='COLOR_LIGHT_GREEN' if dye == 'lime' else 'COLOR_' + dye.upper() if dye not in ('white', 'black', 'gray', 'light_gray') else {'white': 'SNOW', 'black': 'COLOR_BLACK', 'gray': 'COLOR_GRAY', 'light_gray': 'COLOR_LIGHT_GRAY'}[dye],
        text=(f'Chapa lisa pintada ({ptc}), para lataria, cabines e fachadas.', f'Smooth {enc.lower()} painted sheet for bodywork, cabins and façades.'))
fam('radiator_grille', 'Grade de radiador', None, 'Radiator Grille', ('facing',), {'front': t_radiator(), 'side': t_chrome(), 'top': t_chrome()},
    group='vehicle', recipe=R(['RR', 'RR'], {'R': M('steel_rod')}, 2), color='METAL',
    text=('Frente cromada de carro e caminhão. Só enfeite: o arrefecimento vem do radiador do motor.', 'Chrome front for cars and trucks. Decoration only: cooling comes from the engine radiator.'))
fam('chrome_block', 'Bloco cromado', 'bloco cromado', 'Chrome Block', ('block', 'slab'), {'all': t_chrome()},
    group='vehicle', recipe=R(['PQ', 'QP'], {'P': M('iron_plate'), 'Q': I('quartz')}, 2), color='METAL',
    text=('Metal polido para frisos, para-choques e detalhes.', 'Polished metal for trims, bumpers and details.'))
fam('upholstery', 'Estofado', 'estofado', 'Upholstery', ('block', 'slab'), {'all': t_upholstery()},
    'wool', group='vehicle', recipe=R(['LW', 'WL'], {'L': I('leather'), 'W': '#minecraft:wool'}, 2), color='COLOR_BLACK',
    text=('Couro capitonê para interiores de cabine, bancos e painéis.', 'Tufted leather for cabin interiors, seats and dashboards.'))

# ---------- fazenda
fam('reinforced_planks', 'Tábuas reforçadas', 'tábuas reforçadas', 'Reinforced Planks', ('block', 'stairs', 'slab'), {'all': t_reinforced_planks()},
    'wood', group='farm', recipe=R(['PN', 'NP'], {'P': '#minecraft:planks', 'N': I('iron_nugget')}, 2), color='WOOD',
    text=('Tábuas com cintas de ferro: celeiros, porteiras e carrocerias.', 'Planks with iron straps: barns, gates and truck beds.'))
fam('barn_planks', 'Tábuas de celeiro', 'tábuas de celeiro', 'Barn Planks', ('block', 'stairs', 'slab'), {'side': t_barn(), 'end': t_barn_top()},
    'wood', group='farm', recipe=R(['PPP', 'PDP', 'PPP'], {'P': '#minecraft:planks', 'D': I('red_dye')}, 8), color='COLOR_RED',
    text=('Tábuas em pé pintadas de vermelho, de celeiro.', 'Upright red-painted barn boards.'))
fam('corrugated_iron', 'Telha de zinco', 'telha de zinco', 'Corrugated Iron', ('block', 'stairs', 'slab'), {'all': t_corrugated()},
    group='farm', recipe=R(['PPP'], {'P': M('iron_plate')}, 4), color='METAL',
    text=('Chapa ondulada de telhado de galpão, silo e garagem.', 'Corrugated sheet for shed, silo and garage roofs.'))
fam('wooden_crate', 'Caixote de madeira', None, 'Wooden Crate', ('block',), {'all': t_crate()},
    'wood', group='farm', recipe=R(['PNP', 'N N', 'PNP'], {'P': '#minecraft:planks', 'N': I('iron_nugget')}, 2), color='WOOD',
    text=('Caixote fechado para empilhar. Só enfeite: não guarda nada.', 'A closed crate to stack. Decoration only: stores nothing.'))
fam('feed_sacks', 'Sacos de ração', None, 'Feed Sacks', ('cube',), {'side': t_sacks(), 'top': t_sacks_top()},
    'wool', group='farm', recipe=R(['PP', 'SS'], {'P': I('paper'), 'S': I('wheat_seeds')}, 1), color='SAND',
    text=('Pilha de sacos de juta para depósitos e estábulos.', 'A pile of burlap sacks for storerooms and stables.'))
fam('steel_fence', 'Cerca de aço', None, 'Steel Fence', ('fence',), {'texture': t_fence()},
    group='farm', recipe=R(['RPR', 'RPR'], {'R': M('steel_rod'), 'P': M('iron_plate')}, 6), color='METAL',
    text=('Cerca de aço para currais, pátios e pistas.', 'Steel fence for pens, yards and tracks.'))
fam('oil_drum', 'Tambor de óleo', None, 'Oil Drum', ('cube',), {'side': t_drum(), 'top': t_drum_top()},
    group='farm', recipe=R(['P', 'B', 'P'], {'P': M('iron_plate'), 'B': I('bucket')}, 1), color='COLOR_RED',
    text=('Tambor de 200 litros, vazio. Só enfeite: o combustível vai nos tanques e galões.', 'A 200-litre drum, empty. Decoration only: fuel goes in tanks and canisters.'))

GROUPS = {'build': ('construção', 'building'), 'factory': ('fábrica e motor', 'factory and engine'), 'vehicle': ('veículo', 'vehicle'), 'farm': ('fazenda', 'farm')}

# ======================================================================== saida
def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False); f.write('\n')

def bs(name, variants=None, multipart=None):
    write(f'{ASSETS}/blockstates/{name}.json', {'variants': variants} if variants is not None else {'multipart': multipart})

def model(name, parent, textures, cutout=False):
    m = {'parent': parent, 'textures': textures}
    if cutout: m['render_type'] = 'minecraft:cutout'
    write(f'{ASSETS}/models/block/{name}.json', m)

def item(name, parent=None, layer=None):
    write(f'{ASSETS}/models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': layer}} if layer else {'parent': parent})

def loot(name, slab=False):
    entry = {'type': 'minecraft:item', 'name': f'mechanica:{name}'}
    if slab:
        entry['functions'] = [{'function': 'minecraft:set_count', 'count': 2.0, 'add': False,
                               'conditions': [{'condition': 'minecraft:block_state_property', 'block': f'mechanica:{name}', 'properties': {'type': 'double'}}]},
                              {'function': 'minecraft:explosion_decay'}]
    write(f'{DATA}/mechanica/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [entry],
          'conditions': [{'condition': 'minecraft:survives_explosion'}]}], 'random_sequence': f'mechanica:blocks/{name}'})

RECIPES = {}
# a cadeia de tecnologias do mod, da raiz para a frente; a receita fica na do ingrediente mais avancado
CHAIN = ['power', 'processing', 'foundry', 'steel', 'heat_treatment', 'machining']
TECH_OF = {'mechanica:iron_plate': 'processing', 'mechanica:copper_plate': 'power', 'mechanica:steel_plate': 'steel', 'mechanica:steel_rod': 'machining'}
def recipe(name, pattern, key, result, count):
    techs = [TECH_OF.get(v, 'power') for v in key.values()]
    tech = max(techs, key=CHAIN.index)
    TECH_OF[f'mechanica:{result}'] = tech
    RECIPES[name] = tech
    write(f'{DATA}/mechanica/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
          'key': {k: {'tag': v[1:]} if v.startswith('#') else {'item': v} for k, v in key.items()}, 'result': {'id': f'mechanica:{result}', 'count': count}})

STAIRS_Y = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
def stairs_states(n):
    v = {}
    for f, y0 in STAIRS_Y.items():
        for half in ('bottom', 'top'):
            for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                m = n + ('' if shape == 'straight' else '_inner' if shape.startswith('inner') else '_outer')
                y = y0
                if shape != 'straight':
                    if half == 'bottom' and shape.endswith('left'): y -= 90
                    if half == 'top' and shape.endswith('right'): y += 90
                d = {'model': f'mechanica:block/{m}'}
                if half == 'top': d['x'] = 180
                if y % 360: d['y'] = y % 360
                if 'x' in d or 'y' in d: d['uvlock'] = True
                v[f'facing={f},half={half},shape={shape}'] = d
    return v

BLOCKS = []  # (id, kind, family, pt, en)
LANG = ({}, {})
def name(n, pt, en): LANG[0][f'block.mechanica.{n}'] = pt; LANG[1][f'block.mechanica.{n}'] = en

def faces(f):
    """Texturas de cima, de lado e de baixo de uma familia."""
    t = f['tex']
    if 'all' in t: a = tex(f['id'], t['all']); return a, a, a
    side = tex(f['id'] + '_side', t['side']); top = tex(f['id'] + '_' + ('end' if 'end' in t else 'top'), t.get('end', t.get('top')))
    return top, side, top

def emit(f):
    i, cut = f['id'], f['cutout']
    shapes = f['shapes']
    top, side, bottom = faces(f) if not set(shapes) & {'pane', 'fence', 'facing', 'axis'} else (None, None, None)
    base = f'mechanica:block/{i}'
    if 'block' in shapes:
        if top == side: model(i, 'minecraft:block/cube_all', {'all': side}, cut)
        else: model(i, 'minecraft:block/cube_column', {'end': top, 'side': side}, cut)
        bs(i, {'': {'model': base}}); item(i, base); BLOCKS.append((i, 'glass' if f['glass'] else 'grate' if cut else 'block', f)); name(i, f['pt'], f['en']); loot(i)
    if 'cube' in shapes:
        model(i, 'minecraft:block/cube_bottom_top', {'top': top, 'side': side, 'bottom': top})
        bs(i, {'': {'model': base}}); item(i, base); BLOCKS.append((i, 'block', f)); name(i, f['pt'], f['en']); loot(i)
    if 'column' in shapes:
        model(i, 'minecraft:block/cube_column', {'end': top, 'side': side})
        bs(i, {'': {'model': base}}); item(i, base); BLOCKS.append((i, 'block', f)); name(i, f['pt'], f['en']); loot(i)
    if 'pillar' in shapes:
        model(i, 'minecraft:block/cube_column', {'end': top, 'side': side}); model(i + '_horizontal', 'minecraft:block/cube_column_horizontal', {'end': top, 'side': side})
        bs(i, {'axis=y': {'model': base}, 'axis=z': {'model': base + '_horizontal', 'x': 90}, 'axis=x': {'model': base + '_horizontal', 'x': 90, 'y': 90}})
        item(i, base); BLOCKS.append((i, 'pillar', f)); name(i, f['pt'], f['en']); loot(i)
    if 'axis' in shapes:
        t = f['tex']; tp = tex(i, t['top']); sd = tex('asphalt', t['side'])
        model(i, 'minecraft:block/cube_bottom_top', {'top': tp, 'side': sd, 'bottom': sd})
        bs(i, {'axis=z': {'model': base}, 'axis=x': {'model': base, 'y': 90}})
        item(i, base); BLOCKS.append((i, 'axis', f)); name(i, f['pt'], f['en']); loot(i)
    if 'facing' in shapes:
        t = f['tex']; fr, sd, tp = tex(i + '_front', t['front']), tex(i + '_side', t['side']), tex(i + '_top', t['top'])
        model(i, 'minecraft:block/orientable', {'front': fr, 'side': sd, 'top': tp})
        bs(i, {f'facing={d}': ({'model': base, 'y': y} if y else {'model': base}) for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))})
        item(i, base); BLOCKS.append((i, 'facing', f)); name(i, f['pt'], f['en']); loot(i)
    if 'stairs' in shapes:
        n = i + '_stairs'; tx3 = {'bottom': bottom, 'top': top, 'side': side}
        for suf, par in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')): model(n + suf, 'minecraft:block/' + par, tx3, cut)
        bs(n, stairs_states(n)); item(n, f'mechanica:block/{n}'); BLOCKS.append((n, 'stairs', f)); name(n, 'Escada de ' + f['de'], f['en'] + ' Stairs'); loot(n)
    if 'slab' in shapes:
        n = i + '_slab'; tx3 = {'bottom': bottom, 'top': top, 'side': side}
        model(n, 'minecraft:block/slab', tx3, cut); model(n + '_top', 'minecraft:block/slab_top', tx3, cut)
        bs(n, {'type=bottom': {'model': f'mechanica:block/{n}'}, 'type=top': {'model': f'mechanica:block/{n}_top'}, 'type=double': {'model': base}})
        item(n, f'mechanica:block/{n}'); BLOCKS.append((n, 'slab', f)); name(n, 'Laje de ' + f['de'], f['en'] + ' Slab'); loot(n, slab=True)
    if 'wall' in shapes:
        n = i + '_wall'
        for suf, par in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'), ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
            model(n + suf, 'minecraft:block/' + par, {'wall': side})
        parts = [{'when': {'up': 'true'}, 'apply': {'model': f'mechanica:block/{n}_post'}}]
        for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for h, suf in (('low', '_side'), ('tall', '_side_tall')):
                a = {'model': f'mechanica:block/{n}{suf}', 'uvlock': True}
                if y: a['y'] = y
                parts.append({'when': {d: h}, 'apply': a})
        bs(n, multipart=parts); item(n, f'mechanica:block/{n}_inventory'); BLOCKS.append((n, 'wall', f)); name(n, 'Muro de ' + f['de'], f['en'] + ' Wall'); loot(n)
    if 'fence' in shapes:
        t = tex(i, f['tex']['texture'])
        for suf, par in (('_post', 'fence_post'), ('_side', 'fence_side'), ('_inventory', 'fence_inventory')): model(i + suf, 'minecraft:block/' + par, {'texture': t})
        parts = [{'apply': {'model': f'mechanica:block/{i}_post'}}]
        for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            a = {'model': f'mechanica:block/{i}_side', 'uvlock': True}
            if y: a['y'] = y
            parts.append({'when': {d: 'true'}, 'apply': a})
        bs(i, multipart=parts); item(i, f'mechanica:block/{i}_inventory'); BLOCKS.append((i, 'fence', f)); name(i, f['pt'], f['en']); loot(i)
    if 'pane' in shapes:
        t = f['tex']; pane = tex(i, t['pane']); edge = tex(i + '_edge', t['edge'])
        for suf in ('post', 'side', 'side_alt', 'noside', 'noside_alt'):
            model(f'{i}_{suf}', f'minecraft:block/template_glass_pane_{suf}', {'pane': pane, 'edge': edge}, True)
        B = lambda s, **r: dict({'model': f'mechanica:block/{i}_{s}'}, **r)
        parts = [{'apply': B('post')}, {'when': {'north': 'true'}, 'apply': B('side')}, {'when': {'east': 'true'}, 'apply': B('side', y=90)},
                 {'when': {'south': 'true'}, 'apply': B('side_alt')}, {'when': {'west': 'true'}, 'apply': B('side_alt', y=90)},
                 {'when': {'north': 'false'}, 'apply': B('noside')}, {'when': {'east': 'false'}, 'apply': B('noside_alt')},
                 {'when': {'south': 'false'}, 'apply': B('noside_alt', y=90)}, {'when': {'west': 'false'}, 'apply': B('noside', y=270)}]
        bs(i, multipart=parts); item(i, layer=pane); BLOCKS.append((i, 'pane', f)); name(i, f['pt'], f['en']); loot(i)
    # receitas: a familia e as variantes da bancada, como as do jogo
    r = f['recipe']
    recipe(i, r['pattern'], r['key'], i, r['count'])
    full = f'mechanica:{i}'
    if 'stairs' in shapes: recipe(i + '_stairs', ['B  ', 'BB ', 'BBB'], {'B': full}, i + '_stairs', 4)
    if 'slab' in shapes: recipe(i + '_slab', ['BBB'], {'B': full}, i + '_slab', 6)
    if 'wall' in shapes: recipe(i + '_wall', ['BBB', 'BBB'], {'B': full}, i + '_wall', 6)

SOUND = {'metal': 'METAL', 'stone': 'STONE', 'wood': 'WOOD', 'copper': 'COPPER', 'glass': 'GLASS', 'wool': 'WOOL'}
STRENGTH = {'metal': '3.0F, 6.0F', 'stone': '2.0F, 6.0F', 'wood': '2.0F, 3.0F', 'copper': '3.0F, 6.0F', 'glass': '0.6F, 1.0F', 'wool': '0.8F, 0.8F'}

def java():
    def const(n): return n.upper()
    lines = []
    by = {b[0]: b for b in BLOCKS}
    for n, kind, f in BLOCKS:
        props = f'BlockBehaviour.Properties.of().mapColor(MapColor.{f["color"]}).strength({STRENGTH[f["sound"]]}).sound(SoundType.{SOUND[f["sound"]]})'
        if f['sound'] in ('metal', 'stone', 'copper'): props += '.requiresCorrectToolForDrops()'
        if f['light']: props += f'.lightLevel(s -> {f["light"]})'
        if kind in ('glass', 'grate', 'pane') or f['cutout']: props += '.noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)'
        if kind == 'glass': props += '.isRedstoneConductor((s, l, p) -> false)'
        base = f['id']
        make = {'block': 'Block::new', 'grate': 'Block::new', 'glass': 'TransparentBlock::new', 'pillar': 'RotatedPillarBlock::new', 'axis': 'DecoAxisBlock::new',
                'facing': 'DecoFacingBlock::new', 'slab': 'SlabBlock::new', 'wall': 'WallBlock::new', 'fence': 'FenceBlock::new', 'pane': 'IronBarsBlock::new',
                'stairs': f'p -> new StairBlock({const(base)}.get().defaultBlockState(), p)'}[kind]
        cls = {'block': 'Block', 'grate': 'Block', 'glass': 'TransparentBlock', 'pillar': 'RotatedPillarBlock', 'axis': 'DecoAxisBlock', 'facing': 'DecoFacingBlock',
               'slab': 'SlabBlock', 'wall': 'WallBlock', 'fence': 'FenceBlock', 'pane': 'IronBarsBlock', 'stairs': 'StairBlock'}[kind]
        lines.append(f'    public static final DeferredBlock<{cls}> {const(n)} = block("{n}", {make},\n            {props});')
    groups = '\n'.join(f'        GROUPS.put("{n}", "{f["group"]}");' for n, k, f in BLOCKS)
    src = f'''package com.mechanica.decoration;

import com.mechanica.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocos de decoracao: construcao, fabrica e motor, veiculo e fazenda. Nenhum tem funcao de maquina.
 *
 * <p>ARQUIVO GERADO por tools/art/deco.py, junto com texturas, modelos, receitas e nomes: mude la, nao aqui.
 */
public final class DecoBlocks {{
    private DecoBlocks() {{}}

    private static final List<DeferredBlock<? extends Block>> ALL = new ArrayList<>();
    /** Grupo de cada bloco (construcao, fabrica, veiculo, fazenda), para a aba e o catalogo. */
    public static final Map<String, String> GROUPS = new LinkedHashMap<>();
    private static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();

    private static <T extends Block> DeferredBlock<T> block(String id, Function<BlockBehaviour.Properties, T> make, BlockBehaviour.Properties properties) {{
        DeferredBlock<T> b = ModBlocks.REGISTER.registerBlock(id, make, properties);
        ALL.add(b);
        return b;
    }}

{chr(10).join(lines)}

    static {{
{groups}
    }}

    /** Chamado no fim do registro de blocos: so garante que esta classe carregou a tempo. */
    public static void init() {{}}

    /** Os itens dos blocos, no registro de itens do mod. */
    public static void registerItems(DeferredRegister.Items items) {{
        ALL.forEach(b -> ITEMS.add(items.registerSimpleBlockItem(b)));
    }}

    public static List<DeferredBlock<? extends Block>> blocks() {{
        return Collections.unmodifiableList(ALL);
    }}

    public static List<DeferredItem<BlockItem>> items() {{
        return Collections.unmodifiableList(ITEMS);
    }}
}}
'''
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    open(JAVA, 'w').write(src)

def tags():
    mine = {b for b, k, f in BLOCKS}
    sets = {'mineable/pickaxe': [b for b, k, f in BLOCKS if f['sound'] != 'wood'], 'mineable/axe': [b for b, k, f in BLOCKS if f['sound'] == 'wood']}
    for k in ('stairs', 'slab', 'wall', 'fence'):
        sets[{'slab': 'slabs', 'stairs': 'stairs', 'wall': 'walls', 'fence': 'fences'}[k]] = [b for b, kk, f in BLOCKS if kk == k]
    for tag, ids in sets.items():
        for kind in ('block',) + (('item',) if not tag.startswith('mineable') else ()):
            path = f'{DATA}/minecraft/tags/{kind}/{tag}.json'
            o = json.load(open(path)) if os.path.exists(path) else {'replace': False, 'values': []}
            o['values'] = [v for v in o['values'] if not (v.startswith('mechanica:') and v.split(':')[1] in mine)] + [f'mechanica:{b}' for b in ids]
            write(path, o)

def unlock():
    """Cada receita entra no livro com a tecnologia do seu ingrediente mais avancado."""
    for tech in CHAIN:
        path = f'{DATA}/mechanica/advancement/unlock/{tech}.json'
        o = json.load(open(path))
        o.setdefault('rewards', {}).setdefault('recipes', [])
        o['rewards']['recipes'] = [r for r in o['rewards']['recipes'] if r.split(':')[1] not in RECIPES] + [f'mechanica:{r}' for r, t in RECIPES.items() if t == tech]
        write(path, o)

def lang():
    for k, l in enumerate(('pt_br', 'en_us')):
        path = f'{ASSETS}/lang/{l}.json'
        o = json.load(open(path))
        o = {a: b for a, b in o.items() if a not in LANG[k] and not a.startswith('itemGroup.mechanica.deco')}
        o.update(LANG[k]); o['itemGroup.mechanica.deco'] = ('Mechanica: decoração', 'Mechanica: decoration')[k]
        with open(path, 'w') as f:
            json.dump(o, f, indent=2, ensure_ascii=False); f.write('\n')

def catalog():
    """Entradas para tools/manual/catalog_data.py: uma pagina por bloco e, na pagina do bloco cheio, as variantes juntas."""
    out = []
    for n, kind, f in BLOCKS:
        host = {'stairs': f'{n}[facing=south,half=bottom,shape=straight]', 'slab': f'{n}[type=bottom]', 'pillar': f'{n}[axis=y]', 'axis': f'{n}[axis=z]',
                'facing': f'{n}[facing=south]'}.get(kind, n)
        g = GROUPS[f['group']]
        pt, en = f['text']
        if kind in ('stairs', 'slab', 'wall'):
            what = {'stairs': ('Escada', 'Stairs'), 'slab': ('Laje', 'Slab'), 'wall': ('Muro', 'Wall')}[kind]
            pt = f'{what[0]} de {f["de"]}. {pt}'; en = f'{f["en"]} {what[1].lower()}. {en}'
        made = ('Decoração de ' + g[0] + ': feita na bancada.', g[1].capitalize() + ' decoration: made on the crafting table.')
        out.append(dict(id=n, pt=f'{pt} {made[0]}', en=f'{en} {made[1]}', host=host, family=f['id'], kind=kind))
    write(f'{MOD}/tools/manual/deco_entries.json', out)

if __name__ == '__main__':
    for f in FAM: emit(f)
    os.makedirs(f'{ASSETS}/textures/block', exist_ok=True)
    for n, t in TEX.items(): t.im.save(f'{ASSETS}/textures/block/{n}.png')
    java(); tags(); unlock(); lang(); catalog()
    print(len(BLOCKS), 'blocos,', len(TEX), 'texturas,', len(RECIPES), 'receitas')
