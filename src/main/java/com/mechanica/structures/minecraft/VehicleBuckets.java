package com.mechanica.structures.minecraft;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Articulation;
import com.mechanica.structures.vehicle.Digging;
import com.mechanica.structures.vehicle.Limbs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Cacambas de um veiculo montado: cavam para onde o piloto as empurra, levam o que quebraram e o soltam. */
final class VehicleBuckets {
    /** Mais devagar que isto (m/s), o piloto nao a esta empurrando. */
    private static final double PUSHING = 0.05;
    /** A que distancia do meio dela procura o que quebrar, para a frente e para os lados (m). */
    private static final double[] AHEAD = {0.6, 0.85, 1.1};
    private static final double[] ASIDE = {0.0, -0.42, 0.42};
    /** Cosseno entre o movimento e a boca a partir do qual ela cava: de costas, nao. */
    private static final double MOUTH = -0.3;
    private static final int STAGES = 10;
    private static final int TELL_TICKS = 40;
    private static final int WEIGH_TICKS = 10;
    /** Ate quantos blocos abaixo da boca ha onde despejar. */
    static final int DROP = 4;

    private static final class Bucket {
        final GridPos pos;
        BlockPos target;
        double done;
        /** O dono do terreno nao deixou. */
        BlockPos refused;

        Bucket(GridPos pos) {
            this.pos = pos;
        }
    }

    private final AssembledStructure<BlockSnapshot> structure;
    private final VehicleTrunks trunks;
    private final Function<GridPos, RigidBody> body;
    private final List<Bucket> buckets = new ArrayList<>();
    private long told = Long.MIN_VALUE / 2;

    VehicleBuckets(AssembledStructure<BlockSnapshot> structure, VehicleTrunks trunks, Function<GridPos, RigidBody> body) {
        this.structure = structure;
        this.trunks = trunks;
        this.body = body;
        structure.parts().forEach((pos, p) -> {
            if (p.block().state().getBlock() instanceof BucketBlock && p.block().data() != null) {
                buckets.add(new Bucket(pos));
            }
        });
    }

    boolean isEmpty() {
        return buckets.isEmpty();
    }

