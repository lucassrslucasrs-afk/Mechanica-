"""Gera texturas e modelos em src/main/resources. Uso: python3 tools/art/build.py"""
import glob, json, os, re
from blocks15 import *
import particles
ALONE = {'drive_belt', 'drive_chain'}  # usadas direto pelo desenho da correia
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(HERE + '/../../src/main/resources/assets/mechanica')
def auto(f, a, b):
    return {'north': [16-b[0],16-b[1],16-a[0],16-a[1]], 'south': [a[0],16-b[1],b[0],16-a[1]], 'west': [a[2],16-b[1],b[2],16-a[1]], 'east': [16-b[2],16-b[1],16-a[2],16-a[1]], 'up': [a[0],a[2],b[0],b[2]], 'down': [a[0],16-b[2],b[0],16-a[2]]}[f]
def clean(els):
    for e in els:
        for n, f in e['faces'].items():
            if 'uv' not in f:  # sempre explicito e dentro da textura
                u = auto(n, e['from'], e['to']); du, dv = u[2] - u[0], u[3] - u[1]
                x = min(max(u[0], 0), 16 - min(16, du)); y = min(max(u[1], 0), 16 - min(16, dv)); f['uv'] = [round(q, 3) for q in (x, y, x + min(16, du), y + min(16, dv))]
        e['from'] = [round(q, 3) for q in e['from']]; e['to'] = [round(q, 3) for q in e['to']]
    return els
SIDES = {'down': (1, 'from', -1), 'up': (1, 'to', 1), 'north': (2, 'from', -1), 'south': (2, 'to', 1), 'west': (0, 'from', -1), 'east': (0, 'to', 1)}
def clashes(els, textures):
    """Faces no mesmo plano, sobrepostas e com desenhos diferentes: o jogo nao sabe qual mostrar, e elas piscam."""
    flat = [e for e in els if 'rotation' not in e]
    for i, a in enumerate(flat):
        for b in flat[i + 1:]:
            for side, (axis, end, out) in SIDES.items():
                if side in a['faces'] and side in b['faces'] and abs(a[end][axis] - b[end][axis]) < 1e-3 and textures[a['faces'][side]['texture'][1:]] != textures[b['faces'][side]['texture'][1:]]:
                    over = [min(a['to'][k], b['to'][k]) - max(a['from'][k], b['from'][k]) for k in range(3) if k != axis]
                    if min(over) > .01: yield a, b, side, axis, end, out
def separate(els, textures):
    """A face menor passa um fio de cabelo a frente da outra."""
    size = lambda e, axis: (e['to'][(axis + 1) % 3] - e['from'][(axis + 1) % 3]) * (e['to'][(axis + 2) % 3] - e['from'][(axis + 2) % 3])
    for _ in range(200):
        found = next(clashes(els, textures), None)
        if not found: return
        a, b, _, axis, end, out = found; e = b if size(b, axis) <= size(a, axis) else a
        e[end][axis] = round(e[end][axis] + out * .02, 3)
def emit(path, textures, els, particle, scale=None):
    els = json.loads(json.dumps(els)); separate(els, textures); assert not list(clashes(els, textures)), path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    used = {f['texture'][1:] for e in els for f in e['faces'].values()}
    t = {k: v for k, v in textures.items() if k in used}; t['particle'] = particle
    pose = {'display': {'gui': {'rotation': [30, 225, 0], 'scale': [scale] * 3}, 'ground': {'translation': [0, 3, 0], 'scale': [scale * .4] * 3}, 'fixed': {'scale': [scale * .8] * 3},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [scale * .6] * 3}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [scale * .64] * 3}, 'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [scale * .64] * 3}}} if scale else {}
    json.dump({'parent': 'minecraft:block/block', **pose, 'render_type': 'minecraft:cutout' if not any('glass' in v or 'mesh' in v for v in t.values()) else 'minecraft:translucent' if any('glass' in v for v in t.values()) else 'minecraft:cutout', 'textures': t, 'elements': els}, open(path, 'w'), separators=(',', ':'))
def merged(name):
    if name in ('fluid_pipe_core', 'steam_pipe_core', 'electric_cable_core', 'heat_conductor_core', 'steering_rod_core', 'tie_rod_end_core', 'hydraulic_hose_core'):
        t, els, p = B[name[:-5] + '_arm']; north = json.loads(json.dumps(els)); t = dict(t, core=p)
        south = json.loads(json.dumps(els))
        for e in south: e['from'][2], e['to'][2] = 16 - e['to'][2], 16 - e['from'][2]
        core = json.loads(json.dumps(B[name][1]))
        for e in core: [f.update(texture='#core') for f in e['faces'].values()]
        out = north + south + core
        for e in out: [f.pop('cullface', None) for f in e['faces'].values()]
        return t, out, p
    t, els, p = B[name]; t = dict(t); els = json.loads(json.dumps(els))
    for i, q in enumerate(PARTS_OF.get(re.sub('_(0|on)$', '', name), [])):
        q, off = q if isinstance(q, tuple) else (q, (0, 0, 0)); pt, pe, _ = P[q]; pe = json.loads(json.dumps(pe))
        for k, v in pt.items(): t[f'{k}{i}'] = v
        for e in pe:
            for k in ('from', 'to'): e[k] = [round(a + b, 3) for a, b in zip(e[k], off)]
            if 'rotation' in e: e['rotation']['origin'] = [a + b for a, b in zip(e['rotation']['origin'], off)]
            for f in e['faces'].values(): f['texture'] += str(i)
        els += pe
    for e in els: [f.pop('cullface', None) for f in e['faces'].values()]
    return t, els, p
