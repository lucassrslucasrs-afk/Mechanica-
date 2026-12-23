package com.mechanica.storage.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.InventoryData;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.transport.Belt;
import com.mechanica.storage.transport.BeltSync;
import com.mechanica.storage.transport.Side;
import com.mechanica.storage.transport.TransportKind;
import com.mechanica.storage.transport.TransportPhysics;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.util.Stagger;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Transportador com ate quatro pacotes. Clicar com um item o poe na esteira (no classificador, muda o filtro); mao vazia
 * recolhe o que esta em cima; agachado gira.
 */
public final class TransportBlockEntity extends ShaftNodeBlockEntity implements Operable, Clearable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;
    /** Ticks entre ajustes de peso e buscas por itens no chao. */
    private static final int LOAD_TICKS = 10;
    private static final int PICKUP_TICKS = 8;
    private static final int VEHICLE_TICKS = 4;
    /** Ticks em que as rotas de um desvio valem. */
    private static final int ROUTE_TICKS = 100;
    private static final int FILTER_SLOTS = 9;
    private static final String PARCELS = "parcels";
    private static final String POSITION = "position";
    private static final String DESTINATION = "destination";
    private static final String FILTER = "filter";
    private static final String TURN = "turn";
    private static final String SPEED = "speed";

    private final Belt<Cargo> belt = new Belt<>();
    /** Amostras de um item; nao sao itens de verdade. */
    private final ItemStackHandler filter = new ItemStackHandler(FILTER_SLOTS);
    private int turn;
    /** Saida para cada posto; nulo ate passar um pacote com destino. */
    private Map<GridPos, Side> routes;
    private long routedAt;
    private int loadedItems;
    private final BeltSync sync = new BeltSync();
    private long clientTick;

    public TransportBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRANSPORT.get(), pos, state);
    }

    public TransportKind kind() {
        return getBlockState().getBlock() instanceof TransportBlock b ? b.kind() : TransportKind.CONVEYOR;
    }

    public Direction facing() {
        return getBlockState().getValue(TransportBlock.FACING);
    }

    /** Para desenhar. */
    public List<Belt.Parcel<Cargo>> parcels() {
        return belt.parcels();
    }

    // ---------- eixo ----------

    @Override
    protected NodeSpec nodeSpec() {
        return TransportPhysics.node(TransportPhysics.load(kind(), loadedItems));
    }

    /** Esteiras vizinhas passam a rotacao umas as outras; um eixo encostado de lado move a linha toda. */
    @Override
    protected Set<Face> shaftEnds() {
        if (!kind().powered()) {
            return Set.of();
        }
        EnumSet<Face> ends = EnumSet.of(Face.NORTH, Face.SOUTH, Face.EAST, Face.WEST);
        if (kind() == TransportKind.ELEVATOR) {
            ends.add(Face.UP);
            ends.add(Face.DOWN);
        }
        return ends;
    }

    /** Velocidade da esteira (m/s). */
    @Override
    public double workRate() {
        return kind().powered() ? TransportPhysics.speed(kind(), shaftRate()) : 0.0;
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.ITEM_COUNT, (double) itemCount());
        return out;
    }

    private int itemCount() {
        return belt.parcels().stream().mapToInt(p -> p.item().stack().getCount()).sum();
    }

    // ---------- entrada ----------

    /**
     * @param destination posto que pediu os itens, ou nulo
     * @return o que nao coube
     */
    ItemStack receive(ItemStack stack, GridPos destination, Side from, double overflow, boolean simulate) {
        double entry = kind().entry(from);
        if (entry == TransportKind.REFUSED || hasUnreadableData() || !belt.hasRoom(entry)) {
            return stack;
        }
        int count = Math.min(Math.min(stack.getCount(), TransportPhysics.PARCEL_ITEMS), stack.getMaxStackSize());
        if (!simulate) {
            belt.enter(new Cargo(stack.copyWithCount(count), destination), entry, overflow, level.getGameTime());
            contentsChanged();
        }
        return count == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - count);
    }

    /** Pacote mais adiantado, ou vazio. */
    ItemStack firstParcel() {
        return belt.isEmpty() ? ItemStack.EMPTY : belt.parcels().get(0).item().stack();
    }

    /** Tira itens do pacote mais adiantado, para um funil embaixo. */
    ItemStack withdraw(int amount, boolean simulate) {
        ItemStack held = firstParcel();
        if (held.isEmpty() || hasUnreadableData()) {
            return ItemStack.EMPTY;
        }
        int taken = Math.min(amount, held.getCount());
        ItemStack out = held.copyWithCount(taken);
        if (!simulate) {
            Belt.Parcel<Cargo> first = belt.parcels().get(0);
            belt.withdraw(first, taken == held.getCount() ? null : first.item().withStack(held.copyWithCount(held.getCount() - taken)));
            contentsChanged();
        }
        return out;
    }

    /** De 0 a 1. */
    double fillFraction() {
        return (double) itemCount() / (Belt.CAPACITY * TransportPhysics.PARCEL_ITEMS);
    }

    private void contentsChanged() {
        sync.contentsChanged();
        setChanged();
    }

    // ---------- tick ----------

    static void clientTick(Level level, BlockPos pos, BlockState state, TransportBlockEntity be) {
        be.belt.advance(be.sync.shownSpeed() * TICK_SECONDS, ++be.clientTick, (cargo, over) -> cargo); // quem tira e o servidor
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, TransportBlockEntity be) {
        if (be.hasUnreadableData()) {
            return;
        }
        long time = level.getGameTime();
        double speed = TransportPhysics.speed(be.kind(), be.shaftState().omega());
        if (!be.belt.isEmpty() && be.belt.advance(speed * TICK_SECONDS, time, be::deliver)) {
            be.contentsChanged();
        }
        if (be.kind() == TransportKind.CONVEYOR && Stagger.due(time, PICKUP_TICKS, pos.asLong())) {
            be.pickUp();
        }
        if (Stagger.due(time, LOAD_TICKS, pos.asLong())) {
            be.updateLoad();
        }
        if (be.sync.due(time + Stagger.phase(pos.asLong(), BeltSync.INTERVAL_TICKS), speed, be.belt.isEmpty())) {
            level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Contrato de {@link Belt.Exit}: nulo se coube tudo, o mesmo objeto se nada saiu. */
    private Cargo deliver(Cargo cargo, double overflow) {
        ItemStack stack = cargo.stack();
        for (Side side : exits(cargo)) {
            ItemStack rest = ItemHandoff.give(level, worldPosition, ItemHandoff.direction(facing(), side), cargo, overflow,
                    Stagger.due(level.getGameTime(), VEHICLE_TICKS, worldPosition.asLong()), false);
            if (rest.getCount() < stack.getCount()) {
                turn = TransportKind.turnAfter(side);
                return rest.isEmpty() ? null : cargo.withStack(rest);
            }
        }
        return cargo;
    }

    /** Num desvio, quem tem destino segue a rota; sem rota (o posto saiu), vale a regra do bloco. */
    private List<Side> exits(Cargo cargo) {
        if (cargo.destination() != null && kind().branches()) {
            Side route = route(cargo.destination());
            if (route != null) {
                return List.of(route);
            }
        }
        return kind().exits(continues(), matches(cargo.stack()), turn);
    }

    boolean continues() {
        return kind() == TransportKind.ELEVATOR
                && level.getBlockEntity(worldPosition.above()) instanceof TransportBlockEntity up && up.kind() == TransportKind.ELEVATOR;
    }

    private Side route(GridPos destination) {
        long time = level.getGameTime();
        if (routes == null || time - routedAt >= ROUTE_TICKS || time < routedAt) {
            routedAt = time;
            routes = TransportGraph.bestExits(level, this);
        }
        return routes.get(destination);
    }

    private void pickUp() {
        if (!belt.hasRoom(kind().entry(Side.ABOVE)) || shaftState().omega() == 0.0) {
            return;
        }
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition))) {
            ItemStack rest = receive(entity.getItem(), null, Side.ABOVE, 0.0, false);
            if (rest.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(rest);
            }
            return; // um por vez: o espaco ja foi ocupado
        }
    }

    private void updateLoad() {
        int items = itemCount();
        if (items != loadedItems) {
            loadedItems = items;
            setShaftLoad(TransportPhysics.load(kind(), items));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return clientData(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------- filtro ----------

    private boolean matches(ItemStack stack) {
        for (int i = 0; i < FILTER_SLOTS; i++) {
            if (stack.is(filter.getStackInSlot(i).getItem())) {
                return true;
            }
        }
        return false;
    }

    /** Poe ou tira do filtro; falso se esta cheio. */
    private boolean toggleFilter(ItemStack stack) {
        int free = -1;
        for (int i = FILTER_SLOTS - 1; i >= 0; i--) {
            ItemStack held = filter.getStackInSlot(i);
            if (held.isEmpty()) {
                free = i;
            } else if (stack.is(held.getItem())) {
                filter.setStackInSlot(i, ItemStack.EMPTY);
                setChanged();
                return true;
            }
        }
        if (free < 0) {
            return false;
        }
        filter.setStackInSlot(free, stack.copyWithCount(1));
        setChanged();
        return true;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (kind() == TransportKind.SORTER) {
            return !stack.isEmpty() && toggleFilter(stack);
        }
        ItemStack rest = stack.isEmpty() ? stack : receive(stack, null, kind() == TransportKind.ELEVATOR ? Side.BACK : Side.ABOVE, 0.0, false);
        int moved = stack.getCount() - rest.getCount();
        stack.consume(moved, player);
        return moved > 0;
    }

    @Override
    public Component useEmptyHand(Player player) {
        if (!belt.isEmpty()) {
            belt.parcels().forEach(p -> player.getInventory().placeItemBackInInventory(p.item().stack().copy()));
            belt.clear();
            contentsChanged();
        }
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        level.setBlock(worldPosition, getBlockState().setValue(TransportBlock.FACING, facing().getClockWise()), Block.UPDATE_ALL);
        return report();
    }

    @Override
    public Component report() {
        MutableComponent text = kind().powered()
                ? Component.translatable("transport.mechanica.report",
                        String.format(Locale.ROOT, "%.0f", Rotation.radPerSecondToRpm(Math.abs(shaftState().omega()))), itemCount())
                : Component.translatable("transport.mechanica.report.chute", itemCount());
        if (kind() == TransportKind.SORTER) {
            text.append(" | ").append(Component.translatable("transport.mechanica.filter"));
            boolean any = false;
            for (int i = 0; i < FILTER_SLOTS; i++) {
                ItemStack held = filter.getStackInSlot(i);
                if (!held.isEmpty()) {
                    text.append(any ? ", " : " ").append(held.getHoverName());
                    any = true;
                }
            }
            if (!any) {
                text.append(" ").append(Component.translatable("transport.mechanica.filter.empty"));
            }
        }
        return text;
    }

    @Override
    public void dropContents() {
        belt.parcels().forEach(p -> Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), p.item().stack()));
        clearContent();
    }

    /** Tambem usado ao montar uma estrutura, que leva o conteudo junto. */
    @Override
    public void clearContent() {
        belt.clear();
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStackHandler items = new ItemStackHandler(Belt.CAPACITY);
        List<Belt.Parcel<Cargo>> parcels = belt.parcels();
        for (int i = 0; i < parcels.size(); i++) {
            Cargo cargo = parcels.get(i).item();
            items.setStackInSlot(i, cargo.stack());
            if (cargo.destination() != null) {
                tag.putLong(DESTINATION + i, ItemHandoff.toBlockPos(cargo.destination()).asLong());
            }
            tag.putDouble(POSITION + i, parcels.get(i).position());
        }
        InventoryData.save(items, tag, PARCELS, registries);
        InventoryData.save(filter, tag, FILTER, registries);
        tag.putInt(TURN, turn);
        tag.putDouble(SPEED, sync.shownSpeed());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        ItemStackHandler items = new ItemStackHandler(Belt.CAPACITY);
        InventoryData.load(items, tag, PARCELS, registries);
        InventoryData.load(filter, tag, FILTER, registries);
        turn = tag.getInt(TURN);
        sync.restore(Validate.nonNegative(tag.getDouble(SPEED), SPEED));
        belt.clear();
        for (int i = 0; i < Math.min(items.getSlots(), Belt.CAPACITY); i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                GridPos destination = tag.contains(DESTINATION + i) ? LevelStructureView.toGridPos(BlockPos.of(tag.getLong(DESTINATION + i))) : null;
                belt.restore(new Cargo(items.getStackInSlot(i), destination), Validate.inRange(tag.getDouble(POSITION + i), 0.0, 1.0, POSITION));
            }
        }
        loadedItems = itemCount();
    }
}
