package com.mechanica.client.structure;

import com.mechanica.client.render.PartDrawer;
import com.mechanica.client.render.QuadList;
import com.mechanica.structures.entity.StructureEntity.VisibleBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3dc;

/**
 * O que nao se mexe dentro de uma estrutura, ja escolhido uma vez: as faces de cada bloco, menos as tapadas pelos vizinhos. Procurar
 * modelo por modelo a cada quadro custava cerca de 1 ms por veiculo.
 */
final class StructureMesh {
    private static final long SEED = 42L;

    /** Faces de um bloco num tipo de desenho. @param tint cor do bloco, para as faces que a usam */
    private record Piece(int x, int y, int z, int tint, QuadList quads) {}

    private final Object models;
    private final List<VisibleBlock> source;
    private final Map<RenderType, List<Piece>> pieces = new LinkedHashMap<>();
    /** Desenhados pelo jogo, como baus. */
    private final List<VisibleBlock> special = new ArrayList<>();
    private final List<VisibleBlock> moving = new ArrayList<>();

    StructureMesh(List<VisibleBlock> blocks) {
        Minecraft game = Minecraft.getInstance();
        this.models = game.getModelManager().getMissingModel();
        this.source = blocks;
        BlockRenderDispatcher dispatcher = game.getBlockRenderer();
        RandomSource random = RandomSource.create();
        for (VisibleBlock b : blocks) {
            if (PartDrawer.moves(b.state())) {
                moving.add(b);
            }
            if (b.state().getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED) {
                special.add(b);
            } else if (b.state().getRenderShape() == RenderShape.MODEL) {
                bake(b, dispatcher.getBlockModel(b.state()), random, game.getBlockColors().getColor(b.state(), null, null, 0));
            }
        }
    }

    private void bake(VisibleBlock b, BakedModel model, RandomSource random, int tint) {
        random.setSeed(SEED);
        for (RenderType layer : model.getRenderTypes(b.state(), random, ModelData.EMPTY)) {
            List<BakedQuad> quads = new ArrayList<>();
            for (Direction side : Direction.values()) {
                if ((b.covered() & 1 << side.ordinal()) == 0) {
                    random.setSeed(SEED);
                    quads.addAll(model.getQuads(b.state(), side, random, ModelData.EMPTY, layer));
                }
            }
            random.setSeed(SEED);
            quads.addAll(model.getQuads(b.state(), null, random, ModelData.EMPTY, layer));
            if (!quads.isEmpty()) {
                pieces.computeIfAbsent(RenderTypeHelper.getEntityRenderType(layer, false), t -> new ArrayList<>())
                        .add(new Piece(b.pos().x(), b.pos().y(), b.pos().z(), tint, new QuadList(quads)));
            }
        }
    }

    /** Falso se os blocos ou os pacotes de texturas mudaram. */
    boolean fits(List<VisibleBlock> blocks) {
        return source == blocks && models == Minecraft.getInstance().getModelManager().getMissingModel();
    }

    /** Blocos com pecas que se mexem. */
    List<VisibleBlock> moving() {
        return moving;
    }

    /** @param center canto da grade em relacao a origem do desenho, com o sinal trocado; {@code distance}: ate a estrutura (blocos) */
    void draw(Vector3dc center, PoseStack poses, MultiBufferSource buffers, int light, double distance) {
        QuadList.Eye eye = QuadList.eye(poses.last(), distance);
        pieces.forEach((type, list) -> {
            VertexConsumer out = buffers.getBuffer(type);
            for (Piece p : list) {
                poses.pushPose();
                poses.translate(p.x - center.x(), p.y - center.y(), p.z - center.z());
                PoseStack.Pose pose = poses.last();
                float red = FastColor.ARGB32.red(p.tint) / 255.0F;
                float green = FastColor.ARGB32.green(p.tint) / 255.0F;
                float blue = FastColor.ARGB32.blue(p.tint) / 255.0F;
                p.quads.draw(pose, out, red, green, blue, light, OverlayTexture.NO_OVERLAY, eye.from((float) (p.x - center.x()), (float) (p.y - center.y()), (float) (p.z - center.z())));
                poses.popPose();
            }
        });
        for (VisibleBlock b : special) {
            poses.pushPose();
            poses.translate(b.pos().x() - center.x(), b.pos().y() - center.y(), b.pos().z() - center.z());
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(b.state(), poses, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            poses.popPose();
        }
    }
}
