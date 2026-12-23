package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.Owner;
import com.mechanica.industrial.heavy.ArmPose;
import com.mechanica.industrial.heavy.ArmProgram;
import com.mechanica.industrial.heavy.HeavySpecs;
import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.industrial.machine.MachineStep;
import com.mechanica.industrial.machine.ShaftMachine;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.ModMachineCategories;
import com.mojang.authlib.GameProfile;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Maquina de eixo com um braco. A pose vem do trabalho ja feito, e o cliente so a acompanha. */
public abstract class ArmMachineBlockEntity extends MachineBlockEntity {
    private static final double INERTIA = 20.0;
    private static final Friction BEARINGS = new Friction(4.0, 0.05);
    private static final int POSE_INTERVAL = 2;
    private static final String POSE = "pose";
    private static final String SHOWN = "shown";

    private final MachineSpec spec;
    private final ArmProgram program;
    private ShaftMachine machine;
    private LoadProfile applied;
    private ArmPose sent;
    // cliente: vai da pose anterior a ultima recebida
    private ArmPose before;
    private ArmPose target;
    private long since;

    protected ArmMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, MachineSpec spec, int slots) {
        super(type, pos, state, slots);
        this.spec = spec;
        this.program = createProgram();
        this.machine = new ShaftMachine(spec, HeavySpecs.RATED_OMEGA, MachineStatus.fresh(settings().ambientTemperatureKelvin()));
        this.before = program.pose();
        this.target = before;
    }

    /** Chamado no construtor: nao usar campos da subclasse, so guardar referencias a ela. */
    protected abstract ArmProgram createProgram();

    /** Antes do tick: olhar o mundo em volta. */
    protected abstract void survey(ServerLevel server);

    /** O que o cliente precisa para desenhar, alem da pose. */
    protected abstract void writeShown(CompoundTag tag);

    protected abstract void readShown(CompoundTag tag, HolderLookup.Provider registries);

    protected final ArmProgram program() {
        return program;
    }

    // ---------- maquina ----------

    @Override
    protected Machine machine() {
        return machine.machine();
    }

    /** O passo em andamento recomeca da pose salva, sem o progresso dele. */
    @Override
    protected void restore(MachineStatus s) {
        machine = new ShaftMachine(spec, HeavySpecs.RATED_OMEGA, new MachineStatus(s.on(), s.throttle(), s.kelvin(), s.tripped(), "", 0.0, s.wear(), s.totals()));
    }

    @Override
    protected NodeSpec nodeSpec() {
        applied = null;
        return NodeSpec.passive().withInertia(INERTIA).withFriction(BEARINGS);
    }

    @Override
    protected void run(ServerLevel server) {
        survey(server);
        MachineStep step = machine.tick(program, shaftState(), settings().ambientTemperatureKelvin(), settings().difficulty().wearMultiplier(), TICK_SECONDS);
        program.follow(step.progress());
        setState(step.state(), step.issue());
        if (!Objects.equals(machine.load(), applied)) {
            applied = machine.load();
            LevelShafts.get(server).setLoad(worldPosition, applied);
        }
        if (step.usedJoules() > 0.0) {
            saveLater();
        }
        ArmPose now = program.pose();
        if (server.getGameTime() % POSE_INTERVAL == 0 && !now.equals(sent)) {
            sent = now;
            ArmNetwork.send(server, worldPosition, now);
        }
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.HEAVY.get();
    }

    /** Quem responde pelo que a maquina quebra e coloca: o dono dela, para valerem as protecoes de terreno. */
    protected final ServerPlayer operator(ServerLevel server) {
        Owner owner = owner();
        return owner == null ? FakePlayerFactory.getMinecraft(server) : FakePlayerFactory.get(server, new GameProfile(owner.id(), owner.name()));
    }

    /** O que os clientes desenham mudou. */
    protected final void show() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---------- cliente ----------

    void receive(ArmPose pose) {
        before = shownPose(0.0F);
        target = pose;
        since = level.getGameTime();
    }

    /** Pose para desenhar. */
    public final ArmPose shownPose(float partialTick) {
        return level == null ? target : before.mix(target, Math.clamp((level.getGameTime() - since + (double) partialTick) / POSE_INTERVAL, 0.0, 1.0));
    }

    /** So o necessario: o conteudo da maquina e da carga nao interessa a quem olha. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag shown = new CompoundTag();
        writePose(shown);
        writeShown(shown);
        CompoundTag tag = new CompoundTag();
        tag.put(SHOWN, shown);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(SHOWN, Tag.TAG_COMPOUND)) {
            CompoundTag shown = tag.getCompound(SHOWN);
            readShown(shown, registries);
            target = readPose(shown);
            before = target;
        }
    }

    // ---------- persistencia ----------

    private void writePose(CompoundTag tag) {
        ListTag list = new ListTag();
        for (float v : program.pose().toArray()) {
            list.add(FloatTag.valueOf(v));
        }
        tag.put(POSE, list);
    }

    private static ArmPose readPose(CompoundTag tag) {
        ListTag list = tag.getList(POSE, Tag.TAG_FLOAT);
        float[] v = new float[list.size()];
        for (int i = 0; i < v.length; i++) {
            v[i] = list.getFloat(i);
        }
        return ArmPose.of(v);
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        writePose(tag);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        super.readData(tag, registries);
        program.restart(readPose(tag));
    }
}
