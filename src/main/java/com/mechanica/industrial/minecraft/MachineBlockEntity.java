package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.machine.IMachine;
import com.mechanica.api.machine.MachineState;
import com.mechanica.api.machine.MachineTotals;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.sensor.Readings;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.config.ServerSettings;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.InventoryData;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineControl;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.physics.units.Temperature;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Parte comum das maquinas com inventario e eixo: tick, cliques, conserto, texto de estado e persistencia. */
public abstract class MachineBlockEntity extends ShaftNodeBlockEntity implements IMachine, IControllable, Operable, Clearable {
    protected static final double TICK_SECONDS = 0.05;
    /** Desgaste retirado por lingote de ferro. */
    private static final double REPAIR_PER_INGOT = 0.25;
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String MACHINE = "machine";
    private static final String ITEMS = "items";

    protected final Inventory items;
    private MachineState state = MachineState.IDLE;
    private MachineIssue issue;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState, int slots) {
        super(type, pos, blockState);
        this.items = new Inventory(slots);
    }

    /** Inventario que pergunta a maquina o que pode entrar. */
    protected final class Inventory extends ItemStackHandler {
        private Inventory(int slots) {
            super(slots);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !hasUnreadableData() && accepts(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return holdsOne(slot) ? 1 : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            contentsChanged();
        }

        /** Guarda um produto num compartimento de saida, que recusa itens por {@link #insertItem}; falso se nao coube. */
        boolean insertProduct(int slot, ItemStack product) {
            ItemStack held = getStackInSlot(slot);
            if (held.isEmpty()) {
                setStackInSlot(slot, product.copy());
                return true;
            }
            if (!ItemStack.isSameItemSameComponents(held, product) || held.getCount() + product.getCount() > held.getMaxStackSize()) {
                return false;
            }
            ItemStack joined = held.copy();
            joined.grow(product.getCount());
            setStackInSlot(slot, joined);
            return true;
        }
    }

    protected static ServerSettings settings() {
        return MechanicaConfig.serverSettings();
    }

    // ---------- cada maquina ----------

    protected abstract Machine machine();

    /** Substitui a maquina pelo estado salvo. */
    protected abstract void restore(MachineStatus status);

    /** Verdadeiro se o item pode ENTRAR no compartimento. */
    protected abstract boolean accepts(int slot, ItemStack stack);

    /** Verdadeiro se o compartimento aceita um item so, como o de uma peca montada na maquina. */
    protected boolean holdsOne(int slot) {
        return false;
    }

    protected void contentsChanged() {}

    /** Um tick no servidor, com o eixo ja na rede. */
    protected abstract void run(ServerLevel level);

    /** Leituras gerais do texto de estado. */
    protected Component summary() {
        return Component.translatable("machine.mechanica.report",
                number("%.0f", Rotation.radPerSecondToRpm(Math.abs(shaftState().omega()))), number("%.1f", currentPowerWatts() / 1000.0),
                number("%.0f", Temperature.kelvinToCelsius(machine().kelvin())), number("%.0f", 100.0 * machine().wear().effectiveWear()));
    }

    /** Trecho proprio do texto de estado. */
    protected abstract Component details();

    protected final void setState(MachineState newState, MachineIssue newIssue) {
        state = newState;
        issue = newIssue;
    }

    static void serverTick(Level level, BlockPos pos, BlockState blockState, MachineBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData() && (be.shaftEnds().isEmpty() || LevelShafts.get(server).contains(pos))) {
            be.run(server);
        }
    }

    /** A ferramenta so se mexe enquanto ha trabalho sendo feito. */
    @Override
    public double workRate() {
        return state == MachineState.OPERATING ? Math.abs(shaftRate()) : 0.0;
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of(LevelStructureView.toFace(getBlockState().getValue(MachineBlock.FACING).getOpposite()));
    }

    // ---------- cliques ----------

    /** Abastece ou, com ferro, conserta. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        boolean broken = machine().wear().effectiveWear() >= 1.0;
        if (!broken && insert(stack, player)) {
            return true;
        }
        if (!stack.is(Items.IRON_INGOT) || machine().wear().wear() <= 0.0) {
            return false;
        }
        machine().repair(REPAIR_PER_INGOT);
        stack.consume(1, player);
        setChanged();
        return true;
    }

    private boolean insert(ItemStack stack, Player player) {
        ItemStack rest = stack.copy();
        for (int i = 0; i < items.getSlots() && !rest.isEmpty(); i++) {
            rest = items.insertItem(i, rest, false);
        }
        int moved = stack.getCount() - rest.getCount();
        stack.consume(moved, player);
        return moved > 0;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    /** Liga e desliga. */
    @Override
    public Component useSneaking(Player player) {
        switchOn(!isOn());
        return Component.translatable(machine().isOn() ? "machine.mechanica.switched_on" : "machine.mechanica.switched_off");
    }

    /** Motivo da parada; nulo se funciona. */
    public MachineIssue issue() {
        return issue;
    }

    /** Estado e motivo da parada, sem as leituras. */
    public Component statusText() {
        return MachineMessages.describe(state, issue);
    }

    @Override
    public Component report() {
        return MachineMessages.describe(state, issue).append(" | ").append(summary()).append(" | ").append(details());
    }

    protected static String number(String format, double value) {
        return String.format(Locale.ROOT, format, value);
    }

    // ---------- inventario ----------

    /** Entrega ao jogador os compartimentos de {@code from} ate antes de {@code to}. */
    protected final void give(int from, int to, Player player) {
        for (int i = from; i < to; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                items.setStackInSlot(i, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(stack);
            }
        }
    }

    /** Quanto ha dentro, na mesma escala de um bau. */
    final int comparatorSignal() {
        return ItemHandlerHelper.calcRedstoneFromInventory(items);
    }

    @Override
    public void dropContents() {
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
        clearContent();
    }

    /** Tambem usado ao montar uma estrutura, que leva o conteudo junto. */
    @Override
    public void clearContent() {
        for (int i = 0; i < items.getSlots(); i++) {
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // ---------- leituras ----------

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.MACHINE_STATE, Readings.machineState(state));
        if (machine().spec().thermal() != null) {
            out.put(Quantity.TEMPERATURE, machine().kelvin());
        }
        return out;
    }

    // ---------- IMachine ----------

    @Override
    public MachineState state() {
        return state;
    }

    @Override
    public double requiredPowerWatts() {
        return machine().spec().ratedWatts();
    }

    /** Potencia trocada com o eixo. */
    @Override
    public double currentPowerWatts() {
        return Math.abs(shaftState().powerWatts());
    }

    @Override
    public MachineTotals totals() {
        return machine().totals();
    }

    // ---------- IControllable ----------

    @Override
    public boolean isOn() {
        return machine().isOn();
    }

    @Override
    public void switchOn(boolean on) {
        machine().setOn(on);
        setChanged();
    }

    @Override
    public boolean canThrottle() {
        return machine().spec().controls().contains(MachineControl.THROTTLE);
    }

    @Override
    public double throttle() {
        return machine().throttle();
    }

    @Override
    public void setThrottle(double fraction) {
        machine().setThrottle(fraction);
        setChanged();
    }

    // ---------- persistencia ----------

    @Override
    protected final MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        MachineStatusNbt.save(tag, MACHINE, machine().status());
        InventoryData.save(items, tag, ITEMS, registries);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        MachineStatus status = MachineStatusNbt.load(tag, MACHINE);
        InventoryData.load(items, tag, ITEMS, registries);
        restore(status);
    }
}
