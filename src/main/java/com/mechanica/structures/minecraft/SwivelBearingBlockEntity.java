package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.bearing.Hinge;
import com.mechanica.structures.bearing.Travel;
import com.mechanica.structures.bearing.WormGear;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Liga o eixo a estrutura presa. O giro mora no registro da estrutura; aqui so fica ate onde ela pode ir. */
public final class SwivelBearingBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String TRAVEL = "travel";
    private static final String KEY = "bearing.mechanica.";
    /** A inercia da estrutura chega ao eixo dividida pelo quadrado da reducao: pequena demais para contar. */
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(10.0).withFriction(new Friction(3.0, 0.1));
    /** Diferenca de torque que vale refazer a conta da rede (N·m). */
    private static final double TORQUE_STEP = 2.0;

    private Travel travel = Travel.FREE;
    private double torque;
    private double turning;

    public SwivelBearingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SWIVEL_BEARING.get(), pos, state);
    }

    Face front() {
        return LevelStructureView.toFace(getBlockState().getValue(SwivelBearingBlock.FACING));
    }

    Travel travel() {
        return travel;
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
        return Set.of(front().opposite());
    }

    /** A frente gira junto com a estrutura. */
    @Override
    public double workRate() {
        return turning;
    }

    private BearingHold held() {
        return level instanceof ServerLevel server ? StructureManager.get(server).held(LevelStructureView.toGridPos(worldPosition)) : null;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SwivelBearingBlockEntity be) {
        be.weigh(be.held());
    }

    private void weigh(BearingHold hold) {
        turning = hold == null ? 0.0 : hold.omega();
        double now = 0.0;
        if (hold != null) {
            boolean lifting = !hold.blocked() && !hold.swing().homing();
            double weight = lifting ? hold.swing().hinge().weightTorque(hold.mass(), hold.swing().angle()) : 0.0;
            now = WormGear.shaftTorque(hold.mass().massKg(), weight, turning);
        }
        if ((now == 0.0) != (torque == 0.0) || Math.abs(now - torque) > TORQUE_STEP) {
            torque = now;
            setShaftLoad(load());
        }
    }

    /** Prende o que esta na frente, ou manda voltar o que esta preso. @param allowed se quem clicou pode mexer num bloco com dono */
    Component toggle(Predicate<BlockEntity> allowed) {
        if (!(level instanceof ServerLevel server)) {
            return report();
        }
        BearingHold hold = held();
        if (hold != null) {
            hold.swing().setHoming(!hold.swing().homing());
            return report();
        }
        StructureManager manager = StructureManager.get(server);
        Hinge hinge = new Hinge(LevelStructureView.toGridPos(worldPosition), front());
        SelectionRequest request = GluedBlocks.request(server, LevelStructureView.toBlockPos(hinge.origin())).without(hinge.bearing()); // colado ou nao, ele fica
        StructureSelection selection = StructureSelector.select(manager.view(), request);
        Component problem = selection.blocks().isEmpty() ? Component.translatable(KEY + "nothing") : GluedBlocks.problem(server, selection, allowed);
        if (problem != null) {
            sound(SoundEvents.DISPENSER_FAIL);
            return problem;
        }
        AssemblyResult<BlockSnapshot> r = manager.hold(request, hinge);
        if (r.status() != AssemblyResult.Status.ASSEMBLED) {
            return Component.translatable("command.mechanica.structure." + (r.status() == AssemblyResult.Status.PARTIAL ? "partial" : "failed"));
        }
        sound(SoundEvents.IRON_TRAPDOOR_CLOSE);
        return report();
    }

    /** Muda ate onde gira; com algo preso so mostra como esta. */
    Component changeTravel() {
        if (held() != null) {
            return report();
        }
        travel = travel.next();
        setChanged();
        return Component.translatable(KEY + "travel", travelName());
    }

    private Component travelName() {
        return Component.translatable(KEY + "travel." + travel.name().toLowerCase(Locale.ROOT));
    }

    public Component report() {
        BearingHold hold = held();
        if (hold == null) {
            return Component.translatable(KEY + "empty", travelName());
        }
        String state = hold.swing().homing() ? "homing" : hold.misfit() ? "misfit" : hold.blocked() ? "blocked" : "held";
        return Component.translatable(KEY + state, hold.blocks(), Math.round(hold.mass().massKg()),
                String.format(Locale.ROOT, "%.1f", Rotation.radPerSecondToRpm(Math.abs(hold.omega()))), travelName());
    }

    private void sound(SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.6F, 0.8F);
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(TRAVEL, travel.ordinal());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        travel = Travel.values()[Math.clamp(tag.getInt(TRAVEL), 0, Travel.values().length - 1)];
    }
}
