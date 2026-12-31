"""Exoarmadura MK-I: o modelo 3D (Java), a textura das pecas e os icones dos itens, de uma lista so.

Uso: python3 tools/art/exoarmor.py
Cada peca do modelo e uma caixa presa a um osso do jogador (cabeca, corpo, bracos, pernas). A textura e montada aqui com as
mesmas coordenadas UV que o Java usa, entao modelo e textura nunca saem de acordo.
Medidas em pixels do modelo (1/16 de bloco), no sistema do jogo: frente e -Z, cima e -Y.
"""
import math, os
from PIL import Image
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.normpath(os.path.join(HERE, '..', '..'))
ASSETS = f'{MOD}/src/main/resources/assets/mechanica'
JAVA = f'{MOD}/src/main/java/com/mechanica/client/exoarmor/ExoArmorMesh.java'
W, H = 128, 128

STEELD = ramp('1d2228 2a3139 39424c 4b5663 5f6b79')   # cinza metalico escuro
SILVER = ramp('5d6670 838d97 a9b2bb ccd3d9 eef2f5')
BLUE = ramp('15263f 1f3a5f 2c5282 3d6aa6 5a89c4')     # azul industrial
CYAN = ramp('0a3a44 0f6676 19a3b8 4fd6e6 b5f6fb')
COPPERR = ramp('5a2a12 8a4420 b5622f d48a4a ecb27a')
RUBBER = ramp('121314 1c1d1f 262729 323335 3f4043')

# (osso, nome, x, y, z, w, h, d, inflar, material, grupo, animacao)
# grupo: head | chest | arms | legs | boots ; animacao: None | arm | leg | heel
R = []
def part(bone, name, x, y, z, w, h, d, inf, mat, group, anim=None, key=None):
    R.append(dict(bone=bone, name=name, x=x, y=y, z=z, w=w, h=h, d=d, inf=inf, mat=mat, group=group, anim=anim, key=key))

# capacete
part('head', 'helm_shell', -4, -8, -4, 8, 8, 8, 1.0, 'plate', 'head')
part('head', 'helm_visor', -3, -6, -5.6, 6, 2, 1, 0.0, 'visor', 'head')
part('head', 'helm_jaw', -4, -2, -5.4, 8, 2, 2, 0.2, 'dark', 'head')
part('head', 'helm_crest', -1, -10.2, -4, 2, 2, 7, 0.0, 'silver', 'head')
part('head', 'helm_ear_r', -5.9, -6, -1.5, 1, 3, 3, 0.0, 'sensor', 'head')
part('head', 'helm_ear_l', 4.9, -6, -1.5, 1, 3, 3, 0.0, 'sensor', 'head')
# peitoral
part('body', 'chest_plate', -4, 0, -2, 8, 12, 4, 1.01, 'plate', 'chest')
part('body', 'chest_ring', -2.5, 1.5, -3.4, 5, 5, 1, 0.0, 'dark', 'chest')
part('body', 'chest_core', -1.5, 2.5, -3.9, 3, 3, 1, 0.0, 'core', 'chest')
part('body', 'chest_back', -3.5, 1, 3.1, 7, 8, 2, 0.0, 'back', 'chest')
part('body', 'chest_spine', -1, 9, 3.1, 2, 3, 1, 0.0, 'silver', 'chest')
part('body', 'chest_collar', -5, -0.8, -3.1, 10, 2, 6, 0.0, 'silver', 'chest')
part('body', 'chest_belt', -4.5, 10, -3.2, 9, 2, 6, 0.1, 'dark', 'chest')
# bracadeiras (no braco direito; o esquerdo e o espelho)
ARM = [('arm_pauldron', -4, -3.2, -3, 5, 4, 6, 0.2, 'plate', None), ('arm_motor', -4.9, -1.5, -1.5, 1, 3, 3, 0.0, 'copper', None),
       ('arm_cyl', -4.6, 1.5, -0.5, 1, 5, 1, 0.0, 'silver', None), ('arm_rod', -4.5, 0, -0.4, 1, 3, 1, -0.1, 'rod', 'arm'),
       ('arm_brace', -3.5, 5, -2.5, 5, 5, 5, 0.1, 'plate', None), ('arm_cuff', -3.6, 9.5, -2.6, 5, 1, 5, 0.15, 'dark', None)]
