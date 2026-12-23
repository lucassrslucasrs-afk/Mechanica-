"""Guindaste e escavadeira. As pecas dos bracos apontam para +Z (sul) e giram em volta do centro do bloco."""
from blocks6 import *

track = Tex(fill=DARK[1]).grain(DARK, 171, .2)
for x in range(0, 16, 3): track.rect(x, 0, x, 15, DARK[3])
track = tex('track', track); track_v = Tex(fill=DARK[1]).grain(DARK, 172, .2)
for y in range(0, 16, 3): track_v.rect(0, y, 15, y, DARK[3])
track_v = tex('track_across', track_v)
digger = tex('digger_yellow', panel(YELLOW, 173)); stripes = hazard
machine('excavator', {'k': track_v, 't': track, 'a': digger, 's': steel, 'd': dark}, [e for x in (0, 11.5) for e in (box((x, 0, 1.5), (x + 4.5, 5.6, 14.5), '#k', east='#t', west='#t'), box((x + .3, .8, .4), (x + 4.2, 4.8, 15.6), '#k', east='#t', west='#t'))]
    + [box((4, 2, 2), (12, 13, 15.6), '#a', south='#s'), box((3, 9, 3), (13, 14.4, 14), '#a')] + wheel('y', (8, 15.2, 8), 6.4, 1.6, '#s'), [])
# cabine: frente ao sul
part('excavator_cab', {'a': digger, 'g': glass, 'd': dark, 'h': stripes, 's': steel, 'c': s_copper}, [box((1, .2, -2), (15, 2.2, 14), '#d'), box((1, 2.2, -4), (15, 9, 3), '#a', north='#h'), box((9.6, 2.2, 3), (15, 14, 12), '#g', down='#d'), box((9.2, 14, 2.6), (15.4, 15, 12.4), '#a'),
    *[box((x, 2.2, z), (x + .9, 14, z + .9), '#a') for x in (9.4, 14.3) for z in (2.8, 11.3)], box((5.4, 2.2, 6), (9, 8, 10), '#s'), box((3, 9, -2), (4.6, 14, -.4), '#c')])
def beam_model(name, paint, dark_side, h, w):
    a, b = 8 - w, 8 + w; c, e = 8 - h, 8 + h
    part(name, {'a': paint, 'd': dark_side}, [box((a, c, 0), (b, e, 16), '#a'), box((a - .4, c - .3, 7), (b + .4, e + .3, 9), '#d')])
beam_model('boom_section', digger, s_dark, 3.2, 2.2)
beam_model('stick_section', digger, s_steel, 2.3, 1.7)
part('arm_joint', {'a': s_dark, 'h': s_brass}, wheel('x', (8, 8, 8), 4, 6, '#a') + wheel('x', (8, 8, 8), 1.6, 7, '#h'))
# cacamba: aberta para baixo e para tras
part('excavator_bucket', {'a': steel, 'd': s_dark, 't': s_steel}, [box((2.6, 3, 11), (13.4, 13, 13), '#a'), box((2.6, 11.4, 4), (13.4, 13.4, 13), '#a'), box((2.6, 3, 4), (4.2, 11.4, 11), '#a'), box((11.8, 3, 4), (13.4, 11.4, 11), '#a'), box((6, 13, 6), (10, 16.6, 10), '#d'),
    *[box((x, 0, 11.4), (x + 1.6, 3, 12.8), '#t') for x in (3, 5.8, 8.6, 11.4)]])

red_p = tex('crane_red', panel(RED, 174)); conc = tex('ballast', panel(STONE, 175, rivets=False, grain=.35))
machine('crane', {'c': conc, 'a': red_p, 's': steel, 'h': stripes, 'd': dark}, [box((0, 0, 0), (16, 5, 16), '#c'), box((.8, 5, .8), (15.2, 7, 15.2), '#h'), box((3, 7, 3), (13, 13, 16), '#a', south='#s'), box((1, 13, 1), (15, 16, 15), '#s'),
    *[box((x, 7, z), (x + 2, 13, z + 2), '#d') for x in (1, 13) for z in (1, 13)]], [])
