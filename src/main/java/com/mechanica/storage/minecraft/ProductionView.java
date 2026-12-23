package com.mechanica.storage.minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/** O que a mesa de producao mostra num instante. @param radius alcance (blocos) */
public record ProductionView(int radius, int machines, List<Resource> resources, List<Group> groups, List<Notice> notices) {
    /** Linhas por lista, no maximo. */
    static final int MAX_ROWS = 64;
    /** Sem armazem para contar. */
    public static final long NO_STOCK = -1L;

    /** @param minutesLeft infinito se o estoque nao esta caindo; {@code NaN} sem armazem */
    public record Resource(Component name, long stock, float consumedPerMinute, float producedPerMinute, long consumed, long produced, float minutesLeft) {}

    /** @param capacityPerMinute {@code NaN} se ainda nao se sabe */
    public record Group(Component name, int machines, int working, float busy, float jobsPerMinute, float capacityPerMinute) {}

    public record Notice(Component text, boolean severe) {}

    public ProductionView {
        resources = limited(resources);
        groups = limited(groups);
        notices = limited(notices);
    }

    private static <T> List<T> limited(List<T> list) {
        return List.copyOf(list.subList(0, Math.min(list.size(), MAX_ROWS)));
    }

    void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(radius);
        buf.writeVarInt(machines);
        writeList(buf, resources, (b, r) -> {
            ComponentSerialization.STREAM_CODEC.encode(b, r.name);
            b.writeVarLong(r.stock);
            b.writeFloat(r.consumedPerMinute);
            b.writeFloat(r.producedPerMinute);
            b.writeVarLong(r.consumed);
            b.writeVarLong(r.produced);
            b.writeFloat(r.minutesLeft);
        });
        writeList(buf, groups, (b, g) -> {
            ComponentSerialization.STREAM_CODEC.encode(b, g.name);
            b.writeVarInt(g.machines);
            b.writeVarInt(g.working);
            b.writeFloat(g.busy);
            b.writeFloat(g.jobsPerMinute);
            b.writeFloat(g.capacityPerMinute);
        });
        writeList(buf, notices, (b, n) -> {
            ComponentSerialization.STREAM_CODEC.encode(b, n.text);
            b.writeBoolean(n.severe);
        });
    }

    static ProductionView read(RegistryFriendlyByteBuf buf) {
        return new ProductionView(buf.readVarInt(), buf.readVarInt(),
                readList(buf, b -> new Resource(ComponentSerialization.STREAM_CODEC.decode(b), b.readVarLong(), b.readFloat(), b.readFloat(),
                        b.readVarLong(), b.readVarLong(), b.readFloat())),
                readList(buf, b -> new Group(ComponentSerialization.STREAM_CODEC.decode(b), b.readVarInt(), b.readVarInt(), b.readFloat(),
                        b.readFloat(), b.readFloat())),
                readList(buf, b -> new Notice(ComponentSerialization.STREAM_CODEC.decode(b), b.readBoolean())));
    }

    private static <T> void writeList(RegistryFriendlyByteBuf buf, List<T> list, BiConsumer<RegistryFriendlyByteBuf, T> writer) {
        buf.writeVarInt(list.size());
        list.forEach(t -> writer.accept(buf, t));
    }

    private static <T> List<T> readList(RegistryFriendlyByteBuf buf, Function<RegistryFriendlyByteBuf, T> reader) {
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_ROWS) {
            throw new IllegalArgumentException("Pacote de producao invalido: " + n);
        }
        List<T> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(reader.apply(buf));
        }
        return out;
    }
}
