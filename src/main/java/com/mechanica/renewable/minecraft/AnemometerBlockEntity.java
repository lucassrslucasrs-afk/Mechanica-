package com.mechanica.renewable.minecraft;

import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.util.Stagger;
import java.util.Locale;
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

/** O anemometro: le o vento a cada segundo, avisa o redstone quando muda e manda a velocidade para as conchas girarem. */
public final class AnemometerBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double METERS_PER_LEVEL = 2.0;
    /** Conchas de 8 cm de raio giram a cerca de um terco do vento na borda. */
    private static final double CUPS = 0.35 / 0.08;

    private Breeze.Air air = Breeze.Air.CALM;
    private double speed;
    private int signal;
    private double spin;

    public AnemometerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ANEMOMETER.get(), pos, state);
    }

    int signal() {
        return signal;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, AnemometerBlockEntity be) {
        if (level instanceof ServerLevel server && Stagger.due(server.getGameTime(), 20, pos.asLong())) {
            be.air = Breeze.at(server, pos, 0.5);
            int now = (int) Math.min(15, Math.floor(be.air.speed() / METERS_PER_LEVEL));
            if (now != be.signal) {
                be.signal = now;
                server.updateNeighborsAt(pos, state.getBlock());
                server.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
            if (Math.abs(be.air.speed() - be.speed) > 0.3) {
                be.speed = be.air.speed();
                be.setChanged();
                server.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, AnemometerBlockEntity be) {
        be.spin += be.speed * CUPS * 0.05;
    }

    public double spin(float partialTick) {
        return spin + speed * CUPS * 0.05 * partialTick;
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
        return Component.translatable("renewable.mechanica.anemometer", String.format(Locale.ROOT, "%.1f", air.speed()), air.compass(),
                String.format(Locale.ROOT, "%.0f", 100.0 * air.shelter()), String.format(Locale.ROOT, "%.0f", air.height()), signal);
    }

    @Override
    public void dropContents() {}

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
        tag.putDouble("speed", speed);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        speed = tag.getDouble("speed");
    }
}
