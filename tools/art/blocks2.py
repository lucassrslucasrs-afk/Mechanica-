"""Transporte, armazenamento, gestao e maquinas grandes."""
from blocks import *

# ---------- transporte (norte = para onde anda) ----------
RAIL = [box((0, 0, 0), (1.6, 5, 16), '#s'), box((14.4, 0, 0), (16, 5, 16), '#s')]
BED = [box((1.6, 1, 0), (14.4, 3.8, 16), '#b', up='#b')]
part('belt_slat', {'a': tex('belt_slat', Tex(fill=BRASS[1]).grain(BRASS, 71, .3))}, [box((2, 3.6, 0), (14, 4.15, .9), '#a')])
for name, z in (('front', 2), ('back', 14)):
    part('belt_roller_' + name, {'a': s_dark, 'e': s_brass}, [box((.2, 1.6, z - .9), (15.8, 3.4, z + .9), '#a', east='#e', west='#e'), box((.21, 1.6, z - .9), (15.79, 3.4, z + .9), '#a', rot=('x', 45, (8, 2.5, z)), east='#e', west='#e')])
CONV = [('belt_slat', (0, 0, z)) for z in (0, 4, 8, 12)] + ['belt_roller_front', 'belt_roller_back']
model('conveyor', {'s': slate, 'b': belt}, RAIL + BED); PARTS_OF['conveyor'] = CONV
model('item_elevator', {'s': slate, 'b': belt, 'g': s_brass}, [box((0, 0, 0), (2, 16, 2), '#s'), box((14, 0, 0), (16, 16, 2), '#s'), box((0, 0, 12), (2, 16, 16), '#s'), box((14, 0, 12), (16, 16, 16), '#s'), box((2, 0, 13), (14, 16, 14.6), '#b'), box((2, 0, 14.6), (14, 16, 16), '#s'), box((0, 7, 2), (1.4, 9, 12), '#g'), box((14.6, 7, 2), (16, 9, 12), '#g')])
part('lift_bucket', {'a': s_copper}, [box((3, 0, 10), (13, .8, 13), '#a'), box((3, .8, 10), (13, 2, 10.7), '#a')]); PARTS_OF['item_elevator'] = ['lift_bucket', ('lift_bucket', (0, 8, 0))]
model('item_chute', {'a': copper, 's': s_dark, 'r': s_copper}, [box((1, 0, 1), (15, 16, 2.4), '#a', south='#s'), box((1, 0, 13.6), (15, 16, 15), '#a', north='#s'), box((1, 0, 2.4), (2.4, 16, 13.6), '#a', east='#s'), box((13.6, 0, 2.4), (15, 16, 13.6), '#a', west='#s'),
    box((.4, 13, .4), (15.6, 15, 1), '#r'), box((.4, 13, 15), (15.6, 15, 15.6), '#r'), box((.4, 13, 1), (1, 15, 15), '#r'), box((15, 13, 1), (15.6, 15, 15), '#r')])
