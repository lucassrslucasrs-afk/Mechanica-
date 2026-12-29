"""Acabamentos de veiculo e a oficina. A frente e o norte (z = 0); '#a' e o que se pinta."""
from blocks14 import *
import copy
EXTRA_LOOKS = set()
paint = B['car_body'][0]['a']; pane = B['windshield'][0]['g']

plain_steel = tex('trim_steel', panel(STEEL, 901, rivets=False)); plain_wood = tex('trim_wood', planks(WOOD, 902))
mesh = Tex(fill=DARK[1])
for x in range(0, 16, 4): mesh.rect(x, 0, x, 15, DARK[4])
for y in range(0, 16, 4): mesh.rect(0, y, 15, y, DARK[3])
mesh = tex('grille_mesh', mesh)
glow = Tex(fill=DARK[2]); [glow.disc(x, y, 1.6, GREEN[4]).px(x, y, DARK[0]) for x, y in ((3, 4), (8, 4), (13, 4))]; glow.rect(2, 9, 13, 12, TEAL[1]).rect(2, 9, 7, 12, TEAL[3]).rect(2, 9, 13, 9, DARK[0]); glow = tex('dashboard_dials', glow)
rail = lambda x, z, y0=0, y1=16, w=1.2, t='#a': box((x - w, y0, z - w), (x + w, y1, z + w), t)
TRIM = {
 'bumper': [box((0, 4, 8), (16, 11, 11), '#a'), box((0, 6, 7), (16, 9, 8), '#s'), box((2, 5, 11), (5, 10, 16), '#d'), box((11, 5, 11), (14, 10, 16), '#d'), box((1, 3, 7.4), (3, 12, 8.4), '#d'), box((13, 3, 7.4), (15, 12, 8.4), '#d')],
 'fender': [box((0, 13, 1), (16, 15.4, 15), '#a'), box((0, 8, 0), (16, 14, 1.8), '#a'), box((0, 8, 14.2), (16, 14, 16), '#a'), box((0, 15.4, 3), (16, 16, 13), '#a'), box((0, 7, .3), (16, 8, 1.5), '#d'), box((0, 7, 14.5), (16, 8, 15.7), '#d')],
 'hood': [box((0, 0, 1), (1.2, 8, 16), '#a'), box((14.8, 0, 1), (16, 8, 16), '#a'), box((0, 7, 0), (16, 9, 16), '#a'), box((3, 9, 3), (13, 10.4, 16), '#a'), box((4.4, 10.2, 8), (7, 11, 14), '#d'), box((9, 10.2, 8), (11.6, 11, 14), '#d')],
 'grille': [box((1.5, 1.5, 11.6), (14.5, 14.5, 12.4), '#m'), box((0, 0, 10.4), (16, 1.8, 14), '#a'), box((0, 14.2, 10.4), (16, 16, 14), '#a'), box((0, 1.8, 10.4), (1.8, 14.2, 14), '#a'), box((14.2, 1.8, 10.4), (16, 14.2, 14), '#a')] + [box((1.8, y, 10.8), (14.2, y + 1, 11.6), '#s') for y in (4, 7.5, 11)] + [box((3, 5, 14), (13, 11, 16), '#d')],
 'cab_door': [box((0, 0, 13.4), (16, 8, 15.6), '#a'), box((0, 8, 13.4), (1.8, 14.4, 15.6), '#a'), box((14.2, 8, 13.4), (16, 14.4, 15.6), '#a'), box((0, 14.4, 13.4), (16, 16, 15.6), '#a'), box((1.8, 8, 14.2), (14.2, 14.4, 14.8), '#g'), box((11, 5.6, 12.6), (14.4, 6.8, 13.4), '#s'), box((-.2, 2, 13), (1, 4, 16), '#d'), box((-.2, 11, 13), (1, 13, 16), '#d')],
 'side_ladder': [box((1.4, 0, 12.6), (3.4, 16, 15), '#a'), box((12.6, 0, 12.6), (14.6, 16, 15), '#a')] + [box((3.4, y, 13), (12.6, y + 1.4, 14.6), '#s') for y in (1.4, 5.4, 9.4, 13.4)] + [box((1.8, y, 15), (3, y + 2, 16), '#d') for y in (3, 11)] + [box((13, y, 15), (14.2, y + 2, 16), '#d') for y in (3, 11)],
 'roll_bar': [rail(1.6, 8), rail(14.4, 8), box((2.8, 13.4, 6.8), (13.2, 16, 9.2), '#a'), box((2.8, 6.4, 7.2), (13.2, 8, 8.8), '#a'), box((0, 0, 5.4), (3.4, 1.2, 10.6), '#d'), box((12.6, 0, 5.4), (16, 1.2, 10.6), '#d')],
 'roof_rack': [box((x, 1.6, 0), (x + 1.4, 3, 16), '#a') for x in (0, 4.8, 9.8, 14.6)] + [box((0, 3, z), (16, 4.2, z + 1.2), '#s') for z in (.4, 7.4, 14.4)] + [box((0, 4.2, .4), (.9, 6, 15.6), '#a'), box((15.1, 4.2, .4), (16, 6, 15.6), '#a')] + [box((x, 0, z), (x + 1.6, 1.6, z + 1.6), '#d') for x in (1.4, 13) for z in (1.4, 13)],
 'body_bracket': [box((6.6, 1.6, 6.6), (9.4, 14.4, 9.4), '#a'), box((5, 0, 5), (11, 1.6, 11), '#d'), box((5, 14.4, 5), (11, 16, 11), '#d')] + [box((x, y, z), (x + 1, y + .5, z + 1), '#s') for x in (5.4, 9.6) for z in (5.4, 9.6) for y in (1.6, 13.9)],
 'dashboard': [box((0, 6, 9), (16, 12, 16), '#a'), box((0, 12, 10.4), (16, 13.6, 16), '#a'), box((1, 6.6, 8.6), (15, 11.4, 9), '#o', north={'texture': '#o', 'uv': [0, 0, 16, 16]}), box((2, 4, 11), (4, 6, 16), '#d'), box((12, 4, 11), (14, 6, 16), '#d')],
}
for n, els in TRIM.items():
    for end, skin_ in (('', paint), ('_steel', plain_steel), ('_wood', plain_wood)):
        e = copy.deepcopy(els)
        model(n + end, {'a': skin_, 's': s_steel, 'd': s_dark, 'm': mesh, 'g': pane, 'o': glow}, e if end else dye(e), skin_); PARTS_OF[n + end] = []
        if end: EXTRA_LOOKS.add(n + end)
        if n == 'cab_door':  # aberta: espelhada, para girar 90 graus em volta da dobradica
            swung = copy.deepcopy(els)
            for x in swung:
                x['from'][0], x['to'][0] = 16 - x['to'][0], 16 - x['from'][0]
                f = x['faces']; f['east'], f['west'] = f.pop('west', None), f.pop('east', None)
                for k in ('east', 'west'):
                    if f[k] is None: del f[k]
                    else: f[k].pop('cullface', None); f[k].pop('uv', None)
            o = n + '_open' + end; model(o, {'a': skin_, 's': s_steel, 'd': s_dark, 'g': pane}, swung if end else dye(swung), skin_); PARTS_OF[o] = []; EXTRA_LOOKS.add(o)

