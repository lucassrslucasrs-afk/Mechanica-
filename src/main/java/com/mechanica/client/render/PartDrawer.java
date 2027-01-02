package com.mechanica.client.render;

import com.mechanica.automation.minecraft.ShaftActuatorBlock;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.ShaftParts;
import com.mechanica.registry.Ids;
import com.mechanica.structures.minecraft.AirfoilBlock;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.structures.minecraft.CockpitBlock;
import com.mechanica.structures.minecraft.PropellerBlock;
import com.mechanica.structures.minecraft.RotorHubBlock;
import com.mechanica.structures.minecraft.ScrewBlock;
import com.mechanica.structures.minecraft.VehicleEngineBlock;
import com.mechanica.structures.minecraft.SuspensionBlock;
import com.mechanica.structures.minecraft.JointBlock;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.TrackBlock;
import com.mechanica.structures.vehicle.JointKind;
import com.mechanica.structures.vehicle.JointSpec;
import com.mechanica.structures.vehicle.Limbs;
import org.joml.Vector3d;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.vehicle.PropellerSize;
import com.mechanica.structures.minecraft.VehiclePartBlockEntity;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.Wheel;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Desenha as pecas moveis de um bloco, viradas como o modelo parado dele. */
public final class PartDrawer {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final float QUARTER = (float) (Math.PI / 2.0);
    private static final int SIDES = 4;
    /** Quanto o volante do painel gira para cada giro das rodas. */
    private static final double STEERING_WHEEL = 4.0;
    /** Peca da mesa de moldagem, desenhada a parte. */
    static final String CAST_METAL = "cast_metal";
    /** Pecas da suspensao: a manga que segura o eixo e uma mola por dureza, na ordem de {@code Suspension}. */
    static final String KNUCKLE = "wheel_knuckle";
    static final List<String> SPRINGS = List.of("wheel_spring_normal", "wheel_spring_soft", "wheel_spring_firm");
    /** Final do nome de cada tamanho da roda simples em {@link MovingParts}. */
    private static final List<String> PLAIN = List.of("", "_medium", "_large");
    /** Onde a mola prende no suporte e o comprimento dela com o veiculo parado (blocos). */
    private static final float SPRING_TOP = 14.0F * PIXEL;
    private static final double SPRING_LENGTH = 5.0 * PIXEL;
    private static final double MIN_SPRING = 0.3;
    /** Perna do trem de pouso, do alto do bloco ate o eixo baixado (blocos). */
    static final String STRUT = "gear_strut";
    private static final String AIR_BAG = "air_bag";
    private static final String STRUT_ROD = "hydraulic_strut";
    private static final String CYLINDER_ROD = "hydraulic_cylinder_rod";
    private static final String DAMPER = "damper_rod";
    private static final double STRUT_LENGTH = 21.0 * PIXEL;

    /** Em telas nao ha camera: desenha todas as faces. */
    private static final double EVERY_FACE = -1.0;
    private static final long SEED = 42L;
    /** Maior diametro que cabe num modelo (blocos), e altura do eixo da roda. */
    private static final int DRAWN = 3;
    private static final float AXLE = 7.0F * PIXEL;
    private static final List<Direction> SIDES_AND_NONE = Collections.unmodifiableList(Arrays.asList(Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null));
    /** Faces de cada peca, enquanto os modelos sao os mesmos. So na thread de desenho. */
    private static final Map<String, QuadList> PARTS = new HashMap<>();
    private static BakedModel loaded;

    private PartDrawer() {}

