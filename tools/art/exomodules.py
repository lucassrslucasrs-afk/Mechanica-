"""Icones dos modulos e componentes da exoarmadura (16x16), e os modelos dos itens.

Uso: python3 tools/art/exomodules.py
Todos tem a mesma base: uma placa de circuito ou de aco com o simbolo do que fazem, para o inventario ler bem de longe.
"""
import json, os
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.normpath(os.path.join(HERE, '..', '..', 'src/main/resources/assets/mechanica'))
CYAN = ramp('0a3a44 0f6676 19a3b8 4fd6e6 b5f6fb')

def box(t, x0, y0, x1, y1, r):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t.px(x, y, r[3] if (y == y0 or x == x0) else r[1] if (y == y1 or x == x1) else r[2])

def base(module):
    """Modulo: caixa de aco com borda azul e conector embaixo. Componente: placa verde de circuito."""
    t = Tex()
    if module:
        box(t, 2, 2, 13, 12, SLATE)
        for x in range(3, 13):
            t.px(x, 2, BLUE[3])
        for x in (5, 7, 9, 11):
            t.px(x, 13, BRASS[3]).px(x, 14, BRASS[2])
    else:
        box(t, 1, 3, 14, 12, GREEN)
        for x in range(2, 14, 3):
            t.px(x, 12, BRASS[3])
    return t

def line(t, pts, c):
    for x, y in pts:
        t.px(x, y, c)

ICONS = {
    # modulos
    'aux_battery': lambda t: (box(t, 5, 4, 10, 11, COPPER), box(t, 7, 3, 8, 3, STEEL), line(t, [(7, 6), (8, 6), (7, 9), (8, 9), (6, 9), (9, 9)], CYAN[4])),
    'mech_amplifier': lambda t: (box(t, 4, 5, 8, 9, BRASS), box(t, 8, 6, 11, 10, STEEL), line(t, [(6, 4), (4, 7), (8, 7), (6, 10), (10, 5), (12, 8), (10, 11)], BRASS[4])),
    'thruster': lambda t: (box(t, 6, 3, 9, 7, STEEL), box(t, 5, 8, 10, 9, DARK), line(t, [(6, 10), (7, 10), (8, 10), (9, 10), (7, 11), (8, 11)], FIRE[3])),
    'cooler': lambda t: [line(t, [(x, y) for y in range(4, 11)], STEEL[4] if x % 2 else STEEL[1]) for x in range(4, 12)] and line(t, [(7, 7), (8, 7)], CYAN[3]),
    'adv_sensor': lambda t: (box(t, 5, 6, 10, 10, DARK), box(t, 6, 7, 9, 9, CYAN), line(t, [(10, 3), (10, 4), (10, 5), (11, 3)], STEEL[4])),
    'magnet': lambda t: (line(t, [(5, y) for y in range(4, 10)] + [(10, y) for y in range(4, 10)] + [(6, 10), (7, 11), (8, 11), (9, 10)], RED[3]), line(t, [(5, 4), (10, 4), (5, 5), (10, 5)], STEEL[4])),
    'plating': lambda t: (box(t, 4, 4, 11, 11, STEEL), line(t, [(5, 5), (10, 5), (5, 10), (10, 10)], SLATE[1])),
    'storage': lambda t: (box(t, 4, 5, 11, 11, WOOD), line(t, [(x, 7) for x in range(4, 12)], WOOD[0]), line(t, [(7, 8), (8, 8)], BRASS[4])),
    'auto_repair': lambda t: (line(t, [(4 + i, 11 - i) for i in range(7)], STEEL[4]), line(t, [(10, 4), (11, 4), (11, 5), (9, 4)], BRASS[3]), line(t, [(4, 11), (5, 11), (4, 10)], FIRE[3])),
    'stabilizer': lambda t: (box(t, 5, 5, 10, 10, STEEL), box(t, 7, 7, 8, 8, CYAN), line(t, [(4, 7), (11, 8), (7, 4), (8, 11)], BRASS[3])),
    # componentes
    'visor': lambda t: (box(t, 3, 6, 12, 9, CYAN), line(t, [(4, 7), (5, 7)], CYAN[4])),
    'sensors': lambda t: (box(t, 6, 6, 9, 9, DARK), line(t, [(7, 7), (8, 8)], RED[4]), line(t, [(4, 5), (11, 5), (4, 10), (11, 10)], CYAN[3])),
    'processor': lambda t: (box(t, 5, 5, 10, 10, DARK), line(t, [(x, 4) for x in range(5, 11, 2)] + [(x, 11) for x in range(5, 11, 2)], STEEL[4]), line(t, [(7, 7)], CYAN[4])),
    'core': lambda t: (box(t, 5, 5, 10, 10, SLATE), box(t, 6, 6, 9, 9, CYAN), line(t, [(7, 7), (8, 7)], CYAN[4])),
    'compartment': lambda t: (box(t, 3, 5, 12, 11, STEEL), box(t, 5, 6, 10, 10, COPPER)),
    'distributor': lambda t: (line(t, [(x, 7) for x in range(3, 13)] + [(5, y) for y in range(4, 11)] + [(10, y) for y in range(4, 11)], BRASS[3]), box(t, 7, 6, 8, 8, DARK)),
    'actuators': lambda t: (box(t, 4, 5, 7, 10, COPPER), line(t, [(x, 7) for x in range(8, 12)] + [(x, 8) for x in range(8, 12)], STEEL[4])),
    'tools': lambda t: (line(t, [(4 + i, 10 - i) for i in range(6)], STEEL[4]), box(t, 9, 4, 11, 6, STEEL)),
    'arm_stabilizers': lambda t: (box(t, 4, 6, 11, 9, STEEL), line(t, [(6, 7), (7, 8), (8, 7), (9, 8)], CYAN[3])),
    'pistons': lambda t: (box(t, 6, 3, 9, 8, STEEL), box(t, 7, 9, 8, 11, STEEL)),
    'dampers': lambda t: (line(t, [(6 + (y % 2) * 3, y) for y in range(4, 11)] + [(7 + (y % 2), y) for y in range(4, 11)], STEEL[4]), box(t, 5, 3, 10, 3, DARK), box(t, 5, 11, 10, 11, DARK)),
    'controllers': lambda t: (box(t, 4, 5, 11, 10, DARK), line(t, [(5, 7), (6, 6), (7, 8), (8, 6), (9, 8), (10, 7)], GLOW[3])),
    'soles': lambda t: (box(t, 3, 8, 12, 10, DARK), line(t, [(x, 10) for x in range(3, 13, 2)], DARK[4])),
    'contact_sensors': lambda t: (box(t, 3, 9, 12, 10, DARK), line(t, [(5, 8), (8, 8), (11, 8)], CYAN[4])),
    'aux_thrusters': lambda t: (box(t, 4, 5, 6, 8, STEEL), box(t, 9, 5, 11, 8, STEEL), line(t, [(5, 9), (5, 10), (10, 9), (10, 10)], FIRE[3])),
}
MODULES = ['aux_battery', 'mech_amplifier', 'thruster', 'cooler', 'adv_sensor', 'magnet', 'plating', 'storage', 'auto_repair', 'stabilizer']

if __name__ == '__main__':
    for name, draw in ICONS.items():
        module = name in MODULES
        item = ('exo_module_' if module else 'exo_part_') + name
        t = base(module)
        draw(t)
        t.im.save(f'{ASSETS}/textures/item/{item}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/{item}'}}, open(f'{ASSETS}/models/item/{item}.json', 'w'))
    print(len(ICONS), 'icones')
