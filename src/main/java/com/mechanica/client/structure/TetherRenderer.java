package com.mechanica.client.structure;

import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.sync.StructureReplica;
import com.mechanica.structures.minecraft.TetherNetwork;
import com.mechanica.structures.tether.TetherKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Desenha cabos, barras e molas como fitas cruzadas (o mesmo jeito da guia de laco): o cabo frouxo cai numa curva, esticado
 * fica reto; a barra e uma haste grossa; a mola, uma espiral que estica e encolhe.
 */
public final class TetherRenderer {
    private static final int SEGMENTS = 24;

    private TetherRenderer() {}

    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || TetherNetwork.shown().isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poses = event.getPoseStack();
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poses.pushPose();
        poses.translate(-eye.x, -eye.y, -eye.z);
        for (TetherNetwork.Shown t : TetherNetwork.shown()) {
            Vector3d a = where(mc, t.a(), partial);
            Vector3d b = where(mc, t.b(), partial);
            if (a == null || b == null || a.distanceSquared(eye.x, eye.y, eye.z) > 160 * 160) {
                continue;
            }
            Vector3d[] path = path(t.kind(), a, b, t.length());
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2));
            float[] color = switch (t.kind()) {
                case CABLE -> new float[] {0.22F, 0.22F, 0.24F};
                case ROPE -> new float[] {0.62F, 0.50F, 0.32F};
                case TOW_BAR -> new float[] {0.55F, 0.36F, 0.16F};
                case SPRING -> new float[] {0.72F, 0.72F, 0.70F};
            };
            double half = switch (t.kind()) {
                case CABLE -> 0.035;
                case ROPE -> 0.03;
                case TOW_BAR -> 0.09;
                case SPRING -> 0.03;
            };
            ribbon(poses, buffers, path, half, true, color, light);
            ribbon(poses, buffers, path, half, false, color, light);
        }
        poses.popPose();
    }

    /** Um cabo pendurado de {@code a} a {@code b} (ja com a camera descontada no {@code poses}). */
    public static void drawCable(PoseStack poses, MultiBufferSource.BufferSource buffers, Vector3d a, Vector3d b, double length, float[] color, double half, int light) {
        Vector3d[] path = path(TetherKind.CABLE, a, b, length);
        ribbon(poses, buffers, path, half, true, color, light);
        ribbon(poses, buffers, path, half, false, color, light);
    }

    /** Meio do bloco da ponta, agora (no veiculo, na pose interpolada). */
    private static Vector3d where(Minecraft mc, TetherNetwork.ShownEnd e, float partial) {
        Vector3d local = new Vector3d(e.pos().x() + 0.5, e.pos().y() + 0.5, e.pos().z() + 0.5);
        if (e.entity() < 0) {
            return local;
        }
        Entity entity = mc.level.getEntity(e.entity());
        if (!(entity instanceof StructureEntity s) || s.replica() == null) {
            return null;
        }
        StructureReplica replica = s.replica();
        BodyState pose = replica.rendered(partial);
        Quaterniond q = pose.orientation();
        Vector3dc center = replica.mass().center();
        Vec3 at = entity.getPosition(partial);
        return q.transform(local.sub(center)).add(at.x, at.y, at.z);
    }

    /** Pontos ao longo da ligacao. */
    static Vector3d[] path(TetherKind kind, Vector3dc a, Vector3dc b, double length) {
        Vector3d[] p = new Vector3d[SEGMENTS + 1];
        double d = a.distance(b);
        double sag = kind.slack() && length > d ? Math.min(0.5 * Math.sqrt(length * length - d * d), length) : 0.0;
        Vector3d axis = new Vector3d(b).sub(a);
        Vector3d side = Math.abs(axis.y) < 0.95 * d ? new Vector3d(axis).cross(0, 1, 0) : new Vector3d(axis).cross(1, 0, 0);
        side.normalize();
        Vector3d up = new Vector3d(side).cross(axis).normalize();
        int turns = Math.max(4, (int) Math.round(length * 3.0));
        for (int i = 0; i <= SEGMENTS; i++) {
            double s = (double) i / SEGMENTS;
            Vector3d q = new Vector3d(a).lerp(b, s);
            q.y -= 4.0 * sag * s * (1.0 - s); // parabola: cai no meio
            if (kind == TetherKind.SPRING && i > 0 && i < SEGMENTS) {
                double ang = 2.0 * Math.PI * turns * s;
                q.fma(0.18 * Math.cos(ang), side).fma(0.18 * Math.sin(ang), up);
            }
            p[i] = q;
        }
        if (kind == TetherKind.SPRING) { // mais pontos para a espiral
            Vector3d[] fine = new Vector3d[turns * 8 + 1];
            for (int i = 0; i < fine.length; i++) {
                double s = (double) i / (fine.length - 1);
                Vector3d q = new Vector3d(a).lerp(b, s);
                if (i > 0 && i < fine.length - 1) {
                    double ang = 2.0 * Math.PI * turns * s;
                    q.fma(0.18 * Math.cos(ang), side).fma(0.18 * Math.sin(ang), up);
                }
                fine[i] = q;
            }
            return fine;
        }
        return p;
    }

    /** Uma fita ao longo do caminho, de pe ou deitada; duas cruzadas parecem um cabo de qualquer lado. */
    private static void ribbon(PoseStack poses, MultiBufferSource.BufferSource buffers, Vector3d[] path, double half, boolean flat, float[] c, int light) {
        VertexConsumer v = buffers.getBuffer(RenderType.leash());
        Matrix4f m = poses.last().pose();
        for (int i = 0; i < path.length; i++) {
            Vector3d dir = new Vector3d(path[Math.min(i + 1, path.length - 1)]).sub(path[Math.max(i - 1, 0)]);
            Vector3d w = flat ? new Vector3d(dir).cross(0, 1, 0) : new Vector3d(0, 1, 0);
            if (flat && w.lengthSquared() < 1.0e-8) {
                w.set(1, 0, 0);
            }
            if (!flat && Math.abs(dir.normalize(new Vector3d()).y) > 0.9) {
                w.set(0, 0, 1);
            }
            w.normalize(half);
            float shade = (i % 2 == 0) ? 1.0F : 0.82F; // listras, como a guia
            Vector3d p = path[i];
            v.addVertex(m, (float) (p.x + w.x), (float) (p.y + w.y), (float) (p.z + w.z)).setColor(c[0] * shade, c[1] * shade, c[2] * shade, 1.0F).setLight(light);
            v.addVertex(m, (float) (p.x - w.x), (float) (p.y - w.y), (float) (p.z - w.z)).setColor(c[0] * shade, c[1] * shade, c[2] * shade, 1.0F).setLight(light);
        }
        buffers.endBatch(RenderType.leash()); // cada fita e uma tira propria
    }
}
