"""Helice de navio: sete blocos de diametro, quatro pas de bronze torcidas e cubo com ogiva.

Escreve so os proprios arquivos, sem apagar nada. Uso: python3 tools/art/ship_screw.py
A peca que gira e desenhada em tres blocos (de -16 a 32) e o desenhista estica ate os sete do diametro.
A frente e o norte (z = 0): as pas ficam na frente, o encaixe no eixo fica atras, no sul.
"""
import json, os
import build
from build import clean, emit, ROOT
from blocks15 import *

before_T, before_B, before_P = set(T), set(B), set(P)

import kit
BRONZE = kit.ramp('5a3414 8a5422 b57a36 d6a052 eccb86')
b = Tex(fill=BRONZE[2])
for y in range(16):
    for x in range(16):
        k = (x + y) % 16
        b.px(x, y, BRONZE[4] if k in (3,) else BRONZE[3] if k in (2, 4, 5) else BRONZE[2] if k < 12 else BRONZE[1])
b = b.grain(BRONZE, 2101, .03)
bronze = tex('ship_bronze', b)
h = Tex(fill=BRONZE[1]).grain(BRONZE, 2102, .25)
for y in range(16): h.px(0, y, BRONZE[0]).px(15, y, BRONZE[3])
hub = tex('ship_bronze_hub', h)

# uma pa apontando para cima: raiz estreita, meio largo, ponta arredondada
UP = [((5.6, 10.4), (11, 18)), ((3.6, 12.4), (18, 26)), ((4.6, 11.4), (26, 30)), ((6.2, 9.8), (30, 32))]
Z0, Z1 = 5.0, 6.6
def blade(side):
    out = []
    for (x0, x1), (y0, y1) in UP:
        if side == 'up':
            a, c, rot = (x0, y0, Z0), (x1, y1, Z1), ('y', 22.5, (8, 8, 5.8))
        elif side == 'down':
            a, c, rot = (x0, 16 - y1, Z0), (x1, 16 - y0, Z1), ('y', -22.5, (8, 8, 5.8))
        elif side == 'east':
            a, c, rot = (y0, x0, Z0), (y1, x1, Z1), ('x', -22.5, (8, 8, 5.8))
        else:
            a, c, rot = (16 - y1, x0, Z0), (16 - y0, x1, Z1), ('x', 22.5, (8, 8, 5.8))
        out.append(box(a, c, '#a', rot=rot))
    return out

els = []
for s in ('up', 'down', 'east', 'west'):
    els += blade(s)
els += wheel('z', (8, 8, 6.4), 4.2, 5.2, '#h')          # cubo
els += wheel('z', (8, 8, 2.9), 3.0, 2.0, '#h')          # ogiva
els += wheel('z', (8, 8, 1.4), 1.6, 1.2, '#h')
part('ship_screw_blades', {'a': bronze, 'h': hub}, els)
model('ship_screw', {'d': s_dark, 's': s_steel}, [box((5, 5, 12), (11, 11, 16), '#d'), box((6.2, 6.2, 9), (9.8, 9.8, 12), '#s'), box((4.4, 4.4, 15), (11.6, 11.6, 16), '#d')], s_dark)
PARTS_OF['ship_screw'] = ['ship_screw_blades']

FACING6 = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True); json.dump(obj, open(path, 'w'), indent=2); open(path, 'a').write('\n')

if __name__ == '__main__':
    for n in sorted(set(T) - before_T):
        T[n].im.save(f'{ROOT}/textures/block/{n}.png')
    for n in sorted(set(B) - before_B):
        clean(B[n][1]); emit(f'{ROOT}/models/block/{n}.json', *B[n])
    for n in sorted(set(P) - before_P):
        clean(P[n][1])
        for q in P[n][1]: [f.pop('cullface', None) for f in q['faces'].values()]
        emit(f'{ROOT}/models/block/part/{n}.json', *P[n])
    emit(f'{ROOT}/models/item/ship_screw.json', *build.merged('ship_screw'), .3)
    write(f'{ROOT}/blockstates/ship_screw.json', {'variants': {f'facing={f}': dict({'model': 'mechanica:block/ship_screw'}, **r) for f, r in FACING6.items()}})
    print('helice de navio pronta')
