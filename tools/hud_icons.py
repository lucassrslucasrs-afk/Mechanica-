"""Icones do painel dos veiculos, 10x10, em linha numa folha so. A ordem segue VehicleHud.Icon."""
from PIL import Image
import os
P = {'.': None, 'w': (238, 240, 244), 'g': (150, 162, 178), 'd': (70, 80, 96), 'y': (242, 196, 48), 'o': (226, 136, 44),
     'r': (232, 64, 64), 'b': (90, 168, 240), 'c': (130, 224, 224), 'G': (108, 216, 108), 'k': (24, 26, 30), 'D': (40, 120, 60)}
I = {}
I['CAR'] = """
..........
...bbbb...
..bccccb..
.bbbbbbbb.
wbbbbbbbbw
bbbbbbbbbb
bbbbbbbbbb
.kk....kk.
.kk....kk.
.........."""
I['PLANE'] = """
....ww....
....ww....
...wwww...
.wwwwwwww.
wwwwwwwwww
....ww....
....ww....
...wwww...
..wwwwww..
.........."""
I['BOAT'] = """
....w.....
....wr....
....wrr...
....wrrr..
....w.....
oooooooooo
.oooooooo.
..oooooo..
bb.bb.bb.b
.bb.bb.bb."""
I['SPEED'] = """
..wwwwww..
.w..w...w.
w........w
w.w...ww.w
w....ww..w
w...rr...w
w...rr...w
.w......w.
..ww..ww..
.........."""
I['HEADING'] = """
....ww....
....ww....
...wwww...
...wwww...
..wwwwww..
..wwwwww..
.wwwddwww.
.www..www.
www....www
.........."""
I['THROTTLE'] = """
.....yyy..
....yyy...
...yyy....
..yyyyyy..
.yyyyyy...
....yyy...
...yyy....
..yy......
.yy.......
.........."""
I['FUEL'] = """
.yyyyy....
.ykkky..g.
.ykkky...g
.yyyyy...g
.yyyyy...g
.yyyyyg..g
.yyyyy.ggg
.yyyyy....
yyyyyyy...
.........."""
I['CLOCK'] = """
..wwwwww..
.w......w.
w....w...w
w....w...w
w....www.w
w........w
w........w
.w......w.
..wwwwww..
.........."""
I['BATTERY'] = """
...gggg...
..gggggg..
..gGGGGg..
..gGGGGg..
..gGGGGg..
..gGGGGg..
..gGGGGg..
..gGGGGg..
..gggggg..
.........."""
I['POWER'] = """
....yy....
...yyy....
..yyyy....
.yyyyyyy..
.....yy...
....yy....
....y.....
...y......
..........
.........."""
I['REVS'] = """
...w..w...
..wwwwww..
.wwwwwwww.
wwww..wwww
.ww....ww.
.ww....ww.
wwww..wwww
.wwwwwwww.
..wwwwww..
...w..w..."""
I['HEAT'] = """
....ww....
...w..w...
...w..w...
...wrrw...
...wrrw...
...wrrw...
..wrrrrw..
..wrrrrw..
...wwww...
.........."""
I['GEAR'] = """
.w..w..w..
.w..w..w..
.w..w..w..
.wwwwwww..
.w..w..w..
.w..w..w..
.w..w..w..
..........
..........
.........."""
I['LOCK'] = """
...gggg...
..g....g..
..g....g..
.yyyyyyyy.
.yyyyyyyy.
.yyykkyyy.
.yyykkyyy.
.yyyyyyyy.
.yyyyyyyy.
.........."""
I['PARK'] = """
..rrrrrr..
.rwwwwwwr.
rww...wwwr
rww.ww.wwr
rww...wwwr
rww.wwwwwr
rww.wwwwwr
.rwwwwwwr.
..rrrrrr..
.........."""
I['FRAME'] = """
gg......gg
gggggggggg
gg......gg
gg..gg..gg
gg.g..g.gg
gg..gg..gg
gg......gg
gggggggggg
gg......gg
.........."""
I['SPRING'] = """
..wwwwww..
.......w..
..wwwww...
.w........
..wwwww...
.......w..
..wwwww...
.w........
..wwwwww..
.........."""
I['AIR'] = """
..........
.cccccc...
.......c..
cccccccc..
..........
.ccccccccc
.........c
..cccccc..
..........
.........."""
I['OIL'] = """
....o.....
....o.....
...ooo....
...ooo....
..ooooo...
..oowoo...
..owooo...
...ooo....
..........
.........."""
I['TIRE'] = """
..kkkkkk..
.kkkkkkkk.
kkkggggkkk
kkgg..ggkk
kkg.ww.gkk
kkg.ww.gkk
kkgg..ggkk
kkkggggkkk
.kkkkkkkk.
..kkkkkk.."""
I['BRAKE'] = """
..rrrrrr..
.rrggggrr.
rrgg..ggrr
rgg.gg.ggr
rg.gkkg.gr
rg.gkkg.gr
rgg.gg.ggr
rrgg..ggrr
.rrggggrr.
..rrrrrr.."""
I['ARM'] = """
........yy
.......yy.
......yy..
.....yy...
....yy....
...ww.....
..yww.....
.yy.......
yy........
gggg......"""
I['WARNING'] = """
....rr....
....rr....
...rwwr...
...rwwr...
..rrwwrr..
..rrwwrr..
.rrrrrrrr.
.rrrwwrrr.
rrrrrrrrrr
.........."""
I['ALTITUDE'] = """
..........
.....w....
....www...
...wwwww..
..wwgwwww.
.wwggggwww
.ggggggggg
gggggggggg
gggggggggg
.........."""
I['CLIMB'] = """
...w......
..www.....
.wwwww....
...w......
...w..w...
...w..w...
......w...
....wwwww.
.....www..
......w..."""
I['HORIZON'] = """
..bbbbbb..
.bbbbbbbb.
bbbbbbbbbb
bbbbbbbbbb
wwwwwwwwww
oooooooooo
oooooooooo
.oooooooo.
..oooooo..
.........."""
I['DEPTH'] = """
....bb....
...b..b...
....bb....
.bbbbbbbb.
....bb....
....bb....
b...bb...b
.b..bb..b.
..bbbbbb..
.........."""
I['WING'] = """
..........
..........
.wwwww....
wwwwwwwww.
wwwwwwwwww
.ggggggggg
.....gggg.
..........
..........
.........."""
I['AUTOPILOT'] = """
..GGGGGG..
.G......G.
G...GG...G
G..G..G..G
G.G.GG.G.G
G.G.GG.G.G
G..G..G..G
G...GG...G
.G......G.
..GGGGGG.."""
I['GROUND'] = """
..........
..........
..........
..........
G.GG.GG.GG
DGDDGDDGDD
oooooooooo
oooooooooo
oooooooooo
.........."""
ORDER = ['CAR', 'PLANE', 'BOAT', 'SPEED', 'HEADING', 'THROTTLE', 'FUEL', 'CLOCK', 'BATTERY', 'POWER', 'REVS', 'HEAT', 'GEAR', 'LOCK', 'PARK',
         'FRAME', 'SPRING', 'AIR', 'OIL', 'TIRE', 'BRAKE', 'ARM', 'WARNING', 'ALTITUDE', 'CLIMB', 'HORIZON', 'DEPTH', 'WING', 'AUTOPILOT', 'GROUND']
img = Image.new('RGBA', (16 * 10, 32), (0, 0, 0, 0))
for n, k in enumerate(ORDER):
    rows = I[k].strip('\n').split('\n')
    assert len(rows) == 10 and all(len(r) == 10 for r in rows), k
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if P[ch]:
                img.putpixel((n % 16 * 10 + x, n // 16 * 10 + y), P[ch] + (255,))
# o mostrador da bussola: disco escuro com borda clara, 36x36
c = Image.new('RGBA', (36, 36), (0, 0, 0, 0))
for y in range(36):
    for x in range(36):
        d = ((x - 17.5) ** 2 + (y - 17.5) ** 2) ** 0.5
        if d <= 17.5:
            c.putpixel((x, y), (200, 214, 232, 230) if d > 16.2 else (60, 76, 98, 150) if d > 15 else (22, 32, 46, 170))
out = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/mechanica/textures/gui')
img.save(out + '/hud_icons.png')
c.save(out + '/hud_compass.png')
print(len(ORDER), 'icones')
