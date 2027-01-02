package com.mechanica.structures.minecraft;

import net.minecraft.world.level.levelgen.Heightmap;
import java.util.Objects;
import java.util.Comparator;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import com.mechanica.Mechanica;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.config.ServerSettings;
import com.mechanica.data.backup.FileGuard;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.buoyancy.GasCell;
import com.mechanica.physics.buoyancy.Hull;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.registry.ModEntities;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.assembly.StructureAssembler;
import com.mechanica.structures.bearing.Mount;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.recovery.StructureRecovery;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import com.mechanica.structures.selection.StructureView;
import com.mechanica.structures.sync.PoseSender;
import com.mechanica.structures.sync.StepThrottle;
import com.mechanica.structures.sync.StructureReplica;
import com.mechanica.structures.vehicle.Ballast;
import com.mechanica.structures.vehicle.Articulation;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.structures.vehicle.HydraulicSpec;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.structures.vehicle.FrameLoad;
import com.mechanica.structures.vehicle.Instruments;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.structures.vehicle.TestKits;
import com.mechanica.structures.vehicle.Vehicle;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.VehicleKind;
import com.mechanica.structures.vehicle.VehicleState;
import com.mechanica.world.effect.Effects;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Dono das estruturas de um mundo no servidor: registro salvo, fisica e entidades que as representam. Usar so na thread do
 * servidor.
 */
public final class StructureManager {
    /** Inclinacao maxima aceita ao desmontar (rad, ~17 graus). */
    private static final double MAX_ALIGN_ANGLE = 0.3;
    /** Folga do chao ao desvirar (m). */
    private static final double RIGHTING_LIFT = 0.3;
    private static final Vector3dc NORTH = new Vector3d(0.0, 0.0, -1.0);
    private static final double TICK_SECONDS = 0.05;
    /** Sem noticias do piloto por este tempo (ticks), os comandos voltam ao neutro. */
    private static final int KEYS_TIMEOUT = 40;
    private static final int PANEL_INTERVAL = 4;
    /** Reenvio do movimento das pecas mesmo sem mudanca (ticks), para quem acabou de chegar. */
    private static final int MOTION_REFRESH = 20;
    private static final int STORES_INTERVAL = 20;
    private static final int STEAM_TICKS = 8;
    private static final int HORN_TICKS = 12;
    private static final double SHOWN_FLOOD = 0.02;
    /** Parte do casco cheia em que quem esta dentro ja nada. */
    private static final double SWAMPED = 0.5;
    /** Borda mais perto da agua que isto (m): aviso no painel. */
    private static final double LOW_RIM = 0.25;
    /** Peso com os tanques cheios, em relacao ao que o casco desloca, para um submarino descer com folga. */
    private static final double DIVING_MARGIN = 1.02;
    private static final double TRUNK_REACH = 10.0;
    /** A partir desta velocidade (m/s) o caminho a frente e pedido ao mundo, com tantos segundos de antecedencia. */
    private static final double FAST = 20.0;
    private static final double AHEAD_SECONDS = 4.0;
    private static final int AHEAD_TICKS = 10;
    /** Sem o mundo carregado a tantos segundos daqui, ele espera. */
    private static final double MARGIN_SECONDS = 0.3;
    private static final TicketType<ChunkPos> AHEAD = TicketType.create("mechanica_path", Comparator.comparingLong(ChunkPos::toLong), 60);
    /** O piloto automatico olha o terreno ate onde chega em tantos segundos, de tantos em tantos ticks. */
    private static final double FLOOR_SECONDS = 5.0;
    private static final int FLOOR_TICKS = 5;
    /** O kit de teste nao gasta nada (W). */
    private static final double KIT_SUPPLY = 1.0e12;
    private static final Map<ServerLevel, StructureManager> MANAGERS = new WeakHashMap<>();

    private static final class Active {
        final AssembledStructure<BlockSnapshot> structure;
        final RigidBody body;
        final BodyShape shape;
        final int bodyId;
        final BodyDrag drag;
        final PoseSender sender = new PoseSender();
        /** Massa so dos blocos; a do corpo pode incluir gas. */
        final MassProperties mass;
        final Cabin cabin;
        final VehicleStores stores;
        final SortedMap<GridPos, VehicleBlock> blocks;
        final VehicleMotions moving;
        final Hull hull;
        /** Nulo se esta solta. */
        MountedBody held;
        /** Ultimos valores enviados, um por peca de {@link #moving}. */
        float[] motions;
        /** Nulo sem piloto ou com o kit de teste, que nao tem blocos nem gasta nada. */
        VehicleBuilder.Built built;
        /** Hidrogenio que nao coube ou nao precisou entrar nos envelopes (kg). */
        double spareGas;
        /** Rodas, na ordem das do veiculo. */
        List<GridPos> wheels = List.of();
        /** Guardam a pressao do ar. */
        List<GridPos> compressors = List.of();
        /** Quem montou, ate sentar. */
        UUID boarding;
        StructureEntity entity;
        /** Nulo sem assento de piloto. */
        Vehicle vehicle;
        final VehicleCues cues = new VehicleCues();
        PilotKeys keys = PilotKeys.NONE;
        int keysAge;
        /** Velocidade no passo anterior (m/s). */
        double lastSpeed;
        long lastHorn;
        /** Havia piloto no ultimo passo calculado. */
        boolean manned;
        /** Parado, desligado e fora das contas neste tick. */
        boolean asleep;
        /** Velocidades guardadas enquanto espera o mundo carregar a frente; nulo se nao espera. */
        Vector3d[] waiting;
        VehicleTrunks trunks;
        VehicleBuckets buckets;
        /** Alguma cacamba quebrava um bloco no ultimo passo. */
        boolean digging;
        List<GridPos> reservoirs = List.of();
        /** Lanternas, e como estao. */
        final List<GridPos> tails;
        int glow;
        /** Os farois estao acesos: guardado para nao procura-los a cada tick. */
        boolean lit;
        /** Partes que se mexem, ou nulo: ver {@link Limbs}. */
        Limbs limbs;
        List<BodyShape> limbShapes = List.of();
        Articulation arms;

