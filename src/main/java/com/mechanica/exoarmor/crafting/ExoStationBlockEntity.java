package com.mechanica.exoarmor.crafting;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoGeneration;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.equipment.ExoArmorItem;
import com.mechanica.exoarmor.equipment.ExoArmsItem;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoPartItem;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.exoarmor.modules.ExoModule;
import com.mechanica.exoarmor.modules.ExoParts;
import com.mechanica.exoarmor.modules.ExoUpgrade;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.MechanicaRegistries;
import com.mechanica.registry.ModBlockEntities;
import java.util.ArrayList;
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
 * A estacao: um espaco para a peca, nove para o material e o trabalho em andamento. Pede ao eixo o torque {@code P / ω} da
 * potencia que quer (ate 4 kW, no maximo 60 N·m) e conta como energia o {@code T ω} que o eixo de fato entregou. Cada etapa
 * tira o seu material antes de comecar; sem material ela espera, sem rotacao nao anda.
 */
public final class ExoStationBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(4.0).withFriction(new Friction(1.5, 0.05));
    public static final double MAX_POWER = 4_000.0;
    public static final double MAX_TORQUE = 60.0;
    private static final double START_OMEGA = 5.0;
    private static final int EVERY = 10;
    private static final double DT = EVERY / 20.0;
    public static final int PIECE = 0;
    public static final int MATERIALS = 9;

    public enum Kind { NONE, BUILD, UPGRADE, REPAIR, CALIBRATE }

    /** O que a estacao diz no painel. */
    public enum Status { IDLE, WORKING, NO_MATERIAL, NO_POWER, DONE, BLOCKED }

    private final SimpleContainer items = new SimpleContainer(1 + MATERIALS) {
        @Override
        public void setChanged() {
            super.setChanged();
            ExoStationBlockEntity.this.setChanged();
        }
    };
    private Kind kind = Kind.NONE;
    private ExoPiece piece = ExoPiece.HELMET;
    private ResourceLocation blueprint;
    private ExoStationWork work = ExoStationWork.START;
    private Status status = Status.IDLE;
    private double torque;
    private double watts;

    public ExoStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXO_STATION.get(), pos, state);
    }

    public SimpleContainer items() {
        return items;
    }

    public Kind kind() {
        return kind;
    }

    public ExoPiece piece() {
        return piece;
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

    public ResourceLocation blueprintId() {
        return blueprint;
    }

    /** As etapas do trabalho atual, ou vazio. */
    public List<ExoBlueprint.Stage> stages() {
        if (kind == Kind.REPAIR || kind == Kind.CALIBRATE) {
            ItemStack p = items.getItem(PIECE);
            return p.isEmpty() ? List.of() : List.of((kind == Kind.REPAIR ? ExoService.REPAIR : ExoService.CALIBRATE).stage(ExoStacks.gen(p)));
        }
        ExoBlueprint b = blueprint == null || level == null ? null : registry(level).get(blueprint);
        return b == null ? List.of() : b.stages();
    }

    public static Registry<ExoBlueprint> registry(Level level) {
        return level.registryAccess().registryOrThrow(MechanicaRegistries.EXO_STATION_KEY);
    }

    /** A fabricacao de uma peca de uma geracao a outra, ou nulo. */
    public static ResourceLocation find(Level level, ExoPiece piece, int to) {
        for (var e : registry(level).entrySet()) {
            if (e.getValue().piece() == piece && e.getValue().to() == to) {
                return e.getKey().location();
            }
        }
        return null;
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, ExoStationBlockEntity be) {
        if (level.getGameTime() % EVERY == 0) {
            double omega = Math.abs(be.shaftState().omega());
            be.deliver(be.torque * omega * DT); // o que o eixo deu com o torque pedido
            be.request(omega);
        }
    }

    /** Pede torque so enquanto ha etapa com material esperando energia. */
    private void request(double omega) {
        double now = kind != Kind.NONE && work.fed() ? Math.min(MAX_TORQUE, MAX_POWER / Math.max(START_OMEGA, omega)) : 0.0;
        if ((now == 0.0) != (torque == 0.0) || Math.abs(now - torque) > 0.05 * torque) {
            torque = now;
            setShaftLoad(load());
        }
    }

    /**
     * Entrega energia ao trabalho: se a etapa ainda nao tem material, tenta tirar do inventario; depois soma a energia e passa
     * de etapa. Publico para os testes no jogo darem energia sem esperar o eixo.
     */
    public void deliver(double joules) {
        watts = joules / DT;
        if (kind == Kind.NONE) {
            return;
        }
        List<ExoBlueprint.Stage> stages = stages();
        if (stages.isEmpty() || !pieceStillFits()) {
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

    /** A peca no espaco ainda e a do trabalho (ninguem trocou no meio). */
    private boolean pieceStillFits() {
        ItemStack p = items.getItem(PIECE);
        return switch (kind) {
            case BUILD -> p.isEmpty();
            case UPGRADE -> {
                ExoBlueprint b = blueprint == null ? null : registry(level).get(blueprint);
                yield b != null && piece(p) == b.piece() && ExoStacks.gen(p).level() == b.from();
            }
            case REPAIR, CALIBRATE -> piece(p) != null;
            case NONE -> true;
        };
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** Tira tudo ou nada. */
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
                if (s.is(it)) {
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
            if (items.getItem(i).is(it)) {
                n += items.getItem(i).getCount();
            }
        }
        return n;
    }

    private void finish() {
        ItemStack p = items.getItem(PIECE);
        switch (kind) {
            case BUILD -> items.setItem(PIECE, piece == ExoPiece.ARMS ? new ItemStack(ExoItems.ARMS.get()) : new ItemStack(switch (piece) {
                case HELMET -> ExoItems.HELMET.get();
                case CHESTPLATE -> ExoItems.CHESTPLATE.get();
                case LEGGINGS -> ExoItems.LEGGINGS.get();
                default -> ExoItems.BOOTS.get();
            }));
            case UPGRADE -> {
                ExoBlueprint b = registry(level).get(blueprint);
                ExoStacks.setGen(p, ExoGeneration.of(b.to()), false);
                ExoStacks.set(p, ExoCondition.NEW); // chapas e mecanismos novos
            }
            case REPAIR -> {
                ExoCondition c = ExoStacks.condition(p);
                ExoStacks.set(p, c.withIntegrity(c.integrity() + ExoService.AMOUNT));
            }
            case CALIBRATE -> {
                ExoCondition c = ExoStacks.condition(p);
                ExoStacks.set(p, c.withMechanism(c.mechanism() + ExoService.AMOUNT));
            }
            default -> {
            }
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

    public static ExoPiece piece(ItemStack s) {
        return s.getItem() instanceof ExoArmorItem a ? a.piece() : s.getItem() instanceof ExoArmsItem ? ExoPiece.ARMS : null;
    }

    // ------------------------------------------------------------------ pedidos do painel (ja no servidor)

    /** Comeca a construir uma peca MK-I; o espaco da peca precisa estar vazio. */
    public boolean build(ExoPiece which) {
        ResourceLocation id = find(level, which, 1);
        if (kind != Kind.NONE || id == null || !items.getItem(PIECE).isEmpty()) {
            return false;
        }
        kind = Kind.BUILD;
        piece = which;
        blueprint = id;
        work = ExoStationWork.START;
        status = Status.WORKING;
        deliver(0.0);
        return true;
    }

    /** Evolui a peca do espaco para a proxima geracao. */
    public boolean upgrade() {
        ItemStack p = items.getItem(PIECE);
        ExoPiece which = piece(p);
        ExoGeneration next = which == null ? null : ExoStacks.gen(p).next();
        ResourceLocation id = next == null ? null : find(level, which, next.level());
        if (kind != Kind.NONE || id == null) {
            return false;
        }
        kind = Kind.UPGRADE;
        piece = which;
        blueprint = id;
        work = ExoStationWork.START;
        status = Status.WORKING;
        deliver(0.0);
        return true;
    }

    public boolean service(ExoService what) {
        ItemStack p = items.getItem(PIECE);
        ExoCondition c = piece(p) == null ? null : ExoStacks.condition(p);
        if (kind != Kind.NONE || c == null || (what == ExoService.REPAIR ? c.integrity() : c.mechanism()) >= 1.0) {
            return false;
        }
        kind = what == ExoService.REPAIR ? Kind.REPAIR : Kind.CALIBRATE;
        piece = piece(p);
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

    /** Instala na peca do espaco todos os modulos e componentes do material que ela aceita. */
    public int installAll() {
        ItemStack p = items.getItem(PIECE);
        ExoPiece which = piece(p);
        if (which == null || kind != Kind.NONE) {
            return 0;
        }
        int done = 0;
        for (int i = 1; i <= MATERIALS; i++) {
            ItemStack s = items.getItem(i);
            while (s.getItem() instanceof ExoPartItem part && !s.isEmpty()) {
                ExoParts parts = ExoStacks.parts(p);
                ExoParts.Problem why = part.module() != null ? parts.check(which, ExoStacks.gen(p), part.module()) : parts.check(which, ExoStacks.gen(p), part.upgrade());
                if (why != null) {
                    break;
                }
                ExoStacks.setParts(p, part.module() != null ? parts.with(part.module()) : parts.with(part.upgrade()), false);
                s.shrink(1);
                done++;
            }
        }
        items.setChanged();
        return done;
    }

    /** Tira um modulo (codigo 0 a 9: posicao; 50+: componente) para o material; falso sem espaco. */
    public boolean remove(int code) {
        ItemStack p = items.getItem(PIECE);
        if (piece(p) == null || kind != Kind.NONE) {
            return false;
        }
        ExoParts parts = ExoStacks.parts(p);
        ExoParts.Removal r = code >= 50
                ? (code - 50 < ExoUpgrade.values().length ? parts.removeUpgrade(ExoUpgrade.values()[code - 50]) : null)
                : parts.removeModule(code);
        if (r == null) {
            return false;
        }
        ItemStack out = new ItemStack(r.module() != null ? ExoItems.module(r.module()) : ExoItems.upgrade(r.upgrade()));
        if (!fits(out)) {
            return false;
        }
        if (r.module() == ExoModule.STORAGE) {
            var held = p.get(net.minecraft.core.component.DataComponents.CONTAINER);
            if (held != null && held.nonEmptyItemsCopy().iterator().hasNext()) {
                return false; // esvazie o armazenamento primeiro
            }
        }
        ExoStacks.setParts(p, r.parts(), false);
        put(out);
        items.setChanged();
        return true;
    }

    private boolean fits(ItemStack out) {
        for (int i = 1; i <= MATERIALS; i++) {
            ItemStack s = items.getItem(i);
            if (s.isEmpty() || (ItemStack.isSameItemSameComponents(s, out) && s.getCount() < s.getMaxStackSize())) {
                return true;
            }
        }
        return false;
    }

    private void put(ItemStack out) {
        for (int i = 1; i <= MATERIALS; i++) {
            ItemStack s = items.getItem(i);
            if (ItemStack.isSameItemSameComponents(s, out) && s.getCount() < s.getMaxStackSize()) {
                s.grow(1);
                return;
            }
        }
        for (int i = 1; i <= MATERIALS; i++) {
            if (items.getItem(i).isEmpty()) {
                items.setItem(i, out);
                return;
            }
        }
    }

    /** O que falta de material para a etapa atual (para o painel). */
    public List<ExoBlueprint.Ingredient> missing() {
        List<ExoBlueprint.Ingredient> out = new ArrayList<>();
        List<ExoBlueprint.Stage> stages = stages();
        if (kind == Kind.NONE || work.fed() || stages.isEmpty() || work.stage() >= stages.size()) {
            return out;
        }
        for (ExoBlueprint.Ingredient in : stages.get(work.stage()).inputs()) {
            int have = count(item(in.item()));
            if (have < in.count()) {
                out.add(new ExoBlueprint.Ingredient(in.item(), in.count() - have));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ salvar

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        ContainerHelper.saveAllItems(tag, items.getItems(), registries);
        tag.putString("kind", kind.name());
        tag.putString("piece", piece.name());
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
        piece = parse(ExoPiece.class, tag.getString("piece"), ExoPiece.HELMET);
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
