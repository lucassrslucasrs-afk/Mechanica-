package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.minecraft.FixedMass;
import com.mechanica.world.access.AccessControl;
import com.mechanica.world.effect.Effects;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cabo isolado. Entre cabos ele continua liso; num aparelho, termina num plugue. Clicar mede tensao e corrente. */
public final class ElectricCableBlock extends Block implements EntityBlock, WireEnd, FixedMass {
    /** O que ha num lado do cabo. Os nomes "false" e "true" sao os de mundos antigos, em que so havia ligado ou nao. */
    public enum Link implements StringRepresentable {
        NONE("false"), CABLE("true"), PLUG("plug");

        private final String id;

        Link(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public static final Map<Direction, EnumProperty<Link>> SIDES = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.values()) {
            SIDES.put(d, EnumProperty.create(d.getSerializedName(), Link.class));
        }
    }

    /** Avisos do servidor para as animacoes; o numero que vai junto tem um bit por lado. */
    static final int PLUGGED = 1;
    static final int UNPLUGGED = 2;
    private static final double RADIUS = 2.2;
    private static final float VOLUME = 0.25F;

    private final Map<BlockState, VoxelShape> shapes;

    private final com.mechanica.electrical.grid.CableGrade grade;

    public ElectricCableBlock(BlockBehaviour.Properties properties) {
        this(com.mechanica.electrical.grid.CableGrade.COPPER, properties);
    }

    public ElectricCableBlock(com.mechanica.electrical.grid.CableGrade grade, BlockBehaviour.Properties properties) {
        super(properties);
        this.grade = grade;
        BlockState bare = stateDefinition.any();
        for (EnumProperty<Link> side : SIDES.values()) {
            bare = bare.setValue(side, Link.NONE);
        }
        registerDefaultState(bare);
        shapes = getShapeForEachState(state -> ConnectedPipeBlock.shape(side -> linked(state, side), RADIUS));
    }

    public com.mechanica.electrical.grid.CableGrade grade() {
        return grade;
    }

    @Override
    public double massKg(BlockState state) {
        return switch (grade) {
            case THIN -> 1.0;
            case HIGH_VOLTAGE -> 9.0;
            case ARMORED -> 12.0;
            default -> 4.0;
        };
    }

    /** Cabo nu com corrente: quem encosta leva choque, a cada meio segundo. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        if (grade.bare() && level instanceof ServerLevel server && entity instanceof net.minecraft.world.entity.LivingEntity living && server.getGameTime() % 10 == 0) {
            LevelWires wires = LevelWires.get(server);
            float hurt = com.mechanica.electrical.grid.CableGrade.shock(wires.volts(pos));
            if (hurt > 0.0F && Math.abs(wires.amperes(pos)) > 0.5 && living.hurt(server.damageSources().lightningBolt(), hurt)) {
                Effects.shortCircuit(server, pos);
            }
        }
    }

    public static boolean linked(BlockState state, Direction side) {
        return state.getValue(SIDES.get(side)) != Link.NONE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    private static Link link(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return !(neighbor.getBlock() instanceof WireEnd end) || !end.hasWireEnd(neighbor, side.getOpposite()) ? Link.NONE
                : neighbor.getBlock() instanceof ElectricCableBlock ? Link.CABLE : Link.PLUG;
    }

    private static BlockState fitted(BlockState state, LevelAccessor level, BlockPos pos) {
        BlockState out = state;
        for (Direction d : Direction.values()) {
            out = out.setValue(SIDES.get(d), link(level, pos, d));
        }
        return out;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return fitted(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(SIDES.get(side), link(level, pos, side));
    }

    /** Cabo salvo antes de existirem os plugues: ver {@link ElectricCableBlockEntity}. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState now = fitted(state, level, pos);
        if (now != state) {
            level.setBlock(pos, now, UPDATE_CLIENTS);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state;
        for (Direction d : Direction.values()) {
            out = out.setValue(SIDES.get(rotation.rotate(d)), state.getValue(SIDES.get(d)));
        }
        return out;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction d : Direction.values()) {
            out = out.setValue(SIDES.get(mirror.mirror(d)), state.getValue(SIDES.get(d)));
        }
        return out;
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return true;
    }

    // ---------- ligar e soltar ----------

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        boolean before = oldState.is(this);
        int on = 0;
        int off = 0;
        boolean plug = false;
        for (Direction d : Direction.values()) {
            boolean was = before && linked(oldState, d);
            if (was != linked(state, d)) {
                on |= was ? 0 : 1 << d.ordinal();
                off |= was ? 1 << d.ordinal() : 0;
                plug |= (was ? oldState : state).getValue(SIDES.get(d)) == Link.PLUG;
            }
        }
        if (on != 0) {
            level.blockEvent(pos, this, PLUGGED, on);
        }
        if (off != 0) {
            level.blockEvent(pos, this, UNPLUGGED, off);
        }
        if (plug) {
            Effects.play(level, pos, ModSounds.BREAKER, VOLUME, on != 0 ? 1.7F : 1.25F);
        }
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int sides) {
        return level.getBlockEntity(pos) instanceof ElectricCableBlockEntity cable && cable.triggerEvent(id, sides);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        AccessControl.claim(level, pos, placer);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectricCableBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(Meter.text(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
