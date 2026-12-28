"""Transmissao, direcao e freios."""
from blocks10 import *

# ---------- caixas de marchas (norte = saida) ----------
def shell(t, lo, hi, z0, z1, wall=2):
    """Quatro paredes em volta do eixo, abertas em cima: as engrenagens aparecem."""
    return [box((lo, 2, z0), (hi, 14, z0 + wall), t), box((lo, 2, z1 - wall), (hi, 14, z1), t), box((lo, 2, z0 + wall), (lo + wall, 11, z1 - wall), t), box((hi - wall, 2, z0 + wall), (hi, 11, z1 - wall), t)]
def ends(n, inn, out, a, b):
    part(n + '_in', {'a': shaft_x, 'e': steel, 'g': a, 'h': s_steel}, [box((6, 6, 8.2), (10, 10, 16), '#a', south='#e')] + inn)
    part(n + '_out', {'a': shaft_x, 'e': steel, 'g': b, 'h': s_steel}, [box((6, 6, 0), (10, 10, 7.8), '#a', north='#e')] + out)
def boxed(name, key): PARTS_OF[name] = [key + '_in', key + '_out']

bell = tex('gearbox_blue', (lambda t: t.rect(2, 7, 13, 8, BLUE[1]).rect(2, 9, 13, 9, BLUE[4]))(panel(BLUE, 501)))
model('manual_gearbox', {'a': bell, 's': s_dark, 'k': s_steel, 'r': red, 'b': s_brass}, [box((2, 0, 2), (14, 2, 14), '#s')] + shell('#a', 2, 14, 2, 14) + [box((5, 14, 3), (11, 15, 7), '#s'), box((7.4, 15, 4.4), (8.6, 20, 5.6), '#k', rot=('x', -22.5, (8, 15, 5))), box((6.8, 19.4, 3.8), (9.2, 21.6, 6.2), '#r', rot=('x', -22.5, (8, 15, 5)))] + rim_z(8, 8, 14.4, 4.4, 6, .8, '#b'), bell)
ends('manual', wheel('z', (8, 8, 10.8), 4, 1.6, '#g', teeth=8, tooth=.8), wheel('z', (8, 8, 5.4), 3.2, 1.6, '#g', teeth=8, tooth=.8), s_steel, s_brass); boxed('manual_gearbox', 'manual')

oil = tex('oil_glass', (lambda t: t.rect(4, 3, 11, 12, DARK[0]).rect(5, 4, 10, 11, ORANGE[1]).rect(5, 7, 10, 11, ORANGE[3]).rect(5, 4, 6, 6, ORANGE[4]))(panel(STEEL, 502)))
smooth = tex('gearbox_grey', panel(STEEL, 503, grain=.1))
model('automatic_gearbox', {'a': smooth, 's': s_dark, 'o': oil, 'c': s_slate}, [box((2, 0, 1), (14, 2, 15), '#s'), box((2.6, 2, 1), (13.4, 13, 7), '#a', east='#o', west='#o'), box((4, 13, 2), (12, 14, 6), '#a')] + rim_z(8, 8, 11.4, 5, 7.2, 6.4, '#a') + [box((2.4, 1.6, 13), (3.6, 3, 14.6), '#c'), box((12.4, 1.6, 13), (13.6, 3, 14.6), '#c')], smooth)
ends('automatic', wheel('z', (8, 8, 11.6), 4.8, 4, '#g', teeth=8, tooth=.3, hub='#h', hubr=2.4, depth=5), wheel('z', (8, 8, .9), 3, .8, '#g'), s_copper, s_steel); boxed('automatic_gearbox', 'automatic')

ribs = Tex(fill=GREEN[2]).grain(GREEN, 504, .2)
for y in range(0, 16, 4): ribs.rect(0, y, 15, y, GREEN[4]).rect(0, y + 3, 15, y + 3, GREEN[0])
ribs = tex('gearbox_green', ribs)
model('multi_gearbox', {'a': ribs, 's': s_dark, 'b': s_brass, 'k': s_steel}, [box((1, 0, 0), (15, 2, 16), '#s')] + shell('#a', 1, 15, .6, 15.4, 1.6) + [box((x, 11, 2.2), (x + 1.6, 13, 13.8), '#b') for x in (1, 13.4)] + [box((3 + 2.6 * i, 14, 1), (4 + 2.6 * i, 15.6, 2), '#k') for i in range(4)] + [box((3 + 2.6 * i, 14, 14), (4 + 2.6 * i, 15.6, 15), '#k') for i in range(4)], ribs)
ends('multi', [e for z, r, t in ((9.4, 2.6, '#h'), (11, 3.6, '#g'), (12.7, 4.6, '#h')) for e in wheel('z', (8, 8, z), r, 1.2, t, teeth=8, tooth=.7)], [e for z, r, t in ((6.6, 4.6, '#g'), (5, 3.6, '#h'), (3.3, 2.6, '#g')) for e in wheel('z', (8, 8, z), r, 1.2, t, teeth=8, tooth=.7)], s_brass, s_copper); boxed('multi_gearbox', 'multi')

