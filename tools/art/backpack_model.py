"""Modelo 3D da Mochila Mecanica nas costas: gera a textura (models/backpack.png) e a malha em Java (BackpackMesh.java).

Cada peca: nome, grupo (o que precisa estar instalado para aparecer), caixa (origem e tamanho em pixels do corpo, costas em
+z), material e, para as que giram, o pivo. Os dois arquivos saem da mesma lista, entao a textura sempre bate com a malha.

Uso: python3 tools/art/backpack_model.py
"""
import os, random
from kit import *

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, '..', '..'))
TEX = os.path.join(ROOT, 'src/main/resources/assets/mechanica/textures/models/backpack.png')
JAVA = os.path.join(ROOT, 'src/main/java/com/mechanica/client/backpack/BackpackMesh.java')
W, H = 128, 128

GLOW_W = ramp('7a7a70 b0b0a0 e0e0d0 f6f6ea ffffff')
MAT = {'steel': STEEL, 'dark': DARK, 'copper': COPPER, 'brass': BRASS, 'hide': HIDE, 'glass': ramp('0a2a30 0f3c44 185560 2a7480 60b8c0'),
       'glow': GLOW_W, 'flame': FIRE, 'slate': SLATE}

# (nome, grupo, origem, tamanho, material, pivo ou None)
PARTS = [
    ('pack_body', 'base', (-4, 0.5, 5.2), (8, 10, 4), 'steel', None),
    ('pack_lid', 'base', (-4.5, -0.5, 5.0), (9, 2, 5), 'brass', None),
    ('pack_strap_r', 'base', (-3.5, -0.7, -2.6), (1, 1, 8), 'hide', None),
    ('pack_strap_l', 'base', (2.5, -0.7, -2.6), (1, 1, 8), 'hide', None),
    ('pack_side_r', 'base', (-5, 4, 5.6), (1, 5, 3), 'dark', None),
    ('pack_side_l', 'base', (4, 4, 5.6), (1, 5, 3), 'dark', None),
    ('pack_frame', 'base', (-3, 10.5, 5.6), (6, 1, 3), 'slate', None),
    ('pack_panel', 'panel', (4, 1.5, 6.0), (1, 2, 2), 'glass', None),
    ('pack_battery', 'battery', (-3, 11.5, 5.8), (6, 2, 3), 'copper', None),
    ('pack_led', 'battery_led', (2.0, 12.0, 8.8), (1, 1, 1), 'glow', None),
    ('pack_extra', 'extra', (-6, 4.5, 5.9), (1, 4, 2), 'copper', None),
    ('pack_aux', 'aux', (5, 4.5, 5.9), (1, 4, 2), 'slate', None),
    ('coil_base', 'magnet', (-2, -1.5, 6.2), (4, 1, 3), 'dark', None),
    ('coil', 'magnet_spin', (-1.5, -1.5, -1.5), (3, 2, 3), 'copper', (0, -2.5, 7.7)),
    ('lamp', 'lantern', (2.5, -2.6, -1.5), (2, 2, 3), 'brass', None),
    ('lamp_lens', 'lantern_glow', (2.75, -2.35, -1.8), (1, 1, 1), 'glow', None),
    # vapor: caldeira, tubos, escapamentos, manometro e volante da valvula
    ('steam_boiler', 'steam', (-2.5, 2, 9.2), (5, 7, 3), 'copper', None),
    ('steam_pipe_r', 'steam', (-3.8, 1, 9.4), (1, 9, 1), 'copper', None),
    ('steam_pipe_l', 'steam', (2.8, 1, 9.4), (1, 9, 1), 'copper', None),
    ('steam_gauge', 'steam', (-1, 0.6, 12.2), (2, 1, 1), 'glass', None),
    ('steam_exhaust_r', 'steam_nozzle_r', (-1, 0, -1), (2, 3, 2), 'dark', (-3, 10, 10.2)),
    ('steam_exhaust_l', 'steam_nozzle_l', (-1, 0, -1), (2, 3, 2), 'dark', (3, 10, 10.2)),
    ('steam_valve', 'steam_valve', (-1, -1, 0), (2, 2, 1), 'brass', (0, 5.5, 12.2)),
    # eletrica: dois dutos com rotores
    ('fan_duct_r', 'electric', (-4.5, 5, 9.2), (4, 5, 2), 'dark', None),
    ('fan_duct_l', 'electric', (0.5, 5, 9.2), (4, 5, 2), 'dark', None),
    ('fan_rotor_r', 'electric_fan_r', (-1.5, -1.5, 0), (3, 3, 1), 'steel', (-2.5, 7.5, 11.2)),
    ('fan_rotor_l', 'electric_fan_l', (-1.5, -1.5, 0), (3, 3, 1), 'steel', (2.5, 7.5, 11.2)),
    ('fan_cable', 'electric', (-1, 1, 9.2), (2, 4, 1), 'copper', None),
    # combustivel: corpo da turbina, entrada, bocal e chama
    ('jet_body', 'fuel', (-2, 1, 9.2), (4, 8, 4), 'steel', None),
    ('jet_intake', 'fuel', (-2.5, -0.5, 9.0), (5, 2, 5), 'dark', None),
    ('jet_nozzle', 'fuel_nozzle', (-1.5, 0, -1.5), (3, 3, 3), 'dark', (0, 9, 11.2)),
    ('jet_flame', 'fuel_flame', (-1, 3, -1), (2, 2, 2), 'flame', (0, 9, 11.2)),
    # hibrida: turbina menor de um lado e uma ventoinha do outro
    ('hy_jet', 'hybrid', (-4.2, 1, 9.2), (3, 8, 3), 'steel', None),
    ('hy_nozzle', 'hybrid_nozzle', (-1, 0, -1), (2, 3, 2), 'dark', (-2.7, 9, 10.7)),
    ('hy_flame', 'hybrid_flame', (-0.5, 3, -0.5), (1, 2, 1), 'flame', (-2.7, 9, 10.7)),
    ('hy_duct', 'hybrid', (0, 4, 9.2), (4, 5, 2), 'dark', None),
    ('hy_rotor', 'hybrid_fan', (-1.5, -1.5, 0), (3, 3, 1), 'steel', (2, 6.5, 11.2)),
]

