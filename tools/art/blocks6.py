"""Pecas de veiculo. A frente do veiculo e o norte do modelo, menos no painel e no motor, que olham para quem os coloca."""
from blocks5 import *
from blocks3 import DISPLAY, ITEMS

def edges(t): return [box((a, 0, b), (a + 2, 16, b + 2), t) for a in (0, 14) for b in (0, 14)] + [box((2, a, b), (14, a + 2, b + 2), t) for a in (0, 14) for b in (0, 14)] + [box((a, b, 2), (a + 2, b + 2, 14), t) for a in (0, 14) for b in (0, 14)]
def braces(t):
    out = []
    for i, (z0, z1) in enumerate(((.5, 1.3), (14.7, 15.5))):
        out += [box((7.2, -1.2, z0), (8.8, 17.2, z1), t, uv=(0, 0, 2, 16), rot=('z', 45 if i else -45, (8, 8, 8)))]
        out += [box((z0, -1.2, 7.2), (z1, 17.2, 8.8), t, uv=(0, 0, 2, 16), rot=('x', 45 if i else -45, (8, 8, 8)))]
    return out
model('vehicle_frame', {'a': timber, 's': s_steel}, edges('#a') + braces('#s'), timber); PARTS_OF['vehicle_frame'] = []

canvas = Tex(fill=CREAM[3]).grain(CREAM, 151, .18)
for x in (3, 11): canvas.rect(x, 0, x, 15, CREAM[1])
canvas = tex('wing_canvas', canvas)
flapt = Tex(fill=RED[2]).grain(RED, 152, .2)
for x in (3, 11): flapt.rect(x, 0, x, 15, RED[0])
flapt = tex('flap_canvas', flapt)
W = {'a': canvas, 'e': copper, 't': timber}
def flat(z1): return [box((0, 6.4, 0), (16, 9.6, 2.6), '#e'), box((0, 6.7, 2.6), (16, 9.3, z1), '#a', south='#t')]
def turn(els):
    """Deitada -> em pe: x e y trocam."""
    out = []
    for e in els:
        f, t = e['from'], e['to']; F = e['faces']; m = {'up': 'east', 'down': 'west', 'east': 'up', 'west': 'down', 'north': 'north', 'south': 'south'}
        out.append(box((f[1], f[0], f[2]), (t[1], t[0], t[2]), '#a', **{m[k]: v['texture'] for k, v in F.items()}))
    return out
for n, els in (('wing', flat(16)), ('control_surface', flat(9))):
    model(n, W, els, canvas); model(n + '_upright', W, turn(els), canvas)
PARTS_OF['wing'] = PARTS_OF['wing_upright'] = []
FLAP = [box((.3, 7, 9), (15.7, 9, 15.6), '#a'), box((0, 6.8, 8.6), (16, 9.2, 9.6), '#t')]
part('flap', {'a': flapt, 't': s_brass}, FLAP); part('flap_upright', {'a': flapt, 't': s_brass}, turn(FLAP))
PARTS_OF['control_surface'] = ['flap']; PARTS_OF['control_surface_upright'] = ['flap_upright']

env = Tex(fill=CREAM[3]).grain(CREAM, 153, .12)
for i in range(16): env.px(i, 0, CREAM[1]).px(0, i, CREAM[1]).px(i, 8, CREAM[2]).px(8, i, CREAM[2])
for x, y in ((4, 4), (12, 4), (4, 12), (12, 12)): env.px(x, y, RED[3])
model('envelope', {'a': tex('envelope', env)}, [box((0, 0, 0), (16, 16, 16), '#a')]); PARTS_OF['envelope'] = []

blade = Tex(fill=WOOD[3]).grain(WOOD[1:], 154, .3)
blade.rect(12, 0, 15, 15, YELLOW[2]); blade.rect(0, 0, 1, 15, STEEL[1])
blade = tex('blade', blade); blade_v = Tex(fill=WOOD[3]).grain(WOOD[1:], 155, .3)
blade_v.rect(0, 0, 15, 3, YELLOW[2]); blade_v.rect(0, 14, 15, 15, STEEL[1])
blade_v = tex('blade_upright', blade_v)
def bl(a, b, t, ax, ang, flip):
    uv = {(0, 0): (0, 0, 16, 3), (0, 1): (16, 0, 0, 3), (1, 0): (0, 0, 3, 16), (1, 1): (0, 16, 3, 0)}[(ax == 'y') * 1, flip]
    return box(a, b, t, uv=uv, rot=(ax, ang, (8, 8, (a[2] + b[2]) / 2)))
