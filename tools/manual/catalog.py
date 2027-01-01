"""Gera as paginas do catalogo e os textos delas. Uso: python3 tools/manual/catalog.py

Cada pagina: o item sozinho (com o texto do catalogo), depois ate dois exemplos tirados das licoes do manual onde ele aparece em
destaque, e os exemplos montados a mao em catalog_data.
"""
import json, os, re
from lessons import LESSONS
from build import lesson as compile_lesson, ASSETS, name
from catalog_data import ENTRIES, MAKERS

MOST_EXAMPLES = 2
BIGGEST = 500  # blocos: cenas maiores ficam de fora


def scenes(l):
    """Os passos de uma licao com a cena inteira de cada um."""
    cells, out = {}, []
    for st in l['steps']:
        for p in st.get('remove', ()):
            cells.pop(p, None)
        cells.update(st.get('add', {}))
        out.append((dict(cells), st))
    return out


def examples(item, hosts=()):
    """Passos de licoes com o item em destaque; senao, a licao que o explica; senao, as do bloco em que ele encaixa."""
    found = []
    for l in LESSONS:
        steps = scenes(l)
        for cells, st in steps:
            marked = [p for p in st.get('mark', ()) if p in cells and name(cells[p]) == item]
            if marked and len(cells) <= BIGGEST:
                found.append((l, cells, st, marked))
                break
    if not found:
        for l in LESSONS:
            if item in l['items']:
                for cells, st in scenes(l):
                    here = [p for p, s in cells.items() if name(s) == item]
                    if here and len(cells) <= BIGGEST:
                        found.append((l, cells, st, here[:4]))
                        break
    if not found:  # pecas que nao sao blocos: a licao que as explica, nos passos com destaque
        for l in LESSONS:
            if item in l['items']:
                for cells, st in scenes(l):
                    if st.get('mark') and len(cells) <= BIGGEST and len(found) < MOST_EXAMPLES:
                        found.append((l, cells, st, [p for p in st['mark'] if p in cells]))
                return found
    if not found:
        for h in hosts:
            if h != item:
                found += examples(h)
        return found[:MOST_EXAMPLES]
    found.sort(key=lambda f: len(f[1]))
    return found[:MOST_EXAMPLES]


DATA = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src/main/resources/data/mechanica/mechanica'))


def sample(machine):
    """Uma receita que mostra bem a maquina: de preferencia com entrada do jogo comum (minerio, tronco), senao a primeira."""
    found = []
    for kind in ('process', 'machining'):
        folder = f'{DATA}/{kind}/{machine}'
        if os.path.isdir(folder):
            for f in sorted(os.listdir(folder)):
                found.append(json.load(open(f'{folder}/{f}')))
    if not found:
        return None
    rank = lambda r: (0 if any('raw_' in i['item'] or '_ore' in i['item'] or 'log' in i['item'] for i in r['inputs'])
                      else 1 if all(i['item'].startswith('minecraft:') for i in r['inputs']) else 2)
    return sorted(found, key=rank)[0]


def flows(machine, at):
    """Itens entrando por cima da maquina e o produto saindo pelo lado, em volta."""
    r = sample(machine)
    if not r:
        return []
    x, y, z = at
    out = []
    def real(i):  # etiqueta (#...): mostra um item dela
        i = i.lstrip('#')
        if i in ('minecraft:logs', 'minecraft:logs_that_burn'):
            return 'minecraft:oak_log'
        if i == 'minecraft:planks':
            return 'minecraft:oak_planks'
        return i[:-1] if i.endswith('_logs') or i.endswith('_stems') else i
    for k, i in enumerate(r['inputs'][:2]):
        out.append(dict(item=real(i['item']), **{'from': (x + 0.5 - 0.25 * k, y + 2.7, z + 0.5), 'to': (x + 0.5, y + 1.15, z + 0.5)}, seconds=1.6, delay=0.35 * k, period=3.6))
    for k, o in enumerate(r['outputs'][:2]):
        out.append(dict(item=real(o['item']), **{'from': (x + 0.5, y + 0.5, z + 0.5), 'to': (x + 1.8, y + 0.25, z + 0.5 + 0.35 * k)}, seconds=1.2, delay=1.8 + 0.3 * k, period=3.6))
    return out