iron = tex('gearbox_yellow', (lambda t: t.rect(0, 0, 15, 1, DARK[2]).rect(0, 14, 15, 15, DARK[1]))(panel(YELLOW, 505)))
model('industrial_transmission', {'a': iron, 's': s_dark, 'g': girder}, [box((0, 0, 0), (16, 2, 16), '#s')] + shell('#a', 0, 16, 0, 16, 2.4) + [box((x, 2, z), (x + 1.4, 15.6, z + 1.4), '#g') for x in (-.4, 15) for z in (3, 11.6)] + [box((0, 13, 7), (16, 15, 9), '#g')], iron)
ends('industrial', wheel('z', (8, 8, 11.4), 3, 2.4, '#h', teeth=8, tooth=1), wheel('z', (8, 8, 5), 5.6, 3, '#g', teeth=8, tooth=1.2), s_steel, s_dark); boxed('industrial_transmission', 'industrial')

# ---------- relacao fixa ----------
frame_ = lambda t: [box((2, 0, 1), (14, 2, 15), '#s'), box((2, 2, 1), (14, 14, 3), t), box((2, 2, 13), (14, 14, 15), t), box((2, 12, 3), (4, 14, 13), t), box((12, 12, 3), (14, 14, 13), t)]
sign = lambda ramp, seed, rows: (lambda t: t.art(3, 4, rows, {'w': CREAM[4], 'd': DARK[1]}))(panel(ramp, seed))
down = tex('reduction_face', sign(BRASS, 506, ['w....w....', '.w..w.....', '..ww...www', '..ww.....w', '.w..w..www', 'w....w...w', '.......www'])); up_ = tex('multiplier_face', sign(ORANGE, 507, ['w.....www.', '.w......w.', '..w...www.', '..w.....w.', '.w......w.', 'w.....www.', '..........']))
for name, face, body, a, b in (('reduction', down, brass, (2.4, 4.8), ('#h', '#g')), ('multiplier', up_, copper, (4.8, 2.4), ('#g', '#h'))):
    model(name + '_box', {'a': body, 'f': face, 's': s_dark}, frame_('#a') + [box((3.6, 1.99, 3.2), (12.4, 2.4, 12.8), '#f', up='#f')], body)
    ends(name, wheel('z', (8, 8, 9.8), a[0], 2, b[0], teeth=8, tooth=.9), wheel('z', (8, 8, 6.2), a[1], 2, b[1], teeth=8, tooth=.9), s_brass, s_copper if name == 'multiplier' else s_brass); boxed(name + '_box', name)

rubber_ = tex('coupling_rubber', Tex(fill=DARK[1]).grain(DARK, 508, .4)); 
model('shaft_coupling', {'s': s_dark, 'a': orange if 'orange' in globals() else copper}, [box((3, 0, 5), (13, 1.6, 11), '#s'), box((2.4, 1.6, 6.6), (3.6, 11, 9.4), '#a'), box((12.4, 1.6, 6.6), (13.6, 11, 9.4), '#a'), box((2.4, 11, 6.6), (13.6, 12.4, 9.4), '#a')])
part('coupling_disc', {'a': shaft_x, 'e': steel, 'g': s_steel, 'r': rubber_, 'b': s_brass}, [box((6, 6, 0), (10, 10, 16), '#a', north='#e', south='#e')] + wheel('z', (8, 8, 5.4), 3.8, 1.4, '#g') + wheel('z', (8, 8, 10.6), 3.8, 1.4, '#g') + wheel('z', (8, 8, 8), 3.4, 3.8, '#r', teeth=8, tooth=.5) + [box((x, y, 4.2), (x + 1, y + 1, 11.8), '#b') for x, y in ((7.5, 4.6), (7.5, 10.4), (4.6, 7.5), (10.4, 7.5))])
PARTS_OF['shaft_coupling'] = ['coupling_disc']

