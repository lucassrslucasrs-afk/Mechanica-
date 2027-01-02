package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.CableFlow;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModParticles;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.Arrays;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Cabo. No cliente, guarda o que a animacao precisa: a corrente em cada braco e quando cada lado se ligou ou se soltou. */
public final class ElectricCableBlockEntity extends WirePartBlockEntity {
    private static final String OLD = "sem_plugues";
    private static final String FLOW = "flow";
    private static final long NEVER = Long.MIN_VALUE / 2;
    private static final int SPARKS = 4;
    /** Versao 2: os lados presos num aparelho passaram a ter plugue. */
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(2).add(1, tag -> {
        tag.putBoolean(OLD, true);
        return tag;
    }).build();

    private boolean old;
    private int flow = CableFlow.NONE;
    private final long[] plugged = new long[Direction.values().length];
    private final long[] unplugged = new long[Direction.values().length];

    public ElectricCableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_CABLE.get(), pos, state);
        Arrays.fill(plugged, NEVER);
        Arrays.fill(unplugged, NEVER);
    }

    @Override
    protected WirePart part() {
        EnumSet<Face> ends = EnumSet.noneOf(Face.class);
        for (Direction side : Direction.values()) {
            if (ElectricCableBlock.linked(getBlockState(), side)) {
                ends.add(LevelStructureView.toFace(side));
            }
        }
        return WirePart.cable(ends, getBlockState().getBlock() instanceof ElectricCableBlock c ? c.grade() : com.mechanica.electrical.grid.CableGrade.COPPER);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (old && level instanceof ServerLevel server) {
            old = false;
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }

    // ---------- o que se ve ----------

    /** Ver {@link CableFlow}. */
    public int flow() {
        return flow;
    }

    /** Tempo do mundo em que este lado se ligou pela ultima vez. */
    public long pluggedAt(Direction side) {
        return plugged[side.ordinal()];
    }

    public long unpluggedAt(Direction side) {
        return unplugged[side.ordinal()];
    }

    void showFlow(ServerLevel server, int now) {
        flow = now;
        server.getChunkSource().blockChanged(worldPosition);
    }

    @Override
    public boolean triggerEvent(int id, int sides) {
        if (id != ElectricCableBlock.PLUGGED && id != ElectricCableBlock.UNPLUGGED) {
            return super.triggerEvent(id, sides);
        }
        if (level != null && level.isClientSide) {
            for (Direction d : Direction.values()) {
                if ((sides & 1 << d.ordinal()) != 0) {
                    (id == ElectricCableBlock.PLUGGED ? plugged : unplugged)[d.ordinal()] = level.getGameTime();
                    if (getBlockState().getValue(ElectricCableBlock.SIDES.get(d)) == ElectricCableBlock.Link.PLUG) {
                        sparks(d);
                    }
                }
            }
        }
        return true;
    }

    private void sparks(Direction side) {
        for (int i = 0; i < SPARKS; i++) {
            level.addParticle(ModParticles.SPARK.get(), worldPosition.getX() + 0.5 + 0.45 * side.getStepX(), worldPosition.getY() + 0.5 + 0.45 * side.getStepY(),
                    worldPosition.getZ() + 0.5 + 0.45 * side.getStepZ(), 0.12 * (level.random.nextDouble() - 0.5), 0.1 * level.random.nextDouble(), 0.12 * (level.random.nextDouble() - 0.5));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(FLOW, flow);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        flow = tag.getInt(FLOW);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        old = tag.getBoolean(OLD);
    }
}
