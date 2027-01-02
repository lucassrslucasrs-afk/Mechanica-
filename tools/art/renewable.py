"""Moinho de vento, turbina eolica, paineis solares, anemometro, medidor, postes, central de baterias, cabos novos e os itens.

Uso: python3 tools/art/renewable.py
"""
import json, os, copy, random
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/assets/mechanica'))
CELL = ramp('0d1a3a 16295a 21407e 3a62a8 7ea4d8')
ALU = ramp('6a7078 8d949c b0b7be ccd2d8 eef1f3')
WHITE = ramp('9ea4aa bcc2c7 d5dade e6eaed f7f9fa')
CANVAS = ramp('7d6f55 a39478 c4b696 ddd1b3 f0e8d2')
OAK = ramp('3d2a16 5a3f22 7a5932 9a7444 b8915a')
CERAMIC = ramp('3a2414 5c3a1e 7d5230 a06d43 c8935f')
RUBBER_RED = ramp('2e0d0d 4a1414 6b1d1a 8e2a22 b23c2e')
RED_ON = ramp('5a0e0a 9a1a10 d62a18 ff5530 ff9a70')
LEAD = ramp('1f2226 2d3136 3d434a 50575f 687079')

def save(t, path):
    f = os.path.join(A, 'textures', path + '.png'); os.makedirs(os.path.dirname(f), exist_ok=True); t.im.save(f)

def write(rel, obj):
    f = os.path.join(A, rel); os.makedirs(os.path.dirname(f), exist_ok=True)
    with open(f, 'w') as h: json.dump(obj, h, indent=2); h.write('\n')

def cube(a, b, tex, **over):
    faces = {}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        if f in ('north', 'south'): uv = [a[0], 16 - b[1], b[0], 16 - a[1]]
        elif f in ('east', 'west'): uv = [a[2], 16 - b[1], b[2], 16 - a[1]]
        else: uv = [a[0], a[2], b[0], b[2]]
        uv = [max(0, min(16, v)) for v in uv]
        if uv[0] == uv[2]: uv[2] = min(16, uv[0] + 1)
        if uv[1] == uv[3]: uv[3] = min(16, uv[1] + 1)
        faces[f] = {'texture': over.get(f, tex), 'uv': uv}
    return {'from': list(a), 'to': list(b), 'faces': faces}

def model(name, textures, els, parent='minecraft:block/block', part=False, extra=None):
    t = dict(textures); t.setdefault('particle', list(textures.values())[0])
    m = {'parent': parent, 'render_type': 'minecraft:cutout', 'textures': t, 'elements': els}
    if extra: m.update(extra)
    write('models/block/' + ('part/' if part else '') + name + '.json', m)

# ---------- texturas ----------
def solar_face():
    t = Tex(fill=CELL[2])
    for y in range(16):
        for x in range(16):
            gx, gy = x % 5, y % 5
            if x == 0 or y == 0 or x == 15 or y == 15: t.px(x, y, ALU[3] if x + y < 15 else ALU[1])
            elif gx == 0 or gy == 0: t.px(x, y, ALU[2] if gx == 0 and gy == 0 else CELL[0])
            else:
                c = CELL[2] if (x + 2 * y) % 7 else CELL[3]
                if gx == 1 and gy == 1: c = CELL[4]
                t.px(x, y, c)
    return t

def frame():
    return panel(ALU, 201, rivets=False, grain=.12)

def canvas():
    t = Tex(fill=CANVAS[2]).grain(CANVAS, 202, .25)
    for i in range(16):
        t.px(i, 0, OAK[2]).px(i, 15, OAK[1]).px(0, i, OAK[2]).px(15, i, OAK[1])
        if i % 5 == 2:
            for j in range(16): t.px(i, j, OAK[3] if j % 2 else OAK[2])
    return t

def white_panel(seed):
    t = panel(WHITE, seed, rivets=False, grain=.1)
    for x in range(2, 14): t.px(x, 8, WHITE[1])
    return t

def meter_face():
    t = panel(LEAD, 203)
    t.rect(3, 3, 12, 8, ramp('0a1a0a 123012 1e4a1e 2e7a2e 66d266')[0])
    for x, y in ((4, 5), (5, 5), (7, 5), (8, 5), (10, 5), (11, 5), (4, 6), (7, 6), (10, 6)):
        t.px(x, y, ramp('0a1a0a 123012 1e4a1e 2e7a2e 66d266')[4])
    t.disc(8, 11.5, 2.2, BRASS[2]); t.px(8, 11, DARK[0]).px(9, 10, RED[3])
    return t

