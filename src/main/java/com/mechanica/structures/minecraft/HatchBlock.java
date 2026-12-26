package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModSounds;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.world.effect.Effects;
import com.mojang.serialization.MapCodec;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3d;

/**
 * Escotilha: um clique leva quem esta de um lado para o outro. Fecha sozinha, entao o casco nunca fica aberto e da para sair debaixo da
 * agua. O eixo e o lado em que ela foi posta.
 */
public final class HatchBlock extends RotatedPillarBlock implements FixedMass, Watertight {
    public static final MapCodec<HatchBlock> CODEC = simpleCodec(HatchBlock::new);
    /** Folga entre os pes e o piso (m). */
    private static final double LIFT = 0.02;

    public HatchBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }

    @Override
    public MapCodec<HatchBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            pass(p, state, LevelStructureView.toGridPos(pos), new Vector3d(p.getX(), p.getY() + 0.5 * p.getBbHeight(), p.getZ()),
                    cell -> level.getBlockState(LevelStructureView.toBlockPos(cell)).getCollisionShape(level, LevelStructureView.toBlockPos(cell)).isEmpty(), UnaryOperator.identity());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Passa o jogador para o outro lado, se la cabe alguem.
     *
     * @param from meio do corpo dele, na mesma grade que {@code hatch}
     * @param free lugares da grade por onde se anda
     * @param toWorld da grade para o mundo
     */
    static void pass(ServerPlayer player, BlockState state, GridPos hatch, Vector3d from, Predicate<GridPos> free, UnaryOperator<Vector3d> toWorld) {
        if (player.isPassenger()) {
            return;
        }
        Vector3d feet = landing(state.getValue(AXIS), hatch, from, free);
        if (feet != null) {
            toWorld.apply(feet);
            // do lado de fora pode haver uma parede do mundo
            if (player.serverLevel().noBlockCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(feet.x, feet.y, feet.z).deflate(LIFT))) {
                player.teleportTo(feet.x, feet.y, feet.z);
                player.resetFallDistance();
                Effects.play(player.serverLevel(), player.position(), ModSounds.BREAKER, 0.5F, 0.7F);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("vehicle.mechanica.hatch.blocked"), true);
    }

    /** Onde ficam os pes, com dois blocos livres; nulo se nao cabe. */
    private static Vector3d landing(Direction.Axis axis, GridPos hatch, Vector3d from, Predicate<GridPos> free) {
        double side = new Vector3d(from).sub(hatch.x() + 0.5, hatch.y() + 0.5, hatch.z() + 0.5).dot(axis == Direction.Axis.X ? 1.0 : 0.0, axis == Direction.Axis.Y ? 1.0 : 0.0, axis == Direction.Axis.Z ? 1.0 : 0.0);
        int way = side > 0.0 ? -1 : 1;
        GridPos next = new GridPos(hatch.x() + (axis == Direction.Axis.X ? way : 0), hatch.y() + (axis == Direction.Axis.Y ? way : 0), hatch.z() + (axis == Direction.Axis.Z ? way : 0));
        GridPos below = new GridPos(next.x(), next.y() - 1, next.z());
        GridPos above = new GridPos(next.x(), next.y() + 1, next.z());
        if (!free.test(next)) {
            return null;
        }
        boolean down = axis == Direction.Axis.Y ? way < 0 : free.test(below);
        if (!free.test(down ? below : above)) {
            return null;
        }
        GridPos feet = down ? below : next;
        return new Vector3d(feet.x() + 0.5, feet.y() + LIFT, feet.z() + 0.5);
    }

    @Override
    public double massKg(BlockState state) {
        return 45.0;
    }
}
