package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineCooling;
import com.mechanica.structures.vehicle.EngineHealth;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.world.effect.Effects;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Motor montado por pecas. Parado no chao, um clique o liga e ele gira eixos pelas duas pontas, com um regulador que segura a potencia. */
public final class AssembledEngineBlockEntity extends VehicleEngineBlockEntity {
    /** A mesma velocidade sem carga do motor a combustivel: as maquinas servem nos dois (rad/s). */
    private static final double NO_LOAD_OMEGA = 30.0;
    /** Nomes no NBT, tambem lidos por {@link VehicleStores}. */
    static final String KELVIN = "kelvin";
    static final String WEAR = "wear";
    private static final Friction BEARINGS = new Friction(5.0, 0.1);
    private static final double INERTIA = 20.0;
    private static final double TICK_SECONDS = 0.05;
    /** Ticks entre as buscas de radiadores: eles nao avisam quando mudam. */
    private static final int SEARCH = 20;
    private static final int MAX_RADIATORS = 64;
    private static final int STEAM_TICKS = 8;
    /** Um motor frio nao precisa ser visto a cada tick (K). */
    private static final double WARM = 1.0;

    private EngineHealth health;
    private double radiators;
    private int search;

    public AssembledEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ASSEMBLED_ENGINE.get(), pos, state);
        health = new EngineHealth(plan().size(), ambient(), 0.0);
    }

    private static double ambient() {
        return MechanicaConfig.serverSettings().ambientTemperatureKelvin();
    }

    private EnginePlan plan() {
        return ((AssembledEngineBlock) getBlockState().getBlock()).plan();
    }

    private EnginePlan.Step missing() {
        return ((AssembledEngineBlock) getBlockState().getBlock()).missing(getBlockState());
    }

    /** Potencia maxima no eixo agora: quente ou gasto, da menos (W). */
    private double benchWatts() {
        return plan().benchWatts() * health.power();
    }

    private boolean running() {
        return getBlockState().getValue(AssembledEngineBlock.LIT);
    }

    private double watts() {
        return running() ? benchWatts() / plan().size().efficiency() : 0.0;
    }

    @Override
    protected NodeSpec nodeSpec() {
        double rated = 2.0 * plan().benchWatts() / NO_LOAD_OMEGA;
        double efficiency = plan().size().efficiency();
        return NodeSpec.source(new TorqueSource(2.0 * rated, NO_LOAD_OMEGA, rated, efficiency, plan().benchWatts() / efficiency), watts(), 1).withInertia(INERTIA).withFriction(BEARINGS);
    }

    /** O virabrequim atravessa o bloco: sem ele nao ha eixo. */
    @Override
    protected Set<Face> shaftEnds() {
        if (getBlockState().getValue(AssembledEngineBlock.PARTS) == 0 || plan().size().jet()) {
            return Set.of();
        }
        Face front = LevelStructureView.toFace(getBlockState().getValue(VehicleEngineBlock.FACING));
        return Set.of(front, front.opposite());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, AssembledEngineBlockEntity be) {
        be.run((ServerLevel) level);
    }

    private void run(ServerLevel server) {
        double load = running() ? Math.max(0.0, shaftState().powerWatts()) / plan().size().watts() : -1.0;
        if (!running() && health.kelvin() - ambient() < WARM) {
            return;
        }
        if (search-- <= 0) {
            search = SEARCH - 1;
            radiators = findRadiators(server);
            setShaftPower(watts()); // a protecao contra calor muda devagar
        }
        health.step(load, radiators, ambient(), TICK_SECONDS);
        if (running() && !burn(health.fuelWatts(load) * TICK_SECONDS)) {
            setRunning(false);
        }
        if (running() && health.hot() && server.getGameTime() % STEAM_TICKS == 0) {
            Effects.steam(server, Vec3.atCenterOf(worldPosition).add(0.0, 0.5, 0.0), 2);
        }
        saveLater();
    }

    /** W/K que chegam a este motor dos radiadores encostados, divididos com os outros motores que encostam neles. */
    private double findRadiators(ServerLevel server) {
        Map<GridPos, EngineSize> engines = new HashMap<>();
        Map<GridPos, Double> found = new HashMap<>();
        GridPos self = LevelStructureView.toGridPos(worldPosition);
        engines.put(self, plan().size());
        ArrayDeque<GridPos> open = new ArrayDeque<>(Set.of(self));
        while (!open.isEmpty() && found.size() < MAX_RADIATORS) {
            GridPos p = open.poll();
            for (Face f : Face.values()) {
                GridPos next = p.relative(f);
                BlockPos at = LevelStructureView.toBlockPos(next);
                if (found.containsKey(next) || engines.containsKey(next) || !server.isLoaded(at)) {
                    continue;
                }
                BlockState state = server.getBlockState(at);
                if (RadiatorBlock.cooling(state) > 0.0) {
                    found.put(next, RadiatorBlock.cooling(state));
                    open.add(next);
                } else if (!p.equals(self) && state.getBlock() instanceof VehicleEngineBlock engine) {
                    engines.put(next, engine.size());
                }
            }
        }
        return EngineCooling.share(engines, found).get(self);
    }

    private void setRunning(boolean on) {
        level.setBlock(worldPosition, getBlockState().setValue(AssembledEngineBlock.LIT, on), Block.UPDATE_ALL);
        search = 0;
        setShaftPower(watts());
        Effects.play(level, worldPosition, on ? ModSounds.ENGINE_START : ModSounds.ENGINE_STOP, 0.8F, 1.1F);
    }

    private void setParts(int count) {
        level.setBlock(worldPosition, getBlockState().setValue(AssembledEngineBlock.PARTS, count), Block.UPDATE_ALL);
        rejoin(); // o virabrequim poe ou tira as pontas de eixo
        Effects.play(level, worldPosition, ModSounds.HOLD, 0.7F, 0.8F + 0.1F * count);
    }

    /** Encaixa a peca certa; completo, aceita carvao e, gasto, pistoes novos. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        EnginePlan.Step next = missing();
        if (next == null) {
            return repair(stack, player) || super.useItem(stack, player);
        }
        if (!stack.is(next.item().get()) || stack.getCount() < next.count()) {
            return EnginePlan.isPart(stack) || isFuel(stack); // o aviso diz o que falta antes
        }
        stack.consume(next.count(), player);
        setParts(getBlockState().getValue(AssembledEngineBlock.PARTS) + 1);
        return true;
    }

    private boolean repair(ItemStack stack, Player player) {
        ItemStack spares = plan().spares();
        if (!stack.is(spares.getItem())) {
            return false;
        }
        if (!running() && health.wear() >= EngineHealth.REPAIRABLE && stack.getCount() >= spares.getCount()) {
            stack.consume(spares.getCount(), player);
            health.repair();
            setChanged();
            Effects.play(level, worldPosition, ModSounds.HOLD, 0.7F, 1.2F);
        }
        return true;
    }

    /** A chave, com o motor fora de um veiculo. */
    @Override
    public Component useEmptyHand(Player player) {
        if (missing() == null && !plan().size().jet()) {
            if (running() || hasFuel()) {
                setRunning(!running());
            } else {
                Effects.play(level, worldPosition, ModSounds.REFUSE, 0.7F, 1.0F);
                return Component.translatable("vehicle.mechanica.build.no_coal");
            }
        }
        return report();
    }

    /** Tira a ultima peca, com o motor parado. O carvao sai antes. */
    @Override
    public Component useSneaking(Player player) {
        int done = Math.min(getBlockState().getValue(AssembledEngineBlock.PARTS), plan().steps().size());
        if (running()) {
            return Component.translatable("vehicle.mechanica.build.stop_first");
        }
        if (done > 0) {
            dropContents();
            empty();
            player.getInventory().placeItemBackInInventory(new ItemStack(plan().steps().get(done - 1).item().get(), plan().steps().get(done - 1).count()));
            setParts(done - 1);
        }
        return report();
    }

    @Override
    public Component report() {
        EnginePlan.Step next = missing();
        if (next != null) {
            return Component.translatable("vehicle.mechanica.build", getBlockState().getValue(AssembledEngineBlock.PARTS), plan().steps().size(), AssembledEngineBlock.name(next));
        }
        MutableComponent text = super.report().copy().append(" · ").append(Component.translatable("vehicle.mechanica.build.heat", Math.round(Temperature.kelvinToCelsius(health.kelvin()))));
        if (health.wear() >= EngineHealth.REPAIRABLE) {
            ItemStack spares = plan().spares();
            text.append(" · ").append(Component.translatable("vehicle.mechanica.build.repair", Math.round(100.0 * health.wear()), AssembledEngineBlock.name(spares.getItem(), spares.getCount())));
        }
        if (plan().size().jet()) {
            return text;
        }
        text.append(" · ");
        return running() ? text.append(Component.translatable("vehicle.mechanica.build.running", Math.round(Math.max(0.0, shaftState().powerWatts()) / 1000.0), Math.round(benchWatts() / 1000.0)))
                : text.append(Component.translatable("vehicle.mechanica.build.off"));
    }

    // ---------- guardar ----------

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (health.wear() > 0.0) {
            components.set(ModDataComponents.ENGINE_WEAR.get(), health.wear());
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        double wear = input.getOrDefault(ModDataComponents.ENGINE_WEAR.get(), 0.0);
        health = new EngineHealth(plan().size(), health.kelvin(), Math.clamp(wear, 0.0, 1.0));
        setChanged();
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        tag.putDouble(KELVIN, health.kelvin());
        tag.putDouble(WEAR, health.wear());
    }

    /** Motores de antes deste calculo nao tem os dois numeros: comecam frios e novos. */
    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        super.readData(tag, registries);
        double kelvin = tag.contains(KELVIN) ? tag.getDouble(KELVIN) : ambient();
        double wear = tag.getDouble(WEAR);
        if (!EngineHealth.valid(kelvin, wear)) {
            throw new DataCorruptionException("Motor invalido: " + kelvin + " K, desgaste " + wear);
        }
        health = new EngineHealth(plan().size(), kelvin, wear);
    }
}