def bank_screen():
    t = panel(DARK, 204)
    t.rect(2, 2, 13, 9, ramp('061014 0b1f26 123540 1d5566 3fa6c2')[0])
    for i, h in enumerate((5, 6, 4, 6, 3)):
        for y in range(9 - h + 1, 9):
            t.px(3 + 2 * i, y, GLOW[3] if h > 3 else ORANGE[3]); t.px(4 + 2 * i, y, GLOW[2] if h > 3 else ORANGE[2])
    for x in range(3, 13): t.px(x, 12, BRASS[2] if x < 9 else DARK[2])
    t.px(12, 12, RED[3])
    return t

def insulator():
    t = Tex(fill=CERAMIC[2])
    for y in range(16):
        for x in range(16):
            t.px(x, y, CERAMIC[[3, 2, 1, 2][y % 4]] if x not in (0, 15) else CERAMIC[0])
    return t

def cable_tex(r, seed, stripe=None, spiral=False):
    s = Tex(fill=r[2]).grain(r, seed, .3)
    for x in range(16):
        s.px(x, 5, r[4]).px(x, 6, r[3]).px(x, 10, r[1])
        if spiral:
            for y in range(16):
                if (x + y) % 4 == 0: s.px(x, y, r[0])
        if stripe is not None: s.px(x, 8, stripe)
    across = Tex(fill=r[2])
    for y in range(16):
        for x in range(16):
            across.px(x, y, s.im.getpixel((y, x))[:3])
    cut = Tex(fill=r[1]); cut.disc(8, 8, 2.5, COPPER[3]); cut.disc(8, 8, 1.2, COPPER[4])
    joint = panel(r, seed + 1, rivets=False, grain=.2)
    return s, across, cut, joint

save(solar_face(), 'block/solar_face'); save(frame(), 'block/solar_frame'); save(canvas(), 'block/windmill_canvas')
save(planks(OAK, 205), 'block/windmill_wood'); save(white_panel(206), 'block/nacelle_white'); save(white_panel(207), 'block/tower_white')
save(meter_face(), 'block/energy_meter_face'); save(bank_screen(), 'block/battery_bank_screen'); save(insulator(), 'block/pole_insulator')
save(Tex(fill=OAK[2]).grain(OAK, 208, .3), 'block/pole_wood')
GRADES = {'thin_cable': (COPPER, 209, None, False, .6), 'high_voltage_cable': (ALU, 210, None, True, 1.3), 'armored_cable': (LEAD, 211, YELLOW[3], True, 1.2)}
for name, (r, seed, stripe, spiral, k) in GRADES.items():
    s, a, c, j = cable_tex(r, seed, stripe, spiral)
    save(s, 'block/' + name); save(a, 'block/' + name + '_across'); save(c, 'block/' + name + '_cut'); save(j, 'block/' + name + '_joint')
for name, r in (('signal_off', RUBBER_RED), ('signal_on', RED_ON)):
    s, a, c, j = cable_tex(r, 212, None, False)
    save(s, 'block/' + name); save(a, 'block/' + name + '_across'); save(j, 'block/' + name + '_joint')

# ---------- cabos: geometria do cabo comum, mais fina ou mais grossa ----------
def scaled(el, k, along):
    e = copy.deepcopy(el)
    for i in range(3):
        if i == along: continue
        e['from'][i] = round(8 + (e['from'][i] - 8) * k, 3); e['to'][i] = round(8 + (e['to'][i] - 8) * k, 3)
    return e

def remodel(src, dst, k, tex, core_all=False):
    m = json.load(open(os.path.join(A, 'models/block', src + '.json')))
    m['textures'] = {key: tex.get(key, v) for key, v in m['textures'].items()}
    m['textures']['particle'] = tex.get('a', m['textures'].get('particle'))
    m['elements'] = [scaled(e, k, -1 if core_all else 2) for e in m['elements']]
    write('models/block/' + dst + '.json', m)

