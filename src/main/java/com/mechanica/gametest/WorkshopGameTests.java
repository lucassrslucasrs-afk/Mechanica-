package com.mechanica.gametest;

import static com.mechanica.gametest.MachineGameTests.at;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.minecraft.TailLightBlock;
import com.mechanica.structures.minecraft.TrimBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.minecraft.Workshop;
import com.mechanica.structures.minecraft.WorkshopNetwork;
import com.mechanica.structures.minecraft.WorkshopNetwork.Action;
import com.mechanica.structures.minecraft.WorkshopView;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.VehicleBuilder.Advice;
import com.mechanica.structures.vehicle.VehicleSheet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A oficina: projetos que custam o que valem, troca de pecas, chassis prontos; e as lanternas. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkshopGameTests {
    private WorkshopGameTests() {}

    private static WorkshopView ask(GameTestHelper helper, BlockPos shop, Player player, Action action, UUID project, BlockPos part, int slot, String name) {
        BlockPos pos = helper.absolutePos(shop);
        return Workshop.ask(helper.getLevel(), pos, player, new WorkshopNetwork.Request(pos, action, project, part, slot, name));
    }

    private static WorkshopView ask(GameTestHelper helper, BlockPos shop, Player player, Action action, UUID project) {
        return ask(helper, shop, player, action, project, BlockPos.ZERO, 0, "");
    }

    /** Oficina virada para o leste, encostada na parede oeste. */
    private static BlockPos shop(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.VEHICLE_WORKSHOP.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        return pos;
    }

    private static int held(Player player) {
        return player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Refazer um projeto gasta exatamente os itens que cairiam dele, e o resultado e igual ao salvo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void aProjectCostsExactlyWhatItIsWorth(GameTestHelper helper) {
        BlockPos shop = shop(helper, at(1).north(3));
        BlockPos cockpit = at(4).above();
        MachineGameTests.drivingPlace(helper, cockpit);
        MachineGameTests.axle(helper, at(4), 1);
        helper.setBlock(at(4), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(5), ModBlocks.HEAVY_CHASSIS.get());
        helper.setBlock(at(4).above().north(), ModBlocks.TRIMS.get(TrimBlock.Kind.DOOR).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(TrimBlock.FINISH, TrimBlock.Finish.WOOD).setValue(TrimBlock.OPEN, true));
        MachineGameTests.engine(helper, at(5).above(2), Direction.EAST); // o carvao de dentro nao e copiado
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TIRES.get(Tire.OFF_ROAD).get()));
        helper.useBlock(at(4).north(), player);
        helper.assertTrue(held(player) == 0, "o pneu nao entrou");
        WorkshopView saved = ask(helper, shop, player, Action.SAVE, WorkshopNetwork.NONE, BlockPos.ZERO, 0, " Teste ");
        helper.assertTrue(saved.open().isPresent() && saved.scene().size() == 8, "nao salvou: " + saved.message().getString() + ", " + saved.scene().size());
        UUID id = saved.open().get();
        for (BlockPos p : List.of(cockpit, cockpit.east(), at(4), at(4).north(), at(4).south(), at(5), at(4).above().north(), at(5).above(2))) {
            helper.getLevel().removeBlockEntity(helper.absolutePos(p));
            helper.setBlock(p, Blocks.AIR);
        }
        WorkshopView poor = ask(helper, shop, player, Action.BUILD, id);
        helper.assertTrue(poor.open().isPresent() && helper.getBlockState(at(3)).isAir(), "construiu sem material");
        saved.needs().forEach(n -> player.getInventory().add(new ItemStack(n.item(), n.count())));
        int paid = held(player);
        ask(helper, shop, player, Action.BUILD, id);
        helper.assertTrue(held(player) == 0, "sobrou " + player.getInventory().items);
        Map<Item, Integer> dropped = new HashMap<>();
        Map<Block, Integer> built = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(at(3).offset(-1, -1, -6), at(8).offset(0, 3, 3))) {
            BlockState s = helper.getBlockState(p);
            if (s.isAir() || !s.getBlock().getDescriptionId().contains(MechanicaConstants.MOD_ID)) {
                continue;
            }
            built.merge(s.getBlock(), 1, Integer::sum);
            Block.getDrops(s, helper.getLevel(), helper.absolutePos(p), helper.getLevel().getBlockEntity(helper.absolutePos(p))).forEach(d -> dropped.merge(d.getItem(), d.getCount(), Integer::sum));
        }
        Map<Item, Integer> needed = new HashMap<>();
        saved.needs().forEach(n -> needed.merge(n.item(), n.count(), Integer::sum));
        helper.assertTrue(dropped.equals(needed), "custou " + needed + " e vale " + dropped);
        helper.assertTrue(paid == dropped.values().stream().mapToInt(Integer::intValue).sum() && built.values().stream().mapToInt(Integer::intValue).sum() == 8, "blocos: " + built);
        WorkshopView again = ask(helper, shop, player, Action.DELETE, id);
        helper.assertTrue(again.projects().stream().noneMatch(e -> e.id().equals(id)), "nao apagou");
        helper.succeed();
    }

    /** Encaixar, substituir e tirar pecas: a velha volta, e so o que e do veiculo se mexe. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void theWorkshopSwapsParts(GameTestHelper helper) {
        BlockPos shop = shop(helper, at(1));
        BlockPos cockpit = at(4).above();
        MachineGameTests.drivingPlace(helper, cockpit);
        MachineGameTests.axle(helper, at(4), 1);
        helper.setBlock(at(4), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(5), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(at(7).above(3), ModBlocks.VEHICLE_FRAME.get()); // solto: nao e do veiculo
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(ModItems.TIRES.get(Tire.ROAD).get()));
        player.getInventory().setItem(1, new ItemStack(ModBlocks.HEAVY_CHASSIS.get(), 2));
        BlockPos wheel = at(4).north().subtract(cockpit);
        ask(helper, shop, player, Action.FIT, WorkshopNetwork.NONE, wheel, 0, "");
        helper.assertTrue(WheelBlock.spec(helper.getBlockState(at(4).north())).tire() == Tire.ROAD && player.getInventory().getItem(0).isEmpty(), "o pneu nao entrou");
        ask(helper, shop, player, Action.REMOVE, WorkshopNetwork.NONE, wheel, 0, "");
        helper.assertTrue(player.getInventory().countItem(ModItems.TIRES.get(Tire.ROAD).get()) == 1 && WheelBlock.spec(helper.getBlockState(at(4).north())).tire() != Tire.ROAD, "o pneu nao saiu");
        BlockPos frame = at(5).subtract(cockpit);
        ask(helper, shop, player, Action.FIT, WorkshopNetwork.NONE, frame, 1, "");
        helper.assertBlockPresent(ModBlocks.HEAVY_CHASSIS.get(), at(5));
        helper.assertTrue(player.getInventory().countItem(ModBlocks.HEAVY_CHASSIS.get().asItem()) == 1 && player.getInventory().countItem(ModBlocks.VEHICLE_FRAME.get().asItem()) == 1, "a troca nao fechou a conta");
        ask(helper, shop, player, Action.FIT, WorkshopNetwork.NONE, at(7).above(3).subtract(cockpit), 1, "");
        helper.assertBlockPresent(ModBlocks.VEHICLE_FRAME.get(), at(7).above(3));
        ask(helper, shop, player, Action.REMOVE, WorkshopNetwork.NONE, frame, 0, "");
        helper.assertBlockPresent(Blocks.AIR, at(5));
        helper.assertTrue(player.getInventory().countItem(ModBlocks.HEAVY_CHASSIS.get().asItem()) == 2, "a peca tirada sumiu");
        helper.succeed();
    }

    /** Os seis chassis prontos se constroem, com um motor na vaga tem tracao e direcao, e montam. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200, batch = "chassis")
    public static void readyMadeChassisAreSound(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        List<WorkshopView.Entry> bases = ask(helper, shop(helper, at(1).above(30)), player, Action.SHOW, WorkshopNetwork.NONE).projects().stream().filter(WorkshopView.Entry::builtIn).toList();
        helper.setBlock(at(1).above(30), Blocks.AIR);
        helper.assertTrue(bases.size() == 6, "ha " + bases.size() + " chassis prontos");
        // onde vai o motor: atras do painel (tras, esquerda, altura sobre as rodas)
        Map<String, BlockPos> room = Map.of("car", new BlockPos(1, 1, 0), "truck", new BlockPos(2, 1, 0), "tractor", new BlockPos(1, 1, 0), "compact", new BlockPos(0, 1, 1), "industrial", new BlockPos(2, 1, 0), "mining", new BlockPos(2, 1, 0));
        StringBuilder wrong = new StringBuilder();
        for (int i = 0; i < bases.size(); i++) {
            BlockPos shop = shop(helper, at(1).above(30 + 30 * i)); // longe uma da outra: cada uma so ve o seu
            String name = bases.get(i).name().substring("chassis.mechanica.".length());
            WorkshopView made = ask(helper, shop, player, Action.BUILD, bases.get(i).id());
            BlockPos cockpit = null;
            for (BlockPos p : BlockPos.betweenClosed(shop.offset(1, 0, -4), shop.offset(20, 4, 4))) {
                if (helper.getBlockState(p).is(ModBlocks.COCKPIT.get())) {
                    cockpit = p.immutable();
                }
            }
            if (cockpit == null) {
                wrong.append(name).append(": nao construiu, ").append(made.message().getString()).append("; ");
                continue;
            }
            // a frente e o leste: tras = -x, esquerda = norte
            int back = name.equals("compact") ? 1 : 0;
            BlockPos hole = new BlockPos(cockpit.getX() + back - room.get(name).getX(), shop.getY() + 1, cockpit.getZ() + (name.equals("compact") ? 1 : 0));
            helper.assertTrue(helper.getBlockState(hole).isAir(), name + ": a vaga do motor nao esta livre, " + helper.getBlockState(hole));
            MachineGameTests.engine(helper, hole, name.equals("compact") ? Direction.SOUTH : Direction.EAST);
            VehicleSheet sheet = ask(helper, shop, player, Action.SHOW, WorkshopNetwork.NONE).sheet().orElse(null);
            if (sheet == null || sheet.driven() == 0 || sheet.topSpeed() < 2.0 || sheet.spareKg() <= 0.0 || sheet.problems().stream().anyMatch(a -> a != Advice.NONE)) {
                wrong.append(name).append(": ").append(sheet).append("; ");
            }
            helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
            StructureManager manager = StructureManager.get(helper.getLevel());
            BlockPos real = helper.absolutePos(cockpit);
            UUID id = manager.nearest(real.getX(), real.getY(), real.getZ(), 8.0).orElse(null);
            if (id == null) {
                wrong.append(name).append(": nao montou; ");
            } else {
                int parts = manager.records().get(id).structure().parts().size();
                if (parts != bases.get(i).blocks() + 1) {
                    wrong.append(name).append(": montou ").append(parts).append(" de ").append(bases.get(i).blocks() + 1).append("; ");
                }
                StructureManager.Disassembly d = manager.disassemble(id);
                if (d.result() == null || d.result().status() != DisassemblyResult.Status.PLACED) {
                    wrong.append(name).append(": nao desmontou; ");
                }
            }
            for (BlockPos p : BlockPos.betweenClosed(shop.offset(0, -1, -4), shop.offset(20, 5, 4))) {
                helper.getLevel().removeBlockEntity(helper.absolutePos(p));
                helper.getLevel().setBlock(helper.absolutePos(p), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** A lanterna acende forte ao frear, fraca com os farois, e volta apagada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 300)
    public static void tailLightsFollowTheBrakes(GameTestHelper helper) {
        BlockPos cockpit = at(3).above();
        MachineGameTests.drivingPlace(helper, cockpit);
        for (int x = 3; x <= 6; x++) {
            helper.setBlock(at(x), x == 6 ? ModBlocks.VEHICLE_FRAME.get() : ModBlocks.STEERING_ROD.get());
        }
        MachineGameTests.axle(helper, at(3), 1);
        MachineGameTests.axle(helper, at(6), 1);
        MachineGameTests.engine(helper, at(5).above(), Direction.EAST);
        helper.setBlock(at(7), ModBlocks.TAIL_LIGHT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(2), ModBlocks.HEADLIGHT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = MachineGameTests.loose(helper);
        helper.assertTrue(id != null, "nao montou");
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            MachineGameTests.seat(helper, id, cockpit);
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(40).thenExecuteFor(5, () -> manager.control(id, new PilotKeys(0, 0, 1), PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(glow(manager, id) == 2, "freando: " + glow(manager, id));
            manager.control(id, PilotKeys.NONE, new PilotActions(false, 0, false, true, false));
        }).thenExecuteFor(5, () -> manager.control(id, new PilotKeys(1, 0, 0), PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(glow(manager, id) == 1, "com farol: " + glow(manager, id));
            manager.control(id, PilotKeys.NONE, new PilotActions(false, 0, false, true, false));
        }).thenExecuteFor(5, () -> manager.control(id, new PilotKeys(1, 0, 0), PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(glow(manager, id) == 0, "apagada: " + glow(manager, id));
            manager.disassemble(id);
        }).thenSucceed();
    }

    private static int glow(StructureManager manager, UUID id) {
        return manager.records().get(id).structure().parts().values().stream().map(p -> p.block().state()).filter(s -> s.getBlock() instanceof TailLightBlock).mapToInt(s -> s.getValue(TailLightBlock.GLOW)).findFirst().orElse(-1);
    }
}
