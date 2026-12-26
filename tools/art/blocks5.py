"""Eletricidade e calor."""
from blocks4 import *

def thin(name, body, core, r, ring=None):
    a, b = 8 - r, 8 + r
    model(name + '_core', {'a': core}, [box((a, a, a), (b, b, b), '#a')], core)
    els = [box((a + .3, a + .3, 0), (b - .3, b - .3, a), '#a', skip=('south',))]
    if ring: els.append(box((a - .4, a - .4, 1), (b + .4, b + .4, 2), '#r'))
    model(name + '_arm', {'a': body, 'r': ring or body}, els, core)
    PARTS_OF[name + '_core'] = []
rubber = Tex(fill=DARK[1]).grain(DARK, 121, .15)
for y in range(0, 16, 4): rubber.rect(0, y, 15, y, DARK[2])
rubber = tex('cable_rubber', rubber)
# cabo: capa de borracha com um filete de cobre em cada lado, por onde os pulsos correm; caixa so nas curvas e pontas; plugue so nos aparelhos
def sheath(across):
    t = Tex(fill=DARK[2])
    for a in range(16):  # ao longo do cabo
        for b in range(16):
            c = COPPER[1 if a % 4 < 2 else 0] if b in (7, 8) else (SLATE[1] if a % 4 == 0 else DARK[1 if a % 4 == 3 else 3])
            t.px(*((a, b) if across else (b, a)), c)
    return tex('cable_sheath_across' if across else 'cable_sheath', t)
sheath_v, sheath_h = sheath(False), sheath(True)
cut = tex('cable_cut', Tex(fill=DARK[1]).disc(7.5, 7.5, 1.6, COPPER[3]).disc(7.5, 7.5, .8, COPPER[4]))
cable_box = tex('cable_joint', Tex(fill=SLATE[1]).grain(SLATE, 122, .3).frame(5, 5, 10, 10, COPPER[3], COPPER[1]).rect(7, 7, 8, 8, COPPER[4]).px(8, 8, COPPER[1]))
CABLE = {'a': sheath_v, 'h': sheath_h, 'c': cut}
def run(z0, z1, skip=()): return box((5.8, 5.8, z0), (10.2, 10.2, z1), '#a', east='#h', west='#h', north='#c', south='#c', skip=skip)
model('electric_cable_core', {'a': cable_box}, [box((5, 5, 5), (11, 11, 11), '#a')], cable_box); PARTS_OF['electric_cable_core'] = []
model('electric_cable_arm', CABLE, [run(0, 5.8, ('south',))], sheath_v)
model('electric_cable_straight', CABLE, [run(5.8, 10.2, ('north', 'south'))], sheath_v)
boot = tex('cable_boot', Tex(fill=SLATE[1]).grain(SLATE, 124, .25).rect(0, 2, 15, 2, SLATE[0]).rect(2, 0, 2, 15, SLATE[0]))
collar = tex('cable_collar', Tex(fill=BRASS[2]).grain(BRASS, 125, .2).frame(5, 5, 10, 10, BRASS[4], BRASS[1]))
model('electric_cable_plug', {'a': collar, 'b': boot}, [box((5, 5, -3), (11, 11, 1.2), '#a', skip=('north',)), box((5.4, 5.4, 1.2), (10.6, 10.6, 3), '#b', skip=('north',))], boot)
white = tex('cable_pulse', Tex(fill=(255, 255, 255)))
# pecas que se mexem, feitas para o norte: pulso no meio do bloco, garra na borda e braco solto
part('cable_pulse', {'a': white}, [box((7, 5.6, 6.7), (9, 10.4, 9.3), {'texture': '#a', 'tintindex': 0}, skip=('east', 'west')), box((5.6, 7, 6.7), (10.4, 9, 9.3), {'texture': '#a', 'tintindex': 0}, skip=('up', 'down'))])
part('cable_ring', {'a': collar}, [box((4.9, 4.9, 8), (11.1, 11.1, 9.4), '#a')])
part('cable_stub', dict(CABLE), [run(0, 8, ('south',))])
fins = Tex(fill=COPPER[2])
for y in range(16): fins.rect(0, y, 15, y, COPPER[[4, 3, 1][y % 3]])
thin('heat_conductor', tex('heat_fins', fins), tex('heat_joint', panel(COPPER, 123, rivets=False, grain=.15)), 2.5, s_brass)

