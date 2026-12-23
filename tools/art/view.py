"""Desenha modelos de bloco fora do jogo, para conferir. Uso: from view import render"""
import json, math, os
import numpy as np
from PIL import Image
import sys
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '../../src/main/resources/assets/mechanica'))
_c = {}
def tex(n):
    if n not in _c:
        p = n.split(':')[-1]; f = f'{ROOT}/textures/{p}.png'
        im = Image.open(f).convert('RGBA') if n.startswith('mechanica') and os.path.exists(f) else Image.new('RGBA', (16, 16), (255, 0, 255, 255))
        _c[n] = np.asarray(im.crop((0, 0, 16, 16))).astype(float)
    return _c[n]
def load(name):
    m = json.load(open(f'{ROOT}/models/{name}.json')); t = dict(m.get('textures', {})); el = m.get('elements')
    if el is None and m.get('parent', '').startswith('mechanica:'):
        q, el2 = load(m['parent'].split(':')[1]); q.update(t); return q, el2
    return t, el or []
CORN = {'north': [(1,1,0),(0,1,0),(0,0,0),(1,0,0)], 'south': [(0,1,1),(1,1,1),(1,0,1),(0,0,1)], 'west': [(0,1,0),(0,1,1),(0,0,1),(0,0,0)],
        'east': [(1,1,1),(1,1,0),(1,0,0),(1,0,1)], 'up': [(0,1,0),(1,1,0),(1,1,1),(0,1,1)], 'down': [(0,0,1),(1,0,1),(1,0,0),(0,0,0)]}
def auto(f, a, b):
    return {'north': (16-b[0],16-b[1],16-a[0],16-a[1]), 'south': (a[0],16-b[1],b[0],16-a[1]), 'west': (a[2],16-b[1],b[2],16-a[1]),
            'east': (16-b[2],16-b[1],16-a[2],16-a[1]), 'up': (a[0],a[2],b[0],b[2]), 'down': (a[0],16-b[2],b[0],16-a[2])}[f]
def R(ax, d):
    c, s = math.cos(math.radians(d)), math.sin(math.radians(d))
    return np.array({'x': [[1,0,0],[0,c,-s],[0,s,c]], 'y': [[c,0,s],[0,1,0],[-s,0,c]], 'z': [[c,-s,0],[s,c,0],[0,0,1]]}[ax])
def render(parts, size=150, yaw=215, pitch=28, zoom=1.0):
    """parts: [(modelo, matriz3x3 ou None, origem, deslocamento)]"""
    img = np.zeros((size, size, 4)); img[:] = (44, 48, 54, 255); zb = np.full((size, size), -1e9)
    V = R('x', pitch) @ R('y', yaw); S = size / 28 * zoom
    for name, M, o, off in parts:
        T, els = load(name)
        for e in els:
            a, b = e['from'], e['to']
            for f, d in e['faces'].items():
                P = np.array([[b[i] if c[i] else a[i] for i in range(3)] for c in CORN[f]], float)
                if 'rotation' in e:
                    r = e['rotation']; og = np.array(r['origin'], float); P = (R(r['axis'], r['angle']) @ (P - og).T).T + og
                if M is not None: og = np.array(o, float); P = (M @ (P - og).T).T + og
                P = P + np.array(off, float)
                n = np.cross(P[1] - P[0], P[3] - P[0]); L = np.linalg.norm(n)
                if L < 1e-9: continue
                n = -n / L; Q = (V @ (P - 8).T).T
                if (V @ n)[2] <= 1e-6: continue
                k = abs(n[1]) * (1.0 if n[1] > 0 else .5) + abs(n[2]) * .8 + abs(n[0]) * .6; k = min(1, k / (abs(n).sum() or 1))
                sx = size / 2 + Q[:, 0] * S; sy = size / 2 - Q[:, 1] * S; z = Q[:, 2]
                x0, x1, y0, y1 = max(0, int(sx.min())), min(size, int(sx.max()) + 2), max(0, int(sy.min())), min(size, int(sy.max()) + 2)
                if x1 <= x0 or y1 <= y0: continue
                A = np.array([[sx[1]-sx[0], sx[3]-sx[0]], [sy[1]-sy[0], sy[3]-sy[0]]]); det = np.linalg.det(A)
                if abs(det) < 1e-6: continue
                I = np.linalg.inv(A); X, Y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
                u = I[0,0]*(X-sx[0]) + I[0,1]*(Y-sy[0]); v = I[1,0]*(X-sx[0]) + I[1,1]*(Y-sy[0])
                ok = (u >= 0) & (u < 1) & (v >= 0) & (v < 1); zz = z[0] + u*(z[1]-z[0]) + v*(z[3]-z[0])
                uv = d.get('uv') or auto(f, a, b); t = tex(T.get(d['texture'][1:], d['texture']) if not T.get(d['texture'][1:], '').startswith('#') else T[T[d['texture'][1:]][1:]])
                q = d.get('rotation', 0)
                for _ in range(q // 90): u, v = v, 1 - u
                tx = np.clip((uv[0] + u*(uv[2]-uv[0])).astype(int), 0, 15); ty = np.clip((uv[1] + v*(uv[3]-uv[1])).astype(int), 0, 15)
                c = t[ty, tx]; ok &= (c[..., 3] > 25) & (zz > zb[y0:y1, x0:x1])
                sub = img[y0:y1, x0:x1]; al = (c[..., 3:4] / 255); kk = 1 if e.get('shade') is False else k
                sub[ok] = np.concatenate([(c[..., :3]*kk)*al + sub[..., :3]*(1-al), np.full(al.shape, 255.)], -1)[ok]; zb[y0:y1, x0:x1][ok & (c[..., 3] > 200)] = zz[ok & (c[..., 3] > 200)]
    return Image.fromarray(img.astype('uint8'))
