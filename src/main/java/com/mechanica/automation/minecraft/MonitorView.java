package com.mechanica.automation.minecraft;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.machine.MachineTotals;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.monitor.EventLog;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/**
 * O que um painel mostra num instante.
 *
 * @param name nome do bloco monitorado
 * @param trouble problema agora
 * @param load carga em relacao a nominal; {@code NaN} se nao se aplica
 * @param totals contadores; nulo se nao e uma maquina
 * @param jobsPerMinute {@code NaN} se ainda nao se sabe
 * @param events problemas passados, com o tempo em {@code tick} contado para tras a partir de agora
 * @param charted grandeza do historico; nula sem historico
 * @param history da mais antiga para a mais nova, na unidade do jogador
 */
public record MonitorView(Component name, Component status, boolean trouble, Map<Quantity, Double> readings, float load, MachineTotals totals,
                          float jobsPerMinute, List<String> alarms, List<EventLog.Event> events, Quantity charted, float[] history) {
    /** Limites ao ler um pacote. */
    static final int MAX_HISTORY = 256;
    private static final int MAX_LIST = 64;
    private static final int NONE = -1;

    void write(RegistryFriendlyByteBuf buf) {
        ComponentSerialization.STREAM_CODEC.encode(buf, name);
        ComponentSerialization.STREAM_CODEC.encode(buf, status);
        buf.writeBoolean(trouble);
        buf.writeVarInt(readings.size());
        readings.forEach((q, v) -> {
            buf.writeByte(q.ordinal());
            buf.writeDouble(v);
        });
        buf.writeFloat(load);
        buf.writeBoolean(totals != null);
        if (totals != null) {
            buf.writeDouble(totals.receivedJoules());
            buf.writeDouble(totals.usefulJoules());
            buf.writeVarLong(totals.jobs());
        }
        buf.writeFloat(jobsPerMinute);
        List<String> shown = alarms.subList(0, Math.min(alarms.size(), MAX_LIST));
        buf.writeVarInt(shown.size());
        shown.forEach(buf::writeUtf);
        buf.writeVarInt(events.size());
        for (EventLog.Event e : events) {
            buf.writeByte(e.state().ordinal());
            buf.writeVarLong(e.tick());
            buf.writeVarInt(e.count());
        }
        buf.writeByte(charted == null ? NONE : charted.ordinal());
        buf.writeVarInt(history.length);
        for (float v : history) {
            buf.writeFloat(v);
        }
    }

    static MonitorView read(RegistryFriendlyByteBuf buf) {
        Component name = ComponentSerialization.STREAM_CODEC.decode(buf);
        Component status = ComponentSerialization.STREAM_CODEC.decode(buf);
        boolean trouble = buf.readBoolean();
        Map<Quantity, Double> readings = new EnumMap<>(Quantity.class);
        for (int i = count(buf, Quantity.values().length); i > 0; i--) {
            readings.put(Quantity.values()[index(buf, Quantity.values().length)], buf.readDouble());
        }
        float load = buf.readFloat();
        MachineTotals totals = buf.readBoolean() ? new MachineTotals(buf.readDouble(), buf.readDouble(), buf.readVarLong()) : null;
        float rate = buf.readFloat();
        List<String> alarms = new ArrayList<>();
        for (int i = count(buf, MAX_LIST); i > 0; i--) {
            alarms.add(buf.readUtf());
        }
        List<EventLog.Event> events = new ArrayList<>();
        for (int i = count(buf, MAX_LIST); i > 0; i--) {
            events.add(new EventLog.Event(MachineState.values()[index(buf, MachineState.values().length)], buf.readVarLong(), buf.readVarInt()));
        }
        int charted = buf.readByte();
        float[] history = new float[count(buf, MAX_HISTORY)];
        for (int i = 0; i < history.length; i++) {
            history[i] = buf.readFloat();
        }
        return new MonitorView(name, status, trouble, readings, load, totals, rate, alarms, events, quantity(charted), history);
    }

    /** Nulo se o numero nao e de nenhuma grandeza. */
    static Quantity quantity(int ordinal) {
        return ordinal >= 0 && ordinal < Quantity.values().length ? Quantity.values()[ordinal] : null;
    }

    private static int count(RegistryFriendlyByteBuf buf, int max) {
        int n = buf.readVarInt();
        if (n < 0 || n > max) {
            throw new IllegalArgumentException("Pacote de painel invalido: " + n);
        }
        return n;
    }

    private static int index(RegistryFriendlyByteBuf buf, int size) {
        int i = buf.readByte();
        if (i < 0 || i >= size) {
            throw new IllegalArgumentException("Pacote de painel invalido: " + i);
        }
        return i;
    }
}
