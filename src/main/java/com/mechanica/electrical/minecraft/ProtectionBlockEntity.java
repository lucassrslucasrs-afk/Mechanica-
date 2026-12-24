package com.mechanica.electrical.minecraft;

import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.minecraft.RedstoneInput;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.electrical.protection.CircuitBreaker;
import com.mechanica.electrical.protection.Fuse;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.world.effect.Effects;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Disjuntor ou caixa de fusivel. Se esta fechado fica no estado do bloco. */
public final class ProtectionBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double BREAKER_AMPERES = 120.0;
    private static final double BREAKER_HEAT = 60_000.0;
    private static final double BREAKER_MAGNETIC = 5.0;
    private static final double FUSE_AMPERES = 60.0;
    private static final double FUSE_HEAT = 15_000.0;
    private static final double COOLING_SECONDS = 10.0;
    private static final String TRIPPED = "tripped";

    private final RedstoneInput redstone = new RedstoneInput();
    /** Desligou sozinho, e nao pela mao de alguem. */
    private boolean tripped;

    public ProtectionBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PROTECTION.get(), pos, state);
    }

    private boolean fuse() {
        return getBlockState().getBlock() instanceof FuseBoxBlock;
    }

    private boolean closed() {
        return getBlockState().getValue(InlineBlock.ENABLED);
    }

    @Override
    protected WirePart part() {
        return WirePart.gate(LevelStructureView.toFace(getBlockState().getValue(InlineBlock.FACING)), fuse() ? new Fuse(FUSE_AMPERES, FUSE_HEAT, COOLING_SECONDS)
                : new CircuitBreaker(BREAKER_AMPERES, BREAKER_HEAT, COOLING_SECONDS, BREAKER_MAGNETIC));
    }

    @Override
    protected void joined(LevelWires wires) {
        wires.setClosed(worldPosition, closed());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ProtectionBlockEntity be) {
        if (!(level instanceof ServerLevel server) || be.hasUnreadableData()) {
            return;
        }
        if (be.closed() && LevelWires.get(server).tripped(pos)) {
            be.tripped = true;
            be.set(server, false);
        }
        OptionalInt signal = be.fuse() ? OptionalInt.empty() : be.redstone.poll(level, pos);
        if (signal.isPresent()) {
            be.set(server, signal.getAsInt() == 0);
        }
    }

    private void set(ServerLevel server, boolean closed) {
        if (closed == closed()) {
            return;
        }
        tripped &= !closed;
        server.setBlock(worldPosition, getBlockState().setValue(InlineBlock.ENABLED, closed), Block.UPDATE_CLIENTS);
        LevelWires.get(server).setClosed(worldPosition, closed);
        if (fuse() && !closed) {
            Effects.shortCircuit(server, worldPosition);
        } else {
            Effects.play(server, worldPosition, ModSounds.BREAKER, 0.7F, closed ? 1.1F : 0.9F);
        }
        setChanged();
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.POSITION, closed() ? 1.0 : 0.0);
        return out;
    }

    // ---------- cliques ----------

    /** Fio de cobre num fusivel queimado. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!fuse() || closed() || !stack.is(ModItems.COPPER_WIRE.get()) || !(level instanceof ServerLevel server)) {
            return false;
        }
        stack.consume(1, player);
        set(server, true);
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        if (!fuse() && level instanceof ServerLevel server) {
            set(server, !closed());
        }
        return report();
    }

    /** So olha. */
    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        String state = closed() ? "closed" : fuse() ? "blown" : tripped ? "tripped" : "open";
        Component text = Component.translatable("electric.mechanica.protection." + state, Math.round(fuse() ? FUSE_AMPERES : BREAKER_AMPERES));
        return level instanceof ServerLevel server ? text.copy().append(" | ").append(Meter.text(server, worldPosition)) : text;
    }

    @Override
    public void dropContents() {}

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean(TRIPPED, tripped);
        redstone.save(tag);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        tripped = tag.getBoolean(TRIPPED);
        redstone.load(tag);
    }
}
