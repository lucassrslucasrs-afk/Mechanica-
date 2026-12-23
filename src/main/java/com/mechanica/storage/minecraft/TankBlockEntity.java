package com.mechanica.storage.minecraft;

import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.config.ConfigLimits;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.bulk.LiquidColumn;
import com.mechanica.util.Stagger;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Reservatorio de um metro. Empilhados, o liquido escorre para o de baixo, e a pressao no fundo soma as alturas. */
public final class TankBlockEntity extends StorageBlockEntity implements IMeasurable {
    private static final int FLOW_TICKS = 10;
    /** Quanto escorre para o de baixo a cada vez (mB). */
    private static final int FLOW_AMOUNT = 1000;
    /** Reservatorios de uma coluna que contam para a pressao. */
    private static final int MAX_COLUMN = 64;
    private static final String FLUID = "fluid";

    private final FluidTank tank = new FluidTank(settings().tankBuckets() * FluidType.BUCKET_VOLUME) {
        @Override
        protected void onContentsChanged() {
            contentsChanged();
        }
    };

    public TankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_TANK.get(), pos, state);
    }

    /** Nulo enquanto os dados salvos nao puderem ser lidos. */
    IFluidHandler automation() {
        return hasUnreadableData() ? null : tank;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, TankBlockEntity be) {
        if (Stagger.due(level.getGameTime(), FLOW_TICKS, pos.asLong()) && !be.tank.isEmpty() && level.getBlockEntity(pos.below()) instanceof TankBlockEntity below
                && below.automation() != null) {
            FluidStack moving = be.tank.drain(FLOW_AMOUNT, IFluidHandler.FluidAction.SIMULATE);
            int accepted = below.tank.fill(moving, IFluidHandler.FluidAction.EXECUTE);
            if (accepted > 0) {
                be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    @Override
    protected double fillFraction() {
        return (double) tank.getFluidAmount() / tank.getCapacity();
    }

    @Override
    protected boolean contentsEmpty() {
        return tank.isEmpty();
    }

    /** O nivel ja e lido de qualquer tanque; aqui entram pressao no fundo e temperatura. */
    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        FluidType fluid = tank.getFluid().getFluidType();
        out.put(Quantity.PRESSURE, LiquidColumn.bottomPressure(tank.isEmpty() ? 0.0 : fluid.getDensity(), columnHeight()));
        if (!tank.isEmpty()) {
            out.put(Quantity.TEMPERATURE, (double) fluid.getTemperature());
        }
        return out;
    }

    /** Altura de liquido, em metros, enquanto os reservatorios acima estiverem cheios em sequencia. */
    private double columnHeight() {
        double height = Math.min(1.0, fillFraction());
        BlockPos up = worldPosition.above();
        for (int i = 1; i < MAX_COLUMN && height == i && level.getBlockEntity(up) instanceof TankBlockEntity above
                && FluidStack.isSameFluidSameComponents(above.tank.getFluid(), tank.getFluid()); i++) {
            height += Math.min(1.0, above.fillFraction());
            up = up.above();
        }
        return height;
    }

    // ---------- cliques ----------

    /** Balde cheio esvazia aqui; balde vazio enche. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        InteractionHand hand = player.getItemInHand(InteractionHand.MAIN_HAND) == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return automation() != null && FluidUtil.interactWithFluidHandler(player, hand, tank);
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
        return tank.isEmpty() ? Component.translatable("storage.mechanica.empty")
                : Component.translatable("storage.mechanica.tank", tank.getFluid().getHoverName(), tank.getFluidAmount(), tank.getCapacity());
    }

    // ---------- conteudo ----------

    @Override
    public void clearContent() {
        tank.setFluid(FluidStack.EMPTY);
        contentsChanged();
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(FLUID, tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        if (!tag.contains(FLUID, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Liquido ausente");
        }
        tank.readFromNBT(registries, tag.getCompound(FLUID));
        Validate.inRange(tank.getFluidAmount(), 0, ConfigLimits.TANK_BUCKETS.max() * FluidType.BUCKET_VOLUME, FLUID);
    }
}
