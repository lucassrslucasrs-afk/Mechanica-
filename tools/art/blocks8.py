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
