"""Chassis e pneus."""
from blocks8 import *

# ---------- chassis ----------
def beams(t, w): return [box((a, 0, b), (a + w, 16, b + w), t) for a in (0, 16 - w) for b in (0, 16 - w)] + [box((w, a, b), (16 - w, a + w, b + w), t) for a in (0, 16 - w) for b in (0, 16 - w)] + [box((a, b, w), (a + w, b + w, 16 - w), t) for a in (0, 16 - w) for b in (0, 16 - w)]
def cross(t, w, second=False):
    """Travessas em X nos quatro lados; {@code second} poe as duas diagonais."""
    out = []
    for i, (z0, z1) in enumerate(((.5, 1.5), (14.5, 15.5))):
        for q in ((45, -45) if second else ((45,) if i else (-45,))):
            k = .04 if q > 0 else 0
            out += [box((8 - w, -1.2, z0 + k), (8 + w, 17.2, z1 - k), t, uv=(0, 0, 2 * w, 16), rot=('z', q, (8, 8, 8))), box((z0 + k, -1.2, 8 - w), (z1 - k, 17.2, 8 + w), t, uv=(0, 0, 2 * w, 16), rot=('x', q, (8, 8, 8)))]
    return out
def gussets(t, s, d=.4):
    """Chapas nas quinas."""
    out = []
    for y0, y1 in ((-d + .4, s), (16 - s, 16 + d - .4)):
        for x0, x1 in ((0, s), (16 - s, 16)):
            for z0, z1 in ((0, s), (16 - s, 16)): out.append(box((x0, y0, z0), (x1, y1, z1), t))
    return out
def sagging(t, w):
    """O mesmo quadro depois de ceder: as vigas compridas dobram no meio e nao ha mais travessas."""
    out = [box((a, 0, b), (a + w, 16, b + w), t) for a in (0, 16 - w) for b in (0, 16 - w)]
    for a in (0, 16 - w):
        for b in (0, 16 - w):
            y = b if b else w + .6
            for q, z, z0, z1 in ((22.5, 0, 0, 8.6), (-22.5, 16, 7.4, 16)): out.append(box((a + .05, y - .02, z0), (a + w - .05, y + w - .06, z1), t, rot=('x', q, (8, y + w, z))))
        out += [box((w, 0, a), (16 - w, w, a + w), t), box((w, 16 - w, a), (16 - w, 16, a + w), t)]
    return out
girder = tex('chassis_girder', panel(SLATE, 401, rivets=False, grain=.15)); web = tex('chassis_web', panel(STEEL, 402)); hard = tex('chassis_hardened', panel(BLUE, 403, rivets=False, grain=.12)); yellow = tex('chassis_yellow', panel(YELLOW, 404))
rust = tex('chassis_bent', (lambda t: t.rect(3, 4, 6, 5, COPPER[1]).rect(9, 9, 13, 10, COPPER[1]).rect(5, 12, 6, 13, COPPER[2]).px(11, 3, COPPER[2]))(panel(SLATE, 405, rivets=False, grain=.3)))
def chassis(name, textures, els, w):
    model(name, textures, els, next(iter(textures.values()))); PARTS_OF[name] = []
    model(name + '_bent', {'a': rust}, sagging('#a', w), rust)
model('vehicle_frame_bent', {'a': timber}, sagging('#a', 2), timber)
chassis('medium_chassis', {'a': girder, 's': s_steel}, beams('#a', 2.6) + cross('#s', 1), 2.6)
chassis('heavy_chassis', {'a': girder, 's': web}, beams('#a', 3.6) + [box((3.6, 3.6, z), (12.4, 12.4, z + 1), '#s') for z in (1.3, 13.7)] + [box((x, 3.6, 3.6), (x + 1, 12.4, 12.4), '#s') for x in (1.3, 13.7)], 3.6)
chassis('reinforced_chassis', {'a': hard, 's': s_steel, 'b': s_brass}, beams('#a', 3) + cross('#s', 1, True) + gussets('#b', 5), 3)
chassis('industrial_chassis', {'a': yellow, 's': web, 'k': hazard}, beams('#a', 4.4) + [box((4.4, 4.4, z), (11.6, 11.6, z + 2), '#s') for z in (.8, 13.2)] + [box((x, 4.4, 4.4), (x + 2, 11.6, 11.6), '#s') for x in (.8, 13.2)]
    + [box((4.4, y, 4.4), (11.6, y + 2, 11.6), '#k') for y in (.8, 13.2)], 4.4)
