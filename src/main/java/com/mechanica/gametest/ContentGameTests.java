package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.registry.Ids;
import com.mechanica.registry.MechanicaRegistries;
import com.mechanica.registry.ModItems;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** O conteudo carregou inteiro: blocos, receitas, baus e trocas. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ContentGameTests {
    static final String ROOM = "gametest_room";
    private static final BlockPos CENTER = new BlockPos(4, 4, 4);
    private static final int CHEST_ROLLS = 200;

    private ContentGameTests() {}

    private static boolean ours(ResourceLocation id) {
        return id.getNamespace().equals(MechanicaConstants.MOD_ID);
    }

    /** Todo bloco do mod pode ser posto, salvo, lido de volta sem mudar nada, e tirado. */
    @GameTest(template = ROOM)
    public static void everyBlockSurvivesSavingAndLoading(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryAccess access = level.registryAccess();
        BlockPos pos = helper.absolutePos(CENTER);
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!ours(id)) {
                continue;
            }
            seen++;
            helper.setBlock(CENTER, block);
            helper.assertTrue(level.getBlockState(pos).is(block), id + " nao ficou no lugar");
            BlockEntity placed = level.getBlockEntity(pos);
            helper.assertTrue(placed != null || !(block instanceof EntityBlock), id + " sem block entity");
            if (placed != null) {
                CompoundTag saved = placed.saveWithFullMetadata(access);
                BlockEntity loaded = BlockEntity.loadStatic(pos, level.getBlockState(pos), saved.copy(), access);
                helper.assertTrue(loaded != null, id + " nao carrega");
                helper.assertFalse(loaded instanceof PersistentBlockEntity p && p.hasUnreadableData(), id + " nao le o que salvou");
                helper.assertTrue(saved.equals(loaded.saveWithFullMetadata(access)), id + " muda ao salvar de novo");
            }
            helper.setBlock(CENTER, Blocks.AIR);
        }
        helper.assertTrue(seen > 0, "nenhum bloco do mod");
        helper.succeed();
    }

    /** O jogo ignora em silencio uma receita ou conquista com erro: aqui a contagem denuncia. */
    @GameTest(template = ROOM)
    public static void everyDataFileLoads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        count(helper, "recipe", level.getRecipeManager().getRecipes().stream().filter(r -> ours(r.id())).count());
        count(helper, "advancement", level.getServer().getAdvancements().getAllAdvancements().stream().filter(a -> ours(a.id())).count());
        RegistryAccess access = level.registryAccess();
        for (ResourceKey<? extends Registry<?>> key : List.of(MechanicaRegistries.MATERIAL_KEY, MechanicaRegistries.PROCESS_KEY, MechanicaRegistries.MACHINING_KEY,
                MechanicaRegistries.CHARGE_KEY, MechanicaRegistries.CASTING_KEY)) {
            count(helper, key.location().getNamespace() + "/" + key.location().getPath(), size(access, key));
        }
        helper.succeed();
    }

    private static long size(RegistryAccess access, ResourceKey<? extends Registry<?>> key) {
        return access.registry(key).orElseThrow().keySet().stream().filter(ContentGameTests::ours).count();
    }

    private static void count(GameTestHelper helper, String folder, long loaded) {
        Map<ResourceLocation, ?> files = helper.getLevel().getServer().getResourceManager().listResources(folder, id -> ours(id) && id.getPath().endsWith(".json"));
        helper.assertTrue(!files.isEmpty() && files.size() == loaded, folder + ": " + loaded + " de " + files.size() + " arquivos");
    }

    /** Os baus do jogo recebem as pecas do mod. */
    @GameTest(template = ROOM)
    public static void chestsHoldParts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(CENTER)))
                .create(LootContextParamSets.CHEST);
        for (String name : List.of("village/village_toolsmith", "village/village_weaponsmith", "village/village_armorer", "abandoned_mineshaft", "shipwreck_supply",
                "underwater_ruin_big", "stronghold_corridor", "stronghold_crossing", "nether_bridge", "bastion_treasure", "bastion_other", "trial_chambers/corridor",
                "trial_chambers/reward", "ancient_city", "end_city_treasure")) {
            LootTable table = level.getServer().reloadableRegistries()
                    .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/" + name)));
            helper.assertTrue(table != LootTable.EMPTY, "bau desconhecido: " + name);
            boolean found = false;
            for (int i = 0; i < CHEST_ROLLS && !found; i++) {
                found = table.getRandomItems(params).stream().anyMatch(s -> ours(BuiltInRegistries.ITEM.getKey(s.getItem())));
            }
            helper.assertTrue(found, "nada do mod em " + name);
        }
        helper.succeed();
    }

    /** Um ferramenteiro de nivel 2 pode comprar aco. */
    @GameTest(template = ROOM)
    public static void villagersBuySteel(GameTestHelper helper) {
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, CENTER);
        ItemStack steel = new ItemStack(ModItems.STEEL_INGOT.get(), 1);
        for (VillagerTrades.ItemListing listing : VillagerTrades.TRADES.get(VillagerProfession.TOOLSMITH).get(2)) {
            MerchantOffer offer = listing.getOffer(villager, helper.getLevel().getRandom());
            if (offer != null && offer.getBaseCostA().is(steel.getItem())) {
                helper.succeed();
                return;
            }
        }
        helper.fail("sem troca de aco em " + Ids.id("village"));
    }
}
