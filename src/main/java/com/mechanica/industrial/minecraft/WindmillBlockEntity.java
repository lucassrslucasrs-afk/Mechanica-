package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.renewable.WindRotor;
import com.mechanica.renewable.minecraft.Breeze;
import com.mechanica.util.Stagger;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Moinho de vento: a cada segundo le o vento, vira a cabeca (com cauda), confere se as velas giram livres e poe no eixo a
 * potencia do disco, {@code ½ ρ A v³ Cp}. Tempestade forte demais enrola as velas.
 */
public final class WindmillBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    /** Raio do disco: tres blocos de vela e o cubo (m). */
    public static final double RADIUS = 3.5;
    public static final double MAX_WATTS = 12_000.0;
    static final double CUT_IN = 2.5;
    /** Acima disto (m/s) as velas sao enroladas. */
    static final double FURL = 22.0;
    private static final TorqueSource TORQUE = new TorqueSource(1500.0, 30.0, 750.0, 1.0, MAX_WATTS);
    private static final Friction BEARINGS = new Friction(3.0, 0.05);
    private static final int LOOK_TICKS = 20;
    /** Quanto a cabeca vira por olhada (rad): cerca de 15 graus por segundo. */
    private static final double TURN = Math.toRadians(15.0);

    private double watts;
    private double yaw = Double.NaN;
    private Breeze.Air air = Breeze.Air.CALM;
    private boolean furled;
    private BlockPos blocked;
    /** No cliente: a cabeca como aparece, andando ate o yaw que chegou do servidor. */
    private double shownYaw = Double.NaN;

    public WindmillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINDMILL.get(), pos, state);
    }

    /** Coeficiente de potencia pelo numero de velas: um moinho de quatro velas tira cerca de 20% do vento. */
    public static double cp(int sails) {
        return Math.min(0.3, 0.05 * sails + 0.02);
    }

    public static WindRotor rotor(int sails) {
        return new WindRotor(RADIUS, cp(Math.max(1, sails)), MAX_WATTS, CUT_IN, FURL, 2.5);
    }

    private int sails() {
        return getBlockState().getValue(WindmillBlock.SAILS);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.source(TORQUE, watts, 1).withInertia(200.0).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of(Face.DOWN);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, WindmillBlockEntity be) {
        if (level instanceof ServerLevel server && Stagger.due(server.getGameTime(), LOOK_TICKS, pos.asLong())) {
            be.look(server);
        }
    }

    private static double wrap(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    private void look(ServerLevel server) {
        BlockState state = getBlockState();
        double fixed = WindmillBlock.facingYaw(state);
        double before = yaw;
        air = Breeze.at(server, worldPosition, RADIUS);
        if (Double.isNaN(yaw)) {
            yaw = fixed;
        }
        if (state.getValue(WindmillBlock.TAIL)) {
            double d = wrap(air.from() - yaw);
            yaw = wrap(yaw + Math.clamp(d, -TURN, TURN));
        } else {
            yaw = fixed;
        }
        Vec3 ahead = Breeze.toward(yaw);
        BlockPos disc = worldPosition.offset((int) Math.round(ahead.x), 0, (int) Math.round(ahead.z));
        blocked = sails() < 2 ? null : Breeze.blocking(server, disc, yaw, RADIUS, worldPosition);
        double facing = Math.max(0.0, Math.cos(air.from() - yaw));
        double v = air.speed() * facing;
        boolean wasFurled = furled;
        furled = v >= FURL;
        double now = sails() < 2 || blocked != null ? 0.0 : rotor(sails()).watts(v);
        if (Math.abs(now - watts) > 0.01 * Math.max(watts, 100.0) || (now == 0.0) != (watts == 0.0)) {
            watts = now;
            setShaftPower(watts);
        }
        if (wasFurled != furled || Double.isNaN(before) || Math.abs(wrap(yaw - before)) > Math.toRadians(2.0)) {
            setChanged();
            server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** Para onde as velas olham agora, no cliente, andando macio (rad a partir do norte). */
    public double shownYaw(BlockState state) {
        double target = Double.isNaN(yaw) ? WindmillBlock.facingYaw(state) : yaw;
        if (Double.isNaN(shownYaw)) {
            shownYaw = target;
        }
        shownYaw = wrap(shownYaw + 0.05 * wrap(target - shownYaw));
        return shownYaw;
    }

    /** Potencia no eixo agora (W). */
    public double watts() {
        return watts;
    }

    public Breeze.Air air() {
        return air;
    }

    public boolean blocked() {
        return blocked != null;
    }

    public BlockPos blockedAt() {
        return blocked;
    }

    public boolean furled() {
        return furled;
    }

    Component describe() {
        String state = sails() < 2 ? "few" : blocked != null ? "blocked" : furled ? "furled" : air.speed() < CUT_IN ? "calm" : "turning";
        return Component.translatable("renewable.mechanica.windmill." + state, String.format(Locale.ROOT, "%.1f", air.speed()), air.compass(),
                String.format(Locale.ROOT, "%.0f", 100.0 * air.shelter()), String.format(Locale.ROOT, "%.1f", watts / 1000.0), sails(),
                blocked == null ? "" : blocked.toShortString());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return clientData(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        if (!Double.isNaN(yaw)) {
            tag.putDouble("yaw", yaw);
        }
        tag.putBoolean("furled", furled);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        yaw = tag.contains("yaw") ? tag.getDouble("yaw") : Double.NaN;
        furled = tag.getBoolean("furled");
    }
}
