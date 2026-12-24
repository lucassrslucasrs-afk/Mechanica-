package com.mechanica.world.delivery;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;

/**
 * O que a tela do quadro mostra a um jogador.
 *
 * @param toNext pedidos ate o proximo nivel
 * @param lode jazida mais perto do minerio pedido
 */
public record BoardView(int level, int toNext, List<Contract> offers, List<Ledger.Entry> active, Optional<BlockPos> lode) {
    void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(level);
        buf.writeVarInt(toNext);
        buf.writeVarInt(offers.size());
        offers.forEach(c -> Waybill.CONTRACT_STREAM.encode(buf, c));
        buf.writeVarInt(active.size());
        active.forEach(e -> {
            Waybill.CONTRACT_STREAM.encode(buf, e.contract());
            buf.writeVarInt(e.delivered());
        });
        buf.writeOptional(lode, (b, p) -> b.writeBlockPos(p));
    }

    static BoardView read(RegistryFriendlyByteBuf buf) {
        int level = buf.readVarInt();
        int toNext = buf.readVarInt();
        List<Contract> offers = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) {
            offers.add(Waybill.CONTRACT_STREAM.decode(buf));
        }
        List<Ledger.Entry> active = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) {
            active.add(new Ledger.Entry(Waybill.CONTRACT_STREAM.decode(buf), buf.readVarInt()));
        }
        return new BoardView(level, toNext, offers, active, buf.readOptional(b -> b.readBlockPos()));
    }
}
