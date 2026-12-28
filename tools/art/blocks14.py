"""Pecas de oleo: vermelho no que leva pressao, preto nas mangueiras. A frente e o norte (z = 0)."""
from blocks13 import *

HYD = RED
hose = Tex(fill=DARK[2]).grain(DARK, 801, .15)
for y in range(0, 16, 2): hose.rect(0, y, 15, y, DARK[1])
for x in (4, 11): hose.rect(x, 0, x, 15, HYD[2])
fitting = panel(BRASS, 802, rivets=False).rect(0, 4, 15, 4, BRASS[0]).rect(0, 11, 15, 11, BRASS[0])
thin('hydraulic_hose', tex('hydraulic_hose', hose), tex('hose_fitting', fitting), 2, s_dark)

ring_ = lambda ramp, seed, hub: (lambda t: t.ring(7.5, 7.5, 3.6, 5.6, STEEL).disc(7.5, 7.5, 2.6, hub))(panel(ramp, seed))
pump_side = tex('hydraulic_pump', (lambda t: [t.rect(x, 3, x + 1, 12, HYD[0]) for x in (4, 7, 10)] and t)(panel(HYD, 803)))
port = tex('hydraulic_port', ring_(SLATE, 804, DARK[0]))
motor_side = tex('hydraulic_motor', (lambda t: [t.rect(3, y, 12, y, TEAL[0]) for y in (4, 7, 10)] and t)(panel(TEAL, 805)))
dial = tex('oil_gauge', (lambda t: t.disc(7.5, 7.5, 6, CREAM[4]).ring(7.5, 7.5, 6, 7.4, STEEL).rect(7, 3, 8, 8, HYD[2]).rect(3, 7, 4, 8, DARK[1]).rect(11, 7, 12, 8, DARK[1]))(Tex(fill=SLATE[2])))
glass = Tex(fill=SLATE[1]); glass.rect(2, 1, 13, 14, DARK[1]).rect(3, 5, 12, 13, ORANGE[2]).rect(3, 5, 12, 5, ORANGE[4]).rect(3, 2, 4, 12, ORANGE[3]); glass = tex('oil_sight', glass)
tank = tex('hydraulic_reservoir', (lambda t: t.rect(0, 5, 15, 5, SLATE[0]).rect(0, 10, 15, 10, SLATE[0]))(panel(HYD, 806)))
block_t = tex('valve_block', panel(SLATE, 807))
filt = Tex(fill=CREAM[3])
for x in range(0, 16, 2): filt.rect(x, 0, x, 15, CREAM[1])
filt = tex('oil_filter', filt)
HT = {'p': pump_side, 'o': port, 'm': motor_side, 'g': dial, 'v': glass, 'r': tank, 'k': block_t, 'f': filt, 'd': s_dark, 's': s_steel, 'b': s_brass, 'e': tex('hose_fitting', fitting), 'y': yellow, 'u': red}
nut = lambda *sides: [box(*{'n': ((5, 5, 0), (11, 11, 2)), 's': ((5, 5, 14), (11, 11, 16)), 'w': ((0, 5, 5), (2, 11, 11)), 'l': ((14, 5, 5), (16, 11, 11)), 'u': ((5, 14, 5), (11, 16, 11)), 'd': ((5, 0, 5), (11, 2, 11))}[s], '#e') for s in sides]

