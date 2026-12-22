package com.mechanica.structures.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.config.ServerSettings;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.registry.ModEntities;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.assembly.StructureAssembler;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.recovery.StructureRecovery;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import com.mechanica.structures.sync.PoseSender;
import com.mechanica.structures.sync.StepThrottle;
import com.mechanica.structures.sync.StructureReplica;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;

/**
 * Dono das estruturas de um mundo no servidor: registro salvo, fisica e entidades que as representam. Usar so na thread do
 * servidor.
 */
public final class StructureManager {
    /** Inclinacao maxima aceita ao desmontar (rad, ~17 graus). */
    private static final double MAX_ALIGN_ANGLE = 0.3;
    private static final double TICK_SECONDS = 0.05;
    private static final Map<ServerLevel, StructureManager> MANAGERS = new WeakHashMap<>();

    private static final class Active {
        final AssembledStructure<BlockSnapshot> structure;
        final RigidBody body;
        final BodyShape shape;
        final int bodyId;
        final PoseSender sender = new PoseSender();
        StructureEntity entity;

        Active(AssembledStructure<BlockSnapshot> structure, RigidBody body, BodyShape shape, int bodyId) {
            this.structure = structure;
            this.body = body;
            this.shape = shape;
            this.bodyId = bodyId;
        }
    }

    /** Resultado de desmontar; {@code result} e nulo se a estrutura esta inclinada demais. */
    public record Disassembly(StructureBody.Alignment alignment, DisassemblyResult result) {}

    private final ServerLevel level;
    private final StructureSavedData data;
    private final LevelStructureWorld world;
    private final CollisionWorld collisions;
    private final StepThrottle throttle = new StepThrottle();
    private final Map<UUID, Active> active = new LinkedHashMap<>();

    private StructureManager(ServerLevel level) {
        this.level = level;
        this.data = level.getDataStorage().computeIfAbsent(StructureSavedData.factory(), StructureSavedData.NAME);
        this.world = new LevelStructureWorld(level, new MaterialBlockMass(level.registryAccess()));
        this.collisions = new CollisionWorld(new LevelTerrainView(level));
        recover();
    }

    /** Cria na primeira vez, o que tambem recupera trocas interrompidas; chamar com o mundo ja carregado. */
    public static StructureManager get(ServerLevel level) {
        return MANAGERS.computeIfAbsent(level, StructureManager::new);
    }

    /** O gerente do mundo se ja existir, sem cria-lo. */
    static Optional<StructureManager> existing(ServerLevel level) {
        return Optional.ofNullable(MANAGERS.get(level));
    }

    static void forget(ServerLevel level) {
        MANAGERS.remove(level);
    }

    private void recover() {
        for (StructureRecord<BlockSnapshot> r : List.copyOf(data.records.values())) {
            UUID id = r.structure().id();
            if (r.pending() != null) {
                loadChunks(r);
                Optional<StructureRecord<BlockSnapshot>> fixed = StructureRecovery.recover(world, r);
                Mechanica.LOGGER.info("[mechanica] Estrutura {} tinha troca pendente ({}): {} de {} blocos ficam com ela", id,
                        r.pending().exchange(), fixed.map(f -> f.structure().parts().size()).orElse(0), r.structure().parts().size());
                data.setDirty();
                if (fixed.isEmpty()) {
                    data.records.remove(id);
                    continue;
                }
                r = fixed.get();
                data.records.put(id, r);
            }
            activate(r);
        }
    }

    private void loadChunks(StructureRecord<BlockSnapshot> r) {
        Set<Long> done = new HashSet<>();
        for (GridPos local : r.structure().parts().keySet()) {
            GridPos p = r.pending().turn().rotate(local);
            int x = (p.x() + r.pending().origin().x()) >> 4;
            int z = (p.z() + r.pending().origin().z()) >> 4;
            if (done.add(((long) x << 32) ^ (z & 0xFFFFFFFFL))) {
                level.getChunk(x, z);
            }
        }
    }

    private Active activate(StructureRecord<BlockSnapshot> r) {
        MassProperties mass = StructureBody.massOf(r.structure());
        RigidBody body = new RigidBody(mass, r.state());
        BodyShape shape = LevelTerrainView.shapeOf(r.structure());
        Active a = new Active(r.structure(), body, shape, collisions.add(body, shape));
        active.put(r.structure().id(), a);
        return a;
    }

    private void deactivate(UUID id) {
        Active a = active.remove(id);
        collisions.remove(a.bodyId);
        if (a.entity != null) {
            a.entity.discard();
        }
    }

    // ---------- operacoes ----------

    /** Seleciona e monta. Sem previa na tela, a selecao feita agora vale como a aprovada. */
    public AssemblyResult<BlockSnapshot> assemble(SelectionRequest request) {
        StructureSelection selection = StructureSelector.select(world, request);
        AssemblyResult<BlockSnapshot> result = StructureAssembler.assemble(world, request, selection);
        if (result.failure() != null) {
            Mechanica.LOGGER.error("[mechanica] Montagem {}: {}", result.status(), result.failure());
        }
        AssembledStructure<BlockSnapshot> s = result.structure();
        if (s != null) { // inclusive em PARTIAL: os blocos que nao voltaram ao mundo sao guardados
            RigidBody start = StructureBody.create(s, request.seed());
            StructureRecord<BlockSnapshot> r = new StructureRecord<>(s, start.state(), new StructureRecord.Pending(
                    StructureRecord.Exchange.TAKEN, request.seed(), QuarterTurn.NONE, StructureRecord.SAVES_TO_CONFIRM));
            data.records.put(s.id(), r);
            flush();
            activate(r);
        }
        return result;
    }

