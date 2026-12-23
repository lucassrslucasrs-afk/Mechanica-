"""Desenho de cada bloco: texturas, corpo parado e pecas que se movem."""
from kit import *
T, B, P, PARTS = {}, {}, {}, {}   # texturas, modelos parados, modelos moveis, pecas de cada bloco (para o item)
K = 'mechanica:block/'
def tex(n, t): T[n] = t; return K + n
def model(name, textures, els, particle=None): B[name] = (textures, els, particle or next(iter(textures.values())))
def part(name, textures, els): P[name] = (textures, els, next(iter(textures.values())))

# ---------- materiais comuns ----------
slate = tex('casing_slate', panel(SLATE, 1)); steel = tex('casing_steel', panel(STEEL, 2)); brass = tex('casing_brass', panel(BRASS, 3))
copper = tex('casing_copper', panel(COPPER, 4)); dark = tex('casing_dark', panel(DARK, 5, rivets=False, grain=.12))
timber = tex('casing_timber', planks(WOOD, 6)); timber_up = tex('casing_timber_upright', planks(WOOD, 7, across=False))
fire_brick = tex('fire_brick', bricks(BRICK, 8)); rock = tex('casing_stone', panel(STONE, 9, rivets=False, grain=.45))
red = tex('paint_red', panel(RED, 10)); green = tex('paint_green', panel(GREEN, 11)); blue = tex('paint_blue', panel(BLUE, 12))
teal = tex('paint_teal', panel(TEAL, 13)); purple = tex('paint_purple', panel(PURPLE, 14)); orange = tex('paint_orange', panel(ORANGE, 15)); cream = tex('paint_cream', panel(CREAM, 16))
s_steel = tex('metal_steel', Tex(fill=STEEL[2]).grain(STEEL, 21, .3)); s_brass = tex('metal_brass', Tex(fill=BRASS[2]).grain(BRASS, 22, .3))
s_copper = tex('metal_copper', Tex(fill=COPPER[2]).grain(COPPER, 23, .3)); s_dark = tex('metal_dark', Tex(fill=DARK[2]).grain(DARK, 24, .3)); s_slate = tex('metal_slate', Tex(fill=SLATE[2]).grain(SLATE, 25, .3))
shaft_t = tex('shaft', rod(STEEL)); shaft_x = tex('shaft_across', rod(STEEL, True)); brass_rod = tex('rod_brass', rod(BRASS)); 
h = Tex(fill=DARK[1])
for y in range(16):
    for x in range(16): h.px(x, y, (YELLOW[2] if (x + y) % 8 < 4 else DARK[1]) if y % 16 else (YELLOW[3] if (x + y) % 8 < 4 else DARK[2]))
hazard = tex('hazard', h)
belt = Tex(fill=HIDE[2]).grain(HIDE, 31, .35)
for y in range(16): belt.px(0, y, HIDE[0]).px(1, y, HIDE[1]).px(14, y, HIDE[1]).px(15, y, HIDE[0])
belt = tex('belt', belt)
g = Tex()
for i in range(16):
    for j in range(16):
        if i % 4 == 0 or j % 4 == 0: g.px(i, j, STEEL[3] if (i + j) % 8 < 4 else STEEL[1])
mesh = tex('mesh', g)
gl = Tex(fill=None)
for i in range(16):
    for j in range(16): gl.px(i, j, (150, 200, 215, 60))
for i in range(3): gl.px(3 + i, 7 - i, (235, 250, 255, 150)).px(4 + i, 8 - i, (235, 250, 255, 110))
gl.frame(0, 0, 15, 15, (190, 220, 228, 150), (120, 160, 172, 150)); glass = tex('glass', gl)

def frames(fn, n):
    t = Tex(16, 16 * n)
    for k in range(n): t.im.paste(fn(k).im, (0, 16 * k))
    return t
def molten(k):
    import math
    t = Tex(fill=FIRE[2])
    for y in range(16):
        for x in range(16):
            v = math.sin((x + 2 * k) * math.pi / 8) + math.sin((y * 2 + k * 2) * math.pi / 8) + math.sin((x + y + 4 * k) * math.pi / 8)
            t.px(x, y, FIRE[4] if v > 1.9 else FIRE[3] if v > .7 else FIRE[2] if v > -.9 else FIRE[1])
    return t
