"""Modelos 3D dos motores montados (combustao, eletrico, turbinas, nucleos), do motor naval, do painel e dos itens.

Escreve so os proprios arquivos, sem apagar nada. Uso: python3 tools/art/industrial.py
A frente e o norte (z = 0). Nas pecas com FACING, o norte e o lado para onde a peca aponta (a face clicada); o vizinho onde ela
encosta fica no sul (z = 16). Pecas que giram com o eixo do motor sao desenhadas com o eixo em Z e viradas pelo desenhista.
"""
import json, os, copy
import build
from build import clean, emit, ROOT
from blocks15 import *

before_T, before_B, before_P = set(T), set(B), set(P)
ITEM3D = {}

def lit(b): return dict(b, neoforge_data={'block_light': 15, 'sky_light': 15})
def frame(a, b, t, w=1.2, axis='z'):
    """Moldura quadrada aberta no meio, de a ate b, com a espessura no eixo dado."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    if axis == 'z':
        return [box((x0, y0, z0), (x1, y0 + w, z1), t), box((x0, y1 - w, z0), (x1, y1, z1), t), box((x0, y0 + w, z0), (x0 + w, y1 - w, z1), t), box((x1 - w, y0 + w, z0), (x1, y1 - w, z1), t)]
    if axis == 'y':
        return [box((x0, y0, z0), (x1, y1, z0 + w), t), box((x0, y0, z1 - w), (x1, y1, z1), t), box((x0, y0, z0 + w), (x0 + w, y1, z1 - w), t), box((x1 - w, y0, z0 + w), (x1, y1, z1 - w), t)]
    return [box((x0, y0, z0), (x1, y0 + w, z1), t), box((x0, y1 - w, z0), (x1, y1, z1), t), box((x0, y0 + w, z0), (x1, y1 - w, z0 + w), t), box((x0, y0 + w, z1 - w), (x1, y1 - w, z1), t)]
def bolts(t, pts, z0, z1, s=.8): return [box((x - s, y - s, z0), (x + s, y + s, z1), t) for x, y in pts]
def blades(c, r, z0, z1, t, w=1.6):
    """Quatro pas cruzadas em volta de Z (oito pontas)."""
    cx, cy, _ = c
    out = [box((cx - w / 2, cy - r, z0), (cx + w / 2, cy + r, z1), t), box((cx - r, cy - w / 2, z0), (cx + r, cy + w / 2, z1), t)]
    for ang in (45, -45):
        out.append(box((cx - w / 2, cy - r, z0 + .05), (cx + w / 2, cy + r, z1 - .05), t, rot=('z', ang, (cx, cy, (z0 + z1) / 2))))
    return out

# ---------------- texturas ----------------
def tx(name, t): return tex('ind_' + name, t)
fins_t = Tex(fill=SLATE[2])
for y in range(16): fins_t.px(0, y, SLATE[0]).px(15, y, SLATE[0])
for x in range(16): [fins_t.px(x, y, SLATE[3] if y % 3 == 0 else SLATE[1] if y % 3 == 2 else SLATE[2]) for y in range(16)]
fins_t = tx('fins', fins_t)
block_red = tx('block_red', panel(RED, 1601, rivets=False))
block_blue = tx('block_blue', panel(BLUE, 1602, rivets=False))
block_navy = tx('block_navy', (lambda t: [t.rect(0, y, 15, y, BLUE[0]) for y in (5, 10)] and t)(panel(BLUE, 1603)))
lam = Tex(fill=SLATE[2])
for y in range(16): [lam.px(x, y, SLATE[3] if y % 2 else SLATE[1]) for x in range(16)]
lam = tx('laminate', lam)
coil_t = Tex(fill=COPPER[2])
for y in range(16): [coil_t.px(x, y, COPPER[4] if y % 2 == 0 and x % 5 else COPPER[1] if y % 2 else COPPER[3]) for x in range(16)]
coil_t = tx('winding', coil_t)
rad = Tex(fill=DARK[1])
for x in range(0, 16, 2): rad.rect(x, 0, x, 15, STEEL[2])
for y in range(0, 16, 4): rad.rect(0, y, 15, y, STEEL[3])
rad = tx('radiator', rad)
rust = tx('rust', Tex(fill=ORANGE[1]).grain([ORANGE[0], ORANGE[0], ORANGE[1], BRICK[2], ORANGE[2]], 1604, .5))
rubber = tx('rubber', Tex(fill=DARK[1]).grain(DARK, 1605, .25))
filt = Tex(fill=CREAM[2])
for x in range(0, 16, 2): filt.rect(x, 0, x, 15, CREAM[0])
filt = tx('filter', filt)
porcelain = tx('porcelain', Tex(fill=CREAM[4]).grain(CREAM, 1606, .15))
def dial(face, needle):
    t = Tex(fill=DARK[1]); t.disc(7.5, 7.5, 6.2, face[4]).ring(7.5, 7.5, 6.2, 7.4, STEEL)
    for k in range(5): t.px(3 + 2 * k, 4 + (k % 2), DARK[1])
    t.rect(7, 4, 8, 8, needle).px(7, 7, DARK[0]); return t
gauge = tx('gauge', dial(CREAM, RED[2]))
def screen_t(seed, col):
    t = Tex(fill=DARK[0]); t.rect(1, 1, 14, 14, (10, 24, 22))
    import random as _r; g = _r.Random(seed); y = 9
    for x in range(2, 14):
        y = max(3, min(12, y + g.choice((-1, 0, 1)))); t.px(x, y, col[4]); t.px(x, y + 1, col[2])
    t.rect(2, 2, 6, 2, col[3]).rect(9, 2, 13, 2, YELLOW[3]); return t
screen = tx('screen', screen_t(1607, GLOW)); screen_core = tx('screen_core', screen_t(1608, TEAL))
lamp_on = tx('lamp_on', Tex(fill=GLOW[3]).disc(7.5, 7.5, 3, GLOW[4])); lamp_off = tx('lamp_off', Tex(fill=DARK[2]).disc(7.5, 7.5, 3, DARK[3]))
lamp_red = tx('lamp_red', Tex(fill=RED[3]).disc(7.5, 7.5, 3, RED[4])); lamp_amber = tx('lamp_amber', Tex(fill=ORANGE[3]).disc(7.5, 7.5, 3, YELLOW[4]))
buttons = Tex(fill=SLATE[1])
for i, c in enumerate((GREEN, RED, YELLOW, BLUE)): buttons.disc(2.5 + 3.6 * i, 7.5, 1.4, c[3])
buttons = tx('buttons', buttons)
breaker = Tex(fill=SLATE[2])
for x in range(1, 16, 3): breaker.rect(x, 3, x + 1, 12, DARK[1]).rect(x, 5, x + 1, 6, STEEL[4])
breaker = tx('breakers', breaker)
lag = tx('lagging', planks(WOOD, 1609, across=False, rows=4))
def flame(k):
    import math
    t = Tex(fill=FIRE[1])
    for y in range(16):
        for x in range(16):
            v = math.sin((x * 1.3 + 3 * k) * .8) + math.sin((y * 1.7 - 4 * k) * .6) + (15 - y) / 6
            t.px(x, y, FIRE[4] if v > 3 else FIRE[3] if v > 2 else FIRE[2] if v > .8 else FIRE[1])
    return t
flame_t = tx('flame', frames(flame, 6)); ANIM['ind_flame'] = 2
def membrane(k):
    t = Tex(fill=BLUE[1])
    for y in range(16): [t.px(x, y, BLUE[4] if (y + k) % 4 == 0 else BLUE[3] if (y + k) % 4 == 1 else BLUE[2]) for x in range(16)]
    return t
membrane_t = tx('membrane', frames(membrane, 4)); ANIM['ind_membrane'] = 3
def crystal(col):
    t = Tex(fill=col[3])
    for y in range(16):
        for x in range(16):
            if (x + y) % 5 == 0: t.px(x, y, col[4])
            elif (x - y) % 7 == 0: t.px(x, y, col[2])
    return t
flux_t = tx('flux', crystal([(90, 20, 80), (150, 40, 130), (210, 70, 190), (245, 120, 225), (255, 200, 245)]))
aether_t = tx('aether', crystal([(20, 70, 40), (40, 130, 70), (90, 210, 120), (160, 250, 170), (230, 255, 230)]))
hydro_t = tx('hydro', crystal(BLUE))
hazard_t = hazard
grate = Tex(fill=DARK[0])
for x in range(1, 16, 3): grate.rect(x, 0, x, 15, STEEL[2])
grate = tx('grate', grate)
glassy = glass
C = {'s': s_steel, 'b': s_brass, 'c': s_copper, 'd': s_dark, 'k': dark, 'p': steel, 'h': shaft_t, 'x': shaft_x, 'f': fins_t, 'l': lam, 'w': coil_t, 'm': rad, 'u': rust, 'q': rubber,
     'i': filt, 'o': porcelain, 'g': gauge, 'r': red, 'e': block_red, 'n': block_blue, 'a': block_navy, 'z': hazard_t, 'y': yellow, 'v': glassy, 'j': grate, 't': timber}

# ---------------- motor a combustao ----------------
crank_static = [box((4, 1, 0), (12, 6, 2.6), '#k'), box((4, 1, 13.4), (12, 6, 16), '#k'), box((5, 0, 0), (11, 1.4, 16), '#d'), box((4.5, 10, 0), (11.5, 12.6, 2.6), '#p'), box((4.5, 10, 13.4), (11.5, 12.6, 16), '#p')] \
    + bolts('#b', ((5.2, 11.3), (10.8, 11.3)), -.2, 0) + bolts('#b', ((5.2, 11.3), (10.8, 11.3)), 16, 16.2)
model('engine_crankshaft', C, crank_static, steel)
part('ind_crank', C, wheel('z', (8, 8, 8), 1.6, 16, '#h') + [box((5.4, 4.4, 4.8), (10.6, 12.6, 6.4), '#s'), box((5.4, 4.4, 9.6), (10.6, 12.6, 11.2), '#s'), box((6, 3.4, 4.8), (10, 4.4, 6.4), '#d'), box((6, 3.4, 9.6), (10, 4.4, 11.2), '#d')] + wheel('z', (8, 11.4, 8), 1.3, 3.4, '#b'))
PARTS_OF['engine_crankshaft'] = ['ind_crank']

cyl = []
for z in (1, 4, 7, 10):
    cyl += frame((2, 2, z), (14, 14, z + 1.4), '#f', 2.2)
cyl += [box((2.6, 2.6, 0), (4.4, 4.4, 16), '#p'), box((11.6, 2.6, 0), (13.4, 4.4, 16), '#p'), box((2.6, 11.6, 0), (4.4, 13.4, 16), '#p'), box((11.6, 11.6, 0), (13.4, 13.4, 16), '#p')] + frame((1.5, 1.5, 13.6), (14.5, 14.5, 16), '#k', 2.4)
model('engine_cylinder', C, cyl, fins_t)
part('ind_piston', C, wheel('z', (8, 8, 3.6), 3.4, 3, '#p') + wheel('z', (8, 8, 2.6), 3.5, .5, '#b') + [box((7.1, 7.1, 5), (8.9, 8.9, 16), '#s')])
PARTS_OF['engine_cylinder'] = ['ind_piston']

def head(cover, top):
    return [box((1.6, 1.6, 10.4), (14.4, 14.4, 16), '#k'), box((2.6, 2.6, 4), (13.4, 13.4, 10.4), cover), box((3.4, 3.4, 3), (12.6, 12.6, 4), '#d')] + bolts('#b', ((3, 3), (13, 3), (3, 13), (13, 13)), 9.4, 10.4) + top
model('engine_spark_head', C, head('#e', [box((7, 7, .8), (9, 9, 3), '#o'), box((7.4, 7.4, 0), (8.6, 8.6, .8), '#s'), box((7.6, 9, 1.6), (8.4, 14.6, 2.4), '#d')]), block_red)
model('engine_diesel_head', C, head('#n', [box((7, 7, .6), (9, 9, 3), '#s'), box((6.4, 6.4, 2.2), (9.6, 9.6, 3), '#b'), box((7.6, 9, 1), (8.4, 15.2, 1.8), '#c')]), block_blue)
part('ind_rocker_a', C, [box((3.6, 9.4, 2), (7.4, 10.6, 3), '#s'), box((5, 9.6, 1.4), (6, 10.4, 2), '#b')])
part('ind_rocker_b', C, [box((8.6, 5.4, 2), (12.4, 6.6, 3), '#s'), box((10, 5.6, 1.4), (11, 6.4, 2), '#b')])
PARTS_OF['engine_spark_head'] = PARTS_OF['engine_diesel_head'] = ['ind_rocker_a', 'ind_rocker_b']

intake = [box((2, 2, 1), (14, 7, 8), '#p'), box((2.6, 2.6, 8), (4.6, 4.6, 16), '#s'), box((6, 2.6, 8), (8, 4.6, 16), '#s'), box((9.4, 2.6, 8), (11.4, 4.6, 16), '#s'), box((12.6, 2.6, 8), (13.4, 4.6, 16), '#s')] \
    + wheel('y', (8, 11, 4.6), 4.4, 6, '#i') + [box((4, 14, 1), (12, 15, 8.2), '#d'), box((7, 7, 3), (9, 8, 6), '#s')]
model('engine_intake', C, intake, steel)
exhaust = [box((x, 3, 9), (x + 2.2, 5.2, 16), '#u') for x in (2.4, 6.9, 11.4)] + [box((2, 3, 7), (14, 6, 9), '#u')] + wheel('x', (8, 10, 6), 3.8, 13, '#u') + [box((1, 9.4, 1.4), (1.6, 13, 2.2), '#d'), box((14.4, 6, 4), (16, 7.4, 5.4), '#k'), box((6, 10, 1), (8, 15.6, 3), '#k')]
model('engine_exhaust', C, exhaust, rust)
model('engine_cooler', C, [box((1, 1, 6), (15, 15, 10), '#m')] + frame((0, 0, 5), (16, 16, 11), '#k', 1.2) + frame((1.4, 1.4, 3), (14.6, 14.6, 5), '#d', 1.2) + [box((5, 5, 10), (11, 11, 16), '#p'), box((7, 7, 2), (9, 9, 4.4), '#s')], rad)
part('ind_fan', C, blades((8, 8, 3), 5.6, 2.4, 3.4, '#y', 1.8) + wheel('z', (8, 8, 2.8), 1.6, 1.6, '#d'))
PARTS_OF['engine_cooler'] = ['ind_fan']
model('engine_fuel_tank', C, wheel('z', (8, 8, 8), 6.4, 13, '#e') + [box((1.4, 1.4, 3), (14.6, 2.2, 13), '#d'), box((2.4, 7, 2.6), (13.6, 9, 3.4), '#k'), box((2.4, 7, 12.6), (13.6, 9, 13.4), '#k'), box((10, 13, 5), (13, 15, 8), '#b'), box((5, 5.6, .8), (11, 11.6, 1.6), '#g', north={'texture': '#g', 'uv': [0, 0, 16, 16]}), box((3, 0, 13), (13, 3, 16), '#k')], block_red)
model('engine_starter', C, wheel('z', (8, 7, 9), 4.4, 10, '#k') + wheel('z', (8, 13, 9), 2.2, 8, '#s') + wheel('z', (8, 7, 2.8), 2.6, 2.4, '#b') + [box((3, 0, 4), (13, 2.6, 15), '#d'), box((5, 2, 14), (11, 8, 16), '#p'), box((7.6, 14.6, 6), (8.4, 16, 7), '#c')], dark)
model('engine_mount', C, [box((0, 0, 12), (16, 16, 16), '#k'), box((3, 3, 6), (13, 13, 12), '#q'), box((1.5, 1.5, 3), (14.5, 14.5, 6), '#p')] + bolts('#b', ((3, 3), (13, 3), (3, 13), (13, 13)), 2, 3) + bolts('#s', ((1.4, 1.4), (14.6, 1.4), (1.4, 14.6), (14.6, 14.6)), 11.4, 12), rubber)

def cabinet(face, lamp, extra=(), on=False):
    bulb = box((12, 14.6, 5), (14, 16, 7), lamp)
    return [box((1, 0, 2), (15, 14, 15), '#p', north=face), box((0, 0, 1), (16, 1.6, 16), '#k'), box((2, 14, 3), (14, 15, 14), '#d'), lit(bulb) if on else bulb] + list(extra)
gface = {'texture': '#g', 'uv': [0, 0, 16, 16]}
eng_face = [box((2.4, 8, 1.6), (6.4, 12, 2), '#g', north=gface), box((7, 8, 1.6), (11, 12, 2), '#g', north=gface), box((2.4, 3, 1.6), (13.6, 6, 2), '#B', north={'texture': '#B', 'uv': [0, 0, 16, 16]}), box((11.8, 8.6, 1.4), (13.6, 11.4, 2), '#r')]
CC = dict(C, B=buttons, L=lamp_on, O=lamp_off, S=screen, X=screen_core, K=breaker)
model('combustion_engine', CC, cabinet('#p', '#O', eng_face), steel)
model('combustion_engine_on', CC, cabinet('#p', '#L', eng_face, on=True), steel)
part('ind_flange', C, wheel('z', (8, 8, 1), 4, 2, '#s') + bolts('#b', ((8, 4.4), (8, 11.6), (4.4, 8), (11.6, 8)), -.1, .1) + wheel('z', (8, 8, 2.6), 2, 1.4, '#h'))

# ---------------- motor eletrico ----------------
model('motor_rotor', C, [box((5.4, 5.4, 0), (10.6, 10.6, 1), '#b'), box((5.4, 5.4, 15), (10.6, 10.6, 16), '#b')], s_brass)
part('ind_rotor', C, wheel('z', (8, 8, 8), 5.2, 13.6, '#l', teeth=8, tooth=.6) + wheel('z', (8, 8, 8), 1.6, 16, '#h') + wheel('z', (8, 8, 1.2), 5.4, .6, '#c') + wheel('z', (8, 8, 14.8), 5.4, .6, '#c'))
PARTS_OF['motor_rotor'] = ['ind_rotor']
model('motor_stator', C, [box((1, 1, 3), (15, 15, 14), '#l'), box((3, 3, 14), (13, 13, 16), '#c'), box((0, 0, 3), (16, 1.6, 14), '#k'), box((0, 14.4, 3), (16, 16, 14), '#k'), box((2, 2, 1.6), (14, 14, 3), '#d')] + bolts('#b', ((3, 3), (13, 3), (3, 13), (13, 13)), 1, 1.6), lam)
model('motor_coil', C, [box((5, 5, 2), (11, 11, 16), '#l')] + sum((wheel('z', (8, 8, z), 6.2, 1.5, '#w') for z in (3.5, 5.6, 7.7, 9.8, 11.9)), []) + [box((4, 4, 13.6), (12, 12, 16), '#d'), box((12.6, 3, 1), (13.6, 4, 13), '#b'), box((2.4, 12, 1), (3.4, 13, 13), '#b')], coil_t)
model('motor_casing', C, [box((0, 0, 11), (16, 16, 16), '#k')] + [box((0, y, 3), (16, y + 1.2, 11), '#p') for y in (1, 4, 7, 10, 13)] + [box((6, 14.2, 1), (10, 16, 3), '#d'), box((7, 15, 0), (9, 16, 1), '#b')], dark)
model('motor_bearing', C, [box((1, 1, 13), (15, 15, 16), '#k'), box((2, 2, 11), (14, 14, 13), '#p')] + bolts('#b', ((3, 3), (13, 3), (3, 13), (13, 13)), 10.4, 11), dark)
part('ind_bearing_house', C, [box((3, 3, 5), (13, 13, 11), '#p'), box((2, 2, 7), (14, 14, 9), '#k')] + bolts('#b', ((3.4, 3.4), (12.6, 3.4), (3.4, 12.6), (12.6, 12.6)), 4.6, 5))
part('ind_bearing_race', C, wheel('z', (8, 8, 8), 2.4, 6.4, '#b') + wheel('z', (8, 8, 8), 1.4, 6.8, '#h'))
PARTS_OF['motor_bearing'] = ['ind_bearing_house', 'ind_bearing_race']
model('motor_inverter', CC, [box((1, 0, 3), (15, 15, 15), '#p'), lit(box((2.4, 7, 2.6), (13.6, 13, 3), '#S', north={'texture': '#S', 'uv': [0, 0, 16, 16]})), lit(box((3, 3, 2.6), (5, 5, 3), '#L')), box((7, 3, 2.6), (13, 5, 3), '#B', north={'texture': '#B', 'uv': [0, 0, 16, 16]})] + [box((x, 1, 15), (x + .8, 14, 16), '#d') for x in (2, 4, 6, 8, 10, 12, 14)], steel)
model('motor_exciter', C, [box((1, 0, 12), (15, 14, 16), '#k'), box((2, 0, 2), (14, 2, 14), '#d'), box((2.4, 10, 4), (4.4, 15, 6), '#d'), box((11.6, 10, 4), (13.6, 15, 6), '#d'), box((2.4, 10, 9), (4.4, 15, 11), '#d'), box((11.6, 10, 9), (13.6, 15, 11), '#d')], dark)
part('ind_slip_rings', C, wheel('z', (8, 8, 8), 1.6, 16, '#h') + sum((wheel('z', (8, 8, z), 4, 1.8, '#c') for z in (5, 10)), []) + wheel('z', (8, 8, 7.5), 3.4, 3, '#n'))
PARTS_OF['motor_exciter'] = ['ind_slip_rings']
model('motor_starter', CC, [box((1, 0, 3), (15, 15, 15), '#p'), box((2.4, 2, 2.6), (13.6, 9, 3), '#K', north={'texture': '#K', 'uv': [0, 0, 16, 16]}), lit(box((3, 11, 2.6), (5, 13, 3), '#L')), box((6, 11, 2.6), (8, 13, 3), '#O'), box((10, 10.4, 1.4), (13, 13.6, 2.6), '#r')], steel)
model('motor_fan', C, frame((0, 0, 1), (16, 16, 4), '#k', 1.4) + [box((1.4, 1.4, 4), (14.6, 14.6, 14), '#j', north='#j', south='#j'), box((5, 5, 14), (11, 11, 16), '#p'), box((7, 7, 4), (9, 9, 14), '#d')], grate)
PARTS_OF['motor_fan'] = ['ind_fan']
model('motor_output', C, frame((1, 1, 0), (15, 15, 16), '#k', 2.4) + [box((1, 1, 6), (15, 15, 10), '#p')], dark)
part('ind_output', C, wheel('z', (8, 8, 8), 1.8, 16, '#h') + wheel('z', (8, 8, 1), 4, 2, '#s') + wheel('z', (8, 8, 15), 4, 2, '#s'))
PARTS_OF['motor_output'] = ['ind_output']
model('built_motor', CC, cabinet('#p', '#O', [lit(box((2.4, 9, 1.6), (13.6, 13, 2), '#S', north={'texture': '#S', 'uv': [0, 0, 16, 16]})), box((2.4, 3, 1.6), (13.6, 7.6, 2), '#K', north={'texture': '#K', 'uv': [0, 0, 16, 16]})]), steel)

# ---------------- turbinas e maquina a vapor ----------------
model('turbine_rotor', C, [box((5, 5, 0), (11, 11, 1.4), '#p'), box((5, 5, 14.6), (11, 11, 16), '#p')], steel)
part('ind_turbine_shaft', C, wheel('z', (8, 8, 8), 2, 16, '#h') + wheel('z', (8, 8, 8), 3, 4, '#s'))
part('ind_blade_disc', C, wheel('z', (8, 8, 8), 3.4, 6, '#p') + [b for ang in (0, 22.5, 45, -22.5, -45) for b in [box((7.4, -15.4, 6.4), (8.6, 31.4, 9.6), '#s', rot=('z', ang, (8, 8, 8))), box((-15.4, 7.4, 6.4), (31.4, 8.6, 9.6), '#s', rot=('z', ang, (8, 8, 8)))]])
PARTS_OF['turbine_rotor'] = ['ind_turbine_shaft']
model('turbine_blades', C, frame((0, 0, 0), (16, 16, 16), '#k', 1.6) + [box((1.6, 1.6, 0), (14.4, 2.6, 16), '#p'), box((1.6, 13.4, 0), (14.4, 14.4, 16), '#p')] + [box((x, 2.6, 7.4), (x + .8, 13.4, 8.6), '#s') for x in (3, 6, 9, 12)], dark)
model('turbine_casing', C, [box((0, 0, 9), (16, 16, 16), '#p'), box((0, 0, 4), (16, 3, 9), '#k'), box((0, 13, 4), (16, 16, 9), '#k')] + bolts('#b', ((2, 2), (6, 2), (10, 2), (14, 2), (2, 14), (6, 14), (10, 14), (14, 14)), 3.4, 4), steel)
pist = wheel('z', (8, 8, 8), 6, 14, '#t') + [box((2, 2, 0), (14, 14, 1.6), '#b'), box((2, 2, 14.4), (14, 14, 16), '#b'), box((1.6, 1.6, 6), (14.4, 14.4, 7), '#b'), box((1, 0, 4), (15, 1.6, 12), '#d')]
model('turbine_piston', C, pist, timber)
part('ind_piston_rod', C, [box((7.2, 7.2, 14), (8.8, 8.8, 22), '#h'), box((6, 6, 18), (10, 10, 20), '#b')])
PARTS_OF['turbine_piston'] = ['ind_piston_rod']
model('turbine_distributor', C, [box((2, 2, 6), (14, 12, 16), '#c'), box((1.4, 1.4, 5), (14.6, 12.6, 6), '#b'), box((6, 12, 9), (10, 16, 13), '#b'), box((7, 5, 3), (9, 7, 6), '#s')], s_copper)
part('ind_valve_rod', C, [box((7.4, 5.4, 0), (8.6, 6.6, 4), '#h'), box((6.4, 4.4, 0), (9.6, 7.6, 1), '#b')])
PARTS_OF['turbine_distributor'] = ['ind_valve_rod']
model('turbine_expansion_chamber', C, wheel('z', (8, 8, 8), 6.6, 14, '#p') + [box((1, 7, z), (15, 9, z + 1), '#b') for z in (2, 7.5, 13)] + [box((5.6, 13.6, 7), (10.4, 16, 9), '#d'), box((3, 0, 3), (13, 2, 13), '#k'), box((10, 3, .8), (14, 7, 1.4), '#g', north=gface)], steel)
model('turbine_regulator', C, [box((3, 0, 3), (13, 2, 13), '#k'), box((6, 2, 6), (10, 4, 10), '#b'), box((7, 14, 7), (9, 16, 9), '#b')], s_brass)
part('ind_governor', C, [box((7.4, 2, 7.4), (8.6, 15, 8.6), '#h'), box((6, 12, 6), (10, 13, 10), '#b')] + [box((x, 7, 7.4), (x + 1, 13, 8.6), '#s') for x in (4.4, 10.6)] + wheel('x', (3.6, 8, 8), 1.8, 2.4, '#b') + wheel('x', (12.4, 8, 8), 1.8, 2.4, '#b'))
PARTS_OF['turbine_regulator'] = ['ind_governor']
model('turbine_cooling', C, [box((1, 1, 6), (15, 15, 10), '#m')] + frame((0, 0, 5), (16, 16, 11), '#k', 1.2) + frame((1.4, 1.4, 3), (14.6, 14.6, 5), '#d', 1.2) + [box((5, 5, 10), (11, 11, 16), '#c')], rad)
PARTS_OF['turbine_cooling'] = ['ind_fan']
model('turbine_steam_inlet', C, [box((2, 2, 6), (14, 14, 16), '#c'), box((5, 5, 1), (11, 11, 6), '#c'), box((4, 4, 0), (12, 12, 1.4), '#b'), box((1.4, 1.4, 5.4), (14.6, 14.6, 6.4), '#b'), box((10, 10.4, 2.6), (14, 14.4, 3.2), '#g', north=gface)], s_copper)
model('turbine_water_intake', C, [box((0, 0, 10), (16, 16, 16), '#k'), box((1.4, 1.4, 1), (14.6, 14.6, 10), '#j', north='#j'), box((0, 14.4, 0), (16, 16, 10), '#k'), box((0, 0, 0), (16, 1.6, 10), '#k'), box((6, 15, 3), (10, 16, 7), '#y')], grate)
CF = dict(C, F=flame_t)
model('turbine_combustor', CF, wheel('z', (8, 8, 8), 6.4, 14, '#p') + [lit(box((4.4, 4.4, .4), (11.6, 11.6, 1), '#F', north={'texture': '#F', 'uv': [0, 0, 16, 16]})), box((3, 3, 0), (13, 13, .6), '#k', north='#k')] + [box(*b, '#b') for b in (((1, 7, 3), (15, 9, 4)), ((1, 7, 12), (15, 9, 13)))] + [box((6.6, 13.4, 9), (9.4, 16, 11), '#c')], steel)
model('built_turbine', CC, cabinet('#p', '#O', eng_face), steel)

# ---------------- nucleos ----------------
CORE = dict(C, M=membrane_t, Fx=flux_t, Ae=aether_t, Hy=hydro_t)
cage = frame((0, 0, 0), (16, 16, 16), '#k', 1.6) + [box((0, 0, 0), (1.6, 16, 1.6), '#k'), box((14.4, 0, 0), (16, 16, 1.6), '#k'), box((0, 0, 14.4), (1.6, 16, 16), '#k'), box((14.4, 0, 14.4), (16, 16, 16), '#k')] + [box((1.6, 0, 1.6), (14.4, 1.6, 14.4), '#d'), box((1.6, 14.4, 1.6), (14.4, 16, 14.4), '#d')]
model('core_hydrogen_core', CORE, cage + [lit(box((3, 2, 3 + 2.4 * k), (13, 14, 4 + 2.4 * k), '#M')) for k in range(5)] + [box((2.4, 2, 2.4), (3, 14, 13.6), '#s'), box((13, 2, 2.4), (13.6, 14, 13.6), '#s')], dark)
model('core_flux_core', CORE, cage + [box((1.6, 1.6, .2), (14.4, 14.4, .8), '#v'), box((1.6, 1.6, 15.2), (14.4, 14.4, 15.8), '#v'), box((.2, 1.6, 1.6), (.8, 14.4, 14.4), '#v'), box((15.2, 1.6, 1.6), (15.8, 14.4, 14.4), '#v')], dark)
part('ind_flux_crystal', CORE, [lit(box((5, 3, 5), (11, 13, 11), '#Fx')), lit(box((5, 3, 5), (11, 13, 11), '#Fx', rot=('y', 45, (8, 8, 8))))])
PARTS_OF['core_flux_core'] = ['ind_flux_crystal']
model('core_aether_core', CORE, cage + [box((1.6, 1.6, .2), (14.4, 14.4, .8), '#v'), box((1.6, 1.6, 15.2), (14.4, 14.4, 15.8), '#v'), box((.2, 1.6, 1.6), (.8, 14.4, 14.4), '#v'), box((15.2, 1.6, 1.6), (15.8, 14.4, 14.4), '#v')], dark)
part('ind_aether_orb', CORE, [lit(b) for b in wheel('y', (8, 8, 8), 3.4, 6.8, '#Ae')] + wheel('y', (8, 8, 8), 5.6, .6, '#b'))
PARTS_OF['core_aether_core'] = ['ind_aether_orb']
model('core_chamber', C, cage + [box((1.6, 1.6, .2), (14.4, 14.4, .8), '#v'), box((1.6, 1.6, 15.2), (14.4, 14.4, 15.8), '#v'), box((.2, 1.6, 1.6), (.8, 14.4, 14.4), '#v'), box((15.2, 1.6, 1.6), (15.8, 14.4, 14.4), '#v'), box((1.6, 1.6, 1.6), (14.4, 2.4, 14.4), '#c')], dark)
model('core_stabilizer', C, [box((2, 0, 2), (14, 2, 14), '#k'), box((7, 2, 7), (9, 14, 9), '#s'), box((5, 14, 5), (11, 16, 11), '#b')], dark)
part('ind_stab_ring_a', C, frame((2, 3, 7.4), (14, 13, 8.6), '#n', 1.2))
part('ind_stab_ring_b', C, frame((3.4, 4.4, 6.2), (12.6, 11.6, 9.8), '#b', 1, axis='x'))
PARTS_OF['core_stabilizer'] = ['ind_stab_ring_a', 'ind_stab_ring_b']
model('core_cooling', C, [box((1, 1, 6), (15, 15, 10), '#m')] + frame((0, 0, 5), (16, 16, 11), '#k', 1.2) + frame((1.4, 1.4, 3), (14.6, 14.6, 5), '#n', 1.2) + [box((5, 5, 10), (11, 11, 16), '#n')], rad)
PARTS_OF['core_cooling'] = ['ind_fan']
model('core_converter', C, [box((0, 0, 0), (16, 2, 16), '#k'), box((0, 14, 0), (16, 16, 16), '#k'), box((0, 2, 0), (2, 14, 2), '#k'), box((14, 2, 0), (16, 14, 2), '#k'), box((0, 2, 14), (2, 14, 16), '#k'), box((14, 2, 14), (16, 14, 16), '#k')], dark)
part('ind_converter_drum', C, wheel('z', (8, 8, 8), 5, 12, '#w') + wheel('z', (8, 8, 8), 1.6, 16, '#h') + wheel('z', (8, 8, 1.6), 5.4, .8, '#b') + wheel('z', (8, 8, 14.4), 5.4, .8, '#b'))
PARTS_OF['core_converter'] = ['ind_converter_drum']
model('core_transmitter', CC, [box((3, 0, 3), (13, 3, 13), '#k'), box((7, 3, 7), (9, 13, 9), '#c')] + [box((5.6, y, 5.6), (10.4, y + 1.2, 10.4), '#o') for y in (4.5, 7.5, 10.5)] + [lit(box((6.8, 13, 6.8), (9.2, 15.4, 9.2), '#L'))], dark)
model('core_monitor', CC, [box((1, 0, 4), (15, 4, 15), '#k'), box((1.4, 4, 9), (14.6, 15, 12), '#p'), lit(box((2.4, 5, 8.6), (13.6, 14, 9), '#X', north={'texture': '#X', 'uv': [0, 0, 16, 16]})), box((2, 1, 3), (14, 3, 4), '#B', north={'texture': '#B', 'uv': [0, 0, 16, 16]})], dark)
model('core_safety', dict(CC, R=lamp_red), [box((1, 0, 3), (15, 15, 15), '#e'), box((3, 3, 2), (13, 13, 3), '#z'), box((7, 6, 0), (9, 14, 2), '#d'), box((6, 12.6, -.4), (10, 14.6, 1), '#y'), lit(box((11.4, 13.4, 2.6), (13.6, 15.6, 3), '#R'))], block_red)
model('core_feed', C, [box((5, 5, 4), (11, 11, 16), '#s'), box((0, 5, 7), (16, 11, 13), '#s'), box((4, 4, 13), (12, 12, 16), '#b')] + wheel('z', (8, 8, 2), 5, .8, '#r') + [box((7.4, 7.4, 2), (8.6, 8.6, 4), '#d')], s_steel)
model('energy_core', CC, cabinet('#p', '#O', [lit(box((2.4, 7, 1.6), (13.6, 13, 2), '#X', north={'texture': '#X', 'uv': [0, 0, 16, 16]})), box((2.4, 3, 1.6), (13.6, 6, 2), '#B', north={'texture': '#B', 'uv': [0, 0, 16, 16]})]), steel)

# ---------------- motor naval e painel ----------------
marine = [box((0, 0, 1), (16, 2.4, 15), '#k'), box((1.4, 2.4, 1.6), (14.6, 9, 14.4), '#a')] + [b for z in (2, 6.2, 10.4) for b in (box((1.6, 9, z), (6.4, 13.4, z + 3.4), '#p'), box((9.6, 9, z), (14.4, 13.4, z + 3.4), '#p'))] \
    + [box((6.4, 9, 2), (9.6, 11, 14), '#d')] + wheel('y', (8, 13.4, 8), 1.6, 5.2, '#u') + [box((6.2, 15, 6.2), (9.8, 16, 9.8), '#u'), box((0, 3.6, 3), (1.4, 7.4, 13), '#s'), box((14.6, 3.6, 3), (16, 7.4, 13), '#s')] \
    + wheel('z', (8, 8, 1.2), 3.4, .8, '#b') + wheel('z', (8, 8, 14.8), 3.4, .8, '#b')
model('marine_engine', C, marine, block_navy)
model('industrial_panel', CC, [box((1, 0, 4), (15, 6, 15), '#k'), box((1, 6, 6), (15, 14, 12), '#p', rot=('x', -22.5, (8, 10, 9))), lit(box((2.4, 7, 5.6), (13.6, 13, 6), '#S', north={'texture': '#S', 'uv': [0, 0, 16, 16]}, rot=('x', -22.5, (8, 10, 9)))), box((2, 2, 3.6), (14, 5, 4), '#B', north={'texture': '#B', 'uv': [0, 0, 16, 16]})], steel)

# ---------------- itens 3D ----------------
def jerry(col):
    t = Tex(fill=col[2]).grain(col, 1610, .2); t.frame(0, 0, 15, 15, col[3], col[0]); t.rect(3, 3, 12, 3, col[1]).rect(3, 12, 12, 12, col[1]).rect(3, 3, 3, 12, col[1]).rect(12, 3, 12, 12, col[1]); return t
for name, col in (('gasoline_canister', RED), ('diesel_canister', YELLOW), ('biofuel_canister', GREEN)):
    jt = tex('ind_' + name, jerry(col))
    ITEM3D[name] = ({'j': jt, 'b': s_brass, 'd': s_dark}, [box((3, 0, 5), (13, 13, 11), '#j'), box((4, 13, 6.4), (9, 15, 9.6), '#j'), box((5, 14.6, 7), (8, 15.6, 9), '#d'), box((10, 13, 7), (12, 15.4, 9), '#b'), box((3.4, 5, 4.6), (12.6, 6, 11.4), '#d')], jt)
ITEM3D['flux_cell'] = ({'c': flux_t, 'b': s_brass, 'd': s_dark}, [lit(box((5, 2, 5), (11, 13, 11), '#c')), box((4, 0, 4), (12, 2, 12), '#d'), box((4, 13, 4), (12, 15, 12), '#d'), box((7, 15, 7), (9, 16, 9), '#b')], flux_t)
ITEM3D['aether_rod'] = ({'c': aether_t, 'b': s_brass}, [lit(box((7, 0, 7), (9, 16, 9), '#c', rot=('z', 45, (8, 8, 8)))), box((6.4, 0, 6.4), (9.6, 2, 9.6), '#b', rot=('z', 45, (8, 8, 8))), box((6.4, 14, 6.4), (9.6, 16, 9.6), '#b', rot=('z', 45, (8, 8, 8)))], aether_t)

# ---------------- escrita ----------------
MINE_T = sorted(set(T) - before_T); MINE_B = sorted(set(B) - before_B); MINE_P = sorted(set(P) - before_P)
FACING6 = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
HORIZONTAL = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}
def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True); json.dump(obj, open(path, 'w'), indent=2); open(path, 'a').write('\n')
if __name__ == '__main__':
    for n in MINE_T:
        T[n].im.save(f'{ROOT}/textures/block/{n}.png')
        if n in ANIM: json.dump({'animation': {'frametime': ANIM[n]}}, open(f'{ROOT}/textures/block/{n}.png.mcmeta', 'w'))
    for n in MINE_B:
        clean(B[n][1])
    for n in MINE_P:
        clean(P[n][1])
    for n in MINE_B:
        emit(f'{ROOT}/models/block/{n}.json', *B[n])
    for n in MINE_P:
        for q in P[n][1]: [f.pop('cullface', None) for f in q['faces'].values()]
        emit(f'{ROOT}/models/block/part/{n}.json', *P[n])
    for n in MINE_B:
        if n.endswith('_on'):
            continue
        emit(f'{ROOT}/models/item/{n}.json', *build.merged(n), .5 if n in ('marine_engine',) else None)
    for n, (t, e, p) in ITEM3D.items():
        clean(e); emit(f'{ROOT}/models/item/{n}.json', t, e, p, .9)
    six = [n for n in MINE_B if n.startswith(('engine_', 'motor_', 'turbine_', 'core_')) and n != 'motor_output']
    for n in six:
        write(f'{ROOT}/blockstates/{n}.json', {'variants': {f'facing={f}': dict({'model': f'mechanica:block/{n}'}, **r) for f, r in FACING6.items()}})
    for n in ('built_motor', 'built_turbine', 'energy_core', 'industrial_panel', 'marine_engine'):
        write(f'{ROOT}/blockstates/{n}.json', {'variants': {f'facing={f}': dict({'model': f'mechanica:block/{n}'}, **r) for f, r in HORIZONTAL.items()}})
    write(f'{ROOT}/blockstates/motor_output.json', {'variants': {'': {'model': 'mechanica:block/motor_output'}}})
    write(f'{ROOT}/blockstates/combustion_engine.json', {'variants': {f'facing={f},lit={l}': dict({'model': 'mechanica:block/combustion_engine' + ('_on' if l == 'true' else '')}, **r) for f, r in HORIZONTAL.items() for l in ('false', 'true')}})
    print(len(MINE_T), 'texturas,', len(MINE_B), 'modelos,', len(MINE_P), 'pecas,', len(ITEM3D), 'itens 3D')