for k, (rim, core) in enumerate((((96, 18, 20), (128, 26, 28)), ((158, 28, 30), (206, 44, 44)), ((230, 52, 48), (255, 170, 150)))):
    lens = Tex(fill=rim).rect(1, 1, 14, 14, core).rect(7, 0, 8, 15, SLATE[1]).rect(2, 3, 4, 4, tuple(min(255, c + 50) for c in core)); lens = tex(f'tail_lens_{k}', lens)
    face = box((2, 5, 11.4), (14, 11, 12.6), '#l', north={'texture': '#l', 'uv': [0, 4, 16, 12]})
    model(f'tail_light_{k}', {'l': lens, 's': s_dark, 'c': s_steel}, [dict(face, neoforge_data={'block_light': 15, 'sky_light': 15}) if k else face, box((1, 4, 12.2), (15, 12, 15), '#s'), box((5, 5, 15), (11, 11, 16), '#c')], s_dark); PARTS_OF[f'tail_light_{k}'] = []

soot = tex('exhaust_pipe', (lambda t: t.rect(0, 0, 15, 3, SLATE[1]).rect(0, 4, 15, 4, SLATE[2]))(panel(STEEL, 903, rivets=False)))
model('exhaust_stack', {'p': soot, 'd': s_dark, 'b': s_brass}, wheel('z', (8, 8, 9.4), 2, 13.2, '#p') + wheel('z', (8, 8, 10), 3.2, 6, '#d') + [box((5, 5, 15), (11, 11, 16), '#b'), box((6, 10, .2), (10, 10.8, 2.4), '#d')], soot); PARTS_OF['exhaust_stack'] = []

