package com.mechanica.client.particle;

import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.core.Vec3i;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.minecraft.ThrusterBlock;
import com.mechanica.client.ClientConfig;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.registry.ModParticles;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.ExhaustStackBlock;
import com.mechanica.structures.minecraft.ScrewBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.world.effect.Effects;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;

/** Fumaca dos motores, conforme a forca que fazem, e o chao levantado pelas rodas, conforme a velocidade. */
public final class VehicleTrail {
    private static final double RANGE = 64.0;
    /** Nuvens por tick de um motor com toda a forca. */
    private static final double SMOKE_RATE = 2.0;
    /** Parte da velocidade do veiculo que a fumaca leva ao sair. */
    private static final double DRAG_ALONG = 0.5;
    /** Mais devagar que isto (m/s) a roda nao levanta nada. */
    private static final double DUST_SPEED = 3.0;
    /** Velocidade (m/s) que levanta o maximo. */
    private static final double FULL_DUST_SPEED = 25.0;
    private static final double DUST_RATE = 0.8;
    /** Mais devagar que isto (rad/s) a helice nao faz espuma. */
    private static final double MIN_TURN = 4.0;
    /** Mais fundo que isto (blocos) a espuma nao chega em cima. */
    private static final int SURFACE_REACH = 4;
    /** Altura do eixo no bloco da roda. */
    private static final double AXLE = 7.0 / 16.0;

