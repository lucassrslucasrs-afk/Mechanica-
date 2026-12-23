"""Folha com todos os blocos. Uso: python3 tools/art/sheet.py saida.png [nomes...]"""
import sys, glob, os
from view import render, ROOT
from PIL import Image, ImageDraw
names = sys.argv[2:] or sorted(os.path.basename(f)[:-5] for f in glob.glob(ROOT + '/blockstates/*.json'))
n = 8; S = 170; im = Image.new('RGB', (n * S, -(-len(names) // n) * (S + 14)), (44, 48, 54)); d = ImageDraw.Draw(im)
for i, k in enumerate(names):
    im.paste(render([(('item/' + k) if os.path.exists(f'{ROOT}/models/item/{k}.json') else 'block/' + k, None, (0, 0, 0), (0, 0, 0))], S, yaw=int(os.environ.get("YAW", 215))).convert('RGB'), (i % n * S, i // n * (S + 14))); d.text((i % n * S + 6, i // n * (S + 14) + S), k, fill=(230, 230, 230))
im.save(sys.argv[1])