    /** Devolve ao mundo no encaixe mais proximo. */
    public Disassembly disassemble(UUID id) {
        Active a = active.get(id);
        if (a == null) {
            throw new IllegalArgumentException("Estrutura inexistente: " + id);
        }
        StructureBody.Alignment fit = StructureBody.align(a.body);
        if (fit.angleErrorRad() > MAX_ALIGN_ANGLE) {
            return new Disassembly(fit, null);
        }
        AssembledStructure<BlockSnapshot> copy = StructureRecord.copyOf(a.structure);
        DisassemblyResult result = StructureAssembler.disassemble(world, a.structure, fit.origin(), fit.turn());
        if (result.failure() != null) {
            Mechanica.LOGGER.error("[mechanica] Desmontagem {}: {}", result.status(), result.failure());
        }
        switch (result.status()) {
            case PLACED -> {
                deactivate(id);
                data.records.put(id, new StructureRecord<>(copy, a.body.state(), new StructureRecord.Pending(
                        StructureRecord.Exchange.PLACED, fit.origin(), fit.turn(), StructureRecord.SAVES_TO_CONFIRM)));
                flush();
            }
            case PARTIAL -> {
                // a massa e a forma mudaram: recomeca com o que sobrou
                Vector3d corner = a.body.toWorld(new Vector3d(), new Vector3d());
                deactivate(id);
                RigidBody rest = new RigidBody(StructureBody.massOf(a.structure), a.body.state());
                Vector3d shift = corner.sub(rest.toWorld(new Vector3d(), new Vector3d()));
                var state = rest.state();
                StructureRecord<BlockSnapshot> r = new StructureRecord<>(a.structure, new com.mechanica.physics.body.BodyState(
                        shift.add(state.position()), state.orientation(), new Vector3d(), new Vector3d()), null);
                data.records.put(id, r);
                flush();
                activate(r);
            }
            default -> { }
        }
        return new Disassembly(fit, result);
    }

    /** Muda a velocidade (m/s), para testes. */
    public void push(UUID id, double x, double y, double z) {
        Active a = active.get(id);
        a.body.setVelocity(new Vector3d(a.body.velocity()).add(x, y, z));
        collisions.wake(a.bodyId);
    }

    /** Estrutura mais proxima do ponto, ate {@code range} metros do centro dela. */
    public Optional<UUID> nearest(double x, double y, double z, double range) {
        UUID best = null;
        double distance = range;
        for (Map.Entry<UUID, Active> e : active.entrySet()) {
            double d = e.getValue().body.position().distance(new Vector3d(x, y, z));
            if (d <= distance) {
                distance = d;
                best = e.getKey();
            }
        }
        return Optional.ofNullable(best);
    }

    public Map<UUID, StructureRecord<BlockSnapshot>> records() {
        Map<UUID, StructureRecord<BlockSnapshot>> owned = new LinkedHashMap<>(data.records);
        owned.values().removeIf(r -> !r.owned());
        return owned;
    }

    /** Grava o registro na hora: a queda mais provavel de perder blocos e a que vem logo apos a troca. */
    private void flush() {
        data.setDirty();
        level.getDataStorage().save();
    }

    void onLevelSaved() {
        if (data.records.values().removeIf(StructureRecord::onWorldSaved) | !data.records.isEmpty()) {
            data.setDirty();
        }
    }

    void onBlockChanged(BlockPos pos) {
        collisions.onTerrainChanged(LevelStructureView.toGridPos(pos));
    }

    // ---------- tick ----------

    void tick() {
        if (active.isEmpty()) {
            return;
        }
        ServerSettings settings = MechanicaConfig.serverSettings();
        if (throttle.ready(settings.tickBudgetMillis())) {
            long start = System.nanoTime();
            for (Active a : active.values()) {
                a.body.applyGravity(1.0);
            }
            collisions.step(TICK_SECONDS);
            throttle.spent((System.nanoTime() - start) / 1.0e6, settings.tickBudgetMillis());
        }
        long time = level.getGameTime();
        for (Map.Entry<UUID, Active> e : active.entrySet()) {
            Active a = e.getValue();
            var state = a.body.state();
            data.records.get(e.getKey()).setState(state);
            represent(e.getKey(), a);
            if (a.entity != null) {
                a.entity.moveTo(state);
                if (a.sender.shouldSend(time, state)) {
                    StructureNetwork.sendPose(a.entity, time, state);
                }
            }
        }
        data.setDirty();
    }

    /** Garante a entidade enquanto o lugar estiver carregado; o jogo a descarta junto com o chunk. */
    private void represent(UUID id, Active a) {
        if (a.entity != null && !a.entity.isRemoved()) {
            return;
        }
        a.entity = null;
        var p = a.body.position();
        if (!level.isLoaded(BlockPos.containing(p.x(), p.y(), p.z()))) {
            return;
        }
        StructureEntity entity = new StructureEntity(ModEntities.STRUCTURE.get(), level);
        entity.setStructureId(id);
        entity.setReplica(new StructureReplica(a.shape, a.body.mass(), a.body.state()));
        if (level.addFreshEntity(entity)) {
            a.entity = entity;
        }
    }

    Optional<StructureRecord<BlockSnapshot>> record(UUID id) {
        return Optional.ofNullable(data.records.get(id));
    }
}
