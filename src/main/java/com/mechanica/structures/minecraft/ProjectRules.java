package com.mechanica.structures.minecraft;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.world.delivery.LodeBlock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * O que de um veiculo entra num projeto e o que ele custa para refazer. A conta e a mesma dos dois lados: um bloco refeito vale
 * exatamente os itens que cairiam dele, entao salvar e refazer nunca cria nada.
 */
final class ProjectRules {
    /** O que esta encaixado numa roda. */
    private static final Set<String> FITTED = Set.of("brake", "parking_brake", "damper", "damper_setting");
    /** Propriedades que dizem o que ha dentro ou o que esta ligado: um bloco novo vem sem isso. */
    private static final Set<String> CONTENTS = Set.of("bent", "charge", "fill", "filled", "light", "load", "parts", "rotor", "active", "plates", "lit", "powered", "enabled", "level", "triggered", "glow",
            "waterlogged", "extended", "extension");
    /** Blocos de fora do mod so guardam a posicao: em outros valores ha itens escondidos, como numa vela ou num canteiro. */
    private static final Set<String> SHAPE = Set.of("facing", "axis", "half", "shape", "type", "hinge", "rotation", "part", "face", "north", "south", "east", "west", "up", "down", "attachment", "hanging");

    private ProjectRules() {}

    private static boolean ours(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MechanicaConstants.MOD_ID);
    }

    /** Ha um item que e este bloco. */
    private static boolean hasItem(BlockState state) {
        if (state.is(ModBlocks.FREIGHT_CRATE) || state.getBlock() instanceof LodeBlock) {
            return false; // carga de um contrato nao se copia
        }
        return state.getBlock().asItem() instanceof BlockItem item && (item.getBlock() == state.getBlock() || item instanceof StandingAndWallBlockItem);
    }

    private static <T extends Comparable<T>> BlockState reset(BlockState state, Property<T> p) {
        return state.setValue(p, state.getBlock().defaultBlockState().getValue(p));
    }

    static BlockState clean(BlockState state) {
        boolean ours = ours(state);
        BlockState out = state;
        for (Property<?> p : state.getProperties()) {
            if (ours ? CONTENTS.contains(p.getName()) : !SHAPE.contains(p.getName())) {
                out = reset(out, p);
            }
        }
        return out;
    }

    /** @param front para onde ele aponta no mundo @return vazio se nada dele pode ser refeito */
    static SortedMap<GridPos, BlockSnapshot> capture(AssembledStructure<BlockSnapshot> structure, Direction front) {
        Rotation turn = turn(front, Direction.NORTH);
        SortedMap<GridPos, BlockSnapshot> found = new TreeMap<>();
        structure.parts().forEach((p, part) -> {
            BlockState state = part.block().state();
            if (!hasItem(state)) {
                return;
            }
            BlockPos at = new BlockPos(p.x(), p.y(), p.z()).rotate(turn);
            CompoundTag fitted = new CompoundTag();
            if (part.block().data() != null && state.getBlock() instanceof WheelBlock) {
                FITTED.stream().filter(part.block().data()::contains).forEach(k -> {
                    Tag value = part.block().data().get(k);
                    fitted.put(k, value.copy());
                });
            }
            found.put(new GridPos(at.getX(), at.getY(), at.getZ()), new BlockSnapshot(clean(state).rotate(turn), fitted.isEmpty() ? null : fitted));
        });
        return found.isEmpty() ? found : settle(found);
    }

    /** Poe no lugar combinado em {@link VehicleProject} e tira o que ficou pela metade. */
    static SortedMap<GridPos, BlockSnapshot> settle(SortedMap<GridPos, BlockSnapshot> found) {
        int low = found.keySet().stream().mapToInt(GridPos::y).min().orElseThrow();
        int near = found.keySet().stream().mapToInt(GridPos::z).min().orElseThrow();
        int left = found.keySet().stream().mapToInt(GridPos::x).min().orElseThrow();
        int right = found.keySet().stream().mapToInt(GridPos::x).max().orElseThrow();
        int middle = Math.floorDiv(left + right, 2);
        SortedMap<GridPos, BlockSnapshot> out = new TreeMap<>();
        found.forEach((p, b) -> {
            BlockState state = b.state();
            if (state.getBlock() instanceof TrackBlock && state.getValue(TrackBlock.LEFT)) { // a esteira so conta na primeira roda da fila
                Direction side = state.getValue(WheelBlock.FACING).getCounterClockWise();
                BlockSnapshot next = found.get(new GridPos(p.x() + side.getStepX(), p.y(), p.z() + side.getStepZ()));
                if (next == null || !(next.state().getBlock() instanceof TrackBlock) || !next.state().getValue(TrackBlock.RIGHT) || TrackBlock.belt(next.state()) != TrackBlock.belt(state)) {
                    state = state.setValue(TrackBlock.BELT, 0).setValue(TrackBlock.LEFT, false).setValue(TrackBlock.RIGHT, false);
                }
            }
            out.put(new GridPos(p.x() - middle, p.y() - low, p.z() - near), new BlockSnapshot(state, b.data()));
        });
        return out;
    }

    /** Algo encaixado que sai com um clique agachado. */
    static boolean carries(BlockState state, BlockEntity data) {
        if (WheelBlock.folds(state)) {
            return false;
        }
        boolean rig = state.getBlock() instanceof SuspensionBlock s && (s.spring(state) != null || state.getValue(SuspensionBlock.DAMPER));
        boolean worn = state.getBlock() instanceof TrackBlock ? TrackBlock.belt(state) != null : !WheelBlock.tire(state).isPlain();
        return rig || worn || data instanceof VehiclePartBlockEntity b && b.brakes() != 0;
    }

    static Rotation turn(Direction from, Direction to) {
        for (Rotation r : Rotation.values()) {
            if (r.rotate(from) == to) {
                return r;
            }
        }
        throw new IllegalArgumentException(from + " -> " + to);
    }

    // ---------- preco ----------

    /** Itens de um projeto, na ordem em que aparecem. */
    static Map<Item, Integer> cost(ServerLevel level, VehicleProject project) {
        Map<Item, Integer> out = new LinkedHashMap<>();
        project.blocks().values().forEach(b -> cost(level, b).forEach(s -> out.merge(s.getItem(), s.getCount(), Integer::sum)));
        return out;
    }

    private static List<ItemStack> cost(ServerLevel level, BlockSnapshot block) {
        BlockState state = block.state();
        if (!ours(state)) {
            boolean other = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
                    || state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
            boolean twice = state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE;
            return other ? List.of() : List.of(new ItemStack(state.getBlock().asItem(), twice ? 2 : 1));
        }
        BlockEntity data = state.getBlock() instanceof EntityBlock b ? b.newBlockEntity(BlockPos.ZERO, state) : null;
        if (data != null && block.data() != null) {
            data.loadCustomOnly(block.data(), level.registryAccess());
        }
        List<ItemStack> out = new ArrayList<>(Block.getDrops(state, level, BlockPos.ZERO, data));
        if (out.stream().noneMatch(s -> s.is(state.getBlock().asItem()))) {
            out.add(new ItemStack(state.getBlock().asItem()));
        }
        return out;
    }

    /** Serve de material: nova e vazia. */
    static boolean usable(ItemStack stack) {
        return !stack.isDamaged() && !stack.has(DataComponents.BLOCK_ENTITY_DATA) && stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().findAny().isEmpty();
    }
}
