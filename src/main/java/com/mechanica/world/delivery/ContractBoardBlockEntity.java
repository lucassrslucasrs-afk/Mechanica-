package com.mechanica.world.delivery;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Lugares que o quadro conhece. Procurar e caro: ele procura um pouco por dia e guarda. */
public final class ContractBoardBlockEntity extends PersistentBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String VILLAGES = "villages";
    private static final String LODE = "lode";
    private static final String LODE_KIND = "lode_kind";
    private static final String DAY = "day";
    private static final long NEVER = -1L;
    private static final long TICKS_PER_DAY = 24_000L;
    /** Vilas guardadas; as mais antigas dao lugar as novas. */
    private static final int KNOWN = 4;
    /** Pedidos de vila por dia. */
    private static final int VILLAGE_OFFERS = 2;
    /** Lados em que procura por dia, quando a vila achada fica perto demais ou ja e conhecida. */
    private static final int TRIES = 5;
    /** Procura em volta de um ponto a esta distancia (blocos), e quanto a mais por nivel do jogador. */
    private static final int NEAR = 500;
    private static final int FARTHER = 150;
    private static final int FARTHEST = 2500;
    /** Raio da busca, em celulas da grade de estruturas do jogo. */
    private static final int SEARCH = 12;

    private final List<BlockPos> villages = new ArrayList<>();
    private BlockPos lode;
    private LodeKind lodeKind = LodeKind.IRON;
    private long day = NEVER;

    public ContractBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONTRACT_BOARD.get(), pos, state);
    }

    /** Onde o quadro manda buscar minerio, ou nulo. */
    BlockPos lode() {
        return lode;
    }

    /** Pedidos de hoje para este jogador, menos os que ele ja aceitou ou encerrou. */
    List<Contract> offers(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Ledger ledger = Deliveries.ledger(player);
        look(level, ledger.level());
        String here = level.dimension().location().toString();
        String origin = "quadro:" + here + ":" + worldPosition.asLong();
        List<Contract> out = new ArrayList<>();
        for (int i = 0; i < Math.min(VILLAGE_OFFERS, villages.size()); i++) {
            BlockPos v = villages.get(villages.size() - 1 - i);
            out.add(ContractMaker.village(origin + ":" + i, day, ledger.level(), null, here, v.getX(), v.getZ()));
        }
        if (lode != null) {
            out.add(ContractMaker.lode(origin + ":jazida", day, ledger.level(), lodeKind, here, worldPosition.getX(), worldPosition.getZ()));
        }
        out.removeIf(c -> ledger.knows(c.id()));
        return out;
    }

    /** Vilas e jazida que o quadro conhece hoje. */
    Component report(ServerLevel level) {
        look(level, 0);
        MutableComponent text = Component.translatable("command.mechanica.board", villages.size());
        villages.forEach(v -> text.append(" ").append(ContractText.place(v.getX(), v.getZ(), worldPosition.getX(), worldPosition.getZ())).append(";"));
        return lode == null ? text : text.append(" ").append(Component.translatable("delivery.mechanica.lode_at", ContractText.place(lode.getX(), lode.getZ(), worldPosition.getX(), worldPosition.getZ())));
    }

    /** Uma vez por dia: outra vila e outra jazida. */
    private void look(ServerLevel level, int playerLevel) {
        long today = level.getGameTime() / TICKS_PER_DAY;
        if (hasUnreadableData() || day == today) {
            return;
        }
        day = today;
        int ahead = Math.min(FARTHEST, NEAR + FARTHER * playerLevel);
        int wanted = villages.isEmpty() ? VILLAGE_OFFERS : 1;
        for (int i = 0; i < TRIES && wanted > 0; i++) {
            double angle = 2.0 * Math.PI * level.random.nextDouble();
            BlockPos from = worldPosition.offset((int) (ahead * Math.cos(angle)), 0, (int) (ahead * Math.sin(angle)));
            BlockPos found = level.findNearestMapStructure(StructureTags.VILLAGE, from, SEARCH, false);
            if (found == null) {
                break; // nenhuma num raio enorme: outro lado nao ajuda, e cada busca dessas custa caro
            }
            if (found.distSqr(worldPosition.atY(found.getY())) >= (double) Contract.MIN_HAUL * Contract.MIN_HAUL && !villages.contains(found)) {
                villages.add(found);
                wanted--;
            }
        }
        while (villages.size() > KNOWN) {
            villages.remove(0);
        }
        lodeKind = LodeKind.values()[(int) Math.floorMod(today + worldPosition.hashCode(), (long) LodeKind.values().length)];
        lode = nearest(level, lodeKind).orElse(null);
        setChanged();
    }

    private Optional<BlockPos> nearest(ServerLevel level, LodeKind kind) {
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, Ids.id(kind.id()));
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key)
                .map(h -> level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(h), worldPosition, SEARCH, false)).map(com.mojang.datafixers.util.Pair::getFirst);
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray(VILLAGES, villages.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLong(DAY, day);
        tag.putInt(LODE_KIND, lodeKind.ordinal());
        if (lode != null) {
            tag.putLong(LODE, lode.asLong());
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        int kind = tag.getInt(LODE_KIND);
        if (kind < 0 || kind >= LodeKind.values().length) {
            throw new DataCorruptionException("Jazida desconhecida: " + kind);
        }
        villages.clear();
        for (long v : tag.getLongArray(VILLAGES)) {
            villages.add(BlockPos.of(v));
        }
        day = tag.getLong(DAY);
        lodeKind = LodeKind.values()[kind];
        lode = tag.contains(LODE) ? BlockPos.of(tag.getLong(LODE)) : null;
    }
}