def page(order, e):
    item = e['id']
    host = e['host'] or {(0, 0, 0): item}
    spin = {p: (20.0, 20.0) for p in host} if e['spin'] else {}
    marked = [p for p, s in host.items() if name(s) == item] or list(host)[:1]
    steps = [dict(add=host, mark=marked, turn=spin, text=e['text'], yaw=e['yaw'])]
    if name(host.get(marked[0], '')) == item and sample(item):  # maquina: mostra o que entra e o que sai
        steps[0]['flows'] = flows(item, marked[0])
        steps[0]['turn'] = steps[0]['turn'] or {marked[0]: (20.0, 20.0)}
    for x in e['ex']:
        steps.append(dict(add=x['add'], mark=x.get('mark', []), turn=x.get('turn', {}), belts=x.get('belts', []), text=x['text'], yaw=x.get('yaw', 35)))
    machines = [name(v) for v in host.values() if name(v) in MAKERS]
    if len(host) == 1 and machines and not e['ex'] and item != machines[0]:  # um material: a maquina que o faz, girando
        x = MAKERS[machines[0]]
        steps.append(dict(add=x['add'], mark=x['mark'], turn=x['turn'], text=x['text'], yaw=35))
    for l, cells, st, here in examples(item, [name(v) for v in host.values()]):
        if len(steps) > MOST_EXAMPLES:
            break
        m = st.get('motion')
        if m and m['blocks'] != 'all' and any(p not in cells for p in m['blocks']):
            m = None
        steps.append(dict(add=cells, mark=here, turn={p: v for p, v in st.get('turn', {}).items() if p in cells}, belts=[b for b in st.get('belts', []) if b[0] in cells and b[1] in cells],
                          motion=m, text=st['text'], yaw=st.get('yaw', l.get('yaw', 35))))
    # cada passo troca a cena inteira
    raw, before = [], {}
    for st in steps:
        st = {k: v for k, v in st.items() if v}
        st['remove'] = [p for p in before if p not in st['add']]
        before = st['add']
        raw.append(st)
    out = compile_lesson(order, dict(icon=item, items=[item], steps=raw, yaw=35))
    out['stage'] = e['stage']
    out['item'] = 'mechanica:' + item
    return out, [st['text'] for st in raw]


STAGES = [('Força e processamento', 'Power and processing'), ('Metalurgia e usinagem', 'Metalwork and machining'), ('Energia', 'Energy'), ('Automação e transporte', 'Automation and transport'),
          ('Primeiros veículos', 'First vehicles'), ('Engenharia veicular', 'Vehicle engineering'), ('Água e ar', 'Water and air'), ('Naves', 'Spacecraft'), ('Decoração', 'Decoration')]
UI = {'title': ('Catálogo de peças', 'Parts catalogue'), 'search': ('Buscar', 'Search'), 'open': ('Catálogo', 'Catalogue'), 'lessons': ('Lição', 'Lesson'),
      'hint': ('Shift + %s: catálogo', 'Shift + %s: catalogue')}

