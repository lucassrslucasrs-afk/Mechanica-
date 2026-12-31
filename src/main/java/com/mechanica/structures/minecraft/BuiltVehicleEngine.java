package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.structures.vehicle.EngineSize;
import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Controlador de motor montado bloco a bloco que tambem funciona num veiculo. O motor no chao grava, nos proprios dados, as
 * medidas que calculou pelas pecas (potencia, peso, rendimento, calor) e o lado por onde sai o eixo; o veiculo le dali, sem
 * precisar do mundo em volta.
 */
public interface BuiltVehicleEngine {
    String WATTS = "vehicle_watts";
    String MASS = "vehicle_mass";
    String EFFICIENCY = "vehicle_efficiency";
    String COOLING = "vehicle_cooling";
    String FAMILY = "vehicle_family";
    String OUT = "vehicle_out";

    /** Energia do combustivel que o controlador guarda, para o veiculo gastar (J), e quanto era ao montar. */
    String FUEL = "vehicle_fuel";
    String FUEL_FULL = "vehicle_fuel_full";

    /** Peso so do controlador; as pecas pesam por si (kg). */
    double CONTROLLER_KG = 80.0;

    /** Grava o motor pronto; com {@code size} nulo, apaga (motor incompleto ou que nao anda num veiculo). */
    static void write(CompoundTag tag, EngineSize size, Face out) {
        if (size == null || out == null || size.builtFamily() == null) {
            tag.remove(FAMILY);
            return;
        }
        tag.putString(FAMILY, size.builtFamily().name());
        tag.putDouble(WATTS, size.watts());
        tag.putDouble(MASS, size.massKg());
        tag.putDouble(EFFICIENCY, size.efficiency());
        tag.putDouble(COOLING, size.airCoolingWatts());
        tag.putInt(OUT, out.ordinal());
    }

    /**
     * Grava a energia dos galoes, celulas ou cilindros que estao no controlador: num veiculo, o motor queima o proprio
     * combustivel, e nao so o carvao dos tanques do veiculo.
     *
     * @param each energia de um item (J); zero se o item nao serve para este motor
     */
    static void writeFuel(CompoundTag tag, IItemHandlerModifiable items, ToDoubleFunction<ItemStack> each) {
        double joules = 0.0;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                joules += Math.max(0.0, each.applyAsDouble(stack)) * stack.getCount();
            }
        }
        tag.putDouble(FUEL, joules);
        tag.putDouble(FUEL_FULL, joules);
    }

    /** Ao desmontar o veiculo: tira do controlador os itens que o veiculo queimou. */
    static void readFuel(CompoundTag tag, IItemHandlerModifiable items, ToDoubleFunction<ItemStack> each) {
        if (!tag.contains(FUEL) || !tag.contains(FUEL_FULL)) {
            return;
        }
        double used = tag.getDouble(FUEL_FULL) - tag.getDouble(FUEL);
        for (int i = 0; i < items.getSlots() && used > 0.0; i++) {
            ItemStack stack = items.getStackInSlot(i);
            double one = stack.isEmpty() ? 0.0 : each.applyAsDouble(stack);
            if (!(one > 0.0)) {
                continue;
            }
            int gone = (int) Math.min(stack.getCount(), Math.round(used / one));
            if (gone > 0) {
                items.setStackInSlot(i, stack.copyWithCount(stack.getCount() - gone));
                used -= gone * one;
            }
        }
        tag.remove(FUEL);
        tag.remove(FUEL_FULL);
    }

    /** O motor gravado; nulo se nao ha. */
    static EngineSize read(CompoundTag data) {
        if (data == null || !data.contains(FAMILY)) {
            return null;
        }
        EngineSize.Built family;
        try {
            family = EngineSize.Built.valueOf(data.getString(FAMILY));
        } catch (IllegalArgumentException e) {
            return null;
        }
        double watts = data.getDouble(WATTS);
        double eff = data.getDouble(EFFICIENCY);
        if (!(watts > 0.0) || !Double.isFinite(watts) || !(eff > 0.0) || eff > 1.0) {
            return null;
        }
        return EngineSize.built(family, watts, data.getDouble(MASS), eff, data.getDouble(COOLING));
    }

    /** Lado por onde sai o eixo; nulo se nao ha motor gravado. */
    static Face out(CompoundTag data) {
        if (read(data) == null) {
            return null;
        }
        int i = data.getInt(OUT);
        return i >= 0 && i < Face.values().length ? Face.values()[i] : null;
    }
}
