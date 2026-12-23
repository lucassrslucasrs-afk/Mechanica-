package com.mechanica.automation.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.ISensor;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.program.InputPort;
import com.mechanica.automation.program.OutputPort;
import com.mechanica.automation.program.ProgramRun;
import com.mechanica.automation.sensor.QuantityFormat;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Os seis lados de um controlador durante UM tick: cada vizinho e lido no maximo uma vez. */
final class ControllerPorts implements ProgramRun.Ports {
    private final Level level;
    private final BlockPos pos;
    private final Map<Face, Map<Quantity, Double>> readings = new EnumMap<>(Face.class);

    ControllerPorts(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    static Direction direction(Face face) {
        return Direction.valueOf(face.name());
    }

    @Override
    public double read(InputPort port) {
        if (port.quantity() == null) {
            return RedstoneInput.strength(level, pos, direction(port.face()));
        }
        Double value = readings.computeIfAbsent(port.face(), this::measure).get(port.quantity());
        return value == null ? Double.NaN : QuantityFormat.friendly(port.quantity(), value);
    }

    /** Leituras do vizinho; se ele e um sensor, a do bloco em que esta preso. */
    private Map<Quantity, Double> measure(Face face) {
        Direction side = direction(face);
        BlockPos target = pos.relative(side);
        Map<Quantity, Double> all = BlockReadings.of(level, target, side.getOpposite());
        ISensor sensor = level.isLoaded(target) ? level.getCapability(MechanicaCapabilities.SENSOR, target, side.getOpposite()) : null;
        if (sensor != null) {
            all.put(sensor.quantity(), sensor.read());
        }
        return all;
    }

    @Override
    public boolean exists(OutputPort port) {
        return !port.command() || actuator(port.face()) != null;
    }

    /** Nulo se o vizinho nao e um atuador. */
    IActuator actuator(Face face) {
        Direction side = direction(face);
        BlockPos target = pos.relative(side);
        return level.isLoaded(target) ? level.getCapability(MechanicaCapabilities.ACTUATOR, target, side.getOpposite()) : null;
    }
}