# calcas e botas (na perna direita; a esquerda e o espelho)
LEG = [('leg_thigh', -2, 0, -2, 4, 6, 4, 0.75, 'plate', 'legs', None), ('leg_hip', -3.3, 0, -1.5, 1, 3, 3, 0.0, 'copper', 'legs', None),
       ('leg_cyl', -3.1, 2.5, -0.5, 1, 4, 1, 0.0, 'silver', 'legs', None), ('leg_rod', -3.0, 0, -0.4, 1, 4, 1, -0.1, 'rod', 'legs', 'leg'),
       ('leg_knee', -2, 5.5, -3.2, 4, 3, 1, 0.2, 'silver', 'legs', None), ('leg_shin', -2, 7, -2, 4, 1, 4, 0.6, 'dark', 'legs', None),
       ('boot_shell', -2, 8, -2, 4, 4, 4, 1.0, 'plate', 'boots', None), ('boot_toe', -2, 10, -4.2, 4, 2, 1, 0.3, 'silver', 'boots', None),
       ('boot_sole', -2.5, 11.6, -3.6, 5, 1, 6, 0.1, 'sole', 'boots', None), ('boot_heel', -1, 0, 3.1, 2, 3, 1, 0.0, 'silver', 'boots', 'heel'),
       ('boot_ankle', -3.3, 9, -1, 1, 2, 2, 0.0, 'copper', 'boots', None)]
ROD_Y = {'arm_rod': 5.5, 'leg_rod': 6.0, 'boot_heel': 7.5}   # altura de repouso das hastes que se movem (pose do osso)
for n, x, y, z, w, h, d, inf, mat, anim in ARM:
    part('right_arm', n + '_r', x, y, z, w, h, d, inf, mat, 'arms', anim)
    part('left_arm', n + '_l', -x - w, y, z, w, h, d, inf, mat, 'arms', anim)
for n, x, y, z, w, h, d, inf, mat, grp, anim in LEG:
    part('right_leg', n + '_r', x, y, z, w, h, d, inf, mat, grp, anim)
    part('left_leg', n + '_l', -x - w, y, z, w, h, d, inf, mat, grp, anim)