def pack():
    x = y = shelf = 0
    out = {}
    for name, _, _, (w, h, d), _, _ in PARTS:
        uw, uh = 2 * d + 2 * w, d + h
        if x + uw > W:
            x, y, shelf = 0, y + shelf, 0
        out[name] = (x, y)
        x += uw
        shelf = max(shelf, uh)
    assert y + shelf <= H, 'textura pequena'
    return out

def paint(t, u, v, w, h, d, mat, seed):
    r = MAT[mat]
    g = random.Random(seed)
    faces = [(u + d, v, w, d, 3), (u + d + w, v, w, d, 1),          # cima, baixo
             (u, v + d, d, h, 2), (u + d, v + d, w, h, 2), (u + d + w, v + d, d, h, 2), (u + 2 * d + w, v + d, w, h, 2)]
    for fx, fy, fw, fh, tone in faces:
        for yy in range(int(fy), int(fy + fh)):
            for xx in range(int(fx), int(fx + fw)):
                c = r[tone]
                k = g.random()
                if mat in ('glow', 'flame'):
                    c = r[4] if k < 0.5 else r[3]
                elif k < 0.12:
                    c = r[max(0, tone - 1)]
                elif k < 0.2:
                    c = r[min(4, tone + 1)]
                edge = xx in (int(fx), int(fx + fw) - 1) or yy in (int(fy), int(fy + fh) - 1)
                if edge and fw > 2 and fh > 2 and mat not in ('glow', 'flame', 'glass'):
                    c = r[max(0, tone - 1)]
                t.px(xx, yy, c)
        if mat in ('steel', 'brass', 'copper') and fw >= 4 and fh >= 4:
            for px, py in ((fx + 1, fy + 1), (fx + fw - 2, fy + 1), (fx + 1, fy + fh - 2), (fx + fw - 2, fy + fh - 2)):
                t.px(int(px), int(py), BRASS[4] if mat != 'brass' else STEEL[4])

def main():
    offs = pack()
    t = Tex(W, H)
    for i, (name, _, _, (w, h, d), mat, _) in enumerate(PARTS):
        paint(t, offs[name][0], offs[name][1], w, h, d, mat, 90 + i)
    os.makedirs(os.path.dirname(TEX), exist_ok=True)
    t.im.save(TEX)
    lines = []
    for name, group, (ox, oy, oz), (w, h, d), mat, pivot in PARTS:
        u, v = offs[name]
        pose = 'PartPose.ZERO' if pivot is None else f'PartPose.offset({pivot[0]:.2f}F, {pivot[1]:.2f}F, {pivot[2]:.2f}F)'
        lines.append(f'        root.addOrReplaceChild("{name}", CubeListBuilder.create().texOffs({u}, {v}).addBox({ox:.2f}F, {oy:.2f}F, {oz:.2f}F, {w}.00F, {h}.00F, {d}.00F), {pose});')
    groups = {}
    for name, group, *_ in PARTS:
        groups.setdefault(group, []).append(name)
    gmap = ',\n            '.join(f'Map.entry("{g}", List.of({", ".join(chr(34) + n + chr(34) for n in ns)}))' for g, ns in groups.items())
    java = f'''package com.mechanica.client.backpack;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Malha da Mochila Mecanica nas costas (pixels do corpo do jogador, costas em +z). Gerada por tools/art/backpack_model.py
 * junto com a textura: nao editar a mao.
 */
public final class BackpackMesh {{
    private BackpackMesh() {{}}

    /** Pecas por grupo: o grupo aparece quando o que ele representa esta instalado. */
    public static final Map<String, List<String>> GROUPS = Map.ofEntries(
            {gmap});

    public static LayerDefinition create() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{chr(10).join(lines)}
        return LayerDefinition.create(mesh, {W}, {H});
    }}
}}
'''
    open(JAVA, 'w').write(java)
    print(len(PARTS), 'pecas,', len(groups), 'grupos')

if __name__ == '__main__':
    main()