ANIM = {'molten': 4, 'embers': 3, 'screen_wave': 3}
molten_t = tex('molten', frames(molten, 8))
def embers(k):
    r = random.Random(77); t = Tex(fill=FIRE[0])
    for y in range(16):
        for x in range(16):
            hgt = 5 + r.randrange(6); v = (y + ((k + x * 3) % 4)) - (15 - hgt)
            t.px(x, y, DARK[0] if v < 0 else FIRE[1] if v < 2 else FIRE[2] if v < 5 else FIRE[3] if v < 8 else FIRE[4])
    return t
embers_t = tex('embers', frames(embers, 4)); cold = tex('cold_fire', Tex(fill=DARK[0]).grain(DARK, 41, .5))

def feet(t, y=3): return [box((0, 0, 0), (16, y, 16), t)]
BEAR = [box((4, 4, 13), (12, 12, 15.9), '#bear')]     # mancal por onde o eixo entra, atras
part('stub', {'a': shaft_x, 'e': steel}, [box((6, 6, 12), (10, 10, 16), '#a', north='#e', south='#e')])
PARTS_OF = {}
def machine(name, textures, els, parts, stub=True, on=None):
    textures = dict(textures); textures.setdefault('bear', brass)
    model(name, textures, els + (BEAR if stub else []))
    if on: t = dict(textures); t.update(on); model(name + '_on', t, els + (BEAR if stub else []))
    PARTS_OF[name] = (['stub'] if stub else []) + parts

# ---------- eixo e engrenagens ----------
part('shaft', {'a': shaft_t, 'e': steel}, [box((6, 0, 6), (10, 16, 10), '#a', up='#e', down='#e'), box((6.3, .02, 6.3), (9.7, 15.98, 9.7), '#a', rot=('y', 45, (8, 8, 8)), up='#e', down='#e')])
model('shaft', {'particle0': s_steel}, [], s_steel); PARTS_OF['shaft'] = ['shaft']

# ---------- motor ----------
fe = panel(SLATE, 51); fe.rect(3, 5, 12, 13, DARK[0]).frame(2, 4, 13, 14, COPPER[3], COPPER[0]); 
for x in (5, 8, 11): fe.rect(x, 5, x, 13, SLATE[1])
fe.rect(2, 1, 13, 2, COPPER[2]).rect(2, 1, 13, 1, COPPER[3])
T['fuel_engine_front'] = fe
def grate(k):
    e = embers(k); t = Tex(); t.im.paste(fe.im); 
    for y in range(5, 14):
        for x in range(3, 13):
            if x not in (5, 8, 11): t.px(x, y, e.im.getpixel((x, y + 1)))
    return t
T['fuel_engine_front_on'] = frames(grate, 4); ANIM['fuel_engine_front_on'] = 3
machine('fuel_engine', {'a': slate, 'front': K + 'fuel_engine_front', 'c': copper, 'd': dark, 's': s_steel, 'b': timber},
    [box((0, 0, 0), (16, 2, 16), '#b'), box((1, 2, 1), (15, 11, 13), '#a', north='#front'), box((3, 11, 2), (6, 16, 5), '#d'), box((2.5, 14, 1.5), (6.5, 15, 5.5), '#c'),
     box((9, 11, 3), (14, 14, 11), '#c'), box((10, 11.5, 2), (13, 13.5, 3), '#d'), box((3, 11, 8), (7, 12, 12), '#d')],
    ['flywheel', 'piston'], on={'front': K + 'fuel_engine_front_on'})
part('flywheel', {'a': s_dark, 'h': brass, 'r': red}, wheel('x', (15.2, 8, 8), 5.6, 1.4, '#a', hub='#h', hubr=1.4, depth=1.6) + [box((14.4, 3, 7.4), (16, 13, 8.6), '#r'), box((14.41, 7.4, 3), (15.99, 8.6, 13), '#r')])
part('piston', {'a': s_steel, 'b': brass}, [box((10.8, 11.8, 10), (12.2, 13.2, 14.5), '#a'), box((10.2, 11.2, 13.6), (12.8, 13.8, 15), '#b')])

# ---------- processamento ----------
pf = panel(SLATE, 52)
machine('press', {'a': slate, 'r': red, 'd': dark, 's': s_steel, 'h': hazard},
    feet('#a', 4) + [box((3, 4, 3), (13, 5, 13), '#d'), box((0, 4, 5), (3, 12, 12), '#a'), box((13, 4, 5), (16, 12, 12), '#a'), box((0, 12, 2), (16, 16, 14), '#r'), box((3, 4, 12), (13, 12, 13), '#a')], ['press_ram'])