for k, (body, plate) in enumerate(((s_steel, None), (s_steel, web), (s_steel, hard))):
    for bent in ('', '_bent'):
        b = rust if bent else body; els = [box((5, 5, 5), (11, 11, 11), '#c')]; arm = [box((5.6, 5.6, 0), (10.4, 10.4, 5), '#a', skip=('south',))]
        if plate:  # chapas aparafusadas em volta da viga
            t = 1 if k == 1 else 2; els += [box((5 - t, 5 - t, 5 - t), (11 + t, 11 + t, 11 + t), '#p')]; arm += [box((5.6 - t, 5.2, 0), (5.6, 10.8, 5 - t), '#p'), box((10.4, 5.2, 0), (10.4 + t, 10.8, 5 - t), '#p')] + ([box((5.2, 10.4, 0), (10.8, 11.6, 5 - t), '#p')] if k == 2 else [])
        if bent: arm = [dict(json.loads(json.dumps(e)), rotation={'angle': 22.5, 'axis': 'z', 'origin': [8, 8, 0]}) for e in arm]
        T9 = {'a': b, 'c': rust if bent else girder, 'p': plate or b}
        model(f'modular_chassis_core_{k}{bent}', T9, els, T9['c']); model(f'modular_chassis_arm_{k}{bent}', T9, arm, T9['c'])

# borracha: bola escura e fosca
i = Tex(); i.rect(3, 4, 12, 12, DARK[2]).rect(4, 3, 11, 13, DARK[2]).rect(4, 4, 10, 5, DARK[4]).rect(3, 6, 4, 9, DARK[3]).rect(5, 12, 12, 12, DARK[0]).rect(12, 6, 12, 11, DARK[0]).rect(4, 13, 11, 13, DARK[0]).rect(6, 8, 10, 8, DARK[3]).rect(6, 10, 9, 10, DARK[1]); ITEMS['rubber'] = i

# ---------- pneus ----------
R_OUT = {1: 7.8, 2: 15.2, 3: 22.2}; TIRES = {}
slick = tex('tire_slick', Tex(fill=DARK[1]).grain(DARK, 411, .12)); grooved = Tex(fill=DARK[1]).grain(DARK, 412, .2)
for y in (2, 5, 8, 11, 14): grooved.rect(0, y, 15, y, DARK[0])
grooved = tex('tire_grooved', grooved); muddy = tex('tire_farm', Tex(fill=DARK[2]).grain(DARK, 413, .3)); ply = tex('tire_ply', (lambda t: t.rect(0, 4, 15, 5, SLATE[1]).rect(0, 11, 15, 12, SLATE[1]))(Tex(fill=DARK[1]).grain(DARK, 414, .25)))
solid = tex('tire_solid', Tex(fill=SLATE[1]).grain(SLATE, 415, .15)); track = tex('tire_metal', panel(STEEL, 416, rivets=False))
DISC = {n: tex('rim_' + n, (lambda q: q.rivet(BRASS, (3, 3), (12, 3), (3, 12), (12, 12)))(panel(r, 420 + i, rivets=False))) for i, (n, r) in enumerate((('grey', STEEL), ('red', RED), ('blue', BLUE), ('green', GREEN), ('teal', TEAL), ('yellow', YELLOW), ('orange', ORANGE), ('cream', CREAM), ('dark', SLATE)))}
def ring(d, cz, r0, r1, h, t): return rim_z(8, 7, cz, r0, r1, h, t) if d == 1 else split_rim(8, 7, cz, r0, r1, h, t)
def around_rim(cz, r, h, size, tall, t, angles, z0=-1, z1=1):
    """Gomos: {@code z0} e {@code z1} dizem que parte da largura eles tomam, de -1 a 1."""
    out = []
    for ang in angles:
        for a, b in (((8 - size, 7 + r - .6), (8 + size, 7 + r + tall)), ((8 - size, 7 - r - tall), (8 + size, 7 - r + .6)), ((8 + r - .6, 7 - size), (8 + r + tall, 7 + size)), ((8 - r - tall, 7 - size), (8 - r + .6, 7 + size))):
            out.append(box((round(a[0], 3), round(a[1], 3), round(cz + z0 * h / 2, 3)), (round(b[0], 3), round(b[1], 3), round(cz + z1 * h / 2, 3)), t, rot=('z', ang, (8, 7, cz)), uv=(0, 0, 4, 4)))
    return out
