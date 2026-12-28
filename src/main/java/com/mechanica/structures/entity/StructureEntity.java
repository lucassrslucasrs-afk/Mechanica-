package com.mechanica.structures.entity;

import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.buoyancy.WaterSurface;
import com.mechanica.structures.minecraft.LevelTerrainView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.PartMotions;
import com.mechanica.structures.sync.PoseInterpolator;
import com.mechanica.structures.sync.StructureReplica;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.Instruments;
import com.mechanica.structures.vehicle.Limbs;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    public record VisibleBlock(GridPos pos, BlockState state, int part, int turn, int spring, int covered, int brakes, int left, int right) {}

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
    /** Casco cheio de agua. */
    private static final EntityDataAccessor<Boolean> SWAMPED = SynchedEntityData.defineId(StructureEntity.class, EntityDataSerializers.BOOLEAN);
    /** Distancia maxima (m) dos pes de quem senta: o painel de um aviao grande fica alto, e o assento, atras dele. */
    private static final double SIT_REACH = 8.0;

    private UUID structureId;
    private Cabin cabin = Cabin.NONE;
    private List<GridPos> cores = List.of();
    private Set<GridPos> hold = Set.of();
    private double waterLevel = WaterSurface.NONE;
    private Instruments instruments;
    private StructureReplica replica;
    private List<VisibleBlock> visible = List.of();
    private List<VisibleBelt> belts = List.of();
    private PartMotions motions;
    private List<EngineSpot> engines = List.of();
    private int effortPart = -1;
    private int[] joints = new int[0];
    private Limbs drawn;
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

    /** Vazio de dentro do casco, na grade local: a agua do mundo nao entra ali. Vazio se ele alagou. */
    public Set<GridPos> hold() {
        return getEntityData().get(SWAMPED) ? Set.of() : hold;
    }

    public void setHold(Set<GridPos> found) {
        hold = Set.copyOf(found);
    }

    /** Servidor: o casco encheu de agua. */
    public void setSwamped(boolean full) {
        getEntityData().set(SWAMPED, full);
    }

    /** Verdadeiro se este ponto do mundo esta dentro do casco, no seco. */
    boolean shelters(double x, double y, double z) {
        if (replica == null || hold.isEmpty() || !getBoundingBox().contains(x, y, z)) {
            return false;
        }
        Vector3d p = replica.current().toLocal(new Vector3d(x, y, z), new Vector3d());
        return hold().contains(new GridPos((int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z)));
    }

    /** Cliente: altura da agua do mundo em volta do casco (m), ou {@link WaterSurface#NONE}. */
    public double waterLevel() {
        return waterLevel;
    }

    private void lookAtWater() {
        waterLevel = WaterSurface.NONE;
        if (hold().isEmpty()) {
            return;
        }
        LevelTerrainView terrain = new LevelTerrainView(level());
        double top = getY() + halfY;
        for (int i = 0; i < 5; i++) { // o meio e os quatro cantos
            double x = getX() + (i == 0 ? 0.0 : (i % 2 == 0 ? 1.0 : -1.0) * halfX);
            double z = getZ() + (i == 0 ? 0.0 : (i > 2 ? 1.0 : -1.0) * halfZ);
            waterLevel = Math.max(waterLevel, WaterSurface.height(terrain, x, top, z, 2.0 * halfY));
        }
    }

    /** Nucleos de fisica, na grade local. */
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
        Vector3d at = cabin.seatPoint(seat, replica.bodyAt(cabin.seats().get(seat).pos()));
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
        Vector3d p = cabin.seatPoint(seat, replica.bodyAt(cabin.seats().get(seat).pos()));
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

    /** Cliente: numero de cada articulacao em {@link #motions}, e uma copia das partes para desenhar entre dois ticks. */
    public void setJoints(int[] parts, Limbs shown) {
        joints = parts.clone();
        drawn = shown;
    }

    /** Cliente: as partes nos angulos deste quadro; nulo se ela nao se dobra. */
    public Limbs drawn(float partialTick) {
        if (drawn != null && replica != null && replica.limbs() != null) {
            bend(drawn, partialTick);
            return drawn;
        }
        return null;
    }

    private void bend(Limbs which, double partialTick) {
        for (int j = 0; j < joints.length; j++) {
            which.set(j, which.joints().get(j).sense() * motions.angle(joints[j], partialTick), 0.0);
        }
        which.pose();
    }

    /** Cliente, antes de qualquer entidade andar: quem esta em cima precisa da pose deste tick, e nao da anterior. */
    void advance() {
        if (replica != null && replica.limbs() != null && motions != null) {
            bend(replica.limbs(), 1.0);
        }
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
            lookAtWater();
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
        builder.define(SWAMPED, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
