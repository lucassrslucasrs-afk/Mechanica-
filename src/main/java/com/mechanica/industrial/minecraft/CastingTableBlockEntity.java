package com.mechanica.industrial.minecraft;

import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.InventoryData;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.industrial.metallurgy.CastingMold;
import com.mechanica.industrial.metallurgy.MetalCharge;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Mesa de moldagem: um molde, que nao se gasta, e a peca pronta. Agua encostada esfria mais rapido. */
public final class CastingTableBlockEntity extends PersistentBlockEntity implements Operable, Clearable, IMeasurable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final int MOLD = 0;
    private static final int PRODUCT = 1;
    private static final double TICK_SECONDS = 0.05;
    private static final double MAX_KILOGRAMS = 1.0e6;
    private static final String ITEMS = "items";
    private static final String CAST = "cast";
    private static final String METAL = "metal";
    private static final String NEEDED = "needed_kg";

    /** Passos de nivel e de temperatura que mudam o desenho. */
    private static final int SHOWN_STEPS = 12;
    private static final double SHOWN_KELVIN = 50.0;
    private static final int LOOK_FACTOR = 100;

    private int shown;
    private boolean itemsChanged;
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == MOLD && !hasUnreadableData() && level != null && book().isMold(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == MOLD ? 1 : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            itemsChanged = true;
            setChanged();
        }
    };
    private final IItemHandler automation = new ProductOnly();
    private CastingMold mold;
    private String savedMetal = "";
    private double savedNeeded;
    private MetalChargeNbt.Stored saved = new MetalChargeNbt.Stored(ambient(), Map.of());

    public CastingTableBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CASTING_TABLE.get(), pos, blockState);
    }

    private static double ambient() {
        return MechanicaConfig.serverSettings().ambientTemperatureKelvin();
    }

    private MetallurgyBook book() {
        return MetallurgyBook.of(level.registryAccess());
    }

    // ---------- para a fundicao ----------

    CastingMold mold() {
        if (mold == null) {
            mold = new CastingMold(saved.kelvin(), book()::melt);
            if (!savedMetal.isEmpty() && book().melt(savedMetal) != null) {
                mold.restore(savedMetal, savedNeeded, saved.contents().getOrDefault(savedMetal, new MetalCharge.Portion(0.0, 0.0)));
            }
        }
        return mold;
    }

    ItemStack moldItem() {
        return items.getStackInSlot(MOLD);
    }

    /** Sem peca esperando: pode moldar outra. */
    boolean vacant() {
        return items.getStackInSlot(PRODUCT).isEmpty();
    }

    // ---------- tick ----------

    static void serverTick(Level level, BlockPos pos, BlockState state, CastingTableBlockEntity be) {
        if (!be.hasUnreadableData()) {
            be.run();
            be.show();
        }
    }

    private void run() {
        CastingMold m = mold();
        if (m.empty()) {
            return;
        }
        m.cool(ambient(), HotMachineBlockEntity.touchesWater(level, worldPosition), TICK_SECONDS);
        saveLater();
        if (m.ready()) {
            MetallurgyBook.Casting c = book().casting(moldItem(), m.metal());
            if (c == null) {
                m.clear(); // o datapack mudou: a peca nao existe mais
            } else if (vacant()) {
                items.setStackInSlot(PRODUCT, c.product().copy());
                ProductionBus.produced(level, worldPosition, c.product());
                m.release();
            }
        }
    }

    // ---------- para desenhar ----------

    /** Avisa o cliente so quando o desenho muda. */
    private void show() {
        CastingMold m = mold();
        int now = m.empty() ? 0 : 1 + (int) (SHOWN_STEPS * m.charge().totalKilograms() / m.neededKilograms())
                + LOOK_FACTOR * (int) (m.charge().kelvin() / SHOWN_KELVIN);
        if (now != shown || itemsChanged) {
            shown = now;
            itemsChanged = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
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

    /** Quanto do molde esta cheio, de 0 a 1, no ultimo aviso do servidor. */
    public double shownFill() {
        MetalCharge.Portion p = saved.contents().get(savedMetal);
        return p == null || savedNeeded <= 0.0 ? 0.0 : Math.min(1.0, p.kilograms() / savedNeeded);
    }

    public double shownKelvin() {
        return saved.kelvin();
    }

    /** A peca pronta ou, sem ela, o molde. */
    public ItemStack shownItem() {
        return vacant() ? moldItem() : items.getStackInSlot(PRODUCT);
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        ItemStack rest = items.insertItem(MOLD, stack.copy(), false);
        int moved = stack.getCount() - rest.getCount();
        stack.consume(moved, player);
        return moved > 0;
    }

    @Override
    public Component useEmptyHand(Player player) {
        give(PRODUCT, player);
        return report();
    }

    /** Tira o molde, se nao ha metal nele. */
    @Override
    public Component useSneaking(Player player) {
        if (mold().empty()) {
            give(MOLD, player);
        }
        return report();
    }

    private void give(int slot, Player player) {
        ItemStack stack = items.getStackInSlot(slot);
        if (!stack.isEmpty()) {
            items.setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    @Override
    public Component report() {
        if (moldItem().isEmpty()) {
            return Component.translatable("machine.mechanica.casting.no_mold");
        }
        CastingMold m = mold();
        if (m.empty()) {
            return Component.translatable("machine.mechanica.casting.waiting", moldItem().getHoverName());
        }
        return Component.translatable(m.full() ? "machine.mechanica.casting.cooling" : "machine.mechanica.casting.filling",
                Component.translatable(book().name(m.metal())), String.format(Locale.ROOT, "%.0f", Temperature.kelvinToCelsius(m.charge().kelvin())));
    }

    @Override
    public void dropContents() {
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
        clearContent();
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < items.getSlots(); i++) {
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    IItemHandler automation() {
        return automation;
    }

    /** Funis so levam a peca pronta: o molde fica. */
    private final class ProductOnly implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(PRODUCT);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return items.extractItem(PRODUCT, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(PRODUCT);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }

    @Override
    public Map<Quantity, Double> measurements() {
        return Map.of(Quantity.TEMPERATURE, mold().charge().kelvin());
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        InventoryData.save(items, tag, ITEMS, registries);
        boolean live = mold != null;
        tag.putString(METAL, live ? (mold.empty() ? "" : mold.metal()) : savedMetal);
        tag.putDouble(NEEDED, live ? mold.neededKilograms() : savedNeeded);
        MetalChargeNbt.save(tag, CAST, live ? mold.charge().kelvin() : saved.kelvin(), live ? mold.charge().contents() : saved.contents());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        String metal = tag.getString(METAL);
        double needed = metal.isEmpty() ? 0.0 : Validate.inRange(tag.getDouble(NEEDED), 1.0e-6, MAX_KILOGRAMS, NEEDED);
        MetalChargeNbt.Stored cast = MetalChargeNbt.load(tag, CAST);
        InventoryData.load(items, tag, ITEMS, registries);
        savedMetal = metal;
        savedNeeded = needed;
        saved = cast;
        mold = null;
    }
}