part('press_ram', {'a': s_steel, 'b': steel, 'h': hazard}, [box((6.5, 11, 6.5), (9.5, 15.6, 9.5), '#a'), box((3.5, 9, 3.5), (12.5, 11.4, 11.8), '#b')])
machine('crusher', {'a': rock, 'h': hazard, 'd': dark, 's': slate},
    feet('#s', 3) + [box((0, 3, 0), (16, 10, 2), '#a'), box((0, 3, 14), (16, 10, 16), '#a'), box((0, 3, 2), (2, 10, 14), '#a'), box((14, 3, 2), (16, 10, 14), '#a'), box((2, 3, 2), (14, 4, 14), '#d'),
     box((0, 10, 0), (16, 13, 1.5), '#h'), box((0, 10, 14.5), (16, 13, 16), '#h'), box((0, 10, 1.5), (1.5, 13, 14.5), '#h'), box((14.5, 10, 1.5), (16, 13, 14.5), '#h')], ['crusher_left', 'crusher_right'])
for side, x in (('left', 5.1), ('right', 10.9)): part('crusher_' + side, {'a': s_steel, 'b': s_dark}, [box((x - 2, 7, 2.2), (x + 2, 11, 13.8), '#b'), box((x - 2, 7, 2.3), (x + 2, 11, 13.7), '#b', rot=('z', 45, (x, 9, 8)))]
    + [box((x - 2.7, 8.3, z), (x + 2.7, 9.7, z + 1.6), '#a') for z in (3, 7.2, 11.2)] + [box((x - .7, 6.3, z), (x + .7, 11.7, z + 1.6), '#a') for z in (5, 9.2)])
machine('shredder', {'a': green, 'd': dark, 's': slate, 'm': s_steel},
    feet('#s', 3) + [box((0, 3, 0), (16, 9, 1), '#a'), box((0, 3, 15), (16, 9, 16), '#a'), box((0, 3, 1), (1, 9, 15), '#a'), box((15, 3, 1), (16, 9, 15), '#a'), box((1, 3, 1), (15, 4, 15), '#d'),
     box((0, 9, 0), (3, 16, 1), '#a'), box((13, 9, 0), (16, 16, 1), '#a'), box((0, 9, 1), (1, 16, 16), '#a'), box((15, 9, 1), (16, 16, 16), '#a'), box((1, 9, 15), (15, 16, 16), '#a')], ['shredder_left', 'shredder_right'])
for side, x, o in (('left', 5, 0), ('right', 11, 1.3)):
    e = [box((x - .8, 8.2, 1), (x + .8, 9.8, 15), '#b')]
    for z in range(2 , 14, 3):
        z += o; e += [box((x - 3, 7.9, z), (x + 3, 10.1, z + 1), '#a'), box((x - 1.1, 6, z + .02), (x + 1.1, 12, z + .98), '#a'), box((x - 2.2, 6.8, z + .04), (x + 2.2, 11.2, z + .96), '#a', rot=('z', 45, (x, 9, 8)))]
    part('shredder_' + side, {'a': s_steel, 'b': s_dark}, e)
machine('grinder', {'a': timber, 'u': timber_up, 'st': rock, 'd': dark, 's': s_steel},
    [box((0, 0, 0), (16, 5, 16), '#a'), box((2, 5, 2), (14, 7, 14), '#st'), box((0, 5, 0), (2, 16, 2), '#u'), box((14, 5, 0), (16, 16, 2), '#u'), box((0, 5, 14), (2, 16, 16), '#u'), box((14, 5, 14), (16, 16, 16), '#u'),
     box((0, 14, 7), (16, 16, 9), '#a'), box((5, 1, -.01), (11, 4, .5), '#d')], ['millstone'])
ms = Tex(fill=STONE[2]).grain(STONE, 61, .5)
for i in range(16):
    for a, b in ((i, 8), (8, i), (i, i), (i, 15 - i)): ms.px(a, b, STONE[0])
tex('millstone', ms)
part('millstone', {'a': rock, 't': K + 'millstone', 'h': s_brass}, [dict(e, faces={k: (dict(v, texture='#t') if k == 'up' else v) for k, v in e['faces'].items()}) for e in wheel('y', (8, 9, 8), 5.6, 4, '#a')] + [box((7, 11, 7), (9, 14, 9), '#h'), box((9, 11, 7.4), (12.4, 11.6, 8.6), '#h')])
machine('mixer', {'a': copper, 'd': dark, 's': slate, 'c': cream, 'w': s_copper},
    feet('#s', 2) + [box((1, 2, 1), (15, 11, 2.5), '#a'), box((1, 2, 13.5), (15, 11, 15), '#a'), box((1, 2, 2.5), (2.5, 11, 13.5), '#a'), box((13.5, 2, 2.5), (15, 11, 13.5), '#a'), box((2.5, 2, 2.5), (13.5, 6, 13.5), '#c'),
     box((.5, 10, .5), (15.5, 11.5, 1), '#w'), box((.5, 10, 15), (15.5, 11.5, 15.5), '#w'), box((.5, 10, 1), (1, 11.5, 15), '#w'), box((15, 10, 1), (15.5, 11.5, 15), '#w'), box((6, 11, 12), (10, 16, 16), '#s'), box((6, 14, 5), (10, 16, 12), '#s')], ['whisk'])
