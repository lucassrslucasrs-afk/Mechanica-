package com.mechanica.client.structure;

import org.joml.Quaterniondc;
import com.mechanica.structures.vehicle.Limbs;
import java.util.List;
import java.util.ArrayList;
import com.mechanica.client.render.LinkDrawer;
import com.mechanica.client.render.PartDrawer;
import com.mechanica.client.render.TrackDrawer;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.buoyancy.WaterSurface;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.StructureReplica;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Desenha os blocos visiveis de uma estrutura com os modelos do proprio jogo, na pose suavizada. */
public final class StructureEntityRenderer extends EntityRenderer<StructureEntity> {
    /** Distancia entre a folha e a agua (m). */
    private static final double GAP = 0.03;
    /** Cosseno da inclinacao ate onde o casco ainda esconde a agua. */
    private static final double LEAST_UPRIGHT = 0.5;

    private final Map<StructureEntity, Drawn> meshes = new WeakHashMap<>();
    private static final Vector3dc CORNER = new Vector3d();

    /** Um desenho por parte que se mexe. @param source os blocos de que ele saiu */
    private record Drawn(List<StructureEntity.VisibleBlock> source, List<List<StructureEntity.VisibleBlock>> blocks, List<StructureMesh> parts) {
        static Drawn of(StructureEntity entity, Limbs limbs) {
            List<StructureEntity.VisibleBlock> all = entity.visibleBlocks();
            List<List<StructureEntity.VisibleBlock>> blocks = new ArrayList<>();
            for (int i = 0; i < (limbs == null ? 1 : limbs.size()); i++) {
                int limb = i;
                blocks.add(limbs == null ? all : all.stream().filter(b -> limbs.limbOf(b.pos()) == limb).toList());
            }
            return new Drawn(all, blocks, blocks.stream().map(StructureMesh::new).toList());
        }

        boolean fits(StructureEntity entity, Limbs limbs) {
            return source == entity.visibleBlocks() && parts.size() == (limbs == null ? 1 : limbs.size()) && parts.get(0).fits(blocks.get(0));
        }
    }

    /** Da grade da parte principal para a de outra. */
    private static void bend(PoseStack poses, Limbs limbs, int limb) {
        if (limb != 0) {
            Vector3dc shift = limbs.shift(limb);
            Quaterniondc q = limbs.turn(limb);
            poses.translate(shift.x(), shift.y(), shift.z());
            poses.mulPose(new Quaternionf((float) q.x(), (float) q.y(), (float) q.z(), (float) q.w()));
        }
    }

    public StructureEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(StructureEntity entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        StructureReplica replica = entity.replica();
        if (replica == null) {
            return; // os blocos ainda nao chegaram
        }
        // o jogo ja levou a origem ao centro de massa interpolado; falta girar e voltar ao canto da grade
        BodyState pose = replica.rendered(partialTick);
        Quaterniond q = pose.orientation();
        Vector3dc center = replica.mass().center();
        poses.pushPose();
        poses.mulPose(new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w));
        Limbs limbs = entity.drawn(partialTick);
        Drawn mesh = meshes.get(entity);
        if (mesh == null || !mesh.fits(entity, limbs)) {
            mesh = Drawn.of(entity, limbs);
            meshes.put(entity, mesh);
        }
        double distance = Math.max(0.0, Math.sqrt(entityRenderDispatcher.distanceToSqr(entity)) - replica.halfExtents().length());
        poses.pushPose();
        poses.translate(-center.x(), -center.y(), -center.z());
        for (int i = 0; i < mesh.parts().size(); i++) {
            poses.pushPose();
            bend(poses, limbs, i);
            draw(entity, mesh.parts().get(i), partialTick, poses, buffers, light, distance);
            poses.popPose();
        }
        for (StructureEntity.VisibleBelt b : entity.belts()) {
            poses.pushPose();
            bend(poses, limbs, limbs == null ? 0 : limbs.limbOf(b.from()));
            poses.translate(b.from().x(), b.from().y(), b.from().z());
            Vec3i to = new Vec3i(b.to().x() - b.from().x(), b.to().y() - b.from().y(), b.to().z() - b.from().z());
            LinkDrawer.draw(b.kind(), b.state(), b.other(), to, entity.motions().angle(b.part(), partialTick), poses, buffers, light, light, OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
        poses.popPose();
        hold(entity, pose, center, poses, buffers);
        poses.popPose();
        super.render(entity, yaw, partialTick, poses, buffers, light);
    }

    /** Uma parte, com a origem do desenho no canto da grade de blocos. */
    private static void draw(StructureEntity entity, StructureMesh mesh, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, double distance) {
        mesh.draw(CORNER, poses, buffers, light, distance);
        for (StructureEntity.VisibleBlock b : mesh.moving()) {
            poses.pushPose();
            poses.translate(b.pos().x(), b.pos().y(), b.pos().z());
            PartDrawer.drawAt(b.state(), (b.pos().x() + b.pos().y() + b.pos().z()) % 2 != 0, entity.motions().angle(b.part(), partialTick),
                    entity.motions().angle(b.turn(), partialTick), new TrackDrawer.Drop(entity.motions().angle(b.spring(), partialTick), sag(entity, b.left(), b, partialTick), sag(entity, b.right(), b, partialTick)), b.brakes(), poses, buffers, light, OverlayTexture.NO_OVERLAY, distance);
            poses.popPose();
        }
    }

    /** Quanto a roda vizinha da esteira desceu; sem vizinha, o mesmo que esta. */
    private static double sag(StructureEntity entity, int spring, StructureEntity.VisibleBlock b, float partialTick) {
        return entity.motions().angle(spring < 0 ? b.spring() : spring, partialTick);
    }

    /**
     * Folha invisivel rente a agua do mundo, so onde o casco esta seco: o jogo desenha a agua depois, e ela nao passa por onde a folha
     * esta. O mesmo truque do bote, mas serve tambem para quem olha de dentro do porao, com a agua acima da cabeca.
     */
    private void hold(StructureEntity entity, BodyState pose, Vector3dc center, PoseStack poses, MultiBufferSource buffers) {
        Set<GridPos> dry = entity.hold();
        Vector3d up = pose.orientation().transformInverse(new Vector3d(0.0, 1.0, 0.0), new Vector3d()); // o alto do mundo, na grade local
        if (dry.isEmpty() || entity.waterLevel() == WaterSurface.NONE || up.y < LEAST_UPRIGHT) {
            return;
        }
        boolean above = entityRenderDispatcher.camera.getPosition().y > entity.waterLevel();
        double level = entity.waterLevel() + (above ? GAP : -GAP) - pose.position().y;
        VertexConsumer out = buffers.getBuffer(RenderType.waterMask());
        PoseStack.Pose at = poses.last();
        for (GridPos p : dry) {
            double x = p.x() - center.x();
            double z = p.z() - center.z();
            double middle = (level - up.x * (x + 0.5) - up.z * (z + 0.5)) / up.y;
            if (Math.floor(middle + center.y()) != p.y()) { // so a celula que a superficie atravessa
                continue;
            }
            for (int i = 0; i < 4; i++) {
                int k = above ? i : 3 - i; // visivel do lado da camera
                double cx = x + (k > 1 ? 1.0 : 0.0);
                double cz = z + (k == 1 || k == 2 ? 1.0 : 0.0);
                out.addVertex(at, (float) cx, (float) ((level - up.x * cx - up.z * cz) / up.y), (float) cz);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(StructureEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
