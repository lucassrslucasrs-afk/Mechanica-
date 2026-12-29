package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.assembly.StructureAssembler;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.vehicle.VehicleSheet;
import com.mechanica.world.access.AccessControl;
import com.mechanica.world.effect.Effects;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Um pedido de um jogador a uma oficina. Ela trabalha no veiculo desmontado mais perto e o le do mundo a cada vez. Um projeto e refeito
 * na frente dela, com o que ha no inventario do jogador e nos depositos encostados nela.
 */
public final class Workshop {
    /** Ate onde ela acha um painel (blocos). */
    static final int REACH = 24;
    /** Vaga entre ela e o que ela constroi. */
    private static final int GAP = 2;
    private static final int MOST_PROJECTS = 20;

    private final ServerLevel level;
    private final BlockPos pos;
    private final Player player;
    private Component message = Component.empty();

    Workshop(ServerLevel level, BlockPos pos, Player player) {
        this.level = level;
        this.pos = pos;
        this.player = player;
    }

    /** O mesmo que a tela dela pede. */
    public static WorkshopView ask(ServerLevel level, BlockPos pos, Player player, WorkshopNetwork.Request request) {
        return new Workshop(level, pos, player).answer(request);
    }

    WorkshopView answer(WorkshopNetwork.Request p) {
        UUID open = p.project();
        BlockPos cockpit = cockpit();
        switch (p.action()) {
            case SHOW -> { }
            case SAVE -> {
                UUID saved = save(cockpit, p.name());
                open = saved == null ? WorkshopNetwork.NONE : saved;
            }
            case DELETE -> {
                delete(p.project());
                open = WorkshopNetwork.NONE;
            }
            case BUILD -> {
                if (build(find(p.project()))) {
                    open = WorkshopNetwork.NONE;
                    cockpit = cockpit();
                }
            }
            case FIT -> fit(cockpit, p.part(), p.slot());
            case REMOVE -> remove(cockpit, p.part());
        }
        return view(find(open), cockpit);
    }

    private WorkshopView view(VehicleProject open, BlockPos cockpit) {
        Map<BlockPos, BlockState> scene = new LinkedHashMap<>();
        Map<BlockPos, Integer> wear = new LinkedHashMap<>();
        VehicleSheet sheet = null;
        AssembledStructure<BlockSnapshot> shown = open != null ? structure(open.blocks()) : cockpit == null ? null : read(cockpit);
        if (shown != null) {
            shown.parts().forEach((p, part) -> {
                BlockPos at = LevelStructureView.toBlockPos(p);
                scene.put(at, part.block().state());
                int worn = (int) Math.round(100.0 * VehicleInspection.wear(part.block()));
                if (worn > 0) {
                    wear.put(at, worn);
                }
            });
            sheet = VehicleInspection.of(shown);
        }
        if (message.getString().isEmpty() && shown == null) {
            message = Component.translatable("workshop.mechanica.no_vehicle", REACH);
        } else if (message.getString().isEmpty() && sheet == null) {
            message = Component.translatable(open == null ? "vehicle.mechanica.no_seat" : "workshop.mechanica.no_sheet");
        }
        List<WorkshopView.Entry> entries = new ArrayList<>();
        projects().forEach(p -> entries.add(new WorkshopView.Entry(p.id(), p.name(), p.author(), p.blocks().size(), mine(p))));
        List<WorkshopView.Need> needs = new ArrayList<>();
        if (open != null) {
            ProjectRules.cost(level, open).forEach((item, count) -> needs.add(new WorkshopView.Need(item, count, have(item))));
        }
        return new WorkshopView(scene, wear, Optional.ofNullable(sheet), entries, Optional.ofNullable(open).map(VehicleProject::id), needs, message);
    }

    // ---------- veiculo ----------