# ---------- diferenciais: a linha vai de norte a sul, as rodas saem para os lados ----------
part('diff_line', {'a': shaft_x, 'e': steel, 'g': s_brass}, [box((6, 6, 0), (10, 10, 16), '#a', north='#e', south='#e')] + wheel('z', (8, 8, 3.4), 2.8, 1.2, '#g', teeth=8, tooth=.7))
part('diff_axle', {'a': shaft_t, 'e': steel, 'g': s_copper}, [box((0, 6.1, 6.1), (16, 9.9, 9.9), '#a', east='#e', west='#e')] + wheel('x', (12.2, 8, 8), 4.4, 1.2, '#g', teeth=8, tooth=.8))
def pumpkin(name, paint, r, extra, tex_={}):
    model(name, dict({'a': paint, 's': s_dark, 'k': s_steel, 'b': s_brass}, **tex_), rim_z(8, 8, 8, r, r + 1.6, 5.4, '#a') + [box((1, 4.6, 4.6), (2.6, 11.4, 11.4), '#s', skip=()), box((13.4, 4.6, 4.6), (15, 11.4, 11.4), '#s')] + extra, paint)
    PARTS_OF[name] = ['diff_line', 'diff_axle']
pumpkin('open_differential', tex('diff_slate', panel(SLATE, 510)), 5, [box((6.6, 14.2, 7), (9.4, 15.2, 9), '#b')])
pumpkin('lockable_differential', tex('diff_red', panel(RED, 511)), 5, [box((5, 14.2, 6.6), (11, 15.4, 9.4), '#k'), box((7.2, 15.4, 7.2), (8.8, 17.4, 8.8), '#b'), box((11, 14.5, 7.4), (14.6, 15.2, 8.6), '#b')])
pumpkin('industrial_differential', tex('diff_yellow', panel(YELLOW, 512)), 5.6, [box((x, 1, z), (x + 1.2, 15, z + 1.4), '#g') for x in (2.6, 12.2) for z in (3, 11.6)] + [box((2.6, 0, 3), (13.4, 1.2, 13), '#s')], {'g': girder})

# ---------- entre eixos: entradas pelos lados e por cima, saidas ao norte e ao sul ----------
part('split_side', {'a': shaft_t, 'e': steel}, [box((0, 6.1, 6.1), (16, 9.9, 9.9), '#a', east='#e', west='#e')])
part('split_top', {'a': shaft_t, 'e': steel, 'g': s_steel}, [box((6.1, 8, 6.1), (9.9, 16, 9.9), '#a', up='#e')])
part('split_out', {'a': shaft_x, 'e': steel, 'g': s_brass, 'h': s_copper}, [box((6, 6, 0), (10, 10, 16), '#a', north='#e', south='#e')] + wheel('z', (8, 8, 3.2), 4, 1.4, '#g', teeth=8, tooth=.8) + wheel('z', (8, 8, 12.8), 4, 1.4, '#h', teeth=8, tooth=.8))
dials = panel(TEAL, 513); dials.disc(4, 5, 3, CREAM[3]).disc(11, 5, 3, CREAM[3]).rect(4, 3, 4, 5, RED[2]).rect(11, 5, 13, 5, RED[2]).rect(2, 11, 13, 12, TEAL[0]).rect(2, 11, 8, 12, ORANGE[3])
split_box = lambda t: [box((2, 2, 4.6), (14, 5, 11.4), t), box((2, 11, 4.6), (14, 13.6, 11.4), t), box((2, 5, 4.6), (4.6, 11, 11.4), t), box((11.4, 5, 4.6), (14, 11, 11.4), t), box((3, 0, 3), (13, 2, 13), '#s')]
model('torque_distributor', {'a': teal, 'f': tex('distributor_face', dials), 's': s_dark, 'b': s_brass}, split_box('#a') + [box((3, 13.6, 5), (13, 14.4, 11), '#f', up='#f'), box((4.8, 14.4, 4.9), (6, 15.2, 5.7), '#b')], teal); PARTS_OF['torque_distributor'] = ['split_side', 'split_top', 'split_out']
plum = tex('transfer_purple', (lambda t: t.rect(0, 5, 15, 5, PURPLE[0]).rect(0, 10, 15, 10, PURPLE[4]))(panel(PURPLE, 514)))
model('transfer_case', {'a': plum, 's': s_dark, 'k': s_steel, 'r': red}, split_box('#a') + [box((14, 6.4, 5), (15, 9.6, 11), '#s'), box((12, 13.6, 7), (13, 18, 8), '#k', rot=('z', -22.5, (12.5, 13.6, 7.5))), box((11.6, 17, 6.6), (13.4, 18.8, 8.4), '#r', rot=('z', -22.5, (12.5, 13.6, 7.5)))], plum); PARTS_OF['transfer_case'] = ['split_side', 'split_top', 'split_out']