part('whisk', {'a': s_steel}, [box((7.3, 6, 7.3), (8.7, 14, 8.7), '#a'), box((4, 6.2, 7.5), (12, 7.2, 8.5), '#a'), box((7.5, 6.2, 4), (8.5, 7.2, 12), '#a'), box((4, 6.2, 7.5), (5, 10, 8.5), '#a'), box((11, 6.2, 7.5), (12, 10, 8.5), '#a'), box((7.5, 6.2, 4), (8.5, 9, 5), '#a'), box((7.5, 6.2, 11), (8.5, 9, 12), '#a')])
machine('separator', {'a': blue, 'd': dark, 's': slate, 'w': timber, 'sp': s_steel},
    feet('#s', 2) + [box((1, 2, 1), (15, 6, 15), '#d'), box((0, 2, 0), (3, 9, 3), '#a'), box((13, 2, 0), (16, 9, 3), '#a'), box((0, 2, 13), (3, 9, 16), '#a'), box((13, 2, 13), (16, 9, 16), '#a'), box((0, 2, 5), (1, 6, 11), '#a'), box((15, 2, 5), (16, 6, 11), '#a')], ['sieve'])
part('sieve', {'a': timber, 'm': mesh}, [box((1, 9, 1), (15, 13, 2.5), '#a'), box((1, 9, 13.5), (15, 13, 15), '#a'), box((1, 9, 2.5), (2.5, 13, 13.5), '#a'), box((13.5, 9, 2.5), (15, 13, 13.5), '#a'), box((2.5, 10, 2.5), (13.5, 10.2, 13.5), '#m', skip=('north', 'south', 'east', 'west'))])
machine('compactor', {'a': orange, 'd': dark, 's': slate, 'm': s_steel, 'c': s_copper},
    feet('#s', 3) + [box((0, 3, 3), (3, 13, 13), '#a'), box((13, 3, 3), (16, 13, 13), '#a'), box((3, 3, 12), (13, 13, 14), '#s'), box((3, 3, 3), (13, 4, 12), '#d'), box((1, 13, 5), (15, 15, 11), '#s'), box((3, 12, 6), (13, 13, 10), '#d')], ['ram_left', 'ram_right'])
part('ram_left', {'a': s_steel, 'b': steel}, [box((2, 7, 6.5), (5, 10, 9.5), '#a'), box((4, 4.2, 3.6), (5.6, 11.8, 11.8), '#b')])
part('ram_right', {'a': s_steel, 'b': steel}, [box((11, 7, 6.5), (14, 10, 9.5), '#a'), box((10.4, 4.2, 3.6), (12, 11.8, 11.8), '#b')])

# ---------- maquinas-ferramenta ----------
machine('saw', {'a': timber, 'u': timber_up, 'st': steel, 'd': dark, 's': s_slate},
    [box((0, 0, 0), (3, 9, 3), '#u'), box((13, 0, 0), (16, 9, 3), '#u'), box((0, 0, 13), (3, 9, 16), '#u'), box((13, 0, 13), (16, 9, 16), '#u'), box((1, 2, 1), (15, 4, 15), '#a'), box((3, 4, 5), (13, 9, 14), '#d'), box((0, 9, 0), (7.4, 11, 16), '#st'), box((8.6, 9, 0), (16, 11, 16), '#st'), box((7.4, 9, 13.5), (8.6, 11, 16), '#st'), box((2, 11, 1), (3, 12, 15), '#a')], ['saw_blade'])
part('saw_blade', {'a': s_steel, 'h': brass}, wheel('x', (8, 9.5, 7.6), 4.6, .6, '#a', teeth=16, tooth=.9, hub='#h', hubr=1.2, depth=1))
machine('lathe', {'a': teal, 's': slate, 'd': dark, 'm': s_steel, 'b': brass},
    feet('#s', 3) + [box((0, 3, 2), (16, 6, 14), '#a'), box((0, 6, 3), (5, 13, 13), '#a'), box((13, 6, 5), (16, 11, 11), '#a'), box((5, 6, 5), (13, 6.8, 6.5), '#m'), box((5, 6, 9.5), (13, 6.8, 11), '#m'), box((1, 10, 2.4), (4, 12, 3), '#b')], ['lathe_work', 'lathe_tool'])