    private VehicleTrail() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VehicleTrail::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.isPaused() || !ClientConfig.MACHINE_PARTICLES.getAsBoolean()) {
            return;
        }
        Vec3 eye = game.gameRenderer.getMainCamera().getPosition();
        for (var entity : game.level.entitiesForRendering()) {
            if (entity instanceof StructureEntity vehicle && vehicle.replica() != null && vehicle.motions() != null && vehicle.position().closerThan(eye, RANGE)) {
                smoke(game.level, vehicle);
                dust(game.level, vehicle);
                wake(game.level, vehicle);
                plasma(game.level, vehicle);
            }
        }
    }

    private static void smoke(ClientLevel level, StructureEntity vehicle) {
        double effort = vehicle.effort();
        Vector3d moved = new Vector3d(vehicle.replica().current().position()).sub(vehicle.replica().previous().position()).mul(DRAG_ALONG);
        RandomSource random = level.random;
        List<StructureEntity.VisibleBlock> pipes = vehicle.visibleBlocks().stream().filter(b -> b.state().getBlock() instanceof ExhaustStackBlock).toList();
        for (StructureEntity.EngineSpot e : vehicle.engines()) {
            List<Vec3> exhausts = Exhausts.of(e.size());
            for (double left = exhausts.isEmpty() ? 0.0 : effort * SMOKE_RATE; left > random.nextDouble(); left--) { // eletrico nao tem escape
                if (!pipes.isEmpty()) { // sai pelo escapamento
                    StructureEntity.VisibleBlock b = pipes.get(random.nextInt(pipes.size()));
                    Vec3i way = b.state().getValue(DirectionalBlock.FACING).getNormal();
                    Vector3d end = world(vehicle.replica().bodyAt(b.pos()), b.pos(), new Vec3(0.5 + 0.6 * way.getX(), 0.5 + 0.6 * way.getY(), 0.5 + 0.6 * way.getZ()));
                    Vector3d out = vehicle.replica().bodyAt(b.pos()).orientation().transform(new Vector3d(way.getX(), way.getY(), way.getZ())).mul(0.03 + 0.04 * effort);
                    level.addParticle(ModParticles.EXHAUST.get(), end.x, end.y, end.z, moved.x + out.x, moved.y + out.y + 0.01, moved.z + out.z);
                    continue;
                }
                Vec3 p = Effects.turned(exhausts.get(random.nextInt(exhausts.size())), e.front());
                Vector3d at = world(vehicle.replica().bodyAt(e.pos()), e.pos(), p);
                level.addParticle(ModParticles.EXHAUST.get(), at.x, at.y, at.z, moved.x, moved.y + 0.02 + 0.04 * effort, moved.z);
            }
        }
    }

    private static void dust(ClientLevel level, StructureEntity vehicle) {
        for (StructureEntity.VisibleBlock b : vehicle.visibleBlocks()) {
            if (!(b.state().getBlock() instanceof WheelBlock)) {
                continue;
            }
            double radius = WheelBlock.spec(b.state()).tire().radius();
            double speed = Math.abs(vehicle.motions().latest(b.part())) * radius; // zero no ar
            if (speed < DUST_SPEED || level.random.nextDouble() > DUST_RATE * speed / FULL_DUST_SPEED) {
                continue;
            }
            double drop = vehicle.motions().angle(b.spring(), 1.0);
            Vector3d at = world(vehicle.replica().bodyAt(b.pos()), b.pos(), new Vec3(0.5, AXLE - drop - radius - (WheelBlock.folds(b.state()) ? 1.0 : 0.0), 0.5));
            BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
            if (!ground.isAir() && ground.getFluidState().isEmpty()) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, 0.0, 0.1, 0.0);
            }
        }
    }

    /** Chama azul que sai do bocal, mais comprida quanto mais ele empurra. */
    private static void plasma(ClientLevel level, StructureEntity vehicle) {
        for (StructureEntity.VisibleBlock b : vehicle.visibleBlocks()) {
            if (!(b.state().getBlock() instanceof ThrusterBlock thruster)) {
                continue;
            }
            double power = Math.abs(vehicle.motions().latest(b.part())) / ThrusterBlock.FULL_SPIN;
            boolean large = thruster.size() == EngineSize.LARGE_THRUSTER;
            Vec3i push = b.state().getValue(DirectionalBlock.FACING).getNormal();
            Vector3d out = vehicle.replica().current().orientation().transform(new Vector3d(-push.getX(), -push.getY(), -push.getZ()));
            double nozzle = large ? 2.0 : 0.6;
            Vector3d moved = new Vector3d(vehicle.replica().current().position()).sub(vehicle.replica().previous().position());
            for (double left = power < 0.02 ? 0.0 : (large ? 5.0 : 1.5) * (0.3 + power); left > level.random.nextDouble(); left--) {
                Vector3d at = world(vehicle.replica().bodyAt(b.pos()), b.pos(), new Vec3(0.5, 0.5, 0.5)).fma(nozzle, out);
                double speed = 0.15 + 0.35 * power;
                double wide = large ? 1.6 : 0.5;
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, large, spread(level, at.x, wide), spread(level, at.y, wide), spread(level, at.z, wide), moved.x + speed * out.x, moved.y + speed * out.y, moved.z + speed * out.z);
            }
        }
    }

    /** Bolhas e espuma atras das helices de barco que giram na agua. */
    private static void wake(ClientLevel level, StructureEntity vehicle) {
        double speed = new Vector3d(vehicle.replica().current().position()).distance(vehicle.replica().previous().position()) * 20.0;
        for (StructureEntity.VisibleBlock b : vehicle.visibleBlocks()) {
            if (!(b.state().getBlock() instanceof ScrewBlock) || Math.abs(vehicle.motions().latest(b.part())) < MIN_TURN) {
                continue;
            }
            Vector3d at = world(vehicle.replica().bodyAt(b.pos()), b.pos(), new Vec3(0.5, 0.5, 0.5));
            BlockPos cell = BlockPos.containing(at.x, at.y, at.z);
            if (!level.getFluidState(cell).is(FluidTags.WATER)) {
                continue;
            }
            int top = cell.getY();
            while (top < cell.getY() + SURFACE_REACH && level.getFluidState(cell.atY(top + 1)).is(FluidTags.WATER)) {
                top++;
            }
            double surface = top + level.getFluidState(cell.atY(top)).getHeight(level, cell.atY(top));
            int size = ScrewBlock.size(b.state()).diameter();
            for (int i = 0; i < size + 1; i++) {
                level.addParticle(ParticleTypes.BUBBLE, spread(level, at.x, size), Math.min(surface - 0.1, spread(level, at.y, size)), spread(level, at.z, size), 0.0, 0.05, 0.0);
            }
            if (surface - at.y < SURFACE_REACH && speed > 1.0) {
                for (int i = 0; i < size + speed / 6.0; i++) {
                    level.addParticle(ParticleTypes.SPLASH, spread(level, at.x, size + 1.0), surface + 0.05, spread(level, at.z, size + 1.0), 0.0, 0.1 + 0.01 * speed, 0.0);
                }
            }
        }
    }

    private static double spread(ClientLevel level, double middle, double width) {
        return middle + (level.random.nextDouble() - 0.5) * width;
    }

    private static Vector3d world(RigidBody body, GridPos pos, Vec3 in) {
        return body.toWorld(new Vector3d(pos.x() + in.x, pos.y() + in.y, pos.z() + in.z), new Vector3d());
    }
}
