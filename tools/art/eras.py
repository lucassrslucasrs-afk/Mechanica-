"""Pinturas das quatro eras (o corpo das maquinas de cada era) e o acabamento que da mais tons as texturas.

Uso: python3 tools/art/eras.py
As maquinas de uma era ficam da mesma familia, como as carcacas de um tipo no jogo:
  I   engenharia medieval: carvalho com cintas de ferro
  II  metalurgia: ferro batido escuro, rebites grossos
  III vapor: cobre com rebites de latao e um pouco de patina
  IV  grandes industrias: aco pintado de verde industrial, gasto nas quinas
"""
import json, os, random, re, glob, hashlib
from PIL import Image
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/assets/mechanica'))

# rampas com mais degraus (7), a sombra puxando para o azul e a luz para o amarelo
OAK = ramp('2e1e10 45301a 5d4225 75552f 8d6a3c a6824d bf9a62')
IRON = ramp('16181c 22252b 2f333a 3d424a 4d535c 626973 7b838d')
COPPER7 = ramp('4a2016 6b3020 8c4529 ad5c33 c87544 de9158 efb07c')
PATINA = ramp('2a5a4c 3c7a64 58a083')
INDGREEN = ramp('18291f 22382a 2d4a36 3a5d44 4a7253 5f8a66 7aa27c')
STEEL7 = ramp('3a414a 525b65 6b7580 86909a a1abb4 bcc5cc d8dee2')
BRASS7 = ramp('4d3214 6e4a1c 926425 b6822f d6a142 ecc062 f8dc92')

def noise(t, r, seed, lo, hi, box=(0, 0, 15, 15), amount=.5):
    g = random.Random(seed)
    for y in range(box[1], box[3] + 1):
        for x in range(box[0], box[2] + 1):
            k = lo + int(g.random() * (hi - lo + 1)) if g.random() < amount else (lo + hi) // 2
            t.px(x, y, r[max(0, min(len(r) - 1, k))])

