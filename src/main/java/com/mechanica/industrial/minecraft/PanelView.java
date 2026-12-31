package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/**
 * O que o painel industrial mostra de um motor montado, montado no servidor a partir do motor de verdade.
 *
 * @param rpm giro do eixo de saida (RPM)
 * @param torque torque no eixo de saida (N·m)
 * @param watts potencia entregue agora (W)
 * @param available potencia nominal (W)
 * @param consumption o que entra: combustivel, rede ou vapor (W)
 * @param kelvin temperatura; NaN se nao tem
 * @param maxKelvin limite da temperatura; NaN se nao tem
 * @param efficiency rendimento (0 a 1)
 * @param load carga aplicada: entregue / nominal
 * @param wear a peca mais gasta (0 a 1)
 * @param controls quais controles existem: {@link #POWER}, {@link #SPEED}, {@link #PRIORITY}
 */
public record PanelView(Component title, Component config, MachineState state, boolean on, float rpm, float torque, float watts, float available, float consumption,
        float kelvin, float maxKelvin, float efficiency, float load, float wear, List<Component> installed, List<Component> missing, List<Component> alerts,
        List<Component> maintenance, int controls, float power, float speed, int priority, boolean protect) {
    public static final int POWER = 1;
    public static final int SPEED = 2;
    public static final int PRIORITY = 4;
    private static final int MAX_LINES = 12;

    public PanelView {
        installed = List.copyOf(installed.subList(0, Math.min(MAX_LINES, installed.size())));
        missing = List.copyOf(missing.subList(0, Math.min(MAX_LINES, missing.size())));
        alerts = List.copyOf(alerts.subList(0, Math.min(MAX_LINES, alerts.size())));
        maintenance = List.copyOf(maintenance.subList(0, Math.min(MAX_LINES, maintenance.size())));
    }

    public boolean has(int control) {
        return (controls & control) != 0;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, title);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, config);
        buf.writeByte(state.ordinal());
        buf.writeBoolean(on);
        for (float f : new float[] {rpm, torque, watts, available, consumption, kelvin, maxKelvin, efficiency, load, wear, power, speed}) {
            buf.writeFloat(f);
        }
        for (List<Component> list : List.of(installed, missing, alerts, maintenance)) {
            buf.writeVarInt(list.size());
            list.forEach(c -> ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, c));
        }
        buf.writeByte(controls);
        buf.writeByte(priority);
        buf.writeBoolean(protect);
    }

    public static PanelView read(RegistryFriendlyByteBuf buf) {
        Component title = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
        Component config = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
        MachineState[] states = MachineState.values();
        MachineState state = states[Math.clamp(buf.readByte(), 0, states.length - 1)];
        boolean on = buf.readBoolean();
        float[] f = new float[12];
        for (int i = 0; i < f.length; i++) {
            f[i] = buf.readFloat();
        }
        List<List<Component>> lists = new ArrayList<>();
        for (int l = 0; l < 4; l++) {
            int n = Math.min(MAX_LINES, buf.readVarInt());
            List<Component> list = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                list.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
            }
            lists.add(list);
        }
        int controls = buf.readByte();
        int priority = buf.readByte();
        boolean protect = buf.readBoolean();
        return new PanelView(title, config, state, on, f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], lists.get(0), lists.get(1), lists.get(2), lists.get(3),
                controls, f[10], f[11], priority, protect);
    }
}