for name, (r, seed, stripe, spiral, k) in GRADES.items():
    tex = {'a': 'mechanica:block/' + name, 'h': 'mechanica:block/' + name + '_across', 'c': 'mechanica:block/' + name + '_cut'}
    remodel('electric_cable_arm', name + '_arm', k, tex)
    remodel('electric_cable_straight', name + '_straight', k, tex)
    remodel('electric_cable_plug', name + '_plug', min(k, 1.0) if k < 1 else 1.0, {})
    remodel('electric_cable_core', name + '_core', k, {'a': 'mechanica:block/' + name + '_joint'}, core_all=True)
    bs = json.load(open(os.path.join(A, 'blockstates/electric_cable.json')))
    txt = json.dumps(bs).replace('mechanica:block/electric_cable_', 'mechanica:block/' + name + '_')
    write('blockstates/' + name + '.json', json.loads(txt))
    item = json.load(open(os.path.join(A, 'models/item/electric_cable.json')))
    item['textures'] = {'a': tex['a'], 'h': tex['h'], 'c': tex['c'], 'core': tex['a'], 'particle': tex['a']}
    item['elements'] = [scaled(e, k, 2) for e in item['elements']]
    write('models/item/' + name + '.json', item)

# cabo de sinal: nucleo e bracos, apagado e aceso
for state in ('off', 'on'):
    tex = {'a': 'mechanica:block/signal_' + state, 'h': 'mechanica:block/signal_' + state + '_across', 'c': 'mechanica:block/signal_' + state + '_joint'}
    remodel('electric_cable_arm', 'signal_cable_arm_' + state, .55, tex)
    remodel('electric_cable_core', 'signal_cable_core_' + state, .55, {'a': 'mechanica:block/signal_' + state + '_joint'}, core_all=True)
parts = []
levels_on = '|'.join(str(i) for i in range(1, 16))
for state, when in (('off', '0'), ('on', levels_on)):
    parts.append({'when': {'power': when}, 'apply': {'model': 'mechanica:block/signal_cable_core_' + state}})
    for side, rot in (('north', {}), ('south', {'y': 180}), ('west', {'y': 270}), ('east', {'y': 90}), ('up', {'x': 270}), ('down', {'x': 90})):
        parts.append({'when': {'power': when, side: 'true'}, 'apply': dict({'model': 'mechanica:block/signal_cable_arm_' + state}, **rot)})
write('blockstates/signal_cable.json', {'multipart': parts})
write('models/item/signal_cable.json', {'parent': 'mechanica:block/signal_cable_core_on'})

# ---------- blocos ----------
T = lambda n: 'mechanica:block/' + n
HRot = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}
# moinho: so a base do mastro no mundo; a cabeca e o renderizador
model('windmill', {'w': T('windmill_wood'), 's': T('casing_steel')}, [cube((2, 0, 2), (14, 3, 14), '#w'), cube((6, 3, 6), (10, 8, 10), '#s')])
model('windmill_head', {'w': T('windmill_wood'), 's': T('casing_steel'), 'r': T('casing_dark')},
      [cube((3, 3, 2), (13, 11, 14), '#w'), cube((2, 11, 1), (14, 14, 15), '#r'), cube((7, 6, -1), (9, 8, 2), '#s'), cube((6, 5, -2), (10, 9, -1), '#s')], part=True)
model('windmill_sail', {'w': T('windmill_wood'), 'c': T('windmill_canvas')},
      [cube((8, 7.5, -2.5), (32, 8.5, -1.5), '#w'), cube((11, 8.5, -2.2), (32, 15, -1.8), '#c'), cube((11, 14.5, -2.6), (32, 15.2, -1.4), '#w')], part=True)
model('windmill_tail_vane', {'w': T('windmill_wood'), 'c': T('windmill_canvas')},
      [cube((7.5, 9, 14), (8.5, 10, 32), '#w'), cube((7.8, 5, 22), (8.2, 15, 32), '#c')], part=True)
write('blockstates/windmill.json', {'variants': {'facing=%s,sails=%d,tail=%s' % (f, n, t): dict({'model': 'mechanica:block/windmill'}, **r) for f, r in HRot.items() for n in range(9) for t in ('false', 'true')}})
full_mill = [cube((2, 0, 2), (14, 3, 14), '#w'), cube((3, 3, 2), (13, 11, 14), '#w'), cube((2, 11, 1), (14, 14, 15), '#r'), cube((6, 5, -2), (10, 9, 1), '#s'),
             cube((7.5, 0, -1.5), (8.5, 16, -0.5), '#w'), cube((0, 7.5, -1.5), (16, 8.5, -0.5), '#w')]