part('lathe_work', {'a': s_brass, 'b': s_steel, 'c': shaft_x}, wheel('x', (6, 9, 8), 2.8, 2, '#a') + [box((7, 8, 7), (13, 10, 9), '#b'), box((7.1, 8.1, 7.1), (12.9, 9.9, 8.9), '#b', rot=('x', 45, (10, 9, 8)))])
part('lathe_tool', {'a': s_dark, 'b': s_brass}, [box((8, 6.8, 3), (11, 8.6, 6.4), '#a'), box((9, 8.4, 4), (10, 9.3, 7), '#b')])
machine('drill', {'a': blue, 's': slate, 'd': dark, 'm': steel, 'b': brass},
    feet('#s', 3) + [box((5, 3, 10), (11, 16, 15), '#a'), box((3, 3, 2), (13, 5, 10), '#m'), box((4, 12, 2), (12, 16, 10), '#a'), box((12, 12.8, 4), (13.4, 15.2, 8), '#b')], ['drill_bit'])
part('drill_bit', {'a': s_steel, 'b': s_brass, 'c': s_dark}, [box((6.5, 10, 4.5), (9.5, 13, 7.5), '#b'), box((6.5, 10.02, 4.5), (9.5, 12.98, 7.5), '#b', rot=('y', 45, (8, 11, 6))), box((7.2, 6, 5.2), (8.8, 10, 6.8), '#a'), box((6.9, 8.6, 5.6), (9.1, 9.2, 6.4), '#c'), box((7.6, 7.2, 4.9), (8.4, 7.8, 7.1), '#c')])
machine('mill', {'a': purple, 's': slate, 'd': dark, 'm': steel, 'b': brass},
    feet('#s', 3) + [box((3, 3, 11), (13, 16, 15), '#a'), box((5, 11, 3), (11, 16, 11), '#a'), box((5, 3, 4), (11, 5, 11), '#d'), box((13, 6, 11.5), (14.5, 9, 14.5), '#b')], ['mill_table', 'mill_cutter'])
part('mill_table', {'a': steel, 'b': s_copper}, [box((2, 5, 3), (14, 6.5, 10.5), '#a'), box((6, 6.5, 5), (10, 8, 9), '#b')])
part('mill_cutter', {'a': s_steel, 'b': s_brass}, [box((7, 9.6, 6), (9, 12, 8), '#b')] + wheel('y', (8, 8.9, 7), 1.6, 1.4, '#a', teeth=8, tooth=.6))
af = panel(CREAM, 55); af.rect(2, 9, 13, 12, DARK[1]); [af.px(x, 10, GLOW[3]) for x in (4, 5, 6, 9)]; af.px(11, 11, RED[3]); af.rect(2, 3, 13, 6, CREAM[1]).frame(2, 3, 13, 6, CREAM[0], CREAM[4])
machine('assembler', {'a': cream, 'f': tex('assembler_front', af), 's': slate, 'd': dark, 'b': brass, 'm': s_steel},
    [box((0, 0, 0), (16, 9, 16), '#a', north='#f'), box((1, 9, 1), (15, 9.8, 15), '#d'), box((1, 9, 9), (4, 11, 12), '#b'), box((12, 9, 9), (15, 11, 12), '#b'), box((6, 9.8, 4), (10, 10.6, 8), '#m')], ['arm_left', 'arm_right'])
for side, x, d in (('left', 2.5, 1), ('right', 13.5, -1)):
    a, b = (x, x + 5 * d) if d > 0 else (x - 5, x)
    part('arm_' + side, {'a': s_brass, 'b': s_dark}, [box((x - .9, 11, 9.6), (x + .9, 14.6, 11.4), '#a'), box((x - .7, 13.4, 5.4), (x + .7, 14.6, 10), '#a'), box((x - .5, 10.8, 5.4), (x + .5, 13.4, 6.4), '#b'), box((x - 1.2, 13, 9.3), (x + 1.2, 15, 11.7), '#b')])

# ---------- metalurgia ----------
ff = bricks(BRICK, 56); ff.rect(4, 6, 11, 14, DARK[0]).frame(3, 5, 12, 15, DARK[3], DARK[0]); ff.rect(5, 5, 10, 5, SLATE[3])
fo = bricks(BRICK, 56); fo.frame(3, 5, 12, 15, DARK[3], DARK[0]); fo.rect(5, 5, 10, 5, SLATE[3])
def fglow(k):
    t = Tex(); t.im.paste(fo.im); e = embers(k)
    for y in range(6, 15):
        for x in range(4, 12): t.px(x, y, e.im.getpixel((x, y)))
    return t
