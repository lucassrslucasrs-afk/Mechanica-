package com.mechanica.client.particle;

import com.mechanica.client.ClientConfig;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.registry.ModParticles;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.world.effect.Effects;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
            }
        }
    }

    private static void smoke(ClientLevel level, StructureEntity vehicle) {
        double effort = vehicle.effort();
        Vector3d moved = new Vector3d(vehicle.replica().current().position()).sub(vehicle.replica().previous().position()).mul(DRAG_ALONG);
        RandomSource random = level.random;
        for (StructureEntity.EngineSpot e : vehicle.engines()) {
            List<Vec3> exhausts = Exhausts.of(e.size());
            for (double left = exhausts.isEmpty() ? 0.0 : effort * SMOKE_RATE; left > random.nextDouble(); left--) { // eletrico nao tem escape
                Vec3 p = Effects.turned(exhausts.get(random.nextInt(exhausts.size())), e.front());
                Vector3d at = world(vehicle.replica().current(), e.pos(), p);
                level.addParticle(ModParticles.EXHAUST.get(), at.x, at.y, at.z, moved.x, moved.y + 0.02 + 0.04 * effort, moved.z);
            }
        }
    }

    private static void dust(ClientLevel level, StructureEntity vehicle) {
        for (StructureEntity.VisibleBlock b : vehicle.visibleBlocks()) {
            if (!(b.state().getBlock() instanceof WheelBlock)) {
                continue;
            }
            double radius = WheelBlock.spec(b.state()).size().radius();
            double speed = Math.abs(vehicle.motions().latest(b.part())) * radius; // zero no ar
            if (speed < DUST_SPEED || level.random.nextDouble() > DUST_RATE * speed / FULL_DUST_SPEED) {
                continue;
            }
            double drop = vehicle.motions().angle(b.spring(), 1.0);
            Vector3d at = world(vehicle.replica().current(), b.pos(), new Vec3(0.5, AXLE - drop - radius, 0.5));
            BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
            if (!ground.isAir() && ground.getFluidState().isEmpty()) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, 0.0, 0.1, 0.0);
            }
        }
    }

    private static Vector3d world(RigidBody body, GridPos pos, Vec3 in) {
        return body.toWorld(new Vector3d(pos.x() + in.x, pos.y() + in.y, pos.z() + in.z), new Vector3d());
    }
}
