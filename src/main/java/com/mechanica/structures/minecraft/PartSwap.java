package com.mechanica.structures.minecraft;

import com.mechanica.automation.minecraft.ClutchBlock;
import com.mechanica.automation.minecraft.SpeedControllerBlock;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.industrial.minecraft.DifferentialBlock;
import com.mechanica.industrial.minecraft.GearCaseBlock;
import java.util.Set;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;

/** O que serve no lugar de que. Igual nos dois lados: a tela mostra, e o servidor confere de novo. */
public final class PartSwap {
    /** Troca-se uma peca por outra da mesma familia, que encaixa no mesmo lugar. */
    private enum Family { WHEEL, TRACK, CHASSIS, ENGINE, MOTOR, TRANSMISSION, DIFFERENTIAL, STEERING, BODY, LIGHT, BATTERY, RADIATOR, ROTOR, WING }

    public enum Fit {
        /** Nao e peca disto. */
        UNRELATED,
        /** E do mesmo tipo, mas nao encaixa. */
        WRONG,
        /** Encaixa na peca, sem troca-la. */
        FITS,
        /** Entra no lugar dela. */
        REPLACES
    }

    /** Propriedades que passam da peca velha para a nova, alem das direcoes. */
    private static final Set<String> KEPT = Set.of("axis", "color", "upright", "tilt", "turn", "finish", "north", "south", "east", "west", "up", "down");

    private PartSwap() {}

    private static Family family(Block b) {
        if (b instanceof TrackBlock) {
            return Family.TRACK;
        }
        if (b instanceof WheelBlock w) {
            return WheelBlock.folds(w.defaultBlockState()) ? null : Family.WHEEL;
        }
        return b instanceof ChassisBlock ? Family.CHASSIS : b instanceof VehicleEngineBlock || b instanceof AssembledEngineBlock ? Family.ENGINE : b instanceof AssembledMotorBlock ? Family.MOTOR
                : b instanceof SpeedControllerBlock || b instanceof ClutchBlock || b instanceof GearCaseBlock ? Family.TRANSMISSION : b instanceof DifferentialBlock ? Family.DIFFERENTIAL
                : b instanceof SteeringRodBlock || b instanceof SteeringBoxBlock ? Family.STEERING : b instanceof BodyPanelBlock || b instanceof TrimBlock ? Family.BODY
                : b instanceof HeadlightBlock || b instanceof TailLightBlock ? Family.LIGHT : b instanceof BatteryBlock ? Family.BATTERY : b instanceof RadiatorBlock ? Family.RADIATOR
                : b instanceof PropellerBlock || b instanceof RotorHubBlock ? Family.ROTOR : b instanceof AirfoilBlock ? Family.WING : null;
    }

    public static Fit check(BlockState state, ItemStack stack) {
        Block b = state.getBlock();
        boolean wheel = b instanceof WheelBlock && !WheelBlock.folds(state);
        if (stack.getItem() instanceof TireItem) {
            return !wheel ? Fit.UNRELATED : b instanceof TrackBlock ? Fit.WRONG : Fit.FITS;
        }
        if (stack.getItem() instanceof SpringItem spring) {
            return !wheel ? Fit.UNRELATED : b instanceof SuspensionBlock s && s.kind().springs().contains(spring.spring()) ? Fit.FITS : Fit.WRONG;
        }
        if (stack.getItem() instanceof DamperItem) {
            return !wheel ? Fit.UNRELATED : b instanceof SuspensionBlock ? Fit.FITS : Fit.WRONG;
        }
        if (stack.getItem() instanceof BrakeItem) {
            return wheel ? Fit.FITS : Fit.UNRELATED;
        }
        if (stack.getItem() instanceof RotorBladeItem blade) {
            if (!(b instanceof RotorHubBlock)) {
                return Fit.UNRELATED;
            }
            int n = state.getValue(RotorHubBlock.BLADES);
            return n < com.mechanica.structures.vehicle.RotorSpec.MAX_BLADES && (n == 0 || RotorHubBlock.blade(state) == blade.blade()) ? Fit.FITS : Fit.WRONG;
        }
        if (stack.getItem() instanceof TrackItem) {
            return !wheel ? Fit.UNRELATED : b instanceof TrackBlock ? Fit.FITS : Fit.WRONG;
        }
        if (stack.getItem() instanceof DyeItem dye) {
            return state.hasProperty(BodyPanelBlock.COLOR) && state.getValue(BodyPanelBlock.COLOR) != dye.getDyeColor() ? Fit.FITS : Fit.UNRELATED;
        }
        if (!(stack.getItem() instanceof BlockItem item) || item.getBlock() == b || family(b) == null) {
            return Fit.UNRELATED;
        }
        return family(item.getBlock()) == family(b) ? Fit.REPLACES : Fit.UNRELATED;
    }

    /** A peca nova virada como a velha. */
    static BlockState turned(BlockState old, Block next) {
        BlockState out = next.defaultBlockState();
        for (Property<?> p : old.getProperties()) {
            if (out.hasProperty(p) && (p instanceof DirectionProperty || KEPT.contains(p.getName()))) {
                out = copy(old, out, p);
            }
        }
        return out;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> p) {
        return to.setValue(p, from.getValue(p));
    }
}
