"""Fluidos e vapor: canos, valvula, bomba, caldeira, turbina e condensador."""
from blocks3 import *

def rim_z(cx, cy, cz, r0, r1, h, t):
    """Aro no plano xy."""
    w = round(r1 * .4142, 3); out = []
    for i, ang in enumerate((0, 45)):
        k = h / 2 - .01 * i
        for a, b in (((cx - w, cy + r0), (cx + w, cy + r1)), ((cx - w, cy - r1), (cx + w, cy - r0)), ((cx + r0, cy - w), (cx + r1, cy + w)), ((cx - r1, cy - w), (cx - r0, cy + w))):
            out.append(box((round(a[0], 3), round(a[1], 3), cz - k), (round(b[0], 3), round(b[1], 3), cz + k), t, rot=('z', ang, (cx, cy, cz))))
    return out

# ---------- canos: miolo e um braco para o norte ----------
def pipe_set(name, body, ring, core):
    model(name + '_core', {'a': core}, [box((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), '#a')], core)
    model(name + '_arm', {'a': body, 'r': ring}, [box((5.4, 5.4, 1.6), (10.6, 10.6, 4.5), '#a', skip=('north', 'south')), box((4.6, 4.6, 0), (11.4, 11.4, 1.6), '#r')], core)
    PARTS_OF[name + '_core'] = []
flange = tex('pipe_flange', Tex(fill=STEEL[1]).grain(STEEL, 101, .3).frame(4, 4, 11, 11, STEEL[3], STEEL[0]).disc(7.5, 7.5, 2.2, DARK[0]))
body = Tex(fill=STEEL[2]).grain(STEEL, 102, .25)
pipe_set('fluid_pipe', tex('pipe_iron', body), flange, tex('pipe_joint', panel(STEEL, 103, rivets=False, grain=.2)))
wrap = Tex(fill=CREAM[3])
for y in range(16):
    for x in range(16): wrap.px(x, y, CREAM[1] if (x + y) % 6 == 0 else CREAM[4] if (x + y) % 6 == 1 else CREAM[3] if (x + y) % 6 < 4 else CREAM[2])
cu_flange = tex('steam_flange', Tex(fill=COPPER[2]).grain(COPPER, 104, .3).frame(4, 4, 11, 11, COPPER[4], COPPER[1]).disc(7.5, 7.5, 2.2, DARK[0]))
pipe_set('steam_pipe', tex('pipe_lagging', wrap), cu_flange, tex('steam_joint', panel(COPPER, 105, rivets=False, grain=.2)))

# ---------- valvula: fluxo em y, volante para o sul (vira para cima com o cano deitado) ----------
for n, up in (('fluid_valve', 0), ('fluid_valve_open', 1.6)):
    wheel_z = 13 + up
    model(n, {'a': steel, 'f': flange, 'r': red, 's': s_brass}, [box((4, 4, 4), (12, 12, 11), '#a'), box((4.6, 0, 4.6), (11.4, 4, 11.4), '#a', down='#f'), box((4.6, 12, 4.6), (11.4, 16, 11.4), '#a', up='#f'), box((7.2, 7.2, 11), (8.8, 8.8, wheel_z + .8), '#s')]
        + rim_z(8, 8, wheel_z, 3.6, 4.8, .7, '#r') + [box((7.4, 3.8, wheel_z - .4), (8.6, 12.2, wheel_z + .4), '#r'), box((3.8, 7.4, wheel_z - .41), (12.2, 8.6, wheel_z + .41), '#r')], steel)
PARTS_OF['fluid_valve'] = PARTS_OF['fluid_valve_open'] = []

# ---------- bomba: fluxo para o norte, eixo pelos quatro lados ----------
pump_face = panel(GREEN, 106); pump_face.ring(7.5, 7.5, 4.2, 6.2, STEEL).disc(7.5, 7.5, 3.6, DARK[0])
arrow = panel(GREEN, 107); arrow.art(4, 3, ['...ww...', '..wwww..', '.wwwwww.', '...ww...', '...ww...', '...ww...', '...ww...', '...ww...', '...ww...'], {'w': CREAM[4]})
model('fluid_pump', {'a': green, 't': tex('pump_top', arrow), 'f': tex('pump_mouth', pump_face), 'b': brass, 's': s_dark}, [box((2, 2, 3), (14, 14, 13), '#a', up='#t', down='#t'), box((3, 3, 0), (13, 13, 3), '#a', north='#f'), box((3, 3, 13), (13, 13, 16), '#a', south='#f'),
    box((1, 4.6, 4.6), (15, 11.4, 11.4), '#b'), box((4.6, 1, 4.6), (11.4, 15, 11.4), '#b')])