part('propeller_front', {'a': blade, 'h': brass}, [bl((9.5, 6.5, 2.6), (31.5, 9.5, 3.4), '#a', 'x', 22.5, 0), bl((-15.5, 6.5, 2.6), (6.5, 9.5, 3.4), '#a', 'x', -22.5, 1)] + wheel('z', (8, 8, 3), 2.2, 1.6, '#h') + [box((7, 7, .8), (9, 9, 2.2), '#h')])
part('propeller_back', {'v': blade_v, 'h': s_brass}, [bl((6.5, 9.5, 4.6), (9.5, 31.5, 5.4), '#v', 'y', 22.5, 0), bl((6.5, -15.5, 4.6), (9.5, 6.5, 5.4), '#v', 'y', -22.5, 1)] + wheel('z', (8, 8, 5), 2.2, 1.6, '#h'))
model('propeller', {'a': steel, 'd': s_dark, 'r': red}, [box((5.5, 5.5, 13), (10.5, 10.5, 16), '#d'), box((4.5, 4.5, 7), (11.5, 11.5, 13), '#a'), box((4.2, 6.5, 8), (11.8, 9.5, 9.6), '#r'), box((7, 7, 5.6), (9, 9, 7), '#d')], steel)
PARTS_OF['propeller'] = ['propeller_front', 'propeller_back']; DISPLAY['propeller'] = .34

tire = tex('tire', Tex(fill=DARK[1]).grain(DARK, 156, .3))
part('wheel_tire', {'a': tire, 's': timber, 'h': s_brass, 'r': s_steel}, rim_z(8, 7, 8, 5.4, 7.8, 5, '#a') + rim_z(8, 7, 8, 4.7, 5.6, 5.6, '#r')
    + [box((7.2, 2.2, 7), (8.8, 11.8, 9), '#s'), box((3.2, 6.2, 7.05), (12.8, 7.8, 8.95), '#s'), box((7.2, 2.2, 7.1), (8.8, 11.8, 8.9), '#s', rot=('z', 45, (8, 7, 8))), box((3.2, 6.2, 7.15), (12.8, 7.8, 8.85), '#s', rot=('z', 45, (8, 7, 8)))] + wheel('z', (8, 7, 8), 1.8, 6.4, '#h'))
model('vehicle_wheel', {'d': s_dark, 's': s_steel}, [box((7, 6, 10), (9, 8, 13), '#d'), box((6, 6, 13), (10, 10, 16), '#s'), box((6.4, 8, 12.4), (9.6, 15, 14), '#s'), box((5, 14, 11), (11, 16, 16), '#d')], s_dark)
PARTS_OF['vehicle_wheel'] = ['wheel_tire']

hide = tex('seat_leather', (lambda t: t.rect(0, 5, 15, 5, RED[0]).rect(0, 10, 15, 10, RED[0]).rect(5, 0, 5, 15, RED[0]).rect(10, 0, 10, 15, RED[0]))(Tex(fill=RED[2]).grain(RED, 157, .25)))
model('vehicle_seat', {'a': hide, 't': timber, 'b': s_brass}, [box((1, 0, 1), (15, 2, 15), '#t'), box((3, 2, 3), (13, 4, 13), '#b'), box((1.6, 4, 1), (14.4, 7.6, 13), '#a'), box((1.6, 4, 13), (14.4, 16, 15.6), '#a'), box((1, 14.8, 12.8), (15, 16.2, 15.8), '#t'),
    box((.6, 7.6, 3), (2.4, 9.6, 13), '#t'), box((13.6, 7.6, 3), (15.4, 9.6, 13), '#t')], timber); PARTS_OF['vehicle_seat'] = []

dials = panel(WOOD, 158, rivets=False)
for cx, r in ((3.5, 2.4), (12.5, 2.4)): dials.ring(cx, 5, 0, r, CREAM); dials.ring(cx, 5, r, r + 1, BRASS)
dials.ring(7.9, 3.6, 0, 1.6, GLOW).px(3, 4, RED[2]).px(12, 5, RED[2]).px(13, 4, RED[2]).rect(6, 7, 9, 7, BRASS[3])
dials = tex('cockpit_dials', dials)
model('cockpit', {'a': timber, 'd': dials, 'g': glass, 'b': s_brass, 'k': s_dark, 'c': copper}, [box((1, 0, 8), (15, 9, 15), '#a'), box((0, 0, 14), (16, 10, 16), '#c'), box((1, 6.4, 4.6), (15, 13, 7), '#a', north={'texture': '#d', 'uv': [0, 0, 16, 10]}, rot=('x', 22.5, (8, 9, 7))),
    box((0, 10, 14.4), (16, 16, 15.2), '#g'), box((0, 10, 14), (1, 16, 15.6), '#b'), box((15, 10, 14), (16, 16, 15.6), '#b')] + [box((7.3, 5.3, 3.6), (8.7, 6.7, 9), '#b')], timber); PARTS_OF['cockpit'] = ['steering_wheel']
