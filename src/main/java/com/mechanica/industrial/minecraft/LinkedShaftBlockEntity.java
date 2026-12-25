package com.mechanica.industrial.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bloco ligado a outro distante: polia com correia, ou carda com barra. As duas pontas guardam a ligacao; so uma guarda os itens, para nada se duplicar se a outra nao estiver
 * carregada.
 */
public abstract class LinkedShaftBlockEntity extends ShaftNodeBlockEntity implements Clearable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String KIND = "belt";
    private static final String ITEMS = "items";
    private static final String X = "x_offset";
    private static final String Y = "y_offset";
    private static final String Z = "z_offset";

    /** Nulo = sem correia. */
    private BeltKind kind;
    /** Desta polia para a outra. Relativo, para continuar valendo se o conjunto mudar de lugar. */
    private BlockPos offset = BlockPos.ZERO;
    /** Itens guardados aqui; zero na ponta que nao os guarda. */
    private int items;

    protected LinkedShaftBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Rotacao do outro dividida pela deste. */
    protected double ratioTo(LinkedShaftBlockEntity other) {
        return 1.0;
    }

    public BeltKind kind() {
        return kind;
    }

    /** Verdadeiro se e esta ponta que desenha a ligacao. */
    public boolean draws() {
        return items > 0;
    }

    /** O bloco ligado a este, ou nulo se nao ha ou nao esta carregada. */
    public LinkedShaftBlockEntity partner() {
        if (kind == null || level == null || !level.isLoaded(worldPosition.offset(offset))) {
            return null;
        }
        return level.getBlockEntity(worldPosition.offset(offset)) instanceof LinkedShaftBlockEntity other && other.kind == kind
                && other.getBlockPos().offset(other.offset).equals(worldPosition) ? other : null;
    }

    void attach(LinkedShaftBlockEntity other, BeltKind belt, int count) {
        set(belt, other.worldPosition.subtract(worldPosition), count);
        other.set(belt, worldPosition.subtract(other.worldPosition), 0);
        if (level instanceof ServerLevel server) {
            LevelShafts.get(server).connectBelt(worldPosition, other.worldPosition, ratioTo(other), belt.efficiency());
        }
    }

    /** Tira a correia das duas pontas e devolve os itens. */
    ItemStack detach() {
        if (kind == null) {
            return ItemStack.EMPTY;
        }
        LinkedShaftBlockEntity other = partner();
        int count = items + (other == null ? 0 : other.items);
        ItemStack out = count == 0 ? ItemStack.EMPTY : items(kind, count);
        if (other != null) {
            if (level instanceof ServerLevel server) {
                LevelShafts.get(server).disconnectBelt(worldPosition, other.worldPosition);
            }
            other.set(null, BlockPos.ZERO, 0);
        }
        set(null, BlockPos.ZERO, 0);
        return out;
    }

    static ItemStack items(BeltKind kind, int count) {
        return new ItemStack(switch (kind) {
            case BELT -> ModItems.DRIVE_BELT.get();
            case CHAIN -> Items.CHAIN;
            case BAR, REINFORCED_BAR, HEAVY_BAR -> ModItems.DRIVESHAFTS.get(kind).get();
        }, count);
    }

    /** Se o bloco guarda uma ligacao destas nos dados dele. */
    public static boolean links(BlockState state) {
        return state.getBlock() instanceof PulleyBlock || state.getBlock() instanceof DriveJointBlock;
    }

    private void set(BeltKind belt, BlockPos to, int count) {
        kind = belt;
        offset = to;
        items = count;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** A segunda polia a entrar na rede liga as duas. */
    @Override
    protected void joined(ServerLevel server) {
        LinkedShaftBlockEntity other = kind != null && LevelShafts.get(server).contains(worldPosition.offset(offset)) ? partner() : null;
        if (other != null) {
            LevelShafts.get(server).connectBelt(worldPosition, other.worldPosition, ratioTo(other), kind.efficiency());
        }
    }

    /** Ao montar uma estrutura, que leva a correia junto. */
    @Override
    public void clearContent() {
        kind = null;
        offset = BlockPos.ZERO;
        items = 0;
    }

    // ---------- cliente ----------

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return clientData(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------- fora do mundo ----------

    /** @param offset desta polia para a outra */
    record Belt(BeltKind kind, BlockPos offset) {}

    /** Ligacao nos dados guardados; nulo se nao ha. */
    static Belt beltOf(CompoundTag data) {
        for (BeltKind k : BeltKind.values()) {
            if (k.name().equals(data.getString(KIND))) {
                return new Belt(k, new BlockPos(data.getInt(X), data.getInt(Y), data.getInt(Z)));
            }
        }
        return null;
    }

    /** Os mesmos dados, com a outra polia do lado certo depois de o conjunto girar. */
    public static CompoundTag turned(CompoundTag data, Rotation rotation) {
        Belt belt = data == null ? null : beltOf(data);
        if (belt == null) {
            return data;
        }
        BlockPos to = belt.offset.rotate(rotation);
        CompoundTag out = data.copy();
        out.putInt(X, to.getX());
        out.putInt(Z, to.getZ());
        return out;
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString(KIND, kind == null ? "" : kind.name());
        tag.putInt(X, offset.getX());
        tag.putInt(Y, offset.getY());
        tag.putInt(Z, offset.getZ());
        tag.putInt(ITEMS, items);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        String name = tag.getString(KIND);
        BeltKind belt = null;
        for (BeltKind k : BeltKind.values()) {
            belt = k.name().equals(name) ? k : belt;
        }
        if (belt == null && !name.isEmpty()) {
            throw new DataCorruptionException("Correia desconhecida: " + name);
        }
        int reach = belt == null ? 0 : belt.reach();
        BlockPos to = new BlockPos(coordinate(tag, X, reach), coordinate(tag, Y, reach), coordinate(tag, Z, reach));
        int count = Validate.inRange(tag.getInt(ITEMS), 0, reach, ITEMS);
        kind = belt;
        offset = to;
        items = count;
        if (level instanceof ServerLevel server && LevelShafts.get(server).contains(worldPosition)) {
            joined(server); // colocada por uma estrutura: ja estava na rede, mas vazia
        }
    }

    private static int coordinate(CompoundTag tag, String key, int reach) throws DataCorruptionException {
        return Validate.inRange(tag.getInt(key), -reach, reach, key);
    }
}
