package com.mechanica.client.render;

import com.mechanica.client.structure.TetherRenderer;
import com.mechanica.electrical.minecraft.SpanNetwork;
import com.mechanica.electrical.minecraft.WindTurbineBlock;
import com.mechanica.electrical.minecraft.WindTurbineBlockEntity;
import com.mechanica.industrial.minecraft.WindmillBlock;
import com.mechanica.industrial.minecraft.WindmillBlockEntity;
import com.mechanica.renewable.Sun;
import com.mechanica.renewable.minecraft.AnemometerBlockEntity;
import com.mechanica.electrical.minecraft.SolarPanelBlockEntity;
import com.mechanica.renewable.minecraft.Breeze;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Desenho do que gira com o vento e o sol: a cabeca do moinho com as velas e a cauda, a nacele da turbina com as pas, o painel
 * que segue o sol, as conchas do anemometro, e os cabos aereos entre os postes.
 */
public final class RenewableDrawer {
    /** Modelos de {@code block/part/}. */
    public static final List<String> MODELS = RenewableParts.MODELS;
    /** Comprimento da vela no desenho, do meio do bloco a ponta (blocos). */
    private static final float DRAWN_SAIL = 1.5F;
    /** Os eixos do mod giram rapido; a cabeca de um moinho de verdade, devagar. */
    private static final double MILL_GEAR = 0.12;
    private static final float[] LINE = {0.16F, 0.16F, 0.18F};

    private RenewableDrawer() {}

    private static void yawed(PoseStack poses, double yaw) {
        poses.translate(0.5F, 0.5F, 0.5F);
        poses.mulPose(new Quaternionf().rotationY((float) -yaw));
        poses.translate(-0.5F, -0.5F, -0.5F);
    }

