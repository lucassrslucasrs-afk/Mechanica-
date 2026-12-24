"""Particulas: fagulha, fumaca e vapor. Fundo transparente, sem meio-tom borrado, como as do jogo."""
import json, os, random, shutil
from kit import *

def spark():
    """Do branco quente ao vermelho apagado."""
    out = []
    for i, (core, rim) in enumerate(((FIRE[4], FIRE[3]), (FIRE[3], FIRE[2]), (FIRE[2], FIRE[1]), (FIRE[1], FIRE[0]))):
        t = Tex(16, 16); t.rect(7, 6, 8, 9, rim).rect(6, 7, 9, 8, rim).rect(7, 7, 8, 8, core)
        if i > 1: t = Tex(16, 16); t.rect(7, 7, 8, 8, rim).px(7, 7, core)
        out.append(t)
    return out

def cloud(r, seed, frames=6):
    """Nuvem de bolas que vai abrindo buracos."""
    out = []
    for i in range(frames):
        t = Tex(16, 16); g = random.Random(seed)
        puffs = ((8, 8, 5.0), (8.6, 4.6, 2.9), (11.6, 7.2, 2.8), (10.4, 11, 2.9), (6, 11.2, 2.8), (4.4, 7.4, 3.0), (5.6, 5, 2.4))
        for py in range(16):
            for px in range(16):
                near = min(((px + .5 - x) ** 2 + (py + .5 - y) ** 2) ** .5 / d for x, y, d in puffs)
                if near < 1:
                    light = (px + py) / 30 + .32 * near + g.uniform(-.07, .07)
                    t.px(px, py, r[4] if light < .42 else r[3] if light < .66 else r[2] if light < .9 else r[1])
        holes = g.sample([(x, y) for x in range(16) for y in range(16)], 256)
        for x, y in holes[:int(256 * max(0, i - 1) * .13)]: t.im.putpixel((x, y), (0, 0, 0, 0))
        out.append(t)
    return out

SMOKE = ramp('1b1a1d 2b2a2e 3e3c41 55535a 6f6d75')
STEAM = ramp('9fb0bd bccad4 d3dee5 e8eff3 ffffff')
ALL = {'spark': spark(), 'smoke': cloud(SMOKE, 5), 'steam': cloud(STEAM, 9)}

def save(root):
    for name, frames in ALL.items():
        os.makedirs(root + '/textures/particle', exist_ok=True); os.makedirs(root + '/particles', exist_ok=True)
        for i, t in enumerate(frames): t.im.save(f'{root}/textures/particle/{name}_{i}.png')
        with open(f'{root}/particles/{name}.json', 'w') as f: json.dump({'textures': [f'mechanica:{name}_{i}' for i in range(len(frames))]}, f, indent=2); f.write('\n')
    shutil.copy(root + '/particles/smoke.json', root + '/particles/exhaust.json')  # a mesma fumaca, maior
