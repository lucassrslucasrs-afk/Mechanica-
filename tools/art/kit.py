"""Pecas para desenhar texturas 16x16 e modelos de bloco. Tudo original; cores escolhidas para combinar com o vanilla."""
import json, os, random
from PIL import Image

def ramp(s): return [tuple(int(h[i:i+2], 16) for i in (0, 2, 4)) for h in s.split()]
# do escuro ao claro; a sombra puxa para o azul e a luz para o amarelo, como nas texturas do jogo
SLATE = ramp('262b33 383f49 4c5560 636e79 7f8b95')
STEEL = ramp('4f5863 737f8a 95a1ab b5c0c8 dde5e9')
BRASS = ramp('63401a 8f6322 bd8c33 dfb34d f8dd84')
COPPER = ramp('672f22 91472d bd673e dc8955 f4b284')
WOOD = ramp('372414 50361f 6b4c2b 876539 a37f4c')
DARK = ramp('0f1115 181b20 23272d 2f343b 3e454d')
BRICK = ramp('46201c 653026 854234 a25a46 bf7b62')
STONE = ramp('45464a 5d5e62 77787a 919190 adaca8')
RED = ramp('4d1218 7a1d20 a82f2a cb4a37 e8735a')
GREEN = ramp('16342a 22503b 32704e 489062 6bb381')
BLUE = ramp('19283f 263f60 365b85 4f7ca8 78a3c9')
TEAL = ramp('123336 1d4e50 2b6d6c 41908a 69b5a9')
PURPLE = ramp('2b2140 41325f 5a477f 7763a0 9c88c1')
ORANGE = ramp('5a2a10 8a4315 bd6420 e08a34 f8b85e')
CREAM = ramp('6f6552 938770 b8ac90 d8cdb0 f1e9d0')
HIDE = ramp('2a1f1a 3a2c24 4b3a2f 5e4a3c 75604e')
YELLOW = ramp('6b5410 9c7c18 cda52a ecca4a fbe88a')
FIRE = ramp('7a1c08 c43c0c f0741a fbb034 fff09a')
GLOW = ramp('0c3318 1a6a30 2fae4c 66e27e c4ffcc')
WATER = ramp('142c5c 1f4a8c 2f6fbe 4f97dc 8cc4f2')

