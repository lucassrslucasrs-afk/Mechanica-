package com.mechanica.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Faces de um modelo, das mais largas para as mais finas: de longe, as que nao dariam um ponto na tela ficam de fora. */
public final class QuadList {
    /** Inteiros por vertice nos dados do jogo; os tres primeiros sao a posicao. */
    private static final int STRIDE = 8;
    /** Largura (blocos) que ocupa um ponto da tela, por bloco de distancia: 1080 linhas em 70 graus. */
    private static final float PIXEL = 1.0F / 770.0F;

    private record Sized(BakedQuad quad, float width) {}

    private final BakedQuad[] quads;
    private final float[] widths;

    public QuadList(List<BakedQuad> found) {
        List<Sized> sorted = found.stream().map(q -> new Sized(q, width(q.getVertices()))).sorted(Comparator.comparingDouble(s -> -s.width())).toList();
        quads = new BakedQuad[sorted.size()];
        widths = new float[quads.length];
        for (int i = 0; i < quads.length; i++) {
            quads[i] = sorted.get(i).quad();
            widths[i] = sorted.get(i).width();
        }
    }

    /** A menor largura de uma face vista a esta distancia que ainda vale desenhar (blocos). */
    public static float finest(double distance) {
        return (float) distance * PIXEL;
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

    /** @param finest faces mais finas que isto ficam de fora; 0 = todas */
    public void draw(PoseStack.Pose pose, VertexConsumer out, float red, float green, float blue, int light, int overlay, float finest) {
        for (int i = 0; i < quads.length && widths[i] >= finest; i++) {
            boolean tinted = quads[i].isTinted();
            out.putBulkData(pose, quads[i], tinted ? red : 1.0F, tinted ? green : 1.0F, tinted ? blue : 1.0F, 1.0F, light, overlay, true);
        }
    }

    public void draw(PoseStack.Pose pose, VertexConsumer out, int light, float finest) {
        draw(pose, out, 1.0F, 1.0F, 1.0F, light, OverlayTexture.NO_OVERLAY, finest);
    }
}
