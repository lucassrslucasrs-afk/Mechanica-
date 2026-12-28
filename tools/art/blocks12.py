"""Esteiras: rodas, elos e a estrutura delas."""
from blocks11 import *

# ---------- rodas: raio 7 no meio do bloco; o jogo as pe na altura e no tamanho certos ----------
def pair(r, t, teeth=0, tooth=1.0, w=2.0): return wheel('z', (8, 8, 5.6), r, w, t, teeth=teeth, tooth=tooth) + wheel('z', (8, 8, 10.4), r, w, t, teeth=teeth, tooth=tooth)
hubs = lambda r, t: wheel('z', (8, 8, 8), r, 7.6, t)
bolts = lambda t, d: [box((8 - .6 + x, 8 - .6 + y, 4.2), (8 + .6 + x, 8 + .6 + y, 11.8), t) for x, y in ((d, 0), (-d, 0), (0, d), (0, -d))]
road_wheel = panel(SLATE, 601, rivets=False); road_wheel.ring(7.5, 7.5, 4.6, 7.6, DARK).disc(7.5, 7.5, 1.6, STEEL[3])
road_wheel = tex('track_wheel_rubber', road_wheel)
guide = panel(STEEL, 602, rivets=False); guide.ring(7.5, 7.5, 5.4, 7.6, SLATE).ring(7.5, 7.5, 2.6, 3.6, SLATE)
guide = tex('track_wheel_guide', guide)
part('track_sprocket_wheel', {'t': s_steel, 'h': s_copper, 'b': s_brass}, pair(6.2, '#t', teeth=8, tooth=1.1) + hubs(3, '#h') + bolts('#b', 4.2))
part('track_idler_wheel', {'t': guide, 'h': s_slate, 'b': s_brass}, pair(7, '#t') + hubs(2.4, '#h') + bolts('#b', 4))
part('track_tensioner_wheel', {'t': guide, 'h': yellow, 'b': red}, pair(7, '#t') + hubs(3, '#h') + bolts('#b', 4.4))
part('track_roller_wheel', {'t': road_wheel, 'h': s_steel}, pair(7, '#t') + hubs(2.2, '#h'))
part('track_carrier_wheel', {'t': s_slate, 'h': s_brass}, pair(7, '#t', w=3) + wheel('z', (8, 8, 8), 4, 10, '#h'))

# ---------- bracos, do meio ao alto do bloco: esticam com a suspensao ----------
part('track_arm', {'g': girder, 's': s_dark}, [box((6, 8, 12.4), (10, 16, 14.8), '#g'), box((6.6, 7, 9), (9.4, 9, 15), '#s')])
part('track_spring', {'r': red, 's': s_steel, 'd': s_dark}, [box((7.2, 8, 13), (8.8, 16, 14.6), '#s'), box((6.6, 7, 9), (9.4, 9, 15), '#d')] + [box((5.8, y, 11.6), (10.2, y + .8, 16), '#r', rot=('x', 22.5, (8, y, 13.8))) for y in (9.6, 11.2, 12.8, 14.4)])