part('steering_wheel', {'k': s_dark, 'b': s_brass}, rim_z(8, 6, 3.2, 2.6, 3.6, .8, '#k') + [box((7.4, 3, 2.9), (8.6, 9, 3.5), '#k'), box((5, 5.4, 2.9), (11, 6.6, 3.5), '#k'), box((7.2, 7.4, 2.5), (8.8, 9, 3.2), '#b')])

fin = Tex(fill=STEEL[1])
for y in range(16): fin.rect(0, y, 15, y, STEEL[[3, 0][y % 2]])
fin = tex('cylinder_fins', fin)
cyl = lambda a, b: box(a, b, '#f')
model('vehicle_engine', {'f': fin, 'c': orange, 'b': s_brass, 'd': dark, 'k': s_copper, 's': steel}, [box((2, 0, 2), (14, 2, 14), '#d'), box((4, 2, 3), (12, 9, 14), '#c'), cyl((2.4, 7.5, 3.4), (7.4, 14.4, 7.8)), cyl((8.6, 7.5, 3.4), (13.6, 14.4, 7.8)), cyl((2.4, 7.5, 9), (7.4, 14.4, 13.4)), cyl((8.6, 7.5, 9), (13.6, 14.4, 13.4)),
    *[box((x, 14.4, z), (x + 3, 15.8, z + 3), '#b') for x in (3.4, 9.6) for z in (4.1, 9.7)], box((.6, 4, 4), (2.6, 6.4, 15.6), '#k'), box((13.4, 4, 4), (15.4, 6.4, 15.6), '#k'), box((2.4, 4.4, 5), (4, 6, 6.6), '#k'), box((12, 4.4, 5), (13.6, 6, 6.6), '#k'), box((2.4, 4.4, 10.4), (4, 6, 12), '#k'), box((12, 4.4, 10.4), (13.6, 6, 12), '#k')]
    + [box((5, 5, 1.4), (11, 11, 3.2), '#s'), box((5, 5, 13.8), (11, 11, 15), '#s')], dark); PARTS_OF['vehicle_engine'] = ['engine_axle']
part('engine_axle', {'a': shaft_x, 'e': steel, 'b': s_brass}, [box((6, 6, 0), (10, 10, 3), '#a', north='#e', south='#e'), box((6, 6, 13), (10, 10, 16), '#a', north='#e', south='#e')] + wheel('z', (8, 8, 1.1), 2.6, .5, '#b') + wheel('z', (8, 8, 15.3), 2.6, .5, '#b'))

g = Tex()
g.rect(5, 5, 10, 14, GREEN[2]).rect(5, 5, 5, 14, GREEN[1]).rect(7, 5, 7, 14, GREEN[4]).rect(8, 5, 8, 14, GREEN[3]).rect(10, 5, 10, 14, GREEN[0]).rect(6, 4, 9, 4, GREEN[3]).rect(5, 8, 10, 9, CREAM[3]).rect(10, 8, 10, 9, CREAM[1]).rect(5, 14, 10, 14, GREEN[0])
g.rect(7, 2, 8, 3, BRASS[2]).rect(6, 1, 9, 1, BRASS[3]).px(9, 1, BRASS[1]).px(10, 2, BRASS[2])
ITEMS['hydrogen_cylinder'] = g

rodt = Tex(fill=STEEL[1]).grain(STEEL, 161, .15)
for y in range(16): rodt.rect(0, y, 15, y, STEEL[2]) if y % 5 else rodt.rect(0, y, 15, y, STEEL[0])
joint = panel(BRASS, 162, rivets=False, grain=.15); joint.ring(7.5, 7.5, 2.5, 5, BRASS).disc(7.5, 7.5, 2, DARK[1])
thin('steering_rod', tex('steering_rod', rodt), tex('steering_joint', joint), 2, red)