def arch(t): return [box((0, 5, 5), (2, 14, 11), t), box((14, 5, 5), (16, 14, 11), t), box((0, 14, 5), (16, 16, 11), t)]
so = panel(BRASS, 72); so.rect(3, 4, 12, 9, DARK[0]).frame(2, 3, 13, 10, BRASS[0], BRASS[4]); [so.px(x, y, c) for x, y, c in ((4, 6, RED[3]), (5, 6, RED[3]), (7, 6, GLOW[3]), (8, 6, GLOW[3]), (10, 6, BLUE[4]), (11, 6, BLUE[4]), (4, 7, RED[2]), (5, 7, RED[2]), (7, 7, GLOW[2]), (8, 7, GLOW[2]), (10, 7, BLUE[3]), (11, 7, BLUE[3]))]
model('sorter', {'s': slate, 'b': belt, 'a': brass, 'f': tex('sorter_front', so)}, RAIL + BED + arch('#a')[:2] + [box((0, 12, 5), (16, 16, 11), '#a', north={'texture': '#f', 'uv': [0, 3, 16, 11]}, south={'texture': '#f', 'uv': [0, 3, 16, 11]})]); PARTS_OF['sorter'] = CONV
model('splitter', {'s': slate, 'b': belt, 'a': orange, 'w': s_steel}, RAIL + BED + arch('#a')); PARTS_OF['splitter'] = CONV + ['splitter_vane']
part('splitter_vane', {'a': s_steel, 'h': s_brass}, [box((7.3, 5, 3.5), (8.7, 8.5, 9.5), '#a'), box((7, 4.8, 7), (9, 14, 9), '#h')])
# carregador e expedidor: norte = destino, sul = origem
def arm_base(c): return [box((3, 3, 2), (13, 13, 14), c), box((2, 2, 13), (14, 14, 16), '#d'), box((4, 4, 0), (12, 12, 2), '#d')]
model('item_loader', {'a': green, 'd': slate, 'b': s_brass}, arm_base('#a')); PARTS_OF['item_loader'] = ['loader_piston']
part('loader_piston', {'a': s_steel, 'b': brass}, [box((7, 13, 5), (9, 14.6, 11), '#a'), box((5.6, 13, 3.4), (10.4, 15.4, 5.6), '#b')])
model('dispatcher', {'a': purple, 'd': slate, 'b': s_brass, 'l': s_copper}, arm_base('#a') + [box((1, 6, 6), (3, 10, 10), '#l'), box((13, 6, 6), (15, 10, 10), '#l')]); PARTS_OF['dispatcher'] = ['dispatch_dial', 'loader_piston']
part('dispatch_dial', {'a': s_brass}, wheel('y', (8, 13.4, 11.4), 2.2, 1.2, '#a', teeth=8, tooth=.5))
sp = panel(CREAM, 73); sp.rect(3, 3, 12, 12, CREAM[4]).frame(2, 2, 13, 13, WOOD[2], WOOD[0]); [sp.rect(4, y, 4 + w, y, WOOD[1]) for y, w in ((5, 6), (7, 4), (9, 7))]; [sp.px(10, y, RED[2]) for y in (5, 9)]
model('supply_post', {'a': cream, 'f': tex('supply_post_front', sp), 'w': timber, 'r': red}, [box((2, 2, 12), (14, 14, 16), '#w'), box((6, 6, 4), (10, 10, 12), '#w'), box((2, 2, 2), (14, 14, 4), '#a', north='#f'), box((13, 13, 3), (14, 16, 4), '#w'), box((9, 14, 3.2), (13, 16, 3.8), '#r')])

# ---------- armazenamento ----------
def fillbar(t, n, y0, y1, x0, x1, vertical, r):
    if vertical:
        hgt = round((y1 - y0 + 1) * n / 8)
        for y in range(y1 - hgt + 1, y1 + 1): t.rect(x0, y, x1, y, r[3] if y == y1 - hgt + 1 else r[2])
    else:
        w = round((x1 - x0 + 1) * n / 8)
        if w: t.rect(x0, y0, x0 + w - 1, y1, r[2]).rect(x0, y0, x0 + w - 1, y0, r[3])
    return t