    /** O painel mais perto que ainda e um bloco do mundo, ou nulo. */
    private BlockPos cockpit() {
        BlockPos best = null;
        ChunkPos low = new ChunkPos(pos.offset(-REACH, 0, -REACH));
        ChunkPos high = new ChunkPos(pos.offset(REACH, 0, REACH));
        for (int x = low.x; x <= high.x; x++) {
            for (int z = low.z; z <= high.z; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
                    if (e.getValue() instanceof CockpitBlockEntity && e.getKey().distSqr(pos) <= REACH * REACH && (best == null || e.getKey().distSqr(pos) < best.distSqr(pos))) {
                        best = e.getKey();
                    }
                }
            }
        }
        return best;
    }

    /** Copia do veiculo deste painel, sem tira-lo do lugar; nulo se ele nao pode ser montado. */
    private AssembledStructure<BlockSnapshot> read(BlockPos cockpit) {
        StructureSelection selection = VehicleAssembly.select(level, cockpit);
        for (var issue : selection.issues()) {
            if (issue.kind().blocking()) {
                message = message.getString().isEmpty() ? Component.translatable(issue.kind().translationKey()) : message;
                return null;
            }
        }
        LevelStructureWorld world = StructureManager.get(level).world();
        SortedMap<GridPos, AssembledStructure.Part<BlockSnapshot>> parts = new TreeMap<>();
        selection.blocks().forEach((p, traits) -> parts.put(new GridPos(p.x() - cockpit.getX(), p.y() - cockpit.getY(), p.z() - cockpit.getZ()), new AssembledStructure.Part<>(traits, world.capture(p))));
        return parts.isEmpty() ? null : new AssembledStructure<>(UUID.randomUUID(), parts, Set.of());
    }

    private AssembledStructure<BlockSnapshot> structure(SortedMap<GridPos, BlockSnapshot> blocks) {
        LevelStructureWorld world = StructureManager.get(level).world();
        SortedMap<GridPos, AssembledStructure.Part<BlockSnapshot>> parts = new TreeMap<>();
        blocks.forEach((p, b) -> parts.put(p, new AssembledStructure.Part<>(world.traits(b.state()), b)));
        return new AssembledStructure<>(UUID.randomUUID(), parts, Set.of());
    }

    /** A peca pedida, se ela e mesmo do veiculo e o jogador pode mexer nela; senao, nulo e uma mensagem. */
    private BlockPos part(BlockPos cockpit, BlockPos part) {
        if (cockpit == null) {
            return null;
        }
        BlockPos at = cockpit.offset(part);
        if (!VehicleAssembly.select(level, cockpit).blocks().containsKey(LevelStructureView.toGridPos(at))) {
            return null;
        }
        BlockEntity data = level.getBlockEntity(at);
        if (data != null && !AccessControl.allowed(player, data)) {
            message = Component.translatable("vehicle.mechanica.not_yours");
            return null;
        }
        if (!player.mayBuild() || !LandPermit.take(player, List.of(at))) {
            message = Component.translatable("vehicle.mechanica.protected");
            return null;
        }
        return at;
    }

    private void fit(BlockPos cockpit, BlockPos part, int slot) {
        BlockPos at = part(cockpit, part);
        if (at == null || slot < 0 || slot >= player.getInventory().items.size()) {
            return;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        BlockState state = level.getBlockState(at);
        Component name = stack.getHoverName();
        switch (PartSwap.check(state, stack)) {
            case UNRELATED -> { }
            case WRONG -> message = Component.translatable("vehicle.mechanica.rig.wrong", name, state.getBlock().getName());
            case FITS -> {
                state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, touch(at));
                boolean loose = level.getBlockState(at).getBlock() instanceof TrackBlock && TrackBlock.belt(level.getBlockState(at)) == null && !(stack.getItem() instanceof BrakeItem);
                message = loose ? Component.translatable("workshop.mechanica.track_row") : Component.translatable("vehicle.mechanica.tire.fitted", name);
            }
            case REPLACES -> {
                Block next = ((BlockItem) stack.getItem()).getBlock();
                if (state.getBlock() instanceof TrackBlock) {
                    strip(at);
                }
                state = level.getBlockState(at);
                List<ItemStack> back = Block.getDrops(state, level, at, level.getBlockEntity(at));
                ItemStack used = stack.copyWithCount(1);
                stack.consume(1, player);
                level.setBlock(at, Block.updateFromNeighbourShapes(PartSwap.turned(state, next), level, at), Block.UPDATE_ALL);
                next.setPlacedBy(level, at, level.getBlockState(at), player, used);
                give(back);
                Effects.play(level, at, ModSounds.HOLD, 0.8F, 0.9F);
                message = Component.translatable("vehicle.mechanica.tire.fitted", name);
            }
        }
    }

    private void remove(BlockPos cockpit, BlockPos part) {
        BlockPos at = part(cockpit, part);
        if (at == null) {
            return;
        }
        BlockState state = level.getBlockState(at);
        if (state.getBlock() instanceof WheelBlock && ProjectRules.carries(state, level.getBlockEntity(at))) {
            strip(at);
            message = Component.translatable("workshop.mechanica.removed");
            return;
        }
        List<ItemStack> back = Block.getDrops(state, level, at, level.getBlockEntity(at));
        if (back.isEmpty()) {
            message = Component.translatable("workshop.mechanica.stuck");
            return;
        }
        level.removeBlock(at, false);
        give(back);
        Effects.play(level, at, ModSounds.ADJUST, 0.8F, 0.7F);
        message = Component.translatable("workshop.mechanica.removed");
    }

    /** Tira uma coisa encaixada numa roda, como um clique agachado. */
    private void strip(BlockPos at) {
        boolean before = player.isShiftKeyDown();
        player.setShiftKeyDown(true);
        try {
            level.getBlockState(at).useWithoutItem(level, player, touch(at));
        } finally {
            player.setShiftKeyDown(before);
        }
    }

    private static BlockHitResult touch(BlockPos at) {
        return new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
    }

    private void give(List<ItemStack> back) {
        if (!player.hasInfiniteMaterials()) {
            back.forEach(player.getInventory()::placeItemBackInInventory);
        }
    }

    // ---------- projetos ----------

    private List<VehicleProject> projects() {
        List<VehicleProject> out = new ArrayList<>(ChassisLibrary.all());
        List<VehicleProject> saved = new ArrayList<>(ProjectData.get(level.getServer()).projects.values());
        saved.sort((a, b) -> Boolean.compare(!mine(a), !mine(b)));
        out.addAll(saved);
        return out;
    }

    private VehicleProject find(UUID id) {
        return projects().stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }

    private boolean mine(VehicleProject p) {
        return !p.builtIn() && (p.owner().equals(player.getUUID()) || player.hasPermissions(2));
    }

    private UUID save(BlockPos cockpit, String name) {
        AssembledStructure<BlockSnapshot> found = cockpit == null ? null : read(cockpit);
        if (found == null) {
            return null;
        }
        String clean = name.strip();
        ProjectData data = ProjectData.get(level.getServer());
        VehicleProject same = data.projects.values().stream().filter(p -> p.owner().equals(player.getUUID()) && p.name().equals(clean)).findFirst().orElse(null);
        if (clean.isEmpty()) {
            message = Component.translatable("workshop.mechanica.no_name");
            return null;
        }
        if (same == null && data.projects.values().stream().filter(p -> p.owner().equals(player.getUUID())).count() >= MOST_PROJECTS) {
            message = Component.translatable("workshop.mechanica.too_many", MOST_PROJECTS);
            return null;
        }
        SortedMap<GridPos, BlockSnapshot> blocks = ProjectRules.capture(found, level.getBlockState(cockpit).getValue(CockpitBlock.FACING));
        VehicleProject p = new VehicleProject(same == null ? UUID.randomUUID() : same.id(), clean, player.getUUID(), player.getGameProfile().getName(), blocks);
        data.projects.put(p.id(), p);
        data.setDirty();
        message = Component.translatable(same == null ? "workshop.mechanica.saved" : "workshop.mechanica.saved_over", clean);
        return p.id();
    }

    private void delete(UUID id) {
        VehicleProject p = find(id);
        if (p != null && mine(p)) {
            ProjectData data = ProjectData.get(level.getServer());
            data.projects.remove(id);
            data.setDirty();
            message = Component.translatable("workshop.mechanica.deleted", p.name());
        }
    }

    private boolean build(VehicleProject project) {
        if (project == null) {
            return false;
        }
        if (project.blocks().size() > StructureLimits.of(MechanicaConfig.serverSettings()).maxBlocks()) {
            message = Component.translatable("workshop.mechanica.too_big");
            return false;
        }
        Map<Item, Integer> cost = player.hasInfiniteMaterials() ? Map.of() : ProjectRules.cost(level, project);
        for (Map.Entry<Item, Integer> e : cost.entrySet()) {
            if (have(e.getKey()) < e.getValue()) {
                message = Component.translatable("workshop.mechanica.missing", e.getValue() - have(e.getKey()), e.getKey().getDescription());
                return false;
            }
        }
        Direction front = level.getBlockState(pos).getValue(WorkshopBlock.FACING);
        QuarterTurn turn = switch (ProjectRules.turn(Direction.NORTH, front)) {
            case NONE -> QuarterTurn.NONE;
            case CLOCKWISE_90 -> QuarterTurn.CLOCKWISE;
            case CLOCKWISE_180 -> QuarterTurn.HALF;
            case COUNTERCLOCKWISE_90 -> QuarterTurn.COUNTERCLOCKWISE;
        };
        BlockPos origin = pos.relative(front, GAP + project.length() - 1);
        List<BlockPos> places = project.blocks().keySet().stream().map(turn::rotate).map(p -> origin.offset(p.x(), p.y(), p.z())).toList();
        if (!player.mayBuild() || !LandPermit.place(player, places)) {
            message = Component.translatable("vehicle.mechanica.protected");
            return false;
        }
        DisassemblyResult r = StructureAssembler.disassemble(StructureManager.get(level).world(), structure(project.blocks()), LevelStructureView.toGridPos(origin), turn);
        if (r.status() == DisassemblyResult.Status.BLOCKED) {
            GridPos first = r.positions().get(0);
            message = Component.translatable("workshop.mechanica.blocked", r.positions().size(), first.x(), first.y(), first.z());
            return false;
        }
        if (r.status() != DisassemblyResult.Status.PLACED) {
            message = Component.translatable("command.mechanica.structure.failed");
            return false;
        }
        cost.forEach(this::spend);
        Effects.play(level, origin, ModSounds.HOLD, 1.0F, 0.8F);
        message = Component.translatable("workshop.mechanica.built", project.blocks().size());
        return true;
    }

    // ---------- materiais ----------

    /** Depositos encostados na oficina. */
    private List<IItemHandler> chests() {
        List<IItemHandler> out = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BlockEntity data = level.getBlockEntity(pos.relative(side));
            IItemHandler items = data == null || !AccessControl.allowed(player, data) ? null : level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(side), side.getOpposite());
            if (items != null) {
                out.add(items);
            }
        }
        return out;
    }

    private int have(Item item) {
        int sum = 0;
        Inventory pockets = player.getInventory();
        for (ItemStack s : pockets.items) {
            sum += s.is(item) && ProjectRules.usable(s) ? s.getCount() : 0;
        }
        for (IItemHandler chest : chests()) {
            for (int i = 0; i < chest.getSlots(); i++) {
                ItemStack s = chest.getStackInSlot(i);
                if (s.is(item) && ProjectRules.usable(s)) {
                    sum += chest.extractItem(i, s.getCount(), true).getCount();
                }
            }
        }
        return sum;
    }

    /** Primeiro os depositos, depois o inventario. */
    private void spend(Item item, int count) {
        int left = count;
        for (IItemHandler chest : chests()) {
            for (int i = 0; i < chest.getSlots() && left > 0; i++) {
                if (chest.getStackInSlot(i).is(item) && ProjectRules.usable(chest.getStackInSlot(i))) {
                    left -= chest.extractItem(i, left, false).getCount();
                }
            }
        }
        for (ItemStack s : player.getInventory().items) {
            if (left > 0 && s.is(item) && ProjectRules.usable(s)) {
                int taken = Math.min(left, s.getCount());
                s.shrink(taken);
                left -= taken;
            }
        }
    }
}