def bevel(t, r, box, hi=5, lo=1):
    x0, y0, x1, y1 = box
    for x in range(x0, x1 + 1):
        t.px(x, y0, r[hi]); t.px(x, y1, r[lo])
    for y in range(y0, y1 + 1):
        t.px(x0, y, r[hi] if y < y1 else r[lo]); t.px(x1, y, r[lo] if y > y0 else r[hi])
    t.px(x0, y1, r[(hi + lo) // 2]); t.px(x1, y0, r[(hi + lo) // 2])

def rivets(t, head, pts):
    for x, y in pts:
        t.px(x, y, head[-1]); t.px(x + 1, y, head[-3]); t.px(x, y + 1, head[-3]); t.px(x + 1, y + 1, head[1])

def era1():
    """Carvalho em tabuas verticais, veio escuro, cintas de ferro em cima e embaixo."""
    t = Tex()
    g = random.Random(11)
    for x in range(16):
        plank = x // 4
        base = [2, 3, 3, 2][plank]
        for y in range(16):
            k = base + (1 if g.random() < .28 else 0) - (1 if g.random() < .18 else 0)
            if x % 4 == 0:
                k = 1 if y % 5 else 2          # junta entre tabuas
            if x % 4 == 3:
                k -= 1
            t.px(x, y, OAK[max(0, min(6, k + 1))])
        for y in g.sample(range(3, 13), 2):    # nos da madeira
            if x % 4 == 2:
                t.px(x, y, OAK[1])
    for y0 in (0, 12):                          # cintas de ferro
        for y in range(y0, y0 + 4 if y0 == 12 else 3):
            for x in range(16):
                t.px(x, y, IRON[4] if y == y0 else IRON[2] if y == (y0 + 3 if y0 == 12 else y0 + 2) else IRON[3])
        rivets(t, IRON, [(1, y0 + 1 if y0 == 0 else y0 + 1), (7, y0 + 1), (13, y0 + 1)])
    return t

def era2():
    """Ferro batido escuro: chapa martelada com borda dobrada e rebites grossos nos cantos."""
    t = Tex()
    noise(t, IRON, 21, 2, 4, amount=.6)
    g = random.Random(22)
    for _ in range(7):                          # marcas de martelo
        x, y = g.randrange(3, 12), g.randrange(3, 12)
        t.px(x, y, IRON[5]); t.px(x + 1, y + 1, IRON[1])
    bevel(t, IRON, (0, 0, 15, 15), 6, 0)
    bevel(t, IRON, (1, 1, 14, 14), 5, 1)
    rivets(t, IRON, [(2, 2), (12, 2), (2, 12), (12, 12)])
    return t

def era3():
    """Cobre martelado com rebites de latao; a patina aparece nas juntas."""
    t = Tex()
    noise(t, COPPER7, 31, 2, 4, amount=.55)
    for y in (5, 10):                           # costuras das chapas
        for x in range(1, 15):
            t.px(x, y, COPPER7[5]); t.px(x, y + 1, COPPER7[1])
    g = random.Random(32)
    for _ in range(6):
        x, y = g.randrange(1, 15), g.choice((6, 11, 14))
        t.px(x, y, PATINA[g.randrange(3)])
    bevel(t, COPPER7, (0, 0, 15, 15), 6, 0)
    rivets(t, BRASS7, [(2, 2), (7, 2), (12, 2), (2, 12), (7, 12), (12, 12)])
    return t

def era4():
    """Aco pintado de verde industrial, degradê suave e a tinta gasta nas quinas mostrando o aco."""
    t = Tex()
    g = random.Random(41)
    for y in range(16):
        for x in range(16):
            k = 4 - (y * 2) // 16 + (1 if g.random() < .12 else 0) - (1 if g.random() < .12 else 0)
            t.px(x, y, INDGREEN[max(1, min(6, k))])
    bevel(t, INDGREEN, (0, 0, 15, 15), 6, 0)
    bevel(t, INDGREEN, (1, 1, 14, 14), 5, 2)
    for x, y in ((0, 0), (1, 0), (0, 1), (15, 15), (14, 15), (15, 14), (15, 0), (0, 15), (6, 15), (7, 15)):
        t.px(x, y, STEEL7[5 if x + y < 15 else 2])  # tinta gasta
    for x in range(4, 12):                       # placa de identificacao
        t.px(x, 7, STEEL7[5] if x < 11 else STEEL7[2]); t.px(x, 8, STEEL7[3] if x < 11 else STEEL7[2])
    t.px(4, 8, STEEL7[5])
    return t

PAINTS = {'era1_wood': era1, 'era2_iron': era2, 'era3_copper': era3, 'era4_green': era4}

# as maquinas de cada era: a pintura do corpo (paint_* e a caixa do cambio) passa para a da era
ERA = {
    'era1_wood': 'mill grinder press saw crusher mixer compactor separator shredder clutch manual_gearbox reverser hand_crank',
    'era2_iron': 'drill lathe assembler splitter item_loader dispatcher shaft_coupling heat_treater',
    'era3_copper': 'boiler steam_turbine condenser fluid_pump fluid_valve burner_module supply_post',
    'era4_green': 'electric_motor generator transformer circuit_breaker machine_controller monitor motor_housing industrial_motor_housing cooling_module',
}
PAINT_RE = re.compile(r'^mechanica:block/(paint_[a-z]+|gearbox_blue)$')

def era_of(model):
    name = os.path.basename(model)[:-5]
    for paint, blocks in ERA.items():
        for b in blocks.split():
            if name == b or re.match(re.escape(b) + r'(_(on|off|\d+|open|closed|alarm|active|top|side|lit|running|[a-z]+))*$', name):
                return paint
    return None

def repaint(root=ROOT):
    """Troca a pintura nos modelos das maquinas de cada era. Idempotente."""
    n = 0
    for f in glob.glob(root + '/models/block/*.json') + glob.glob(root + '/models/item/*.json'):
        paint = era_of(f)
        if not paint:
            continue
        m = json.load(open(f))
        tex = m.get('textures', {})
        changed = False
        for k, v in tex.items():
            if isinstance(v, str) and PAINT_RE.match(v):
                tex[k] = 'mechanica:block/' + paint
                changed = True
        if changed:
            json.dump(m, open(f, 'w'), separators=(',', ':'))
            n += 1
    return n

# ------------------------------------------------------------------ acabamento: mais tons nas areas lisas
def _ramps():
    import kit
    out = []
    for v in list(vars(kit).values()) + [OAK, IRON, COPPER7, INDGREEN, STEEL7, BRASS7]:
        if isinstance(v, list) and v and isinstance(v[0], tuple) and len(v[0]) == 3:
            out.append(v)
    return out

def richen(path):
    """
    Uma area lisa de uma cor so vira um pouco mais viva: alguns pontos passam para o meio-tom entre o degrau deles e o vizinho
    da rampa, como o ruido fino das texturas do jogo. So mexe em pixel cercado por pixels iguais (linhas e bordas ficam
    firmes) e decide por um sorteio fixo da posicao, por isso rodar de novo nao muda nada.
    """
    im = Image.open(path).convert('RGBA')
    w, h = im.size
    px = im.load()
    index = {}
    for r in _ramps():
        for i, c in enumerate(r):
            index.setdefault(c, (r, i))
    src = [[px[x, y] for x in range(w)] for y in range(h)]
    known = sum(1 for y in range(h) for x in range(w) if src[y][x][3] > 0 and src[y][x][:3] in index)
    solid = sum(1 for y in range(h) for x in range(w) if src[y][x][3] > 0)
    if solid == 0 or known < .8 * solid:
        return False                             # nao foi desenhada com o kit (ou e de outra pessoa): fica como esta
    seed = hashlib.md5(os.path.basename(path).encode()).digest()
    changed = False
    for y in range(h):
        for x in range(w):
            c = src[y][x]
            if c[3] < 255 or c[:3] not in index:
                continue
            same = all(0 <= x + dx < w and 0 <= y + dy < h and src[y + dy][x + dx] == c for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if not same:
                continue
            k = (x * 73856093 ^ y * 19349663 ^ seed[0] * 83492791 ^ seed[1]) & 0xffff
            if k % 100 >= 34:
                continue
            r, i = index[c[:3]]
            j = i + (1 if (k >> 8) & 1 else -1)
            if not 0 <= j < len(r):
                j = i - (j - i)
            if not 0 <= j < len(r):
                continue
            mid = tuple((a + b) // 2 for a, b in zip(r[i], r[j]))
            if mid in index:                     # nao cria cor de outra rampa por acaso
                continue
            px[x, y] = mid + (255,)
            changed = True
    if changed:
        im.save(path)
    return changed

def finish(root=ROOT):
    for name, fn in PAINTS.items():
        fn().im.save(f'{root}/textures/block/{name}.png')
    n = repaint(root)
    done = sum(richen(f) for f in glob.glob(root + '/textures/block/*.png') + glob.glob(root + '/textures/item/*.png'))
    return n, done

if __name__ == '__main__':
    n, done = finish()
    print(f'{n} modelos repintados, {done} texturas com mais tons')
