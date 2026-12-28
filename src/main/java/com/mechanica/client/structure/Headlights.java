package com.mechanica.client.structure;

import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.HeadlightBlock;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;

/**
 * Luz dos farois de veiculos montados. So no cliente: poe blocos de luz invisiveis no ar, a frente do farol, e os tira quando ele passa.
 * O servidor nunca sabe deles, entao nada fica no mundo.
 */
public final class Headlights {
    private static final int INTERVAL = 2;
    private static final double RANGE = 64.0;
    /** Distancias do farol (m) e a luz em cada uma. */
    private static final double[] AHEAD = {1.5, 5.0, 9.0, 14.0};
    private static final int[] BRIGHTNESS = {13, 15, 15, 14};
    /** O facho desce um pouco. */
    private static final double DROP = 0.06;
    private static final double STEP = 0.5;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static final Map<BlockPos, Integer> PLACED = new HashMap<>();
    private static ClientLevel world;

    private Headlights() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Headlights::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            PLACED.clear();
            world = mc.level;
        }
        if (world == null || mc.player == null || mc.isPaused() || world.getGameTime() % INTERVAL != 0) {
            return;
        }
        Map<BlockPos, Integer> wanted = new HashMap<>();
        for (var entity : world.entitiesForRendering()) {
            if (entity instanceof StructureEntity vehicle && vehicle.replica() != null && vehicle.distanceTo(mc.player) < RANGE) {
                for (StructureEntity.VisibleBlock b : vehicle.visibleBlocks()) {
                    if (b.state().getBlock() instanceof HeadlightBlock && b.state().getValue(HeadlightBlock.LIT)) {
                        beam(vehicle, b, wanted);
                    }
                }
            }
        }
        if (wanted.equals(PLACED)) {
            return;
        }
        for (Iterator<BlockPos> it = PLACED.keySet().iterator(); it.hasNext(); ) {
            BlockPos p = it.next();
            if (!wanted.containsKey(p)) {
                BlockState there = world.getBlockState(p);
                if (there.is(Blocks.LIGHT)) {
                    world.setBlock(p, (there.getValue(LightBlock.WATERLOGGED) ? Blocks.WATER : Blocks.AIR).defaultBlockState(), FLAGS);
                }
                it.remove();
            }
        }
        wanted.forEach((p, light) -> {
            BlockState there = world.getBlockState(p);
            boolean water = there.is(Blocks.WATER) && there.getFluidState().isSource() || there.is(Blocks.LIGHT) && there.getValue(LightBlock.WATERLOGGED);
            if (there.isAir() || there.is(Blocks.WATER) && water || PLACED.containsKey(p) && there.is(Blocks.LIGHT) && there.getValue(LightBlock.LEVEL) != (int) light) {
                world.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light).setValue(LightBlock.WATERLOGGED, water), FLAGS);
                PLACED.put(p, light);
            }
        });
    }

    /** Ate bater em algo. */
    private static void beam(StructureEntity vehicle, StructureEntity.VisibleBlock lamp, Map<BlockPos, Integer> wanted) {
        Direction front = lamp.state().getValue(HeadlightBlock.FRONT);
        Vector3d from = vehicle.replica().bodyAt(lamp.pos()).toWorld(new Vector3d(lamp.pos().x() + 0.5, lamp.pos().y() + 0.5, lamp.pos().z() + 0.5), new Vector3d());
        Vector3d way = vehicle.replica().bodyAt(lamp.pos()).orientation().transform(new Vector3d(front.getStepX(), front.getStepY() - DROP, front.getStepZ())).normalize();
        int next = 0;
        for (double d = 1.0; next < AHEAD.length; d += STEP) {
            BlockPos p = BlockPos.containing(from.x + way.x * d, from.y + way.y * d, from.z + way.z * d);
            BlockState there = world.getBlockState(p);
            if (!there.isAir() && !there.is(Blocks.LIGHT) && there.isSolidRender(world, p)) {
                return;
            }
            if (d >= AHEAD[next]) {
                wanted.merge(p, BRIGHTNESS[next], Math::max);
                next++;
            }
        }
    }
}
