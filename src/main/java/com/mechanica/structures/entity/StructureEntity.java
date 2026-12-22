package com.mechanica.structures.entity;

import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.PoseInterpolator;
import com.mechanica.structures.sync.StructureReplica;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;

/**
 * Imagem de uma estrutura. Nao guarda nem calcula nada: no servidor o {@code StructureManager} a posiciona; no cliente ela
 * segue as poses recebidas. Nunca e salva: os blocos moram no registro do mundo.
 */
public class StructureEntity extends Entity {
    /** Bloco visivel, na grade local. */
    public record VisibleBlock(GridPos pos, BlockState state) {}

    private UUID structureId;
    private StructureReplica replica;
    private List<VisibleBlock> visible = List.of();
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

    public void setVisibleBlocks(List<VisibleBlock> blocks) {
        visible = List.copyOf(blocks);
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
            replica.advance(interpolator.tick());
            follow();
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
