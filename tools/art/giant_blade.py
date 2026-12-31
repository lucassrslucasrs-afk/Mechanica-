"""Pa de rotor gigante: a peca da pa (esticada pelo desenhista ate 12 blocos) e o icone do item.

Escreve so os proprios arquivos. Uso: python3 tools/art/giant_blade.py
A pa e desenhada do cubo (x = 8) ate x = 32, como as outras; o desenhista estica so no comprimento, entao a corda fica como esta:
meio bloco de largura, de pa de helicoptero de carga. A ponta amarela e a raiz escura sao esticadas junto.
"""
import json, os
import build
from build import clean, emit, ROOT
from blocks15 import *
import kit

before_T, before_P = set(T), set(P)
GREY = kit.ramp('24282d 363c43 4a525b 5f6873 7a8590')
b = Tex(fill=GREY[2])
for y in range(16):
    for x in range(16):
        b.px(x, y, GREY[3] if y < 3 else GREY[1] if y > 12 else GREY[2])
blade_t = tex('giant_blade', b)
tip_t = tex('giant_blade_tip', Tex(fill=YELLOW[3]).grain(YELLOW, 2201, .1))
root_t = tex('giant_blade_root', panel(SLATE, 2202, rivets=True))
part('rotor_blade_giant', {'b': blade_t, 't': tip_t, 'r': root_t}, [
    box((11, 4.2, 2.5), (30, 11.8, 3.5), '#b'),          # pa, meio bloco de corda
    box((30, 4.6, 2.55), (32, 11.4, 3.45), '#t'),        # ponta amarela
    box((8, 6, 2), (11, 10, 4), '#r'),                   # punho na raiz
    box((10.6, 5, 2.3), (11.6, 11, 3.7), '#r'),
])

icon = Tex()
for k in range(2, 14):
    for w in (-1, 0, 1):
        x, y = k, 15 - k + w
        if 0 <= y < 16:
            icon.px(x, y, GREY[3] if w < 0 else GREY[2] if w == 0 else GREY[1])
for k in range(13, 15):
    for w in (-1, 0, 1):
        icon.px(k, 15 - k + w, YELLOW[3] if w <= 0 else YELLOW[2])
for k in range(0, 3):
    for w in (-1, 0, 1):
        icon.px(k, 15 - k + w, SLATE[1] if w else SLATE[3])

if __name__ == '__main__':
    for n in sorted(set(T) - before_T):
        T[n].im.save(f'{ROOT}/textures/block/{n}.png')
    for n in sorted(set(P) - before_P):
        clean(P[n][1])
        for q in P[n][1]: [f.pop('cullface', None) for f in q['faces'].values()]
        emit(f'{ROOT}/models/block/part/{n}.json', *P[n])
    icon.im.save(f'{ROOT}/textures/item/rotor_blade_giant.png')
    json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'mechanica:item/rotor_blade_giant'}}, open(f'{ROOT}/models/item/rotor_blade_giant.json', 'w'))
    print('pa gigante pronta')