cs = panel(BLUE, 74, rivets=False, grain=.1)
for x in range(2, 14): cs.rect(x, 2, x, 13, BLUE[[1, 2, 3, 2][x % 4]])
c_side = tex('container_side', cs)
for n in range(9):
    t = Tex(); t.im.paste(cs.im); t.rect(7, 2, 8, 13, BLUE[0]); t.rect(5, 3, 5, 12, STEEL[3]); t.rect(10, 3, 10, 12, STEEL[3]); t.rect(5, 8, 6, 8, STEEL[1]); t.rect(9, 8, 10, 8, STEEL[1])
    t.rect(2, 12, 13, 13, DARK[0]); fillbar(t, n, 12, 13, 2, 13, False, FIRE if n == 8 else GLOW)
    model(f'container_{n}', {'a': c_side, 'f': tex(f'container_front_{n}', t), 'e': steel, 'k': s_slate}, [box((1, 1, 1), (15, 15, 15), '#a', north='#f')] + [box((x, 0, z), (x + 2, 16, z + 2), '#e') for x in (0, 14) for z in (0, 14)] + [box((2, y, z), (14, y + 2, z + 2), '#e') for y in (0, 14) for z in (0, 14)] + [box((x, y, 2), (x + 2, y + 2, 14), '#e') for x in (0, 14) for y in (0, 14)])
    t = planks(WOOD, 75); t.rect(3, 3, 12, 11, DARK[0]).frame(2, 2, 13, 12, WOOD[4], WOOD[0]); t.rect(3, 14, 12, 14, DARK[0]); fillbar(t, n, 14, 14, 3, 12, False, FIRE if n == 8 else GLOW)
    model(f'storage_bin_{n}', {'a': timber, 'u': timber_up, 'f': tex(f'storage_bin_front_{n}', t), 'i': s_dark, 'c': s_copper}, [box((0, 0, 1), (16, 16, 16), '#a', north={'texture': '#f'}), box((0, 0, 0), (2, 16, 1), '#u'), box((14, 0, 0), (16, 16, 1), '#u'), box((2, 14, 0), (14, 16, 1), '#a'), box((2, 0, 0), (14, 1.2, 1), '#a')] + [box((x, y, -.2), (x + 2.2, y + 2.2, .2), '#c') for x in (-.1, 13.9) for y in (-.1, 13.9)])
    lv = 1.2 + 13.4 * n / 8; els = [box((0, 0, 0), (16, 2, 16), '#a'), box((0, 14, 0), (16, 16, 16), '#a')] + [box((x, 2, z), (x + 2, 14, z + 2), '#r') for x in (0, 14) for z in (0, 14)]
    els += [box((2, 2, .6), (14, 14, 1), '#g'), box((2, 2, 15), (14, 14, 15.4), '#g'), box((.6, 2, 2), (1, 14, 14), '#g'), box((15, 2, 2), (15.4, 14, 14), '#g')]
    if n: els.append(box((1.4, 2, 1.4), (14.6, round(max(2.6, min(13.9, 2 + 11.9 * n / 8)), 2), 14.6), '#w'))
    model(f'storage_tank_{n}', {'a': copper, 'r': s_copper, 'g': glass, 'w': tex('tank_water', Tex(fill=WATER[2]).grain(WATER, 76, .35))}, els)
wh = planks(WOOD, 77, across=False); wh.rect(2, 2, 13, 13, DARK[0])
for y in (6, 10): wh.rect(2, y, 13, y, WOOD[3])
for x, y, w, c in ((3, 3, 3, BLUE), (8, 4, 2, RED), (11, 3, 2, CREAM), (3, 8, 2, GREEN), (6, 7, 4, ORANGE), (11, 8, 2, BLUE), (3, 11, 4, CREAM), (9, 11, 3, PURPLE)):
    hh = {3: 3, 4: 2, 7: 3, 8: 2, 11: 3}[y]; wh.rect(x, y, x + w - 1, y + hh - 1, c[2]).rect(x, y, x + w - 1, y, c[3])