T['foundry_front'] = ff; T['foundry_front_on'] = frames(fglow, 4); ANIM['foundry_front_on'] = 3
machine('foundry', {'a': fire_brick, 'f': K + 'foundry_front', 'i': slate, 'm': cold, 'k': s_dark},
    [box((0, 0, 0), (16, 11, 16), '#a', north='#f', up='#m'), box((0, 11, 0), (16, 16, 2), '#a'), box((0, 11, 14), (16, 16, 16), '#a'), box((0, 11, 2), (2, 16, 14), '#a'), box((14, 11, 2), (16, 16, 14), '#a'), box((2, 11, 2), (14, 14, 14), '#m', skip=('down', 'north', 'south', 'east', 'west')),
     box((-.2, 12, -.2), (16.2, 13.5, .2), '#i'), box((-.2, 12, 15.8), (16.2, 13.5, 16.2), '#i'), box((-.2, 12, .2), (.2, 13.5, 15.8), '#i'), box((15.8, 12, .2), (16.2, 13.5, 15.8), '#i'), box((6, 13, -2), (10, 14, 2), '#k')], [], stub=False, on={'f': K + 'foundry_front_on', 'm': molten_t})
hf = panel(SLATE, 57); hf.rect(3, 4, 12, 14, DARK[0]).frame(2, 3, 13, 15, COPPER[3], COPPER[0]); hf.rect(4, 8, 11, 8, SLATE[1]); hf.rect(7, 9, 8, 10, BRASS[3])
def hglow(k):
    t = Tex(); t.im.paste(hf.im); c = [FIRE[2], FIRE[3], FIRE[3], FIRE[2]][k]
    t.rect(4, 5, 11, 7, c); t.rect(4, 9, 6, 13, c); t.rect(9, 9, 11, 13, c); t.rect(5, 6, 10, 6, FIRE[4]); return t
T['heat_treater_front'] = hf; T['heat_treater_front_on'] = frames(hglow, 4); ANIM['heat_treater_front_on'] = 5
machine('heat_treater', {'a': slate, 'f': K + 'heat_treater_front', 'c': copper, 'd': dark, 'p': s_copper, 'b': fire_brick},
    [box((0, 0, 0), (16, 3, 16), '#b'), box((1, 3, 1), (15, 12, 15), '#a', north='#f'), box((2, 12, 2), (14, 14, 14), '#a'), box((4, 14, 4), (12, 15, 12), '#c'), box((10, 14, 9), (13, 16, 12), '#d'), box((.2, 4, 4), (1, 11, 6), '#p'), box((15, 4, 4), (15.8, 11, 6), '#p'), box((.2, 4, 10), (1, 11, 12), '#p'), box((15, 4, 10), (15.8, 11, 12), '#p')], [], stub=False, on={'f': K + 'heat_treater_front_on'})
machine('casting_table', {'a': rock, 'i': slate, 'd': cold, 'k': s_dark},
    [box((1, 0, 1), (4, 8, 4), '#i'), box((12, 0, 1), (15, 8, 4), '#i'), box((1, 0, 12), (4, 8, 15), '#i'), box((12, 0, 12), (15, 8, 15), '#i'), box((0, 8, 0), (16, 10, 16), '#a'), box((0, 10, 0), (16, 13, 2), '#a'), box((0, 10, 14), (16, 13, 16), '#a'), box((0, 10, 2), (2, 13, 14), '#a'), box((14, 10, 2), (16, 13, 14), '#a'), box((2, 10, 2), (14, 10.1, 14), '#d')], [], stub=False)