    /** Os modelos das pecas nao pertencem a nenhum estado de bloco: sem isto o jogo nao os carrega. */
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        MovingParts.models().forEach(m -> event.register(location(m)));
        AssemblyParts.models().forEach(m -> event.register(location(m)));
        event.register(location(CAST_METAL));
        event.register(location(KNUCKLE));
        event.register(location(STRUT));
        SPRINGS.forEach(m -> event.register(location(m)));
        rigModels().forEach(m -> event.register(location(m)));
        event.register(location(LinkDrawer.YOKE));
        event.register(location(LinkDrawer.TUBE));
        event.register(location(CableRenderer.PULSE));
        event.register(location(CableRenderer.RING));
        event.register(location(CableRenderer.STUB));
        event.register(location(ScrewPistonRenderer.HEAD));
        event.register(location(ScrewPistonRenderer.ROD));
        RenewableDrawer.MODELS.forEach(m -> event.register(location(m)));
        for (com.mechanica.structures.vehicle.RotorSpec.Blade b : com.mechanica.structures.vehicle.RotorSpec.Blade.values()) {
            event.register(location("rotor_blade_" + b.name().toLowerCase(java.util.Locale.ROOT)));
        }
    }

    private static ModelResourceLocation location(String model) {
        return ModelResourceLocation.standalone(Ids.id("block/part/" + model));
    }

    /** Pecas de um bloco do mundo, como estao agora. */
    static void draw(BlockState state, int brakes, BlockPos pos, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        double distance = poses.last().pose().getTranslation(new Vector3f()).length(); // no mundo, a camera e a origem
        if (state.getBlock() instanceof JointBlock) {
            joint(state, 0.0, poses, buffers, light, overlay, distance);
            return;
        }
        if (state.getBlock() instanceof TrackBlock) {
            track(state, 0.0, TrackDrawer.Drop.NONE, brakes, poses, buffers, light, overlay, distance);
            return;
        }
        if (state.getBlock() instanceof WheelBlock) {
            suspension(state, 0.0, brakes, poses, buffers, light, overlay, distance);
        }
        ClientMotion.Turning turning = ClientMotion.of(pos);
        double time = ClientMotion.time(partialTick);
        if (state.getBlock() instanceof com.mechanica.industrial.minecraft.WindmillBlock) {
            RenewableDrawer.windmill(state, pos, turning.shaft().angleAt(time), poses, buffers, light, overlay);
            return;
        }
        draw(state, (pos.getX() + pos.getY() + pos.getZ()) % 2 != 0, turning.shaft().angleAt(time), turning.work().angleAt(time), poses, buffers, light, overlay, distance);
    }

    /**
     * Blocos que fazem parte de um veiculo.
     *
     * @param odd paridade da soma das coordenadas, para os dentes encaixarem
     * @param angle giro da peca (rad); zero para as maquinas, que la ficam paradas
     * @param sag quanto a roda e as vizinhas dela na esteira desceram na suspensao (m); negativo = subiu
     * @param distance ate quem olha (blocos): de longe, faces finas ficam de fora
     * @param brakes freios de uma roda: ver {@link VehiclePartBlockEntity#brakes()}
     * @param steer quanto as rodas viraram (rad), positivo = direita; numa embreagem ou caixa de marchas, giro da saida
     */
    public static void drawAt(BlockState state, boolean odd, double angle, double steer, TrackDrawer.Drop sag, int brakes, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        if (state.getBlock() instanceof CockpitBlock) {
            double wheel = steer * STEERING_WHEEL;
            draw(state, odd, wheel, wheel, poses, buffers, light, overlay, distance);
            return;
        }
        if (state.getBlock() instanceof ShaftActuatorBlock) { // aqui o segundo angulo e o da ponta de saida
            draw(state, odd, angle / MovingParts.SLOW, steer / MovingParts.SLOW, poses, buffers, light, overlay, distance);
            return;
        }
        if (state.getBlock() instanceof JointBlock) { // aqui o segundo angulo e quanto ela dobrou
            joint(state, steer, poses, buffers, light, overlay, distance);
            return;
        }
        if (AssemblyRenderer.isLoosePart(state)) { // virabrequim, pistoes, rotor... de um motor montado por pecas, girando com o controlador
            AssemblyRenderer.drawLoose(state, angle / MovingParts.SLOW, angle / MovingParts.SLOW, poses, buffers, light, overlay);
            return;
        }
        double drop = sag.here();
        if (state.getBlock() instanceof TrackBlock) {
            track(state, angle, sag, brakes, poses, buffers, light, overlay, distance);
            return;
        }
        // os eixos andam junto com a roda, que gira na velocidade certa, e nao mais devagar como nas maquinas
        double shaft = ShaftParts.is(state) || state.getBlock() instanceof VehicleEngineBlock || state.getBlock() instanceof AssembledMotorBlock ? angle / MovingParts.SLOW : angle;
        poses.pushPose();
        around(poses, new Quaternionf().rotationY((float) -steer));
        if (state.getBlock() instanceof WheelBlock) {
            suspension(state, drop, brakes, poses, buffers, light, overlay, distance);
            poses.translate(0.0, -drop, 0.0);
        }
        draw(state, odd, shaft, shaft * ShaftParts.outputRatio(state), poses, buffers, light, overlay, distance);
        poses.popPose();
    }

    /** Verdadeiro se o bloco tem alguma peca desenhada por aqui. */
    public static boolean moves(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (state.getBlock() instanceof com.mechanica.industrial.minecraft.WindmillBlock || RenewableDrawer.drawn(state)) {
            return true;
        }
        if (state.getBlock() instanceof RotorHubBlock) { // as pas nao estao na lista de pecas: sem isto sumiam no veiculo montado
            return state.getValue(RotorHubBlock.BLADES) > 0;
        }
        return state.getBlock() instanceof WheelBlock || state.getBlock() instanceof JointBlock || id.getNamespace().equals(MechanicaConstants.MOD_ID)
                && (!MovingParts.of(shape(id.getPath(), state)).isEmpty() || !AssemblyParts.of(id.getPath()).isEmpty());
    }

    /** Giro de um eixo como aparece na tela: ver {@link MovingParts#SLOW}. */
    public static double shown(double angle) {
        return angle * MovingParts.SLOW;
    }

    /**
     * Blocos do manual, que nao estao em mundo nenhum.
     *
     * @param shaft giro do eixo (rad)
     * @param work caminho da ferramenta ou da esteira; juntas e inversores o calculam sozinhos
     */
    public static void drawModel(BlockState state, boolean odd, double shaft, double work, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        AssemblyRenderer.drawLoose(state, shaft, work, poses, buffers, light, overlay); // pecas de motor montado, fora do mundo
        if (state.getBlock() instanceof com.mechanica.industrial.minecraft.WindmillBlock) {
            RenewableDrawer.windmill(state, null, shaft, poses, buffers, light, overlay);
            return;
        }
        if (RenewableDrawer.drawn(state)) {
            RenewableDrawer.loose(state, shaft, poses, buffers, light, overlay);
            return;
        }
        if (state.getBlock() instanceof JointBlock) {
            joint(state, 0.0, poses, buffers, light, overlay, EVERY_FACE);
            return;
        }
        if (state.getBlock() instanceof TrackBlock) {
            track(state, shaft / MovingParts.SLOW, TrackDrawer.Drop.NONE, 0, poses, buffers, light, overlay, EVERY_FACE);
            return;
        }
        if (state.getBlock() instanceof WheelBlock) {
            suspension(state, 0.0, 0, poses, buffers, light, overlay, EVERY_FACE);
        }
        draw(state, odd, shaft, ShaftParts.is(state) ? shaft * ShaftParts.outputRatio(state) : work, poses, buffers, light, overlay, EVERY_FACE);
    }

    private static void draw(BlockState state, boolean odd, double shaft, double work, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        if (state.getBlock() instanceof RotorHubBlock) {
            blades(state, shaft, poses, buffers, light, overlay, distance);
            return;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        List<MovingPart> parts = id.getNamespace().equals(MechanicaConstants.MOD_ID) ? MovingParts.of(shape(id.getPath(), state)) : List.of();
        if (parts.isEmpty()) {
            return;
        }
        Quaternionf turned = rotation(state);
        poses.pushPose();
        around(poses, turned);
        resize(poses, state);
        for (MovingPart part : parts) {
            double angle = part.drive() == MovingPart.Drive.SHAFT ? shaft : work;
            for (int side = 0; side < (part.everySide() ? SIDES : 1); side++) {
                poses.pushPose();
                if (side > 0) {
                    around(poses, new Quaternionf().rotationY(side * QUARTER));
                }
                for (int copy = 0; copy < part.copies(); copy++) {
                    poses.pushPose();
                    for (Motion m : part.motions()) {
                        move(poses, m, part.drive().worldwide() ? angle * sign(m, turned) : angle, copy * 16.0 / part.copies());
                    }
                    if (part.teeth() != null) {
                        around(poses, new Quaternionf().rotationY((float) part.toothOffset(odd)));
                    }
                    if (part.spread() != 1.0F) {
                        poses.translate(0.5F, 0.0F, 0.5F);
                        poses.scale(part.spread(), 1.0F, part.spread());
                        poses.translate(-0.5F, 0.0F, -0.5F);
                    }
                    model(part.model(), poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
                    poses.popPose();
                }
                poses.popPose();
            }
        }
        poses.popPose();
    }

    /** A manga desce com a roda, e a mola estica entre ela e o suporte no alto do bloco. */
    private static void suspension(BlockState state, double drop, int brakes, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        if (state.getBlock() instanceof SuspensionBlock rig) {
            rig(rig, state, drop, brakes, poses, buffers, light, overlay, distance);
            return;
        }
        poses.pushPose();
        around(poses, rotation(state));
        boolean leg = WheelBlock.folds(state);
        float stretch = (float) Math.max(leg ? 0.1 : MIN_SPRING, 1.0 + drop / (leg ? STRUT_LENGTH : SPRING_LENGTH));
        poses.pushPose();
        poses.translate(0.0F, SPRING_TOP, 0.0F);
        poses.scale(1.0F, stretch, 1.0F);
        poses.translate(0.0F, -SPRING_TOP, 0.0F);
        model(leg ? STRUT : SPRINGS.get(state.getValue(WheelBlock.SPRING)), poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        poses.popPose();
        poses.translate(0.0, -drop - (leg ? Wheel.LEG : 0.0), 0.0);
        model(KNUCKLE, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        brakes(brakes, poses, buffers, light, overlay, distance);
        poses.popPose();
    }

    /** O lado de uma articulacao que se mexe. @param angle em volta do eixo do bloco: ver {@link Limbs#own} */
    private static void joint(BlockState state, double angle, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        JointSpec spec = JointBlock.spec(state);
        Quaternionf turned = rotation(state);
        Vector3f local = spec.kind() == JointKind.TURNTABLE ? new Vector3f(0.0F, 0.0F, -1.0F) : spec.kind() == JointKind.CHASSIS || spec.rolled() ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        if (spec.kind().slides()) {
            slide(turned, spec, angle, poses, buffers, light, overlay, distance);
            return;
        }
        Vector3f seen = turned.transform(new Vector3f(local));
        Vector3d own = Limbs.own(spec, LevelStructureView.toFace(state.getValue(JointBlock.FACING)));
        float way = seen.x * own.x + seen.y * own.y + seen.z * own.z < 0.0 ? -1.0F : 1.0F;
        poses.pushPose();
        around(poses, turned);
        around(poses, new Quaternionf().rotationAxis(way * (float) angle, local.x, local.y, local.z));
        if (spec.kind() == JointKind.ARM && spec.rolled()) {
            around(poses, new Quaternionf().rotationZ(QUARTER));
        }
        model(spec.kind().id() + "_front", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        poses.popPose();
    }

    /** A cabeca de um cilindro anda para a frente do bloco, com a haste atras dela em pedacos de um bloco. */
    private static void slide(Quaternionf turned, JointSpec spec, double out, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        poses.pushPose();
        around(poses, turned);
        poses.translate(0.0, 0.0, -out);
        model(spec.kind().id() + "_front", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        for (double left = out; left > 0.0; left -= 1.0) {
            poses.pushPose();
            poses.translate(0.0, 0.0, Math.ceil(out) - Math.ceil(left));
            if (left < 1.0) {
                poses.scale(1.0F, 1.0F, (float) left);
            }
            model(CYLINDER_ROD, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
            poses.popPose();
        }
        poses.popPose();
    }

    /** Roda de esteira e os elos que passam por ela. @param angle giro em volta do lado positivo do eixo do mundo (rad) */
    private static void track(BlockState state, double angle, TrackDrawer.Drop drop, int brakes, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        Quaternionf turned = rotation(state);
        Vector3f south = turned.transform(new Vector3f(0.0F, 0.0F, 1.0F));
        poses.pushPose();
        around(poses, turned);
        TrackDrawer.draw(state, south.x + south.z < 0.0F ? -angle : angle, drop, poses, m -> model(m, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance));
        brakes(brakes, poses, buffers, light, overlay, distance);
        poses.popPose();
    }

    /** Suspensao por pecas: o braco desce com a roda; mola, bolsa e amortecedor esticam. A barra de torcao so torce, la dentro. */
    private static void rig(SuspensionBlock block, BlockState state, double drop, int brakes, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        Spring spring = block.spring(state);
        String elastic = block.kind() == SuspensionKind.AIR ? AIR_BAG : block.kind() == SuspensionKind.HYDRAULIC ? STRUT_ROD : spring == null ? null : spring.id();
        poses.pushPose();
        around(poses, rotation(state));
        if (elastic != null) {
            poses.pushPose();
            if (spring != Spring.TORSION_BAR) {
                stretch(poses, drop);
            }
            model(elastic, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
            poses.popPose();
        }
        if (state.getValue(SuspensionBlock.DAMPER)) {
            poses.pushPose();
            stretch(poses, drop);
            model(DAMPER, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
            poses.popPose();
        }
        poses.translate(0.0, -drop, 0.0);
        model(arm(block.kind()), poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        brakes(brakes, poses, buffers, light, overlay, distance);
        poses.popPose();
    }

    /** Os freios ficam na manga, entre ela e a roda. */
    private static void brakes(int brakes, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        Brake service = VehiclePartBlockEntity.service(brakes);
        if (service != null) {
            model(service.id(), poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        }
        if (VehiclePartBlockEntity.hand(brakes)) {
            model(Brake.PARKING.id(), poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
        }
    }

    private static void stretch(PoseStack poses, double drop) {
        poses.translate(0.0F, SPRING_TOP, 0.0F);
        poses.scale(1.0F, (float) Math.max(MIN_SPRING, 1.0 + drop / SPRING_LENGTH), 1.0F);
        poses.translate(0.0F, -SPRING_TOP, 0.0F);
    }

    static String arm(SuspensionKind kind) {
        return "arm_" + kind.name().toLowerCase(Locale.ROOT);
    }

    /** As pecas que as suspensoes usam. */
    static List<String> rigModels() {
        List<String> out = new ArrayList<>(List.of(AIR_BAG, STRUT_ROD, CYLINDER_ROD, DAMPER));
        Arrays.stream(Spring.values()).map(Spring::id).forEach(out::add);
        Arrays.stream(SuspensionKind.values()).map(PartDrawer::arm).forEach(out::add);
        Arrays.stream(Brake.values()).map(Brake::id).forEach(out::add);
        out.addAll(TrackDrawer.models());
        Arrays.stream(JointKind.values()).map(k -> k.id() + "_front").forEach(out::add);
        return out;
    }

    /** As pas sao desenhadas com o menor diametro; as outras helices as esticam no plano do disco. */
    private static void resize(PoseStack poses, BlockState state) {
        if (state.getBlock() instanceof PropellerBlock) {
            float scale = (float) PropellerBlock.size(state).diameter() / PropellerSize.SMALL.diameter();
            poses.translate(0.5F, 0.5F, 0.0F);
            poses.scale(scale, scale, 1.0F);
            poses.translate(-0.5F, -0.5F, 0.0F);
        } else if (WheelBlock.folds(state)) {
            poses.translate(0.0, -Wheel.LEG, 0.0);
        } else if (state.getBlock() instanceof WheelBlock && WheelBlock.spec(state).tire().diameter() > DRAWN) { // um modelo nao passa de 3 blocos
            float scale = (float) WheelBlock.spec(state).tire().diameter() / DRAWN;
            poses.translate(0.5F, AXLE, 0.5F);
            poses.scale(scale, scale, 1.0F);
            poses.translate(-0.5F, -AXLE, -0.5F);
        } else if (state.getBlock() instanceof ScrewBlock) {
            float scale = ScrewBlock.size(state).diameter() / (state.getBlock() instanceof com.mechanica.structures.minecraft.ShipScrewBlock ? 3.0F : 1.0F); // a de navio ja e desenhada em tres blocos
            poses.translate(0.5F, 0.5F, 0.0F);
            poses.scale(scale, scale, 1.0F);
            poses.translate(-0.5F, -0.5F, 0.0F);
        }
    }

    /** Comprimento da pa no desenho, do meio do bloco a ponta (blocos). */
    private static final float DRAWN_BLADE = 1.5F;

    /** As pas do cubo, cada uma no seu angulo, esticadas ate o comprimento do tipo, girando com o eixo. */
    private static void blades(BlockState state, double angle, PoseStack poses, MultiBufferSource buffers, int light, int overlay, double distance) {
        int n = state.getValue(RotorHubBlock.BLADES);
        if (n == 0) {
            return;
        }
        Quaternionf turned = rotation(state);
        float spin = (float) (angle * sign(Motion.spin(com.mechanica.api.network.Axis.Z, 8, 8, 8, 1.0), turned));
        float stretch = (0.5F + RotorHubBlock.blade(state).length()) / DRAWN_BLADE;
        String model = "rotor_blade_" + RotorHubBlock.blade(state).name().toLowerCase(java.util.Locale.ROOT);
        poses.pushPose();
        around(poses, turned);
        for (int i = 0; i < n; i++) {
            poses.pushPose();
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(new Quaternionf().rotationZ(spin + (float) (i * 2.0 * Math.PI / n)));
            poses.scale(stretch, 1.0F, 1.0F);
            poses.translate(-0.5F, -0.5F, -0.5F);
            model(model, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay, distance);
            poses.popPose();
        }
        poses.popPose();
    }

    /** A junta cardan tem dois desenhos: virando de lado e virando para cima, que de ponta-cabeca vira para baixo. */
    private static String shape(String block, BlockState state) {
        if (state.hasProperty(AirfoilBlock.UPRIGHT) && state.getValue(AirfoilBlock.UPRIGHT)) {
            return block + "_upright";
        }
        if (state.getBlock() instanceof WheelBlock) {
            Tire tire = WheelBlock.spec(state).tire();
            return WheelBlock.folds(state) ? block : tire.isPlain() ? "vehicle_wheel" + PLAIN.get(tire.ordinal()) : tire.id();
        }
        if (state.hasProperty(AssembledMotorBlock.ROTOR)) {
            return block + "_" + state.getValue(AssembledMotorBlock.ROTOR).getSerializedName();
        }
        if (state.hasProperty(AssembledEngineBlock.PARTS)) {
            return block + "_" + state.getValue(AssembledEngineBlock.PARTS);
        }
        return !state.hasProperty(CardanBlock.TURN) ? block : block + (state.getValue(CardanBlock.TURN) == CardanBlock.Turn.SIDE ? "_side" : "_up");
    }

    private static void move(PoseStack poses, Motion m, double angle, double offset) {
        float value = (float) m.at(angle, offset);
        Vector3f axis = axis(m);
        if (!m.turns()) {
            poses.translate(axis.x * value * PIXEL, axis.y * value * PIXEL, axis.z * value * PIXEL);
            return;
        }
        float x = (float) m.x() * PIXEL;
        float y = (float) m.y() * PIXEL;
        float z = (float) m.z() * PIXEL;
        poses.translate(x, y, z);
        poses.mulPose(new Quaternionf().rotationAxis(value, axis));
        poses.translate(-x, -y, -z);
    }

    private static Vector3f axis(Motion m) {
        return switch (m.axis()) {
            case X -> new Vector3f(1.0F, 0.0F, 0.0F);
            case Y -> new Vector3f(0.0F, 1.0F, 0.0F);
            case Z -> new Vector3f(0.0F, 0.0F, 1.0F);
        };
    }

    /** A simulacao mede o giro pelo lado positivo do eixo do mundo; o do modelo pode apontar para o outro lado. */
    private static double sign(Motion m, Quaternionf turned) {
        Vector3f world = turned.transform(axis(m));
        return world.x + world.y + world.z < 0.0F ? -1.0 : 1.0;
    }

    /** Vira os proximos desenhos como o modelo parado do bloco. */
    static void orient(PoseStack poses, BlockState state) {
        around(poses, rotation(state));
    }

    private static void around(PoseStack poses, Quaternionf q) {
        poses.translate(0.5F, 0.5F, 0.5F);
        poses.mulPose(q);
        poses.translate(-0.5F, -0.5F, -0.5F);
    }

    /** O mesmo giro que os arquivos de {@code blockstates} dao ao modelo parado. */
    private static Quaternionf rotation(BlockState state) {
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return switch (state.getValue(BlockStateProperties.AXIS)) {
                case Y -> new Quaternionf();
                case Z -> new Quaternionf().rotationX(-QUARTER);
                case X -> new Quaternionf().rotationYXZ(-QUARTER, -QUARTER, 0.0F);
            };
        }
        if (state.hasProperty(CardanBlock.TURN) && state.getValue(CardanBlock.TURN) == CardanBlock.Turn.DOWN) {
            float turn = (float) Math.toRadians(180.0F - state.getValue(CardanBlock.FACING).toYRot());
            return new Quaternionf().rotationYXZ(turn, -QUARTER, 0.0F);
        }
        Direction front = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING)
                : state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        if (state.hasProperty(AirfoilBlock.TILT) && AirfoilBlock.tilt(state) != 0.0) {
            // asa inclinada: o flape gira junto com ela em torno do bordo de ataque, como no modelo parado
            return towards(front).mul(new Quaternionf().rotationZ((float) -AirfoilBlock.tilt(state)));
        }
        return towards(front);
    }

    /** Vira para um lado o que foi desenhado para o norte. */
    static void turn(PoseStack poses, Direction side) {
        around(poses, towards(side));
    }

    static Quaternionf towards(Direction side) {
        return switch (side) {
            case NORTH -> new Quaternionf();
            case EAST -> new Quaternionf().rotationY(-QUARTER);
            case SOUTH -> new Quaternionf().rotationY(2.0F * QUARTER);
            case WEST -> new Quaternionf().rotationY(QUARTER);
            case DOWN -> new Quaternionf().rotationX(-QUARTER);
            case UP -> new Quaternionf().rotationX(QUARTER);
        };
    }

    static void model(String name, PoseStack poses, MultiBufferSource buffers, float red, float green, float blue, int light, int overlay) {
        model(name, poses, buffers, red, green, blue, light, overlay, EVERY_FACE);
    }

    private static void model(String name, PoseStack poses, MultiBufferSource buffers, float red, float green, float blue, int light, int overlay, double distance) {
        ModelManager models = Minecraft.getInstance().getModelManager();
        if (loaded != models.getMissingModel()) { // outro pacote de texturas
            loaded = models.getMissingModel();
            PARTS.clear();
        }
        PARTS.computeIfAbsent(name, n -> quads(models.getModel(location(n)))).draw(poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), red, green, blue, light, overlay,
                distance == EVERY_FACE ? null : QuadList.eye(poses.last(), distance));
    }

    private static QuadList quads(BakedModel model) {
        RandomSource random = RandomSource.create();
        List<BakedQuad> out = new ArrayList<>();
        for (Direction side : SIDES_AND_NONE) {
            random.setSeed(SEED);
            out.addAll(model.getQuads(null, side, random, ModelData.EMPTY, null));
        }
        return new QuadList(out);
    }
}
