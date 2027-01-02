package com.mechanica.electrical.minecraft;

import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.storage.BatteryPolicy;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A central: a cada meio segundo acha as baterias ligadas a ela (encostadas, uma na outra), soma as leituras e manda a ordem
 * para cada uma. A ordem vale por dois segundos: tirando a central, as baterias voltam a ser livres.
 */
public final class BatteryBankBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    public static final int MAX_BATTERIES = 64;
    private static final int EVERY = 10;
    private static final int HOLD = 40;

    /** O que a tela mostra. */
    public record Report(int batteries, double storedJoules, double capacityJoules, double watts, double maxChargeWatts, double maxDischargeWatts,
            double hottestKelvin, int stopped, BatteryPolicy policy, boolean redstoneOff) {
        public static final Report EMPTY = new Report(0, 0, 0, 0, 0, 0, 0, 0, BatteryPolicy.FREE, false);

        public double charge() {
            return capacityJoules <= 0.0 ? 0.0 : storedJoules / capacityJoules;
        }
    }

    private BatteryPolicy policy = BatteryPolicy.FREE;
    private Report reading = Report.EMPTY;
    private int signal;

    public BatteryBankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BATTERY_BANK.get(), pos, state);
    }

    public Report reading() {
        return reading;
    }

    int signal() {
        return signal;
    }

    BatteryPolicy policy() {
        return policy;
    }

    void setPolicy(BatteryPolicy p) {
        policy = p;
        setChanged();
        if (level instanceof ServerLevel server) {
            run(server);
        }
    }

    /** Baterias encostadas na central e umas nas outras. */
    List<BatteryBlockEntity> batteries(Level level) {
        List<BatteryBlockEntity> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        seen.add(worldPosition);
        todo.add(worldPosition);
        while (!todo.isEmpty() && out.size() < MAX_BATTERIES) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.isLoaded(n) && level.getBlockEntity(n) instanceof BatteryBlockEntity b && !b.hasUnreadableData()) {
                    out.add(b);
                    todo.add(n);
                    if (out.size() >= MAX_BATTERIES) {
                        break;
                    }
                }
            }
        }
        return out;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, BatteryBankBlockEntity be) {
        if (level instanceof ServerLevel server && server.getGameTime() % EVERY == Math.floorMod(pos.asLong(), EVERY)) {
            be.run(server);
        }
    }

    private void run(ServerLevel server) {
        boolean off = server.hasNeighborSignal(worldPosition);
        BatteryPolicy effective = off ? policy.with(BatteryPolicy.Mode.OFF) : policy;
        double stored = 0;
        double capacity = 0;
        double watts = 0;
        double charge = 0;
        double discharge = 0;
        double hottest = 0;
        int stopped = 0;
        List<BatteryBlockEntity> list = batteries(server);
        for (BatteryBlockEntity b : list) {
            b.command(effective, server.getGameTime(), HOLD);
            var m = b.battery();
            stored += m.state().storedJoules();
            capacity += m.spec().capacityJoules();
            watts += m.watts();
            charge += m.spec().maxChargePowerWatts();
            discharge += m.spec().maxDischargePowerWatts();
            hottest = Math.max(hottest, m.state().temperatureKelvin());
            stopped += m.stopped() ? 1 : 0;
        }
        reading = new Report(list.size(), stored, capacity, watts, charge, discharge, hottest, stopped, policy, off);
        int now = capacity <= 0.0 ? 0 : (int) Math.round(15.0 * stored / capacity);
        if (now != signal) {
            signal = now;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        return Component.translatable("renewable.mechanica.bank.short", reading.batteries(), Math.round(100.0 * reading.charge()),
                String.format(java.util.Locale.ROOT, "%.1f", reading.watts() / 1000.0));
    }

    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString("mode", policy.mode().name());
        tag.putDouble("reserve", policy.reserve());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        BatteryPolicy.Mode mode;
        try {
            mode = BatteryPolicy.Mode.valueOf(tag.getString("mode"));
        } catch (IllegalArgumentException e) {
            mode = BatteryPolicy.Mode.AUTO;
        }
        policy = new BatteryPolicy(mode, tag.getDouble("reserve"));
    }
}