# ---------- direcao ----------
worm = panel(BRASS, 515); [worm.rect(2 + 2 * k, 6, 2 + 2 * k, 10, BRASS[0 if k % 2 else 4]) for k in range(6)]; worm.rect(1, 5, 14, 5, DARK[1]).rect(1, 11, 14, 11, DARK[1])
sector = panel(BRASS, 516); sector.ring(7.5, 7.5, 3, 6, STEEL).disc(7.5, 7.5, 2, DARK[1])
model('steering_box', {'a': tex('steering_worm', worm), 'b': tex('steering_sector', sector), 's': s_dark, 'k': s_steel}, [box((2, 2, 2), (14, 14, 14), '#a', up='#b', down='#b')] + [box(a, b, '#s') for a, b in (((0, 5, 5), (2, 11, 11)), ((14, 5, 5), (16, 11, 11)), ((5, 0, 5), (11, 2, 11)), ((5, 14, 5), (11, 16, 11)), ((5, 5, 0), (11, 11, 2)), ((5, 5, 14), (11, 11, 16)))], brass); PARTS_OF['steering_box'] = []
model('steering_shaft', {'a': tex('steering_shaft', (lambda t: [t.rect(x, 0, x, 15, STEEL[(4, 3, 2, 2, 1, 0)[x % 6]]) for x in range(16)] and t)(Tex())), 'e': steel, 'b': s_brass, 'r': red}, [box((6.4, 0, 6.4), (9.6, 16, 9.6), '#a', up='#e', down='#e'), box((5.4, 0, 5.4), (10.6, 1.4, 10.6), '#b'), box((5.4, 14.6, 5.4), (10.6, 16, 10.6), '#b'), box((5.8, 7, 5.8), (10.2, 9, 10.2), '#r')], steel); PARTS_OF['steering_shaft'] = []
ball = panel(RED, 517, rivets=False, grain=.15); ball.ring(7.5, 7.5, 3, 6, STEEL).disc(7.5, 7.5, 2.4, RED[3])
thin('tie_rod_end', tex('tie_rod', (lambda t: [t.rect(0, y, 15, y, SLATE[(1, 3, 2)[y % 3]]) for y in range(16)] and t)(Tex())), tex('tie_joint', ball), 2, s_brass)

# ---------- freios: na manga, entre ela e a roda (a roda fica ao norte) ----------
disc_t = Tex(fill=STEEL[3]); [disc_t.ring(7.5, 7.5, r, r + .8, [STEEL[4 if int(r) % 2 else 2]] * 5) for r in range(2, 11, 2)]; [disc_t.px(3 + 3 * a, 3 + 3 * b, DARK[1]) for a in range(4) for b in range(4)]
disc_t = tex('brake_disc', disc_t)
part('disc_brake', {'d': disc_t, 'r': red, 's': s_steel}, wheel('z', (8, 7, 11), 4.6, .8, '#d') + [box((5.4, 9.4, 10), (10.6, 12.4, 12), '#r'), box((6.4, 12.4, 10.4), (7.4, 13, 11.6), '#s')])
part('drum_brake', {'a': tex('brake_drum', (lambda t: [t.rect(0, y, 15, y, DARK[(3, 1)[y % 2]]) for y in range(16)] and t)(Tex())), 's': s_steel}, wheel('z', (8, 7, 11.4), 4.6, 2.6, '#a', hub='#s', hubr=1.6, depth=3))
part('hydraulic_brake', {'d': disc_t, 'b': s_slate, 'o': s_copper, 'k': s_dark}, wheel('z', (8, 7, 11), 4.8, 1, '#d') + [box((2.6, 5, 9.8), (5.4, 9, 12.2), '#o'), box((10.6, 5, 9.8), (13.4, 9, 12.2), '#o'), box((3.4, 9, 11), (4.4, 14, 12), '#k'), box((11.6, 9, 11), (12.6, 14, 12), '#k')])
part('industrial_brake', {'d': tex('brake_heavy', panel(YELLOW, 518)), 'g': girder, 's': s_dark}, wheel('z', (8, 7, 11.2), 5.6, 3, '#s', teeth=8, tooth=.6) + [box((5, 1, 9.4), (11, 3.4, 13), '#d'), box((5, 10.6, 9.4), (11, 13, 13), '#d')])
part('mechanical_brake', {'s': s_dark, 'w': cog_iron, 'c': s_brass}, wheel('z', (8, 7, 11.2), 4, 1.6, '#w') + [box((3.6, 4, 10.4), (4.8, 10, 12), '#s'), box((11.2, 4, 10.4), (12.4, 10, 12), '#s'), box((3.6, 10, 10.8), (12.4, 11, 11.6), '#c')])
part('parking_brake', {'o': s_copper, 'r': red, 's': s_steel}, [box((9.4, 1.6, 12.2), (12.6, 4.6, 14), '#r'), box((10.4, 4.6, 12.6), (11.4, 14, 13.4), '#s')])