# modulos instalados: so aparecem com o modulo na peca (chave "peca:modulo")
# (chave, osso, nome, x, y, z, w, h, d, material, espelha)
MODS = [
    ('chest:aux_battery', 'body', 'm_pack', -3, 2, 5.1, 6, 5.5, 2, 'copper', False),
    ('legs:aux_battery', 'right_leg', 'm_lpack', -3.4, 3.2, 1.6, 1, 2.5, 1.5, 'copper', True),
    ('chest:thruster', 'body', 'm_jet_r', -3.2, 8, 5.1, 2, 3, 2, 'nozzle', False),
    ('chest:thruster', 'body', 'm_jet_l', 1.2, 8, 5.1, 2, 3, 2, 'nozzle', False),
    ('boots:thruster', 'right_leg', 'm_bjet', -1.5, 10.4, 3.2, 3, 1.5, 1.5, 'nozzle', True),
    ('chest:cooler', 'body', 'm_fins', -3, -0.2, 5.1, 6, 1.6, 1.6, 'fins', False),
    ('legs:cooler', 'right_leg', 'm_lfins', -1.5, 3, -3.1, 3, 2, 1, 'fins', True),
    ('head:adv_sensor', 'head', 'm_antenna', 3.2, -12, 1, 1, 4, 1, 'sensor', False),
    ('chest:magnet', 'body', 'm_coil', -2, 6.5, -3.4, 4, 2, 1, 'copper', False),
    ('arms:magnet', 'right_arm', 'm_acoil', -4.4, 7, -1, 1, 2, 2, 'copper', True),
    ('chest:plating', 'body', 'm_plate', -3.5, 7, -3.7, 7, 2.6, 1, 'plate', False),
    ('head:plating', 'head', 'm_hplate', -3, -9, -4.6, 6, 1.2, 1, 'plate', False),
    ('legs:plating', 'right_leg', 'm_lplate', -1.5, 1, -3.0, 3, 3, 1, 'plate', True),
    ('boots:plating', 'right_leg', 'm_bplate', -2, 8.6, -3.0, 4, 1.4, 1, 'plate', True),
    ('arms:plating', 'right_arm', 'm_aplate', -4, -4.3, -2.5, 5, 1, 5, 'plate', True),
    ('chest:storage', 'body', 'm_pouch', 4.2, 8, -1.5, 1.5, 3, 3, 'dark', False),
    ('legs:storage', 'right_leg', 'm_lpouch', -1.5, 1, 2.2, 3, 3, 1, 'dark', True),
    ('chest:auto_repair', 'body', 'm_welder', 3.3, -1.9, -1, 1.5, 1, 1.5, 'copper', False),
    ('legs:stabilizer', 'right_leg', 'm_gyro', -1, 5, 2.2, 2, 2, 1, 'core', True),
    ('boots:stabilizer', 'right_leg', 'm_bgyro', -3.2, 10.6, 0.8, 1, 1, 2, 'core', True),
    ('legs:mech_amplifier', 'right_leg', 'm_lgear', -3.6, 0.2, 1.6, 1, 2, 1.5, 'copper', True),
    ('arms:mech_amplifier', 'right_arm', 'm_agear', -4.9, 4, 0.7, 1, 2, 1.5, 'copper', True),
    ('boots:mech_amplifier', 'right_leg', 'm_bgear', -3.3, 11, 1.2, 1, 1, 1.5, 'copper', True),
]
for key, bone, n, x, y, z, w, h, d, mat, mirror in MODS:
    if mirror:
        other = bone.replace('right_', 'left_')
        part(bone, n + '_r', x, y, z, w, h, d, 0.0, mat, 'mod', key=key)
        part(other, n + '_l', -x - w, y, z, w, h, d, 0.0, mat, 'mod', key=key)
    else:
        part(bone, n, x, y, z, w, h, d, 0.0, mat, 'mod', key=key)

# geracoes: pecas que so aparecem a partir de uma geracao (chave "gen:N:peca")
GENS = [
    (2, 'chest', 'body', 'g2_cable_r', -4.7, 1, -2.4, 0.6, 9, 0.6, 'cable', False),
    (2, 'chest', 'body', 'g2_cable_l', 4.1, 1, -2.4, 0.6, 9, 0.6, 'cable', False),
    (2, 'arms', 'right_arm', 'g2_acable', -4.4, 0.5, 1.4, 0.6, 8, 0.6, 'cable', True),
    (2, 'legs', 'right_leg', 'g2_lcable', -2.6, 0.5, 2.0, 0.6, 6, 0.6, 'cable', True),
    (2, 'head', 'head', 'g2_hcable', -4.6, -5, 2.5, 9.2, 0.6, 0.6, 'cable', False),
    (3, 'head', 'head', 'g3_fin', -5.3, -9.5, -1, 1, 4, 3, 'plate', True),
    (3, 'arms', 'right_arm', 'g3_crest', -4.5, -5.2, -1.5, 5, 1, 3, 'plate', True),
    (3, 'legs', 'right_leg', 'g3_guard', -2.3, 4.3, -3.6, 4.6, 2.2, 1, 'plate', True),
    (3, 'chest', 'body', 'g3_collar', -3, -2.2, -3.5, 6, 1.4, 1, 'plate', False),
    (3, 'boots', 'right_leg', 'g3_spur', -1, 10, 3.0, 2, 1, 1.4, 'plate', True),
    (4, 'head', 'head', 'g4_crest', -0.5, -10.9, -4.2, 1, 0.6, 7.4, 'glow', False),
    (4, 'chest', 'body', 'g4_line', -3, 9.3, -3.4, 6, 0.6, 0.6, 'glow', False),
    (4, 'chest', 'body', 'g4_spine', -0.5, 1.5, 5.15, 1, 7, 0.6, 'glow', False),
    (4, 'arms', 'right_arm', 'g4_astrip', -3.8, 5.5, -2.9, 0.6, 3.5, 0.6, 'glow', True),
    (4, 'legs', 'right_leg', 'g4_lstrip', -0.5, 1, -2.95, 1, 4, 0.6, 'glow', True),
    (4, 'boots', 'right_leg', 'g4_bstrip', -1.5, 10.6, -4.3, 3, 0.6, 0.6, 'glow', True),
]
for n_, piece, bone, n, x, y, z, w, h, d, mat, mirror in GENS:
    key = f'gen:{n_}:{piece}'
    if mirror:
        part(bone, n + '_r', x, y, z, w, h, d, 0.0, mat, 'mod', key=key)
        part(bone.replace('right_', 'left_'), n + '_l', -x - w, y, z, w, h, d, 0.0, mat, 'mod', key=key)
    else:
        part(bone, n, x, y, z, w, h, d, 0.0, mat, 'mod', key=key)