part('hydraulic_axle', HT, wheel('z', (8, 8, 1.6), 1.8, 3.2, '#s') + [box((7, 5.6, 0.2), (9, 10.4, 0.8), '#b')])
model('hydraulic_pump', HT, [box((3, 3, 3), (13, 13, 14), '#p', south='#o'), box((2, 2, 2), (14, 14, 4), '#d', north='#o'), box((2, 2, 9), (14, 14, 11), '#d')] + nut('w', 'l', 'u', 'd', 's'), pump_side)
PARTS_OF['hydraulic_pump'] = ['hydraulic_axle']
model('hydraulic_motor', HT, wheel('z', (8, 8, 8), 6, 9, '#m') + [box((3, 3, 2), (13, 13, 4), '#d', north='#o'), box((4, 4, 12), (12, 12, 14), '#d', south='#o')] + nut('w', 'l', 'u', 'd', 's'), motor_side)
PARTS_OF['hydraulic_motor'] = ['hydraulic_axle']
model('hydraulic_reservoir', HT, [box((1, 0, 1), (15, 13, 15), '#r', up='#k'), box((4, 1.4, 0.4), (12, 11.6, 1), '#v'), box((10, 13, 10), (13, 15, 13), '#b'), box((3, 13, 4), (8, 14, 12), '#d')] + nut('w', 'l', 's'), tank); PARTS_OF['hydraulic_reservoir'] = []
model('hydraulic_filter', HT, [box((3, 11, 3), (13, 15, 13), '#k')] + wheel('y', (8, 6, 8), 4.4, 9, '#f') + [box((4.4, 1, 4.4), (11.6, 2.4, 11.6), '#u')] + [box(a, b, '#e') for a, b in (((0, 11, 5), (3, 15, 11)), ((13, 11, 5), (16, 15, 11)), ((5, 11, 0), (11, 15, 3)), ((5, 11, 13), (11, 15, 16)))], filt); PARTS_OF['hydraulic_filter'] = []
for n in range(1, 5):  # a alavanca sobe conforme abre
    model(f'hydraulic_valve_{n - 1}', HT, [box((3, 3, 4), (13, 13, 13), '#k'), box((5.4, 5.4, 2.4), (10.6, 10.6, 4), '#g'), box((13, 6.4, 6.4), (14.4, 9.6, 9.6), '#d'), box((13.6, 7.2, 7.2), (15, 8.8, 8.8), '#b')] + [box((14.2, 2 + 3 * (n - 1), 7), (15.2, 5 + 3 * (n - 1), 9), '#u')] + nut('w', 'u', 'd', 's'), block_t); PARTS_OF[f'hydraulic_valve_{n - 1}'] = []
model('hydraulic_distributor', HT, [box((1.4, 3, 3), (14.6, 11, 13), '#k')] + [box((x, 11, 6), (x + 1.4, 15.4, 7.4), '#s') for x in (3, 6, 9, 12)] + [box((x - .4, 14.6, 5.6), (x + 1.8, 16, 7.8), '#u') for x in (3, 6, 9, 12)] + [box((x - .2, 5.4, 2), (x + 1.6, 7.6, 3), '#b') for x in (3, 6, 9, 12)] + [box((5, 0, 5), (11, 3, 11), '#e'), box((0, 4, 5), (1.4, 10, 11), '#e'), box((14.6, 4, 5), (16, 10, 11), '#e'), box((5, 4, 13), (11, 10, 16), '#e')], block_t); PARTS_OF['hydraulic_distributor'] = []
model('hydraulic_steering', HT, [box((2, 4, 4), (14, 12, 12), '#p', north='#o', south='#o')] + [box((0, 6.4, 6.4), (2, 9.6, 9.6), '#s'), box((14, 6.4, 6.4), (16, 9.6, 9.6), '#s'), box((4, 12, 5), (6, 14, 11), '#b'), box((10, 12, 5), (12, 14, 11), '#b'), box((6.4, 6.4, 0), (9.6, 9.6, 4), '#s'), box((6.4, 6.4, 12), (9.6, 9.6, 16), '#s'), box((6.4, 0, 6.4), (9.6, 4, 9.6), '#s'), box((6.4, 12, 6.4), (9.6, 16, 9.6), '#s')], pump_side); PARTS_OF['hydraulic_steering'] = []