def nine(r):
    """Rampa de 5 virando 9: um meio-tom entre cada degrau. r[k] fica em nine(r)[2k]."""
    out = []
    for i in range(len(r) - 1):
        out += [r[i], tuple((a + b) // 2 for a, b in zip(r[i], r[i + 1]))]
    return out + [r[-1]]

def mottle(seed, w=16, h=16, cell=4):
    """Ruido suave (grade grossa interpolada), de -1 a 1: manchas largas como no ferro e na pedra do jogo."""
    g = random.Random(seed * 7919 + 17)
    gw, gh = w // cell + 2, h // cell + 2
    grid = [[g.uniform(-1, 1) for _ in range(gw)] for _ in range(gh)]
    out = []
    for y in range(h):
        row = []
        for x in range(w):
            fx, fy = x / cell, y / cell
            x0, y0 = int(fx), int(fy); tx, ty = fx - x0, fy - y0
            a = grid[y0][x0] * (1 - tx) + grid[y0][x0 + 1] * tx
            b = grid[y0 + 1][x0] * (1 - tx) + grid[y0 + 1][x0 + 1] * tx
            row.append(a * (1 - ty) + b * ty)
        out.append(row)
    return out

class Tex:
    def __init__(s, w=16, h=16, fill=None):
        s.im = Image.new('RGBA', (w, h), (0, 0, 0, 0) if fill is None else fill + (255,)); s.w, s.h = w, h
    def px(s, x, y, c):
        if 0 <= x < s.w and 0 <= y < s.h: s.im.putpixel((x, y), (c + (255,)) if len(c) == 3 else c)
        return s
    def rect(s, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1): s.px(x, y, c)
        return s
    def frame(s, x0, y0, x1, y1, light, dark):
        for x in range(x0, x1 + 1): s.px(x, y0, light); s.px(x, y1, dark)
        for y in range(y0, y1 + 1): s.px(x0, y, light if y < y1 else dark); s.px(x1, y, dark if y > y0 else light)
        return s
    def grain(s, r, seed, amount=.22, box=None):
        """
        Textura de superficie: manchas largas em meio-tom (o ruido suave) e pontos finos, quase sempre um meio-tom acima ou
        abaixo e so as vezes um degrau inteiro. Da os 9 a 12 tons de uma textura do jogo sem virar chuvisco.
        """
        g = random.Random(seed); x0, y0, x1, y1 = box or (0, 0, s.w - 1, s.h - 1); n = nine(r)
        m = mottle(seed, max(16, s.w), max(16, s.h))
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                k = g.random(); base = 4 + (1 if m[y][x] > .45 else -1 if m[y][x] < -.45 else 0)
                if k < amount / 2: c = n[base - 1] if g.random() < .8 else n[base - 2]
                elif k < amount: c = n[base + 1] if g.random() < .8 else n[min(8, base + 2)]
                else: c = n[base]
                s.px(x, y, c)
        return s
    def rivet(s, r, *pts):
        for x, y in pts: s.px(x, y, r[4]); s.px(x + 1, y + 1, r[0]) if x < 14 and y < 14 else None
        return s
    def art(s, x, y, rows, key):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in key: s.px(x + i, y + j, key[ch])
        return s
    def disc(s, cx, cy, rad, c):
        for y in range(s.h):
            for x in range(s.w):
                if (x - cx) ** 2 + (y - cy) ** 2 <= rad * rad: s.px(x, y, c)
        return s
    def ring(s, cx, cy, r0, r1, r):
        for y in range(s.h):
            for x in range(s.w):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** .5
                if r0 <= d <= r1: s.px(x, y, r[3] if x + y < cx + cy - 2 else r[1] if x + y > cx + cy + 2 else r[2])
        return s

def panel(r, seed, border=True, rivets=True, grain=.2):
    """
    Chapa: luz em cima e a esquerda, sombra embaixo e a direita, com borda de dois fios (o de fora mais forte) em meios-tons;
    rebite com brilho e sombra. A quina que junta luz e sombra fica no meio-tom, como nas texturas do jogo.
    """
    t = Tex(fill=r[2]).grain(r, seed, grain); n = nine(r)
    if border:
        t.frame(0, 0, 15, 15, n[7], n[1]).frame(1, 1, 14, 14, n[5], n[3])
        t.px(15, 0, n[4]).px(0, 15, n[3]).px(14, 1, n[4]).px(1, 14, n[4])
    if rivets:
        for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
            t.px(x, y, n[8]).px(x + 1, y, n[6]).px(x, y + 1, n[6]).px(x + 1, y + 1, n[1])
    return t
def planks(r, seed, across=True, rows=4):
    g = random.Random(seed); t = Tex(fill=r[2]); step = 16 // rows
    for y in range(16):
        for x in range(16):
            a, b = (x, y) if across else (y, x)
            line = b // step; c = 2
            if b % step == step - 1: c = 0
            elif b % step == 0: c = 3
            elif (a * 7 + line * 5 + g.randrange(3)) % 9 == 0: c = 1
            if a == (line * 7 + 3) % 16 and c == 2: c = 0
            t.px(x, y, r[c])
    return t
def bricks(r, seed):
    g = random.Random(seed); t = Tex(fill=r[0])
    for row in range(4):
        off = 0 if row % 2 else 4
        for k in range(-1, 3):
            x0 = k * 8 + off; tone = g.choice([2, 2, 1, 3])
            for y in range(3):
                for x in range(7):
                    c = tone + (1 if y == 0 else -1 if y == 2 else 0); t.px(x0 + x, row * 4 + y, r[max(1, min(4, c))])
    return t
def rod(r, across=False):
    """Metal torneado: brilho no meio, sulco para o giro aparecer."""
    t = Tex(fill=r[2])
    for y in range(16):
        for x in range(16):
            a, b = (y, x) if across else (x, y)
            c = [1, 3, 4, 2][a % 4]
            if b % 8 == 7: c = max(0, c - 2)
            t.px(x, y, r[c])
    return t

ALL = ('north', 'south', 'east', 'west', 'up', 'down')
def box(a, b, tex='#a', rot=None, uv=None, skip=(), shade=True, **faces):
    """Caixa; {@code faces} troca a textura de uma face. Sem uv, o jogo usa a posicao."""
    f = {}
    for n in ALL:
        if n in skip: continue
        v = faces.get(n, tex); d = {'texture': v} if isinstance(v, str) else dict(v)
        if uv and 'uv' not in d: d['uv'] = list(uv)
        i = {'down': 1, 'up': 1, 'north': 2, 'south': 2, 'west': 0, 'east': 0}[n]
        edge = (a if n in ('down', 'north', 'west') else b)[i]
        if not rot and edge == (0 if n in ('down', 'north', 'west') else 16): d['cullface'] = n
        f[n] = d
    if rot and not rot[1]: rot = None
    e = {'from': list(a), 'to': list(b), 'faces': f}
    if rot: e['rotation'] = {'angle': rot[1], 'axis': rot[0], 'origin': list(rot[2])}
    if not shade: e['shade'] = False
    return e
def wheel(axis, c, r, thick, tex, teeth=0, tooth=1.4, hub=None, hubr=0, depth=None):
    """Roda ou engrenagem em volta de um eixo: quatro barras cruzadas dao oito lados."""
    out = []; i = 'xyz'.index(axis); u, v = [k for k in range(3) if k != i]
    def bar(hu, hv, ht, angle, t):
        a = [0, 0, 0]; b = [0, 0, 0]; a[i] = c[i] - ht; b[i] = c[i] + ht
        a[u], b[u], a[v], b[v] = c[u] - hu, c[u] + hu, c[v] - hv, c[v] + hv
        return box([round(q, 3) for q in a], [round(q, 3) for q in b], t, rot=(axis, angle, c) if angle else None)
    w = r * .4142
    for k, ang in enumerate((0, 45)):
        out.append(bar(r, w, thick / 2 - .01 * k, ang, tex)); out.append(bar(w, r, thick / 2 - .02 - .01 * k, ang, tex))
    if teeth:
        for ang in (0, 45): out.append(bar(r + tooth, tooth * .8, thick / 2 - .15, ang, tex)); out.append(bar(tooth * .8, r + tooth, thick / 2 - .16, ang, tex))
        if teeth > 8:
            for ang in (22.5, -22.5): out.append(bar(r + tooth, tooth * .8, thick / 2 - .17, ang, tex)); out.append(bar(tooth * .8, r + tooth, thick / 2 - .18, ang, tex))
    if hub:
        d = (depth or thick + 1) / 2
        out.append(bar(hubr, hubr, d, 0, hub)); out.append(bar(hubr, hubr, d - .05, 45, hub))
    return out
