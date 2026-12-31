package com.mechanica.exoarmor.crafting;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.exoarmor.equipment.ExoMechState;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.exoarmor.mechanics.ExoFlywheel;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Carrega o volante de quem esta em cima. A conta e a do eixo: pede o torque {@code P / ω} para a potencia que falta (ate
 * 2 kW, e no maximo o torque da embreagem), e o volante recebe {@code T ω × 0,9} do que o eixo de fato entregou. Sem rotacao,
 * nada entra.
 */
public final class ExoChargerBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(2.0).withFriction(new Friction(1.0, 0.05));
    /** Abaixo disso (rad/s) o torque nao cresce mais: parado, o carregador nao trava o eixo com torque infinito. */
    private static final double START_OMEGA = 5.0;
    private static final int EVERY = 10;
    /**
     * Torque maximo da embreagem de mola (N·m): acima disso ela patina e nao trava o eixo. Uma manivela carrega devagar; para os
     * 2 kW inteiros o eixo precisa de ~1300 rpm, coisa de motor com engrenagens.
     */
    public static final double CLUTCH_TORQUE = 15.0;
    private static final double DT = EVERY / 20.0;

    private double torque;

    public ExoChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXO_CHARGER.get(), pos, state);
    }

    private LoadProfile load() {
        return torque == 0.0 ? null : new LoadProfile(torque, 0.0, 0.0);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return BODY.withLoad(load());
    }

    /** O eixo entra por baixo ou por qualquer lado; em cima fica a plataforma. */
    @Override
    protected Set<Face> shaftEnds() {
        EnumSet<Face> ends = EnumSet.allOf(Face.class);
        ends.remove(Face.UP);
        return ends;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ExoChargerBlockEntity be) {
        if (level.getGameTime() % EVERY == 0) {
            be.charge(level);
        }
    }

    private void charge(Level level) {
        double omega = Math.abs(shaftState().omega());
        double delivered = torque * omega; // o que o eixo deu desde a ultima conta, com o torque que pedimos
        List<Player> on = level.getEntitiesOfClass(Player.class, new AABB(worldPosition.above()).inflate(-0.05, 0.0, -0.05));
        double want = 0.0;
        for (Player p : on) {
            ItemStack chest = ExoStacks.wornChest(p);
            if (chest.isEmpty()) {
                continue;
            }
            ExoMechState mech = ExoStacks.mech(chest);
            if (delivered > 0.0) {
                double share = delivered / on.size();
                float next = (float) ExoFlywheel.charged(mech.flywheel(), share, DT);
                if (next != mech.flywheel()) {
                    chest.set(ModDataComponents.EXO_MECH.get(), new ExoMechState(next, mech.kelvin(), mech.watts(), mech.legs(), mech.arms(), mech.joint(), mech.torque(), mech.rpm()));
                }
            }
            want += ExoFlywheel.chargeWatts(ExoStacks.mech(chest).flywheel(), DT);
        }
        double now = Math.min(CLUTCH_TORQUE, want / Math.max(START_OMEGA, omega));
        if ((now == 0.0) != (torque == 0.0) || Math.abs(now - torque) > 0.05 * torque) {
            torque = now;
            setShaftLoad(load());
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
