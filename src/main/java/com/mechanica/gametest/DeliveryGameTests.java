package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.registry.ModItems;
import com.mechanica.world.delivery.Contract;
import com.mechanica.world.delivery.ContractMaker;
import com.mechanica.world.delivery.Deliveries;
import com.mechanica.world.delivery.FreightCrateBlock;
import com.mechanica.world.delivery.HeavyLoad;
import com.mechanica.world.delivery.Ledger;
import com.mechanica.world.delivery.LoadSize;
import com.mechanica.world.delivery.LodeKind;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Entregas, do pedido ao aldeao, com os cliques de um jogador. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeliveryGameTests {
    private static final BlockPos SPOT = new BlockPos(4, 2, 4);
    private static final double FAR = 400.0;

    private DeliveryGameTests() {}

    private static FakePlayer person(GameTestHelper helper, String name) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(("mechanica:" + name).getBytes()), name));
        player.getInventory().clearContent();
        return player;
    }

    private static ItemStack find(FakePlayer player, net.minecraft.world.item.Item item) {
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static String here(GameTestHelper helper) {
        return helper.getLevel().dimension().location().toString();
    }

    /** Aceitar, encaixotar longe, por no chao, quebrar, e entregar ao aldeao: o caixote e o mesmo o tempo todo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void aCrateGoesFromTheOrderToTheVillager(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = person(helper, "carteiro");
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, SPOT);
        BlockPos village = villager.blockPosition();
        Contract order = new Contract(UUID.randomUUID(), Contract.Kind.VILLAGE, "minecraft:coal", 64, 1, LoadSize.MEDIUM, here(helper), village.getX(), village.getZ());
        Deliveries.accept(player, order);
        ItemStack waybill = find(player, ModItems.WAYBILL.get());
        helper.assertTrue(!waybill.isEmpty(), "sem guia");
        player.getInventory().add(new ItemStack(Items.COAL, 64));
        player.getInventory().add(new ItemStack(Items.COAL, 6));

        player.moveTo(village.getX() + 2.0, village.getY(), village.getZ());
        Deliveries.pack(player, waybill.get(ModDataComponents.WAYBILL.get()));
        helper.assertTrue(find(player, ModBlocks.FREIGHT_CRATE.get().asItem()).isEmpty(), "encaixotou na porta da vila");
        player.moveTo(village.getX() + FAR, village.getY(), village.getZ());
        Deliveries.pack(player, waybill.get(ModDataComponents.WAYBILL.get()));
        ItemStack crate = find(player, ModBlocks.FREIGHT_CRATE.get().asItem());
        helper.assertTrue(!crate.isEmpty() && player.getInventory().countItem(Items.COAL) == 6, "nao encaixotou: sobrou " + player.getInventory().countItem(Items.COAL));

        player.moveTo(village.getX() + 2.0, village.getY(), village.getZ());
        BlockPos floor = helper.absolutePos(SPOT.offset(-2, -1, 0));
        level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        crate.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, crate, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
        helper.assertTrue(level.getBlockState(floor.above()).is(ModBlocks.FREIGHT_CRATE.get()) && level.getBlockState(floor.above()).getValue(FreightCrateBlock.LOAD) == LoadSize.MEDIUM.ordinal(), "nao ficou no chao com o peso certo");
        level.destroyBlock(floor.above(), true);
        ItemStack dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(floor.above()).inflate(2.0)).stream().map(ItemEntity::getItem).filter(s -> s.is(ModBlocks.FREIGHT_CRATE.get().asItem())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(dropped.has(ModDataComponents.CRATE.get()), "o caixote esqueceu o pedido");

        player.setItemInHand(InteractionHand.MAIN_HAND, dropped.copy());
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        Ledger ledger = Deliveries.ledger(player);
        helper.assertTrue(ledger.completed() == 1 && ledger.active().isEmpty() && player.getMainHandItem().isEmpty(), "nao recebeu: " + ledger.completed());
        helper.assertTrue(find(player, ModItems.WAYBILL.get()).isEmpty(), "a guia ficou");
        helper.succeed();
    }

    /** Agachado e de mao vazia: o primeiro clique mostra o pedido, o segundo aceita, e a troca comum nao abre. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void aVillagerAsksForCargo(GameTestHelper helper) {
        FakePlayer player = person(helper, "viajante");
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, SPOT);
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        player.moveTo(villager.getX() + 1.0, villager.getY(), villager.getZ());
        player.setShiftKeyDown(true);
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(Deliveries.ledger(player).active().isEmpty(), "aceitou sem perguntar");
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(Deliveries.ledger(player).active().size() == 1 && Deliveries.ledger(player).active().get(0).contract().item().equals("minecraft:wheat"), "o fazendeiro nao pediu trigo");
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(Deliveries.ledger(player).active().size() == 1, "pediu duas vezes no mesmo dia");
        player.setShiftKeyDown(false);
        helper.succeed();
    }

    /** Os blocos de jazida entregues no quadro contam um a um; o que ninguem pediu fica na mao. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void theBoardTakesLodes(GameTestHelper helper) {
        FakePlayer player = person(helper, "minerador");
        helper.setBlock(SPOT, ModBlocks.CONTRACT_BOARD.get());
        BlockPos board = helper.absolutePos(SPOT);
        Contract order = ContractMaker.lode("teste", helper.getLevel().getGameTime(), 0, LodeKind.IRON, here(helper), board.getX(), board.getZ());
        Deliveries.accept(player, order);
        player.moveTo(board.getX() + 1.0, board.getY(), board.getZ());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(board), Direction.NORTH, board, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.COAL_LODE.get()));
        helper.getLevel().getBlockState(board).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && Deliveries.ledger(player).completed() == 0, "aceitou carvao no lugar de ferro");
        for (int i = 0; i < order.crates(); i++) {
            helper.assertTrue(Deliveries.ledger(player).completed() == 0, "terminou cedo");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.IRON_LODE.get()));
            helper.getLevel().getBlockState(board).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "nao recebeu o bloco " + i);
        }
        helper.assertTrue(Deliveries.ledger(player).completed() == 1, "o pedido nao terminou");
        helper.succeed();
    }

    /** Carga pesada deixa lento; sem ela, tudo volta ao normal. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void heavyLoadsSlowYouDown(GameTestHelper helper) {
        FakePlayer player = person(helper, "carregador");
        double before = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.tickCount = 0;
        player.getInventory().add(new ItemStack(ModBlocks.IRON_LODE.get()));
        HeavyLoad.tick(player);
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < 0.5 * before, "a carga nao pesa");
        player.getInventory().clearContent();
        HeavyLoad.tick(player);
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) == before, "continuou lento");
        helper.succeed();
    }

    /** As jazidas estao no jogo: estrutura registrada e rochedo com minerio. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void lodesAreInTheWorld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (LodeKind kind : LodeKind.values()) {
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(ResourceKey.create(Registries.STRUCTURE, Ids.id(kind.id()))), kind + " sem estrutura");
            StructureTemplate rock = level.getStructureManager().get(Ids.id(kind.id())).orElse(null);
            helper.assertTrue(rock != null, kind + " sem modelo");
            int ore = rock.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), kind == LodeKind.COAL ? ModBlocks.COAL_LODE.get() : kind == LodeKind.COPPER ? ModBlocks.COPPER_LODE.get() : ModBlocks.IRON_LODE.get()).size();
            helper.assertTrue(ore >= 40, kind + " com " + ore + " blocos de minerio");
        }
        helper.succeed();
    }
}
