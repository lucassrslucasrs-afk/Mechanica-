"""Entregas: quadro de contratos, caixote de carga e pedacos de jazida."""
from blocks7 import *

# ---------- quadro de contratos: mural de madeira com guias presas ----------
cork = Tex(fill=WOOD[3]).grain(WOOD, 801, .5); cork.frame(0, 0, 15, 15, WOOD[1], WOOD[0])
def note(t, x, y, w, h, pin, lines):
    t.rect(x + 1, y + 1, x + w, y + h, WOOD[1]).rect(x, y, x + w - 1, y + h - 1, CREAM[4]).rect(x, y + h - 1, x + w - 1, y + h - 1, CREAM[2])
    for i in range(lines): t.rect(x + 1, y + 2 + 2 * i, x + w - 2 - (i % 2), y + 2 + 2 * i, CREAM[1])
    t.px(x + w // 2, y, pin)
note(cork, 2, 2, 5, 7, RED[3], 2); note(cork, 9, 1, 5, 6, BLUE[3], 2); note(cork, 8, 8, 6, 6, RED[3], 2); note(cork, 2, 10, 5, 4, GREEN[3], 1)
model('contract_board', {'a': timber, 'u': timber_up, 'f': tex('contract_board_face', cork), 'b': s_brass}, [box((1, 0, 9), (3.5, 16, 12), '#u'), box((12.5, 0, 9), (15, 16, 12), '#u'), box((.5, 3, 7.4), (15.5, 15, 9.4), '#a', north={'texture': '#f', 'uv': [0, 0, 16, 16]}),
    box((0, 14.6, 6.8), (16, 16, 10.4), '#a'), box((0, 0, 7), (4.5, 1.2, 14), '#a'), box((11.5, 0, 7), (16, 1.2, 14), '#a'), box((7, 13.6, 7), (9, 14.8, 7.5), '#b')], timber)
PARTS_OF['contract_board'] = []

# ---------- caixote de carga: tabuas, cintas de aco e uma faixa por tamanho ----------
for i, paint in enumerate((GREEN, YELLOW, ORANGE, RED)):
    s = planks(WOOD, 810, rows=4)
    s.rect(0, 0, 15, 1, WOOD[1]).rect(0, 14, 15, 15, WOOD[1]).rect(0, 0, 1, 15, WOOD[1]).rect(14, 0, 15, 15, WOOD[1])
    s.rect(3, 0, 4, 15, STEEL[2]).rect(11, 0, 12, 15, STEEL[2]).rect(4, 0, 4, 15, STEEL[1]).rect(12, 0, 12, 15, STEEL[1])
    for y in (2, 13): s.px(3, y, STEEL[4]).px(11, y, STEEL[4])
    s.rect(5, 6, 10, 9, paint[2]).rect(5, 6, 10, 6, paint[3]).rect(5, 9, 10, 9, paint[1])
    for k in range(i + 1): s.rect(6 + k + (0 if i > 2 else 1), 7, 6 + k + (0 if i > 2 else 1), 8, CREAM[4])
    top = planks(WOOD, 811, across=False, rows=4); top.frame(0, 0, 15, 15, WOOD[1], WOOD[0]); top.rect(3, 0, 4, 15, STEEL[2]).rect(11, 0, 12, 15, STEEL[2]).rect(4, 0, 4, 15, STEEL[1]).rect(12, 0, 12, 15, STEEL[1])
    model(f'freight_crate_{i}', {'s': tex(f'freight_crate_side_{i}', s), 't': tex('freight_crate_top', top)}, [box((0, 0, 0), (16, 16, 16), '#s', up='#t', down='#t')], K + f'freight_crate_side_{i}')
PARTS_OF['freight_crate'] = []

# ---------- pedacos de jazida: pedra com veios grossos ----------
for name, ore, seed in (('coal_lode', ramp('0c0c0e 17171a 222226 303036 45454d'), 821), ('copper_lode', ramp('5a2d1c 8a4a2c b86a42 d98f5c 8fc4a0'), 822), ('iron_lode', ramp('6e4a38 98705a c39a7c dcb99a f1d9c0'), 823)):
    t = Tex(fill=STONE[2]).grain(STONE, seed, .5); g = random.Random(seed)
    for _ in range(5):
        x, y = g.randrange(16), g.randrange(16)
        for step in range(g.randrange(9, 15)):
            for dx, dy, c in ((0, 0, 3), (1, 0, 2), (0, 1, 1), (1, 1, 1), (-1, 0, 2)): t.px((x + dx) % 16, (y + dy) % 16, ore[c])
            if step % 4 == 1: t.px(x % 16, y % 16, ore[4])
            x = (x + g.choice((1, 1, 0, -1))) % 16; y = (y + g.choice((1, 1, 0))) % 16
    n = tex(name, t); model(name, {'a': n}, [box((0, 0, 0), (16, 16, 16), '#a')], n); PARTS_OF[name] = []

g = Tex()
# prancheta com guia, carimbo vermelho e prendedor de latao
g.rect(2, 2, 13, 15, WOOD[2]).rect(2, 2, 13, 2, WOOD[4]).rect(13, 3, 13, 15, WOOD[1]).rect(2, 15, 13, 15, WOOD[0]).rect(4, 3, 11, 13, CREAM[4]).rect(4, 13, 11, 13, CREAM[2])
for y, w in ((5, 6), (7, 5), (9, 6)): g.rect(5, y, 4 + w, y, CREAM[1])
g.rect(9, 10, 10, 12, RED[3]).px(8, 11, RED[3]).px(11, 11, RED[2]).rect(6, 1, 9, 3, BRASS[2]).rect(6, 1, 9, 1, BRASS[4]).rect(7, 0, 8, 0, BRASS[3])
ITEMS['waybill'] = g

# ---------- forca sem combustivel ----------
paddle = tex('wheel_planks', planks(WOOD, 211)); rim_t = tex('wheel_rim', (lambda t: t.rect(0, 0, 15, 0, WOOD[4]).rect(0, 3, 15, 3, WOOD[0]).rivet(SLATE, (2, 1), (12, 1)))(planks(WOOD, 212)))
hub_t = tex('wheel_hub', panel(SLATE, 213))
def flat(b, z=1.0):
    """Textura pelo tamanho de verdade da face, para nao borrar o que passa do bloco; {@code z} encolhe a peca em volta do eixo."""
    a, c = b['from'], b['to']; s = [min(16, c[k] - a[k]) for k in range(3)]
    for n, f in b['faces'].items():
        u, v = {'n': (0, 1), 's': (0, 1), 'e': (2, 1), 'w': (2, 1), 'u': (0, 2), 'd': (0, 2)}[n[0]]; f['uv'] = [0, 0, s[u], s[v]]; f.pop('cullface', None)
    for p in (a, c):
        for k in (0, 2): p[k] = round(8 + (p[k] - 8) * z, 3)
    return b
def spokes(sides, r0, r1, half, y0, y1, t, z=1.0, shift=0):
    """Uma caixa por raio: de r0 a r1 do centro, {@code half} para cada lado."""
    out = []; angles = {4: (0,), 8: (0, 45), 16: (-22.5, 0, 22.5, 45)}[sides]
    for a in angles:
        for (x0, z0, x1, z1) in ((8 + r0, 8 - half, 8 + r1, 8 + half), (8 - r1, 8 - half, 8 - r0, 8 + half), (8 - half, 8 + r0, 8 + half, 8 + r1), (8 - half, 8 - r1, 8 + half, 8 - r0)):
            d = .03 * (angles.index(a) + shift); out.append(flat(box((x0, y0 + d, z0), (x1, y1 - d, z1), t, rot=('y', a, (8, 8, 8)) if a else None), z))
    return out
def water_wheel(name, r, sides, z, segments):
    import math
    half = r * math.tan(math.pi / sides); els = []
    for y in (2.6, 11.4): els += spokes(sides, r - 2.6, r, half, y, y + 2, '#r', z)                       # dois aros
    els += spokes(sides, r - 6.5, r + 2, .7, 2.2, 13.8, '#p', z, 4)                                       # pas
    for a, b in segments:
        for y in (3, 11.8): els += spokes(8 if sides > 8 else 4, a, b, 1, y, y + 1.2, '#s', z)           # raios
    part(name, {'p': paddle, 'r': rim_t, 's': timber}, els)
water_wheel('water_wheel', 20.5, 8, 1.0, [(4, 18)]); water_wheel('large_water_wheel', 36, 16, .6, [(5, 19), (19, 33.5)])
for n, h in (('water_wheel', 5), ('large_water_wheel', 6)):
    model(n, {'h': hub_t, 'b': brass}, [box((8 - h, 2, 8 - h), (8 + h, 14, 8 + h), '#h'), box((5, 1, 5), (11, 15, 11), '#b')], hub_t); PARTS_OF[n] = ['shaft', n]
DISPLAY['water_wheel'] = .34; DISPLAY['large_water_wheel'] = .34
machine('hand_crank', {'t': timber, 's': s_steel, 'b': brass}, [box((4, 4, 11.5), (12, 12, 13), '#t'), box((5.5, 5.5, 8), (10.5, 10.5, 11.5), '#b')], ['crank_arm'])
part('crank_arm', {'s': s_steel, 'w': timber, 'd': s_dark}, [box((7, 7, 5), (9, 9, 12), '#s'), box((6.6, 6.4, 3.6), (9.4, 15.6, 5.2), '#d'), box((7.1, 13, -2.6), (8.9, 14.8, 3.6), '#w')])

# ---------- carda ----------
machine('drive_joint', {'f': s_steel, 'd': dark}, [box((3.4, 3.4, 12.2), (12.6, 12.6, 14.2), '#f')], ['joint_yoke'])
part('joint_yoke', {'s': steel, 'c': s_brass}, [box((4, 5.4, 11), (12, 10.6, 12.6), '#s'), box((4, 6.6, 6.4), (5.7, 9.4, 11), '#s'), box((10.3, 6.6, 6.4), (12, 9.4, 11), '#s'), box((4.4, 7.2, 7.2), (11.6, 8.8, 8.8), '#c'), box((7.2, 4.4, 7.2), (8.8, 11.6, 8.8), '#c')])
part('bar_yoke', {'s': steel}, [box((5.4, 4, 3.4), (10.6, 12, 5), '#s'), box((6.6, 4, 5), (9.4, 5.7, 9.6), '#s'), box((6.6, 10.3, 5), (9.4, 12, 9.6), '#s')])
tube = Tex(fill=SLATE[2]).grain(SLATE, 221, .15)
for y in range(16):  # uma faixa clara mostra o giro
    for x in range(6, 10): tube.px(x, y, STEEL[3] if x == 7 else SLATE[1] if y in (0, 15) else SLATE[3] if x == 6 else SLATE[2])
part('bar_tube', {'t': tex('drive_tube', tube), 'a': tex('drive_tube_across', (lambda t: [t.px(x, y, tube.im.getpixel((y, x))) for x in range(16) for y in range(16)] and t)(Tex()))}, [box((6.4, 6.4, -8), (9.6, 9.6, 8), '#t', uv=(6.4, 0, 9.6, 16), east={'texture': '#a', 'uv': [0, 6.4, 16, 9.6]}, west={'texture': '#a', 'uv': [0, 6.4, 16, 9.6]}, skip=('north', 'south'))])
for n, r, band in (('driveshaft', STEEL, SLATE), ('reinforced_driveshaft', SLATE, COPPER), ('heavy_driveshaft', BLUE, BRASS)):
    i = Tex()
    for k in range(4, 12):
        i.px(k, 15 - k, r[3]).px(k + 1, 15 - k, r[2]).px(k, 16 - k, r[1])
        if n != 'driveshaft': i.px(k - 1, 15 - k, r[4])
        if n == 'heavy_driveshaft': i.px(k + 1, 16 - k, r[0])
    for x, y in ((1, 12), (12, 1)): i.rect(x, y, x + 2, y + 2, band[2]).px(x, y, band[4]).px(x + 2, y + 2, band[0]).px(x + 1, y + 1, DARK[1])
    i.px(7, 7, band[3]).px(8, 8, band[2]).px(9, 9, band[1]).px(6, 7, band[4]); ITEMS[n] = i
