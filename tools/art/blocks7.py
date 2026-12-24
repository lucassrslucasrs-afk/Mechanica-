"""Nucleo de fisica e cola forte."""
import math
from blocks6 import *

# coracao: apagado, uma pedra roxa quase parada; solto, aneis de luz que saem do centro
def heart(k, lit):
    t = Tex(fill=PURPLE[2])
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)); v = math.cos((d - k) * math.pi / 4)
            r = (PURPLE[3], PURPLE[4], CREAM[4]) if lit else (PURPLE[1], PURPLE[2], PURPLE[3])
            t.px(x, y, r[2] if v > .8 or lit and d < 2 else r[1] if v > .1 else r[0])
    return t
core_off = tex('physics_heart', heart(0, False)); core_on = tex('physics_heart_on', frames(lambda k: heart(k, True), 8)); ANIM['physics_heart_on'] = 2
# armacao com cantos de latao e um aro em volta do coracao, como um giroscopio
CORE = edges('#a') + [box((x, y, z), (x + 3.4, y + 3.4, z + 3.4), '#s') for x in (-.2, 12.8) for y in (-.2, 12.8) for z in (-.2, 12.8)] + [box((3.5, 3.5, 3.5), (12.5, 12.5, 12.5), '#h', uv=(0, 0, 16, 16), shade=False)]
CORE += [box((2, 7.2, 2.4), (14, 8.8, 3.4), '#b'), box((2, 7.2, 12.6), (14, 8.8, 13.6), '#b'), box((2.4, 7.2, 3.4), (3.4, 8.8, 12.6), '#b'), box((12.6, 7.2, 3.4), (13.6, 8.8, 12.6), '#b')]
CORE += [box((7, 7, 0), (9, 9, 2.4), '#s'), box((7, 7, 13.6), (9, 9, 16), '#s'), box((0, 7, 7), (2.4, 9, 9), '#s'), box((13.6, 7, 7), (16, 9, 9), '#s')]
machine('physics_core', {'a': slate, 'h': core_off, 's': s_brass, 'b': s_steel}, CORE, [], stub=False, on={'h': core_on})

g = Tex()
# pote de ferro com cola verde escorrendo e um pincel
g.rect(3, 6, 11, 13, STEEL[2]).rect(3, 6, 4, 13, STEEL[3]).rect(10, 6, 11, 13, STEEL[1]).rect(3, 13, 11, 13, STEEL[0]).rect(2, 5, 12, 6, STEEL[3]).rect(2, 6, 12, 6, STEEL[1])
g.rect(3, 4, 11, 5, GREEN[3]).rect(4, 4, 7, 4, GREEN[4]).rect(5, 6, 6, 9, GREEN[3]).rect(5, 6, 5, 8, GREEN[4]).rect(8, 6, 8, 7, GREEN[3]).rect(4, 11, 10, 11, STEEL[1])
for i in range(5): g.px(9 + i, 4 - i + 0, WOOD[4]).px(10 + i, 4 - i, WOOD[2])
ITEMS['strong_glue'] = g

# ---------- mancal giratorio: caixa da rosca sem-fim atras, pista de esferas no meio e um prato de madeira que gira na frente ----------
plate = planks(WOOD, 161); plate.frame(1, 1, 14, 14, WOOD[1], WOOD[1]).rect(7, 1, 8, 6, RED[2]).rect(7, 1, 7, 6, RED[3])   # a faixa mostra o giro
for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)): plate.rect(x - 1, y - 1, x, y, STEEL[1]).px(x - 1, y - 1, STEEL[4])
plate = tex('swivel_plate', plate)
race = Tex(fill=DARK[1])
for x in range(1, 16, 4): race.rect(x, 0, x + 1, 15, BRASS[3]).rect(x + 1, 0, x + 1, 15, BRASS[1])   # esferas vistas de lado
race = tex('ball_race', race)
worm = Tex(fill=COPPER[2])
for y in range(16):
    for x in range(16): worm.px(x, y, COPPER[[4, 3, 1, 0][(x + y // 4) % 4]])
worm = tex('worm_thread', worm)
machine('swivel_bearing', {'a': slate, 'r': race, 'w': worm, 'd': s_dark, 's': s_steel, 'b': s_brass},
    [box((0, 0, 11), (16, 16, 14), '#a'), box((1.6, 1.6, 6), (14.4, 14.4, 11), '#a')] + [box((x, y, 5.4), (x + 3, y + 3, 11), '#b') for x in (.8, 12.2) for y in (.8, 12.2)]
    + [box((4.2, 14.4, 7), (11.8, 15.8, 9.8), '#w'), box((3.4, 14.4, 6.6), (4.2, 16, 10.2), '#d'), box((11.8, 14.4, 6.6), (12.6, 16, 10.2), '#d')] + wheel('z', (8, 8, 4.6), 6.2, 2.8, '#r'), ['swivel_plate'])
part('swivel_plate', {'a': plate, 's': s_steel, 'h': s_brass}, [box((1.2, 1.2, .1), (14.8, 14.8, 2.6), '#s', north='#a')] + wheel('z', (8, 8, 1.4), 2.4, 2.8, '#h'))
