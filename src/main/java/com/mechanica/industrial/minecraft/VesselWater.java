package com.mechanica.industrial.minecraft;

import com.mechanica.fluid.grid.FluidVolume;
import com.mechanica.fluid.grid.PipePort;
import com.mechanica.physics.Constants;
import com.mechanica.thermal.steam.SteamVessel;
import java.util.function.Supplier;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A agua de um vaso de pressao, para canos e baldes. Canos do Mechanica enfrentam a pressao de verdade; baldes e canos de outros
 * mods so conseguem mexer nele sem pressao.
 *
 * @param fills verdadeiro = so recebe (caldeira); falso = so entrega (condensador)
 * @param changed chamado quando a agua muda
 */
record VesselWater(Supplier<SteamVessel> vessel, boolean fills, double ambientKelvin, Runnable changed) implements PipePort, IFluidHandler {
    static final String WATER = "minecraft:water";
    /** Folga sobre a pressao do ar com que ainda se abre a tampa. */
    private static final double OPENABLE = 1.2 * Constants.STANDARD_ATMOSPHERE;

    private static int millibuckets(double kilograms) {
        return (int) Math.floor(kilograms / FluidVolume.WATER_KG_PER_MB + 1.0e-6);
    }

    // ---------- canos do Mechanica ----------

    @Override
    public String fluid() {
        return !fills && available() > 0 ? WATER : null;
    }

    @Override
    public boolean accepts(String fluid) {
        return fills && fluid.equals(WATER);
    }

    @Override
    public int available() {
        return fills ? 0 : millibuckets(vessel.get().liquidKg());
    }

    @Override
    public int room() {
        return fills ? millibuckets(vessel.get().liquidRoom()) : 0;
    }

    @Override
    public int give(int amount) {
        int out = Math.min(amount, available());
        if (out > 0) {
            vessel.get().drainWater(out * FluidVolume.WATER_KG_PER_MB);
            changed.run();
        }
        return out;
    }

    @Override
    public int take(String fluid, int amount) {
        int in = accepts(fluid) ? Math.min(amount, room()) : 0;
        if (in > 0) {
            vessel.get().feedWater(in * FluidVolume.WATER_KG_PER_MB, ambientKelvin);
            changed.run();
        }
        return in;
    }

    /** Frio, o vaso respira o ar de fora: nao suca agua por vacuo. O condensador trabalha mesmo em vacuo. */
    @Override
    public double pressurePa() {
        double p = vessel.get().pressure();
        return fills ? Math.max(Constants.STANDARD_ATMOSPHERE, p) : Math.max(1.0, p);
    }

    // ---------- baldes e outros mods ----------

    private boolean openable() {
        return vessel.get().pressure() <= OPENABLE;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        int held = millibuckets(vessel.get().liquidKg());
        return held == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, held);
    }

    @Override
    public int getTankCapacity(int tank) {
        return millibuckets(vessel.get().liquidKg() + vessel.get().liquidRoom());
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is(Fluids.WATER);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (!fills || !resource.is(Fluids.WATER) || !openable()) {
            return 0;
        }
        return action.execute() ? take(WATER, resource.getAmount()) : Math.min(room(), resource.getAmount());
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.is(Fluids.WATER) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int out = openable() ? Math.min(maxDrain, available()) : 0;
        if (out > 0 && action.execute()) {
            out = give(out);
        }
        return out <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, out);
    }
}
