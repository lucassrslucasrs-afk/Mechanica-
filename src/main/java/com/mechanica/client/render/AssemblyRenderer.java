package com.mechanica.client.render;

import com.mechanica.electrical.minecraft.EnergyCoreBlock;
import com.mechanica.industrial.minecraft.CorePartBlock;
import com.mechanica.industrial.minecraft.EnginePartBlock;
import com.mechanica.industrial.minecraft.MotorOutputBlock;
import com.mechanica.industrial.minecraft.MotorPartBlock;
import com.mechanica.industrial.minecraft.TurbinePartBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/**
 * Desenha as pecas que se mexem de um motor montado inteiro a partir do controlador. As pecas sao blocos comuns, sem dados:
 * o cliente acha elas sozinho, olhando os blocos encostados, e todas andam pelo giro que o servidor manda do controlador
 * (ou pelo trabalho dele, nos nucleos). Assim o virabrequim, os pistoes, o rotor e as pas giram juntos e na mesma fase.
 */
public final class AssemblyRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private static final int VIEW_DISTANCE = 96;
    private static final int RESCAN_TICKS = 20;
    private static final int MAX_BLOCKS = 320;
    private static final float PIXEL = 1.0F / 16.0F;

    /** O que foi achado em volta de um controlador. */
    private record Scan(long tick, List<BlockPos> parts, Direction.Axis axis, Direction out, AABB box, boolean electric) {}

    private static final Map<BlockPos, Scan> SCANS = new HashMap<>();

    public AssemblyRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public boolean shouldRenderOffScreen(T block) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(T block) {
        Scan s = SCANS.get(block.getBlockPos());
        return s == null ? new AABB(block.getBlockPos()).inflate(2.0) : s.box();
    }

    private static boolean isPart(Block b) {
        return b instanceof EnginePartBlock || b instanceof MotorPartBlock || b instanceof MotorOutputBlock || b instanceof TurbinePartBlock || b instanceof CorePartBlock;
    }

    private static boolean isMain(Block b) {
        String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
        return id.equals("engine_crankshaft") || id.equals("motor_rotor") || id.equals("turbine_rotor");
    }

    private static Scan scan(Level level, BlockPos controller) {
        Scan old = SCANS.get(controller);
        long now = level.getGameTime();
        if (old != null && now - old.tick() < RESCAN_TICKS && now >= old.tick()) {
            return old;
        }
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(controller));
        ArrayDeque<BlockPos> open = new ArrayDeque<>(seen);
        AABB box = new AABB(controller);
        boolean electric = false;
        while (!open.isEmpty() && found.size() < MAX_BLOCKS) {
            BlockPos p = open.poll();
            for (Direction d : Direction.values()) {
                BlockPos next = p.relative(d);
                if (!seen.add(next) || !level.isLoaded(next)) {
                    continue;
                }
                Block b = level.getBlockState(next).getBlock();
                if (isPart(b)) {
                    found.add(next);
                    box = box.minmax(new AABB(next));
                    electric |= BuiltInRegistries.BLOCK.getKey(b).getPath().equals("core_transmitter");
                    if (!(b instanceof MotorOutputBlock)) {
                        open.add(next);
                    }
                }
            }
        }
        Direction.Axis axis = Direction.Axis.Z;
        Direction out = null;
        for (Direction d : Direction.values()) {
            if (isMain(level.getBlockState(controller.relative(d)).getBlock())) {
                axis = d.getAxis();
                out = d.getOpposite();
            }
        }
        BlockState own = level.getBlockState(controller);
        if (own.getBlock() instanceof EnergyCoreBlock) {
            out = electric ? null : own.getValue(EnergyCoreBlock.FACING).getOpposite();
        }
        Scan s = new Scan(now, found, axis, out, box.inflate(1.6), electric);
        SCANS.put(controller.immutable(), s);
        if (SCANS.size() > 512) {
            SCANS.keySet().removeIf(k -> !k.equals(controller) && SCANS.get(k).tick() < now - 200);
        }
        return s;
    }

    @Override
    public void render(T block, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        Level level = block.getLevel();
        if (level == null) {
            return;
        }
        BlockPos origin = block.getBlockPos();
        Scan s = scan(level, origin);
        double time = ClientMotion.time(partialTick);
        ClientMotion.Turning turning = ClientMotion.of(origin);
        double shaft = turning.shaft().angleAt(time);
        double work = turning.work().angleAt(time);
        double speed = Math.abs(turning.shaft().omega()) / AssemblyParts.RATED_OMEGA;
        light = light(level, origin);
        if (s.out() != null) {
            poses.pushPose();
            PartDrawer.turn(poses, s.out());
            spinZ(poses, shaft * MovingParts.SLOW * sign(s.out()));
            PartDrawer.model("ind_flange", poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
            poses.popPose();
        }
        Set<BlockPos> withBlades = new HashSet<>();
        Set<BlockPos> withPistons = new HashSet<>();
        for (BlockPos p : s.parts()) {
            BlockState state = level.getBlockState(p);
            String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            if ((id.equals("turbine_blades") || id.equals("turbine_piston")) && state.hasProperty(BlockStateProperties.FACING)) {
                BlockPos rotor = p.relative(state.getValue(BlockStateProperties.FACING).getOpposite());
                (id.equals("turbine_blades") ? withBlades : withPistons).add(rotor);
            }
        }
        for (BlockPos p : s.parts()) {
            BlockState state = level.getBlockState(p);
            String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            List<AssemblyParts.Piece> pieces = new ArrayList<>(AssemblyParts.of(id));
            if (id.equals("turbine_rotor")) {
                if (withBlades.contains(p)) {
                    pieces.add(AssemblyParts.BLADE_DISC);
                }
                if (withPistons.contains(p)) {
                    pieces.add(AssemblyParts.ENGINE_CRANK);
                }
            }
            if (pieces.isEmpty()) {
                continue;
            }
            int here = light(level, p);
            ClientMotion.Turning own = ClientMotion.of(p);
            poses.pushPose();
            poses.translate(p.getX() - origin.getX(), p.getY() - origin.getY(), p.getZ() - origin.getZ());
            for (AssemblyParts.Piece piece : pieces) {
                double angle = switch (piece.drive()) {
                    case SHAFT -> shaft;
                    case WORK -> work;
                    case OWN -> own.shaft().angleAt(time);
                };
                draw(piece, state, p, s, angle, speed, poses, buffers, here, overlay);
            }
            poses.popPose();
        }
    }

    /**
     * Pecas de um bloco de motor montado sem o motor em volta, como no manual: o eixo do motor e o da propria peca, e o rotor
     * leva as pas e o virabrequim que costuma ter. Mesmo giro e mesmas fases que no mundo.
     */
    /** Verdadeiro se o bloco e peca de motor montado com algo que se mexe. */
    static boolean isLoosePart(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return (isPart(state.getBlock()) || id.equals("motor_output")) && !AssemblyParts.of(id).isEmpty();
    }

    static void drawLoose(BlockState state, double shaft, double work, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        List<AssemblyParts.Piece> pieces = AssemblyParts.of(id);
        if (pieces.isEmpty() || !isPart(state.getBlock()) && !id.equals("motor_output")) {
            return;
        }
        Direction facing = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;
        Scan alone = new Scan(0L, List.of(), facing.getAxis(), null, new AABB(BlockPos.ZERO), false);
        for (AssemblyParts.Piece piece : pieces) {
            draw(piece, state, BlockPos.ZERO, alone, piece.drive() == AssemblyParts.Drive.WORK ? work : shaft, 1.0, poses, buffers, light, overlay);
        }
    }

    private static void draw(AssemblyParts.Piece piece, BlockState state, BlockPos p, Scan s, double angle, double speed, PoseStack poses, MultiBufferSource buffers, int light,
            int overlay) {
        poses.pushPose();
        Direction facing = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;
        switch (piece.orient()) {
            case FACE -> PartDrawer.turn(poses, facing);
            case AXIS -> PartDrawer.turn(poses, switch (s.axis()) {
                case X -> Direction.EAST;
                case Y -> Direction.UP;
                case Z -> Direction.NORTH;
            });
            case WORLD -> { }
        }
        double phase = switch (piece.phase()) {
            case NONE -> 0.0;
            case ALONG -> along(p, s.axis()) % 2 == 0 ? 0.0 : Math.PI;
            case PISTON -> (along(p.relative(facing.getOpposite()), s.axis()) % 2 == 0 ? 0.0 : Math.PI) + (facing.getAxis() == Direction.Axis.Y ? 0.0 : Math.PI / 2.0);
        } + piece.shift();
        double value = angle * piece.ratio() * (piece.orient() == AssemblyParts.Orient.AXIS ? axisSign(s.axis()) : 1.0) + phase;
        float cx = (float) piece.cx() * PIXEL;
        float cy = (float) piece.cy() * PIXEL;
        float cz = (float) piece.cz() * PIXEL;
        switch (piece.kind()) {
            case SPIN -> {
                poses.translate(cx, cy, cz);
                poses.mulPose(new Quaternionf().rotationAxis((float) (value % (2.0 * Math.PI)), piece.axis().x, piece.axis().y, piece.axis().z));
                poses.translate(-cx, -cy, -cz);
            }
            case SLIDE -> {
                float d = (float) (piece.amplitude() * Math.sin(value)) * PIXEL;
                poses.translate(piece.axis().x * d, piece.axis().y * d, piece.axis().z * d);
            }
            case STILL -> { }
        }
        if (piece.lift() > 0.0) {
            poses.translate(0.0F, (float) (piece.lift() * Math.min(1.0, speed)) * PIXEL, 0.0F);
        }
        if (piece.pulse() > 0.0) {
            float k = (float) (1.0 + piece.pulse() * Math.sin(3.0 * value));
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.scale(k, k, k);
            poses.translate(-0.5F, -0.5F, -0.5F);
        }
        PartDrawer.model(piece.model(), poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        poses.popPose();
    }

    /** A peca ocupa o bloco inteiro: a luz e a mais forte que chega por algum lado dele. */
    private static int light(Level level, BlockPos p) {
        int block = 0;
        int sky = 0;
        for (Direction d : Direction.values()) {
            int packed = LevelRenderer.getLightColor(level, p.relative(d));
            block = Math.max(block, net.minecraft.client.renderer.LightTexture.block(packed));
            sky = Math.max(sky, net.minecraft.client.renderer.LightTexture.sky(packed));
        }
        return net.minecraft.client.renderer.LightTexture.pack(block, sky);
    }

    private static int along(BlockPos p, Direction.Axis axis) {
        return Math.floorMod(axis.choose(p.getX(), p.getY(), p.getZ()), 2);
    }

    /** O giro do mundo e medido pelo lado positivo do eixo; o modelo virado para o norte olha para o negativo de Z. */
    private static double axisSign(Direction.Axis axis) {
        return axis == Direction.Axis.Z ? -1.0 : 1.0;
    }

    private static double sign(Direction out) {
        return out.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0 : -1.0;
    }

    private static void spinZ(PoseStack poses, double angle) {
        poses.translate(0.5F, 0.5F, 0.0F);
        poses.mulPose(new Quaternionf().rotationZ((float) (angle % (2.0 * Math.PI))));
        poses.translate(-0.5F, -0.5F, 0.0F);
    }
}