        Active(AssembledStructure<BlockSnapshot> structure, RigidBody body, BodyShape shape, int bodyId, Mount mount) {
            this.structure = structure;
            this.body = body;
            this.shape = shape;
            this.bodyId = bodyId;
            this.drag = new BodyDrag(VehicleBlocks.windyBlocks(structure), VehicleBlocks.slopedBlocks(structure));
            this.stores = new VehicleStores(structure);
            this.blocks = VehicleBlocks.partsOf(structure);
            this.tails = structure.parts().entrySet().stream().filter(e -> e.getValue().block().state().getBlock() instanceof TailLightBlock).map(Map.Entry::getKey).toList();
            this.glow = tails.isEmpty() ? 0 : structure.parts().get(tails.get(0)).block().state().getValue(TailLightBlock.GLOW);
            this.lit = structure.parts().values().stream().anyMatch(p -> p.block().state().getBlock() instanceof HeadlightBlock && p.block().state().getValue(HeadlightBlock.LIT));
            this.moving = new VehicleMotions(structure, blocks);
            this.motions = new float[moving.size()];
            this.mass = body.mass();
            this.cabin = VehicleBlocks.cabinOf(structure);
            this.hull = Hulls.of(structure, cabin.hasPilotSeat() ? cabin.axes() : null);
            this.held = mount == null ? null : new MountedBody(mount, body, bodyId, structure.parts().size());
            if (held == null && cabin.hasPilotSeat()) { // presa num mancal ou pistao, ninguem a pilota
                this.built = VehicleBuilder.build(blocks, DriveBlocks.of(structure), structure.parts().keySet(), mass, cabin.axes(), stores.gasKg());
                this.vehicle = new Vehicle(built.parts(), cabin.axes());
                this.spareGas = stores.gasKg() - gasInEnvelopes();
                this.wheels = blocks.entrySet().stream().filter(e -> e.getValue().kind() == VehicleBlock.Kind.WHEEL).map(Map.Entry::getKey).toList();
                for (int i = 0; i < wheels.size(); i++) {
                    CompoundTag tag = structure.parts().get(wheels.get(i)).block().data();
                    vehicle.setWear(i, VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.WEAR), VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.SPRING_WEAR), VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.DAMPER_WEAR));
                    vehicle.setBrakeWear(i, VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.BRAKE_WEAR));
                }
                vehicle.setParked(wheels.stream().anyMatch(p -> VehiclePartBlockEntity.read(structure.parts().get(p).block().data(), VehiclePartBlockEntity.PARKED) > 0.0));
                this.compressors = blocks.entrySet().stream().filter(e -> e.getValue().kind() == VehicleBlock.Kind.COMPRESSOR).map(Map.Entry::getKey).toList();
                vehicle.setPressure(compressors.stream().mapToDouble(p -> VehiclePartBlockEntity.read(structure.parts().get(p).block().data(), VehiclePartBlockEntity.AIR)).max().orElse(0.0));
                vehicle.setOil(built.oil());
                vehicle.setStrutPressure(struts().stream().mapToDouble(p -> VehiclePartBlockEntity.read(structure.parts().get(p).block().data(), VehiclePartBlockEntity.AIR)).max().orElse(0.0));
                this.reservoirs = blocks.entrySet().stream().filter(e -> e.getValue().spec() instanceof HydraulicSpec h && h.part() == HydraulicPart.RESERVOIR).map(Map.Entry::getKey).toList();
                vehicle.setTornAtStart(blocks.values().stream().anyMatch(VehicleBlock::torn));
                weigh();
            }
        }

        /** Rodas com suspensao a oleo. */
        List<GridPos> struts() {
            return wheels.stream().filter(p -> blocks.get(p).wheel().rig() != null && blocks.get(p).wheel().rig().kind() == SuspensionKind.HYDRAULIC).toList();
        }

        /** Corpo que leva um bloco. */
        RigidBody at(GridPos block) {
            return arms == null ? body : arms.body(limbs.limbOf(block));
        }

        Vector3d center(GridPos block) {
            Vector3d local = new Vector3d(block.x() + 0.5, block.y() + 0.5, block.z() + 0.5);
            return at(block).toWorld(local, local);
        }

        /** O veiculo se dobra: cada parte vira um corpo preso no principal. */
        void articulate(CollisionWorld world, Limbs found, List<BodyShape> shapes) {
            limbs = found;
            limbShapes = shapes;
            arms = VehicleLimbs.activate(structure, limbs, shapes, built, body, world, bodyId);
            vehicle.setLimbs(limbs, wheels.stream().mapToInt(limbs::limbOf).toArray(), limbs.joints().stream().anyMatch(j -> j.kind().steered()));
        }

        /** Quanto o peso dobra o chassi; so de quem anda no chao: um casco e uma asa seguram o proprio peso. */
        void weigh() {
            if (vehicle.kind() == VehicleKind.GROUND) {
                vehicle.setFrame(FrameLoad.of(FrameStrength.of(structure), vehicle, mass), FrameStrength.anyBent(structure));
            }
        }

        /** Faixas de asa que rasgaram no voo: os blocos delas ficam rasgados, e assim voltam ao mundo. @return quais mudaram */
        List<GridPos> tear() {
            List<GridPos> out = new ArrayList<>();
            for (int strip : vehicle.takeTorn()) {
                if (strip >= built.wingCells().size()) {
                    continue;
                }
                for (GridPos p : built.wingCells().get(strip)) {
                    AssembledStructure.Part<BlockSnapshot> part = structure.parts().get(p);
                    BlockSnapshot old = part == null ? null : part.block();
                    if (old != null && old.state().hasProperty(AirfoilBlock.TORN) && !old.state().getValue(AirfoilBlock.TORN)) {
                        structure.update(p, new BlockSnapshot(old.state().setValue(AirfoilBlock.TORN, true), old.data()));
                        out.add(p);
                    }
                }
            }
            return out;
        }

        /** O chassi nao aguentou: as pecas do pior corte entortam. @return quais mudaram */
        List<GridPos> bend() {
            List<GridPos> out = new ArrayList<>();
            for (GridPos p : vehicle.frame().weakest()) {
                BlockSnapshot old = structure.parts().get(p).block();
                if (old.state().getBlock() instanceof ChassisBlock && !old.state().getValue(ChassisBlock.BENT)) {
                    structure.update(p, new BlockSnapshot(old.state().setValue(ChassisBlock.BENT, true), old.data()));
                    out.add(p);
                }
            }
            weigh();
            return out;
        }

        double gasInEnvelopes() {
            return built == null || built.parts().aerostat() == null ? 0.0 : built.parts().aerostat().cells().stream().mapToDouble(GasCell::massKg).sum();
        }

        /** Guarda combustivel e gas nos blocos deles. */
        List<GridPos> saveStores() {
            if (arms != null) {
                VehicleLimbs.save(limbs, stores);
            }
            if (built != null) {
                Map<GridPos, Double> tires = new LinkedHashMap<>();
                Map<GridPos, Double> springs = new LinkedHashMap<>();
                Map<GridPos, Double> dampers = new LinkedHashMap<>();
                Map<GridPos, Double> brakes = new LinkedHashMap<>();
                Map<GridPos, Double> parked = new LinkedHashMap<>();
                for (int i = 0; i < wheels.size(); i++) {
                    tires.put(wheels.get(i), vehicle.wear(i));
                    springs.put(wheels.get(i), vehicle.springWear(i));
                    dampers.put(wheels.get(i), vehicle.damperWear(i));
                    brakes.put(wheels.get(i), vehicle.brakeWear(i));
                    parked.put(wheels.get(i), vehicle.parked() ? 1.0 : 0.0);
                }
                stores.write(VehiclePartBlockEntity.WEAR, tires);
                stores.write(VehiclePartBlockEntity.SPRING_WEAR, springs);
                stores.write(VehiclePartBlockEntity.DAMPER_WEAR, dampers);
                stores.write(VehiclePartBlockEntity.BRAKE_WEAR, brakes);
                stores.write(VehiclePartBlockEntity.PARKED, parked);
                Map<GridPos, Double> air = new LinkedHashMap<>();
                compressors.forEach(p -> air.put(p, vehicle.pressure()));
                struts().forEach(p -> air.put(p, vehicle.strutPressure()));
                stores.write(VehiclePartBlockEntity.AIR, air);
                Map<GridPos, Double> oil = new LinkedHashMap<>();
                Map<GridPos, Double> dirt = new LinkedHashMap<>();
                reservoirs.forEach(p -> {
                    oil.put(p, built.oil().liters(p) / HydraulicSpec.CAPACITY);
                    dirt.put(p, built.oil().dirt(p));
                });
                stores.write(VehiclePartBlockEntity.OIL, oil);
                stores.write(VehiclePartBlockEntity.DIRT, dirt);
            }
            return stores.save(built == null ? -1.0 : spareGas + gasInEnvelopes());
        }

        BodyState state() {
            if (arms != null) { // o registro guarda o corpo como se ele estivesse reto: o meio do peso muda com os bracos
                Vector3d center = body.toWorld(mass.center(), new Vector3d());
                return new BodyState(center, new Quaterniond(body.orientation()), body.velocityAt(center, new Vector3d()), new Vector3d(body.angularVelocity()));
            }
            return vehicle == null ? body.state() : vehicle.structureState(body);
        }
    }

    /** Resultado de desmontar; {@code result} e nulo se a estrutura esta inclinada demais. */
    public record Disassembly(StructureBody.Alignment alignment, DisassemblyResult result) {}

    private final ServerLevel level;
    private final StructureSavedData data;
    private final GlueData glue;
    private final Path file;
    private final LevelStructureWorld world;
    private final LevelTerrainView terrain;
    private final CollisionWorld collisions;
    private final TetherData tetherData;
    private final Tethers tethers;
    private final StepThrottle throttle = new StepThrottle();
    private final Map<UUID, Active> active = new LinkedHashMap<>();
    private final Hands hands = new Hands(this);
    /** Ticks de fisica ja calculados. As poses levam este numero: numa pausa por excesso de trabalho, quem ve so percebe um atraso. */
    private long steps;

    private StructureManager(ServerLevel level) {
        this.level = level;
        this.steps = level.getGameTime();
        this.file = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT))
                .resolve("data").resolve(StructureSavedData.NAME + ".dat");
        checkFile();
        this.data = level.getDataStorage().computeIfAbsent(StructureSavedData.factory(), StructureSavedData.NAME);
        this.glue = GlueData.get(level);
        this.world = new LevelStructureWorld(level, MaterialBlockMass.ofStructures(level.registryAccess()));
        this.terrain = new LevelTerrainView(level);
        this.collisions = new CollisionWorld(terrain);
        this.tetherData = TetherData.get(level);
        this.tethers = new Tethers(collisions, tetherData, id -> {
            Active a = active.get(id);
            return a == null ? null : new Tethers.Body(a.bodyId, a.body, a::center, a.structure.parts().keySet());
        });
        recover();
    }

    /** Antes de o jogo ler: um arquivo estragado viraria um registro vazio, e as estruturas sumiriam. */
    private void checkFile() {
        try {
            FileGuard.Outcome outcome = FileGuard.prepare(file);
            if (outcome == FileGuard.Outcome.RESTORED) {
                Mechanica.LOGGER.error("[mechanica] {} estava estragado; a ultima copia boa foi usada", file);
            } else if (outcome == FileGuard.Outcome.LOST) {
                Mechanica.LOGGER.error("[mechanica] {} estava estragado e nao ha copia; o original foi guardado ao lado", file);
            }
        } catch (IOException e) {
            Mechanica.LOGGER.error("[mechanica] Falha ao conferir {}", file, e);
        }
    }

    private void backup() {
        try {
            FileGuard.backup(file);
        } catch (IOException e) {
            Mechanica.LOGGER.warn("[mechanica] Falha ao copiar {}", file, e);
        }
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
                reglue(r, fixed.map(f -> f.structure().parts().keySet()).orElse(new TreeSet<>()));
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

    /** Depois de uma troca interrompida: a cola acompanha cada bloco para o lado em que ele ficou. */
    private void reglue(StructureRecord<BlockSnapshot> before, Set<GridPos> kept) {
        QuarterTurn turn = before.pending().turn();
        GridPos o = before.pending().origin();
        UnaryOperator<GridPos> place = local -> {
            GridPos p = turn.rotate(local);
            return new GridPos(p.x() + o.x(), p.y() + o.y(), p.z() + o.z());
        };
        kept.forEach(p -> glue.unglue(place.apply(p)));
        for (Bond b : before.structure().bonds()) {
            if (!kept.contains(b.pos()) && !kept.contains(b.pos().relative(b.face()))) {
                glue.add(List.of(new Bond(place.apply(b.pos()), turn.rotate(b.face()))));
            }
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
        Limbs limbs = r.mount() != null ? null : VehicleLimbs.of(r.structure(), VehicleBlocks.partsOf(r.structure()), VehicleBlocks.cabinOf(r.structure()));
        boolean bends = limbs != null && limbs.size() > 1;
        List<BodyShape> shapes = bends ? VehicleLimbs.shapes(r.structure(), limbs) : List.of();
        Active a = new Active(r.structure(), body, shape, collisions.add(body, bends ? shapes.get(0) : shape), r.mount());
        a.limbs = limbs;
        if (bends) {
            a.articulate(collisions, limbs, shapes);
        }
        UUID id = r.structure().id();
        a.trunks = new VehicleTrunks(a.structure, level.registryAccess(), (who, at) -> active.get(id) == a && who.level() == level
                && a.center(at).distance(who.getX(), who.getY(), who.getZ()) < TRUNK_REACH);
        a.buckets = new VehicleBuckets(a.structure, a.trunks, a::at);
        active.put(id, a);
        return a;
    }

    private void deactivate(UUID id) {
        Active a = active.remove(id);
        a.buckets.rest(level);
        if (a.arms != null) {
            a.arms.remove();
        }
        collisions.remove(a.bodyId);
        if (a.entity != null) {
            a.entity.discard();
        }
    }

    // ---------- operacoes ----------

    /** Seleciona e monta. Sem previa na tela, a selecao feita agora vale como a aprovada. */
    public AssemblyResult<BlockSnapshot> assemble(SelectionRequest wanted) {
        return assemble(glued(wanted), null);
    }

    /** Monta e prende num mancal ou pistao. O pedido vale como esta, sem mais cola. */
    AssemblyResult<BlockSnapshot> hold(SelectionRequest request, Mount mount) {
        return assemble(request, mount);
    }

    /** O que o bloco deste lugar segura, ou nulo. */
    MountedBody held(GridPos anchor) {
        for (Active a : active.values()) {
            if (a.held != null && a.held.mount().anchor().equals(anchor)) {
                return a.held;
            }
        }
        return null;
    }

    private AssemblyResult<BlockSnapshot> assemble(SelectionRequest request, Mount mount) {
        StructureSelection selection = StructureSelector.select(world, request);
        AssemblyResult<BlockSnapshot> result = StructureAssembler.assemble(world, request, selection);
        if (result.failure() != null) {
            Mechanica.LOGGER.error("[mechanica] Montagem {}: {}", result.status(), result.failure());
        }
        AssembledStructure<BlockSnapshot> s = result.structure();
        if (s != null) { // inclusive em PARTIAL: os blocos que nao voltaram ao mundo sao guardados
            s.parts().keySet().forEach(p -> glue.unglue(new GridPos(p.x() + request.seed().x(), p.y() + request.seed().y(), p.z() + request.seed().z())));
            RigidBody start = StructureBody.create(s, request.seed());
            StructureRecord<BlockSnapshot> r = new StructureRecord<>(s, start.state(), new StructureRecord.Pending(
                    StructureRecord.Exchange.TAKEN, request.seed(), QuarterTurn.NONE, StructureRecord.SAVES_TO_CONFIRM), mount);
            data.records.put(s.id(), r);
            flush();
            Hull hull = activate(r).hull;
            tethers.assembled(s.id(), request.seed(), s.parts().keySet());
            if (mount == null) {
                List<GridPos> left = new ArrayList<>();
                for (Set<GridPos> some : List.of(s.parts().keySet(), hull.dry())) {
                    some.forEach(p -> left.add(new GridPos(p.x() + request.seed().x(), p.y() + request.seed().y(), p.z() + request.seed().z())));
                }
                Hulls.fill(level, left);
            }
        }
        return result;
    }

    /** O mesmo pedido, com a cola que ha por perto. */
    SelectionRequest glued(SelectionRequest request) {
        return request.withBonds(glue.within(GridBox.around(request.seed(), request.limits().maxExtent())));
    }

    /** Onde os blocos ficariam se a estrutura fosse desmontada agora. */
    List<BlockPos> landing(UUID id) {
        Active a = active.get(id);
        double[] bent = a.arms == null ? null : a.arms.straighten();
        StructureBody.Alignment fit = StructureBody.align(a.body);
        if (bent != null) {
            a.arms.restore(bent);
        }
        return a.structure.parts().keySet().stream().map(fit.turn()::rotate)
                .map(p -> new BlockPos(p.x() + fit.origin().x(), p.y() + fit.origin().y(), p.z() + fit.origin().z())).toList();
    }

    /** Devolve ao mundo no encaixe mais proximo. */
    public Disassembly disassemble(UUID id) {
        Active a = active.get(id);
        if (a == null) {
            throw new IllegalArgumentException("Estrutura inexistente: " + id);
        }
        double[] bent = a.arms == null ? null : a.arms.straighten(); // so reto ele cabe na grade
        StructureBody.Alignment fit = StructureBody.align(a.body);
        if (fit.tiltRad() > MAX_ALIGN_ANGLE) {
            if (bent != null) {
                a.arms.restore(bent);
            }
            return new Disassembly(fit, null);
        }
        a.saveStores();
        AssembledStructure<BlockSnapshot> copy = StructureRecord.copyOf(a.structure);
        DisassemblyResult result = StructureAssembler.disassemble(world, a.structure, fit.origin(), fit.turn());
        if (result.failure() != null) {
            Mechanica.LOGGER.error("[mechanica] Desmontagem {}: {}", result.status(), result.failure());
        }
        glue.add(result.bonds());
        switch (result.status()) {
            case PLACED -> {
                MountBlockEntity holder = a.held == null ? null : a.held.holder(level);
                if (holder != null) {
                    holder.settled(a.held.mount());
                }
                Hulls.drain(level, a.hull.dry(), p -> {
                    GridPos q = fit.turn().rotate(p);
                    return new GridPos(q.x() + fit.origin().x(), q.y() + fit.origin().y(), q.z() + fit.origin().z());
                });
                tethers.placed(id, fit.origin(), fit.turn(), Set.of());
                deactivate(id);
                data.records.put(id, new StructureRecord<>(copy, a.body.state(), new StructureRecord.Pending(
                        StructureRecord.Exchange.PLACED, fit.origin(), fit.turn(), StructureRecord.SAVES_TO_CONFIRM), mountOf(a)));
                flush();
            }
            case PARTIAL -> {
                // a massa e a forma mudaram: recomeca com o que sobrou
                tethers.placed(id, fit.origin(), fit.turn(), Set.copyOf(a.structure.parts().keySet()));
                Vector3d corner = a.body.toWorld(new Vector3d(), new Vector3d());
                deactivate(id);
                RigidBody rest = new RigidBody(StructureBody.massOf(a.structure), a.body.state());
                Vector3d shift = corner.sub(rest.toWorld(new Vector3d(), new Vector3d()));
                var state = rest.state();
                StructureRecord<BlockSnapshot> r = new StructureRecord<>(a.structure, new BodyState(
                        shift.add(state.position()), state.orientation(), new Vector3d(), new Vector3d()), null, mountOf(a));
                data.records.put(id, r);
                flush();
                activate(r);
            }
            default -> {
                if (bent != null) {
                    a.arms.restore(bent);
                }
            }
        }
        return new Disassembly(fit, result);
    }

    private static Mount mountOf(Active a) {
        return a.held == null ? null : a.held.mount();
    }

    // ---------- ligacoes (cabos, barras, molas) ----------

    /** Onde uma ponta esta no mundo agora (meio do bloco), ou nulo se a estrutura nao esta montada. */
    public Vector3d worldOf(com.mechanica.structures.tether.Tether.End e) {
        if (e.inWorld()) {
            return new Vector3d(e.pos().x() + 0.5, e.pos().y() + 0.5, e.pos().z() + 0.5);
        }
        Active a = active.get(e.structure());
        return a == null || !a.structure.parts().containsKey(e.pos()) ? null : a.center(e.pos());
    }

    public java.util.List<com.mechanica.structures.tether.Tether> tethersAt(com.mechanica.structures.tether.Tether.End e) {
        return tetherData.all().stream().filter(t -> t.touches(e)).toList();
    }

    public java.util.List<com.mechanica.structures.tether.Tether> allTethers() {
        return tetherData.all();
    }

    public int tetherVersion() {
        return tetherData.version;
    }

    /**
     * Liga duas pontas com o comprimento de agora.
     *
     * @return a ligacao, ou nulo se longe demais, iguais ou uma ponta nao existe
     */
    public com.mechanica.structures.tether.Tether link(com.mechanica.structures.tether.TetherKind kind, com.mechanica.structures.tether.Tether.End a,
            com.mechanica.structures.tether.Tether.End b) {
        Vector3d pa = worldOf(a);
        Vector3d pb = worldOf(b);
        if (pa == null || pb == null || a.equals(b) || pa.distance(pb) > kind.maxLength()) {
            return null;
        }
        return link(kind, a, b, pa.distance(pb));
    }

    /** Liga com um comprimento dado (frouxo, se maior que a distancia). */
    public com.mechanica.structures.tether.Tether link(com.mechanica.structures.tether.TetherKind kind, com.mechanica.structures.tether.Tether.End a,
            com.mechanica.structures.tether.Tether.End b, double length) {
        com.mechanica.structures.tether.Tether t = new com.mechanica.structures.tether.Tether(UUID.randomUUID(), kind, a, b, Math.clamp(length, 0.5, kind.maxLength()));
        tetherData.put(t);
        return t;
    }

    /** Tira as ligacoes de uma ponta e diz quais eram. */
    public java.util.List<com.mechanica.structures.tether.Tether> unlink(com.mechanica.structures.tether.Tether.End e) {
        java.util.List<com.mechanica.structures.tether.Tether> gone = tethersAt(e);
        gone.forEach(t -> tetherData.remove(t.id()));
        return gone;
    }

    /** Clique com cabo, barra ou mola num bloco de um veiculo montado. @return se era um olhal ou guincho */
    public boolean tetherClick(UUID id, GridPos local, ServerPlayer player) {
        Active a = active.get(id);
        if (a == null || !(player.getMainHandItem().getItem() instanceof TetherItem)) {
            return false;
        }
        AssembledStructure.Part<BlockSnapshot> part = a.structure.parts().get(local);
        if (part == null || !TetherItem.holds(part.block().state(), ((TetherItem) player.getMainHandItem().getItem()).kind())) {
            return false;
        }
        TetherItem.click(level, player, player.getMainHandItem(), new com.mechanica.structures.tether.Tether.End(id, local));
        return true;
    }

    /** Diagnostico da vitrine: a tracao do veiculo desta entidade. */
    public String debugVehicle(net.minecraft.world.entity.Entity e) {
        for (Active a : active.values()) {
            if (a.entity == e) {
                StringBuilder sags = new StringBuilder();
                for (int i = 0; a.built != null && i < a.built.parts().wheels().size(); i++) {
                    sags.append(String.format(java.util.Locale.ROOT, "%.2f ", a.vehicle.sag(i)));
                }
                return a.vehicle == null ? "sem veiculo" : a.vehicle.debugDrive() + " installed=" + (a.built == null ? "sem built" : a.built.parts().installedWatts())
                        + " massa=" + Math.round(a.body.massKg()) + " centro=" + a.body.mass().center() + " afundado=" + collisions.terrainDepth(a.bodyId) + " sags=" + sags
                        + " v=" + a.body.velocity() + " toques=" + collisions.terrainPoints(a.bodyId).stream().map(p -> a.body.toLocal(p, new Vector3d()).toString(new java.text.DecimalFormat("0.0"))).toList();
            }
        }
        return "nao achei";
    }

    /** Diagnostico dos testes: juntas vivas e o corpo de cada ponta. */
    public String debugTethers() {
        StringBuilder b = new StringBuilder("juntas=" + collisions.joints().size());
        for (com.mechanica.physics.collision.Joint j : collisions.joints()) {
            b.append(" [len=").append(j.length()).append(" a=").append(j.bodyA()).append(" b=").append(j.bodyB()).append(" f=").append(j.force())
                    .append(" act=").append(collisions.activity(j.bodyB())).append("]");
        }
        active.values().forEach(a -> b.append(" corpo ").append(a.bodyId).append(" y=").append(a.body.position().y()).append(" vy=").append(a.body.velocity().y()));
        return b.toString();
    }

    /** Tracao de uma ligacao agora (N). */
    public double tension(UUID tether) {
        return tethers.force(tether);
    }

    /**
     * Guincho num bloco do mundo: enrola (omega positivo) ou solta os cabos presos nele.
     *
     * @return tracao somada dos cabos (N), para o eixo sentir
     */
    public double winch(GridPos at, double omega, double dt) {
        double pull = 0.0;
        com.mechanica.structures.tether.Tether.End here = com.mechanica.structures.tether.Tether.End.world(at);
        for (com.mechanica.structures.tether.Tether t : tethersAt(here)) {
            if (!t.kind().slack()) {
                continue;
            }
            double now = com.mechanica.structures.tether.Reel.wound(t.length(), omega, dt, t.kind().maxLength());
            if (Math.abs(now - t.length()) > 1.0e-6) {
                if ((long) (now * 10) != (long) (t.length() * 10)) { // reenvia aos jogadores a cada 10 cm
                    tetherData.put(t.withLength(now));
                } else {
                    tetherData.replace(t.withLength(now));
                }
            }
            pull += tethers.force(t.id());
        }
        return pull;
    }

    /** Cerca ou olhal do mundo que sumiu (quebrado por outro jeito): a ligacao cai. */
    private void checkWorldEnds() {
        if (level.getGameTime() % 20 != 0 || tetherData.tethers.isEmpty()) {
            return;
        }
        for (com.mechanica.structures.tether.Tether t : tetherData.all()) {
            for (com.mechanica.structures.tether.Tether.End e : java.util.List.of(t.a(), t.b())) {
                if (e.inWorld()) {
                    BlockPos p = LevelStructureView.toBlockPos(e.pos());
                    if (level.isLoaded(p) && !TetherItem.holds(level.getBlockState(p), t.kind())) {
                        tetherData.remove(t.id());
                        net.minecraft.world.Containers.dropItemStack(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new net.minecraft.world.item.ItemStack(TetherItem.item(t.kind())));
                        break;
                    }
                }
            }
        }
    }

    private int sentTethers = -1;
    private int tetherCountdown;
    private int shownStructures = -1;

    /** Reenvia quando algo muda, quando um veiculo aparece ou some, e a cada 5 s para quem acabou de entrar. */
    private void sendTethers() {
        checkWorldEnds();
        if (tetherData.tethers.isEmpty() && sentTethers == tetherData.version) {
            return;
        }
        tetherCountdown--;
        if (sentTethers != tetherData.version || shownStructures != active.size() || tetherCountdown <= 0) {
            sentTethers = tetherData.version;
            shownStructures = active.size();
            tetherCountdown = 100;
            TetherNetwork.send(level, tetherData.all(), id -> {
                Active a = active.get(id);
                return a == null || a.entity == null ? null : a.entity.getId();
            });
        }
    }

    /** Cabo arrebentou: estalo, o item cai onde ele estava preso. */
    private void snap(com.mechanica.structures.tether.Tether t) {
        Vector3d at = worldOf(t.a());
        if (at == null) {
            at = worldOf(t.b());
        }
        if (at == null) {
            return;
        }
        level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.CHAIN_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1.2F, 0.7F);
        net.minecraft.world.Containers.dropItemStack(level, at.x, at.y, at.z, new net.minecraft.world.item.ItemStack(TetherItem.item(t.kind())));
    }

    public Hands hands() {
        return hands;
    }

    /** Verdadeiro se o jogador esta neste mundo. */
    boolean sees(ServerPlayer player) {
        return player.level() == level;
    }

    /** O corpo de uma estrutura solta; nulo se ela nao existe ou esta presa num mancal ou pistao. */
    RigidBody loose(UUID id) {
        Active a = active.get(id);
        return a == null || a.held != null ? null : a.body;
    }

    /** A estrutura foi tocada: volta a ser calculada, se estava parada. */
    void wake(UUID id) {
        collisions.wake(active.get(id).bodyId);
    }

    /** Muda a velocidade (m/s), para testes. */
    public void push(UUID id, double x, double y, double z) {
        Active a = active.get(id);
        a.body.setVelocity(new Vector3d(a.body.velocity()).add(x, y, z));
        collisions.wake(a.bodyId);
    }

    /** Resultado de {@link #equip}. */
    public enum Equip {
        OK,
        NO_PILOT_SEAT,
        TOO_HEAVY
    }

    /** Poe pecas invisiveis de teste num veiculo. Nao sao salvas. */
    public Equip equip(UUID id, VehicleKind kind) {
        Active a = active.get(id);
        if (a.vehicle == null) {
            return Equip.NO_PILOT_SEAT;
        }
        if (a.mass.massKg() > TestKits.MAX_MASS_KG) {
            return Equip.TOO_HEAVY;
        }
        a.body.setMass(a.mass); // o kit anterior podia ter gas
        a.saveStores();
        a.built = null;
        if (a.arms != null) { // o kit nao se dobra
            a.arms.straighten();
        }
        a.vehicle = new Vehicle(TestKits.of(kind, a.mass, a.shape.bounds(), a.cabin.axes()), a.cabin.axes());
        collisions.wake(a.bodyId);
        return Equip.OK;
    }

    /** Senta quem montou assim que a estrutura aparecer. */
    void boardWhenReady(UUID id, ServerPlayer player) {
        active.get(id).boarding = player.getUUID();
    }

    /** Poe de pe uma estrutura tombada. Falso se ela nao esta tombada. @param pilot quem volta a sentar, ou nulo */
    boolean upright(UUID id, ServerPlayer pilot) {
        Active a = active.get(id);
        if (a.entity == null || a.held != null || StructureBody.align(a.body).tiltRad() <= MAX_ALIGN_ANGLE) {
            return false;
        }
        a.saveStores();
        RigidBody dry = new RigidBody(a.mass, a.state()); // sem o gas, como o registro guarda
        BodyState state = StructureBody.upright(dry, a.cabin.hasPilotSeat() ? a.cabin.axes().forward() : NORTH, a.shape.bounds().min().y(), a.entity.getBoundingBox().minY + RIGHTING_LIFT);
        StructureRecord<BlockSnapshot> r = data.records.get(id);
        r.setState(state);
        deactivate(id);
        activate(r).boarding = pilot == null ? null : pilot.getUUID();
        return true;
    }

    /** Potencia dos motores que o veiculo reconheceu (W); zero se nao e um veiculo. Para os testes no jogo. */
    public double installedWatts(UUID id) {
        Active a = active.get(id);
        return a == null || a.vehicle == null ? 0.0 : a.vehicle.parts().installedWatts();
    }

    /** Combustivel a bordo, de 0 a 1; NaN sem tanque nenhum. */
    public double fuelFraction(UUID id) {
        Active a = active.get(id);
        return a == null || a.stores == null ? Double.NaN : a.stores.fuelFraction();
    }

    public VehicleBuilder.Advice advice(UUID id) {
        Active a = active.get(id);
        VehicleBuilder.Advice joints = a.built == null ? VehicleBuilder.Advice.NONE : VehicleBuilder.joints(a.built, a.limbs, a.arms);
        if (joints != VehicleBuilder.Advice.NONE) {
            return joints;
        }
        double floats = a.hull.capacity() * Hulls.water();
        if (a.vehicle != null && a.vehicle.kind().floats() && a.mass.massKg() > floats) {
            return VehicleBuilder.Advice.SINKS;
        }
        if (a.vehicle != null && a.vehicle.kind() == VehicleKind.SUBMARINE) {
            if (!a.hull.enclosed()) {
                return VehicleBuilder.Advice.OPEN_HULL;
            }
            if (a.mass.massKg() + Ballast.CAPACITY * a.vehicle.parts().ballast().size() < DIVING_MARGIN * floats) {
                return VehicleBuilder.Advice.TOO_LIGHT;
            }
        }
        return a.vehicle == null ? VehicleBuilder.Advice.NONE : VehicleBuilder.advice(a.vehicle, a.mass, a.drag);
    }

    /** m/s; vazio se a estrutura nao existe. */
    Optional<Double> speed(UUID id) {
        return Optional.ofNullable(active.get(id)).map(a -> a.body.velocity().length());
    }

    /** Meio de um bloco montado, no mundo; nulo se ele nao existe. */
    public Vector3d where(UUID id, GridPos block) {
        Active a = active.get(id);
        return a == null ? null : a.center(block);
    }

    /** Angulo de cada articulacao (rad), da raiz para as pontas; vazio se ele nao se dobra. */
    public double[] bends(UUID id) {
        Active a = active.get(id);
        return a == null || a.arms == null ? new double[0] : IntStream.range(0, a.limbs.joints().size()).mapToDouble(a.limbs::angle).toArray();
    }

    StructureView view() {
        return world;
    }

    LevelStructureWorld world() {
        return world;
    }

    /** Abastece um motor de um veiculo montado. @return o que dizer ao jogador, ou nulo se nada mudou */
    public Component refuel(UUID id, GridPos engine, ItemStack stack, Player player) {
        Active a = active.get(id);
        if (a != null && a.reservoirs.contains(engine)) {
            double added = HydraulicBlock.pour(a.built.oil().liters(engine), stack, player);
            if (!Double.isNaN(added)) {
                a.built.oil().fill(engine, added);
                data.setDirty();
            }
            return HydraulicBlock.level(a.built.oil().liters(engine), a.built.oil().dirt(engine));
        }
        if (a == null || !a.stores.refuel(engine, stack, player)) {
            return null;
        }
        data.setDirty();
        return Component.translatable("vehicle.mechanica.refuelled", Math.round(100.0 * a.stores.fuelFraction(engine)));
    }

    /** O que o painel do piloto mostra agora. */
    public Instruments panel(UUID id) {
        Active a = active.get(id);
        Set<VehicleState.Warning> more = a.stores.warnings();
        if (a.hull.flooded() > SHOWN_FLOOD) {
            more.add(VehicleState.Warning.FLOODED);
        } else if (a.hull.afloat() && a.hull.freeboard() < LOW_RIM) {
            more.add(VehicleState.Warning.LOW_RIM);
        }
        return a.vehicle.instruments().withEngine(a.stores.fuelFraction(), a.stores.fuelMinutes(), a.stores.hottestCelsius(), a.stores.electric().charge(), a.stores.electric().minutes(), more);
    }

    /** Falso so se ha motor e nenhum tem com que girar. */
    boolean fuelled(UUID id) {
        Active a = active.get(id);
        return a == null || a.built == null || a.built.parts().installedWatts() == 0.0 || a.stores.availableWatts(TICK_SECONDS) > 0.0;
    }

    /** Verdadeiro se todos os motores sao eletricos. */
    boolean electricOnly(UUID id) {
        Active a = active.get(id);
        return a != null && a.stores.electric().hasMotors() && Double.isNaN(a.stores.fuelFraction());
    }

    /** Comandos do piloto; quem chama ja conferiu que e ele. */
    public void control(UUID id, PilotKeys keys, PilotActions actions) {
        Active a = active.get(id);
        if (a == null || a.vehicle == null) {
            return;
        }
        a.keys = keys;
        a.keysAge = 0;
        if (!keys.equals(PilotKeys.NONE) || !actions.equals(PilotActions.NONE)) {
            collisions.wake(a.bodyId);
        }
        if (actions.engine()) {
            a.vehicle.turnKey(a.built == null ? a.vehicle.parts().installedWatts() : a.stores.crankWatts());
        }
        if (actions.clutch()) {
            a.vehicle.toggleClutch();
        }
        a.vehicle.shift(actions.shift());
        if (actions.gear() && a.vehicle.toggleGear()) {
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.ADJUST, 1.0F, 0.6F);
        }
        if (actions.flaps()) {
            a.vehicle.nextFlaps();
        }
        if (actions.ride() && a.vehicle.nextRide()) {
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.STEAM, 0.7F, 1.0F);
        }
        if (actions.lock() && a.vehicle.toggleLock()) {
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.CLUTCH, 0.9F, 0.8F);
        }
        if (actions.park() && a.vehicle.togglePark()) {
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.ADJUST, 1.0F, a.vehicle.parked() ? 0.7F : 1.1F);
        }
        if (actions.autopilot() && a.entity != null && a.entity.pilot() instanceof ServerPlayer pilot) {
            pilot.displayClientMessage(autopilot(a), true);
        }
        if (actions.dump() && a.buckets.dump(level, from -> catcher(a, from))) {
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.ADJUST, 1.0F, 0.5F);
            data.setDirty();
        }
        if (actions.lights()) {
            switchLights(a);
        }
        if (actions.horn() && level.getGameTime() - a.lastHorn > HORN_TICKS && a.structure.parts().values().stream().anyMatch(p -> p.block().state().getBlock() instanceof HornBlock)) {
            a.lastHorn = level.getGameTime();
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.HORN, 1.0F, 1.0F);
        }
    }

    /** Porta-malas ou cacamba de um veiculo embaixo deste ponto; nulo se nenhum. */
    private SimpleContainer catcher(Active from, Vector3d point) {
        for (Active b : active.values()) {
            GridPos p = VehicleBuckets.under(b.structure, b::center, point, q -> b != from || !(b.structure.parts().get(q).block().state().getBlock() instanceof BucketBlock));
            if (p != null && b.structure.parts().get(p).block().data() != null) {
                collisions.wake(b.bodyId);
                return b.trunks.at(p);
            }
        }
        return null;
    }

    /** Liga o piloto automatico para o destino do computador de navegacao a bordo, ou desliga. @return o que dizer ao piloto */
    private Component autopilot(Active a) {
        if (a.vehicle.course() != null) {
            a.vehicle.setCourse(null);
            return Component.translatable("vehicle.mechanica.autopilot.stopped");
        }
        if (a.vehicle.kind() != VehicleKind.CRAFT) {
            return Component.translatable("vehicle.mechanica.autopilot.only_craft");
        }
        BlockPos target = a.structure.parts().values().stream().map(p -> NavigatorBlockEntity.target(p.block().state(), p.block().data(), level)).filter(Objects::nonNull).findFirst().orElse(null);
        if (target == null) {
            return Component.translatable("vehicle.mechanica.autopilot.no_target");
        }
        if (!a.vehicle.setCourse(new Vector3d(target.getX() + 0.5, target.getY(), target.getZ() + 0.5))) {
            return Component.translatable("vehicle.mechanica.warning.engine_off", Component.keybind("key.mechanica.engine"));
        }
        return Component.translatable("vehicle.mechanica.autopilot.started", target.getX(), target.getZ());
    }

    /** Ponto mais alto do chao entre a nave e o lugar aonde ela chega em alguns segundos; NaN se nada ali esta carregado. */
    private double floor(Active a) {
        double top = Double.NaN;
        Vector3dc p = a.body.position();
        Vector3dc v = a.body.velocity();
        double wide = 0.5 * Math.max(a.shape.bounds().max().x() - a.shape.bounds().min().x(), a.shape.bounds().max().z() - a.shape.bounds().min().z()) + 1.0;
        for (double t = 0.0; t <= FLOOR_SECONDS; t += 0.5) {
            for (int side = -1; side <= 1; side++) {
                double speed = Math.max(1.0, Math.hypot(v.x(), v.z()));
                int x = (int) Math.floor(p.x() + v.x() * t - v.z() / speed * side * wide);
                int z = (int) Math.floor(p.z() + v.z() * t + v.x() / speed * side * wide);
                if (level.hasChunk(x >> 4, z >> 4)) {
                    double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    top = Double.isNaN(top) ? y : Math.max(top, y);
                }
            }
        }
        return top;
    }

    /** Fortes quando ele freia, fracas com os farois. */
    private void tailLights(Active a) {
        if (a.tails.isEmpty()) {
            return;
        }
        int now = a.vehicle.running() && a.vehicle.braking() ? 2 : a.lit ? 1 : 0;
        if (now == a.glow) {
            return;
        }
        a.glow = now;
        a.tails.forEach(p -> a.structure.update(p, new BlockSnapshot(a.structure.parts().get(p).block().state().setValue(TailLightBlock.GLOW, now), a.structure.parts().get(p).block().data())));
        if (a.entity != null) {
            StructureNetwork.sendBlocks(a.entity, a.structure, a.tails);
        }
    }

    /** Todos juntos: se algum esta aceso, apagam. */
    private void switchLights(Active a) {
        List<GridPos> lamps = a.structure.parts().entrySet().stream().filter(e -> e.getValue().block().state().getBlock() instanceof HeadlightBlock).map(Map.Entry::getKey).toList();
        boolean on = lamps.stream().noneMatch(p -> a.structure.parts().get(p).block().state().getValue(HeadlightBlock.LIT));
        a.lit = on && !lamps.isEmpty();
        for (GridPos p : lamps) {
            BlockSnapshot old = a.structure.parts().get(p).block();
            a.structure.update(p, new BlockSnapshot(old.state().setValue(HeadlightBlock.LIT, on), old.data()));
        }
        if (a.entity != null && !lamps.isEmpty()) {
            StructureNetwork.sendBlocks(a.entity, a.structure, lamps);
            Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), ModSounds.BREAKER, 0.3F, 1.5F);
        }
        data.setDirty();
    }

    /** Abre o porta-malas de um corpo montado; quem chama ja conferiu alcance e dono. Falso se ali nao ha um. */
    public boolean openTrunk(UUID id, GridPos pos, ServerPlayer player) {
        Active a = active.get(id);
        if (a == null) {
            return false;
        }
        return a.trunks.open(pos, player);
    }

    /** Leva o jogador para o outro lado de uma escotilha montada; quem chama ja conferiu alcance e dono. Falso se ali nao ha uma. */
    public boolean passHatch(UUID id, GridPos pos, ServerPlayer player) {
        Active a = active.get(id);
        BlockState state = a == null ? null : a.structure.parts().get(pos).block().state();
        if (state == null || !(state.getBlock() instanceof HatchBlock)) {
            return false;
        }
        RigidBody its = a.at(pos);
        Vector3d from = its.toLocal(new Vector3d(player.getX(), player.getY() + 0.5 * player.getBbHeight(), player.getZ()), new Vector3d());
        HatchBlock.pass(player, state, pos, from, cell -> !a.structure.parts().containsKey(cell) || LevelTerrainView.shape(a.structure.parts().get(cell).block().state()).boxes().isEmpty(),
                p -> its.toWorld(new Vector3d(p), p));
        return true;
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
        backup();
    }

    void onLevelSaved() {
        if (!data.records.isEmpty()) {
            backup();
        }
        if (data.records.values().removeIf(StructureRecord::onWorldSaved) | !data.records.isEmpty()) {
            data.setDirty();
        }
    }

    void onBlockChanged(BlockPos pos) {
        if (level.getBlockState(pos).isAir()) {
            glue.unglue(LevelStructureView.toGridPos(pos)); // o bloco saiu dali
        }
        collisions.onTerrainChanged(LevelStructureView.toGridPos(pos));
    }

    // ---------- tick ----------

    void tick() {
        if (active.isEmpty()) {
            sendTethers();
            return;
        }
        ServerSettings settings = MechanicaConfig.serverSettings();
        List<UUID> returning = new ArrayList<>();
        if (throttle.ready(settings.tickBudgetMillis())) {
            long start = System.nanoTime();
            tethers.sync(); // antes do resto: um cabo que encurtou acorda o veiculo parado antes de ele ser deixado dormindo
            for (Map.Entry<UUID, Active> e : active.entrySet()) {
                Active a = e.getValue();
                if (a.held != null) {
                    if (!a.held.plan(level, collisions, TICK_SECONDS)) {
                        returning.add(e.getKey());
                    }
                    continue;
                }
                if (!clear(a)) {
                    continue;
                }
                if (parked(a) && collisions.leaveAsleep(a.bodyId)) {
                    a.asleep = true;
                    if (a.vehicle != null) {
                        a.stores.rest(TICK_SECONDS); // o motor ainda esfria
                    }
                    continue;
                }
                a.asleep = false;
                AirState air = AirState.still(a.body.position().y() - level.getSeaLevel(), 1.0);
                if (a.vehicle == null) {
                    a.body.applyGravity(1.0);
                } else {
                    drive(a, air);
                }
                a.drag.apply(a.body, air);
                a.hull.tick(a.body, terrain, Hulls.water(), TICK_SECONDS);
                if (a.entity != null) {
                    a.entity.setSwamped(a.hull.flooded() > SWAMPED);
                }
            }
            hands.pull();
            collisions.step(TICK_SECONDS);
            for (com.mechanica.structures.tether.Tether t : tethers.afterStep()) {
                snap(t);
            }
            sendTethers();
            steps++;
            active.values().stream().filter(a -> a.waiting != null).forEach(a -> {
                a.body.setVelocity(a.waiting[0]);
                a.body.setAngularVelocity(a.waiting[1]);
                a.waiting = null;
            });
            active.values().stream().filter(a -> a.held != null).forEach(a -> a.held.finish());
            throttle.spent((System.nanoTime() - start) / 1.0e6, settings.tickBudgetMillis());
        }
        returning.forEach(this::letGo);
        long time = level.getGameTime();
        for (Map.Entry<UUID, Active> e : active.entrySet()) {
            Active a = e.getValue();
            BodyState state = a.state();
            data.records.get(e.getKey()).setState(state);
            if (time % STORES_INTERVAL == 0) {
                List<GridPos> changed = a.saveStores();
                if (a.entity != null && !changed.isEmpty()) {
                    StructureNetwork.sendBlocks(a.entity, a.structure, changed);
                }
            }
            represent(e.getKey(), a);
            if (a.entity != null) {
                a.entity.moveTo(state);
                if (a.sender.shouldSend(steps, state)) {
                    StructureNetwork.sendPose(a.entity, steps, state);
                }
                if (time % PANEL_INTERVAL == 0 && a.vehicle != null && a.vehicle.instruments() != null) {
                    StructureNetwork.sendPanel(a.entity, panel(a.structure.id()));
                }
                if ((time % (a.asleep ? MOTION_REFRESH : PANEL_INTERVAL) == 0 || a.arms != null && !a.limbs.still()) && !a.moving.isEmpty()) {
                    float[] now = a.moving.read(a.built, a.vehicle, a.body, a.stores.generatorShafts(), a.arms == null ? null : a.limbs);
                    if (time % MOTION_REFRESH == 0 || !Arrays.equals(now, a.motions)) {
                        a.motions = now;
                        StructureNetwork.sendMotions(a.entity, now);
                    }
                }
            }
        }
        data.setDirty();
    }

    /**
     * Depressa, o veiculo passaria do que o mundo ja carregou. Pede o caminho com antecedencia e, se ele ainda nao chegou, para no ar por
     * um instante, com a velocidade guardada. Falso se este passo deve esperar.
     */
    private boolean clear(Active a) {
        Vector3dc v = a.body.velocity();
        Vector3dc p = a.body.position();
        if (Math.hypot(v.x(), v.z()) < FAST) {
            return true;
        }
        if (a.entity != null && a.entity.pilot() != null && level.getGameTime() % AHEAD_TICKS == 0) {
            for (double t = AHEAD_SECONDS; t > 0.0; t -= 1.0) {
                ChunkPos at = new ChunkPos(BlockPos.containing(p.x() + v.x() * t, 0.0, p.z() + v.z() * t));
                level.getChunkSource().addRegionTicket(AHEAD, at, 2, at);
            }
        }
        if (level.hasChunk((int) Math.floor(p.x() + v.x() * MARGIN_SECONDS) >> 4, (int) Math.floor(p.z() + v.z() * MARGIN_SECONDS) >> 4)) {
            return true;
        }
        a.waiting = new Vector3d[] {new Vector3d(v), new Vector3d(a.body.angularVelocity())};
        a.body.setVelocity(new Vector3d());
        a.body.setAngularVelocity(new Vector3d());
        return false;
    }

    /** Uma estrutura presa volta a ser blocos. Se o lugar esta ocupado continua presa ou, sem quem a segure, solta no mundo. */
    private void letGo(UUID id) {
        active.get(id).held.snap();
        if (disassemble(id).result().status() == DisassemblyResult.Status.PLACED) {
            return;
        }
        Active a = active.get(id); // outro, se so parte coube
        if (a.held.holder(level) != null) {
            a.held.refuse();
            return;
        }
        a.held = null;
        if (a.entity != null) {
            a.entity.setAnchor(null);
        }
        a.body.setDriven(false);
        data.records.get(id).release();
        collisions.wake(a.bodyId);
    }

    /** Nada nele muda sozinho: desligado, no seco, e ninguem mexe nos comandos nem o empurra. */
    private boolean parked(Active a) {
        if (a.hull.afloat() || a.hull.flooded() > 0.0 || hands.hold(a.structure.id())) {
            return false;
        }
        return a.vehicle == null || !a.vehicle.running() && !a.vehicle.cranking() && a.keys.equals(PilotKeys.NONE) && a.vehicle.parts().aerostat() == null && a.vehicle.instruments() != null && (a.arms == null || a.limbs.still())
                && a.manned == manned(a);
    }

    private static boolean manned(Active a) {
        return a.entity != null && !a.entity.isRemoved() && a.entity.pilot() != null;
    }

    private void drive(Active a, AirState air) {
        boolean manned = manned(a);
        a.manned = manned;
        if (!manned || ++a.keysAge > KEYS_TIMEOUT) {
            a.keys = PilotKeys.NONE;
        }
        a.vehicle.setWater(Hulls.water());
        a.vehicle.setAround(new Ballast.Water(a.hull.lift(), a.hull.middle(), a.hull.submerged()));
        a.stores.setAir(!a.hull.submerged());
        a.vehicle.setPushed(hands.hold(a.structure.id()));
        if (a.vehicle.course() != null && level.getGameTime() % FLOOR_TICKS == 0) {
            a.vehicle.setFloor(floor(a));
        }
        double supply = a.built == null ? KIT_SUPPLY : a.stores.availableWatts(TICK_SECONDS);
        if (a.arms != null && a.built != null) {
            double watts = a.arms.tick(a.keys, a.vehicle.steering(), a.vehicle.running(), supply, TICK_SECONDS);
            a.vehicle.setArms(watts, a.arms.overloaded(), a.arms.blocked() && !a.digging);
            a.vehicle.pose();
        }
        a.vehicle.tick(a.body, manned ? a.keys : null, supply, air, level.getSeaLevel(), collisions.terrain(), TICK_SECONDS);
        if (!a.buckets.isEmpty()) {
            dig(a, manned);
        }
        tailLights(a);
        a.cues.listen(level, a.body.position(), a.vehicle, a.built != null && a.built.parts().installedWatts() > 0.0, supply > 0.0, a.stores.crankWatts() == 0.0 && a.stores.electric().hasMotors());
        if (a.vehicle.running()) {
            if (a.built != null) {
                a.stores.work(1000.0 * a.vehicle.instruments().powerKilowatts(), braking(a), TICK_SECONDS);
                if (level.getGameTime() % STEAM_TICKS == 0) {
                    a.stores.hotEngines().forEach(p -> steam(a, p));
                }
            }
            collisions.wake(a.bodyId); // parado no ar ou no chao, ainda precisa responder aos comandos
        } else {
            a.stores.rest(TICK_SECONDS);
        }
        a.lastSpeed = a.body.velocity().length();
        if (a.built != null) {
            List<GridPos> torn = a.tear();
            if (a.entity != null && !torn.isEmpty()) {
                StructureNetwork.sendBlocks(a.entity, a.structure, torn);
                Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), () -> SoundEvents.ANVIL_LAND, 0.9F, 0.5F);
            }
        }
        if (a.vehicle.frameGivesWay()) {
            List<GridPos> bent = a.bend();
            if (a.entity != null && !bent.isEmpty()) {
                StructureNetwork.sendBlocks(a.entity, a.structure, bent);
                Effects.play(level, new Vec3(a.body.position().x(), a.body.position().y(), a.body.position().z()), () -> SoundEvents.ANVIL_LAND, 0.7F, 0.6F);
            }
        }
    }

    private void dig(Active a, boolean manned) {
        if (manned && a.vehicle.running() && a.entity.pilot() instanceof Player pilot) {
            boolean ground = a.vehicle.kind() == VehicleKind.GROUND;
            Vector3d drive = ground ? a.body.orientation().transform(new Vector3d(a.vehicle.axes().forward())).mul(a.keys.forward()) : new Vector3d();
            a.digging = a.buckets.dig(level, pilot, drive, a.arms, a.limbs, TICK_SECONDS);
        } else {
            a.digging = false;
            a.buckets.rest(level);
        }
        List<GridPos> changed = a.buckets.weigh(level.getGameTime(), a.arms, a.limbs);
        if (a.entity != null && !changed.isEmpty()) {
            StructureNetwork.sendBlocks(a.entity, a.structure, changed);
        }
    }

    /** Energia que os freios tiraram do veiculo desde o passo anterior (W). */
    private static double braking(Active a) {
        double speed = a.body.velocity().length();
        return a.vehicle.braking() && a.vehicle.grounded() ? Math.max(0.0, 0.5 * a.body.massKg() * (a.lastSpeed * a.lastSpeed - speed * speed) / TICK_SECONDS) : 0.0;
    }

    /** Vapor em cima de um motor quente demais. */
    private void steam(Active a, GridPos engine) {
        Vector3d at = a.at(engine).toWorld(new Vector3d(engine.x() + 0.5, engine.y() + 1.0, engine.z() + 0.5), new Vector3d());
        Effects.steam(level, new Vec3(at.x, at.y, at.z), 2);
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
        entity.setAnchor(a.held == null ? null : LevelStructureView.toBlockPos(a.held.mount().anchor()));
        entity.setCabin(a.cabin);
        entity.setCores(VehicleBlocks.coresOf(a.structure));
        entity.setHold(a.hull.dry());
        entity.setReplica(new StructureReplica(a.shape, a.mass, a.state(), a.limbs, a.limbShapes));
        if (level.addFreshEntity(entity)) {
            a.entity = entity;
            if (a.boarding != null && level.getPlayerByUUID(a.boarding) instanceof ServerPlayer pilot) {
                entity.sit(pilot, a.cabin.pilot());
            }
            a.boarding = null;
        }
    }

    /** Muda uma vez por tick em que a fisica andou. */
    public long steps() {
        return steps;
    }

    Optional<StructureRecord<BlockSnapshot>> record(UUID id) {
        return Optional.ofNullable(data.records.get(id));
    }
}
