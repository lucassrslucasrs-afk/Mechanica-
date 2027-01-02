package com.mechanica.backpack.station;

import com.mechanica.api.network.Face;
import com.mechanica.backpack.minecraft.BackpackData;
import com.mechanica.backpack.minecraft.BackpackItem;
import com.mechanica.backpack.minecraft.BackpackItems;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.exoarmor.crafting.ExoBlueprint;
import com.mechanica.exoarmor.crafting.ExoStationWork;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.MechanicaRegistries;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Estacao de Montagem Mecanica: um espaco para a mochila, nove para o material. Monta a MK-I a partir das pecas e evolui a
 * mochila de geracao, sempre com o conteudo dentro. Movida a eixo como a estacao da exoarmadura: pede o torque {@code P / ω}
 * (ate 3 kW, no maximo 50 N·m) e conta como energia o {@code T ω} que recebeu. Cada etapa tira o material antes de comecar.
 */
public final class BackpackStationBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(3.0).withFriction(new Friction(1.2, 0.04));
    public static final double MAX_POWER = 3_000.0;
    public static final double MAX_TORQUE = 50.0;
    private static final double START_OMEGA = 5.0;
    private static final int EVERY = 10;
    private static final double DT = EVERY / 20.0;
    public static final int PACK = 0;
    public static final int MATERIALS = 9;

    public enum Kind { NONE, BUILD, UPGRADE, SERVICE, SHULKER }

    public enum Status { IDLE, WORKING, NO_MATERIAL, NO_POWER, DONE, BLOCKED }

    private final SimpleContainer items = new SimpleContainer(1 + MATERIALS) {
        @Override
        public void setChanged() {
            super.setChanged();
            BackpackStationBlockEntity.this.setChanged();
        }
    };
    private Kind kind = Kind.NONE;
    private ResourceLocation blueprint;
    private ExoStationWork work = ExoStationWork.START;
    private Status status = Status.IDLE;
    private double torque;
    private double watts;

    public BackpackStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BACKPACK_STATION.get(), pos, state);
    }

    public SimpleContainer items() {
        return items;
    }

    public Kind kind() {
        return kind;
    }

    public ExoStationWork work() {
        return work;
    }

    public Status status() {
        return status;
    }

    public double watts() {
        return watts;
    }

    public static Registry<BackpackBlueprint> registry(Level level) {
        return level.registryAccess().registryOrThrow(MechanicaRegistries.BACKPACK_STATION_KEY);
    }

    public static ResourceLocation find(Level level, int to) {
        for (var e : registry(level).entrySet()) {
            if (e.getValue().to() == to) {
                return e.getKey().location();
            }
        }
        return null;
    }

    public BackpackBlueprint current() {
        return blueprint == null || level == null ? null : registry(level).get(blueprint);
    }

    public List<ExoBlueprint.Stage> stages() {
        if (kind == Kind.SERVICE) {
            return service(items.getItem(PACK));
        }
        if (kind == Kind.SHULKER) {
            return SHULKER_STAGES;
        }
        BackpackBlueprint b = current();
        return b == null ? List.of() : b.stages();
    }

    /**
     * O modulo de armazenamento shulker: quatro etapas longas (900 kJ, ~5 min a 3 kW) com uma caixa de shulker vazia, duas
     * malhas de shulker, um nucleo dimensional (estrela do Nether, nucleo de plasma, celula de fluxo) e a calibracao.
     */
    public static final List<ExoBlueprint.Stage> SHULKER_STAGES = List.of(
            new ExoBlueprint.Stage("structure", List.of(new ExoBlueprint.Ingredient("minecraft:shulker_box", 1), new ExoBlueprint.Ingredient("mechanica:zenithium_plate", 4)), 150_000.0),
            new ExoBlueprint.Stage("lattice", List.of(new ExoBlueprint.Ingredient("mechanica:shulker_lattice", 2)), 250_000.0),
            new ExoBlueprint.Stage("core", List.of(new ExoBlueprint.Ingredient("mechanica:dimensional_core", 1), new ExoBlueprint.Ingredient("mechanica:flux_cell", 1)), 300_000.0),
            new ExoBlueprint.Stage("calibration", List.of(new ExoBlueprint.Ingredient("minecraft:ender_pearl", 4), new ExoBlueprint.Ingredient("minecraft:amethyst_shard", 8),
                    new ExoBlueprint.Ingredient("minecraft:quartz", 8)), 200_000.0));

    /** A manutencao de um modulo de propulsao: as pecas dele e 30 kJ do eixo. */
    public static List<ExoBlueprint.Stage> service(ItemStack module) {
        if (!(module.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem m)) {
            return List.of();
        }
        List<ExoBlueprint.Ingredient> in = com.mechanica.backpack.propulsion.PropulsionWear.service(m.kind()).stream()
                .map(e -> new ExoBlueprint.Ingredient(e.getKey(), e.getValue())).toList();
        return List.of(new ExoBlueprint.Stage("service", in, 30_000.0));
    }

    private LoadProfile load() {
        return torque == 0.0 ? null : new LoadProfile(torque, 0.0, 0.0);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return BODY.withLoad(load());
    }

    @Override
    protected Set<Face> shaftEnds() {
        EnumSet<Face> ends = EnumSet.allOf(Face.class);
        ends.remove(Face.UP);
        return ends;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BackpackStationBlockEntity be) {
        if (level.getGameTime() % EVERY == 0) {
            double omega = Math.abs(be.shaftState().omega());
            be.deliver(be.torque * omega * DT);
            be.request(omega);
        }
    }

    private void request(double omega) {
        double now = kind != Kind.NONE && work.fed() ? Math.min(MAX_TORQUE, MAX_POWER / Math.max(START_OMEGA, omega)) : 0.0;
        if ((now == 0.0) != (torque == 0.0) || Math.abs(now - torque) > 0.05 * torque) {
            torque = now;
            setShaftLoad(load());
        }
    }

    /** Entrega energia ao trabalho (publico para os testes no jogo darem energia sem esperar o eixo). */
    public void deliver(double joules) {
        watts = joules / DT;
        if (kind == Kind.NONE) {
            return;
        }
        List<ExoBlueprint.Stage> stages = stages();
        if (stages.isEmpty() || !packStillFits()) {
            cancel(Status.BLOCKED);
            return;
        }
        if (!work.fed()) {
            if (!take(stages.get(work.stage()).inputs())) {
                status = Status.NO_MATERIAL;
                setChanged();
                return;
            }
            work = work.feed();
        }
        work = work.add(joules, stages.get(work.stage()).energyJoules());
        status = joules > 0.0 ? Status.WORKING : Status.NO_POWER;
        if (work.finished(stages.size())) {
            finish();
        }
        setChanged();
    }

    private boolean packStillFits() {
        ItemStack p = items.getItem(PACK);
        BackpackBlueprint b = current();
        return switch (kind) {
            case BUILD -> p.isEmpty();
            case UPGRADE -> b != null && p.getItem() instanceof BackpackItem && BackpackItem.data(p).generation() == b.from();
            case SERVICE -> p.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem;
            case SHULKER -> p.isEmpty();
            case NONE -> true;
        };
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private boolean take(List<ExoBlueprint.Ingredient> inputs) {
        for (ExoBlueprint.Ingredient in : inputs) {
            if (count(item(in.item())) < in.count()) {
                return false;
            }
        }
        for (ExoBlueprint.Ingredient in : inputs) {
            int left = in.count();
            Item it = item(in.item());
            for (int i = 1; i <= MATERIALS && left > 0; i++) {
                ItemStack s = items.getItem(i);
                if (s.is(it) && unfilled(s)) {
                    int n = Math.min(left, s.getCount());
                    s.shrink(n);
                    left -= n;
                }
            }
        }
        items.setChanged();
        return true;
    }

    public int count(Item it) {
        int n = 0;
        for (int i = 1; i <= MATERIALS; i++) {
            if (items.getItem(i).is(it) && unfilled(items.getItem(i))) {
                n += items.getItem(i).getCount();
            }
        }
        return n;
    }

    private void finish() {
        BackpackBlueprint b = current();
        if (kind == Kind.SHULKER) {
            items.setItem(PACK, new ItemStack(BackpackItems.SHULKER_MODULE.get()));
        } else if (kind == Kind.BUILD) {
            ItemStack out = new ItemStack(BackpackItems.BACKPACK.get());
            out.set(ModDataComponents.BACKPACK.get(), BackpackData.NEW);
            items.setItem(PACK, out);
        } else if (kind == Kind.SERVICE) {
            ItemStack p = items.getItem(PACK);
            p.set(ModDataComponents.BACKPACK_MODULE.get(), com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(p).withWear(1.0, 1.0)); // pecas novas
        } else if (kind == Kind.UPGRADE && b != null) {
            ItemStack p = items.getItem(PACK);
            p.set(ModDataComponents.BACKPACK.get(), BackpackItem.data(p).withGeneration(b.to())); // o conteudo fica
        }
        items.setChanged();
        cancel(Status.DONE);
    }

    private void cancel(Status why) {
        kind = Kind.NONE;
        blueprint = null;
        work = ExoStationWork.START;
        status = why;
        setChanged();
    }

    /** Comeca a montar uma MK-I; o espaco da mochila precisa estar vazio. */
    public boolean build() {
        ResourceLocation id = find(level, 1);
        if (kind != Kind.NONE || id == null || !items.getItem(PACK).isEmpty()) {
            return false;
        }
        return start(Kind.BUILD, id);
    }

    /** Evolui a mochila do espaco para a proxima geracao. */
    public boolean upgrade() {
        ItemStack p = items.getItem(PACK);
        if (kind != Kind.NONE || !(p.getItem() instanceof BackpackItem)) {
            return false;
        }
        var next = BackpackItem.data(p).gen().next();
        ResourceLocation id = next == null ? null : find(level, next.level());
        return id != null && start(Kind.UPGRADE, id);
    }

    /** Uma caixa com itens dentro nunca vira material: o que esta dentro se perderia. */
    private static boolean unfilled(ItemStack s) {
        return s.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                .nonEmptyStream().findAny().isEmpty();
    }

    /** Comeca o modulo shulker; o espaco do item precisa estar vazio. */
    public boolean shulker() {
        if (kind != Kind.NONE || !items.getItem(PACK).isEmpty()) {
            return false;
        }
        kind = Kind.SHULKER;
        blueprint = null;
        work = ExoStationWork.START;
        status = Status.WORKING;
        deliver(0.0);
        return true;
    }

    /** Manutencao completa do modulo de propulsao no espaco. */
    public boolean service() {
        ItemStack p = items.getItem(PACK);
        if (kind != Kind.NONE || !(p.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem)) {
            return false;
        }
        var d = com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(p);
        if (d.wearA() >= 1.0 && d.wearB() >= 1.0) {
            return false;
        }
        kind = Kind.SERVICE;
        blueprint = null;
        work = ExoStationWork.START;
        status = Status.WORKING;
        deliver(0.0);
        return true;
    }

    private boolean start(Kind k, ResourceLocation id) {
        kind = k;
        blueprint = id;
        work = ExoStationWork.START;
        status = Status.WORKING;
        deliver(0.0);
        return true;
    }

    /** Para o trabalho. O material da etapa ja comecada fica gasto. */
    public void stop() {
        if (kind != Kind.NONE) {
            cancel(Status.IDLE);
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        ContainerHelper.saveAllItems(tag, items.getItems(), registries);
        tag.putString("kind", kind.name());
        if (blueprint != null) {
            tag.putString("blueprint", blueprint.toString());
        }
        tag.putInt("stage", work.stage());
        tag.putDouble("energy", work.energy());
        tag.putBoolean("fed", work.fed());
        tag.putString("status", status.name());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        items.clearContent();
        ContainerHelper.loadAllItems(tag, items.getItems(), registries);
        kind = parse(Kind.class, tag.getString("kind"), Kind.NONE);
        blueprint = tag.contains("blueprint") ? ResourceLocation.tryParse(tag.getString("blueprint")) : null;
        work = new ExoStationWork(tag.getInt("stage"), tag.getDouble("energy"), tag.getBoolean("fed"));
        status = parse(Status.class, tag.getString("status"), Status.IDLE);
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name, E otherwise) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return otherwise;
        }
    }
}