# cilindro: camisa presa no bloco, cabeca que sai pela frente e um pedaco de haste por metro
chrome = Tex(fill=STEEL[3]); chrome.rect(0, 0, 3, 15, STEEL[2]).rect(5, 0, 7, 15, STEEL[4]).rect(12, 0, 15, 15, STEEL[1]); HT['c'] = chrome = tex('cylinder_rod', chrome)
model('hydraulic_cylinder', HT, wheel('z', (8, 8, 9.2), 5.6, 12, '#p') + [box((1.4, 1.4, 13.4), (14.6, 14.6, 16), '#k', south='#o'), box((2, 2, 2.6), (14, 14, 4.6), '#d'), box((6, 13, 10), (10, 15.4, 13), '#e')], pump_side)
part('hydraulic_cylinder_front', HT, [box((2.4, 2.4, 0), (13.6, 13.6, 2.4), '#k', north='#o'), box((5.4, 5.4, 2.4), (10.6, 10.6, 2.55), '#b')])
part('hydraulic_cylinder_rod', HT, [box((5.8, 5.8, 2.4), (10.2, 10.2, 18.4), '#c')])
PARTS_OF['hydraulic_cylinder'] = ['hydraulic_cylinder_front']

# suspensao
part('hydraulic_strut', HT, [box((6, 11, 11), (10, 14, 15), '#u'), box((6.8, 9, 11.8), (9.2, 11, 14.2), '#s'), box((5.4, 12, 10.6), (10.6, 12.8, 15.4), '#d')])
arm('hydraulic', wish(4.2, '#b') + [box((4.6, 8.4, 10), (11.4, 9.2, 16), '#s')], {'b': red})
model('hydraulic_suspension', {'d': s_dark, 's': s_steel, 'b': red, 'e': HT['e']}, [box((5, 14, 10.4), (11, 16, 16), '#d')] + posts('#b') + [box((4, 13.8, 14.9), (12, 14.9, 15.9), '#b'), box((3, 14, 9.4), (13, 15.4, 16), '#s'), box((11, 12, 11), (13, 14, 14), '#e')], red)
PARTS_OF['hydraulic_suspension'] = ['wheel_tire', 'arm_hydraulic', 'hydraulic_strut']

# cacamba: aberta para o norte, com dentes na borda de baixo
steel_y = tex('bucket_side', (lambda t: t.rect(0, 13, 15, 15, SLATE[1]))(panel(YELLOW, 808)))
earth = Tex(fill=(134, 96, 67)).grain([(110, 78, 54), (121, 85, 58), (134, 96, 67), (150, 108, 76), (165, 120, 86)], 809, .5); earth = tex('bucket_load', earth)
BK = {'y': steel_y, 'd': s_dark, 's': s_steel, 't': earth}
shell = [box((0, 0, 1), (1.4, 15, 15), '#y'), box((14.6, 0, 1), (16, 15, 15), '#y'), box((1.4, 0, 1), (14.6, 1.6, 14), '#y'), box((1.4, 0, 13.6), (14.6, 15, 15.2), '#y'), box((3, 4, 15.2), (13, 12, 16), '#d')] + [box((x, 0.2, -1.4), (x + 2.2, 1.4, 1), '#s') for x in (0.4, 4.6, 9.2, 13.4)]
model('digging_bucket', BK, shell, steel_y)
model('digging_bucket_full', BK, shell + [box((1.4, 1.6, 2), (14.6, 10, 13.6), '#t'), box((3, 10, 4), (13, 13, 13.6), '#t')], steel_y)
PARTS_OF['digging_bucket'] = PARTS_OF['digging_bucket_full'] = []

t = Tex(); t.rect(3, 4, 12, 15, HYD[2]).rect(3, 4, 3, 15, HYD[3]).rect(12, 4, 12, 15, HYD[0]).rect(3, 15, 12, 15, HYD[0]).rect(3, 4, 12, 4, HYD[4]).rect(5, 7, 10, 12, CREAM[3]).rect(7, 8, 8, 9, ORANGE[2]).rect(6, 10, 9, 11, ORANGE[2]).rect(9, 1, 11, 3, BRASS[3]).rect(9, 1, 11, 1, BRASS[4]).rect(4, 2, 7, 2, SLATE[2]).rect(4, 3, 4, 3, SLATE[1]).rect(7, 3, 7, 3, SLATE[1]); ITEMS['hydraulic_oil'] = t
