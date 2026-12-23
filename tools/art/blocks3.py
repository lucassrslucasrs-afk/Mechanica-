"""Transmissoes: engrenagens, polia, correia, junta cardan e inversor. Eixo local: y (rodas) ou z (inversor)."""
from blocks2 import *

ITEMS, DISPLAY = {}, {}   # icones de itens e pose de modelos grandes demais para um quadro

def spoke(r0, r1, w, h, t, ang, quarter):
    """Barra que sai do centro no plano xz."""
    a, b = [(r0, -w), (r1, w)][0], [(r0, -w), (r1, w)][1]
    for _ in range(quarter): a, b = (-a[1], a[0]), (-b[1], b[0])
    lo = (8 + min(a[0], b[0]), 8 - h, 8 + min(a[1], b[1])); hi = (8 + max(a[0], b[0]), 8 + h, 8 + max(a[1], b[1]))
    return box(tuple(round(q, 3) for q in lo), tuple(round(q, 3) for q in hi), t, rot=('y', ang, (8, 8, 8)))
def around(r0, r1, w, h, t, angles): return [spoke(r0, r1, w, h - .01 * i, t, a, q) for i, a in enumerate(angles) for q in range(4)]
def rim(r0, r1, h, t): return around(r0, r1, round(r1 * .4142, 3), h, t, (0, 45))

wood_cog = tex('cog_wood', Tex(fill=WOOD[3]).grain(WOOD[1:], 91, .3)); cog_iron = tex('cog_iron', Tex(fill=STEEL[2]).grain(STEEL, 92, .3))
# pequena: ferro com cubo de latao; dentes chegam a 9 px, um a mais que a borda do bloco, e entram no vao da vizinha
part('cogwheel', {'a': cog_iron, 'd': s_dark, 'h': brass}, wheel('y', (8, 8, 8), 6.2, 3.2, '#a') + around(6, 9, 1.35, 1.5, '#a', (0, 45)) + rim(5.2, 6.5, 2, '#d') + wheel('y', (8, 8, 8), 2.6, 5, '#h'))
# grande: aro de madeira com dentes de ferro, raios e cubo
part('large_cogwheel', {'a': wood_cog, 'd': cog_iron, 'h': brass, 's': timber}, rim(10.2, 13.2, 1.8, '#a') + around(13, 15.6, 1.2, 1.4, '#d', (0, 45, 22.5, -22.5)) + rim(12.2, 13.5, 2.2, '#d')
     + around(2.6, 10.6, 1.3, 1.2, '#s', (0,)) + around(2.6, 10.6, .8, 1, '#d', (45,)) + wheel('y', (8, 8, 8), 3.2, 5, '#h'))
part('pulley_wheel', {'a': timber, 'f': cog_iron, 'h': brass}, wheel('y', (8, 8, 8), 6, 5.2, '#a') + [e for y in (4.9, 11.1) for e in wheel('y', (8, y, 8), 7, 1, '#f')] + wheel('y', (8, 8, 8), 2.6, 8.4, '#h'))
for n in ('cogwheel', 'large_cogwheel', 'pulley'): model(n, {'p': wood_cog if n == 'large_cogwheel' else cog_iron}, [], cog_iron)
PARTS_OF['cogwheel'] = ['shaft', 'cogwheel']; PARTS_OF['large_cogwheel'] = ['shaft', 'large_cogwheel']; PARTS_OF['pulley'] = ['shaft', 'pulley_wheel']
DISPLAY['large_cogwheel'] = .36

b = Tex(fill=HIDE[2])
for y in range(16):
    for x in range(16): b.px(x, y, HIDE[1] if x in (5, 9) else HIDE[3] if x == 7 and y % 8 in (1, 2, 3) else HIDE[1] if y % 8 == 6 else HIDE[2])
tex('drive_belt', b)
c = Tex()
for y in range(16):
    k = y % 4
    for x in range(5, 10):
        if x in (5, 9) and k != 3 or x == 7 or k in (0,): c.px(x, y, STEEL[1] if k == 0 else STEEL[3] if x == 7 else STEEL[2])