# ---------- eixo com comando (norte = saida) ----------
model('clutch', {'a': slate, 'r': red, 's': s_steel}, [box((2, 0, 2), (14, 3, 14), '#a'), box((2, 3, 5.5), (4, 14, 10.5), '#a'), box((12, 3, 5.5), (14, 14, 10.5), '#a'), box((4, 12.5, 5.5), (12, 14, 10.5), '#a'), box((11.5, 14, 7), (13, 16, 9), '#r')])
part('clutch_in', {'a': shaft_x, 'e': steel, 'd': s_dark}, [box((6, 6, 8.4), (10, 10, 16), '#a', south='#e')] + wheel('z', (8, 8, 9.2), 3.9, 1.4, '#d'))
part('clutch_out', {'a': shaft_x, 'e': steel, 'd': s_copper}, [box((6, 6, 0), (10, 10, 7.6), '#a', north='#e')] + wheel('z', (8, 8, 6.8), 3.9, 1.4, '#d'))
PARTS_OF['clutch'] = ['clutch_in', 'clutch_out']
model('speed_controller', {'a': brass, 'd': dark, 's': slate, 'g': glass}, [box((1, 0, 1), (15, 3, 15), '#s'), box((1, 3, 1), (15, 15, 3), '#a'), box((1, 3, 13), (15, 15, 15), '#a'), box((1, 3, 3), (3, 15, 13), '#a'), box((13, 3, 3), (15, 15, 13), '#a'), box((3, 14.2, 3), (13, 14.8, 13), '#g')])
part('speed_in', {'a': shaft_x, 'e': steel, 'g': s_brass}, [box((6, 6, 9), (10, 10, 16), '#a', south='#e')] + wheel('z', (8, 8, 10.5), 4.2, 2, '#g', teeth=8, tooth=1))
part('speed_out', {'a': shaft_x, 'e': steel, 'g': s_copper}, [box((6, 6, 0), (10, 10, 7), '#a', north='#e')] + wheel('z', (8, 8, 5.5), 3.2, 2, '#g', teeth=8, tooth=1))
PARTS_OF['speed_controller'] = ['speed_in', 'speed_out']

# ---------- automacao (presos na face norte, mostrador para o sul) ----------
def gauge(on):
    t = Tex(fill=BRASS[2]).frame(0, 0, 15, 15, BRASS[4], BRASS[0]); t.disc(7.5, 7.5, 6.4, BRASS[1]).disc(7.5, 7.5, 5.6, CREAM[4])
    for x, y in ((3, 8), (4, 5), (7, 3), (8, 3), (11, 5), (12, 8)): t.px(x, y, DARK[2])
    pts = ((8, 8), (9, 7), (10, 6), (11, 6)) if on else ((7, 8), (6, 7), (5, 6), (4, 6))
    [t.px(x, y, RED[2]) for x, y in pts]; t.rect(7, 8, 8, 9, DARK[1]); t.rect(6, 12, 9, 12, GLOW[3] if on else RED[1]); return t
tex('sensor_front', gauge(False)); tex('sensor_front_on', gauge(True))
for n, f in (('sensor', 'sensor_front'), ('sensor_on', 'sensor_front_on')):
    model(n, {'a': s_brass, 'f': K + f, 's': slate, 'c': s_copper}, [box((4, 4, 0), (12, 12, 1), '#s'), box((4.5, 4.5, 1), (11.5, 11.5, 4), '#a', south={'texture': '#f', 'uv': [0, 0, 16, 16]}), box((7, 3, 1), (9, 4.5, 3), '#c')])
mc = panel(SLATE, 58, rivets=False); mc.rect(5, 2, 10, 13, DARK[1]).frame(4, 1, 11, 14, SLATE[4], SLATE[0]); mc.rect(7, 3, 8, 12, DARK[0]); mc.rect(5, 12, 6, 12, GLOW[2]); mc.rect(9, 12, 10, 12, RED[2])
model('machine_controller', {'a': s_slate, 'f': tex('machine_controller_front', mc), 'r': red, 's': s_steel}, [box((4, 4, 0), (12, 12, 3), '#a', south={'texture': '#f', 'uv': [0, 0, 16, 16]}), box((7.4, 7.6, 3), (8.6, 10.6, 4.2), '#s'), box((7, 10, 3), (9, 11.6, 5), '#r')])
def circuit(on):
    t = Tex(fill=GREEN[1]).grain(GREEN, 59, .15).frame(0, 0, 15, 15, GREEN[3], GREEN[0]); c = RED[3] if on else BRASS[2]; d = FIRE[3] if on else BRASS[3]
    [t.px(8 if x == 8 else 7, x, c) for x in range(1, 5)]; [t.px(7, y, c) for y in range(1, 15)]; [t.px(x, 8, c) for x in range(1, 15)]; [t.px(3, y, c) for y in range(8, 13)]; [t.px(12, y, c) for y in range(3, 9)]
    for x, y in ((7, 1), (7, 14), (1, 8), (14, 8), (3, 12), (12, 3)): t.px(x, y, d).px(x + 1 if x < 14 else x - 1, y, d)
    return t