write('models/item/windmill.json', {'parent': 'minecraft:block/block', 'textures': {'w': T('windmill_wood'), 's': T('casing_steel'), 'r': T('casing_dark'), 'particle': T('windmill_wood')},
      'elements': full_mill})
# turbina
nac = [cube((3, 4, 2), (13, 12, 16), '#n'), cube((5, 5, 0), (11, 11, 2), '#n'), cube((6, 6, -2), (10, 10, 0), '#s'), cube((6, 0, 6), (10, 4, 10), '#t')]
model('wind_nacelle', {'n': T('nacelle_white'), 's': T('casing_steel'), 't': T('tower_white')}, nac, part=True)
model('wind_turbine', {'n': T('nacelle_white'), 's': T('casing_steel'), 't': T('tower_white')}, nac)
write('blockstates/wind_turbine.json', {'variants': {'blade=%d,blades=%d,facing=%s' % (b, n, f): {'model': 'mechanica:block/wind_turbine'} for f in HRot for n in range(4) for b in range(4)}})
write('models/item/wind_turbine.json', {'parent': 'mechanica:block/wind_turbine'})
model('wind_tower', {'t': T('tower_white'), 'd': T('casing_steel')}, [cube((3, 0, 3), (13, 16, 13), '#t', up='#d', down='#d')])
write('blockstates/wind_tower.json', {'variants': {'': {'model': 'mechanica:block/wind_tower'}}})
write('models/item/wind_tower.json', {'parent': 'mechanica:block/wind_tower'})
# paineis
model('solar_panel', {'f': T('solar_face'), 'a': T('solar_frame'), 's': T('casing_steel')},
      [cube((0, 0, 0), (16, 2, 16), '#s'), cube((0, 2, 0), (16, 5, 16), '#a', up='#f')])
write('blockstates/solar_panel.json', {'variants': {'': {'model': 'mechanica:block/solar_panel'}}})
write('models/item/solar_panel.json', {'parent': 'mechanica:block/solar_panel'})
model('solar_tracker', {'a': T('solar_frame'), 's': T('casing_steel'), 'd': T('casing_dark')},
      [cube((2, 0, 2), (14, 2, 14), '#s'), cube((6, 2, 6), (10, 11, 10), '#a'), cube((5, 10, 5), (11, 12, 11), '#d')])
model('solar_tracker_panel', {'f': T('solar_face'), 'a': T('solar_frame')}, [cube((-2, 12, -2), (18, 14, 18), '#a', up='#f')], part=True)
write('blockstates/solar_tracker.json', {'variants': {'': {'model': 'mechanica:block/solar_tracker'}}})
write('models/item/solar_tracker.json', {'parent': 'minecraft:block/block', 'textures': {'a': T('solar_frame'), 's': T('casing_steel'), 'd': T('casing_dark'), 'f': T('solar_face'), 'particle': T('solar_frame')},
      'elements': [cube((2, 0, 2), (14, 2, 14), '#s'), cube((6, 2, 6), (10, 11, 10), '#a'), cube((0, 11, 0), (16, 13, 16), '#a', up='#f')]})
# anemometro
model('anemometer', {'s': T('casing_steel'), 'd': T('casing_dark')}, [cube((5, 0, 5), (11, 2, 11), '#d'), cube((7, 2, 7), (9, 12, 9), '#s')])
cups = [cube((7, 12, 7), (9, 14, 9), '#d')]
for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
    cups.append(cube((8 + min(0, dx * 6), 12.6, 8 + min(0, dz * 6)) if False else (min(8, 8 + dx * 6), 12.6, min(8, 8 + dz * 6)), (max(8, 8 + dx * 6) + (0.6 if dx == 0 else 0), 13.4, max(8, 8 + dz * 6) + (0.6 if dz == 0 else 0)), '#s'))
    cx, cz = 8 + dx * 6, 8 + dz * 6
    cups.append(cube((cx - 1.2, 12, cz - 1.2), (cx + 1.2, 14, cz + 1.2), '#c'))
model('anemometer_cups', {'s': T('casing_steel'), 'd': T('casing_dark'), 'c': T('casing_brass')}, cups, part=True)
write('blockstates/anemometer.json', {'variants': {'': {'model': 'mechanica:block/anemometer'}}})
write('models/item/anemometer.json', {'parent': 'minecraft:block/block', 'textures': {'s': T('casing_steel'), 'd': T('casing_dark'), 'c': T('casing_brass'), 'particle': T('casing_steel')},
      'elements': [cube((5, 0, 5), (11, 2, 11), '#d'), cube((7, 2, 7), (9, 12, 9), '#s')] + cups})
