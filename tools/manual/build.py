"""Gera as licoes do manual e os textos delas. Uso: python3 tools/manual/build.py"""
import json, os
from lessons import LESSONS
HERE = os.path.dirname(os.path.abspath(__file__)); ASSETS = os.path.abspath(HERE + '/../../src/main/resources/assets/mechanica')
SIDES = {'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0), 'south': (0, 0, 1), 'north': (0, 0, -1)}

def name(state): return state.split('[')[0]

def reach(state, side):
    """Se um cano, cabo ou barra vizinho se liga a este bloco por este lado (visto daqui)."""
    n = name(state); props = dict(p.split('=') for p in state[len(n) + 1:-1].split(',')) if '[' in state else {}
    f = props.get('facing'); back_of = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}; back = back_of.get(f)
    if n == 'fluid_valve': return SIDES[side][' xyz'.index(props['axis']) - 1] != 0
    if n in ('circuit_breaker', 'fuse_box', 'transformer'): return side in (f, back)
    if n.endswith('_battery'): return side == props.get('terminals', 'up')
    if n == 'electric_lamp' or n == 'electric_motor' or n.endswith('motor_housing') or n == 'generator' or n == 'electric_heater': return True
    if n == 'boiler': return side == 'up' if props.get('_for') == 'steam' else side not in ('up', f)
    if n == 'steam_turbine': return side == 'up'
    if n in ('storage_tank', 'condenser'): return True
    if n == 'fluid_pump': return side in (f, back)
    if n == 'plasma_reactor': return True
    if n.endswith('plasma_thruster'): return side != {**back_of, 'up': 'down', 'down': 'up'}[f]
    if n in ('cockpit', 'vehicle_wheel', 'landing_gear'): return True
    return False
JOINS = {'electric_cable': {'circuit_breaker', 'fuse_box', 'transformer', 'electric_lamp', 'electric_motor', 'motor_housing', 'industrial_motor_housing', 'generator', 'basic_battery', 'industrial_battery', 'crystal_battery', 'plasma_reactor', 'plasma_thruster', 'large_plasma_thruster', 'electric_heater'}, 'steam_pipe': {'boiler', 'steam_turbine'},
         'fluid_pipe': {'boiler', 'fluid_valve', 'storage_tank', 'condenser', 'fluid_pump'}, 'steering_rod': {'cockpit', 'vehicle_wheel', 'landing_gear', 'control_surface', 'boat_rudder', 'sealed_rod', 'steering_box', 'steering_shaft', 'tie_rod_end', 'articulated_joint', 'arm_joint', 'turntable', 'hydraulic_distributor', 'hydraulic_steering', 'hydraulic_cylinder'},
         'hydraulic_hose': {'hydraulic_pump', 'hydraulic_reservoir', 'hydraulic_filter', 'hydraulic_valve', 'hydraulic_distributor', 'hydraulic_motor', 'hydraulic_steering', 'hydraulic_cylinder', 'hydraulic_suspension', 'articulated_joint', 'arm_joint', 'turntable'}}
JOINS['tie_rod_end'] = JOINS['steering_rod'] | {'steering_rod'}

def joined(cells):
    """Preenche as pontas de canos, cabos e barras conforme os vizinhos."""
    out = {}
    for p, s in cells.items():
        n = name(s)
        if n in JOINS:
            ends = []
            for side, d in SIDES.items():
                q = cells.get(tuple(a + b for a, b in zip(p, d))); opposite = [k for k, v in SIDES.items() if v == tuple(-x for x in d)][0]
                on = q is not None and (name(q) == n or name(q) in JOINS[n] and (n in ('steering_rod', 'tie_rod_end', 'hydraulic_hose') or reach(q.replace('boiler[', 'boiler[_for=' + ('steam' if n == 'steam_pipe' else 'water') + ',', 1), opposite)))
                ends.append(f'{side}={"plug" if on and n == "electric_cable" and name(q) != n else str(on).lower()}')
            s = f"{n}[{','.join(sorted(ends))}]"
        out[p] = s
    return out

def full(s): return s if ':' in s else 'mechanica:' + s
def key(p): return ' '.join(map(str, p))

def lesson(order, l):
    cells, shown, steps = {}, {}, []
    for st in l['steps']:
        for p in st.get('remove', ()): cells.pop(p)
        cells.update(st.get('add', {})); now = joined(cells); step = {'yaw': st.get('yaw', l.get('yaw', 35))}
        changed = {p: s for p, s in now.items() if shown.get(p) != s}; gone = [p for p in shown if p not in now]
        if changed: step['add'] = {key(p): full(s) for p, s in sorted(changed.items())}
        if gone: step['remove'] = [key(p) for p in sorted(gone)]
        for p in st.get('turn', {}): assert p in now, (l['id'], p)
        slow = lambda p: .2 if name(now[p]) in ('vehicle_wheel', 'landing_gear') else 1  # a roda ja e desenhada na velocidade dela
        if st.get('turn'): step['turn'] = {key(p): [round(x * slow(p), 3) for x in (v if isinstance(v, tuple) else (v, 0))] for p, v in sorted(st['turn'].items())}
        if st.get('mark'): step['mark'] = [key(p) for p in st['mark']]
        if st.get('belts'): step['belts'] = [[key(a), key(b)] for a, b in st['belts']]
        if st.get('flows'): step['flows'] = [dict(item=f['item'], **{k: ' '.join(str(round(c, 3)) for c in f[k]) for k in ('from', 'to')}, **{k: f[k] for k in ('seconds', 'delay', 'period') if k in f}) for f in st['flows']]
        if st.get('motion'): m = dict(st['motion']); m['blocks'] = [key(p) for p in (now if m['blocks'] == 'all' else m['blocks'])]; step['motion'] = m
        shown = now; steps.append(step)
    return {'order': order, 'icon': full(l['icon']), 'items': [full(i) for i in l['items']], 'steps': steps}

if __name__ == '__main__':
    os.makedirs(ASSETS + '/manual', exist_ok=True); texts = ({}, {})
    for f in os.listdir(ASSETS + '/manual'): os.remove(f'{ASSETS}/manual/{f}')
    for i, l in enumerate(LESSONS):
        with open(f"{ASSETS}/manual/{l['id']}.json", 'w') as f: json.dump(lesson(i, l), f, indent=1); f.write('\n')
        for k in (0, 1):
            texts[k][f"manual.mechanica.{l['id']}"] = l['title'][k]
            for n, st in enumerate(l['steps']): texts[k][f"manual.mechanica.{l['id']}.{n + 1}"] = st['text'][k]
    for k, lang in enumerate(('pt_br', 'en_us')):
        path = f'{ASSETS}/lang/{lang}.json'; old = json.load(open(path)); fixed = {'manual.mechanica.previous', 'manual.mechanica.next', 'manual.mechanica.hint'}
        new = {a: b for a, b in old.items() if not a.startswith('manual.mechanica.') or a in fixed}; new.update(texts[k])
        with open(path, 'w') as f: json.dump(new, f, indent=2, ensure_ascii=False); f.write('\n')
    print(len(LESSONS), 'licoes,', sum(len(l['steps']) for l in LESSONS), 'passos')
