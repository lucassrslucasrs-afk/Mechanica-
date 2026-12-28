package com.mechanica.client.sound;

import java.util.Map;
import java.util.Set;

/** O som de cada bloco parado no mundo. Os eixos simples sao silenciosos: quem faz barulho e o que encosta em algo. */
final class MachineNoises {
    /** @param working so com a maquina trabalhando; falso = sempre que o eixo gira */
    record Voice(Noise noise, boolean working) {}

    private static final Map<String, Voice> BY_BLOCK = Map.ofEntries(
            shaft("fuel_engine", Noise.FUEL_ENGINE), shaft("engine_block", Noise.FUEL_ENGINE), shaft("v_engine_block", Noise.FUEL_ENGINE), shaft("industrial_engine_block", Noise.FUEL_ENGINE), shaft("engine_core", Noise.FUEL_ENGINE),
            work("steam_turbine", Noise.TURBINE),
            shaft("generator", Noise.ELECTRIC), shaft("electric_motor", Noise.ELECTRIC), shaft("motor_housing", Noise.ELECTRIC), shaft("industrial_motor_housing", Noise.ELECTRIC),
            shaft("fluid_pump", Noise.PUMP),
            shaft("cogwheel", Noise.GEARS), shaft("large_cogwheel", Noise.GEARS), shaft("reverser", Noise.GEARS), shaft("cardan", Noise.GEARS),
            shaft("speed_controller", Noise.GEARS), shaft("heavy_gearbox", Noise.GEARS), shaft("screw_piston", Noise.GEARS),
            shaft("reduction_box", Noise.GEARS), shaft("multiplier_box", Noise.GEARS), shaft("manual_gearbox", Noise.GEARS), shaft("automatic_gearbox", Noise.GEARS), shaft("multi_gearbox", Noise.GEARS), shaft("industrial_transmission", Noise.GEARS),
            shaft("open_differential", Noise.GEARS), shaft("lockable_differential", Noise.GEARS), shaft("track_differential", Noise.GEARS), shaft("industrial_differential", Noise.GEARS), shaft("torque_distributor", Noise.GEARS), shaft("transfer_case", Noise.GEARS),
            work("crusher", Noise.CRUSHING), work("shredder", Noise.CRUSHING), work("grinder", Noise.CRUSHING), work("processor_core", Noise.CRUSHING),
            work("saw", Noise.CUTTING), work("lathe", Noise.CUTTING), work("drill", Noise.CUTTING), work("mill", Noise.CUTTING),
            work("mixer", Noise.MIXING), work("separator", Noise.MIXING),
            work("conveyor", Noise.BELT), work("sorter", Noise.BELT), work("splitter", Noise.BELT), work("item_elevator", Noise.BELT));

    private MachineNoises() {}

    private static Map.Entry<String, Voice> shaft(String block, Noise noise) {
        return Map.entry(block, new Voice(noise, false));
    }

    private static Map.Entry<String, Voice> work(String block, Noise noise) {
        return Map.entry(block, new Voice(noise, true));
    }

    /** @return nulo se o bloco e silencioso */
    static Voice of(String block) {
        return BY_BLOCK.get(block);
    }

    static Set<String> blocks() {
        return BY_BLOCK.keySet();
    }
}
