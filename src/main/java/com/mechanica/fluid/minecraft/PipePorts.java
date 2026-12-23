package com.mechanica.fluid.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.grid.PipePort;
import com.mechanica.fluid.grid.PipeSocket;
import com.mechanica.physics.Constants;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** O que ha na ponta de cada cano. */
final class PipePorts {
    /** Quanto se oferece ou se pede de uma vez a um tanque (mB). */
    private static final int PLENTY = 1_000_000;

    private PipePorts() {}

    /** Verdadeiro se ha com o que ligar um cano neste lado. */
    static boolean connects(Level level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        BlockState neighbor = level.getBlockState(next);
        if (neighbor.getBlock() instanceof PipeEnd end) {
            return end.hasPipeEnd(neighbor, side.getOpposite());
        }
        return tank(level, next, side.getOpposite()) != null;
    }

    static PipePort find(Level level, GridPos part, Face side) {
        BlockPos pos = LevelStructureView.toBlockPos(part);
        BlockPos next = LevelStructureView.toBlockPos(part.relative(side));
        if (!level.isLoaded(next)) {
            return null;
        }
        Direction away = LevelStructureView.toDirection(side);
        BlockState here = level.getBlockState(pos);
        if (here.getBlock() instanceof FluidPumpBlock && here.getValue(FluidPumpBlock.FACING) == away.getOpposite()) {
            FluidState open = level.getFluidState(next);
            if (open.isSource()) {
                return new Lake(BuiltInRegistries.FLUID.getKey(open.getType()).toString());
            }
        }
        return tank(level, next, away.getOpposite());
    }

    private static PipePort tank(Level level, BlockPos pos, Direction side) {
        if (level.getBlockEntity(pos) instanceof PipeSocket socket) {
            return socket.pipePort(LevelStructureView.toFace(side));
        }
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        return handler == null ? null : new Tank(handler);
    }

    /** Agua (ou lava) do mundo na boca da bomba. APROXIMACAO: nao acaba. */
    private record Lake(String fluid) implements PipePort {
        @Override
        public boolean accepts(String other) {
            return false;
        }

        @Override
        public int available() {
            return PLENTY;
        }

        @Override
        public int room() {
            return 0;
        }

        @Override
        public int give(int amount) {
            return amount;
        }

        @Override
        public int take(String other, int amount) {
            return 0;
        }

        @Override
        public double pressurePa() {
            return Constants.STANDARD_ATMOSPHERE;
        }
    }

    /** Qualquer tanque do jogo ou de outros mods. */
    private static final class Tank implements PipePort {
        private final IFluidHandler handler;
        private final String fluid;
        private final int available;
        private int room;

        private Tank(IFluidHandler handler) {
            this.handler = handler;
            FluidStack held = handler.drain(PLENTY, IFluidHandler.FluidAction.SIMULATE);
            boolean plain = !held.isEmpty() && held.getComponentsPatch().isEmpty(); // o cano so sabe levar fluidos sem nada escrito
            this.fluid = plain ? BuiltInRegistries.FLUID.getKey(held.getFluid()).toString() : null;
            this.available = plain ? held.getAmount() : 0;
        }

        private static FluidStack stack(String fluid, int amount) {
            return new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(fluid)), amount);
        }

        @Override
        public String fluid() {
            return fluid;
        }

        @Override
        public boolean accepts(String other) {
            room = handler.fill(stack(other, PLENTY), IFluidHandler.FluidAction.SIMULATE);
            return room > 0;
        }

        @Override
        public int available() {
            return available;
        }

        /** Vale para o ultimo fluido perguntado em {@link #accepts}. */
        @Override
        public int room() {
            return room;
        }

        @Override
        public int give(int amount) {
            return handler.drain(stack(fluid, amount), IFluidHandler.FluidAction.EXECUTE).getAmount();
        }

        @Override
        public int take(String other, int amount) {
            return handler.fill(stack(other, amount), IFluidHandler.FluidAction.EXECUTE);
        }
    }
}