# medidor: caixa no meio do cabo, virada para a saida (FACING)
model('energy_meter', {'f': T('energy_meter_face'), 'd': T('casing_dark'), 'c': T('cable_cut')},
      [cube((3, 3, 0), (13, 13, 16), '#d', east='#f', west='#f', up='#f')])
DIR = {'north': {}, 'south': {'y': 180}, 'west': {'y': 270}, 'east': {'y': 90}, 'up': {'x': 270}, 'down': {'x': 90}}
write('blockstates/energy_meter.json', {'variants': {'enabled=%s,facing=%s' % (e, f): dict({'model': 'mechanica:block/energy_meter'}, **r) for f, r in DIR.items() for e in ('true', 'false')}})
write('models/item/energy_meter.json', {'parent': 'mechanica:block/energy_meter'})
# postes
for name, wood in (('wooden_pole', 'pole_wood'), ('steel_pole', 'casing_steel')):
    model(name, {'p': T(wood), 'i': T('pole_insulator'), 'a': T(wood)},
          [cube((5, 0, 5), (11, 14, 11), '#p'), cube((1, 11, 7), (15, 13, 9), '#a'), cube((7, 13, 7), (9, 16, 9), '#i'), cube((2, 13, 7.5), (3, 15, 8.5), '#i'), cube((13, 13, 7.5), (14, 15, 8.5), '#i')])
    write('blockstates/%s.json' % name, {'variants': {'': {'model': 'mechanica:block/' + name}}})
    write('models/item/%s.json' % name, {'parent': 'mechanica:block/' + name})
# central de baterias
model('battery_bank', {'s': T('battery_bank_screen'), 'd': T('casing_dark'), 'b': T('casing_brass')},
      [cube((0, 0, 0), (16, 16, 16), '#d', north='#s'), cube((1, 14, 1), (15, 16, 15), '#b')])
write('blockstates/battery_bank.json', {'variants': {'facing=%s' % f: dict({'model': 'mechanica:block/battery_bank'}, **r) for f, r in HRot.items()}})
write('models/item/battery_bank.json', {'parent': 'mechanica:block/battery_bank'})

# ---------- itens ----------
def sail_icon():
    t = Tex()
    for i in range(14):
        t.px(1 + i, 14 - i, OAK[3]).px(2 + i, 14 - i, OAK[1])
    for y in range(2, 11):
        for x in range(5 + (10 - y) // 2, 14):
            if x + y > 14: t.px(x, y, CANVAS[3] if (x + y) % 3 else CANVAS[2])
    return t

def tail_icon():
    t = Tex()
    for x in range(2, 14): t.px(x, 9, OAK[3]).px(x, 10, OAK[1])
    for y in range(2, 14):
        for x in range(10, 15):
            if abs(y - 8) <= (x - 9) * 1.2: t.px(x, y, CANVAS[3] if y < 8 else CANVAS[2])
    return t

def cell_icon():
    t = Tex()
    for y in range(3, 13):
        for x in range(3, 13):
            t.px(x, y, ALU[3] if x in (3, 12) or y in (3, 12) else CELL[3] if (x + y) % 4 else CELL[4])
    for x in range(4, 12): t.px(x, 7, ALU[2]).px(x, 8, ALU[2])
    t.px(12, 13, COPPER[3]).px(13, 14, COPPER[3])
    return t

def coil_icon(r, tail):
    t = Tex()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7) ** 2) ** .5
            if 3.0 <= d <= 6.5:
                t.px(x, y, r[3] if int(d * 2) % 2 and x + y < 15 else r[2] if int(d * 2) % 2 else r[1])
    for i in range(4): t.px(11 + i, 12 + i // 2, tail).px(12 + i, 12 + i // 2, r[1])
    return t

save(sail_icon(), 'item/windmill_sail'); save(tail_icon(), 'item/windmill_tail'); save(cell_icon(), 'item/solar_cell')
save(coil_icon(ALU, CERAMIC[3]), 'item/aerial_cable'); save(coil_icon(ramp('4a3a20 6e5530 93723f b8924f dab46a'), OAK[1]), 'item/rope')
for i in ('windmill_sail', 'windmill_tail', 'solar_cell', 'aerial_cable', 'rope'):
    write('models/item/%s.json' % i, {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'mechanica:item/' + i}})
print('ok')
