package com.mechanica.automation.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.FixedMass;
import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.industrial.minecraft.GearCaseBlock;
import com.mechanica.industrial.minecraft.TorqueRated;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Variador e caixas de marchas: a saida gira mais rapido ou mais devagar que a entrada. Num veiculo, quem troca e o piloto ou a propria caixa. */
public final class SpeedControllerBlock extends ShaftActuatorBlock implements FixedMass, TorqueRated {
    private final GearboxKind kind;
    private final MapCodec<SpeedControllerBlock> codec;

    public SpeedControllerBlock(GearboxKind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new SpeedControllerBlock(kind, p));
    }

    public GearboxKind kind() {
        return kind;
    }

    @Override
    public double inputNm() {
        return kind.inputNm();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (!kind.stepless()) {
            lines.add(Component.translatable("vehicle.mechanica.drive." + kind.id()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("vehicle.mechanica.drive.gears", kind.ratios().size(), Math.round(100.0 * kind.efficiency())).withStyle(ChatFormatting.GRAY));
            lines.add(GearCaseBlock.torque(kind.inputNm()));
        }
    }

    @Override
    public double massKg(BlockState state) {
        return kind.massKg();
    }

    @Override
    protected MapCodec<SpeedControllerBlock> codec() {
        return codec;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpeedControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SPEED_CONTROLLER.get(), ShaftActuatorBlockEntity::serverTick);
    }
}
