package com.mechanica.gametest;

import static com.mechanica.gametest.MachineGameTests.at;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.minecraft.TrunkBlockEntity;
import com.mechanica.structures.minecraft.Workshop;
import com.mechanica.structures.minecraft.WorkshopNetwork;
import com.mechanica.structures.minecraft.WorkshopNetwork.Action;
import com.mechanica.structures.minecraft.WorkshopView;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** O que ficou sem teste nos modulos anteriores: despejo em outro veiculo, cacamba cheia, terreno protegido e duas pessoas na oficina. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReviewGameTests {
    /** Faz o papel de um mod de terrenos: ninguem quebra nem poe blocos aqui dentro. */
    private static volatile BoundingBox guarded;
    private static boolean listening;

    private ReviewGameTests() {}

    private static synchronized void guard(BoundingBox box) {
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent e) -> {
                BoundingBox g = guarded;
                if (g != null && g.isInside(e.getPos())) {
                    e.setCanceled(true);
                }
            });
            NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent e) -> {
                BoundingBox g = guarded;
                if (g != null && g.isInside(e.getPos())) {
                    e.setCanceled(true);
                }
            });
        }
        guarded = box;
    }

    private static UUID near(GameTestHelper helper, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(pos));
        return StructureManager.get(helper.getLevel()).nearest(at.x, at.y, at.z, 2.5).orElse(null);
    }

    private static PilotActions dump() {
        return new PilotActions(false, 0, false, false, false, false, false, false, false, false, false, true);
    }

    private static int dirt(TrunkBlockEntity box) {
        int n = 0;
        for (int i = 0; i < box.getContainerSize(); i++) {
            n += box.getItem(i).is(Items.DIRT) ? box.getItem(i).getCount() : 0;
        }
        return n;
    }

    /** Uma cacamba montada despeja no porta-malas de outro veiculo montado embaixo dela, sem cair nada no chao. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void aBucketDumpsIntoAnotherVehicle(GameTestHelper helper) {
        // carrinho no chao: painel e assento em cima, porta-malas onde a cacamba despeja
        BlockPos cart = new BlockPos(6, 3, 4);
        MachineGameTests.drivingPlace(helper, cart);
        helper.setBlock(cart.below(), ModBlocks.STEERING_ROD.get());
        MachineGameTests.axle(helper, cart.below(), 1);
        helper.setBlock(cart.below().east(), ModBlocks.CAR_TRUNK.get());
        helper.setBlock(cart.below().east(2), ModBlocks.CAR_TRUNK.get());
        MachineGameTests.axle(helper, cart.below().east(2), 1);
        helper.useBlock(cart, FakePlayerFactory.getMinecraft(helper.getLevel()));
        UUID carried = near(helper, cart);
        helper.assertTrue(carried != null, "o carrinho nao montou");
        // a outra: um poste com a cacamba no alto, cheia de terra, com a boca para o leste
        BlockPos cockpit = new BlockPos(2, 3, 4);
        MachineGameTests.drivingPlace(helper, cockpit);
        helper.setBlock(cockpit.below(), ModBlocks.STEERING_ROD.get());
        MachineGameTests.axle(helper, cockpit.below(), 1);
        helper.setBlock(new BlockPos(3, 2, 4), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.VEHICLE_FRAME.get());
        MachineGameTests.axle(helper, new BlockPos(4, 2, 4), 1);
        for (BlockPos p : new BlockPos[] {new BlockPos(5, 2, 4), new BlockPos(5, 3, 4), new BlockPos(5, 4, 4), new BlockPos(6, 4, 4)}) {
            helper.setBlock(p, ModBlocks.VEHICLE_FRAME.get());
        }
        BlockPos bucket = new BlockPos(7, 4, 4);
        helper.setBlock(bucket, ModBlocks.DIGGING_BUCKET.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        ((TrunkBlockEntity) helper.getBlockEntity(bucket)).setItem(0, new ItemStack(Items.DIRT, 20));
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        UUID digger = near(helper, cockpit);
        helper.assertTrue(digger != null && !digger.equals(carried), "o poste nao montou");
        StructureManager manager = StructureManager.get(helper.getLevel());
        helper.startSequence().thenIdle(30).thenExecute(() -> manager.control(digger, PilotKeys.NONE, dump())).thenIdle(10).thenExecute(() -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12.0)).isEmpty(), "caiu terra no chao");
            for (UUID id : new UUID[] {digger, carried}) {
                StructureManager.Disassembly d = manager.disassemble(id);
                helper.assertTrue(d.result() != null && d.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou: " + d);
            }
            int got = 0;
            int left = 0;
            for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(8, 6, 8))) {
                if (helper.getBlockState(p).is(ModBlocks.CAR_TRUNK.get())) {
                    got += dirt((TrunkBlockEntity) helper.getBlockEntity(p));
                } else if (helper.getBlockState(p).is(ModBlocks.DIGGING_BUCKET.get())) {
                    left += dirt((TrunkBlockEntity) helper.getBlockEntity(p));
                }
            }
            helper.assertTrue(got == 20 && left == 0, "no porta-malas " + got + ", na cacamba " + left);
        }).thenSucceed();
    }

    /** A cacamba na frente de um carro: cheia nao cava; vazia, nao cava terreno protegido; liberado, cava. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 500)
    public static void aBucketRespectsFullnessAndProtectedLand(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        MachineGameTests.drivingPlace(helper, cockpit);
        for (int x = 2; x <= 6; x++) {
            helper.setBlock(at(x), ModBlocks.STEERING_ROD.get());
        }
        MachineGameTests.axle(helper, at(2), 1);
        MachineGameTests.axle(helper, at(6), 1);
        MachineGameTests.engine(helper, at(4).above(), Direction.EAST);
        BlockPos bucket = at(1);
        helper.setBlock(bucket, ModBlocks.DIGGING_BUCKET.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        TrunkBlockEntity box = (TrunkBlockEntity) helper.getBlockEntity(bucket);
        for (int i = 0; i < box.getContainerSize(); i++) {
            box.setItem(i, new ItemStack(Items.COBBLESTONE)); // cheia: nenhum espaco vazio
        }
        BlockPos soil = new BlockPos(0, 2, 4); // o carro cai dois blocos ate o chao
        helper.setBlock(soil, Blocks.DIRT);
        helper.setBlock(soil.above(), Blocks.DIRT);
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = MachineGameTests.loose(helper);
        helper.assertTrue(id != null, "nao montou");
        PilotKeys ahead = new PilotKeys(1, 0, 0);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            MachineGameTests.seat(helper, id, cockpit);
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(50).thenExecuteFor(80, () -> manager.control(id, ahead, PilotActions.NONE)).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.DIRT, soil);
            helper.assertBlockPresent(Blocks.DIRT, soil.above());
            manager.control(id, PilotKeys.NONE, dump()); // a terra cai no chao, ao lado
            guard(BoundingBox.fromCorners(helper.absolutePos(soil.below()), helper.absolutePos(soil.above(2))));
        }).thenExecuteFor(100, () -> manager.control(id, ahead, PilotActions.NONE)).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.DIRT, soil);
            helper.assertBlockPresent(Blocks.DIRT, soil.above());
            guard(null);
        }).thenExecuteFor(140, () -> manager.control(id, ahead, PilotActions.NONE)).thenExecute(() -> {
            guard(null);
            helper.assertTrue(helper.getBlockState(soil).isAir() || helper.getBlockState(soil.above()).isAir(), "liberado, nao cavou");
            manager.disassemble(id);
        }).thenSucceed();
    }

    /** A oficina tambem respeita terreno protegido: nao troca peca nem constroi la dentro. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void theWorkshopRespectsProtectedLand(GameTestHelper helper) {
        BlockPos shop = at(1).north(3);
        helper.setBlock(shop, ModBlocks.VEHICLE_WORKSHOP.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        BlockPos cockpit = at(4).above();
        MachineGameTests.drivingPlace(helper, cockpit);
        MachineGameTests.axle(helper, at(4), 1);
        helper.setBlock(at(4), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(5), ModBlocks.VEHICLE_FRAME.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(ModBlocks.HEAVY_CHASSIS.get(), 4));
        BlockPos real = helper.absolutePos(shop);
        java.util.function.Function<WorkshopNetwork.Request, WorkshopView> ask = r -> Workshop.ask(helper.getLevel(), real, player, r);
        WorkshopView saved = ask.apply(new WorkshopNetwork.Request(real, Action.SAVE, WorkshopNetwork.NONE, BlockPos.ZERO, 0, "guardado"));
        helper.assertTrue(saved.open().isPresent(), "nao salvou: " + saved.message().getString());
        guard(BoundingBox.fromCorners(helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(8, 8, 8))));
        try {
            WorkshopView fit = ask.apply(new WorkshopNetwork.Request(real, Action.FIT, WorkshopNetwork.NONE, at(5).subtract(cockpit), 0, ""));
            helper.assertBlockPresent(ModBlocks.VEHICLE_FRAME.get(), at(5));
            helper.assertTrue(fit.message().getString().equals(net.minecraft.network.chat.Component.translatable("vehicle.mechanica.protected").getString()), "disse " + fit.message().getString());
            ask.apply(new WorkshopNetwork.Request(real, Action.REMOVE, WorkshopNetwork.NONE, at(5).subtract(cockpit), 0, ""));
            helper.assertBlockPresent(ModBlocks.VEHICLE_FRAME.get(), at(5));
            player.getInventory().add(new ItemStack(ModBlocks.VEHICLE_FRAME.get(), 64));
            player.getInventory().add(new ItemStack(ModBlocks.COCKPIT.get(), 4));
            player.getInventory().add(new ItemStack(ModBlocks.VEHICLE_SEAT.get(), 4));
            player.getInventory().add(new ItemStack(ModBlocks.VEHICLE_WHEEL.get(), 8));
            player.getInventory().add(new ItemStack(ModBlocks.STEERING_ROD.get(), 8));
            int before = player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
            WorkshopView built = ask.apply(new WorkshopNetwork.Request(real, Action.BUILD, saved.open().get(), BlockPos.ZERO, 0, ""));
            helper.assertTrue(player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() == before, "gastou material: " + built.message().getString());
            helper.assertTrue(built.message().getString().equals(net.minecraft.network.chat.Component.translatable("vehicle.mechanica.protected").getString()), "ao construir disse " + built.message().getString());
        } finally {
            guard(null);
        }
        helper.succeed();
    }

    /** Duas pessoas na mesma oficina: uma nao apaga o projeto da outra, e quem constroi paga com o que e seu. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void twoPeopleShareAWorkshop(GameTestHelper helper) {
        BlockPos shop = at(1).north(3);
        helper.setBlock(shop, ModBlocks.VEHICLE_WORKSHOP.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        BlockPos cockpit = at(4).above();
        MachineGameTests.drivingPlace(helper, cockpit);
        MachineGameTests.axle(helper, at(4), 1);
        helper.setBlock(at(4), ModBlocks.STEERING_ROD.get());
        Player ana = helper.makeMockPlayer(GameType.SURVIVAL);
        Player bia = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!ana.getUUID().equals(bia.getUUID()), "as duas sao a mesma pessoa");
        BlockPos real = helper.absolutePos(shop);
        WorkshopView saved = Workshop.ask(helper.getLevel(), real, ana, new WorkshopNetwork.Request(real, Action.SAVE, WorkshopNetwork.NONE, BlockPos.ZERO, 0, "da Ana"));
        UUID id = saved.open().orElseThrow();
        ana.getInventory().add(new ItemStack(ModBlocks.VEHICLE_WHEEL.get(), 5));
        WorkshopView seen = Workshop.ask(helper.getLevel(), real, bia, new WorkshopNetwork.Request(real, Action.DELETE, id, BlockPos.ZERO, 0, ""));
        helper.assertTrue(seen.projects().stream().anyMatch(e -> e.id().equals(id) && !e.mine()), "a Bia apagou o projeto da Ana, ou pode apagar");
        for (BlockPos p : new BlockPos[] {cockpit, cockpit.east(), at(4), at(4).north(), at(4).south()}) {
            helper.setBlock(p, Blocks.AIR);
        }
        saved.needs().forEach(n -> bia.getInventory().add(new ItemStack(n.item(), n.count())));
        WorkshopView built = Workshop.ask(helper.getLevel(), real, bia, new WorkshopNetwork.Request(real, Action.BUILD, id, BlockPos.ZERO, 0, ""));
        helper.assertTrue(bia.getInventory().items.stream().allMatch(ItemStack::isEmpty), "a Bia nao pagou tudo: " + built.message().getString());
        helper.assertTrue(ana.getInventory().countItem(ModBlocks.VEHICLE_WHEEL.get().asItem()) == 5, "gastou da Ana");
        Workshop.ask(helper.getLevel(), real, ana, new WorkshopNetwork.Request(real, Action.DELETE, id, BlockPos.ZERO, 0, ""));
        helper.succeed();
    }
}