wind = Tex(fill=COPPER[2])
for x in range(16): wind.rect(x, 0, x, 15, COPPER[[4, 3, 2, 1][x % 4]])
wind = tex('winding', wind); wind_h = Tex(fill=COPPER[2])
for y in range(16): wind_h.rect(0, y, 15, y, COPPER[[4, 3, 2, 1][y % 4]])
wind_h = tex('winding_across', wind_h)
yellow = tex('paint_yellow', panel(YELLOW, 124))
well = Tex(fill=DARK[0]).ring(7.5, 7.5, 5.2, 6.6, COPPER)
for x in range(16):
    for y in range(16):
        if (x - 7.5) ** 2 + (y - 7.5) ** 2 > 42: well.px(x, y, SLATE[2])
well = tex('dynamo_well', well)
def machine_body(paint, ends, coil): return {'a': paint, 'e': ends, 'c': coil, 'w': well, 's': slate, 't': s_brass, 'd': dark}
def barrel(): return [box((1, 0, 3), (15, 2, 14), '#s'), box((2, 2, 1), (14, 14, 4), '#e', north='#w'), box((2.6, 2.6, 4), (13.4, 13.4, 11), '#c', north='#e', south='#e'), box((2, 2, 11), (14, 14, 13), '#e'),
    box((5, 13.4, 5), (11, 15.4, 10), '#a'), box((6, 15.4, 6), (7.4, 16, 7.4), '#t'), box((8.6, 15.4, 6), (10, 16, 7.4), '#t')]
machine('generator', machine_body(yellow, yellow, wind_h), barrel(), ['dynamo_rotor'])
part('dynamo_rotor', {'a': s_copper, 'h': brass}, [box((3.6, 7.1, .5), (12.4, 8.9, 1.4), '#a'), box((7.1, 3.6, .5), (8.9, 12.4, 1.4), '#a')] + wheel('z', (8, 8, .8), 1.8, 1.4, '#h'))
machine('electric_motor', machine_body(blue, blue, tex('motor_fins', (lambda t: [t.rect(0, y, 15, y, BLUE[[4, 3, 1, 0][y % 4]]) for y in range(16)] and t)(Tex(fill=BLUE[2])))), barrel(), ['motor_fan'])
part('motor_fan', {'a': s_steel, 'h': s_dark}, [box((7.2, 7.2, .5), (12.6, 8.8, 1.2), '#a', rot=('z', q, (8, 8, .8))) for q in (0, 45)] + [box((3.4, 7.2, .5), (8.8, 8.8, 1.2), '#a', rot=('z', q, (8, 8, .8))) for q in (0, 45)]
     + [box((7.2, 7.2, .51), (8.8, 12.6, 1.19), '#a', rot=('z', q, (8, 8, .8))) for q in (0, 45)] + [box((7.2, 3.4, .51), (8.8, 8.8, 1.19), '#a', rot=('z', q, (8, 8, .8))) for q in (0, 45)] + wheel('z', (8, 8, .8), 1.6, 1.5, '#h'))

# os terminais apontam para cima; o jogo vira o modelo para os outros lados
clamp_t = tex('battery_clamp', Tex(fill=COPPER[2]).frame(5, 5, 10, 10, COPPER[4], COPPER[1]).rect(7, 7, 8, 8, DARK[0]).frame(6, 6, 9, 9, COPPER[1], COPPER[3]))
for tier, r, frame, seed in (('basic', CREAM, copper, 131), ('advanced', TEAL, steel, 132), ('industrial', PURPLE, brass, 133), ('crystal', WATER, steel, 134)):
    back = panel(r, seed); back.rect(3, 6, 12, 9, r[1]); back.art(6, 5, ['..R.', '.RR.', 'RRRR', '.RR.', '.R..'], {'R': YELLOW[3]}); back = tex(tier + '_battery_back', back)
    for n in range(5):
        f = panel(r, seed); f.rect(5, 2, 10, 14, DARK[0]).frame(4, 1, 11, 15, r[4], r[0])
        for k in range(4): f.rect(6, 12 - 3 * k, 9, 13 - 3 * k, (FIRE[2] if n == 1 else GLOW[3]) if k < n else DARK[2])
        model(f'{tier}_battery_{n}', {'f': tex(f'{tier}_battery_front_{n}', f), 'b': back, 't': frame, 'p': s_copper, 'd': dark, 'o': clamp_t, 'r': red, 'k': s_dark}, [box((1, 1, 1), (15, 14, 15), '#f', up='#d', down='#d'), box((0, 0, 0), (16, 1.5, 16), '#t', down='#b'), box((0, 13, 0), (16, 14.5, 1.6), '#t'), box((0, 13, 14.4), (16, 14.5, 16), '#t'),
            box((0, 13, 1.6), (1.6, 14.5, 14.4), '#t'), box((14.4, 13, 1.6), (16, 14.5, 14.4), '#t'), box((5.5, 14, 5.5), (10.5, 16, 10.5), '#p', up={'texture': '#o', 'uv': [5.5, 5.5, 10.5, 10.5]}), box((2.4, 14, 7), (4.4, 15.2, 9), '#p', up='#r'), box((11.6, 14, 7), (13.6, 15.2, 9), '#p', up='#k'), box((4.4, 14, 7.5), (5.5, 14.7, 8.5), '#p'), box((10.5, 14, 7.5), (11.6, 14.7, 8.5), '#p')], back)

