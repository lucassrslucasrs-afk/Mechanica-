package com.mechanica.industrial.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.api.machine.MachineState;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.heavy.ArmProgram;
import com.mechanica.industrial.heavy.CraneProgram;
import com.mechanica.industrial.heavy.HeavySpecs;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.minecraft.BlockSnapshot;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.LevelStructureWorld;
import com.mechanica.structures.minecraft.MaterialBlockMass;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.Mobility;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Guindaste: leva blocos inteiros, com tudo que ha dentro. A carga pendurada mora aqui ate ser solta. */
public final class CraneBlockEntity extends ArmMachineBlockEntity implements CraneProgram.Yard {
    private static final int SURVEY_INTERVAL = 20;
    /** Quanto esperar (ticks) depois de uma recusa do servidor antes de tentar de novo. */
    private static final int RETRY = 100;
    private static final int RESCUE_HEIGHT = 32;
    private static final String PICKUP = "pickup";
    private static final String DROPOFF = "dropoff";
    private static final String CARGO = "cargo";
    private static final String CARGO_STATE = "state";
    private static final String CARGO_DATA = "data";
    private static final String CARGO_KG = "kg";
    private static final String MAST = "mast";

    private LevelStructureWorld world;
    private BlockSnapshot cargo;
    private double cargoKg;
    private int mast;
    private long refusedUntil;

