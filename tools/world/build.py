"""Gera as jazidas (data/mechanica/structure/*_lode.nbt): um rochedo meio enterrado com o miolo de minerio. Uso: python3 tools/world/build.py"""
import gzip, os, random, struct
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(HERE + '/../../src/main/resources/data/mechanica/structure')
DATA_VERSION = 3955  # Minecraft 1.21.1
END, INT, STRING, LIST, COMPOUND = 0, 3, 8, 9, 10

def text(s): b = s.encode(); return struct.pack('>H', len(b)) + b
def kind(v): return INT if isinstance(v, int) else STRING if isinstance(v, str) else COMPOUND if isinstance(v, dict) else LIST
def body(v):
    if isinstance(v, int): return struct.pack('>i', v)
    if isinstance(v, str): return text(v)
    if isinstance(v, dict): return b''.join(bytes([kind(x)]) + text(k) + body(x) for k, x in v.items()) + bytes([END])
    return bytes([kind(v[0]) if v else END]) + struct.pack('>i', len(v)) + b''.join(map(body, v))

def boulder(ore, seed):
    """Elipsoide torto: casca de pedra com falhas, por onde o minerio aparece."""
    g = random.Random(seed); wide, tall = 11, 8; c = wide / 2; blocks = []
    palette = [ore, 'minecraft:stone', 'minecraft:cobblestone', 'minecraft:mossy_cobblestone']
    lumps = [(c + g.uniform(-1.6, 1.6), 3 + g.uniform(-1, 1.2), c + g.uniform(-1.6, 1.6), g.uniform(2.4, 3.6)) for _ in range(5)]
    for x in range(wide):
        for y in range(tall):
            for z in range(wide):
                near = min((((x + .5 - a) ** 2 + (y + .5 - b) ** 2 * 1.2 + (z + .5 - d) ** 2) ** .5) / r for a, b, d, r in lumps)
                if near < 1: state = 0 if near < .5 or g.random() < .16 else g.choice((1, 1, 2, 3))
                else: continue
                blocks.append({'pos': [x, y, z], 'state': state})
    return {'DataVersion': DATA_VERSION, 'size': [wide, tall, wide], 'palette': [{'Name': n} for n in palette], 'blocks': blocks, 'entities': []}, sum(b['state'] == 0 for b in blocks)

if __name__ == '__main__':
    for i, k in enumerate(('coal', 'copper', 'iron')):
        root, ore = boulder(f'mechanica:{k}_lode', 40 + i); data = bytes([COMPOUND]) + text('') + body(root)
        with open(f'{OUT}/{k}_lode.nbt', 'wb') as f, gzip.GzipFile(fileobj=f, mode='wb', mtime=0) as z: z.write(data)
        print(k, len(root['blocks']), 'blocos,', ore, 'de minerio')