if __name__ == '__main__':
    for f in glob.glob(ROOT + '/textures/block/*') + glob.glob(ROOT + '/models/block/*.json') + glob.glob(ROOT + '/models/block/part/*.json'): os.remove(f)
    drawn = {v for els in (*B.values(), *P.values()) for v in (*els[0].values(), els[2])}
    for n, t in T.items():
        if K + n not in drawn and n not in ALONE: continue
        t.im.save(f'{ROOT}/textures/block/{n}.png')
        if n in ANIM: json.dump({'animation': {'frametime': ANIM[n]}}, open(f'{ROOT}/textures/block/{n}.png.mcmeta', 'w'))
    for d in (B, P):
        for els in d.values(): clean(els[1])
    for n, (t, e, p) in B.items(): emit(f'{ROOT}/models/block/{n}.json', t, e, p)
    for n, (t, e, p) in P.items():
        for q in e: [f.pop('cullface', None) for f in q['faces'].values()]
        emit(f'{ROOT}/models/block/part/{n}.json', t, e, p)
    for n in sorted({re.sub('_(on|alarm|\\d)$', '', k) for k in B if not re.match('battery_(light|charging|giving)|modular_chassis_|.*_bent$', k)} - {'cardan_up', 'fluid_pipe_arm', 'steam_pipe_arm', 'fluid_valve_open', 'electric_cable_arm', 'electric_cable_straight', 'electric_cable_plug', 'heat_conductor_arm', 'steering_rod_arm', 'tie_rod_end_arm', 'hydraulic_hose_arm', 'digging_bucket_full', *EXTRA_LOOKS, 'transformer_up', 'circuit_breaker_closed', 'fuse_box_closed', 'electric_lamp_dim', 'electric_lamp_bright', 'wing_upright', 'control_surface_upright', *(f'{w}_{s}' for w in ('wing', 'control_surface') for s in ('left_22', 'left_45', 'right_22', 'right_45'))}): emit(f"{ROOT}/models/item/{n.removesuffix('_side').replace('_pipe_core', '_pipe').replace('_cable_core', '_cable').replace('_conductor_core', '_conductor').replace('_rod_core', '_rod').replace('_hose_core', '_hose').replace('_end_core', '_end')}.json", *merged(n + '_0' if n + '_0' in B else n), DISPLAY.get(n))
    for tier in ('basic', 'advanced', 'industrial', 'crystal'):  # na mochila, as barras seguem a carga
        name = tier + '_battery'; f = f'{ROOT}/models/item/{name}.json'; m = json.load(open(f))
        m['overrides'] = [{'predicate': {'mechanica:charge': k}, 'model': f'mechanica:item/{name}_{k}'} for k in range(1, 5)]; json.dump(m, open(f, 'w'), separators=(',', ':'))
        for k in range(1, 5): emit(f'{ROOT}/models/item/{name}_{k}.json', *merged(f'{name}_{k}'), DISPLAY.get(name))
    for name, last in (('engine_block', 5), ('v_engine_block', 6), ('industrial_engine_block', 7), ('jet_engine_block', 6), ('turbofan_engine_block', 6)):  # na mochila, as pecas ja encaixadas
        f = f'{ROOT}/models/item/{name}.json'; m = json.load(open(f))
        m['overrides'] = [{'predicate': {'mechanica:parts': k}, 'model': f'mechanica:item/{name}_{k}'} for k in range(1, last + 1)]; json.dump(m, open(f, 'w'), separators=(',', ':'))
        for k in range(1, last + 1): emit(f'{ROOT}/models/item/{name}_{k}.json', *merged(f'{name}_{k}'), DISPLAY.get(name))
    for name in ('motor_housing', 'industrial_motor_housing'):  # idem, com o rotor escolhido: +10 = de imas
        looks = [(1, '1'), (2, '2'), (3, '3_copper'), (4, '4_copper'), (13, '3_magnet'), (14, '4_magnet')]; f = f'{ROOT}/models/item/{name}.json'
        emit(f, *merged(f'{name}_0'), DISPLAY.get(name)); m = json.load(open(f))
        m['overrides'] = [{'predicate': {'mechanica:parts': k}, 'model': f'mechanica:item/{name}_{q}'} for k, q in looks]; json.dump(m, open(f, 'w'), separators=(',', ':'))
        for k, q in looks: emit(f'{ROOT}/models/item/{name}_{q}.json', *merged(f'{name}_{q}'), DISPLAY.get(name))
    t, els, p = B['modular_chassis_core_0']; arm = B['modular_chassis_arm_0']; far = json.loads(json.dumps(arm[1]))  # na mochila, um pedaco de viga
    for e in far: e['from'][2], e['to'][2] = 16 - e['to'][2], 16 - e['from'][2]
    both = json.loads(json.dumps(els + arm[1])) + far; [f.pop('cullface', None) for e in both for f in e['faces'].values()]
    emit(f'{ROOT}/models/item/modular_chassis.json', dict(t), both, p, .8)
    for n, (q, k) in TIRES.items():
        json.dump({'parent': f'mechanica:block/part/{q}', 'display': {'gui': {'rotation': [15, 205, 0], 'scale': [k] * 3}, 'ground': {'translation': [0, 3, 0], 'scale': [k * .5] * 3}, 'fixed': {'scale': [k] * 3}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [k * .6] * 3},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [k * .7] * 3}, 'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [k * .7] * 3}}}, open(f'{ROOT}/models/item/{n}.json', 'w'), separators=(',', ':'))
    for n, t in ITEMS.items():
        t.im.save(f'{ROOT}/textures/item/{n}.png'); json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{n}'}}, open(f'{ROOT}/models/item/{n}.json', 'w'))
    particles.save(ROOT)
    print(len(T), 'texturas,', len(B), 'modelos,', len(P), 'pecas')
