package com.mechanica.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Faces de um modelo, das mais largas para as mais finas. No mundo, ficam de fora as que nao dariam um ponto na tela e as que estao de
 * costas para quem olha, que a placa de video jogaria fora depois de todo o trabalho.
 */
public final class QuadList {
    /** Inteiros por vertice nos dados do jogo; os tres primeiros sao a posicao. */
    private static final int STRIDE = 8;
    /** Largura (blocos) que ocupa um ponto da tela, por bloco de distancia: 1080 linhas em 70 graus. */
    private static final float PIXEL = 1.0F / 770.0F;

    /** Com o Iris as sombras sao desenhadas do ponto de vista do sol: as costas de um lado sao a frente do outro. */
    private static final boolean CULL = !ModList.get().isLoaded("iris");

    private record Sized(BakedQuad quad, float width) {}

    /** De onde se olha, na grade do modelo. @param finest faces mais finas que isto (blocos) ficam de fora */
    public record Eye(float x, float y, float z, float finest) {
        /** O mesmo olho, para um modelo deslocado. */
        public Eye from(float dx, float dy, float dz) {
            return new Eye(x - dx, y - dy, z - dz, finest);
        }
    }

    private final BakedQuad[] quads;
    private final float[] widths;
    /** Plano de cada face: normal e distancia. */
    private final float[] planes;

    public QuadList(List<BakedQuad> found) {
        List<Sized> sorted = found.stream().map(q -> new Sized(q, width(q.getVertices()))).sorted(Comparator.comparingDouble(s -> -s.width())).toList();
        quads = new BakedQuad[sorted.size()];
        widths = new float[quads.length];
        planes = new float[4 * quads.length];
        for (int i = 0; i < quads.length; i++) {
            quads[i] = sorted.get(i).quad();
            widths[i] = sorted.get(i).width();
            plane(quads[i].getVertices(), i);
        }
    }

    /** Olho no mundo, onde o jogo desenha com a camera na origem. @param distance ate o que se desenha (blocos) */
    public static Eye eye(PoseStack.Pose pose, double distance) {
        Vector3f at = new Matrix4f(pose.pose()).invertAffine().transformPosition(new Vector3f());
        return new Eye(at.x, at.y, at.z, (float) Math.max(0.0, distance) * PIXEL);
    }

    private void plane(int[] data, int i) {
        float[] p = new float[9];
        for (int v = 0; v < 3; v++) {
            for (int k = 0; k < 3; k++) {
                p[3 * v + k] = Float.intBitsToFloat(data[v * STRIDE + k]);
            }
        }
        Vector3f n = new Vector3f(p[3] - p[0], p[4] - p[1], p[5] - p[2]).cross(p[6] - p[3], p[7] - p[4], p[8] - p[5]);
        planes[4 * i] = n.x;
        planes[4 * i + 1] = n.y;
        planes[4 * i + 2] = n.z;
        planes[4 * i + 3] = n.x * p[0] + n.y * p[1] + n.z * p[2];
    }

    /** O menor dos dois lados. */
    private static float width(int[] data) {
        return data.length < 3 * STRIDE ? Float.MAX_VALUE : Math.min(side(data, 0, 1), side(data, 1, 2));
    }

    private static float side(int[] data, int a, int b) {
        float sum = 0.0F;
        for (int i = 0; i < 3; i++) {
            float d = Float.intBitsToFloat(data[a * STRIDE + i]) - Float.intBitsToFloat(data[b * STRIDE + i]);
            sum += d * d;
        }
        return (float) Math.sqrt(sum);
    }

    /** @param eye nulo = todas as faces, para telas */
    public void draw(PoseStack.Pose pose, VertexConsumer out, float red, float green, float blue, int light, int overlay, Eye eye) {
        for (int i = 0; i < quads.length; i++) {
            if (eye != null) {
                if (widths[i] < eye.finest) {
                    return;
                }
                if (CULL && planes[4 * i] * eye.x + planes[4 * i + 1] * eye.y + planes[4 * i + 2] * eye.z < planes[4 * i + 3]) {
                    continue;
                }
            }
            boolean tinted = quads[i].isTinted();
            out.putBulkData(pose, quads[i], tinted ? red : 1.0F, tinted ? green : 1.0F, tinted ? blue : 1.0F, 1.0F, light, overlay, true);
        }
    }
}
