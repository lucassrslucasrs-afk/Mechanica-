package com.mechanica.industrial.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.heavy.ArmProgram;
import com.mechanica.industrial.heavy.ExcavatorProgram;
import com.mechanica.industrial.heavy.ExcavatorSize;
import com.mechanica.industrial.heavy.HeavySpecs;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.items.IItemHandler;

/** Escavadeira. Tira o que uma picareta de ferro tiraria; pula o resto, e tudo que guarda alguma coisa. */
public final class ExcavatorBlockEntity extends ArmMachineBlockEntity implements ExcavatorProgram.Ground {
    private static final int OUTPUTS = 9;
    private static final int FRAMES = ExcavatorSize.values().length - 1;
    private static final double MAX_HARDNESS = 10.0;
    /** Depois de terminar, olha de novo a cada tanto (ticks): areia cai, e o jogador muda a cava. */
    private static final int LOOK_INTERVAL = 100;
    private static final ItemStack TOOL = new ItemStack(Items.IRON_PICKAXE);
    private static final String BUCKET = "bucket";
    private static final String BUCKET_BLOCKS = "bucket_blocks";
    private static final String FRAME_COUNT = "frames";

    private final IItemHandler automation = new InputOutputHandler(items, 0, OUTPUTS);
    private final List<ItemStack> bucket = new ArrayList<>();
    private int bucketBlocks;
    /** Protegidos por outra regra do servidor; esquecidos a cada nova olhada. */
    private final Set<BlockPos> denied = new HashSet<>();
    private int shownFrames;

    public ExcavatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXCAVATOR.get(), pos, state, HeavySpecs.EXCAVATOR, OUTPUTS + FRAMES);
    }

    @Override
    protected ArmProgram createProgram() {
        return new ExcavatorProgram(this, ExcavatorSize.SMALL);
    }

    private ExcavatorProgram digging() {
        return (ExcavatorProgram) program();
    }

    private int frames() {
        int count = 0;
        for (int i = OUTPUTS; i < OUTPUTS + FRAMES; i++) {
            count += items.getStackInSlot(i).getCount();
        }
        return count;
    }

    public ExcavatorSize size() {
        return ExcavatorSize.of(level != null && level.isClientSide ? shownFrames : frames());
    }

    // ---------- compartimentos ----------

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return slot >= OUTPUTS && stack.is(ModBlocks.VEHICLE_FRAME.get().asItem());
    }

    @Override
    protected boolean holdsOne(int slot) {
        return slot >= OUTPUTS;
    }

    @Override
    protected void contentsChanged() {
        if (program() != null && shownFrames != frames()) {
            shownFrames = frames();
            digging().resize(size());
            show();
        }
    }

    IItemHandler automation() {
        return automation;
    }

    /** Pega o que foi cavado. */
    @Override
    public Component useEmptyHand(Player player) {
        give(0, OUTPUTS, player);
        return report();
    }

    @Override
    public void dropContents() {
        // antes do resto: a base esvazia tudo, inclusive a cacamba
        bucket.forEach(s -> Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s));
        super.dropContents();
    }

    @Override
    public void clearContent() {
        super.clearContent();
        emptyBucket();
    }

    private void emptyBucket() {
        bucket.clear();
        bucketBlocks = 0;
    }

    // ---------- cava ----------

    @Override
    protected void survey(ServerLevel server) {
        if (digging().finished() && server.getGameTime() % LOOK_INTERVAL == 0) {
            denied.clear();
            digging().look();
        }
    }

    private BlockPos cell(int side, int front, int down) {
        Direction ahead = getBlockState().getValue(MachineBlock.FACING);
        return worldPosition.relative(ahead, front).relative(ahead.getCounterClockWise(), side).below(down);
    }

    @Override
    public double hardness(int side, int front, int down) {
        BlockPos pos = cell(side, front, down);
        if (!level.isLoaded(pos) || denied.contains(pos)) {
            return Double.NaN;
        }
        BlockState state = level.getBlockState(pos);
        double hardness = state.getDestroySpeed(level, pos);
        boolean diggable = !state.isAir() && !state.liquid() && !state.hasBlockEntity() && hardness >= 0.0 && hardness <= MAX_HARDNESS
                && (!state.requiresCorrectToolForDrops() || TOOL.isCorrectToolForDrops(state) || !state.is(BlockTags.MINEABLE_WITH_PICKAXE));
        return diggable ? hardness : Double.NaN;
    }

    @Override
    public boolean dig(int side, int front, int down) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        BlockPos pos = cell(side, front, down);
        BlockState state = server.getBlockState(pos);
        ServerPlayer digger = operator(server);
        if (!server.mayInteract(digger, pos) || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, pos, state, digger)).isCanceled()) {
            denied.add(pos);
            return false;
        }
        bucket.addAll(Block.getDrops(state, server, pos, null, digger, TOOL));
        bucketBlocks++;
        server.destroyBlock(pos, false, digger);
        setChanged();
        return true;
    }

    @Override
    public int bucketBlocks() {
        return bucketBlocks;
    }

    private ItemStack[] withBucket() {
        ItemStack[] out = OutputSlots.copy(items, 0, OUTPUTS);
        for (ItemStack s : bucket) {
            if (!OutputSlots.store(out, s.copy())) {
                return null;
            }
        }
        return out;
    }

    @Override
    public boolean canDump() {
        return withBucket() != null;
    }

    @Override
    public void dump() {
        ItemStack[] out = withBucket();
        if (out == null) {
            return;
        }
        bucket.forEach(s -> ProductionBus.produced(level, worldPosition, s));
        emptyBucket();
        for (int i = 0; i < out.length; i++) {
            items.setStackInSlot(i, out[i]);
        }
    }

    @Override
    protected Component details() {
        ExcavatorSize s = size();
        return Component.translatable("machine.mechanica.excavator", s.side(), s.side(), s.depth(), Math.round(100.0 * digging().explored()));
    }

    // ---------- persistencia ----------

    @Override
    protected void writeShown(CompoundTag tag) {
        tag.putInt(FRAME_COUNT, frames());
    }

    @Override
    protected void readShown(CompoundTag tag, HolderLookup.Provider registries) {
        shownFrames = tag.getInt(FRAME_COUNT);
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        ListTag list = new ListTag();
        bucket.forEach(s -> list.add(s.save(registries)));
        tag.put(BUCKET, list);
        tag.putInt(BUCKET_BLOCKS, bucketBlocks);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        super.readData(tag, registries);
        emptyBucket();
        ListTag list = tag.getList(BUCKET, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            bucket.add(ItemStack.parse(registries, list.getCompound(i)).orElseThrow(() -> new DataCorruptionException("Item ilegivel na cacamba")));
        }
        bucketBlocks = Math.clamp(tag.getInt(BUCKET_BLOCKS), 0, ExcavatorProgram.BUCKET);
        shownFrames = frames();
        digging().resize(ExcavatorSize.of(shownFrames));
    }
}