# luzes das baterias: nos cantos da tampa e nos quatro lados; a barra que esta enchendo ou esvaziando pulsa
def lit(b): return dict(b, neoforge_data={'block_light': 15, 'sky_light': 15})
def around(a, b):
    """A mesma caixinha nos quatro lados; dada a do norte."""
    (x, y, z), (u, v, w) = a, b
    return [box((x, y, z), (u, v, w), '#a', skip=('south',)), box((16 - w, y, x), (16 - z, v, u), '#a', skip=('west',)), box((16 - u, y, 16 - w), (16 - x, v, 16 - z), '#a', skip=('north',)), box((z, y, 16 - u), (w, v, 16 - x), '#a', skip=('east',))]
def pulse(dim, mid, bright): return frames(lambda k: Tex(fill=[dim, mid, bright, mid][k]), 4)
LIGHTS = {'idle': tex('battery_light_idle', Tex(fill=DARK[1])), 'charging': tex('battery_light_charging', pulse(GLOW[1], GLOW[2], GLOW[4])),
    'giving': tex('battery_light_giving', pulse(FIRE[1], FIRE[2], FIRE[4])), 'fault': tex('battery_light_fault', frames(lambda k: Tex(fill=[RED[0], RED[3]][k]), 2))}
ANIM.update(battery_light_charging=6, battery_light_giving=6, battery_light_fault=10)
for mode, t in LIGHTS.items():
    lamp = [box((a, 14, b), (a + 1.6, 14.9, b + 1.6), '#a', skip=('down',)) for a, b in ((2.6, 2.6), (11.8, 11.8))] + around((12.2, 9, .5), (13.8, 10.6, 1))
    model('battery_light_' + mode, {'a': t}, lamp if mode == 'idle' else [lit(b) for b in lamp])
BARS = []
for mode in ('charging', 'giving'):
    for k in range(4): BARS.append(f'battery_{mode}_bar_{k + 1}'); model(BARS[-1], {'a': LIGHTS[mode]}, [lit(b) for b in around((6, 2 + 3 * k, .9), (10, 4 + 3 * k, 1))])

# transformador: entrada ao sul, saida ao norte; a bobina maior fica do lado da tensao alta
for n, big_north in (('transformer', 0), ('transformer_up', 1)):
    a, b = (4.2, 5.4) if big_north else (5.4, 4.2)
    model(n, {'k': slate, 'w': wind, 's': steel, 'i': cream, 'd': dark}, [box((0, 0, 1), (16, 2, 15), '#k'), box((5, 2, 1.6), (11, 14, 4.4), '#k'), box((5, 2, 11.6), (11, 14, 14.4), '#k'), box((5, 2, 4.4), (11, 4.4, 11.6), '#k'), box((5, 11.6, 4.4), (11, 14, 11.6), '#k'),
        box((8 - b, 4.4, 3 - 2.4), (8 + b, 11.6, 3 + 2.4), '#w'), box((8 - a, 4.4, 13 - 2.4), (8 + a, 11.6, 13 + 2.4), '#w'), box((6, 6, 0), (10, 10, .6), '#i'), box((6, 6, 15.4), (10, 10, 16), '#i'), box((6.8, 14, 7), (9.2, 16, 9), '#i')], slate)