    /** Cabeca do moinho; {@code pos} nulo no catalogo, virada para onde foi posta. */
    static void windmill(BlockState state, BlockPos pos, double shaftAngle, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        WindmillBlockEntity be = pos != null && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(pos) instanceof WindmillBlockEntity w ? w : null;
        double yaw = be != null ? be.shownYaw(state) : WindmillBlock.facingYaw(state);
        poses.pushPose();
        yawed(poses, yaw);
        PartDrawer.model("windmill_head", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        if (state.getValue(WindmillBlock.TAIL)) {
            PartDrawer.model("windmill_tail_vane", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        }
        int n = state.getValue(WindmillBlock.SAILS);
        float spin = (float) (shaftAngle * MILL_GEAR);
        float stretch = (float) (WindmillBlockEntity.RADIUS / DRAWN_SAIL);
        for (int i = 0; i < n; i++) {
            poses.pushPose();
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(new Quaternionf().rotationZ(spin + (float) (i * 2.0 * Math.PI / n)));
            poses.scale(stretch, stretch * 0.6F, 1.0F);
            poses.translate(-0.5F, -0.5F, -0.5F);
            PartDrawer.model("windmill_sail", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
            poses.popPose();
        }
        poses.popPose();
    }

    /** Verdadeiro para os blocos daqui que o catalogo precisa desenhar a parte. */
    static boolean drawn(BlockState state) {
        return state.getBlock() instanceof WindTurbineBlock || state.getBlock() instanceof com.mechanica.renewable.minecraft.AnemometerBlock
                || state.getBlock() instanceof com.mechanica.electrical.minecraft.SolarPanelBlock p && p.tracking();
    }

    /** No catalogo, fora do mundo: turbina virada para onde foi posta, rastreador deitado, conchas girando com o eixo da cena. */
    static void loose(BlockState state, double shaft, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (state.getBlock() instanceof WindTurbineBlock) {
            poses.pushPose();
            yawed(poses, Breeze.yaw(state.getValue(WindTurbineBlock.FACING)));
            turbine(state, shaft * 0.3, false, poses, buffers, light, overlay);
            poses.popPose();
        } else if (state.getBlock() instanceof com.mechanica.renewable.minecraft.AnemometerBlock) {
            poses.pushPose();
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(new Quaternionf().rotationY((float) -shaft));
            poses.translate(-0.5F, -0.5F, -0.5F);
            PartDrawer.model("anemometer_cups", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
            poses.popPose();
        } else {
            PartDrawer.model("solar_tracker_panel", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        }
    }

    private static void turbine(BlockState state, double spin, boolean feathered, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        PartDrawer.model("wind_nacelle", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        int n = state.getValue(WindTurbineBlock.BLADES);
        var blade = WindTurbineBlock.blade(state);
        float stretch = (0.5F + blade.length()) / 1.5F;
        String model = "rotor_blade_" + blade.name().toLowerCase(Locale.ROOT);
        poses.pushPose();
        poses.translate(0.0F, 0.0F, -0.3F); // o cubo fica na frente da nacele
        for (int i = 0; i < n; i++) {
            poses.pushPose();
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(new Quaternionf().rotationZ((float) spin + (float) (i * 2.0 * Math.PI / n)));
            poses.mulPose(new Quaternionf().rotationX(feathered ? 1.4F : 0.0F)); // pas de lado na tempestade
            poses.scale(stretch, 1.0F, 1.0F);
            poses.translate(-0.5F, -0.5F, -0.5F);
            PartDrawer.model(model, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
            poses.popPose();
        }
        poses.popPose();
    }

    /** Nacele com as pas; gira para o vento. */
    public static final class Turbine implements BlockEntityRenderer<WindTurbineBlockEntity> {
        public Turbine(BlockEntityRendererProvider.Context context) {}

        @Override
        public int getViewDistance() {
            return 160;
        }

        @Override
        public AABB getRenderBoundingBox(WindTurbineBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(1.0 + WindTurbineBlock.blade(be.getBlockState()).length());
        }

        @Override
        public void render(WindTurbineBlockEntity be, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
            poses.pushPose();
            yawed(poses, be.shownYaw());
            turbine(be.getBlockState(), be.spin(partialTick), be.feathered(), poses, buffers, light, overlay);
            poses.popPose();
        }
    }

    /** O painel do rastreador, inclinado para o sol. */
    public static final class Tracker implements BlockEntityRenderer<SolarPanelBlockEntity> {
        public Tracker(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(SolarPanelBlockEntity be, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof com.mechanica.electrical.minecraft.SolarPanelBlock p) || !p.tracking() || be.getLevel() == null) {
                return;
            }
            float tilt = (float) Math.clamp(Sun.trackerTilt(be.getLevel().getDayTime()), -1.05, 1.05);
            poses.pushPose();
            poses.translate(0.5F, 0.75F, 0.5F);
            poses.mulPose(new Quaternionf().rotationZ(tilt));
            poses.translate(-0.5F, -0.75F, -0.5F);
            PartDrawer.model("solar_tracker_panel", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
            poses.popPose();
        }
    }

    /** As conchas giram com o vento. */
    public static final class Cups implements BlockEntityRenderer<AnemometerBlockEntity> {
        public Cups(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(AnemometerBlockEntity be, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
            poses.pushPose();
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(new Quaternionf().rotationY((float) -be.spin(partialTick)));
            poses.translate(-0.5F, -0.5F, -0.5F);
            PartDrawer.model("anemometer_cups", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
            poses.popPose();
        }
    }

    /** Cabos aereos: da ponta de um isolador a do outro, pendurados. */
    public static void spans(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || SpanNetwork.shown().isEmpty()) {
            return;
        }
        PoseStack poses = event.getPoseStack();
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poses.pushPose();
        poses.translate(-eye.x, -eye.y, -eye.z);
        for (SpanNetwork.Shown s : SpanNetwork.shown()) {
            Vector3d a = new Vector3d(s.a().getX() + 0.5, s.a().getY() + 0.95, s.a().getZ() + 0.5);
            Vector3d b = new Vector3d(s.b().getX() + 0.5, s.b().getY() + 0.95, s.b().getZ() + 0.5);
            if (a.distanceSquared(eye.x, eye.y, eye.z) > 200 * 200 && b.distanceSquared(eye.x, eye.y, eye.z) > 200 * 200) {
                continue;
            }
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2));
            TetherRenderer.drawCable(poses, buffers, a, b, s.meters(), LINE, 0.03, light);
        }
        poses.popPose();
    }
}