for n, on in (('logic_module', 0), ('logic_module_on', 1)):
    led = tex('lamp_red_on' if on else 'lamp_red', Tex(fill=RED[3 if on else 0]).grain([RED[1], RED[1], RED[2], FIRE[3] if on else RED[1], RED[4]], 60, .4))
    model(n, {'a': tex(n + '_top', circuit(on)), 's': s_slate, 'd': dark, 'l': led, 'b': s_brass}, [box((0, 0, 0), (16, 2, 16), '#s', up='#a'), box((5, 2, 6), (11, 3.8, 11), '#d'), box((6, 2, 2), (7.2, 5, 3.2), '#b'), box((8.8, 2, 2), (10, 5, 3.2), '#b'), box((5.7, 5, 1.7), (7.5, 6.6, 3.5), '#l'), box((8.5, 5, 1.7), (10.3, 6.6, 3.5), '#l')] + [box((x, 2, z), (x + .8, 2.6, z + .8), '#b') for x in (4.2, 11) for z in (7, 9)])
def cside(mode):
    t = panel(DARK, 61, rivets=False); t.frame(1, 1, 14, 9, SLATE[1], SLATE[3]).rect(2, 2, 13, 8, (10, 22, 16)); g = {0: GLOW[1], 1: GLOW[3], 2: FIRE[1]}[mode]
    for y, w in ((3, 6), (5, 9), (7, 4)): t.rect(3, y, 2 + w, y, g)
    for i, x in enumerate((2, 5, 8, 11)): t.rect(x, 11, x + 1, 12, [BRASS[3], CREAM[3], CREAM[3], (GLOW[3] if mode == 1 else FIRE[2] if mode == 2 else DARK[4])][i])
    t.rect(2, 14, 13, 14, SLATE[1]); return t
ct = panel(DARK, 62, rivets=False); ct.art(4, 3, ['...RR...', '..RRRR..', '.RRRRRR.', '...RR...', '...ww...', '...ww...', '...ww...', '...ww...'], {'R': RED[3], 'w': CREAM[3]}); tex('controller_top', ct)
for n, m in (('controller', 0), ('controller_on', 1), ('controller_alarm', 2)):
    lamp = tex(('beacon_off', 'beacon_green', 'beacon_red')[m], Tex(fill=(DARK[3], GLOW[2], FIRE[1])[m]).grain([(0,0,0), (DARK[2], GLOW[1], FIRE[0])[m], 0, (DARK[4], GLOW[4], FIRE[3])[m], 0], 63, .5))
    model(n, {'a': tex(n + '_side', cside(m)), 't': K + 'controller_top', 'b': brass, 'l': lamp, 's': slate}, [box((0, 0, 0), (16, 2, 16), '#s'), box((1, 2, 1), (15, 13, 15), '#a', up='#t'), box((0, 2, 0), (2, 14, 2), '#b'), box((14, 2, 0), (16, 14, 2), '#b'), box((0, 2, 14), (2, 14, 16), '#b'), box((14, 2, 14), (16, 14, 16), '#b'), box((11, 13, 11), (14, 15.5, 14), '#l')])
def screen(mode, k=0):
    t = Tex(fill=TEAL[1]).frame(0, 0, 15, 15, TEAL[3], TEAL[0]); t.rect(2, 2, 13, 10, (9, 20, 20)).frame(1, 1, 14, 11, DARK[1], TEAL[4])
    c = {0: (20, 46, 42), 1: GLOW[3], 2: FIRE[2]}[mode]; wave = [8, 7, 7, 5, 6, 4, 5, 3, 4, 4, 6, 7] if mode else [6] * 12
    for x in range(12): t.px(2 + x, wave[(x + k) % 12], c)
    for i, x in enumerate((2, 5, 8)): t.rect(x, 13, x + 1, 13, [BRASS[3], CREAM[3], CREAM[3]][i])
    t.rect(12, 13, 13, 13, {0: DARK[2], 1: GLOW[3], 2: FIRE[1]}[mode]); return t
for n, m in (('monitor', 0), ('monitor_on', 1), ('monitor_alarm', 2)):
    T[n + '_front'] = frames(lambda k, m=m: screen(m, k), 12) if m else screen(0)
    if m: ANIM[n + '_front'] = 3
    model(n, {'a': teal, 'f': K + n + '_front', 's': s_slate, 'c': s_copper}, [box((1, 1, 0), (15, 15, 2), '#a', south='#a'), box((2, 2, 2), (14, 14, 3), '#s', south={'texture': '#f', 'uv': [0, 0, 16, 16]}), box((4, 15, .5), (5, 16, 1.5), '#c'), box((11, 15, .5), (12, 16, 1.5), '#c')])