# ---------- suportes: presos no veiculo ----------
def holder(name, els, tex_, particle, shows): model(name, dict({'d': s_dark, 's': s_steel}, **tex_), els, particle); PARTS_OF[name] = shows
case = tex('track_drive_case', (lambda t: t.ring(7.5, 7.5, 2, 5, STEEL).disc(7.5, 7.5, 2, DARK[0]))(panel(ORANGE, 603)))
holder('track_sprocket', [box((3, 1, 12.6), (13, 13, 16), '#c', south='#c'), box((4.4, -1, 12.8), (11.6, 1, 15.6), '#s'), box((5, 13, 11.4), (11, 16, 16), '#d')], {'c': case}, case, ['track_sprocket_wheel'])
holder('track_idler', [box((5.6, 1, 13), (10.4, 16, 15.4), '#g'), box((4, 14, 11.4), (12, 16, 16), '#d'), box((6.4, 5, 11.6), (9.6, 9, 13.4), '#s')], {'g': girder}, girder, ['track_idler_wheel'])
holder('track_tensioner', [box((5.6, 1, 13), (10.4, 14, 15.4), '#y'), box((4, 14, 11.4), (12, 16, 16), '#d'), box((6.4, 5, 11.6), (9.6, 9, 13.4), '#s'), box((10.4, 9.6, 13.4), (15.6, 11.6, 15.4), '#r'), box((0.4, 9.6, 13.4), (5.6, 11.6, 15.4), '#r')], {'y': yellow, 'r': s_copper}, yellow, ['track_tensioner_wheel'])
top = lambda t: [box((3, 14.4, 11.4), (13, 16, 16), t)]
holder('track_roller', top('#d') + [box((3, 13.4, 14.4), (13, 14.4, 16), '#s')], {}, s_dark, ['track_roller_wheel', 'track_arm'])
holder('sprung_track_roller', top('#r') + [box((4, 9, 15.2), (12, 14.4, 16), '#d')], {'r': red}, red, ['track_roller_wheel', 'track_spring'])
holder('track_carrier', top('#b') + [box((6.6, 10, 12.4), (9.4, 14.4, 16), '#b')], {'b': brass}, brass, ['track_carrier_wheel', 'track_arm'])
beam = tex('track_frame', (lambda t: [t.rect(0, y, 15, y + 1, SLATE[4 if y < 8 else 0]) for y in (0, 14)] and [t.px(x, y, STEEL[4]) for x in (2, 6, 9, 13) for y in (3, 12)] and t)(panel(SLATE, 604, rivets=False)))
cross = tex('track_frame_side', (lambda t: [t.rect(x, 2 + x * 12 // 16, x + 1, 4 + x * 12 // 16, DARK[1]).rect(x, 13 - x * 12 // 16, x + 1, 15 - x * 12 // 16, DARK[1]) for x in range(0, 15)] and t.frame(0, 0, 15, 15, YELLOW[2], YELLOW[0]))(panel(SLATE, 605, rivets=False)))
model('track_frame', {'a': beam, 'c': cross}, [box((0, 2, 0), (16, 14, 16), '#c', up='#a', down='#a')], beam); PARTS_OF['track_frame'] = []

# ---------- elos: a face de fora fica no meio do bloco, com a garra para baixo ----------
def link(name, width, ramp, seed, grouser, plate=1.2, horn=True, pad=None):
    body = Tex(fill=ramp[2]).grain(ramp, seed, .3); body.rect(0, 0, 15, 1, ramp[4]).rect(0, 14, 15, 15, ramp[0]).rect(0, 7, 15, 7, ramp[1])
    t = {'a': tex('link_' + name, body), 'p': s_steel}
    lo, hi = 8 - width / 2, 8 + width / 2
    els = [box((6.2, 8, lo), (9.8, 8 + plate, hi), '#a'), box((5.6, 8.3, lo + .3), (6.2, 9.0, hi - .3), '#p')] + grouser(lo, hi)
    if horn: els.append(box((7.3, 8 + plate, 7.4), (8.7, 11, 8.6), '#p'))
    if pad: t['r'] = pad
    part('link_' + name + '_track', t, els)
bar_ = lambda h, w=1.2, t='#a': (lambda lo, hi: [box((8 - w / 2, 8 - h, lo), (8 + w / 2, 8, hi), t)])
blocks_ = lambda h, n, t='#a': (lambda lo, hi: [box((6.8 + .8 * (k % 2), 8 - h, lo + (hi - lo) * k / n), (8.4 + .8 * (k % 2), 8, lo + (hi - lo) * (k + .8) / n), t) for k in range(n)])
rub = tex('link_pad', Tex(fill=DARK[2]).grain(DARK, 611, .4))
link('light_rubber', 6, DARK, 612, blocks_(.5, 3), plate=1.0, horn=False)
link('reinforced_rubber', 8, DARK, 613, blocks_(.7, 4), plate=1.4)
link('steel', 8, STEEL, 614, bar_(.6))
link('heavy_steel', 10, SLATE, 615, lambda lo, hi: bar_(.8, 1)(lo, hi) + [box((6.2, 7.5, lo), (6.9, 8, hi), '#a')], plate=1.6)
link('mining', 12, YELLOW, 616, lambda lo, hi: bar_(.9, 1.8, '#p')(lo, hi), plate=1.8)
link('wide', 15, STEEL, 617, bar_(.7), plate=1.0)
link('narrow', 5, STEEL, 618, bar_(.4, 1), plate=1.0, horn=False)
link('modular', 10, TEAL, 619, lambda lo, hi: [box((6.5, 7.3, lo + .4), (9.5, 8, lo + 4.6), '#r'), box((6.5, 7.3, hi - 4.6), (9.5, 8, hi - .4), '#r')], pad=rub)
link('high_grip', 10, RED, 620, lambda lo, hi: [box((7.5, 6.6, lo), (8.5, 8, hi), '#p')], plate=1.2)

# ---------- itens ----------
def belt_item(ramp, spikes, thick=2):
    t = Tex()
    for x in range(1, 15):
        for y in range(3, 13):
            dx = max(0, 4.6 - x, x - 10.4); d = ((dx) ** 2 + (y - 7.5) ** 2) ** .5
            if 4.9 - thick < d <= 4.9: t.px(x, y, ramp[4 if y < 5 else 3 if y < 8 else 1])
    for x in range(2, 14, 2): t.px(x, 3, ramp[0]); t.px(x, 12, ramp[0])
    if spikes:
        for x in range(2, 14, 3): t.px(x, 2, spikes); t.px(x, 13, spikes)
        for y in (6, 9): t.px(0, y, spikes); t.px(15, y, spikes)
    for x in (4, 11): t.disc(x, 7.5, 1.6, STEEL[3]); t.px(x, 7, DARK[1])
    return t
for n, ramp, spikes, thick in (('light_rubber', DARK, None, 1), ('reinforced_rubber', DARK, DARK[2], 2), ('steel', STEEL, STEEL[1], 1.6), ('heavy_steel', SLATE, SLATE[1], 2.6), ('mining', YELLOW, DARK[1], 2.6), ('wide', STEEL, None, 2.8), ('narrow', STEEL, None, 1), ('modular', TEAL, DARK[1], 2), ('high_grip', RED, STEEL[4], 1.8)):
    ITEMS[n + '_track'] = belt_item(ramp, spikes, thick)
t = Tex(); t.rect(2, 5, 13, 10, STEEL[2]).rect(2, 5, 13, 5, STEEL[4]).rect(2, 10, 13, 10, STEEL[0]).rect(6, 3, 9, 4, STEEL[3]).rect(1, 6, 1, 9, SLATE[1]).rect(14, 6, 14, 9, SLATE[1]).rect(4, 7, 5, 8, DARK[0]).rect(10, 7, 11, 8, DARK[0]).rect(7, 11, 8, 12, STEEL[1]); ITEMS['track_link'] = t
t = Tex(); [t.rect(3 + k, 12 - k, 4 + k, 13 - k, STEEL[4 if k % 3 == 0 else 2]) for k in range(9)]; t.rect(11, 2, 14, 5, STEEL[3]).rect(11, 2, 14, 2, STEEL[4]).rect(14, 3, 14, 5, STEEL[1]).rect(2, 13, 3, 14, BRASS[2]); ITEMS['track_pin'] = t

# ---------- diferencial para esteiras ----------
pumpkin('track_differential', tex('diff_orange', (lambda t: t.rect(0, 7, 15, 8, DARK[1]))(panel(ORANGE, 630))), 5.6, [box((2.6, 13, 4), (6.4, 15.6, 12), '#g'), box((9.6, 13, 4), (13.4, 15.6, 12), '#g'), box((6.4, 14, 6.4), (9.6, 16, 9.6), '#b')], {'g': s_dark})