def spokes(cz, r, wide, deep, t, angles=(0, 45)): 
    out = []
    for k, q in enumerate(angles):
        for x0, y0, x1, y1 in ((8 - r, 7 - wide, 8, 7 + wide), (8, 7 - wide, 8 + r, 7 + wide), (8 - wide, 7 - r, 8 + wide, 7), (8 - wide, 7, 8 + wide, 7 + r)):
            out.append(box((round(x0, 3), round(y0, 3), round(cz - deep / 2 + .02 * k, 3)), (round(x1, 3), round(y1, 3), round(cz + deep / 2 - .02 * k, 3)), t, rot=('z', q, (8, 7, cz)) if q else None, uv=(0, 0, min(16, round(max(x1 - x0, y1 - y0), 2)), 4)))
    return out
def tire(name, d, w, body, rim, disc, wall=.68, lugs=None, center='spokes'):
    """@param wall raio do aro, em relacao ao do pneu @param lugs blocos, v (agricola) ou nada"""
    r = R_OUT[d]; r0 = round(r * wall, 2); cz = round(10.5 - w / 2, 2); size = {1: .8, 2: 1.2, 3: 1.8}[d]
    if lugs: r -= {1: .5, 2: .8, 3: 1}[d]
    els = ring(d, cz, r0, r, w, '#a') + ring(d, cz, r0 - {1: .7, 2: 1.1, 3: 1.5}[d], r0 + .1, w * .84, '#r')
    if lugs == 'blocks': els += around_rim(cz, r, w, size, .5, '#a', (0, 22.5, 45, -22.5))
    if lugs == 'v':  # as duas metades desencontradas, como a banda de um trator
        els += around_rim(cz, r, w, size * .8, .9, '#a', (0, 45), -1.04, .08) + around_rim(cz, r, w, size * .8, .9, '#a', (22.5, -22.5), -.08, 1.04)
    if lugs == 'plates': els += around_rim(cz, r, w, size * 1.3, .5, '#p', (0, 45), -1.06, 1.06) + around_rim(cz, r, w, size, .4, '#a', (22.5, -22.5))
    q = r0 - .4
    if center == 'spokes': els += spokes(cz - w * .1, q, {1: .8, 2: 1.8, 3: 2.6}[d], max(1.4, w * .3), '#d')
    if center == 'thin': els += spokes(cz - w * .1, q, .45, max(1, w * .3), '#d', (0, 45, 22.5, -22.5))
    if center == 'disc': els += (wheel('z', (8, 7, cz - w * .12), q, w * .4, '#d') if q <= 8 else split_rim(8, 7, cz - w * .12, 4, q, w * .4, '#d'))
    hub = {1: 1.8, 2: 3, 3: 4.6}[d]; els += wheel('z', (8, 7, cz), hub, w * .9, '#h')
    n = 'wheel_' + name + '_tire'; part(n, {'a': body, 'r': rim, 'd': disc, 'h': s_brass, 'p': s_steel}, els); TIRES[name + '_tire'] = (n, {1: .82, 2: .44, 3: .31}[d])
tire('metal', 1, 4, track, s_dark, s_steel, .8, 'blocks')
tire('solid_rubber', 1, 5, solid, s_steel, DISC['cream'], .62, None, 'disc')
tire('reinforced', 2, 8, ply, s_dark, DISC['yellow'], .6, 'blocks', 'disc')
tire('forklift', 1, 7, slick, s_dark, DISC['orange'], .66, None, 'disc')
tire('road', 1, 5, grooved, s_steel, DISC['grey'], .7)
tire('sport', 1, 7, slick, s_brass, DISC['red'], .8)
tire('high_speed', 1, 5, slick, s_steel, s_steel, .84, None, 'thin')
tire('off_road', 2, 9, muddy, s_dark, DISC['dark'], .56, 'blocks')
tire('farm_narrow', 2, 5, muddy, s_steel, DISC['red'], .74, 'v')
tire('farm_wide', 2, 13, muddy, s_steel, DISC['green'], .64, 'v')
tire('deep_tread', 3, 11, muddy, s_steel, DISC['teal'], .66, 'v')
tire('heavy_farm', 3, 15, muddy, s_steel, DISC['blue'], .6, 'v')
tire('quarry', 3, 15, tread, s_dark, DISC['yellow'], .56, 'blocks', 'disc')
tire('armored', 3, 15, ply, s_dark, DISC['dark'], .56, 'plates', 'disc')
tire('extreme', 3, 15, tread, s_brass, DISC['orange'], .5, 'blocks', 'disc'); TIRES['extreme_tire'] = (TIRES['extreme_tire'][0], .34)
