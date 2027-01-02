package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.generator.LimitedOutput;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.renewable.Sun;
import com.mechanica.renewable.minecraft.Breeze;
import com.mechanica.util.Stagger;
import java.util.EnumSet;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Painel solar: a cada segundo ve o sol (hora, chuva, ceu livre em cima) e entrega no maximo o que a luz da. */
public final class SolarPanelBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    /** Com luz plena (1000 W/m²), rendimento de 25%. */
    public static final double PEAK_WATTS = 250.0;
    /** Motor do rastreador. */
    public static final double TRACKER_WATTS = 10.0;
    private static final int LOOK_TICKS = 20;

    private final LimitedOutput output = new LimitedOutput();
    private double available;
    private double fraction;
    private boolean shaded;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL.get(), pos, state);
    }

    private boolean tracking() {
        return getBlockState().getBlock() instanceof SolarPanelBlock p && p.tracking();
    }

    @Override
    protected WirePart part() {
        EnumSet<Face> ends = EnumSet.allOf(Face.class);
        ends.remove(Face.UP);
        return WirePart.terminal(ends);
    }

    @Override
    protected void joined(LevelWires wires) {
        wires.setSource(worldPosition, output.source());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SolarPanelBlockEntity be) {
        if (level instanceof ServerLevel server) {
            LevelWires wires = LevelWires.get(server);
            if (Stagger.due(server.getGameTime(), LOOK_TICKS, pos.asLong())) {
                be.look(server);
            }
            if (be.output.update(be.available, wires.volts(pos), wires.amperes(pos))) {
                wires.setSource(pos, be.output.source());
            }
        }
    }

    /** Luz que chega agora, de 0 a 1. */
    public static double light(Level level, BlockPos pos, boolean tracking) {
        if (!Breeze.outdoors(level) || !level.canSeeSky(pos.above())) {
            return 0.0;
        }
        return Sun.fraction(level.getDayTime(), level.isRaining(), level.isThundering(), tracking);
    }

    private void look(ServerLevel server) {
        shaded = Breeze.outdoors(server) && !server.canSeeSky(worldPosition.above());
        fraction = light(server, worldPosition, tracking());
        double watts = PEAK_WATTS * fraction - (tracking() && fraction > 0.0 ? TRACKER_WATTS : 0.0);
        available = Math.max(0.0, watts);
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
        String state = shaded ? "shaded" : fraction <= 0.0 ? "night" : "sun";
        return Component.translatable("renewable.mechanica.solar." + state, String.format(Locale.ROOT, "%.0f", 100.0 * fraction),
                String.format(Locale.ROOT, "%.0f", output.watts()), String.format(Locale.ROOT, "%.0f", available));
    }

    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