model('warehouse', {'a': tex('warehouse_side', wh), 'r': red, 'b': s_brass, 'u': timber_up}, [box((1, 0, 1), (15, 13, 15), '#a', up='#u', down='#u')] + [box((x, 0, z), (x + 2, 13, z + 2), '#u') for x in (0, 14) for z in (0, 14)] + [box((-.5, 13, -.5), (16.5, 14.5, 16.5), '#r'), box((2.5, 14.5, 2.5), (13.5, 16, 13.5), '#r'), box((7, 13, -1), (9, 15, -.4), '#b')])
ds = Tex(fill=CREAM[3]).grain(CREAM, 78, .2).frame(0, 0, 15, 15, CREAM[4], CREAM[1]); ds.rect(2, 2, 13, 9, (18, 30, 28)).frame(1, 1, 14, 10, WOOD[1], WOOD[3])
for x, hh, c in ((3, 3, GLOW), (5, 5, GLOW), (7, 4, YELLOW), (9, 6, GLOW), (11, 2, FIRE)): ds.rect(x, 9 - hh, x + 1, 8, c[3])
[ds.rect(2, y, 2 + w, y, WOOD[2]) for y, w in ((12, 8), (14, 5))]; ds.rect(12, 12, 13, 13, RED[2])
model('production_desk', {'a': timber, 'u': timber_up, 'f': tex('production_desk_top', ds), 'b': s_brass, 'd': s_dark}, [box((1, 0, 2), (4, 10, 15), '#u'), box((12, 0, 2), (15, 10, 15), '#u'), box((4, 3, 12), (12, 10, 14), '#a'), box((0, 10, 1), (16, 12, 16), '#a'),
    box((1, 12.4, 3), (15, 13.4, 14), '#a', rot=('x', -22.5, (8, 12.4, 3)), up={'texture': '#f', 'uv': [0, 0, 16, 16], 'rotation': 180}), box((12.2, 12, 1.4), (14, 14, 2.8), '#b'), box((12.6, 5, 1.8), (14.4, 6, 2.2), '#b')])

part('cast_metal', {'a': tex('cast_metal', Tex(fill=(225, 225, 225)).grain([(205,) * 3, (215,) * 3, 0, (238,) * 3, (248,) * 3], 79, .5))}, [box((2, 0, 2), (14, .1, 14), {'texture': '#a', 'tintindex': 0}, skip=('down', 'north', 'south', 'east', 'west'))])
# ---------- maquinas grandes ----------
def core(r, seed, trim):
    t = panel(r, seed); t.frame(2, 2, 13, 13, trim[1], trim[3]); return t
ec = core(SLATE, 81, COPPER); ec.disc(7.5, 7.5, 5, COPPER[1]).disc(7.5, 7.5, 4.3, DARK[0]); [ec.rect(4, y, 11, y, SLATE[1]) for y in (5, 8, 11)]
T['engine_core_front'] = ec
def ecg(k):
    t = Tex(); t.im.paste(ec.im); e = embers(k)
    for y in range(3, 13):
        for x in range(3, 13):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 18.5 and y not in (5, 8, 11): t.px(x, y, e.im.getpixel((x, min(15, y + 3))))
    return t
T['engine_core_front_on'] = frames(ecg, 4); ANIM['engine_core_front_on'] = 3
FR = [box((x, 0, z), (x + 2, 16, z + 2), '#t') for x in (0, 14) for z in (0, 14)] + [box((2, y, z), (14, y + 2, z + 2), '#t') for y in (0, 14) for z in (0, 14)] + [box((x, y, 2), (x + 2, y + 2, 14), '#t') for x in (0, 14) for y in (0, 14)]
machine('engine_core', {'a': slate, 't': copper, 'f': K + 'engine_core_front'}, FR + [box((1, 1, 1), (15, 15, 15), '#a', north='#f')], [], on={'f': K + 'engine_core_front_on'})
machine('processor_core', {'a': slate, 't': brass, 'd': dark}, FR + [box((1, 1, 3), (15, 15, 15), '#a', north='#d')], ['core_gear_big', 'core_gear_small'])
part('core_gear_big', {'a': s_brass, 'h': s_dark}, wheel('z', (6.2, 7, 2), 3, 1.4, '#a', teeth=8, tooth=1, hub='#h', hubr=.9, depth=2))
part('core_gear_small', {'a': s_copper, 'h': s_dark}, wheel('z', (11.6, 10.2, 2), 1.8, 1.4, '#a', teeth=8, tooth=.8, hub='#h', hubr=.6, depth=2))
def module(name, textures, els): model(name, dict({'t': slate}, **textures), FR + els)
gx = Tex(fill=SLATE[1]).grain(SLATE, 82, .2)
for i in range(16):
    for d in (-1, 0, 1): gx.px(i, i + d, SLATE[3 if d < 0 else 2]); gx.px(i, 15 - i + d, SLATE[3 if d < 0 else 2])