tex('drive_chain', c)
i = Tex()
import math as _m
for y in range(16):
    for x in range(16):
        # laco inclinado
        u = (x - 7.5) * .8 + (y - 7.5) * .6; v = -(x - 7.5) * .6 + (y - 7.5) * .8; d = _m.hypot(max(abs(u) - 3, 0), v)
        if 2.2 <= d <= 4.4: i.px(x, y, HIDE[4] if d > 3.8 and v < 0 else HIDE[1] if d < 2.8 else HIDE[3] if (x + y) % 5 == 0 else HIDE[2])
ITEMS['drive_belt'] = i

# junta cardan: garfos de aco presos num fole de couro. Pontas ao norte e a leste, ou ao norte e para cima
boot = Tex(fill=HIDE[1])
for y in range(16): boot.rect(0, y, 15, y, [HIDE[3], HIDE[2], HIDE[0]][y % 3])
boot = tex('leather_boot', boot)
CLAMP = {'a': boot, 'c': s_brass, 'k': tex('leather', Tex(fill=HIDE[2]).grain(HIDE, 93, .35))}
def elbow(second): return [box((4.4, 4.4, 4.4), (11.6, 11.6, 11.6), '#k'), box((3.6, 5.2, 5.2), (12.4, 10.8, 10.8), '#a'), box((5.2, 5.2, 3.6), (10.8, 10.8, 12.4), '#a'), box((5.2, 3.6, 5.2), (10.8, 12.4, 10.8), '#k'), box((4.8, 4.8, 2.4), (11.2, 11.2, 3.6), '#c'), second]
model('cardan_side', CLAMP, elbow(box((12.4, 4.8, 4.8), (13.6, 11.2, 11.2), '#c')), CLAMP['k'])
model('cardan_up', CLAMP, elbow(box((4.8, 12.4, 4.8), (11.2, 13.6, 11.2), '#c')), CLAMP['k'])
part('cardan_north', {'a': shaft_x, 'e': steel, 'd': s_dark}, [box((6, 6, 0), (10, 10, 3), '#a', north='#e'), box((5.4, 5.4, 1), (10.6, 10.6, 2.4), '#d')])
part('cardan_east', {'a': shaft_t, 'e': steel, 'd': s_dark}, [box((13, 6, 6), (16, 10, 10), '#a', east='#e'), box((13.6, 5.4, 5.4), (15, 10.6, 10.6), '#d')])
part('cardan_up', {'a': shaft_t, 'e': steel, 'd': s_dark}, [box((6, 13, 6), (10, 16, 10), '#a', up='#e'), box((5.4, 13.6, 5.4), (10.6, 15, 10.6), '#d')])
PARTS_OF['cardan_side'] = ['cardan_north', 'cardan_east']; PARTS_OF['cardan_up'] = ['cardan_north', 'cardan_up']

# inversor: moldura aberta com tres engrenagens conicas a vista
arrows = panel(TEAL, 94)
arrows.art(3, 3, ['....R.....', 'RRRRRR....', 'RRRRRRR...', 'RRRRRR....', '....R.....', '.....w....', '....wwwwww', '...wwwwwww', '....wwwwww', '.....w....'], {'R': RED[3], 'w': CREAM[4]})
model('reverser', {'a': teal, 't': tex('reverser_top', arrows), 'b': brass}, [box((3, 3, 2), (13, 13, 4), '#a'), box((3, 3, 12), (13, 13, 14), '#a'), box((3, 11.6, 4), (13, 13, 12), '#a', up={'texture': '#t', 'uv': [3, 3, 13, 11]}), box((3, 3, 4), (13, 4.4, 12), '#a', down={'texture': '#t', 'uv': [3, 3, 13, 11]}),
    box((4.6, 4.6, 1), (11.4, 11.4, 2), '#b'), box((4.6, 4.6, 14), (11.4, 11.4, 15), '#b')])
for n, z0, z1, g, s in (('in', 10.4, 16, 10.9, 'south'), ('out', 0, 5.6, 5.1, 'north')):
    part('reverser_' + n, {'a': shaft_x, 'e': steel, 'g': s_brass if n == 'in' else s_copper}, [box((6, 6, z0), (10, 10, z1), '#a', **{s: '#e'})] + wheel('z', (8, 8, g), 2.6, 1.6, '#g', teeth=8, tooth=.7))
part('reverser_idler', {'g': cog_iron}, [e for x in (4.2, 11.8) for e in wheel('x', (x, 8, 8), 2.4, 1.2, '#g', teeth=8, tooth=.7)])
PARTS_OF['reverser'] = ['reverser_in', 'reverser_out', 'reverser_idler']
