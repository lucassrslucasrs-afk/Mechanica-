"""Suspensoes: molas, amortecedores, bracos e compressor. O lado de fora da roda e z = 0, e o do veiculo, z = 16."""
from blocks9 import *

def coil_tex(name, ramp, step, seed):
    t = Tex(fill=DARK[0])
    for y in range(16):
        for x in range(16):
            k = (y + x // 6) % step
            if k: t.px(x, y, ramp[3 if k == 1 else 2 if k == 2 and step > 3 else 1])
    return tex('coil_' + name, t)
SPRING_LOOK = {}
def coil(name, ramp, step, w, inner=None):
    a = coil_tex(name, ramp, step, 0); c = 12.8; els = [box((8 - w, 9, c - w), (8 + w, 14, c + w), '#a')]
    if inner: els = [box((8 - w, 9, c - w), (8 + w, 11.5, c + w), '#a'), box((8 - w * .72, 11.5, c - w * .72), (8 + w * .72, 14, c + w * .72), '#a')]
    part(name, {'a': a}, els); SPRING_LOOK[name] = (ramp, w)
coil('light_coil', TEAL, 3, 1.4); coil('reinforced_coil', BLUE, 3, 1.9); coil('progressive_coil', PURPLE, 4, 2.1, True); coil('high_strength_coil', RED, 4, 2.1); coil('industrial_coil', YELLOW, 4, 2.7)
leaf_t = Tex(fill=SLATE[1])
for y in range(0, 16, 3): leaf_t.rect(0, y, 15, y, STEEL[3]).rect(0, y + 1, 15, y + 1, STEEL[1])
leaf_t = tex('leaf_pack', leaf_t)
part('leaf_pack', {'a': leaf_t, 'b': s_dark}, [box((0, 9.6, 11.8), (16, 10.6, 14), '#a'), box((2, 10.6, 11.8), (14, 11.6, 14), '#a'), box((4, 11.6, 11.8), (12, 12.6, 14), '#a'), box((7, 9.2, 11.4), (9, 13, 14.4), '#b')])
part('torsion_bar', {'a': brass_rod, 'b': s_dark}, [box((-4, 11.4, 13), (20, 13, 14.6), '#a', uv=(0, 0, 16, 2)), box((-5, 10.8, 12.4), (-3, 13.6, 15.2), '#b'), box((19, 10.8, 12.4), (21, 13.6, 15.2), '#b')])
bag = Tex(fill=DARK[2]).grain(DARK, 430, .2)
for y in (0, 5, 10, 15): bag.rect(0, y, 15, y, DARK[0])
bag = tex('air_bag', bag)
part('air_bag', {'a': bag, 'b': s_steel}, [box((5, 9.4, 10), (11, 11.4, 15.6), '#a'), box((5, 11.6, 10), (11, 13.6, 15.6), '#a'), box((5.8, 9, 10.8), (10.2, 14, 15.2), '#b')])
part('damper_rod', {'a': s_steel, 'b': red}, [box((11.4, 9, 12.2), (12.4, 14, 13.2), '#a'), box((11, 11, 11.8), (12.8, 14, 13.6), '#b')])

# ---------- bracos: descem com a roda ----------
knuckle = [box((7, 6, 10), (9, 8, 13), '#d'), box((5.4, 5, 11.4), (10.6, 9, 13), '#s')]
def arm(kind, els, extra={}): part('arm_' + kind, dict({'d': s_dark, 's': s_steel}, **extra), knuckle + els)
arm('rigid', [box((6, 5, 13), (10, 9, 16), '#g'), box((5, 4.4, 14), (11, 9.6, 15.4), '#g')], {'g': girder})
wish = lambda y, t: [box((3.4, y, 12), (4.8, y + 1, 16), t), box((11.2, y, 12), (12.6, y + 1, 16), t), box((3.4, y, 11), (12.6, y + 1, 12.4), t)]
arm('independent', wish(4.2, '#b'), {'b': s_slate})
arm('front', wish(4.2, '#b') + [box((2, 6.4, 11.8), (5.6, 7.6, 12.8), '#k'), box((2, 6.4, 11.8), (3, 7.6, 16), '#k')], {'b': s_copper, 'k': s_brass})
arm('rear', [box((9.4, 5.6, 12), (15.6, 8.4, 14.4), '#g'), box((14.4, 5.2, 11.6), (16, 8.8, 16), '#g'), box((4.6, 8.4, 11.6), (11.4, 9.2, 14), '#g')], {'g': hard})
arm('leaf', [box((6, 5, 13), (10, 9, 16), '#g'), box((6.4, 9, 11.4), (9.6, 9.8, 14.4), '#s')], {'g': girder})
arm('torsion', [box((9, 6.2, 12), (14.4, 7.8, 14), '#b')], {'b': s_brass})
arm('air', wish(4.2, '#b') + [box((4.6, 8.4, 10), (11.4, 9.2, 16), '#s')], {'b': s_slate})
arm('articulated', [box((-2, 5.4, 12.6), (18, 8.6, 15), '#g'), box((6, 4.6, 12.2), (10, 9.4, 16), '#y')], {'g': girder, 'y': yellow})

# ---------- suportes: ficam presos no veiculo ----------
def mount(kind, els, tex_, particle=None):
    name = kind + '_suspension'; model(name, dict({'d': s_dark, 's': s_steel}, **tex_), [box((5, 14, 10.4), (11, 16, 16), '#d')] + els, particle or s_dark)
    show = {'rigid': 'reinforced_coil', 'independent': 'reinforced_coil', 'front': 'light_coil', 'rear': 'high_strength_coil', 'leaf': 'leaf_pack', 'torsion': 'torsion_bar', 'air': 'air_bag', 'articulated': 'industrial_coil'}[kind]
    PARTS_OF[name] = ['wheel_tire', 'arm_' + kind] + ([show] if kind == 'air' else [])
mount('rigid', [box((2, 14, 12), (14, 15.4, 16), '#g')], {'g': girder}, girder)
posts = lambda t: [box((2.4, 3.4, 14.8), (4, 16, 16), t), box((12, 3.4, 14.8), (13.6, 16, 16), t), box((4, 3.4, 14.9), (12, 4.8, 15.9), t)]
mount('independent', posts('#b'), {'b': slate}, slate)
mount('front', posts('#b'), {'b': copper}, copper)
mount('rear', [box((2, 9, 14.8), (4, 16, 16), '#g'), box((13.6, 5, 14.8), (16, 16, 16), '#g'), box((4, 14.6, 14.9), (13.6, 16, 15.9), '#g')], {'g': hard}, hard)
mount('leaf', [box((0, 10, 11.4), (1, 16, 14.4), '#s'), box((15, 10, 11.4), (16, 16, 14.4), '#s'), box((0, 15, 11.4), (16, 16, 16), '#g')], {'g': girder}, girder)
mount('torsion', [box((0, 13.4, 12), (16, 14.6, 16), '#b')], {'b': brass}, brass)
mount('air', posts('#b') + [box((4, 13.8, 14.9), (12, 14.9, 15.9), '#b'), box((4, 14, 9.4), (12, 15, 16), '#s')], {'b': teal}, teal)
mount('articulated', [box((3, 9, 14.6), (5, 16, 16), '#y'), box((11, 9, 14.6), (13, 16, 16), '#y')], {'y': yellow}, yellow)

# ---------- compressor ----------
model('air_compressor', {'t': teal, 'd': s_dark, 's': s_steel, 'c': copper}, [box((1, 0, 2), (15, 1.4, 14), '#d')] + [box((2, 2, 3.4), (14, 8, 12.6), '#t'), box((1.2, 2.8, 4.2), (14.8, 7.2, 11.8), '#t'), box((3, 1.4, 5), (4.4, 2.4, 11), '#d'), box((11.6, 1.4, 5), (13, 2.4, 11), '#d')]
    + [box((3, 8, 5.4), (7, 13, 10.6), '#s'), box((2.6, 9, 5), (7.4, 9.8, 11), '#d'), box((2.6, 10.8, 5), (7.4, 11.6, 11), '#d'), box((3.4, 13, 6), (6.6, 14, 10), '#c'), box((7, 9.6, 7.4), (10, 10.8, 8.6), '#c')], teal)
PARTS_OF['air_compressor'] = ['compressor_wheel']
part('compressor_wheel', {'r': red, 'b': s_brass}, wheel('x', (11, 10.2, 8), 3.8, 1.4, '#r', hub='#b', hubr=1, depth=2.4))

# ---------- itens ----------
def coil_item(ramp, w, turns, thick=1):
    t = Tex(); x0, x1 = 8 - w, 7 + w
    for k in range(turns):
        y = 1 + round(k * 12 / (turns - 1))
        for x in range(x0, x1 + 1):
            yy = y + (x - x0) * 2 // (2 * w)
            for q in range(thick): t.px(x, yy + q, ramp[4 if q == 0 and x < 8 else 3 if q == 0 else 1])
        if k < turns - 1: [t.px(x1, y + 1 + q, ramp[0]) for q in range(1, 3)]
    return t
ITEMS['light_coil'] = coil_item(TEAL, 3, 6); ITEMS['reinforced_coil'] = coil_item(BLUE, 4, 5, 2); ITEMS['high_strength_coil'] = coil_item(RED, 5, 5, 2); ITEMS['industrial_coil'] = coil_item(YELLOW, 6, 4, 3)
i = Tex()
for k, (y, w) in enumerate(((1, 3), (3, 3), (5, 4), (8, 5), (12, 6))): i.rect(8 - w, y, 7 + w, y, PURPLE[4]).rect(8 - w, y + 1, 7 + w, y + 1, PURPLE[2]).px(7 + w, y + 1, PURPLE[0])
ITEMS['progressive_coil'] = i
i = Tex()
for k in range(4): i.rect(2 * k, 10 - 2 * k, 15 - 2 * k, 10 - 2 * k, STEEL[3]).rect(2 * k, 11 - 2 * k, 15 - 2 * k, 11 - 2 * k, STEEL[1])
i.rect(7, 3, 8, 12, SLATE[1]).rect(7, 3, 7, 12, SLATE[3]).ring(1, 11, .5, 2, STEEL).ring(14, 11, .5, 2, STEEL); ITEMS['leaf_pack'] = i
i = Tex()
for k in range(12): i.rect(2 + k, 13 - k, 3 + k, 14 - k, BRASS[3 if k % 3 else 1]).px(2 + k, 13 - k, BRASS[4])
i.rect(0, 12, 3, 15, SLATE[2]).rect(0, 12, 3, 12, SLATE[4]).rect(12, 0, 15, 3, SLATE[2]).rect(12, 0, 15, 0, SLATE[4]); ITEMS['torsion_bar'] = i
def damper_item(body, w, extra=None):
    t = Tex()
    t.rect(7, 1, 8, 7, STEEL[3]).rect(8, 1, 8, 7, STEEL[1]).rect(8 - w, 6, 7 + w, 13, body[2]).rect(8 - w, 6, 8 - w, 13, body[4]).rect(7 + w, 6, 7 + w, 13, body[0]).rect(8 - w, 6, 7 + w, 6, body[3]).ring(7.5, 1, .4, 1.7, STEEL).ring(7.5, 14.4, .4, 1.7, STEEL)
    if extra: extra(t)
    return t
ITEMS['conventional_damper'] = damper_item(SLATE, 2); ITEMS['reinforced_damper'] = damper_item(BLUE, 3, lambda t: t.rect(5, 9, 10, 9, STEEL[4])); ITEMS['hydraulic_damper'] = damper_item(RED, 2, lambda t: t.rect(11, 7, 13, 12, ORANGE[2]).rect(11, 7, 13, 7, ORANGE[4]).rect(10, 9, 11, 9, STEEL[2]))
ITEMS['industrial_damper'] = damper_item(YELLOW, 4, lambda t: t.rect(4, 8, 11, 8, DARK[1]).rect(4, 11, 11, 11, DARK[1])); ITEMS['adjustable_damper'] = damper_item(PURPLE, 2, lambda t: t.disc(11.5, 9.5, 2.4, BRASS[2]).px(11, 8, BRASS[4]).px(12, 9, DARK[1]))
