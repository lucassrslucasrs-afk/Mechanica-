package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.combustion.EngineLayout;
import com.mechanica.industrial.combustion.EnginePart;
import com.mechanica.industrial.combustion.EnginePerformance;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngineSpecs;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.thermal.combustion.FuelSpec;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Motor montado: refaz o reconhecimento quando as pecas mudam e roda pela fisica de motor de sempre. Com a montagem
 * incompleta nada queima, e o clique diz o que falta.
 */
public final class CombustionEngineBlockEntity extends EngineBlockEntity {
    private static final int FUEL_SLOTS = 9;
    /** Ticks entre buscas: as pecas sao blocos comuns e nao avisam quando mudam. */
    private static final int INTERVAL = 20;

    private EngineLayout layout = EngineLayout.empty();
    private int wait;

    public CombustionEngineBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.COMBUSTION_ENGINE.get(), pos, blockState, FUEL_SLOTS, FuelEngineSpecs.MACHINE, EngineSpec.STANDARD, 10.0);
    }

    public EngineLayout layout() {
        return layout;
    }

    @Override
    protected Optional<FuelSpec> fuelOf(ItemStack stack) {
        if (!(stack.getItem() instanceof FuelCanisterItem canister)) {
            return Optional.empty();
        }
        // cabecote errado para o combustivel: nao queima, e o painel diz falta de combustivel
        return layout.ignition() == null || layout.ignition().burns(canister.kind()) ? Optional.of(canister.fuel()) : Optional.empty();
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.getItem() instanceof FuelCanisterItem;
    }

    @Override
    protected Set<Face> shaftEnds() {
        // a forca sai pelo lado oposto ao virabrequim; sem motor reconhecido, por tras, como os outros motores
        return layout.valid() && layout.coupling() != null ? Set.of(layout.coupling().opposite()) : super.shaftEnds();
    }

    @Override
    protected void run(ServerLevel server) {
        if (refresh(server) && layout.valid()) {
            resize(EnginePerformance.machine(layout), EnginePerformance.engine(layout), EnginePerformance.inertia(layout));
        }
        if (layout.valid()) {
            super.run(server);
            return;
        }
        idle(server);
        MachineIssue issue = MachineIssue.of(MachineIssue.Kind.BAD_STRUCTURE);
        setState(issue.state(), issue);
    }

    /** @return verdadeiro se o motor mudou */
    private boolean refresh(ServerLevel level) {
        if (wait-- > 0) {
            return false;
        }
        wait = INTERVAL - 1;
        Optional<EngineLayout> now = EngineLayout.scan(LevelStructureView.toGridPos(worldPosition), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!level.isLoaded(at)) {
                return null;
            }
            Block block = level.getBlockState(at).getBlock();
            return block instanceof EnginePartBlock part ? Optional.of(new EngineLayout.Cell(part.part()))
                    : block instanceof CombustionEngineBlock ? Optional.of(EngineLayout.Cell.CONTROLLER) : Optional.empty();
        });
        if (now.isEmpty() || now.get().equals(layout)) {
            return false;
        }
        boolean ends = !shaftEnds().equals(shaftEndsFor(now.get()));
        layout = now.get();
        if (ends && !layout.valid()) {
            resize(FuelEngineSpecs.MACHINE, EngineSpec.STANDARD, 10.0); // volta a ponta de tras na rede
        }
        return true;
    }

    private Set<Face> shaftEndsFor(EngineLayout l) {
        return l.valid() && l.coupling() != null ? Set.of(l.coupling().opposite()) : super.shaftEnds();
    }

    @Override
    protected Component details() {
        return super.details().copy().append(" | ").append(describe());
    }

    /** "Motor diesel em V de 8 cilindros, M2, 151 kW a 1800 RPM" ou o que falta. */
    public Component describe() {
        MutableComponent text = Component.empty();
        if (!layout.valid()) {
            String separator = "";
            for (EngineLayout.Problem p : layout.problems()) {
                text.append(separator).append(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                        : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
                separator = ", ";
            }
            return text;
        }
        text.append(Component.translatable("engine.mechanica.recognized", Component.translatable("engine.mechanica.ignition." + layout.ignition().name().toLowerCase(Locale.ROOT)),
                Component.translatable(layout.configuration().translationKey()), layout.cylinders(), EnginePerformance.capacity(layout).name(),
                Math.round(EnginePerformance.watts(layout) / 1000.0), Math.round(layout.ignition().crankRpm()), Math.round(EnginePerformance.crankTorque(layout))));
        int short_ = EnginePerformance.coolersShort(layout);
        if (short_ > 0) {
            text.append(", ").append(Component.translatable("engine.mechanica.coolers_short", short_));
        }
        return text;
    }

    /** Pecas do motor, para a ficha: quantas de cada. */
    public int count(EnginePart part) {
        return layout.count(part);
    }
}