# oficina: bancada com gaveteiro, morsa, um carrinho em miniatura e o quadro de ferramentas atras
board = Tex(fill=WOOD[2]).grain(WOOD, 904, .3); board.frame(0, 0, 15, 15, WOOD[1], WOOD[1])
board.rect(3, 3, 3, 10, STEEL[3]).rect(2, 3, 4, 4, STEEL[4]).rect(7, 3, 7, 11, RED[2]).rect(6, 3, 8, 5, STEEL[3]).rect(11, 4, 13, 6, STEEL[3]).rect(12, 5, 12, 5, WOOD[2]).rect(12, 7, 12, 12, STEEL[2]); board = tex('workshop_tools', board)
drawer = tex('workshop_drawers', (lambda t: [t.rect(1, y, 14, y + 3, RED[1]).rect(1, y, 14, y, RED[4]).rect(6, y + 1, 9, y + 1, STEEL[4]) for y in (1, 6, 11)] and t)(panel(RED, 905, rivets=False)))
plan = tex('workshop_plan', (lambda t: t.rect(1, 1, 14, 14, BLUE[1]).rect(3, 7, 12, 9, BLUE[4]).rect(5, 5, 9, 6, BLUE[4]).rect(4, 10, 5, 11, BLUE[4]).rect(10, 10, 11, 11, BLUE[4]))(Tex(fill=BLUE[2])))
model('vehicle_workshop', {'t': timber, 'w': drawer, 'o': board, 'n': plan, 'd': s_dark, 's': s_steel, 'r': red, 'b': s_brass},
      [box((0, 9, 1), (16, 11, 16), '#t'), box((.6, 0, 2), (7, 9, 15), '#w', west='#d', east='#d', south='#d'), box((13, 0, 2), (15.4, 9, 4.4), '#d'), box((13, 0, 12.6), (15.4, 9, 15), '#d'), box((7, 2, 4), (15, 3.2, 14), '#t'),
       box((0, 11, 14.4), (16, 16, 15.6), '#o', north={'texture': '#o', 'uv': [0, 0, 16, 16]}), box((6.4, 11, 3), (14, 11.2, 9), '#n', up={'texture': '#n', 'uv': [0, 0, 16, 16]}),
       box((1.4, 11, 3), (4.6, 12, 7), '#s'), box((1.2, 12, 2.4), (4.8, 13.6, 4), '#s'), box((1.2, 12, 5), (4.8, 13.6, 6.6), '#s'), box((2.6, 12.4, .6), (3.4, 13.2, 2.4), '#b'),
       box((8.6, 11.8, 10), (13, 13, 12.4), '#r'), box((9.8, 13, 10.3), (12, 14, 12.1), '#r')] + [box((x, 11.2, z), (x + 1.4, 12.6, z + .7), '#d') for x in (8.8, 11.4) for z in (9.5, 12.2)], timber); PARTS_OF['vehicle_workshop'] = []