# ------------------------------------------------------------------ UV: prateleiras
def net(p):
    w, h, d = math.ceil(p['w']), math.ceil(p['h']), math.ceil(p['d'])
    return 2 * (w + d), h + d
mirror_of = {}
x0 = y0 = shelf = 0
for p in R:
    if p['name'].endswith('_l') and p['name'][:-2] + '_r' in {q['name'] for q in R}:
        continue   # o espelho usa a textura do lado direito
    nw, nh = net(p)
    if x0 + nw > W:
        x0, y0, shelf = 0, y0 + shelf, 0
    p['u'], p['v'] = x0, y0
    x0 += nw
    shelf = max(shelf, nh)
assert y0 + shelf <= H, 'textura cheia'
for p in R:
    if 'u' not in p:
        twin = next(q for q in R if q['name'] == p['name'][:-2] + '_r')
        p['u'], p['v'], p['mirror'] = twin['u'], twin['v'], True

# ------------------------------------------------------------------ pintura
# paleta de cada geracao: chapas, detalhe das chapas, costas, metal quente (cobre) e luz (visor e nucleo)
VERID = ramp('12302a 1d4c40 2b6e5a 3f9378 63b99b')    # veridium: verde-azulado de liga de netherita
ZENIT = ramp('1c1530 2e2350 463a78 6a5aa8 a596dc')    # zenithium: violeta escuro
WHITE = ramp('8a8f99 aab0b9 c8ced6 e2e7ec f6f8fa')
LILAC = ramp('3a2a6e 5c45a8 8a6fe0 b79cff e3d6ff')
PALETTES = {
    1: dict(plate=STEELD, stripe=BLUE, back=BLUE, copper=COPPERR, glow=CYAN),
    2: dict(plate=BLUE, stripe=COPPERR, back=STEELD, copper=COPPERR, glow=CYAN),
    3: dict(plate=VERID, stripe=CYAN, back=STEELD, copper=SILVER, glow=CYAN),
    4: dict(plate=ZENIT, stripe=WHITE, back=WHITE, copper=SILVER, glow=LILAC),
}
PAL = PALETTES[1]
img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
def put(x, y, c):
    if 0 <= x < W and 0 <= y < H:
        img.putpixel((x, y), c + (255,) if len(c) == 3 else c)