PARTS_OF['transformer'] = PARTS_OF['transformer_up'] = []
bfront = panel(SLATE, 141, rivets=False); bfront.rect(5, 2, 10, 13, DARK[0]).frame(4, 1, 11, 14, SLATE[4], SLATE[0]); bfront.rect(2, 3, 2, 4, GLOW[3]); bfront.rect(2, 11, 2, 12, RED[3])
bf_t = tex('breaker_face', bfront)
for n, up in (('circuit_breaker', 0), ('circuit_breaker_closed', 1)):
    model(n, {'a': slate, 'f': bf_t, 'l': red, 'c': s_copper}, [box((3, 3, 2), (13, 11, 14), '#a', up={'texture': '#f', 'uv': [0, 0, 16, 16]}), box((6, 6, 0), (10, 10, 2), '#c'), box((6, 6, 14), (10, 10, 16), '#c'), box((6.6, 10.6, 7.2 - (3 if up else -3)), (9.4, 14, 8.8 - (3 if up else -3)), '#l')], slate)
PARTS_OF['circuit_breaker'] = PARTS_OF['circuit_breaker_closed'] = []
for n, ok in (('fuse_box', 0), ('fuse_box_closed', 1)):
    model(n, {'a': timber, 'c': s_copper, 'g': glass, 'w': s_copper if ok else cold}, [box((3, 3, 1), (13, 6, 15), '#a'), box((6, 6, 0), (10, 10, 3.6), '#c'), box((6, 6, 12.4), (10, 10, 16), '#c'), box((6.4, 6.4, 3.6), (9.6, 9.6, 12.4), '#g')]
        + ([box((7.6, 7.6, 3.6), (8.4, 8.4, 12.4), '#w')] if ok else [box((7.6, 7.6, 3.6), (8.4, 8.4, 5.6), '#w'), box((7.6, 7.6, 10.4), (8.4, 8.4, 12.4), '#w')]), timber)
PARTS_OF['fuse_box'] = PARTS_OF['fuse_box_closed'] = []
def bulb(lit):
    t = Tex(fill=[CREAM[1], (230, 190, 110), (255, 238, 180)][lit]).grain([[CREAM[0], CREAM[1], CREAM[1], CREAM[2], CREAM[2]], [(214, 168, 90), (230, 190, 110), 0, (240, 206, 130), (250, 220, 150)], [(250, 220, 140), (255, 232, 165), 0, (255, 244, 205), (255, 252, 232)]][lit], 142 + lit, .35)
    return tex('bulb_' + ('off', 'dim', 'bright')[lit], t)
for lit, n in enumerate(('electric_lamp', 'electric_lamp_dim', 'electric_lamp_bright')):
    model(n, {'b': bulb(lit), 'c': copper, 'k': s_dark}, [dict(box((3, 3, 3), (13, 13, 13), '#b'), shade=lit == 0)] + [box((2, y, 2), (14, y + 1.6, 14), '#c') for y in (0, 14.4)] + [box((x, 1.6, z), (x + 1.4, 14.4, z + 1.4), '#k') for x in (2, 12.6) for z in (2, 12.6)]
        + [box((2.2, 7.3, 2.2), (13.8, 8.7, 3), '#k'), box((2.2, 7.3, 13), (13.8, 8.7, 13.8), '#k'), box((2.2, 7.3, 3), (3, 8.7, 13), '#k'), box((13, 7.3, 3), (13.8, 8.7, 13), '#k')], copper)
    PARTS_OF[n] = []
def element(hot):
    t = Tex(fill=DARK[0])
    for y in range(2, 15, 3): t.rect(1, y, 14, y, FIRE[3] if hot else STEEL[2]).rect(1, y + 1, 14, y + 1, FIRE[1] if hot else STEEL[0])
    return tex('heating_element' + ('_on' if hot else ''), t)
for n, hot in (('electric_heater', 0), ('electric_heater_on', 1)):
    model(n, {'e': element(hot), 'f': fire_brick, 's': steel}, [box((1, 1, 1), (15, 15, 15), '#e')] + [dict(e, faces={k: dict(v, texture='#f') for k, v in e['faces'].items()}) for e in FR], fire_brick)
PARTS_OF['electric_heater'] = PARTS_OF['electric_heater_on'] = []
