package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.water.WheelSize;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.util.Stagger;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** Roda de agua: olha a agua em volta de vez em quando e poe a forca dela no eixo. */
public final class WaterWheelBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(3.0, 0.05);
    private static final int LOOK_TICKS = 10;
    private static final int SOUND_LOOKS = 5;
    /** Mudanca de forca que vale refazer a conta da rede. */
    private static final double STEP = 0.01;
    /** Abaixo desta rotacao (rad/s) nao espirra. */
    private static final double MIXED = 0.25;
    private static final double SPLASH_OMEGA = 2.0;

    /** De -1 a 1; o sinal e o sentido. */
    private double strength;
    /** Sentido em que a fonte esta na rede. */
    private int drive = 1;
    private boolean blocked;
    /** Parte da agua que empurra contra, de 0 a 1. */
    private double against;
    private int looks;

    public WaterWheelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATER_WHEEL.get(), pos, state);
    }

    private WheelSize size() {
        return getBlockState().getBlock() instanceof WaterWheelBlock wheel ? wheel.size() : WheelSize.SMALL;
    }

    private double watts() {
        return Math.abs(strength) * size().torque().ratedInputPower();
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.source(size().torque(), watts(), drive).withInertia(size().inertia()).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return AxisPartBlock.axisEnds(getBlockState());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, WaterWheelBlockEntity be) {
        if (level instanceof ServerLevel server && Stagger.due(server.getGameTime(), LOOK_TICKS, pos.asLong())) {
            be.look(server);
        }
    }

    private void look(ServerLevel server) {
        double now = WheelSize.strength(push(server));
        if ((now == 0.0) != (strength == 0.0) || Math.abs(now - strength) > STEP) {
            strength = now;
            if (now * drive < 0.0) {
                drive = -drive;
                rejoin(); // o sentido da fonte faz parte da ficha do no
            } else {
                setShaftPower(watts());
            }
        }
        if (strength != 0.0 && Math.abs(shaftState().omega()) > SPLASH_OMEGA) {
            splash(server);
        }
    }

    /** Soma dos empurroes da agua; zero se algum bloco esta no caminho. */
    private double push(ServerLevel server) {
        Direction.Axis axis = getBlockState().getValue(AxisPartBlock.AXIS);
        double forward = 0.0;
        double backward = 0.0;
        blocked = false;
        for (WheelSize.Cell c : size().cells()) {
            BlockPos at = at(axis, c);
            if (!server.isLoaded(at)) {
                return strength * 3.0; // sem ver tudo, fica como estava
            }
            BlockState there = server.getBlockState(at);
            if (!there.getCollisionShape(server, at).isEmpty()) {
                blocked = true;
                return 0.0;
            }
            FluidState fluid = there.getFluidState();
            if (fluid.is(FluidTags.WATER)) {
                boolean falling = fluid.hasProperty(FlowingFluid.FALLING) && fluid.getValue(FlowingFluid.FALLING);
                Vec3 flow = falling ? new Vec3(0.0, -1.0, 0.0) : fluid.getFlow(server, at);
                double one = axis == Direction.Axis.X ? size().push(c, flow.y, flow.z, falling) : size().push(c, flow.x, flow.y, falling);
                forward += Math.max(0.0, one);
                backward += Math.max(0.0, -one);
            }
        }
        against = forward + backward == 0.0 ? 0.0 : Math.min(forward, backward) / Math.max(forward, backward);
        return forward - backward;
    }

    /** O giro positivo em volta de X leva Y a Z; em volta de Z, X a Y. */
    private BlockPos at(Direction.Axis axis, WheelSize.Cell c) {
        return axis == Direction.Axis.X ? worldPosition.offset(0, c.u(), c.v()) : worldPosition.offset(c.u(), c.v(), 0);
    }

    private void splash(ServerLevel server) {
        Vec3 low = Vec3.atCenterOf(worldPosition).subtract(0.0, size().radius(), 0.0);
        boolean along = getBlockState().getValue(AxisPartBlock.AXIS) == Direction.Axis.X;
        double wide = 0.5 * size().radius();
        server.sendParticles(ParticleTypes.SPLASH, low.x, low.y, low.z, 4 * size().radius(), along ? 0.2 : wide, 0.2, along ? wide : 0.2, 0.0);
        if (looks++ % SOUND_LOOKS == 0) {
            server.playSound(null, worldPosition, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.35F, 0.8F + 0.2F * server.random.nextFloat());
        }
    }

    Component describe() {
        String state = blocked ? "blocked" : against > MIXED ? "mixed" : strength == 0.0 ? "dry" : "turning";
        return Component.translatable("machine.mechanica.wheel." + state, String.format(Locale.ROOT, "%.0f", 100.0 * Math.abs(strength)),
                String.format(Locale.ROOT, "%.1f", watts() / 1000.0));
    }

    /** Nada proprio: a forca vem da agua em volta. */
    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