module('casing_module', {'a': tex('girder', gx)}, [box((1, 1, 1), (15, 15, 15), '#a')])
bm = panel(SLATE, 83); bm.rect(3, 3, 12, 12, DARK[0]); [bm.rect(3, y, 12, y, FIRE[1 + (y // 3) % 3]) for y in (4, 7, 10)]; [bm.rect(x, 3, x, 12, SLATE[1]) for x in (5, 8, 11)]
module('burner_module', {'t': orange, 'a': tex('burner_grate', bm), 'c': copper}, [box((1, 1, 1), (15, 15, 15), '#a'), box((5, 15, 5), (11, 16, 11), '#c')])
ti = Tex(fill=DARK[0]).ring(7.5, 7.5, 6.6, 8.2, STEEL)
for x in range(16):
    for y in range(16):
        if (x - 7.5) ** 2 + (y - 7.5) ** 2 > 60: ti.px(x, y, SLATE[2])
module('turbine_module', {'t': steel, 'a': tex('turbine_well', ti)}, [box((2, 2, 2), (14, 14, 14), '#a')])
part('turbine_rotor', {'a': s_steel, 'h': brass}, [box((7 - 5.4, 7.2, .6), (9 + 5.4, 8.8, 1.8), '#a', rot=('z', q, (8, 8, 8))) for q in (0, 45, -45)] + [box((7.2, 7 - 5.4, .62), (8.8, 9 + 5.4, 1.78), '#a')] + [box((6.4, 6.4, .2), (9.6, 9.6, 2), '#h'), box((6.4, 6.4, .22), (9.6, 9.6, 1.98), '#h', rot=('z', 45, (8, 8, 1)))])
co = Tex(fill=BLUE[2])
for y in range(16): co.rect(0, y, 15, y, [BLUE[4], BLUE[3], BLUE[1], DARK[0]][y % 4])
module('cooling_module', {'t': blue, 'a': tex('cooling_fins', co), 'p': s_copper}, [box((1, 1, 1), (15, 15, 15), '#a', up='#t', down='#t'), box((.4, 4, 7), (15.6, 5.4, 9), '#p'), box((.4, 10.6, 7), (15.6, 12, 9), '#p'), box((7, 4, .4), (9, 5.4, 15.6), '#p'), box((7, 10.6, .4), (9, 12, 15.6), '#p')])
be = panel(BRASS, 84); be.disc(7.5, 7.5, 5.6, DARK[1]).ring(7.5, 7.5, 4.4, 5.8, STEEL).disc(7.5, 7.5, 2.4, STEEL[2]).ring(7.5, 7.5, 1.6, 2.6, STEEL)
import math
for k in range(8): be.px(round(7.5 + 3.5 * math.cos(k * math.pi / 4)), round(7.5 + 3.5 * math.sin(k * math.pi / 4)), STEEL[4])
module('bearing_module', {'t': brass, 'a': tex('ball_bearing', be)}, [box((1, 1, 1), (15, 15, 15), '#a')])
module('drive_module', {'t': red, 'a': dark}, [box((2, 2, 2), (14, 14, 14), '#a')])
part('drive_gear', {'a': s_brass, 'h': s_dark}, wheel('z', (8, 8, 1.2), 4, 1.2, '#a', teeth=8, tooth=1.4, hub='#h', hubr=1.3, depth=1.6))

PARTS_OF['turbine_module'] = ['turbine_rotor']; PARTS_OF['drive_module'] = ['drive_gear']
