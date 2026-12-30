"""Pecas de veiculo. A frente do veiculo e o norte do modelo, menos no painel e no motor, que olham para quem os coloca."""
import json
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
def tilted(els, angle):
    """Inclinada em torno do bordo de ataque (diedro, cauda em V); o lado e de quem olha para a frente da asa."""
    out = []
    for e in els:
        e = dict(e); e['rotation'] = {'origin': [8, 8, 8], 'axis': 'z', 'angle': angle}
        e['faces'] = {k: {kk: vv for kk, vv in v.items() if kk != 'cullface'} for k, v in e['faces'].items()}
        out.append(e)
    return out
for n, els in (('wing', flat(16)), ('control_surface', flat(9))):
    for side, a in (('left_22', -22.5), ('left_45', -45), ('right_22', 22.5), ('right_45', 45)):
        model(f'{n}_{side}', W, tilted(els, a), canvas)
PARTS_OF['wing'] = PARTS_OF['wing_upright'] = []
for side in ('left_22', 'left_45', 'right_22', 'right_45'):
    PARTS_OF[f'wing_{side}'] = []; PARTS_OF[f'control_surface_{side}'] = ['flap']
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
model('vehicle_wheel', {'d': s_dark, 's': s_steel}, [box((6, 6, 13), (10, 10, 16), '#s'), box((5, 14, 11), (11, 16, 16), '#d')], s_dark)
PARTS_OF['vehicle_wheel'] = ['wheel_tire', 'wheel_knuckle', 'wheel_spring_normal']
part('wheel_knuckle', {'d': s_dark, 's': s_steel}, [box((7, 6, 10), (9, 8, 13), '#d'), box((5.4, 5, 11.4), (10.6, 9, 13), '#s')])
def split_rim(cx, cy, cz, r0, r1, h, t):
    """Aro grande: cada um dos oito lados em duas partes, para a textura caber."""
    w = round(r1 * .4142, 3); out = []
    for i, ang in enumerate((0, 45)):
        k = h / 2 - .01 * i
        for s0, s1 in ((-w, 0), (0, w)):
            for a, b in (((cx + s0, cy + r0), (cx + s1, cy + r1)), ((cx + s0, cy - r1), (cx + s1, cy - r0)), ((cx + r0, cy + s0), (cx + r1, cy + s1)), ((cx - r1, cy + s0), (cx - r0, cy + s1))):
                du, dv = min(16, b[0] - a[0]), min(16, b[1] - a[1]); hh = min(16, h)
                f = {'north': (du, dv), 'south': (du, dv), 'up': (du, hh), 'down': (du, hh), 'east': (hh, dv), 'west': (hh, dv)}
                out.append(box((round(a[0], 3), round(a[1], 3), cz - k), (round(b[0], 3), round(b[1], 3), cz + k), t, rot=('z', ang, (cx, cy, cz)),
                    **{n: {'texture': t, 'uv': [0, 0, round(u, 2), round(v, 2)]} for n, (u, v) in f.items()}))
    return out
def lugs(cx, cy, cz, r, h, size, t):
    """Gomos do pneu, um em cada quina e no meio de cada lado."""
    out = []
    for ang in (0, 22.5, 45, -22.5):
        for a, b in (((cx - size, cy + r - .6), (cx + size, cy + r + .7)), ((cx - size, cy - r - .7), (cx + size, cy - r + .6)), ((cx + r - .6, cy - size), (cx + r + .7, cy + size)), ((cx - r - .7, cy - size), (cx - r + .6, cy + size))):
            out.append(box((round(a[0], 3), round(a[1], 3), cz - h / 2 - .3), (round(b[0], 3), round(b[1], 3), cz + h / 2 + .3), t, rot=('z', ang, (cx, cy, cz)), uv=(0, 0, 4, 4)))
    return out
tread = Tex(fill=DARK[1]).grain(DARK, 163, .3)
for y in (3, 7, 11, 15): tread.rect(0, y, 15, y, DARK[0])
tread = tex('tire_tread', tread)
disc = panel(RED, 164, rivets=False); disc.rivet(BRASS, (3, 3), (12, 3), (3, 12), (12, 12)); disc = tex('wheel_disc', disc)
hazard = panel(YELLOW, 165, rivets=False); hazard.rivet(DARK, (3, 3), (12, 3), (3, 12), (12, 12)); hazard = tex('wheel_disc_large', hazard)
# trator: aro vermelho e gomos; o pneu cresce para fora, longe da suspensao
part('wheel_tire_medium', {'a': tread, 'd': disc, 'h': s_brass, 'r': s_steel}, split_rim(8, 7, 6.5, 10.4, 15.2, 7, '#a') + lugs(8, 7, 6.5, 15.2, 7, 1.1, '#a') + split_rim(8, 7, 6.5, 9.2, 10.6, 5.6, '#r')
    + [box((x0, y0, 5.4), (x1, y1, 7.6), '#d', rot=('z', q, (8, 7, 6.5)) if q else None, uv=(0, 0, 16, 5)) for q in (0, 45) for x0, y0, x1, y1 in ((-1.4, 5.2, 8, 8.8), (8, 5.2, 17.4, 8.8), (6.2, -2.4, 9.8, 7), (6.2, 7, 9.8, 16.4))] + wheel('z', (8, 7, 7), 3, 6.4, '#h'))
# mina: aro amarelo cheio, pneu largo de gomos grossos
part('wheel_tire_large', {'a': tread, 'd': hazard, 'h': s_steel, 'r': s_dark}, split_rim(8, 7, 5.5, 14.4, 22.2, 9, '#a') + lugs(8, 7, 5.5, 22.2, 9, 1.8, '#a') + split_rim(8, 7, 5.5, 7.4, 14.6, 5, '#d') + split_rim(8, 7, 5.5, 13.4, 14.7, 7, '#r')
    + wheel('z', (8, 7, 5.8), 7.6, 6.2, '#r') + wheel('z', (8, 7, 6), 4, 8.4, '#h') + wheel('z', (8, 7, 6), 1.8, 9.6, '#d'))
