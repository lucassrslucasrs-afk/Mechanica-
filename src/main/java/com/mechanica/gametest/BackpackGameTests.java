package com.mechanica.gametest;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.minecraft.BackpackData;
import com.mechanica.backpack.minecraft.BackpackEquipment;
import com.mechanica.backpack.minecraft.BackpackItem;
import com.mechanica.backpack.minecraft.BackpackItems;
import com.mechanica.backpack.minecraft.BackpackMenu;
import com.mechanica.backpack.station.BackpackStationBlockEntity;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A Mochila Mecanica no jogo: montar, guardar, regras dos compartimentos, travas contra duplicar e a estacao de montagem. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BackpackGameTests {
    private BackpackGameTests() {}

    private static ItemStack pack(int gen) {
        ItemStack s = new ItemStack(BackpackItems.BACKPACK.get());
        s.set(ModDataComponents.BACKPACK.get(), BackpackData.NEW.withGeneration(gen));
        return s;
    }

    /** Monta, abre, guarda, confere as regras e desmonta com tudo dentro. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void mountStoreAndRemove(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemInHand(InteractionHand.MAIN_HAND, pack(1));
        helper.assertTrue(BackpackEquipment.mount(player, player.getMainHandItem()), "devia montar no peitoral MK-I");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a mochila sai da mao");
        helper.assertTrue(!BackpackEquipment.mount(player, pack(1)), "uma mochila por peitoral");
        helper.assertTrue(BackpackEquipment.open(player) && player.containerMenu instanceof BackpackMenu, "a mochila devia abrir");
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        menu.getSlot(0).set(new ItemStack(Items.COBBLESTONE, 64));
        BackpackData held = player.getItemBySlot(EquipmentSlot.CHEST).get(ModDataComponents.BACKPACK.get());
        helper.assertTrue(held.items().get(0).is(Items.COBBLESTONE), "o item fica gravado no peitoral");
        helper.assertTrue(Math.abs(BackpackEquipment.massKg(chest) - 9.5) < 1e-6, "estrutura 9 kg + pilha cheia 0,5: " + BackpackEquipment.massKg(chest));
        int fuel = BackpackLayout.Compartment.FUEL.slot();
        helper.assertTrue(!menu.getSlot(fuel).mayPlace(new ItemStack(Items.COBBLESTONE)), "pedra nao e combustivel");
        helper.assertTrue(menu.getSlot(fuel).mayPlace(new ItemStack(Items.COAL)), "carvao e combustivel");
        helper.assertTrue(menu.getSlot(BackpackLayout.Compartment.TOOLS.slot()).mayPlace(new ItemStack(Items.IRON_PICKAXE)), "picareta e ferramenta");
        helper.assertTrue(menu.getSlot(BackpackLayout.Compartment.WATER.slot()).mayPlace(new ItemStack(Items.WATER_BUCKET)), "balde d'agua");
        helper.assertTrue(!menu.getSlot(1).mayPlace(pack(1)), "mochila dentro de mochila nao");
        helper.assertTrue(!menu.getSlot(BackpackLayout.FIRST_UPGRADE + 1).isActive(), "a MK-I so libera uma melhoria");
        // carvao do inventario vai direto para o compartimento de combustivel
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 16));
        menu.quickMoveStack(player, BackpackLayout.SIZE);
        helper.assertTrue(menu.getSlot(fuel).getItem().is(Items.COAL) && menu.getSlot(fuel).getItem().getCount() == 16, "o carvao devia ir para o compartimento: " + menu.getSlot(fuel).getItem());
        // o peitoral sai do corpo: a tela deixa de valer e nada mais e gravado
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.assertTrue(!menu.stillValid(player), "sem o peitoral a tela fecha");
        menu.getSlot(2).set(new ItemStack(Items.DIAMOND, 5)); // tentativa de por itens numa copia velha
        helper.assertTrue(chest.get(ModDataComponents.BACKPACK.get()).items().get(2).isEmpty(), "nada pode ser gravado depois que o peitoral saiu");
        player.closeContainer();
        ItemStack back = BackpackEquipment.unmount(chest);
        helper.assertTrue(back.getItem() instanceof BackpackItem && !chest.has(ModDataComponents.BACKPACK.get()), "a mochila sai do peitoral");
        var items = BackpackItem.data(back).items();
        helper.assertTrue(items.get(0).getCount() == 64 && items.get(fuel).getCount() == 16, "tudo volta junto com a mochila");
        helper.succeed();
    }

    /** A mochila pede um peitoral a altura; e o peitoral com ela sobrevive a gravar e ler o mundo. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void needsAStrongChestAndSurvivesSaving(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        helper.assertTrue(!BackpackEquipment.mount(player, pack(3)), "MK-III nao monta num peitoral MK-I");
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK3, false);
        ItemStack mk3 = pack(3);
        helper.assertTrue(BackpackEquipment.mount(player, mk3), "no MK-III monta");
        BackpackEquipment.open(player);
        player.containerMenu.getSlot(BackpackLayout.Compartment.SPARES.slot()).set(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mechanica:bearing")), 8));
        player.closeContainer();
        var saved = chest.save(helper.getLevel().registryAccess());
        ItemStack loaded = ItemStack.parse(helper.getLevel().registryAccess(), saved).orElseThrow();
        BackpackData d = loaded.get(ModDataComponents.BACKPACK.get());
        helper.assertTrue(d != null && d.generation() == 3 && d.items().get(BackpackLayout.Compartment.SPARES.slot()).getCount() == 8, "a mochila volta inteira depois de gravar: " + d);
        helper.succeed();
    }

    private static void fill(BackpackStationBlockEntity be, java.util.List<com.mechanica.exoarmor.crafting.ExoBlueprint.Stage> stages) {
        for (int i = 1; i <= 9; i++) {
            be.items().setItem(i, ItemStack.EMPTY);
        }
        int slot = 1;
        java.util.Map<String, Integer> need = new java.util.LinkedHashMap<>();
        for (var st : stages) {
            for (var in : st.inputs()) {
                need.merge(in.item(), in.count(), Integer::sum);
            }
        }
        for (var e : need.entrySet()) {
            be.items().setItem(slot++, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getKey())), e.getValue()));
        }
    }

    private static void run(BackpackStationBlockEntity be, java.util.List<com.mechanica.exoarmor.crafting.ExoBlueprint.Stage> stages) {
        for (var st : stages) {
            be.deliver(0.0);
            be.deliver(st.energyJoules());
        }
    }

    /** A estacao monta a MK-I em etapas e evolui ate a MK-V sem perder o que esta dentro. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void stationAssemblesAndUpgrades(GameTestHelper helper) {
        BlockPos at = MachineGameTests.at(3);
        helper.setBlock(at, ModBlocks.BACKPACK_STATION.get());
        var be = (BackpackStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        var level = helper.getLevel();
        var build = BackpackStationBlockEntity.registry(level).get(BackpackStationBlockEntity.find(level, 1));
        helper.assertTrue(build != null && build.stages().size() == 3, "a MK-I devia ter 3 etapas");
        helper.assertTrue(be.build(), "devia comecar");
        helper.assertTrue(be.status() == BackpackStationBlockEntity.Status.NO_MATERIAL, "sem material espera: " + be.status());
        fill(be, build.stages());
        run(be, build.stages());
        ItemStack out = be.items().getItem(BackpackStationBlockEntity.PACK);
        helper.assertTrue(out.getItem() instanceof BackpackItem && BackpackItem.data(out).generation() == 1, "a MK-I devia sair pronta: " + out);
        var items = BackpackItem.data(out).items();
        items.set(7, new ItemStack(Items.IRON_INGOT, 20));
        out.set(ModDataComponents.BACKPACK.get(), BackpackItem.data(out).withItems(items));
        for (int to = 2; to <= 5; to++) {
            var up = BackpackStationBlockEntity.registry(level).get(BackpackStationBlockEntity.find(level, to));
            helper.assertTrue(up != null, "falta a montagem da MK-" + to);
            fill(be, up.stages());
            helper.assertTrue(be.upgrade(), "devia evoluir para " + to);
            run(be, up.stages());
            helper.assertTrue(BackpackItem.data(be.items().getItem(BackpackStationBlockEntity.PACK)).generation() == to, "devia ser geracao " + to);
        }
        ItemStack mk5 = be.items().getItem(BackpackStationBlockEntity.PACK);
        helper.assertTrue(BackpackItem.data(mk5).items().get(7).getCount() == 20, "o conteudo atravessa as evolucoes");
        helper.assertTrue(mk5.getHoverName().getString().contains("MK-V"), "nome com a geracao: " + mk5.getHoverName().getString());
        helper.assertTrue(!be.upgrade(), "MK-V e a ultima");
        helper.succeed();
    }
}
