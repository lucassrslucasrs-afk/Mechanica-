package com.mechanica.structures.entity;

import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.PartMotions;
import com.mechanica.structures.sync.PoseInterpolator;
import com.mechanica.structures.sync.StructureReplica;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.Instruments;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * Imagem de uma estrutura. Nao guarda nem calcula nada: no servidor o {@code StructureManager} a posiciona; no cliente ela
 * segue as poses recebidas. Nunca e salva: os blocos moram no registro do mundo.
 */
public class StructureEntity extends Entity {
    /**
     * Bloco visivel, na grade local.
     *
     * @param part numero do giro em {@link #motions}, ou -1
     * @param turn numero do angulo do volante ou, numa embreagem ou caixa de marchas, do giro da saida; -1 = nenhum
     * @param spring numero de quanto a roda desceu na suspensao (m), ou -1
     * @param covered lados tapados pelos vizinhos: um bit por {@code Direction}
     */
    public record VisibleBlock(GridPos pos, BlockState state, int part, int turn, int spring, int covered) {}

    /**
     * Correia ou barra entre dois blocos, na grade local.
     *
     * @param state o primeiro
     * @param other o segundo
     * @param part numero do giro da primeira em {@link #motions}, ou -1
     */
    public record VisibleBelt(GridPos from, GridPos to, BeltKind kind, BlockState state, BlockState other, int part) {}

    /**
     * Motor de veiculo, na grade local.
     *
     * @param front para onde o bloco esta virado
     * @param part numero do giro em {@link #motions}
     */
    public record EngineSpot(GridPos pos, EngineSize size, Direction front, int part) {}

