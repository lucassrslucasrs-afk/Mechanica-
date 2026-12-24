package com.mechanica.world.delivery;

import com.mechanica.Mechanica;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Pedidos de todos os jogadores (data/mechanica_deliveries.dat, no mundo principal). */
public final class DeliveryData extends SavedData {
    private static final String NAME = "mechanica_deliveries";
    private static final String PLAYERS = "players";
    private static final String PLAYER = "player";
    private static final String COMPLETED = "completed";
    private static final String ACTIVE = "active";
    private static final String CONTRACT = "contract";
    private static final String DELIVERED = "delivered";
    private static final String CLOSED = "closed";

    private final Map<UUID, Ledger> ledgers = new HashMap<>();

    static DeliveryData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DeliveryData::new, DeliveryData::load), NAME);
    }

    /** Quem chama e muda precisa avisar com {@link #setDirty()}. */
    Ledger of(UUID player) {
        return ledgers.computeIfAbsent(player, p -> new Ledger());
    }

    private static DeliveryData load(CompoundTag tag, HolderLookup.Provider registries) {
        DeliveryData data = new DeliveryData();
        for (Tag t : tag.getList(PLAYERS, Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            List<Ledger.Entry> entries = new ArrayList<>();
            for (Tag a : p.getList(ACTIVE, Tag.TAG_COMPOUND)) {
                CompoundTag e = (CompoundTag) a;
                Waybill.CONTRACT_CODEC.parse(NbtOps.INSTANCE, e.get(CONTRACT)).resultOrPartial(m -> Mechanica.LOGGER.error("[mechanica] Pedido ilegivel ignorado: {}", m))
                        .ifPresent(c -> entries.add(new Ledger.Entry(c, e.getInt(DELIVERED))));
            }
            List<UUID> closed = new ArrayList<>();
            for (Tag c : p.getList(CLOSED, Tag.TAG_INT_ARRAY)) {
                closed.add(net.minecraft.nbt.NbtUtils.loadUUID(c));
            }
            data.ledgers.put(p.getUUID(PLAYER), new Ledger(entries, closed, Math.max(0, p.getInt(COMPLETED))));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag players = new ListTag();
        ledgers.forEach((id, ledger) -> {
            CompoundTag p = new CompoundTag();
            p.putUUID(PLAYER, id);
            p.putInt(COMPLETED, ledger.completed());
            ListTag active = new ListTag();
            for (Ledger.Entry e : ledger.active()) {
                CompoundTag a = new CompoundTag();
                a.put(CONTRACT, Waybill.CONTRACT_CODEC.encodeStart(NbtOps.INSTANCE, e.contract()).getOrThrow());
                a.putInt(DELIVERED, e.delivered());
                active.add(a);
            }
            p.put(ACTIVE, active);
            ListTag closed = new ListTag();
            ledger.closed().forEach(c -> closed.add(net.minecraft.nbt.NbtUtils.createUUID(c)));
            p.put(CLOSED, closed);
            players.add(p);
        });
        tag.put(PLAYERS, players);
        return tag;
    }
}