if __name__ == '__main__':
    folder = ASSETS + '/catalog'
    os.makedirs(folder, exist_ok=True)
    for f in os.listdir(folder):
        os.remove(f'{folder}/{f}')
    entries = sorted(ENTRIES, key=lambda e: (e['stage'], e['id'] != 'engineer_manual'))
    seen, texts, auto = set(), ({}, {}), 0
    for i, e in enumerate(entries):
        assert e['id'] not in seen, e['id']
        seen.add(e['id'])
        out, steps = page(i, e)
        auto += len(steps) - 1 - len(e['ex'])
        with open(f"{folder}/{e['id']}.json", 'w') as f:
            json.dump(out, f, indent=1)
            f.write('\n')
        for k in (0, 1):
            for n, t in enumerate(steps):
                texts[k][f"catalog.mechanica.{e['id']}.{n + 1}"] = t[k]
    for k in (0, 1):
        for n, s in enumerate(STAGES):
            texts[k][f'catalog.mechanica.stage.{n + 1}'] = s[k]
        for key, v in UI.items():
            texts[k][f'catalog.mechanica.{key}'] = v[k]
    for k, lang in enumerate(('pt_br', 'en_us')):
        path = f'{ASSETS}/lang/{lang}.json'
        old = json.load(open(path))
        new = {a: b for a, b in old.items() if not a.startswith('catalog.mechanica.')}
        new.update(texts[k])
        with open(path, 'w') as f:
            json.dump(new, f, indent=2, ensure_ascii=False)
            f.write('\n')
    # abas do modo criativo na ordem do catalogo: quem aprende pelo catalogo acha tudo no mesmo lugar no inventario
    tabs = [('power', 'water_wheel', (1, 2)), ('energy', 'generator', (3, 4)), ('vehicles', 'cockpit', (5, 6)), ('flight', 'propeller', (7, 8))]
    exo = lambda i: i.startswith('exo_') or i in ('veridium_ingot', 'veridium_plate', 'zenithium_ingot', 'zenithium_plate')
    order = {'tabs': []}
    for tab, icon, stages in tabs:
        order['tabs'].append({'id': tab, 'icon': 'mechanica:' + icon,
                              'items': ['mechanica:' + e['id'] for e in entries if e['stage'] in stages and not exo(e['id'])]})
    order['tabs'].append({'id': 'exoarmor', 'icon': 'mechanica:exo_chestplate', 'items': ['mechanica:' + e['id'] for e in entries if exo(e['id'])]})
    with open(ASSETS + '/creative_tabs.json', 'w') as f:
        json.dump(order, f, indent=1)
        f.write('\n')
    pt = json.load(open(f'{ASSETS}/lang/pt_br.json'))
    every = {k.split('.')[2] for k in pt if re.match(r'(block|item)\.mechanica\.[a-z_]+$', k)}
    print(len(entries), 'paginas,', auto, 'exemplos das licoes; sem pagina:', sorted(every - seen), '; sem item:', sorted(seen - every))


LOOSE = {'color', 'tire', 'spring', 'damper', 'belt', 'left', 'right', 'rotor', 'parts', 'keys', 'rolled', 'open', 'finish', 'glow', 'charge', 'light', 'terminals', 'lit', 'level', 'size', 'plates', 'filled', 'load', 'fill'}


def check():
    """Propriedades que o bloco nao tem: o jogo recusaria a pagina inteira."""
    known, values = {}, {}
    for f in os.listdir(ASSETS + '/blockstates'):
        b = f[:-5]
        o = json.load(open(f'{ASSETS}/blockstates/{f}'))
        props = set()
        for key in o.get('variants', {}):
            for kv in filter(None, key.split(',')):
                k, v = kv.split('=')
                props.add(k)
                values.setdefault((b, k), set()).add(v)
        for part in o.get('multipart', []):
            for k, v in part.get('when', {}).items():
                props.add(k)
        known[b] = props
    src = open(os.path.join(os.path.dirname(__file__), 'lessons.py')).read()
    for b, props in re.findall(r"'([a-z_]+)\[([^'\]]*)\]", src):
        for kv in props.split(','):
            if '=' in kv and '{' not in kv:
                known.setdefault(b, set()).add(kv.split('=')[0])
    bad = set()
    for f in os.listdir(ASSETS + '/catalog'):
        for st in json.load(open(f'{ASSETS}/catalog/{f}'))['steps']:
            for s in st.get('add', {}).values():
                if not s.startswith('mechanica:'):
                    continue
                b = name(s)[len('mechanica:'):]
                if b not in known:
                    bad.add((f, s, 'sem bloco'))
                    continue
                for kv in filter(None, s[len(name(s)) + 1:-1].split(',')) if '[' in s else ():
                    k, v = kv.split('=')
                    if k not in known[b] and k not in LOOSE or (b, k) in values and v not in values[(b, k)] and k not in LOOSE:
                        bad.add((f, s, k))
    return sorted(bad)


if __name__ == '__main__':
    for b in check():
        print('RUIM', b)
