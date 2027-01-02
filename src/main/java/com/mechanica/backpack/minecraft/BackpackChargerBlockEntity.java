package com.mechanica.backpack.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.electrical.minecraft.LevelWires;
import com.mechanica.electrical.minecraft.WirePartBlockEntity;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.DoubleConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Carregador de baterias da mochila, ligado na rede eletrica: quatro baterias soltas e, de quebra, as baterias da mochila de
 * quem fica em pe em cima. Pede da rede so o que as baterias aceitam (ate 2 kW) como uma carga resistiva {@code V² / P}, e
 * recebe o {@code V² / R} que a tensao de fato da; cada bateria leva a parte dela, limitada pela velocidade de recarga, com o
 * rendimento de carga. Tensao acima do maximo da rede desliga a carga para proteger as celulas.
 */
public final class BackpackChargerBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    public static final double MAX_WATTS = 2_000.0;
    public static final int SLOTS = 4;
    private static final int EVERY = 10;
    private static final double DT = EVERY / 20.0;

    private final SimpleContainer cells = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            BackpackChargerBlockEntity.this.setChanged();
        }
    };
    private double ohms;
    private double watts;

    public BackpackChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BACKPACK_CHARGER.get(), pos, state);
    }

    public SimpleContainer cells() {
        return cells;
    }

    public double watts() {
        return watts;
    }

    @Override
    protected WirePart part() {
        return WirePart.terminal(EnumSet.allOf(Face.class));
    }

    private record Target(com.mechanica.backpack.energy.BackpackCell type, double charge, DoubleConsumer set) {}

    public static void serverTick(Level level, BlockPos pos, BlockState state, BackpackChargerBlockEntity be) {
        if (level instanceof ServerLevel server && level.getGameTime() % EVERY == 0) {
            be.charge(server, LevelWires.get(server).volts(pos));
        }
    }

    /** Um passo: entrega o que a rede deu com a carga pedida e pede de novo. Publico para os testes no jogo. */
    public void charge(ServerLevel server, double volts) {
        List<Target> targets = new ArrayList<>();
        List<Runnable> commits = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            int slot = i;
            ItemStack s = cells.getItem(i);
            if (s.getItem() instanceof BackpackBatteryItem b) {
                targets.add(new Target(b.cell(), BackpackBatteryItem.state(s).charge(), c -> {
                    ItemStack copy = cells.getItem(slot).copy();
                    copy.set(ModDataComponents.BACKPACK_CELL.get(), BackpackBatteryItem.state(copy).withCharge(c));
                    BackpackBatteryItem.identify(copy, server.random);
                    cells.setItem(slot, copy);
                }));
            }
        }
        for (Player pl : server.getEntitiesOfClass(Player.class, new AABB(worldPosition.above()).inflate(-0.05, 0.0, -0.05))) {
            if (pl instanceof ServerPlayer sp && !BackpackEquipment.worn(sp).isEmpty()) {
                worn(sp, targets, commits);
            }
        }
        boolean safe = volts <= MainsVoltage.MAX;
        double got = safe && ohms > 0.0 ? volts * volts / ohms : 0.0; // o que a rede deu com a carga pedida
        double want = 0.0;
        double[] wants = new double[targets.size()];
        for (int i = 0; i < targets.size(); i++) {
            wants[i] = targets.get(i).type().wants(targets.get(i).charge(), DT);
            want += wants[i];
        }
        got = Math.min(got, want);
        watts = got;
        if (got > 0.0) {
            for (int i = 0; i < targets.size(); i++) {
                Target t = targets.get(i);
                t.set().accept(t.type().charged(t.charge(), got * wants[i] / want, DT));
            }
            commits.forEach(Runnable::run);
        }
        double ask = safe ? Math.min(MAX_WATTS, want) : 0.0;
        double next = ask <= 0.0 ? 0.0 : MainsVoltage.NOMINAL * MainsVoltage.NOMINAL / ask;
        if (next != ohms) {
            ohms = next;
            LevelWires.get(server).setLoad(worldPosition, ohms > 0.0 ? ElectricalLoad.resistive(ohms) : null);
        }
    }

    /** As baterias da mochila vestida (principal e extras/auxiliar liberadas), pela mesma porta que o controlador usa. */
    private static void worn(ServerPlayer p, List<Target> targets, List<Runnable> commits) {
        ItemStack chest = BackpackEquipment.worn(p);
        BackpackGeneration gen = BackpackEquipment.data(chest).gen();
        NonNullList<ItemStack> items = BackpackPower.Access.items(p, chest);
        boolean any = false;
        for (int i = BackpackLayout.Compartment.ENERGY.slot(); i < BackpackLayout.SIZE; i++) {
            boolean spot = i == BackpackLayout.Compartment.ENERGY.slot() || BackpackLayout.kind(i) == BackpackLayout.Kind.UPGRADE && BackpackLayout.unlocked(i, gen);
            if (spot && items.get(i).getItem() instanceof BackpackBatteryItem b) {
                int slot = i;
                any = true;
                targets.add(new Target(b.cell(), BackpackBatteryItem.state(items.get(i)).charge(), c -> {
                    ItemStack copy = items.get(slot).copy();
                    copy.set(ModDataComponents.BACKPACK_CELL.get(), BackpackBatteryItem.state(copy).withCharge(c));
                    items.set(slot, copy);
                }));
            }
        }
        if (any) {
            commits.add(() -> BackpackPower.Access.commit(p, chest, items));
        }
    }

    @Override
    protected void joined(LevelWires wires) {
        if (ohms > 0.0) {
            wires.setLoad(worldPosition, ElectricalLoad.resistive(ohms));
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!(stack.getItem() instanceof BackpackBatteryItem)) {
            return false;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (cells.getItem(i).isEmpty()) {
                cells.setItem(i, stack.split(1));
                player.displayClientMessage(report(), true);
                return true;
            }
        }
        player.displayClientMessage(Component.translatable("backpack.mechanica.charger.full"), true);
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        for (int i = SLOTS - 1; i >= 0; i--) {
            if (!cells.getItem(i).isEmpty()) {
                ItemStack out = cells.removeItemNoUpdate(i);
                cells.setChanged();
                if (!player.getInventory().add(out)) {
                    player.drop(out, false);
                }
                break;
            }
        }
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = cells.getItem(i);
            if (s.getItem() instanceof BackpackBatteryItem bat) {
                b.append("  ").append(Math.round(100.0 * BackpackBatteryItem.state(s).charge() / bat.cell().capacity())).append('%');
            }
        }
        return Component.translatable("backpack.mechanica.charger.report", Math.round(watts), b.length() == 0 ? "—" : b.toString().trim());
    }

    @Override
    public void dropContents() {
        if (level != null) {
            Containers.dropContents(level, worldPosition, cells);
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        ContainerHelper.saveAllItems(tag, cells.getItems(), registries);
        tag.putDouble("ohms", ohms);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        cells.clearContent();
        ContainerHelper.loadAllItems(tag, cells.getItems(), registries);
        ohms = tag.getDouble("ohms");
    }
}