part('pump_axle_x', {'a': shaft_t, 'e': steel}, [box((0, 6, 6), (16, 10, 10), '#a', east='#e', west='#e')])
part('pump_axle_y', {'a': shaft_t, 'e': steel}, [box((6, 0, 6), (10, 16, 10), '#a', up='#e', down='#e')])
PARTS_OF['fluid_pump'] = ['pump_axle_x', 'pump_axle_y']

# ---------- caldeira ----------
bf = panel(RED, 108); bf.rect(3, 7, 12, 14, DARK[1]).frame(2, 6, 13, 15, STEEL[2], STEEL[0]).rect(4, 8, 11, 13, DARK[0]); [bf.rect(x, 8, x, 13, SLATE[2]) for x in (6, 9)]
bf.disc(7.5, 3, 2.4, BRASS[2]).disc(7.5, 3, 1.7, CREAM[4]); bf.px(8, 2, RED[2]).px(7, 3, DARK[1])
def bglow(k):
    t = Tex(); t.im.paste(bf.im); e = embers(k)
    for y in range(8, 14):
        for x in range(4, 12):
            if x not in (6, 9): t.px(x, y, e.im.getpixel((x, y + 2)))
    return t
T['boiler_front'] = bf; T['boiler_front_on'] = frames(bglow, 4); ANIM['boiler_front_on'] = 3
machine('boiler', {'a': red, 'f': K + 'boiler_front', 'd': dark, 'b': s_brass, 'c': copper, 'v': fire_brick, 'w': flange},
    [box((0, 0, 0), (16, 3, 16), '#v'), box((1, 3, 1), (15, 13, 15), '#a', north='#f'), box((.6, 4, 1.1), (15.4, 5, 15.4), '#b', north={'texture': '#a'}), box((.6, 11, 1.1), (15.4, 12, 15.4), '#b', north={'texture': '#a'}),
     box((2.5, 13, 2.5), (13.5, 14.5, 13.5), '#d'), box((4.6, 14.5, 4.6), (11.4, 16, 11.4), '#c'), box((1.2, 13, 11), (3.2, 16, 13), '#b'), box((15, 4.6, 4.6), (16, 11.4, 11.4), '#w'), box((0, 4.6, 4.6), (1, 11.4, 11.4), '#w'), box((4.6, 4.6, 15), (11.4, 11.4, 16), '#w')], [], stub=False, on={'f': K + 'boiler_front_on'})

# ---------- turbina ----------
machine('steam_turbine', {'a': cream, 's': steel, 'k': K + 'turbine_well', 'c': copper, 'd': s_dark, 'b': brass, 'p': slate},
    [box((1, 0, 3), (15, 2, 15), '#p'), box((2, 2, 2), (14, 14, 13), '#a', north='#k'), box((1, 2, 0), (3, 14, 2), '#s'), box((13, 2, 0), (15, 14, 2), '#s'), box((3, 2, 0), (13, 3, 2), '#s'), box((3, 13, 0), (13, 14, 2), '#s'),
     box((1.4, 4, 3), (14.6, 12, 5), '#b'), box((1.4, 4, 9), (14.6, 12, 11), '#b'), box((4.6, 14, 4.6), (11.4, 16, 11.4), '#c'), box((4.6, 0, 4.6), (11.4, .2, 11.4), '#c')], ['turbine_rotor'])

# ---------- condensador ----------
coil = Tex(fill=BLUE[1])
for y in range(16):
    k = y % 4; coil.rect(0, y, 15, y, [COPPER[4], COPPER[2], COPPER[1], BLUE[0]][k])
coil.grain([BLUE[1]] * 5, 109, 0)
model('condenser', {'a': blue, 'c': tex('condenser_coil', coil), 't': cu_flange, 's': slate, 'w': flange}, [box((0, 0, 0), (16, 2, 16), '#s'), box((0, 14, 0), (16, 16, 16), '#a', up={'texture': '#t', 'uv': [0, 0, 16, 16]}), box((2, 2, 2), (14, 14, 14), '#c')]
    + [box((x, 2, z), (x + 2, 14, z + 2), '#a') for x in (0, 14) for z in (0, 14)] + [box((4.6, 4.6, 0), (11.4, 11.4, 2), '#w'), box((4.6, 4.6, 14), (11.4, 11.4, 16), '#w'), box((0, 4.6, 4.6), (2, 11.4, 11.4), '#w'), box((14, 4.6, 4.6), (16, 11.4, 11.4), '#w')], blue)
