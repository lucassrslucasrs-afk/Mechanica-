package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.industrial.minecraft.MachineRecipes;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.minecraft.StructureManager;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Conviver: terrenos protegidos por outros mods, quem anda em cima do que se move, receitas para o JEI. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SharedGameTests {
    private SharedGameTests() {}

    private static FakePlayer person(ServerLevel level, String name) {
        return FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("mechanica:" + name).getBytes()), name));
    }

    private static BlockPos glued(GameTestHelper helper, FakePlayer player, BlockPos from, BlockPos to) {
        ItemStack glue = new ItemStack(ModItems.STRONG_GLUE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, glue);
        for (BlockPos p : List.of(helper.absolutePos(from), helper.absolutePos(to))) {
            glue.onItemUseFirst(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, glue, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return helper.absolutePos(from);
    }

    /** Um mod que proibe quebrar ali impede de soltar o corpo; sem ele, solta. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void protectedLandStaysPut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = person(level, "invasor");
        BlockPos at = new BlockPos(3, 2, 3);
        helper.setBlock(at, ModBlocks.PHYSICS_CORE.get());
        helper.setBlock(at.above(), Blocks.OAK_PLANKS);
        BlockPos core = glued(helper, player, at, at.above());
        Consumer<BlockEvent.BreakEvent> guard = e -> {
            if (e.getPlayer() == player) {
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(guard);
        try {
            ((Operable) level.getBlockEntity(core)).useEmptyHand(player);
            helper.assertTrue(level.getBlockState(core).is(ModBlocks.PHYSICS_CORE.get()), "tirou blocos de um terreno protegido");
        } finally {
            NeoForge.EVENT_BUS.unregister(guard);
        }
        ((Operable) level.getBlockEntity(core)).useEmptyHand(player);
        helper.assertTrue(!level.getBlockState(core).is(ModBlocks.PHYSICS_CORE.get()), "sem protecao, devia soltar");
        StructureManager manager = StructureManager.get(level);
        manager.nearest(core.getX() + 0.5, core.getY() + 1.0, core.getZ() + 0.5, 3.0).ifPresent(manager::disassemble);
        helper.succeed();
    }

    /** Um porco parado num estrado que anda vai junto, e nao so na metade do caminho. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void thoseOnTopGoAlong(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        FakePlayer player = person(level, "estrado");
        for (int x = 1; x <= 3; x++) {
            for (int z = 2; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 2, z), x == 2 && z == 3 ? ModBlocks.PHYSICS_CORE.get() : Blocks.PACKED_ICE);
            }
        }
        glued(helper, player, new BlockPos(1, 2, 2), new BlockPos(3, 2, 4));
        BlockPos core = helper.absolutePos(new BlockPos(2, 2, 3));
        ((Operable) level.getBlockEntity(core)).useEmptyHand(player);
        Optional<UUID> raft = manager.nearest(core.getX() + 0.5, core.getY() + 0.5, core.getZ() + 0.5, 3.0);
        helper.assertTrue(raft.isPresent(), "nao soltou");
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 4, 3));
        double[] start = new double[2];
        helper.runAfterDelay(30, () -> {
            start[0] = pig.getX();
            start[1] = manager.records().get(raft.get()).state().position().x();
        });
        for (int i = 31; i <= 70; i++) {
            helper.runAfterDelay(i, () -> manager.push(raft.get(), 1.5 - manager.records().get(raft.get()).state().velocity().x(), 0.0, 0.0));
        }
        helper.runAfterDelay(75, () -> {
            double pigWent = pig.getX() - start[0];
            double raftWent = manager.records().get(raft.get()).state().position().x() - start[1];
            manager.disassemble(raft.get());
            helper.assertTrue(raftWent > 1.5 && Math.abs(pigWent - raftWent) < 0.35, "o estrado andou " + raftWent + " e o porco " + pigWent);
            helper.succeed();
        });
    }

    /** O que o JEI recebe: toda maquina tem receitas, e nenhuma com item vazio. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void everyMachineHasRecipesToShow(GameTestHelper helper) {
        MachineRecipes.of(helper.getLevel().registryAccess()).forEach((machine, recipes) -> {
            helper.assertTrue(!recipes.isEmpty(), machine.getName().getString() + " sem receitas");
            recipes.forEach(r -> helper.assertTrue(r.inputs().stream().allMatch(i -> !i.isEmpty() && i.stream().noneMatch(ItemStack::isEmpty))
                    && !r.outputs().isEmpty() && r.outputs().stream().noneMatch(ItemStack::isEmpty) && r.outputs().size() == r.chances().size(), machine.getName().getString() + " com item vazio"));
        });
        helper.succeed();
    }
}
