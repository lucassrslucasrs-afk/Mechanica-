package com.mechanica.client.structure;

import com.mechanica.client.render.BeltDrawer;
import com.mechanica.client.render.PartDrawer;
import com.mechanica.client.render.QuadList;
import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.sync.StructureReplica;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3dc;

/** Desenha os blocos visiveis de uma estrutura com os modelos do proprio jogo, na pose suavizada. */
public final class StructureEntityRenderer extends EntityRenderer<StructureEntity> {
    private final Map<StructureEntity, StructureMesh> meshes = new WeakHashMap<>();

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
        StructureMesh mesh = meshes.get(entity);
        if (mesh == null || !mesh.fits(entity.visibleBlocks())) {
            mesh = new StructureMesh(entity.visibleBlocks());
            meshes.put(entity, mesh);
        }
        float finest = QuadList.finest(Math.max(0.0, Math.sqrt(entityRenderDispatcher.distanceToSqr(entity)) - replica.halfExtents().length()));
        mesh.draw(center, poses, buffers, light, finest);
        for (StructureEntity.VisibleBlock b : mesh.moving()) {
            poses.pushPose();
            poses.translate(b.pos().x() - center.x(), b.pos().y() - center.y(), b.pos().z() - center.z());
            PartDrawer.drawAt(b.state(), (b.pos().x() + b.pos().y() + b.pos().z()) % 2 != 0, entity.motions().angle(b.part(), partialTick),
                    entity.motions().angle(b.turn(), partialTick), entity.motions().angle(b.spring(), partialTick), poses, buffers, light, OverlayTexture.NO_OVERLAY, finest);
            poses.popPose();
        }
        for (StructureEntity.VisibleBelt b : entity.belts()) {
            poses.pushPose();
            poses.translate(b.from().x() - center.x(), b.from().y() - center.y(), b.from().z() - center.z());
            Vec3i to = new Vec3i(b.to().x() - b.from().x(), b.to().y() - b.from().y(), b.to().z() - b.from().z());
            BeltDrawer.draw(b.kind(), b.axis(), to, entity.motions().angle(b.part(), partialTick), poses, buffers, light, light, OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
        poses.popPose();
        super.render(entity, yaw, partialTick, poses, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(StructureEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