def lattice(t, d, y0, y1, x0, x1):
    """Trelica de um bloco ao longo de z."""
    out = [box((x, y, 0), (x + 1.4, y + 1.4, 16), t) for x in (x0, x1 - 1.4) for y in (y0, )] + [box((7.2, y1 - 1.4, 0), (8.8, y1, 16), t)]
    out += [box((x0, y0, z), (x1, y0 + 1.2, z + 1.2), t) for z in (0, 8)]
    ln = 11.2
    for x, s in ((x0 + .2, 1), (x1 - 1.2, 1)):
        out += [box((x, 8 - ln / 2, 3.4), (x + 1, 8 + ln / 2, 4.6), d, uv=(0, 0, 2, 16), rot=('x', 45, (8, 8, 4))), box((x, 8 - ln / 2, 11.4), (x + 1, 8 + ln / 2, 12.6), d, uv=(0, 0, 2, 16), rot=('x', -45, (8, 8, 12)))]
    return out
part('jib_section', {'a': red_p, 'd': s_steel}, lattice('#a', '#d', 3.4, 12.6, 3.4, 12.6))
part('crane_head', {'a': red_p, 'g': glass, 's': steel, 'd': dark, 'b': s_brass}, wheel('y', (8, 1, 8), 7, 2, '#s') + [box((2, 2, 2), (14, 4, 14), '#a'), box((12.8, -6, 1), (20, 3, 9), '#g', up='#d', down='#d'), box((12.6, 3, .8), (20.2, 4.2, 9.2), '#a'), box((12.6, -7, .8), (20.2, -6, 9.2), '#a'),
    *[box((x, -6, z), (x + 1, 3, z + 1), '#a') for x in (12.7, 19.1) for z in (.9, 8.1)], box((6.6, 12, 6.6), (9.4, 26, 9.4), '#a'), box((6, 25, 6), (10, 27, 10), '#b')])
part('crane_weight', {'c': conc, 'h': stripes}, [box((1, -4, 1), (15, 7, 10), '#c', north='#h', south='#h')])
part('crane_trolley', {'d': s_dark, 'h': s_brass, 'a': dark}, [box((3, 1.6, 3), (13, 3.8, 13), '#a')] + [e for z in (4.4, 11.6) for x in (2.6, 13.4) for e in wheel('x', (x, 3.4, z), 1.6, 1.2, '#h')])
rope = Tex(fill=STEEL[2])
for y in range(16):
    for x in range(16): rope.px(x, y, STEEL[1 + (x + y) % 3])
rope = tex('steel_rope', rope)
part('crane_rope', {'a': rope}, [box((x, 0, z), (x + .8, 16, z + .8), '#a') for x, z in ((6.4, 7.6), (8.8, 7.6))])
part('crane_hook', {'a': digger, 'd': s_dark, 's': s_steel}, [box((5, 11, 6), (11, 16, 10), '#a')] + wheel('z', (8, 13.5, 8), 1.8, 4.8, '#d') + [box((7.2, 5, 7.2), (8.8, 11, 8.8), '#s'), box((7.2, 2.4, 7.2), (11.4, 4, 8.8), '#s'), box((7.2, 2.4, 7.2), (8.8, 6, 8.8), '#d'), box((10, 4, 7.2), (11.4, 6.6, 8.8), '#s'), box((1.5, 0, 1.5), (14.5, 1, 2.7), '#d'), box((1.5, 0, 13.3), (14.5, 1, 14.5), '#d'),
    *[box((x, .8, z), (x + 1, 3.4, z + 1), '#s') for x in (4, 11) for z in (1.6, 13.4)]])
g = Tex()
for i in range(9): g.rect(3 + i, 12 - i, 4 + i, 12 - i, WOOD[3 if i % 3 else 2])
g.rect(10, 2, 14, 5, RED[3]).rect(10, 5, 14, 5, RED[1]).rect(11, 3, 12, 3, CREAM[4]).rect(2, 13, 3, 13, WOOD[1]).rect(9, 5, 9, 6, BRASS[3])
ITEMS['crane_marker'] = g