    public CraneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRANE.get(), pos, state, HeavySpecs.CRANE, 0);
    }

    @Override
    protected ArmProgram createProgram() {
        return new CraneProgram(this);
    }

    private CraneProgram hoist() {
        return (CraneProgram) program();
    }

    /** Armacoes empilhadas em cima. */
    public int mast() {
        return mast;
    }

    /** Bloco pendurado, ou nulo. */
    public BlockState cargoState() {
        return cargo == null ? null : cargo.state();
    }

    private LevelStructureWorld world(ServerLevel server) {
        if (world == null) {
            world = new LevelStructureWorld(server, MaterialBlockMass.ofStructures(server.registryAccess()));
        }
        return world;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return false;
    }

    private static int countMast(ServerLevel server, BlockPos base) {
        int count = 0;
        while (count < CraneProgram.MAX_MAST && server.getBlockState(base.above(count + 1)).is(ModBlocks.VEHICLE_FRAME.get())) {
            count++;
        }
        return count;
    }

    @Override
    protected void survey(ServerLevel server) {
        if (server.getGameTime() % SURVEY_INTERVAL == 0 || mast == 0) {
            int now = countMast(server, worldPosition);
            if (now != mast) {
                mast = now;
                hoist().setMast(mast);
                show();
            }
        }
    }

    /** O mastro e o destino cheio explicam melhor a parada do que "sem material". */
    @Override
    protected void run(ServerLevel server) {
        super.run(server);
        if (state() == MachineState.IDLE && issue() != null && issue().kind() == MachineIssue.Kind.NO_INPUT) {
            if (mast < CraneProgram.MIN_MAST || hoist().pickup() != null && !hoist().ready()) {
                setState(MachineState.BLOCKED, MachineIssue.of(MachineIssue.Kind.BAD_STRUCTURE));
            } else if (hoist().destinationFull()) {
                setState(MachineState.BLOCKED, MachineIssue.of(MachineIssue.Kind.OUTPUT_FULL));
            }
        }
    }

    // ---------- pontos ----------

    private CraneProgram.Spot spot(BlockPos pos) {
        return new CraneProgram.Spot(pos.getX() - worldPosition.getX(), pos.getY() - worldPosition.getY(), pos.getZ() - worldPosition.getZ());
    }

    private BlockPos at(CraneProgram.Spot s) {
        return worldPosition.offset(s.x(), s.y(), s.z());
    }

    /** Marca de onde tirar e onde por; retorna o que dizer ao jogador. */
    Component setRoute(ServerLevel server, BlockPos pickup, BlockPos dropoff) {
        mast = countMast(server, worldPosition);
        hoist().setMast(mast);
        if (mast < CraneProgram.MIN_MAST) {
            return Component.translatable("crane.mechanica.short_mast", CraneProgram.MIN_MAST);
        }
        for (BlockPos p : List.of(pickup, dropoff)) {
            CraneProgram.Problem problem = CraneProgram.check(spot(p), mast);
            if (problem != CraneProgram.Problem.NONE) {
                return Component.translatable("crane.mechanica." + problem.name().toLowerCase(Locale.ROOT), CraneProgram.reach(mast));
            }
        }
        if (pickup.getX() == dropoff.getX() && pickup.getZ() == dropoff.getZ()) {
            return Component.translatable("crane.mechanica.same_place");
        }
        hoist().setRoute(spot(pickup), spot(dropoff));
        setChanged();
        show();
        return Component.translatable("crane.mechanica.route_set");
    }

    @Override
    protected Component details() {
        if (mast < CraneProgram.MIN_MAST) {
            return Component.translatable("crane.mechanica.short_mast", CraneProgram.MIN_MAST);
        }
        if (hoist().pickup() == null) {
            return Component.translatable("crane.mechanica.no_route");
        }
        Component reach = Component.translatable("crane.mechanica.reach", CraneProgram.reach(mast));
        return cargo == null ? reach : Component.translatable("crane.mechanica.carrying", cargo.state().getBlock().getName(), Math.round(cargoKg)).append(" | ").append(reach);
    }

    // ---------- carga ----------

    private boolean refused() {
        return level.getGameTime() < refusedUntil;
    }

    private boolean refuse() {
        refusedUntil = level.getGameTime() + RETRY;
        return false;
    }

    /** So blocos que andam sozinhos: meia porta, tocha e bedrock ficam. */
    @Override
    public double load(CraneProgram.Spot at) {
        BlockPos pos = at(at);
        if (!(level instanceof ServerLevel server) || refused() || !server.isLoaded(pos)) {
            return Double.NaN;
        }
        BlockTraits t = world(server).traits(LevelStructureView.toGridPos(pos));
        boolean movable = (t.mobility() == Mobility.MOVABLE || t.mobility() == Mobility.TERRAIN) && t.partner() == null && t.support() == null;
        return movable ? t.massKg() : Double.NaN;
    }

    @Override
    public boolean isFree(CraneProgram.Spot at) {
        BlockPos pos = at(at);
        if (!(level instanceof ServerLevel server) || refused() || !server.isLoaded(pos) || server.isOutsideBuildHeight(pos)) {
            return false;
        }
        return server.getBlockState(pos).canBeReplaced() && (cargo == null || server.isUnobstructed(cargo.state(), pos, CollisionContext.empty()));
    }

    @Override
    public double hanging() {
        return cargo == null ? 0.0 : cargoKg;
    }

    @Override
    public boolean grab(CraneProgram.Spot at) {
        double kg = load(at);
        if (!(level instanceof ServerLevel server) || Double.isNaN(kg)) {
            return false;
        }
        BlockPos pos = at(at);
        ServerPlayer operator = operator(server);
        if (!server.mayInteract(operator, pos)
                || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, pos, server.getBlockState(pos), operator)).isCanceled()) {
            return refuse();
        }
        GridPos p = LevelStructureView.toGridPos(pos);
        cargo = world(server).capture(p);
        cargoKg = kg;
        world(server).clear(p);
        world(server).settle(List.of(p));
        setChanged();
        show();
        return true;
    }

    @Override
    public boolean release(CraneProgram.Spot at) {
        if (!(level instanceof ServerLevel server) || cargo == null || at == null || !isFree(at)) {
            return false;
        }
        BlockPos pos = at(at);
        ServerPlayer operator = operator(server);
        if (!server.mayInteract(operator, pos)
                || EventHooks.onBlockPlace(operator, net.neoforged.neoforge.common.util.BlockSnapshot.create(server.dimension(), server, pos), Direction.UP)) {
            return refuse();
        }
        return put(server, pos);
    }

    private boolean put(ServerLevel server, BlockPos pos) {
        GridPos p = LevelStructureView.toGridPos(pos);
        if (!world(server).place(p, cargo)) {
            Mechanica.LOGGER.error("[mechanica] Guindaste em {}: a carga {} perdeu os dados ao voltar ao mundo", worldPosition, cargo.state());
        }
        cargo = null;
        cargoKg = 0.0;
        world(server).settle(List.of(p));
        setChanged();
        show();
        return true;
    }

    /** Guindaste quebrado com carga: ela volta ao mundo no ponto de carga, ou acima do que houver ali. */
    @Override
    public void dropContents() {
        if (cargo != null && level instanceof ServerLevel server) {
            rescue(server);
        }
        super.dropContents(); // por ultimo: a base esvazia tudo, inclusive o gancho
    }

    private void rescue(ServerLevel server) {
        BlockPos from = hoist().pickup() == null ? worldPosition.above() : at(hoist().pickup());
        for (int i = 0; i < RESCUE_HEIGHT; i++) {
            BlockPos pos = from.above(i);
            if (server.isInWorldBounds(pos) && server.getBlockState(pos).canBeReplaced()) {
                put(server, pos);
                return;
            }
        }
        Block.dropResources(cargo.state(), server, worldPosition);
        cargo = null;
    }

    @Override
    public void clearContent() {
        super.clearContent();
        cargo = null;
        cargoKg = 0.0;
    }

    // ---------- persistencia ----------

    private static void write(CompoundTag tag, String key, CraneProgram.Spot s) {
        if (s != null) {
            tag.putIntArray(key, new int[] {s.x(), s.y(), s.z()});
        }
    }

    private static CraneProgram.Spot read(CompoundTag tag, String key) {
        int[] v = tag.getIntArray(key);
        return v.length == 3 ? new CraneProgram.Spot(v[0], v[1], v[2]) : null;
    }

    @Override
    protected void writeShown(CompoundTag tag) {
        tag.putInt(MAST, mast);
        if (cargo != null) {
            tag.put(CARGO_STATE, NbtUtils.writeBlockState(cargo.state()));
        }
    }

    @Override
    protected void readShown(CompoundTag tag, HolderLookup.Provider registries) {
        mast = tag.getInt(MAST);
        cargo = tag.contains(CARGO_STATE) ? new BlockSnapshot(NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound(CARGO_STATE)), null) : null;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        write(tag, PICKUP, hoist().pickup());
        write(tag, DROPOFF, hoist().dropoff());
        if (cargo != null) {
            CompoundTag c = new CompoundTag();
            c.put(CARGO_STATE, NbtUtils.writeBlockState(cargo.state()));
            if (cargo.data() != null) {
                c.put(CARGO_DATA, cargo.data().copy());
            }
            c.putDouble(CARGO_KG, cargoKg);
            tag.put(CARGO, c);
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        super.readData(tag, registries);
        hoist().setRoute(read(tag, PICKUP), read(tag, DROPOFF));
        cargo = null;
        cargoKg = 0.0;
        if (tag.contains(CARGO, Tag.TAG_COMPOUND)) {
            CompoundTag c = tag.getCompound(CARGO);
            BlockState state = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), c.getCompound(CARGO_STATE));
            double kg = c.getDouble(CARGO_KG);
            if (state.isAir() || !(kg > 0.0) || !Double.isFinite(kg)) {
                throw new DataCorruptionException("Carga ilegivel no guindaste");
            }
            cargo = new BlockSnapshot(state, c.contains(CARGO_DATA, Tag.TAG_COMPOUND) ? c.getCompound(CARGO_DATA).copy() : null);
            cargoKg = kg;
        }
    }
}