for n, c in (('normal', BRASS), ('soft', GREEN), ('firm', RED)):
    coil = Tex(fill=DARK[0])
    for y in range(16):
        for x in range(16):
            if (y + x // 6) % 3: coil.px(x, y, c[3 if (y + x // 6) % 3 == 1 else 1])
    part('wheel_spring_' + n, {'a': tex('spring_' + n, coil)}, [box((6.4, 9, 11.2), (9.6, 14, 14.4), '#a')])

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

# lataria: cinza claro, que o jogo pinta com a cor do corante
GREY = [(178,) * 3, (206,) * 3, (232,) * 3, (244,) * 3, (255,) * 3]
paint = Tex(fill=GREY[2]).grain(GREY, 271, .12); paint.frame(0, 0, 15, 15, GREY[4], GREY[0]).rect(1, 11, 14, 11, GREY[1]).rect(1, 12, 14, 12, GREY[4]); paint = tex('car_paint', paint)
def dyed(t='#a'): return {'texture': t, 'tintindex': 0}
def dye(els):
    for e in els:
        for f in e['faces'].values():
            if f['texture'] == '#a': f['tintindex'] = 0
    return els
model('car_body', {'a': paint}, dye([box((0, 0, 0), (16, 16, 16), '#a')]), paint)
# trem de pouso: caixa aberta embaixo, onde a roda cabe recolhida, e a perna que estica dela
part('gear_strut', {'s': steel, 'd': s_dark, 'b': s_brass}, [box((6.8, -7, 11.6), (9.2, 8, 13.4), '#s'), box((6.2, 5, 11.2), (9.8, 14, 13.8), '#d'), box((5.8, 4.2, 11), (10.2, 5.4, 14), '#b')])
bay = tex('landing_gear', panel(SLATE, 341)); hatch_w = tex('landing_gear_side', (lambda t: t.rect(2, 11, 13, 11, SLATE[0]).rect(2, 12, 13, 13, YELLOW[2]))(panel(SLATE, 342)))
model('landing_gear', {'a': hatch_w, 't': bay, 'd': s_dark}, [box((0, 15, 0), (16, 16, 16), '#t'), box((0, 1, 0), (16, 15, 1.6), '#a'), box((0, 1, 14.4), (16, 15, 16), '#a'), box((5, 14, 11), (11, 15, 14.4), '#d')], bay)
PARTS_OF['landing_gear'] = [('wheel_tire', (0, -15, 0)), ('wheel_knuckle', (0, -15, 0)), 'gear_strut']; DISPLAY['landing_gear'] = .42
sheet = lambda y0, y1, t, x0=0, x1=16: box((x0, y0, -3.3), (x1, y1, 19.3), t, rot=('x', -45, (8, 8, 8)), uv=(x0, 0, x1, 16))
fill = [box((.05, 2 * k, 2 * k + 2), (15.95, 2 * k + 2, 16), '#a', skip=('up', 'north') + (() if k == 0 else ('down',))) for k in range(7)]
model('car_slope', {'a': paint}, dye([sheet(6.9, 7.9, '#a')] + fill), paint)
pane = Tex(); pane.rect(0, 0, 15, 15, (190, 220, 232, 70)); [pane.px(3 + k, 9 - k, (240, 250, 255, 170)).px(4 + k, 9 - k, (240, 250, 255, 130)) for k in range(6)]; pane = tex('windshield_glass', pane)
model('windshield', {'a': paint, 'g': pane, 'k': s_dark}, dye([sheet(7.1, 7.7, '#g', 1.4, 14.6), sheet(6.8, 7.95, '#a', 0, 1.4), sheet(6.8, 7.95, '#a', 14.6, 16), box((0, 0, 0), (16, 1, 1.6), '#k'), box((0, 15, 14.4), (16, 16, 16), '#a')]), paint)
for on in (0, 1):
    lens = Tex(fill=(CREAM if on else SLATE)[3 if on else 2]); lens.ring(7.5, 7.5, 5.4, 7.2, STEEL).disc(7.5, 7.5, 5.4, YELLOW[4] if on else STEEL[1]).disc(7.5, 7.5, 3, (255, 255, 240) if on else STEEL[2]).px(5, 5, STEEL[4]); lens = tex(f'headlight_lens_{on}', lens)
    lampf = box((3, 3, 1.4), (13, 13, 3), '#l', north={'texture': '#l', 'uv': [1, 1, 15, 15]}, south='#s', east='#s', west='#s', up='#s', down='#s')
    model('headlight' + ('_on' if on else ''), {'l': lens, 's': s_steel, 'b': s_dark}, [dict(lampf, neoforge_data={'block_light': 15, 'sky_light': 15}) if on else lampf, box((2, 2, 3), (14, 14, 6), '#s'), box((4, 4, 6), (12, 12, 12), '#b'), box((6, 6, 12), (10, 10, 16), '#s')], s_steel)
model('car_horn', {'b': s_brass, 'd': s_dark, 'r': red}, [box((5, 0, 5), (11, 2, 13), '#d'), box((6.6, 2, 7), (9.4, 4, 11), '#d'), box((6, 4, 5), (10, 8, 12), '#b'), box((5, 3, 3), (11, 9, 5), '#b'), box((4, 2, 1), (12, 10, 3), '#b', north='#d'), box((6.4, 4.4, 12), (9.6, 7.6, 15), '#r')], s_brass)
trunk = tex('trunk_side', (lambda t: t.rect(0, 5, 15, 5, SLATE[0]).rect(0, 6, 15, 6, SLATE[4]))(panel(SLATE, 272)))
model('car_trunk', {'a': trunk, 't': tex('trunk_lid', panel(SLATE, 273)), 'b': s_brass, 'h': hide}, [box((0, 0, 0), (16, 15, 16), '#a', up='#t', down='#t'), box((1, 15, 1), (15, 16, 15), '#t'), box((6, 9, -.8), (10, 12, 0), '#b'), box((2.4, 0, -.4), (4, 15.4, 0), '#h'), box((12, 0, -.4), (13.6, 15.4, 0), '#h')], trunk)
for n in ('car_body', 'car_slope', 'windshield', 'headlight', 'car_horn', 'car_trunk'): PARTS_OF[n] = []

# caixa de marchas pesada (norte = saida): carcaca de ferro fundido, com aletas, e uma janela em cima com quatro engrenagens
cast = tex('heavy_gearbox', (lambda t: t.rect(0, 7, 15, 7, SLATE[0]).rect(0, 8, 15, 8, SLATE[4]))(panel(SLATE, 311)))
model('heavy_gearbox', {'a': cast, 's': s_dark, 'g': s_brass, 'r': red}, [box((0, 0, 0), (16, 2, 16), '#s'), box((1, 2, 1), (15, 15, 3), '#a'), box((1, 2, 13), (15, 15, 15), '#a'), box((1, 2, 3), (3, 15, 13), '#a'), box((13, 2, 3), (15, 15, 13), '#a')]
    + [box((x, 3, z), (x + 1, 14, z + 1.4), '#s') for x in (0, 15) for z in (3.4, 6, 8.6, 11.2)] + [box((3, 13, 7.2), (13, 15, 8.8), '#a'), box((7, 15, 7), (9, 16, 9), '#r')], cast)
part('heavy_gear_in', {'a': shaft_x, 'e': steel, 'g': s_brass, 'h': s_steel}, [box((6, 6, 8), (10, 10, 16), '#a', south='#e')] + wheel('z', (8, 8, 11.6), 4.6, 1.6, '#g', teeth=8, tooth=.8) + wheel('z', (8, 8, 9.4), 3.4, 1.6, '#h', teeth=8, tooth=.8))
part('heavy_gear_out', {'a': shaft_x, 'e': steel, 'g': s_copper, 'h': s_steel}, [box((6, 6, 0), (10, 10, 7), '#a', north='#e')] + wheel('z', (8, 8, 6.2), 4.6, 1.6, '#g', teeth=8, tooth=.8) + wheel('z', (8, 8, 4), 3.4, 1.6, '#h', teeth=8, tooth=.8))
PARTS_OF['heavy_gearbox'] = ['heavy_gear_in', 'heavy_gear_out']

# barco: tabuas largas de casco, com cor de corante, e a proa que avanca por cima
plank = Tex(fill=GREY[2]).grain(GREY, 321, .16)
for y in (0, 5, 10, 15): plank.rect(0, y, 15, y, GREY[0])
for y, x in ((1, 5), (6, 11), (11, 3)): plank.rect(x, y, x, y + 3, GREY[1]).px(x - 1, y + 1, GREY[0]).px(x + 1, y + 1, GREY[0])
plank = tex('boat_hull', plank)
model('boat_hull', {'a': plank}, dye([box((0, 0, 0), (16, 16, 16), '#a')]), plank)
model('boat_bow', {'a': plank}, dye([box((0, 8.1, -3.3), (16, 9.1, 19.3), "#a", rot=("x", 45, (8, 8, 8)), uv=(0, 0, 16, 16))] + [box((.05, 14 - 2 * k, 2 * k + 2), (15.95, 16 - 2 * k, 16), '#a', skip=('down', 'north') + (() if k == 0 else ('up',))) for k in range(7)]), plank)
model('stern_tube', {'a': tex('stern_tube', panel(WOOD, 322)), 'b': s_brass, 'd': s_dark}, [box((0, 0, 0), (16, 16, 16), '#a')] + [e for y in (-.6, 15) for e in wheel('y', (8, y + .8, 8), 4.6, .8, '#b') + wheel('y', (8, y + .8, 8), 3.2, .95, '#d')])
def fan(a): return box((6, 9.2, 5.4), (10, 15.4, 6.4), '#a', rot=('y', 22.5, (8, 8, 6))) if a == 0 else box((6, .6, 5.4), (10, 6.8, 6.4), '#a', rot=('y', -22.5, (8, 8, 6))) if a == 1 else box((9.2, 6, 5.4), (15.4, 10, 6.4), '#a', rot=('x', -22.5, (8, 8, 6))) if a == 2 else box((.6, 6, 5.4), (6.8, 10, 6.4), '#a', rot=('x', 22.5, (8, 8, 6)))
part('screw_blades', {'a': s_brass, 'h': brass}, [fan(k) for k in range(4)] + wheel('z', (8, 8, 6.2), 2, 2.2, '#h') + [box((7.2, 7.2, 2.4), (8.8, 8.8, 4.2), '#h')])
model('boat_screw', {'d': s_dark, 's': s_steel}, [box((6, 6, 11), (10, 10, 16), '#d'), box((6.6, 6.6, 8.2), (9.4, 9.4, 11), '#s')], s_dark)
part('rudder_blade', {'w': timber, 'b': s_brass}, [box((7.2, .4, 6), (8.8, 14, 16), '#w'), box((7, 2, 5), (9, 3.4, 16), '#b'), box((7, 10.6, 5), (9, 12, 16), '#b')])
model('boat_rudder', {'b': s_brass, 'd': s_dark}, [box((7, 0, 7), (9, 16, 9), '#b'), box((6.4, 14.2, 0), (9.6, 15.8, 9.4), '#d'), box((6.4, .1, 0), (9.6, 1.5, 9.4), '#d')], s_brass)
PARTS_OF.update(boat_hull=[], boat_bow=[], stern_tube=['shaft'], boat_screw=['screw_blades'], boat_rudder=['rudder_blade'])

# submarino: vidro grosso com moldura rebitada, escotilha de volante, tanque com faixa e registro, e a barra que atravessa a parede
glass = Tex(); glass.rect(0, 0, 15, 15, (150, 200, 220, 46)); [glass.px(4 + k, 10 - k, (240, 250, 255, 150)).px(5 + k, 10 - k, (240, 250, 255, 100)) for k in range(6)]; glass = tex('hull_glass', glass)
model('hull_window', {'g': glass, 'a': paint, 'b': s_brass}, [box((0, 0, 0), (16, 16, 16), '#g')] + dye([box(p, q, '#a') for p, q in (((0, 0, -.1), (16, 1.6, 16.1)), ((0, 14.4, -.1), (16, 16, 16.1)))]) + [box((x, y, -.4), (x + 1, y + 1, -.1), '#b') for x in (1.5, 7.5, 13.5) for y in (.3, 14.7)], paint)
hatch_side = tex('hatch', panel(SLATE, 331)); lid = Tex(fill=SLATE[1]).grain(SLATE, 332, .15); lid.ring(7.5, 7.5, 5.6, 7.4, STEEL).disc(7.5, 7.5, 5.6, RED[2]); lid.rect(3, 7, 12, 8, RED[1]).rect(7, 3, 8, 12, RED[1]); lid = tex('hatch_lid', lid)
model('hatch', {'a': hatch_side, 'l': lid, 'b': s_brass, 'd': s_dark}, [box((0, 0, 0), (16, 16, 16), '#a', up='#l', down='#l')] + [b for y0, y1 in ((16, 17.4), (-1.4, 0)) for b in (box((7.3, y0, 7.3), (8.7, y1, 8.7), '#d'), box((4, (y0 + y1) / 2 - .4, 7.4), (12, (y0 + y1) / 2 + .4, 8.6), '#b'), box((7.4, (y0 + y1) / 2 - .39, 4), (8.6, (y0 + y1) / 2 + .39, 12), '#b'))], hatch_side)
tank = tex('ballast_tank', (lambda t: t.rect(0, 4, 15, 5, BLUE[2]).rect(0, 6, 15, 6, BLUE[0]).rect(0, 10, 15, 11, BLUE[2]).rect(0, 12, 15, 12, BLUE[0]))(panel(STEEL, 333)))
model('ballast_tank', {'a': tank, 't': tex('ballast_tank_top', (lambda t: t.ring(7.5, 7.5, 3.4, 5, BLUE).disc(7.5, 7.5, 3.4, SLATE[0]))(panel(STEEL, 334)))}, [box((0, 0, 0), (16, 16, 16), '#a', up='#t', down='#t')], tank)
rodt = tex('sealed_rod', (lambda t: t.ring(7.5, 7.5, 3, 5, YELLOW).disc(7.5, 7.5, 3, DARK[1]))(panel(WOOD, 335)))
model('sealed_rod', {'a': rodt}, [box((0, 0, 0), (16, 16, 16), '#a')], rodt)
PARTS_OF.update(hull_window=[], hatch=[], ballast_tank=[], sealed_rod=[])

fin = Tex(fill=STEEL[1])
for y in range(16): fin.rect(0, y, 15, y, STEEL[[3, 0][y % 2]])
fin = tex('cylinder_fins', fin)
cyl = lambda a, b: box(a, b, '#f')
model('vehicle_engine', {'f': fin, 'c': orange, 'b': s_brass, 'd': dark, 'k': s_copper, 's': steel}, [box((2, 0, 2), (14, 2, 14), '#d'), box((4, 2, 3), (12, 9, 14), '#c'), cyl((2.4, 7.5, 3.4), (7.4, 14.4, 7.8)), cyl((8.6, 7.5, 3.4), (13.6, 14.4, 7.8)), cyl((2.4, 7.5, 9), (7.4, 14.4, 13.4)), cyl((8.6, 7.5, 9), (13.6, 14.4, 13.4)),
    *[box((x, 14.4, z), (x + 3, 15.8, z + 3), '#b') for x in (3.4, 9.6) for z in (4.1, 9.7)], box((.6, 4, 4), (2.6, 6.4, 15.6), '#k'), box((13.4, 4, 4), (15.4, 6.4, 15.6), '#k'), box((2.4, 4.4, 5), (4, 6, 6.6), '#k'), box((12, 4.4, 5), (13.6, 6, 6.6), '#k'), box((2.4, 4.4, 10.4), (4, 6, 12), '#k'), box((12, 4.4, 10.4), (13.6, 6, 12), '#k')]
    + [box((5, 5, 1.4), (11, 11, 3.2), '#s'), box((5, 5, 13.8), (11, 11, 15), '#s')], dark); PARTS_OF['vehicle_engine'] = ['engine_axle']
# compacto: um cilindro so, inclinado, num bloco azul com volante de partida
model('compact_engine', {'f': fin, 'c': tex('compact_block', panel(BLUE, 166)), 'b': s_brass, 'd': dark, 'k': s_copper, 's': steel}, [box((3, 0, 3), (13, 2, 13), '#d'), box((4, 2, 4), (12, 10.6, 12), '#c'), box((5.4, 10.6, 5.4), (10.6, 14.4, 10.6), '#f'), box((6.4, 14.4, 6.4), (9.6, 15.8, 9.6), '#b'),
    box((12, 7, 6.6), (14.2, 9.4, 9.4), '#k'), box((12.6, 9.4, 7), (13.8, 13.6, 9), '#k'), box((2.2, 3, 5.4), (4, 7.4, 10.6), '#s'), box((5, 5, 1.4), (11, 11, 4), '#s'), box((5, 5, 12), (11, 11, 14.6), '#s')], dark); PARTS_OF['compact_engine'] = ['engine_axle']
# pesado: seis cilindros em V, bloco verde escuro, coletor de cobre e duas chamines
bank = lambda x0, x1: [box((x0, 9, z), (x1, 14, z + 3.2), '#f') for z in (2.4, 6.4, 10.4)] + [box((x0 + .8, 14, z + .6), (x1 - .8, 15.2, z + 2.6), '#b') for z in (2.4, 6.4, 10.4)]
model('heavy_engine', {'f': fin, 'c': tex('heavy_block', panel(GREEN, 167)), 'b': s_brass, 'd': dark, 'k': s_copper, 's': steel}, [box((0, 0, 1), (16, 2.4, 15), '#d'), box((1.4, 2.4, 1.6), (14.6, 9, 14.4), '#c')] + bank(1, 5.6) + bank(10.4, 15)
    + [box((6.4, 9, 2), (9.6, 12.4, 14), '#k'), box((6.8, 12.4, 3), (9.2, 16, 5.4), '#s'), box((6.8, 12.4, 10.6), (9.2, 16, 13), '#s'), box((0, 3.6, 3), (1.4, 7.4, 13), '#s'), box((14.6, 3.6, 3), (16, 7.4, 13), '#s'), box((4.6, 4.6, .8), (11.4, 11.4, 1.6), '#s'), box((4.6, 4.6, 14.4), (11.4, 11.4, 15.2), '#s')], dark); PARTS_OF['heavy_engine'] = ['engine_axle']
# montado por pecas: bloco fundido aberto dos lados, para ver o virabrequim e os pistoes trabalhando
cast = tex('engine_cast', panel(SLATE, 231)); head = tex('engine_head', panel(RED, 232)); crank_t = tex('engine_crank', Tex(fill=STEEL[2]).grain(STEEL, 233, .3))
EB = {'c': cast, 'h': head, 'd': dark, 's': s_steel, 'k': s_copper, 'b': s_brass, 'w': s_dark}
STAGES = [[box((2, 0, 1), (14, 2.4, 15), '#d'), box((3, 2.4, 1.2), (13, 13.4, 3), '#c'), box((3, 2.4, 13), (13, 13.4, 14.8), '#c'), box((4, 10.2, 7.4), (12, 13.4, 8.6), '#c'), box((2.6, 13.4, .8), (13.4, 14.6, 15.2), '#h'),
    box((3, 2.4, 3), (4.4, 5.4, 13), '#c'), box((11.6, 2.4, 3), (13, 5.4, 13), '#c'), box((10.6, 14.6, 12.4), (13, 16, 14.8), '#w')], [], [], [],
    [box((.4, 12.2, 5.4), (2.6, 16, 10.6), '#k'), box((1, 9.4, 6.8), (2.4, 12.2, 9.2), '#b'), box((1.2, 10.4, 3.6), (4, 11.8, 6.8), '#k'), box((1.2, 10.4, 9.2), (4, 11.8, 12.4), '#k')],
    [box((13, 2.4, 5), (15.2, 5.6, 11), '#b')] + [b for z, m in ((4, 3.7), (11.9, 11.6)) for b in (box((7, 14.6, z - 1), (9, 16, z + 1), '#b'), box((13.6, 3.6, min(m, 5) if z < 8 else 11), (14.3, 4.3, 5 if z < 8 else m + .7), '#w'),
        box((13.6, 4.3, m), (14.3, 15.6, m + .7), '#w'), box((9, 14.9, m + .05), (13.6, 15.6, m + .65), '#w'))]]
CRANKED = ['engine_axle', 'engine_crank']
for i in range(6):
    model(f'engine_block_{i}', EB, json.loads(json.dumps(sum(STAGES[:i + 1], []))), cast)
    PARTS_OF[f'engine_block_{i}'] = [[], CRANKED, CRANKED + ['engine_piston_front']][min(i, 2)] + (['engine_piston_back'] if i > 2 else [])
journal = lambda z0, z1: box((7, 7, z0), (9, 9, z1), '#s')
def throw(z, side):
    pin = 8 + 1.1 * side; a, b = sorted((pin + 1.4 * side, 8 - 3 * side))
    return [box((round(a, 2), 6.6, z), (round(b, 2), 9.4, z + .8), '#a'), box((round(a, 2), 6.6, z + 3), (round(b, 2), 9.4, z + 3.8), '#a'), box((pin - .8, 7.2, z + .8), (pin + .8, 8.8, z + 3), '#s')]
part('engine_crank', {'a': crank_t, 's': s_steel}, [journal(3, 3.3), journal(7.1, 8.9), journal(12.7, 13)] + throw(3.3, 1) + throw(8.9, -1))
for n, z in (('front', 5.2), ('back', 10.8)):
    part('engine_piston_' + n, {'a': steel, 'r': s_dark, 's': s_steel}, [box((5.2, 9.9, z - 2), (10.8, 12.1, z + 2), '#a'), box((5.1, 11.2, z - 2.1), (10.9, 11.6, z + 2.1), '#r'), box((7.3, 7.4, z - .7), (8.7, 9.9, z + .7), '#s')])
# quatro cilindros em V: dois bancos inclinados, bomba na frente, entrada de carvao no vale
cap = tex('engine_cap', panel(TEAL, 235)); chief = tex('engine_chief', panel(BLUE, 236)); case = tex('engine_case', panel(DARK, 237)); hole = tex('engine_bore', (lambda t: t.disc(3.5, 7.5, 2.6, DARK[0]).disc(11.5, 7.5, 2.6, DARK[0]).ring(3.5, 7.5, 2.6, 3.4, STEEL).ring(11.5, 7.5, 2.6, 3.4, STEEL))(Tex(fill=SLATE[3]).grain(SLATE, 238, .15)))
crown = tex('engine_crown', (lambda t: [t.disc(x, 7.5, 2.4, STEEL[3]).disc(x, 7.5, 1, STEEL[1]) for x in (3.5, 11.5)] and t)(Tex(fill=SLATE[3]).grain(SLATE, 238, .15)))
VB = {'c': cast, 'h': cap, 'd': dark, 's': s_steel, 'k': s_copper, 'b': s_brass, 'w': s_dark, 'f': fin, 'o': hole, 'r': crown}
def tilt(els, side): return [dict(e, rotation={'angle': -22.5 * side, 'axis': 'z', 'origin': [8, 8, 8]}) for e in els]
def bankv(side, top):
    """Um banco: nervuras de esfriar e a face de cima, que mostra os furos ou os pistoes."""
    x0, x1 = (8.6, 13.2) if side > 0 else (2.8, 7.4)
    return tilt([box((x0, 9.6, 2.4), (x1, 14.2, 7.6), '#f', up=dict(texture=top[0], uv=[0, 4, 7, 12])), box((x0, 9.6, 8.4), (x1, 14.2, 13.6), '#f', up=dict(texture=top[1], uv=[8, 4, 15, 12]))], side)
VBASE = [box((1, 0, 1), (15, 2.2, 15), '#d'), box((3, 2.2, 1.2), (13, 11, 2.4), '#c'), box((3, 2.2, 13.6), (13, 11, 14.8), '#c'), box((2.2, 2.2, 2.4), (3.6, 5.2, 13.6), '#c'), box((12.4, 2.2, 2.4), (13.8, 5.2, 13.6), '#c'),
    box((2.8, 13, 13.7), (5.2, 15.6, 15.2), '#w'), box((10.8, 13, 13.7), (13.2, 15.6, 15.2), '#w')]
def vstage(i):
    tops = [('#o', '#o'), ('#o', '#o'), ('#r', '#o')][i] if i < 3 else ('#r', '#r')
    out = VBASE + bankv(1, tops) + bankv(-1, tops)
    if i >= 4: out = out + [box((4.4, 2.4, .1), (11.6, 5.2, 1.2), '#k'), box((1, 3, .4), (4.4, 4.4, 1.2), '#k'), box((11.6, 3, .4), (15, 4.4, 1.2), '#k'), box((1, 3, 1.2), (2.2, 4.4, 13), '#k'), box((13.8, 3, 1.2), (15, 4.4, 13), '#k')]
    if i >= 5: out = out + [box((6.6, 12.2, 3), (9.4, 13.4, 13), '#k'), box((6.2, 13.4, 5.4), (9.8, 16, 10.6), '#k'), box((6.9, 11, 4), (9.1, 12.2, 12), '#b')]
    if i >= 6: out = out + tilt([box((9, 14.2, 2.8), (12.8, 15, 13.2), '#h')], 1) + tilt([box((3.2, 14.2, 2.8), (7, 15, 13.2), '#h')], -1) + [box((14, 5.4, 9), (15.6, 8.4, 13), '#b'), box((.4, 5.4, 9), (2, 8.4, 13), '#b')]
    return json.loads(json.dumps(out))
for i in range(7):
    model(f'v_engine_block_{i}', VB, vstage(i), cast); PARTS_OF[f'v_engine_block_{i}'] = [] if i == 0 else CRANKED + (['v_rockers_front', 'v_rockers_back'] if i == 6 else [])
for n, z in (('front', 4), ('back', 9.8)):
    part('v_rockers_' + n, {'b': s_brass, 's': s_steel}, [b for sd in (1, -1) for b in tilt([box((10.2 if sd > 0 else 4.2, 14.6, z), (11.8 if sd > 0 else 5.8, 15.6, z + 2.2), '#b')], sd)])
# industrial: oito cilindros em pe, em duas filas, com turbina na traseira
IB = {'c': case, 'h': chief, 'd': dark, 's': s_steel, 'k': s_copper, 'b': s_brass, 'w': s_dark, 'f': fin, 'r': steel}
rows = [(x, z) for x in (.6, 10.2) for z in (1.4, 4.5, 7.6, 10.7)]
IBASE = [box((0, 0, 0), (16, 2.4, 16), '#d'), box((1.6, 2.4, .6), (14.4, 10.4, 1.8), '#c'), box((1.6, 2.4, 14.2), (14.4, 10.4, 15.4), '#c'), box((.6, 2.4, 1.8), (2.4, 5, 14.2), '#c'), box((13.6, 2.4, 1.8), (15.4, 5, 14.2), '#c'), box((.4, 10.4, .8), (15.6, 11.2, 15.2), '#c')]
def istage(i):
    n = 0 if i < 2 else 4 if i == 2 else 8
    out = IBASE + [box((x, 11.2, z), (x + 5.2, 11.8 if k >= n else 13.8, z + 2.7), '#s' if k >= n else '#f') for k, (x, z) in enumerate(rows)]
    if i >= 4: out = out + [box((3.4, 2.6, -.4 + .5), (12.6, 5, .6), '#k'), box((-.6 + .6, 5.6, 2), (1.2, 7, 14), '#k'), box((14.8, 5.6, 2), (16, 7, 14), '#k')]
    if i >= 5: out = out + [box((6, 11.2, 1.6), (10, 13.2, 9.6), '#k'), box((6.6, 13.2, 2.4), (9.4, 16, 5), '#k'), box((6.6, 13.2, 6), (9.4, 16, 8.6), '#k')]
    if i >= 6: out = out + [box((6.6, 11.2, 11), (9.4, 15.6, 11.8), '#w'), box((2.4, 13.8, 13.4), (4.8, 16, 15.6), '#w'), box((11.2, 13.8, 13.4), (13.6, 16, 15.6), '#w'), box((4.8, 12.4, 14.2), (11.2, 14.4, 15.4), '#k')]
    if i >= 7: out = out + [box((1, 13.8, 1.2), (5.4, 14.6, 13.2), '#h'), box((10.6, 13.8, 1.2), (15, 14.6, 13.2), '#h'), box((13.8, 7.2, 5), (15.8, 10.2, 11), '#b'), box((.2, 7.2, 5), (2.2, 10.2, 11), '#b')]
    return json.loads(json.dumps(out))
for i in range(8):
    model(f'industrial_engine_block_{i}', IB, istage(i), case); PARTS_OF[f'industrial_engine_block_{i}'] = [] if i == 0 else CRANKED + (['engine_turbo'] if i >= 6 else []) + (['industrial_rockers_a', 'industrial_rockers_b'] if i == 7 else [])
part('engine_turbo', {'b': s_brass, 's': steel}, [box((5.6, 12.9, 12.5), (10.4, 13.9, 13.5), '#s')] + wheel('x', (6.4, 13.4, 13), 1.5, 1, '#b') + wheel('x', (9.6, 13.4, 13), 1.5, 1, '#b'))
for n, o in (('a', 0), ('b', 1)):
    part('industrial_rockers_' + n, {'b': s_brass}, [box((x + 1.6, 14.2, z + .7), (x + 3.6, 15.4, z + 2), '#b') for k, (x, z) in enumerate(rows) if (k + k // 4) % 2 == o])
# a jato (norte = entrada de ar): carenagem em dois aros, com o miolo a vista ate a ultima peca fecha-la. O turbofan e o mesmo, tres vezes maior
cowl = tex('jet_cowl', panel(CREAM, 351)); hotc = tex('jet_nozzle', panel(DARK, 352)); glow = tex('jet_glow', (lambda t: t.disc(7.5, 7.5, 6, FIRE[2]).disc(7.5, 7.5, 3.4, FIRE[4]))(Tex(fill=FIRE[1])))
JB = {'a': cowl, 'n': hotc, 'g': glow, 'd': s_dark, 's': s_steel, 'k': s_copper, 'b': s_brass, 'f': fin}
def jstage(i):
    out = rim_z(8, 8, 2.4, 6.5, 7.9, 4.6, '#a') + rim_z(8, 8, 12.6, 5.6, 7.2, 4.4, '#a') + [box((x, 7.2, 4.6), (x + 1.2, 8.8, 10.6), '#d') for x in (.6, 14.2)] + [box((7.2, 14.2, 4.6), (8.8, 15.8, 10.6), '#d')]
    if i >= 2: out += wheel('z', (8, 8, 6.2), 5.4, 1.6, '#f')
    if i >= 3: out += rim_z(8, 8, 9.2, 3.4, 5, 3, '#k')
    if i >= 4: out += wheel('z', (8, 8, 11.6), 4.6, 1.2, '#s')
    if i >= 5: out += [box((5.6, 13.4, 6), (10.4, 15.2, 9.4), '#k'), box((3.4, 12.4, 7), (5.6, 13.6, 8.4), '#k'), box((10.4, 12.4, 7), (12.6, 13.6, 8.4), '#k')]
    if i >= 6: out = rim_z(8, 8, 2.4, 6.5, 7.9, 4.6, '#a') + rim_z(8, 8, 8, 6.3, 7.7, 7, '#a') + rim_z(8, 8, 12.6, 5.4, 7, 4, '#a') + wheel('z', (8, 8, 6.2), 5.6, 1.6, '#d') + rim_z(8, 8, 15, 3.8, 5.2, 1.8, '#n') + wheel('z', (8, 8, 13.4), 3.9, .8, '#g') + wheel('z', (8, 8, 14.8), 1.4, 1.1, '#n')
    return json.loads(json.dumps(out))
def triple(els):
    for e in els:
        for k in ('from', 'to'): e[k] = [round(8 + (q - 8) * 3, 3) for q in e[k]]
        if 'rotation' in e: e['rotation']['origin'] = [round(8 + (q - 8) * 3, 3) for q in e['rotation']['origin']]
        for f in e['faces'].values(): f.pop('uv', None)
    return els
BLADES = [box((7, 1.7, 2.6), (9, 14.3, 3.2 - .04 * k), '#f', rot=('z', r, (8, 8, 3))) for k, r in enumerate((0, 45, -45))] + [box((1.7, 7, 2.6), (14.3, 9, 3.08), '#f')] + wheel('z', (8, 8, 2.4), 1.9, 1.2, '#b') + wheel('z', (8, 8, 1), 1, .7, '#b')
part('jet_fan_blades', JB, json.loads(json.dumps(BLADES))); part('turbofan_blades', JB, triple(json.loads(json.dumps(BLADES))))
for i in range(7):
    model(f'jet_engine_block_{i}', JB, jstage(i), cowl); PARTS_OF[f'jet_engine_block_{i}'] = ['jet_fan_blades'] if i else []
    model(f'turbofan_engine_block_{i}', JB, triple(jstage(i)), cowl); PARTS_OF[f'turbofan_engine_block_{i}'] = ['turbofan_blades'] if i else []
DISPLAY['turbofan_engine_block'] = .22
ftank = tex('fuel_tank', (lambda t: t.rect(0, 6, 15, 9, DARK[1]).rect(1, 7, 14, 8, YELLOW[2]))(panel(RED, 353)))
model('fuel_tank', {'a': ftank, 't': tex('fuel_tank_top', (lambda t: t.disc(7.5, 7.5, 3.6, DARK[1]).ring(7.5, 7.5, 2.6, 3.8, STEEL))(panel(RED, 354)))}, [box((0, 0, 0), (16, 16, 16), '#a', up='#t', down='#t')], ftank); PARTS_OF['fuel_tank'] = []
# plasma (norte = para onde empurra): corpo escuro, bobinas de cobre e o bocal azul atras. O grande e o mesmo, tres vezes maior
pglow = tex('plasma_glow', frames(lambda k: Tex(fill=WATER[2]).disc(7.5, 7.5, [6, 5, 4, 5][k], WATER[3]).disc(7.5, 7.5, [3, 4, 3, 2][k], WATER[4]), 4)); ANIM['plasma_glow'] = 3
pbody = tex('plasma_body', (lambda t: t.rect(0, 7, 15, 8, WATER[2]).rect(0, 7, 15, 7, WATER[4]))(panel(SLATE, 361))); pcap = tex('plasma_cap', (lambda t: t.disc(7.5, 7.5, 4, DARK[1]).ring(7.5, 7.5, 3, 4.2, BRASS))(panel(SLATE, 362)))
PB = {'a': pbody, 'c': pcap, 'n': hotc, 'g': pglow, 'k': s_copper, 'd': s_dark, 's': s_steel}
def shine(b): return dict(b, neoforge_data={'block_light': 15, 'sky_light': 15})
def pthruster(): return [box((2, 2, 0), (14, 14, 6), '#a', north='#c', south='#d')] + wheel('z', (8, 8, 7.4), 6.2, 1.4, '#k') + rim_z(8, 8, 12.2, 5, 6.6, 7.4, '#n') + [shine(b) for b in wheel('z', (8, 8, 9.6), 4.9, .8, '#g')] + [box((x, y, 5.5), (x + 1.6, y + 1.6, 13), '#d') for x, y in ((1.2, 1.2), (13.2, 1.2), (1.2, 13.2), (13.2, 13.2))]
def pring(): return [box((7.2, 3.6, 10.2), (8.8, 12.4, 11 - .05 * k), '#s', rot=('z', r, (8, 8, 10.6))) for k, r in enumerate((0, 45, -45))] + [box((3.6, 7.2, 10.2), (12.4, 8.8, 10.84), '#s')] + wheel('z', (8, 8, 10.8), 1.5, 2, '#k')
model('plasma_thruster', PB, pthruster(), pbody); model('large_plasma_thruster', PB, triple(json.loads(json.dumps(pthruster()))), pbody); part('thruster_ring', PB, pring()); part('large_thruster_ring', PB, triple(json.loads(json.dumps(pring()))))
PARTS_OF.update(plasma_thruster=['thruster_ring'], large_plasma_thruster=['large_thruster_ring'], gyroscope=['gyro_rotor', 'gyro_ring'], navigation_computer=[], plasma_reactor=[]); DISPLAY['large_plasma_thruster'] = .22
# giroscopio: gaiola aberta com um disco de latao num aro
gframe = tex('gyro_frame', panel(SLATE, 363))
model('gyroscope', {'a': gframe, 'b': s_brass}, [box((0, 0, 0), (16, 1.6, 16), '#a'), box((0, 14.4, 0), (16, 16, 16), '#a')] + [box((x, 1.6, z), (x + 1.6, 14.4, z + 1.6), '#a') for x in (0, 14.4) for z in (0, 14.4)] + [box((x, 7.2, 7.2), (x + 1.7, 8.8, 8.8), '#b') for x in (0, 14.3)], gframe)
part('gyro_rotor', {'b': s_brass, 's': s_steel}, wheel('y', (8, 8, 8), 4.4, 1.6, '#b') + [box((7.4, 3.6, 7.4), (8.6, 12.4, 8.6), '#s')])
part('gyro_ring', {'k': s_copper}, [box((2, 7.4, 2), (3.2, 8.6, 14), '#k'), box((12.8, 7.4, 2), (14, 8.6, 14), '#k'), box((3.2, 7.4, 2), (12.8, 8.6, 3.2), '#k'), box((3.2, 7.4, 12.8), (12.8, 8.6, 14), '#k')])
# computador de navegacao: tela com um mapa e uma rota (o norte e a frente)
nscreen = tex('navigation_screen', frames(lambda k: Tex(fill=DARK[0]).frame(0, 0, 15, 15, SLATE[3], SLATE[1]).rect(2, 9, 6, 12, GLOW[1]).rect(8, 3, 13, 6, GLOW[1]).px(4, 10, GLOW[3]).px(5, 9, GLOW[3]).px(6, 8, GLOW[3]).px(8, 6, GLOW[3]).px(9, 5, GLOW[3]).rect(10, 4, 11, 5, [FIRE[3], FIRE[1]][k]), 2)); ANIM['navigation_screen'] = 10
nbody = tex('navigation_body', panel(TEAL, 364))
model('navigation_computer', {'a': nbody, 's': nscreen, 'd': s_dark, 'b': s_brass}, [box((1, 0, 3), (15, 9, 15), '#a'), box((0, 9, 4), (16, 16, 14), '#a'), shine(box((1.4, 9.6, 3.6), (14.6, 15.4, 4.1), '#d', north='#s')), box((2, 6.6, 1), (14, 7.8, 3), '#d'), box((3, 7.8, 1.4), (5, 8.4, 2.6), '#b'), box((7, 7.8, 1.4), (9, 8.4, 2.6), '#b'), box((11, 7.8, 1.4), (13, 8.4, 2.6), '#b')], nbody)
# reator: nucleo claro entre quatro colunas
rframe = tex('reactor_frame', panel(PURPLE, 365)); roff = tex('reactor_core_cold', Tex(fill=DARK[1]).rect(3, 0, 12, 15, DARK[2]).rect(6, 0, 9, 15, DARK[3]))
ron = tex('reactor_core_hot', frames(lambda k: (lambda t: [t.rect(0, (y + 2 * k) % 16, 15, (y + 2 * k) % 16, WATER[4]) for y in range(0, 16, 4)] and t)(Tex(fill=WATER[3])), 4)); ANIM['reactor_core_hot'] = 3
for n, core in (('plasma_reactor', roff), ('plasma_reactor_on', ron)):
    mid = wheel('y', (8, 8, 8), 4.6, 9.6, '#g'); model(n, {'a': rframe, 'g': core, 'k': s_copper, 'd': s_dark}, [box((0, 0, 0), (16, 3.2, 16), '#a'), box((0, 12.8, 0), (16, 16, 16), '#a')] + [box((x, 3.2, z), (x + 2.6, 12.8, z + 2.6), '#d') for x in (.4, 13) for z in (.4, 13)] + ([shine(b) for b in mid] if n.endswith('on') else mid) + wheel('y', (8, 8, 8), 5.8, 1.2, '#k'), rframe)
# radiadores
core = Tex(fill=COPPER[1])
for y in range(16):
    for x in range(16): core.px(x, y, COPPER[[3, 0, 2, 0][(x + (y // 4) * 2) % 4]] if y % 4 else COPPER[4 if x % 5 else 3])
core = tex('radiator_core', core)
grille = Tex(fill=DARK[1])
for r0, r1, c in ((0, 1.6, BRASS), (6.6, 7.6, STEEL)): grille.ring(7.5, 7.5, r0, r1, c)
for k in range(2, 7):
    for x, y in ((7 + k, 7 - k // 2), (8 - k, 8 + k // 2), (7 - k // 2, 8 - k), (8 + k // 2, 7 + k)): grille.px(x, y, STEEL[3]).px(x, y + 1, STEEL[1])
grille = tex('radiator_grille', grille)
model('engine_radiator', {'a': core, 'b': s_brass, 'd': s_dark}, [box((1.4, 2.4, 6), (14.6, 13.6, 10), '#a'), box((0, 0, 5), (16, 2.4, 11), '#b'), box((0, 13.6, 5), (16, 16, 11), '#b'), box((0, 2.4, 5), (1.4, 13.6, 11), '#d'), box((14.6, 2.4, 5), (16, 13.6, 11), '#d'), box((6.8, 14.4, 4.2), (9.2, 15.8, 5), '#d')], s_brass)
model('industrial_radiator', {'a': core, 'g': grille, 'c': case, 'b': s_brass, 'k': s_copper}, [box((1.2, 1.2, 3), (14.8, 14.8, 13), '#a', north='#g', south='#a'), *[box((0, y, 2), (16, y + 1.2, 14), '#c') for y in (0, 14.8)], *[box((x, 1.2, 2), (x + 1.2, 14.8, 14), '#c') for x in (0, 14.8)], *[box((x, y, 13), (x + 2, y + 2, 14.6), '#k') for x, y in ((2, 2), (12, 12))]], case)
PARTS_OF['engine_radiator'] = PARTS_OF['industrial_radiator'] = []
part('engine_axle', {'a': shaft_x, 'e': steel, 'b': s_brass}, [box((6, 6, 0), (10, 10, 3), '#a', north='#e', south='#e'), box((6, 6, 13), (10, 10, 16), '#a', north='#e', south='#e')] + wheel('z', (8, 8, 1.1), 2.6, .5, '#b') + wheel('z', (8, 8, 15.3), 2.6, .5, '#b'))

# motores eletricos por pecas: carcaca aberta dos lados, com as bobinas em volta e o rotor girando no meio
coil_t = tex('stator_coil', (lambda t: [t.rect(0, y, 15, y, COPPER[[4, 3, 1, 2][y % 4]]) for y in range(16)] and [t.rect(x, 0, x + 1, 15, SLATE[1]) for x in (0, 14)] and t)(Tex(fill=COPPER[2])))
bars = Tex(fill=STEEL[1]).grain(STEEL, 251, .2)
for y in range(0, 16, 4): bars.rect(0, y, 15, y + 1, COPPER[3]).rect(0, y + 1, 15, y + 1, COPPER[2])
bars = tex('rotor_bars', bars); poles = Tex(fill=RED[2]).grain(RED, 252, .2)
poles.rect(0, 0, 15, 3, STEEL[3]).rect(0, 8, 15, 11, STEEL[3]).rect(0, 3, 15, 3, STEEL[1]).rect(0, 11, 15, 11, STEEL[1]); poles = tex('rotor_poles', poles)
ctrl = panel(DARK, 253); ctrl.rect(3, 4, 6, 7, GLOW[3]).rect(9, 4, 12, 5, RED[3]).rect(9, 7, 12, 8, YELLOW[3]).rect(3, 10, 12, 11, COPPER[3]); ctrl = tex('motor_control_box', ctrl)
def housing(name, paint, lo, r, rot_r, z0, z1):
    """{lo}: onde comeca a carcaca; {r}: por dentro das bobinas; {rot_r}: raio do rotor."""
    hi = 16 - lo; t = 1.4; T0 = {'a': paint, 's': slate, 'c': coil_t, 'b': s_brass, 'k': ctrl, 'd': s_dark}
    st = [[box((lo - 1, 0, z0 + .6), (hi + 1, lo, z1 - .6), '#s'), *[box((lo, y, z0), (hi, y + t, z0 + 2), '#a') for y in (lo, hi - t)], *[box((x, lo + t, z0), (x + t, hi - t, z0 + 2), '#a') for x in (lo, hi - t)], box((lo, lo, z1 - 2), (hi, hi, z1), '#a'),
        *[box((x, y, z0 + 2), (x + t, y + t, z1 - 2), '#a') for x in (lo, hi - t) for y in (lo, hi - t)]],
        [box((lo + t, 7.4, z0 + .4), (6.4, 8.6, z0 + 1.2), '#d'), box((9.6, 7.4, z0 + .4), (hi - t, 8.6, z0 + 1.2), '#d')] + wheel('z', (8, 8, z0 + .8), 1.8, 1.2, '#b') + wheel('z', (8, 8, z1 - 2.3), 1.8, .6, '#b'),
        [box((5, 8 + r, z0 + 2.4), (11, hi - t + .1, z1 - 2.6), '#c'), box((5, lo + t - .1, z0 + 2.4), (11, 8 - r, z1 - 2.6), '#c'), box((8 + r, 5, z0 + 2.4), (hi - t + .3, 11, z1 - 2.6), '#c'), box((lo + t - .3, 5, z0 + 2.4), (8 - r, 11, z1 - 2.6), '#c')], [],
        [box((4.4, hi, z0 + 2), (11.6, min(16, hi + 2.6), z1 - 3), '#k'), box((5, hi, z1 - 3), (6.4, min(16, hi + 1.6), z1 - 1), '#c'), box((9.6, hi, z1 - 3), (11, min(16, hi + 1.6), z1 - 1), '#c')]]
    for kind, face in (('copper', bars), ('magnet', poles)):
        part(name.replace('housing', kind + '_rotor'), {'r': face, 's': s_steel}, wheel('z', (8, 8, (z0 + z1) / 2), rot_r, z1 - z0 - 5, '#r') + [box((7.1, 7.1, z0 + .2), (8.9, 8.9, z0 + 2.5), '#s'), box((7.1, 7.1, z1 - 2.5), (8.9, 8.9, z1), '#s')])
    for i in range(5):
        for kind in (('',) if i < 3 else ('_copper', '_magnet')):
            n = f'{name}_{i}{kind}'; model(n, T0, json.loads(json.dumps(sum(st[:i + 1], []))), paint); PARTS_OF[n] = ['stub'] + ([name.replace('housing', kind[1:] + '_rotor')] if kind else [])
housing('motor_housing', tex('paint_green', panel(GREEN, 254)), 2, 3.6, 3.1, 1, 13)
housing('industrial_motor_housing', tex('paint_purple', panel(PURPLE, 255)), .8, 4.8, 4.3, .4, 14.4)

g = Tex()
g.rect(5, 5, 10, 14, GREEN[2]).rect(5, 5, 5, 14, GREEN[1]).rect(7, 5, 7, 14, GREEN[4]).rect(8, 5, 8, 14, GREEN[3]).rect(10, 5, 10, 14, GREEN[0]).rect(6, 4, 9, 4, GREEN[3]).rect(5, 8, 10, 9, CREAM[3]).rect(10, 8, 10, 9, CREAM[1]).rect(5, 14, 10, 14, GREEN[0])
g.rect(7, 2, 8, 3, BRASS[2]).rect(6, 1, 9, 1, BRASS[3]).px(9, 1, BRASS[1]).px(10, 2, BRASS[2])
ITEMS['hydrogen_cylinder'] = g

rodt = Tex(fill=STEEL[1]).grain(STEEL, 161, .15)
for y in range(16): rodt.rect(0, y, 15, y, STEEL[2]) if y % 5 else rodt.rect(0, y, 15, y, STEEL[0])
joint = panel(BRASS, 162, rivets=False, grain=.15); joint.ring(7.5, 7.5, 2.5, 5, BRASS).disc(7.5, 7.5, 2, DARK[1])
thin('steering_rod', tex('steering_rod', rodt), tex('steering_joint', joint), 2, red)

# pecas de motor
i = Tex()  # virabrequim: eixo com dois cotovelos
i.rect(0, 7, 15, 8, STEEL[3]).rect(0, 8, 15, 8, STEEL[1])
for x, up in ((3, 1), (9, 0)):
    y0, y1 = (3, 10) if up else (5, 12)
    for k in (x, x + 3): i.rect(k, y0, k, y1, STEEL[2]).px(k, y0, STEEL[4]).px(k, y1, STEEL[0])
    y = 4 if up else 10; i.rect(x, 7, x + 3, 8, (0, 0, 0, 0)) if False else None; i.rect(x + 1, y, x + 2, y, STEEL[4]).rect(x + 1, y + 1, x + 2, y + 1, STEEL[1])
i.rect(0, 6, 1, 9, BRASS[2]).rect(0, 6, 0, 9, BRASS[4]).rect(14, 6, 15, 9, BRASS[2]).rect(15, 6, 15, 9, BRASS[1]); ITEMS['crankshaft'] = i
i = Tex()  # pistao com biela
i.rect(4, 1, 11, 7, STEEL[2]).rect(4, 1, 11, 1, STEEL[4]).rect(4, 1, 4, 7, STEEL[3]).rect(11, 2, 11, 7, STEEL[1]).rect(4, 3, 11, 3, SLATE[0]).rect(4, 5, 11, 5, SLATE[0]).rect(7, 8, 8, 11, SLATE[3]).rect(8, 8, 8, 11, SLATE[1])
i.ring(7.5, 13, .9, 2.3, STEEL); ITEMS['engine_piston'] = i
i = Tex()  # alimentador: funil de cobre com dois bicos
i.rect(3, 1, 12, 2, COPPER[3]).rect(3, 1, 12, 1, COPPER[4]).rect(4, 3, 11, 5, COPPER[2]).rect(11, 3, 11, 5, COPPER[0]).rect(5, 6, 10, 7, COPPER[2]).rect(5, 6, 5, 7, COPPER[3]).rect(6, 8, 9, 9, BRASS[2]).rect(6, 8, 6, 9, BRASS[4])
i.rect(2, 10, 13, 11, COPPER[2]).rect(2, 10, 13, 10, COPPER[4]).rect(2, 12, 3, 14, BRASS[2]).rect(12, 12, 13, 14, BRASS[2]).px(2, 12, BRASS[4]).px(12, 12, BRASS[4]).rect(5, 2, 10, 2, DARK[1]); ITEMS['fuel_feeder'] = i
i = Tex()  # magneto com duas velas
i.rect(3, 8, 12, 14, BRASS[2]).rect(3, 8, 12, 8, BRASS[4]).rect(3, 14, 12, 14, BRASS[0]).rect(12, 9, 12, 14, BRASS[1]).rect(5, 10, 10, 12, COPPER[2])
for x in (5, 7, 9): i.rect(x, 10, x, 12, COPPER[4])
for x in (3, 11): i.rect(x, 4, x + 1, 7, CREAM[3]).rect(x, 2, x + 1, 3, STEEL[3]).px(x, 1, FIRE[3]).px(x + 1, 0, FIRE[4]).px(x + 1, 7, CREAM[1])
ITEMS['igniter'] = i
i = bricks(BRICK, 234)  # molde: a caixa com a forma do bloco no meio
i.rect(3, 3, 12, 12, BRICK[0]).rect(4, 4, 11, 11, DARK[1]).ring(6, 7.5, 0, 1.4, BRICK).ring(9.6, 7.5, 0, 1.4, BRICK).rect(4, 11, 11, 11, DARK[3]); ITEMS['engine_mold'] = i

import copy
def tint(name, pairs):
    """Copia de um icone com outras cores."""
    t = copy.deepcopy(ITEMS[name]); m = {tuple(a[k]): tuple(b[k]) for a, b in pairs for k in range(5)}
    for x in range(16):
        for y in range(16):
            p = t.im.getpixel((x, y))
            if p[3] and p[:3] in m: t.px(x, y, m[p[:3]])
    return t
ITEMS['heavy_crankshaft'] = tint('crankshaft', [(STEEL, BLUE), (BRASS, STEEL)]); ITEMS['reinforced_piston'] = tint('engine_piston', [(STEEL, BLUE), (SLATE, BRASS)])
i = Tex()  # bomba de agua: corpo redondo com rotor e dois bocais
i.disc(7.5, 8.5, 5.4, COPPER[1]).disc(7.5, 8.5, 4.6, COPPER[2]).ring(7.5, 8.5, 3.6, 4.6, COPPER).disc(7.5, 8.5, 2.6, WATER[2]).rect(7, 6, 8, 11, STEEL[3]).rect(5, 8, 10, 9, STEEL[3]).px(7, 8, BRASS[3]).px(8, 9, BRASS[1])
i.rect(6, 0, 9, 3, COPPER[3]).rect(6, 0, 9, 0, COPPER[4]).rect(13, 7, 15, 10, COPPER[2]).rect(15, 7, 15, 10, COPPER[0]); ITEMS['engine_water_pump'] = i
i = Tex()  # turbo: duas rodas de pas num eixo
i.rect(2, 7, 13, 8, STEEL[2]).rect(2, 7, 13, 7, STEEL[4])
for x in (2, 10): i.rect(x, 2, x + 3, 13, BRASS[2]).rect(x, 2, x, 13, BRASS[4]).rect(x + 3, 2, x + 3, 13, BRASS[0]); [i.rect(x + 1, y, x + 2, y, STEEL[3] if y % 4 == 3 else BRASS[1]) for y in range(3, 13, 2)]
i.rect(6, 5, 9, 10, SLATE[2]).rect(6, 5, 9, 5, SLATE[4]).rect(6, 10, 9, 10, SLATE[0]); ITEMS['turbocharger'] = i
def round_part(seed, rim, blade, hub, n):
    """Peca redonda de jato, vista de frente: aro, pas e cubo."""
    t = Tex(); t.disc(7.5, 7.5, 7, rim[1]).ring(7.5, 7.5, 6, 7.2, rim).disc(7.5, 7.5, 6, DARK[0])
    import math
    for k in range(n):
        for r in range(2, 6):
            a = 2 * math.pi * k / n + .12 * r; t.px(round(7.5 + r * math.cos(a)), round(7.5 + r * math.sin(a)), blade[2 + k % 2])
    return t.disc(7.5, 7.5, 1.8, hub[2]).px(7, 7, hub[4])
ITEMS['jet_fan'] = round_part(1, STEEL, STEEL, BRASS, 10); ITEMS['jet_compressor'] = round_part(2, SLATE, BLUE, STEEL, 14); ITEMS['jet_turbine'] = round_part(3, COPPER, BRASS, STEEL, 12)
i = Tex(); i.disc(7.5, 7.5, 7, COPPER[1]).ring(7.5, 7.5, 5.8, 7.2, COPPER).disc(7.5, 7.5, 5.8, DARK[1]).ring(7.5, 7.5, 3, 5, FIRE).disc(7.5, 7.5, 2, STEEL[1]); [i.px(x, y, BRASS[4]) for x, y in ((7, 1), (13, 7), (7, 14), (1, 7))]; ITEMS['jet_combustor'] = i
i = Tex()  # nucleo de plasma: bolha azul numa gaiola de cobre
i.disc(7.5, 7.5, 6.4, COPPER[1]).ring(7.5, 7.5, 5.6, 6.6, COPPER).disc(7.5, 7.5, 5, DARK[0]).disc(7.5, 7.5, 4.2, WATER[2]).disc(7.5, 7.5, 3, WATER[3]).disc(7, 7, 1.4, WATER[4]).rect(7, 0, 8, 2, BRASS[3]).rect(7, 13, 8, 15, BRASS[1]).rect(0, 7, 2, 8, BRASS[3]).rect(13, 7, 15, 8, BRASS[1]); ITEMS['plasma_core'] = i
for n, sd, holes in (('v_engine_mold', 239, ((5, 5), (10, 5), (5, 10), (10, 10))), ('industrial_engine_mold', 240, tuple((x, y) for x in (5, 10) for y in (4, 6, 9, 11)))):
    i = bricks(BRICK, sd); i.rect(2, 2, 13, 13, BRICK[0]).rect(3, 3, 12, 12, DARK[1])
    for x, y in holes: i.rect(x - 1, y, x + 1, y + (1 if len(holes) == 4 else 0), BRICK[3]).px(x - 1, y, BRICK[4])
    ITEMS[n] = i

i = Tex()  # ima em ferradura
i.ring(7.5, 6.5, 2.4, 5.6, RED); [i.rect(x, 7, x + 2, 11, RED[2]).rect(x, 7, x, 11, RED[3]).rect(x, 12, x + 2, 14, STEEL[3]).rect(x, 12, x, 14, STEEL[4]) for x in (2, 11)]
i.rect(5, 7, 10, 15, (0, 0, 0, 0)); [i.im.putpixel((x, y), (0, 0, 0, 0)) for x in range(5, 11) for y in range(7, 16)]; ITEMS['magnet'] = i
i = Tex()  # estator: anel de ferro com bobinas
i.ring(7.5, 7.5, 4.8, 7.4, SLATE)
for x0, y0, x1, y1 in ((6, 2, 9, 4), (6, 11, 9, 13), (2, 6, 4, 9), (11, 6, 13, 9)): i.rect(x0, y0, x1, y1, COPPER[2]).rect(x0, y0, x1, y0, COPPER[4]).rect(x0, y1, x1, y1, COPPER[1])
ITEMS['stator'] = i
for n, band, body in (('copper_rotor', COPPER, STEEL), ('magnet_rotor', RED, STEEL)):
    i = Tex(); i.rect(0, 7, 15, 8, STEEL[2]).rect(0, 7, 15, 7, STEEL[4]).rect(3, 3, 12, 12, body[1])
    for y in range(3, 13): i.rect(3, y, 12, y, band[3 if (y - 3) % 5 == 0 else 2] if (y - 3) % 5 < 3 else body[3 if (y - 3) % 5 == 3 else 1])
    i.rect(3, 3, 3, 12, STEEL[4]).rect(12, 3, 12, 12, STEEL[0]); ITEMS[n] = i
i = panel(DARK, 256)  # controlador
i.rect(3, 3, 6, 6, GLOW[3]).px(3, 3, GLOW[4]).rect(9, 3, 12, 4, RED[3]).rect(9, 6, 12, 7, YELLOW[3]).rect(3, 9, 12, 10, COPPER[3]).rect(3, 12, 12, 12, COPPER[2]); ITEMS['motor_controller'] = i
