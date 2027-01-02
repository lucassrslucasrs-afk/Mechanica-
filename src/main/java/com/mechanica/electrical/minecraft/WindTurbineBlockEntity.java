package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.generator.LimitedOutput;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModItems;
import com.mechanica.renewable.WindRotor;
import com.mechanica.renewable.minecraft.Breeze;
import com.mechanica.structures.minecraft.RotorBladeItem;
import com.mechanica.structures.vehicle.RotorSpec;
import com.mechanica.util.Stagger;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Turbina eolica: a cada segundo vira a nacele para o vento, confere se as pas giram livres e calcula a potencia do disco;
 * o controle de passo segura o maximo do gerador e, acima do vento de corte, poe as pas de lado e freia. A energia entra na
 * rede por uma fonte que nunca da mais que o vento.
 */
public final class WindTurbineBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    static final double CUT_IN = 3.0;
    static final double CUT_OUT = 25.0;
    /** Rendimento da caixa e do gerador. */
    static final double EFFICIENCY = 0.9;
    private static final int LOOK_TICKS = 20;
    private static final double TURN = Math.toRadians(8.0);

    private final LimitedOutput output = new LimitedOutput();
    private double available;
    private double yaw = Double.NaN;
    private double omega;
    private boolean feathered;
    private BlockPos blocked;
    private Breeze.Air air = Breeze.Air.CALM;
    /** No cliente. */
    private double spin;
    private double shownYaw = Double.NaN;
    private long lastClientTick;

    public WindTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIND_TURBINE.get(), pos, state);
    }

    /** Potencia maxima do gerador para cada tipo de pa (W). */
    public static double rated(RotorSpec.Blade blade) {
        return switch (blade) {
            case WOOD -> 5_000.0;
            case STEEL -> 25_000.0;
            case COMPOSITE -> 60_000.0;
            case GIANT -> 250_000.0;
        };
    }

    public static WindRotor rotor(RotorSpec.Blade blade, int blades) {
        return new WindRotor(blade.length() + 0.5, blades >= 3 ? 0.42 : 0.38, rated(blade), CUT_IN, CUT_OUT, blades >= 3 ? 7.0 : 8.5);
    }

    private int blades() {
        return getBlockState().getValue(WindTurbineBlock.BLADES);
    }

    private RotorSpec.Blade blade() {
        return WindTurbineBlock.blade(getBlockState());
    }

    @Override
    protected WirePart part() {
        return WirePart.terminal(Set.of(Face.DOWN));
    }

    @Override
    protected void joined(LevelWires wires) {
        wires.setSource(worldPosition, output.source());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, WindTurbineBlockEntity be) {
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

    private static double wrap(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    private void look(ServerLevel server) {
        double before = yaw;
        boolean was = feathered;
        int n = blades();
        WindRotor rotor = rotor(blade(), Math.max(2, n));
        air = Breeze.at(server, worldPosition, rotor.radius());
        if (Double.isNaN(yaw)) {
            yaw = Breeze.yaw(getBlockState().getValue(WindTurbineBlock.FACING));
        }
        yaw = wrap(yaw + Math.clamp(wrap(air.from() - yaw), -TURN, TURN)); // motor de giro da nacele
        Vec3 ahead = Breeze.toward(yaw);
        BlockPos disc = worldPosition.offset((int) Math.round(ahead.x), 0, (int) Math.round(ahead.z));
        blocked = n < 2 ? null : Breeze.blocking(server, disc, yaw, rotor.radius(), worldPosition);
        double v = air.speed() * Math.max(0.0, Math.cos(air.from() - yaw));
        feathered = rotor.feathered(v);
        boolean turns = n >= 2 && blocked == null;
        available = turns ? EFFICIENCY * rotor.watts(v) : 0.0;
        double w = turns ? rotor.omega(v) : 0.0;
        boolean changed = Math.abs(w - omega) > 0.05 * Math.max(0.2, omega) || was != feathered || Double.isNaN(before) || Math.abs(wrap(yaw - before)) > Math.toRadians(2.0);
        omega = w;
        if (changed) {
            setChanged();
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, WindTurbineBlockEntity be) {
        be.spin += be.omega * 0.05;
    }

    /** Giro das pas (rad), no cliente. */
    public double spin(float partialTick) {
        return spin + omega * 0.05 * partialTick;
    }

    public double shownYaw() {
        double target = Double.isNaN(yaw) ? Breeze.yaw(getBlockState().getValue(WindTurbineBlock.FACING)) : yaw;
        if (Double.isNaN(shownYaw)) {
            shownYaw = target;
        }
        if (level != null && level.getGameTime() != lastClientTick) {
            lastClientTick = level.getGameTime();
            shownYaw = wrap(shownYaw + 0.08 * wrap(target - shownYaw));
        }
        return shownYaw;
    }

    public boolean feathered() {
        return feathered;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!(stack.getItem() instanceof RotorBladeItem item)) {
            return false;
        }
        BlockState state = getBlockState();
        int n = state.getValue(WindTurbineBlock.BLADES);
        if (n > 0 && WindTurbineBlock.blade(state) != item.blade()) {
            player.displayClientMessage(Component.translatable("vehicle.mechanica.rotor.mixed"), true);
            return true;
        }
        if (n >= WindTurbineBlock.MAX_BLADES) {
            return true;
        }
        stack.consume(1, player);
        level.setBlock(worldPosition, state.setValue(WindTurbineBlock.BLADES, n + 1).setValue(WindTurbineBlock.BLADE, item.blade().ordinal()), Block.UPDATE_ALL);
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    /** Agachado tira uma pa. */
    @Override
    public Component useSneaking(Player player) {
        BlockState state = getBlockState();
        int n = state.getValue(WindTurbineBlock.BLADES);
        if (n > 0) {
            level.setBlock(worldPosition, state.setValue(WindTurbineBlock.BLADES, n - 1), Block.UPDATE_ALL);
            ItemStack back = new ItemStack(ModItems.ROTOR_BLADES.get(WindTurbineBlock.blade(state)).get());
            if (!player.hasInfiniteMaterials() && !player.getInventory().add(back)) {
                Block.popResource(level, worldPosition, back);
            }
        }
        return report();
    }

    @Override
    public Component report() {
        int n = blades();
        String state = n < 2 ? "few" : blocked != null ? "blocked" : feathered ? "feathered" : air.speed() < CUT_IN ? "calm" : "turning";
        WindRotor r = rotor(blade(), Math.max(2, n));
        return Component.translatable("renewable.mechanica.turbine." + state, String.format(Locale.ROOT, "%.1f", air.speed()), air.compass(),
                String.format(Locale.ROOT, "%.0f", air.height()), String.format(Locale.ROOT, "%.1f", output.watts() / 1000.0),
                String.format(Locale.ROOT, "%.1f", available / 1000.0), String.format(Locale.ROOT, "%.0f", r.ratedWatts() / 1000.0), n,
                String.format(Locale.ROOT, "%.0f", 2.0 * r.radius()), blocked == null ? "" : blocked.toShortString());
    }

    /** Quebrada, as pas caem junto. */
    @Override
    public void dropContents() {
        int n = blades();
        if (n > 0 && level != null) {
            Block.popResource(level, worldPosition, new ItemStack(ModItems.ROTOR_BLADES.get(blade()).get(), n));
        }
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
        tag.putDouble("omega", omega);
        tag.putBoolean("feathered", feathered);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        yaw = tag.contains("yaw") ? tag.getDouble("yaw") : Double.NaN;
        omega = tag.getDouble("omega");
        feathered = tag.getBoolean("feathered");
    }
}