def face(u, v, w, h, mat, which):
    """Uma face: material com borda clara em cima e a esquerda, escura embaixo e a direita, e o detalhe do material."""
    r = {'plate': PAL['plate'], 'dark': RUBBER, 'silver': SILVER, 'copper': PAL['copper'], 'rod': SILVER, 'sole': RUBBER, 'back': PAL['back'],
         'visor': PAL['glow'], 'core': PAL['glow'], 'sensor': SILVER, 'nozzle': RUBBER, 'fins': SILVER, 'cable': COPPERR, 'glow': PAL['glow']}[mat]
    for j in range(h):
        for i in range(w):
            c = r[2]
            if mat == 'plate':
                c = PAL['stripe'][2] if (which == 'front' and 1 <= j < h - 1 and j % 4 == 2 and w > 3) else PAL['plate'][2]
            if mat == 'back':
                c = PAL['back'][2] if (i + j) % 5 else PAL['back'][1]
            if mat == 'cable':
                c = COPPERR[3] if (i + j) % 2 else RUBBER[2]
            if mat == 'glow':
                c = PAL['glow'][4] if (i + j) % 3 else PAL['glow'][3]
            if mat == 'rod':
                c = SILVER[4] if i == 0 else SILVER[3]
            if mat == 'visor':
                c = PAL['glow'][4] if j == 0 else PAL['glow'][3] if i % 3 else PAL['glow'][2]
            if mat == 'core':
                c = PAL['glow'][4] if 0 < i < w - 1 and 0 < j < h - 1 else PAL['glow'][2]
            if mat == 'sensor' and which == 'side':
                c = PAL['glow'][3] if (i, j) != (0, 0) else SILVER[2]
            if mat == 'nozzle':
                c = COPPERR[1] if which == 'bottom' else RUBBER[3] if j % 2 else RUBBER[2]
            if mat == 'fins':
                c = SILVER[4] if i % 2 == 0 else SILVER[1]
            if mat == 'sole':
                c = RUBBER[1] if (i + j) % 2 else RUBBER[2]
            if i == 0 or j == 0:
                c = r[min(4, r.index(c) + 1)] if c in r else c
            if i == w - 1 or j == h - 1:
                c = r[max(0, r.index(c) - 1)] if c in r else c
            put(u + i, v + j, c)
    if mat == 'plate' and w >= 4 and h >= 4:   # rebites nos cantos
        for i, j in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
            put(u + i, v + j, SILVER[3])
    if mat == 'copper' and which == 'side' and w >= 3:
        put(u + w // 2, v + h // 2, PAL['copper'][0])

def paint(gen):
  global PAL, img
  PAL = PALETTES[gen]
  img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
  for p in R:
    if p.get('mirror'):
        continue
    u, v = p['u'], p['v']
    w, h, d = math.ceil(p['w']), math.ceil(p['h']), math.ceil(p['d'])
    face(u + d, v, w, d, p['mat'], 'top')
    face(u + d + w, v, w, d, p['mat'], 'bottom')
    face(u, v + d, d, h, p['mat'], 'side')              # lado de fora
    face(u + d, v + d, w, h, p['mat'], 'front')
    face(u + d + w, v + d, d, h, p['mat'], 'side')
    face(u + 2 * d + w, v + d, w, h, p['mat'], 'back')
  return img

# ------------------------------------------------------------------ java
def f(x):
    return f'{x:.2f}F'

def java():
    lines = []
    for p in R:
        y = p['y'] + ROD_Y.get(p['name'][:-2], 0.0) if p['anim'] else p['y']
        pose = f'PartPose.offset(0.0F, {f(ROD_Y[p["name"][:-2]])}, 0.0F)' if p['anim'] else 'PartPose.ZERO'
        by = p['y'] if p['anim'] else p['y']
        mirror = '.mirror()' if p.get('mirror') else ''
        lines.append(f'        {p["bone"].replace("right_", "r").replace("left_", "l").replace("_", "")}.addOrReplaceChild("{p["name"]}", CubeListBuilder.create().texOffs({p["u"]}, {p["v"]}){mirror}'
                     f'.addBox({f(p["x"])}, {f(by)}, {f(p["z"])}, {f(p["w"])}, {f(p["h"])}, {f(p["d"])}, new CubeDeformation({f(p["inf"])})), {pose});')
    groups = {}
    for p in R:
        groups.setdefault(p['group'], []).append(p['name'])
    def arr(n): return 'List.of(' + ', '.join(f'"{x}"' for x in groups[n]) + ')'
    anims = ', '.join(f'"{p["name"]}", "{p["anim"]}"' for p in R if p['anim'])
    rest = ', '.join(f'"{k}", {f(v)}' for k, v in ROD_Y.items())
    keys = {}
    for p in R:
        if p['key']:
            keys.setdefault(p['key'], []).append(p['name'])
    mods = ',\n            '.join(f'Map.entry("{k}", List.of(' + ', '.join(f'"{x}"' for x in v) + '))' for k, v in keys.items())
    src = f'''package com.mechanica.client.exoarmor;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Pecas do modelo 3D da exoarmadura MK-I, presas aos ossos do jogador.
 *
 * <p>ARQUIVO GERADO por tools/art/exoarmor.py junto com a textura: mude la, nao aqui.
 */
public final class ExoArmorMesh {{
    private ExoArmorMesh() {{}}

    public static final List<String> HEAD = {arr('head')};
    public static final List<String> CHEST = {arr('chest')};
    public static final List<String> ARMS = {arr('arms')};
    public static final List<String> LEGS = {arr('legs')};
    public static final List<String> BOOTS = {arr('boots')};
    /** Pecas dos modulos, por "peca:modulo": so aparecem com o modulo instalado. */
    public static final Map<String, List<String>> MODULES = Map.ofEntries(
            {mods});
    /** Hastes que se movem e o que as move (arm, leg, heel). */
    public static final Map<String, String> MOVING = Map.of({anims});
    /** Altura de repouso de cada haste. */
    public static final Map<String, Float> REST = Map.of({rest});

    public static LayerDefinition create() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition rarm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition larm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition rleg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition lleg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
{chr(10).join(lines)}
        return LayerDefinition.create(mesh, {W}, {H});
    }}
}}
'''
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    open(JAVA, 'w').write(src)

# ------------------------------------------------------------------ icones dos itens
def icon(kind):
    t = Tex()
    def box(x0, y0, x1, y1, r, top=None):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                t.px(x, y, (top or r)[3] if y == y0 else r[1] if (y == y1 or x == x1) else r[3] if x == x0 else r[2])
    if kind == 'helmet':
        box(3, 3, 12, 12, STEELD); box(4, 7, 11, 8, CYAN); box(7, 1, 8, 3, SILVER); box(3, 11, 12, 12, RUBBER)
        t.px(2, 7, CYAN[3]).px(13, 7, CYAN[3])
    elif kind == 'chestplate':
        box(2, 2, 13, 4, SILVER); box(3, 4, 12, 13, STEELD); box(6, 6, 9, 9, RUBBER); box(7, 7, 8, 8, CYAN); box(3, 12, 12, 13, RUBBER)
        box(0, 3, 2, 7, STEELD); box(13, 3, 15, 7, STEELD)
    elif kind == 'arms':
        box(1, 1, 6, 5, STEELD); box(3, 5, 4, 10, SILVER); box(2, 10, 6, 14, STEELD); box(9, 1, 14, 5, STEELD); box(11, 5, 12, 10, SILVER); box(9, 10, 13, 14, STEELD)
        t.px(1, 3, COPPERR[3]).px(14, 3, COPPERR[3])
    elif kind == 'leggings':
        box(3, 1, 12, 3, RUBBER); box(3, 3, 7, 13, STEELD); box(8, 3, 12, 13, STEELD); box(3, 8, 7, 9, SILVER); box(8, 8, 12, 9, SILVER)
        t.px(2, 5, SILVER[3]).px(2, 6, SILVER[3]).px(13, 5, SILVER[3]).px(13, 6, SILVER[3])
    else:
        box(2, 6, 6, 12, STEELD); box(9, 6, 13, 12, STEELD); box(1, 12, 7, 13, RUBBER); box(8, 12, 14, 13, RUBBER)
        t.px(6, 5, SILVER[3]).px(13, 5, SILVER[3]).px(2, 9, COPPERR[3]).px(9, 9, COPPERR[3])
    return t

if __name__ == '__main__':
    java()
    os.makedirs(f'{ASSETS}/textures/models/armor', exist_ok=True)
    for gen in (1, 2, 3, 4):   # uma pintura por geracao
        im = paint(gen)
        for layer in (1, 2):   # calcas usam a camada 2 no jogo; o modelo e o mesmo
            im.save(f'{ASSETS}/textures/models/armor/exo_mk{gen}_layer_{layer}.png')
    import json
    for kind in ('helmet', 'chestplate', 'arms', 'leggings', 'boots'):
        icon(kind).im.save(f'{ASSETS}/textures/item/exo_{kind}.png')
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mechanica:item/exo_{kind}'}}, open(f'{ASSETS}/models/item/exo_{kind}.json', 'w'))
    print(len(R), 'pecas, textura', W, 'x', H)