    /** Assento de cada passageiro (id do jogador -> indice em {@link Cabin#seats}). */
    private static final EntityDataAccessor<CompoundTag> SEATS =
            SynchedEntityData.defineId(StructureEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Mancal ou pistao que a segura. */
    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR =
            SynchedEntityData.defineId(StructureEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    /** Distancia maxima (m) para sentar. */
    private static final double SIT_REACH = 6.0;

    private UUID structureId;
    private Cabin cabin = Cabin.NONE;
    private List<GridPos> cores = List.of();
    private List<GridPos> hold = List.of();
    private Instruments instruments;
    private StructureReplica replica;
    private List<VisibleBlock> visible = List.of();
    private List<VisibleBelt> belts = List.of();
    private PartMotions motions;
    private List<EngineSpot> engines = List.of();
    private int effortPart = -1;
    private final PoseInterpolator interpolator = new PoseInterpolator();
    private double halfX;
    private double halfY;
    private double halfZ;

    public StructureEntity(EntityType<? extends StructureEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public UUID structureId() {
        return structureId;
    }

    public void setStructureId(UUID id) {
        structureId = id;
    }

    /** Verdadeiro se o mancal ou pistao deste lugar a segura. */
    boolean heldBy(BlockPos pos) {
        return getEntityData().get(ANCHOR).filter(pos::equals).isPresent();
    }

    /** Verdadeiro se um mancal ou pistao a segura. */
    public boolean held() {
        return getEntityData().get(ANCHOR).isPresent();
    }

    /** @param pos mancal ou pistao que a segura, ou nulo */
    public void setAnchor(BlockPos pos) {
        getEntityData().set(ANCHOR, Optional.ofNullable(pos));
    }

    /** Forma e pose; nulo no cliente ate os dados chegarem. */
    public StructureReplica replica() {
        return replica;
    }

    public void setReplica(StructureReplica r) {
        replica = r;
        follow();
    }

    public List<VisibleBlock> visibleBlocks() {
        return visible;
    }

    public void setVisibleBlocks(List<VisibleBlock> blocks, PartMotions moving) {
        visible = List.copyOf(blocks);
        motions = moving;
    }

    public List<VisibleBelt> belts() {
        return belts;
    }

    public void setBelts(List<VisibleBelt> found) {
        belts = List.copyOf(found);
    }

    /** Cliente: pecas que giram ou inclinam; nulo ate os dados chegarem. */
    public PartMotions motions() {
        return motions;
    }

    /** Cliente: motores a bordo, mesmo os escondidos por outros blocos. */
    public List<EngineSpot> engines() {
        return engines;
    }

    /** @param part numero do esforco dos motores em {@link #motions} */
    public void setEngines(List<EngineSpot> found, int part) {
        engines = List.copyOf(found);
        effortPart = part;
    }

    /** Cliente: quanto os motores trabalham, de 0 (parados) a 1. */
    public double effort() {
        return motions == null ? 0.0 : motions.latest(effortPart);
    }

    // ---------- assentos ----------

    public Cabin cabin() {
        return cabin;
    }

    public void setCabin(Cabin c) {
        cabin = c;
    }

    /** Nucleos de fisica, na grade local. */
    /** Celulas secas no alto do casco: por elas a agua do mundo nao aparece dentro do barco. */
    public List<GridPos> hold() {
        return hold;
    }

    public void setHold(List<GridPos> found) {
        hold = List.copyOf(found);
    }

    public List<GridPos> cores() {
        return cores;
    }

    public void setCores(List<GridPos> found) {
        cores = List.copyOf(found);
    }

    /** Cliente: ultima leitura do painel, ou nulo. */
    public Instruments instruments() {
        return instruments;
    }

    public void setInstruments(Instruments i) {
        instruments = i;
    }

    /** Assento de um passageiro, ou -1. */
    public int seatOf(Entity passenger) {
        CompoundTag seats = getEntityData().get(SEATS);
        String key = passenger.getStringUUID();
        int seat = seats.contains(key) ? seats.getInt(key) : -1;
        return seat < cabin.seats().size() ? seat : -1;
    }

    /** Quem esta no assento, ou nulo. */
    private Entity occupant(int seat) {
        for (Entity e : getPassengers()) {
            if (seatOf(e) == seat) {
                return e;
            }
        }
        return null;
    }

    /** Jogador no comando, ou nulo. */
    public Player pilot() {
        return cabin.hasPilotSeat() && occupant(cabin.pilot()) instanceof Player p ? p : null;
    }

    /** Servidor: senta o jogador, se o assento existe, esta livre e ao alcance. */
    public boolean sit(Player player, int seat) {
        if (replica == null || seat < 0 || seat >= cabin.seats().size() || occupant(seat) != null || player.isPassenger()
                || player.isSpectator()) {
            return false;
        }
        Vector3d at = cabin.seatPoint(seat, replica.current());
        if (at.distance(new Vector3d(player.getX(), player.getY(), player.getZ())) > SIT_REACH) {
            return false;
        }
        // antes de montar: o jogo ja pergunta a posicao do passageiro ao montar
        assign(player, seat);
        if (!player.startRiding(this, true)) {
            assign(player, -1);
            return false;
        }
        return true;
    }

    private void assign(Entity passenger, int seat) {
        CompoundTag seats = getEntityData().get(SEATS).copy(); // o jogo so envia se o objeto mudar
        if (seat < 0) {
            seats.remove(passenger.getStringUUID());
        } else {
            seats.putInt(passenger.getStringUUID(), seat);
        }
        getEntityData().set(SEATS, seats);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            assign(passenger, -1);
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < cabin.seats().size();
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        int seat = seatOf(passenger);
        if (replica == null || seat < 0) { // os dados podem chegar depois do passageiro
            return position();
        }
        Vector3d p = cabin.seatPoint(seat, replica.current());
        return new Vec3(p.x, p.y, p.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // removePassenger ja apagou o assento: sai de onde estava, um pouco acima
        return new Vec3(passenger.getX(), passenger.getY() + 1.0, passenger.getZ());
    }

    /** Pose vinda do servidor. */
    public void receivePose(long serverTick, BodyState pose) {
        interpolator.add(serverTick, pose);
    }

    /** Servidor: pose calculada neste tick. */
    public void moveTo(BodyState pose) {
        if (replica != null) {
            replica.advance(pose);
            follow();
        }
    }

    /** Cliente, antes de qualquer entidade andar: quem esta em cima precisa da pose deste tick, e nao da anterior. */
    void advance() {
        if (replica != null && interpolator.ready()) {
            replica.advance(interpolator.tick());
        }
    }

    private void follow() {
        Vector3d half = replica.halfExtents();
        halfX = half.x;
        halfY = half.y;
        halfZ = half.z;
        Vector3d p = replica.state().position();
        setPos(p.x, p.y, p.z); // tambem refaz a caixa
    }

    @Override
    public void tick() {
        StructureTracker.touch(this);
        if (level().isClientSide && replica != null && interpolator.ready()) {
            follow();
        }
        if (level().isClientSide && motions != null) {
            motions.tick();
        }
    }

    /** As posicoes do jogo chegam arredondadas e atrasadas; o cliente usa so as poses proprias. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (replica == null) {
            setPos(x, y, z);
        }
    }

    @Override
    protected AABB makeBoundingBox() {
        if (halfX == 0.0) { // chamado pelo construtor de Entity, antes dos campos daqui
            return super.makeBoundingBox();
        }
        return new AABB(getX() - halfX, getY() - halfY, getZ() - halfZ, getX() + halfX, getY() + halfY, getZ() + halfZ);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 256.0 * getViewScale();
        return distance < range * range;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SEATS, new CompoundTag());
        builder.define(ANCHOR, Optional.empty());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
