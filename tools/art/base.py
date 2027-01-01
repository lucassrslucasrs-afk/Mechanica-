"""Regera so as texturas base (carcacas e metais) com o kit atual, sem apagar nada. Uso: python3 tools/art/base.py

As mesmas chamadas do blocks.py: quem rodar o build.py inteiro chega no mesmo desenho.
"""
import os
from kit import *

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src/main/resources/assets/mechanica/textures/block'))
BASE = {
    'casing_slate': lambda: panel(SLATE, 1), 'casing_steel': lambda: panel(STEEL, 2), 'casing_brass': lambda: panel(BRASS, 3),
    'casing_copper': lambda: panel(COPPER, 4), 'casing_dark': lambda: panel(DARK, 5, rivets=False, grain=.12),
    'metal_steel': lambda: Tex(fill=STEEL[2]).grain(STEEL, 21, .3), 'metal_brass': lambda: Tex(fill=BRASS[2]).grain(BRASS, 22, .3),
    'metal_copper': lambda: Tex(fill=COPPER[2]).grain(COPPER, 23, .3), 'metal_dark': lambda: Tex(fill=DARK[2]).grain(DARK, 24, .3),
    'metal_slate': lambda: Tex(fill=SLATE[2]).grain(SLATE, 25, .3),
}
if __name__ == '__main__':
    for name, fn in BASE.items():
        fn().im.save(f'{ROOT}/{name}.png')
    print(len(BASE), 'texturas base')
