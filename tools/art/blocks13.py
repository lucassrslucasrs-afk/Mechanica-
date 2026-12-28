"""Articulacoes: metade presa no bloco e metade que o jogo gira. A frente e o norte (z = 0)."""
from blocks12 import *

joint_case = tex('joint_case', (lambda t: t.ring(7.5, 7.5, 3, 6, STEEL).disc(7.5, 7.5, 2, DARK[0]))(panel(ORANGE, 701)))
joint_side = tex('joint_side', (lambda t: [t.px(x, y, STEEL[4]) for x in (2, 13) for y in (2, 13)] and t)(panel(SLATE, 702, rivets=False)))
joint_arm = tex('joint_arm', (lambda t: [t.rect(x, 0, x + 1, 15, DARK[1]) for x in (3, 8, 13)] and t.rect(0, 0, 15, 0, YELLOW[4]).rect(0, 15, 15, 15, YELLOW[0]))(panel(YELLOW, 703, rivets=False)))
slew_top = tex('slew_top', (lambda t: t.ring(7.5, 7.5, 5.6, 7.4, SLATE).disc(7.5, 7.5, 2.2, DARK[1]))(panel(STEEL, 704, rivets=False)))
JT = {'c': joint_case, 'd': s_dark, 's': joint_side, 'a': joint_arm, 'b': s_brass, 'p': s_steel, 't': slew_top}

# chassi: garfo com duas chapas deitadas e um pino em pe
model('articulated_joint', JT, [box((2, 1, 12), (14, 15, 16), '#s', south='#c'), box((3, 1.6, 4), (13, 4.6, 12), '#a'), box((3, 11.4, 4), (13, 14.4, 12), '#a'), box((6.4, 0.6, 6.4), (9.6, 15.4, 9.6), '#b')], joint_side)
part('articulated_joint_front', JT, [box((2, 1, 0), (14, 15, 3), '#s', north='#c'), box((4.4, 5.2, 3), (11.6, 10.8, 11.4), '#p'), box((5.6, 5, 5.6), (10.4, 11, 10.4), '#d')])
PARTS_OF['articulated_joint'] = ['articulated_joint_front']

# braco: duas orelhas em pe e um pino deitado
ears = [((2, 2, 12.6), (14, 14, 16), '#s', '#c'), ((1.4, 4, 4.6), (4.2, 12, 12.6), '#a', None), ((11.8, 4, 4.6), (14.6, 12, 12.6), '#a', None), ((0.8, 6.4, 6.4), (15.2, 9.6, 9.6), '#b', None)]
swap = lambda p: (p[1], p[0], p[2])
model('arm_joint', JT, [box(a, b, t, **({'south': s} if s else {})) for a, b, t, s in ears], joint_side)
model('arm_joint_rolled', JT, [box(swap(a), swap(b), t, **({'south': s} if s else {})) for a, b, t, s in ears], joint_side)
part('arm_joint_front', JT, [box((2.6, 2.6, 0), (13.4, 13.4, 3.4), '#s', north='#c'), box((5, 4.6, 3.4), (11, 11.4, 11.6), '#p'), box((4.4, 5.4, 5.4), (11.6, 10.6, 10.6), '#d')])
PARTS_OF['arm_joint'] = PARTS_OF['arm_joint_rolled'] = ['arm_joint_front']

# base giratoria: coroa dentada parada e prato que gira
model('turntable', JT, [box((0.6, 0.6, 12), (15.4, 15.4, 16), '#s', south='#c')] + wheel('z', (8, 8, 9.6), 6.8, 4.8, '#p', teeth=8, tooth=.8), joint_side)
part('turntable_front', JT, wheel('z', (8, 8, 3.6), 7.4, 7, '#t') + [box((3, 6.8, 0), (13, 9.2, 0.6), '#a'), box((6.8, 3, 0), (9.2, 13, 0.6), '#a')])
PARTS_OF['turntable'] = ['turntable_front']