def disc_item(rim, extra):
    t = Tex(); t.ring(7.5, 7.5, 2.4, 7.4, STEEL).ring(7.5, 7.5, 0, 2.4, SLATE).disc(7.5, 7.5, .9, DARK[1])
    for x, y in ((3, 5), (5, 3), (10, 3), (12, 5), (3, 10), (5, 12), (10, 12), (12, 10)): t.px(x, y, DARK[2])
    extra(t); return t
ITEMS['disc_brake'] = disc_item(STEEL, lambda t: t.rect(9, 1, 14, 6, RED[2]).rect(9, 1, 14, 1, RED[4]).rect(14, 2, 14, 6, RED[0]).rect(10, 3, 12, 4, CREAM[3]))
ITEMS['hydraulic_brake'] = disc_item(STEEL, lambda t: t.rect(0, 5, 3, 10, ORANGE[2]).rect(0, 5, 3, 5, ORANGE[4]).rect(12, 5, 15, 10, ORANGE[2]).rect(12, 5, 15, 5, ORANGE[4]).rect(1, 1, 1, 4, DARK[2]).rect(14, 1, 14, 4, DARK[2]).rect(1, 1, 14, 1, DARK[3]))
t = Tex(); t.ring(7.5, 7.5, 3, 7.6, DARK).ring(7.5, 7.5, 5.4, 6.4, STEEL).disc(7.5, 7.5, 3, STEEL[2]).disc(7.5, 7.5, 1, DARK[0]); [t.px(x, y, STEEL[4]) for x, y in ((7, 5), (10, 7), (8, 10), (5, 8))]; ITEMS['drum_brake'] = t
t = Tex(); t.ring(7.5, 7.5, 3, 6.4, STEEL).disc(7.5, 7.5, 2, DARK[1]).rect(4, 0, 11, 3, YELLOW[2]).rect(4, 0, 11, 0, YELLOW[4]).rect(4, 12, 11, 15, YELLOW[2]).rect(4, 12, 11, 12, YELLOW[4]).rect(4, 3, 11, 3, YELLOW[0]).rect(4, 15, 11, 15, YELLOW[0]); [t.px(x, y, DARK[1]) for x in (5, 10) for y in (1, 13)]; ITEMS['industrial_brake'] = t
t = Tex(); t.ring(7.5, 8.5, 3, 5, SLATE).rect(1, 4, 2, 13, STEEL[1]).rect(1, 4, 1, 13, STEEL[3]).rect(13, 4, 14, 13, STEEL[1]).rect(13, 4, 13, 13, STEEL[3]).rect(1, 2, 14, 3, BRASS[2]).rect(1, 2, 14, 2, BRASS[4]).rect(7, 0, 8, 2, BRASS[1]); ITEMS['mechanical_brake'] = t
t = Tex(); [t.rect(3 + k, 12 - k, 5 + k, 13 - k, STEEL[3 if k % 2 else 2]) for k in range(8)]; t.rect(10, 2, 14, 5, RED[2]).rect(10, 2, 14, 2, RED[4]).rect(14, 3, 14, 5, RED[0]).rect(1, 11, 6, 15, SLATE[2]).rect(1, 11, 6, 11, SLATE[4]).rect(6, 12, 6, 15, SLATE[0]).disc(3.5, 13, 1, BRASS[3]); ITEMS['parking_brake'] = t