    private Vector3d center(GridPos p) {
        return body.apply(p).toWorld(new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5), new Vector3d());
    }

    private Vector3d mouth(GridPos p) {
        Direction d = structure.parts().get(p).block().state().getValue(BucketBlock.FACING);
        return body.apply(p).orientation().transform(new Vector3d(d.getStepX(), d.getStepY(), d.getStepZ()));
    }

    /**
     * Um passo com o motor ligado e alguem no comando.
     *
     * @param drive para onde o veiculo inteiro e empurrado (m/s, no mundo)
     * @param arms nulo se ele nao se dobra
     * @return alguma esta quebrando um bloco
     */
    boolean dig(ServerLevel level, ServerPlayer pilot, Vector3dc drive, Articulation arms, Limbs limbs, double seconds) {
        boolean digging = false;
        for (Bucket b : buckets) {
            Vector3d at = center(b.pos);
            Vector3d push = new Vector3d(drive);
            double oil = 0.0;
            if (arms != null) {
                int limb = limbs.limbOf(b.pos);
                Vector3d inside = limbs.place(limb, new Vector3d(b.pos.x() + 0.5, b.pos.y() + 0.5, b.pos.z() + 0.5), new Vector3d());
                push.add(arms.body(0).orientation().transform(arms.intent(limb, inside)));
                oil = arms.pressure(limb);
            }
            BlockPos target = push.length() < PUSHING || push.normalize().dot(mouth(b.pos)) < MOUTH ? null : target(level, at, push, oil, b.refused);
            if (target == null || !target.equals(b.target)) {
                stop(level, b);
            }
            if (target == null) {
                continue;
            }
            if (full(trunks.at(b.pos))) {
                tell(level, pilot, "vehicle.mechanica.bucket.full");
                continue;
            }
            digging = true;
            BlockState state = level.getBlockState(target);
            b.target = target;
            b.done += seconds / Digging.seconds(state.getDestroySpeed(level, target), oil);
            if (b.done < 1.0) {
                level.destroyBlockProgress(crack(b), target, (int) (b.done * STAGES));
            } else {
                take(level, pilot, b, state);
            }
        }
        return digging;
    }

    /** O primeiro bloco que ela quebra no caminho; nulo se nenhum. */
    private static BlockPos target(ServerLevel level, Vector3d from, Vector3d way, double oil, BlockPos refused) {
        Vector3d side = Math.abs(way.y) > 0.9 ? new Vector3d(1.0, 0.0, 0.0) : new Vector3d(0.0, 1.0, 0.0);
        side.cross(way).normalize();
        Vector3d other = new Vector3d(way).cross(side);
        for (double ahead : AHEAD) {
            for (double a : ASIDE) {
                for (double b : ASIDE) {
                    Vector3d p = new Vector3d(from).fma(ahead, way).fma(a, side).fma(b, other);
                    BlockPos pos = BlockPos.containing(p.x, p.y, p.z);
                    if (!pos.equals(refused) && level.isLoaded(pos) && breaks(level, pos, oil)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    /** Bau, maquina e o que mais guarda dados ficam de fora. */
    private static boolean breaks(ServerLevel level, BlockPos pos, double oil) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && Double.isFinite(Digging.seconds(state.getDestroySpeed(level, pos), oil));
    }

    private void take(ServerLevel level, ServerPlayer pilot, Bucket b, BlockState state) {
        BlockPos pos = b.target;
        stop(level, b);
        if (!pilot.mayBuild() || !LandPermit.take(pilot, List.of(pos))) {
            b.refused = pos;
            tell(level, pilot, "vehicle.mechanica.protected");
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, pilot, new ItemStack(Items.DIAMOND_PICKAXE));
        if (level.destroyBlock(pos, false, pilot)) {
            for (ItemStack drop : drops) {
                ItemStack left = trunks.at(b.pos).addItem(drop);
                if (!left.isEmpty()) {
                    Block.popResource(level, pos, left);
                }
            }
        }
    }

    /** Ninguem mais as empurra. */
    void rest(ServerLevel level) {
        buckets.forEach(b -> stop(level, b));
    }

    private void stop(ServerLevel level, Bucket b) {
        if (b.target != null) {
            level.destroyBlockProgress(crack(b), b.target, -1);
        }
        b.target = null;
        b.done = 0.0;
    }

    /** Numero da rachadura: um por cacamba, longe dos das entidades. */
    private int crack(Bucket b) {
        return structure.id().hashCode() * 31 + b.pos.hashCode() | Integer.MIN_VALUE;
    }

    private void tell(ServerLevel level, ServerPlayer pilot, String what) {
        if (level.getGameTime() - told > TELL_TICKS) {
            told = level.getGameTime();
            pilot.displayClientMessage(Component.translatable(what, Component.keybind("key.mechanica.dump")), true);
        }
    }

    private static boolean full(SimpleContainer inside) {
        for (int i = 0; i < inside.getContainerSize(); i++) {
            if (inside.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** O que elas levam pesa no braco. @return as que se encheram ou esvaziaram desde a ultima vez */
    List<GridPos> weigh(long time, Articulation arms, Limbs limbs) {
        List<GridPos> out = new ArrayList<>();
        if (time % WEIGH_TICKS != 0) {
            return out;
        }
        Map<Integer, double[]> loads = new HashMap<>();
        for (Bucket b : buckets) {
            SimpleContainer inside = trunks.at(b.pos);
            BlockSnapshot old = structure.parts().get(b.pos).block();
            if (old.state().getValue(BucketBlock.FILLED) == inside.isEmpty()) {
                structure.update(b.pos, new BlockSnapshot(old.state().setValue(BucketBlock.FILLED, !inside.isEmpty()), old.data()));
                out.add(b.pos);
            }
            double kg = CargoMass.of(inside);
            double[] sum = loads.computeIfAbsent(arms == null ? 0 : limbs.limbOf(b.pos), k -> new double[4]);
            sum[0] += kg;
            sum[1] += kg * (b.pos.x() + 0.5);
            sum[2] += kg * (b.pos.y() + 0.5);
            sum[3] += kg * (b.pos.z() + 0.5);
        }
        if (arms != null) {
            loads.forEach((limb, s) -> arms.setCargo(limb, s[0], s[0] == 0.0 ? new Vector3d() : new Vector3d(s[1] / s[0], s[2] / s[0], s[3] / s[0])));
        }
        return out;
    }

    /** Esvazia todas: num bau embaixo delas, no que {@code catcher} achar, ou no chao. @return havia algo */
    boolean dump(ServerLevel level, Function<Vector3d, SimpleContainer> catcher) {
        boolean any = false;
        for (Bucket b : buckets) {
            SimpleContainer inside = trunks.at(b.pos);
            if (inside.isEmpty()) {
                continue;
            }
            any = true;
            Vector3d out = center(b.pos).fma(0.8, mouth(b.pos));
            IItemHandler chest = below(level, out);
            SimpleContainer other = chest == null ? catcher.apply(out) : null;
            for (int i = 0; i < inside.getContainerSize(); i++) {
                ItemStack stack = inside.removeItemNoUpdate(i);
                ItemStack left = chest != null ? ItemHandlerHelper.insertItemStacked(chest, stack, false) : other != null ? other.addItem(stack) : stack;
                if (!left.isEmpty()) {
                    ItemEntity item = new ItemEntity(level, out.x, out.y, out.z, left, 0.0, 0.0, 0.0);
                    item.setDefaultPickUpDelay();
                    level.addFreshEntity(item);
                }
            }
            inside.setChanged();
        }
        return any;
    }

    /** Deposito do mundo embaixo da boca, sem nada no meio. */
    private static IItemHandler below(ServerLevel level, Vector3d from) {
        BlockPos start = BlockPos.containing(from.x, from.y, from.z);
        for (int i = 0; i <= DROP; i++) {
            BlockPos p = start.below(i);
            if (!level.isLoaded(p)) {
                return null;
            }
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, p, Direction.UP);
            if (items != null) {
                return items;
            }
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                return null;
            }
        }
        return null;
    }

    /** O bloco que guarda itens mais alto embaixo de um ponto, num veiculo. @return nulo se nenhum */
    static GridPos under(AssembledStructure<BlockSnapshot> structure, Function<GridPos, Vector3d> center, Vector3d from, Predicate<GridPos> wanted) {
        GridPos best = null;
        double top = Double.NEGATIVE_INFINITY;
        for (Map.Entry<GridPos, AssembledStructure.Part<BlockSnapshot>> e : structure.parts().entrySet()) {
            if (e.getValue().block().state().getBlock() instanceof Stowage && wanted.test(e.getKey())) {
                Vector3d c = center.apply(e.getKey());
                if (Math.max(Math.abs(c.x - from.x), Math.abs(c.z - from.z)) < 0.8 && c.y < from.y && from.y - c.y < DROP && c.y > top) {
                    top = c.y;
                    best = e.getKey();
                }
            }
        }
        return best;
    }
}
