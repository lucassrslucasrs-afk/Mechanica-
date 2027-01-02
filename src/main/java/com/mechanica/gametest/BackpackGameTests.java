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

    private static ItemStack cell(com.mechanica.backpack.energy.BackpackCell c, double charge) {
        ItemStack s = new ItemStack(BackpackItems.cell(c));
        s.set(ModDataComponents.BACKPACK_CELL.get(), new com.mechanica.backpack.minecraft.BackpackCodecs.Cell(charge, 0L));
        return s;
    }

    /** MK-II com bateria, lanterna e magnetizador: o controlador liga os dois, gasta da bateria, da numero de serie e puxa itens. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void electricsRunLanternAndMagnet(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK2, false);
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
        items.set(BackpackLayout.Compartment.ENERGY.slot(), cell(com.mechanica.backpack.energy.BackpackCell.INDUSTRIAL, 300_000.0));
        items.set(BackpackLayout.FIRST_UPGRADE, new ItemStack(BackpackItems.LANTERN.get()));
        items.set(BackpackLayout.FIRST_UPGRADE + 1, new ItemStack(BackpackItems.MAGNET.get()));
        var settings = new com.mechanica.backpack.energy.BackpackSettings(com.mechanica.backpack.energy.BackpackSettings.ON, 2, true, 10, false);
        chest.set(ModDataComponents.BACKPACK.get(), new BackpackData(2, net.minecraft.world.item.component.ItemContainerContents.fromItems(items), settings));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        var step = com.mechanica.backpack.minecraft.BackpackPower.step(player, chest, 5.0);
        helper.assertTrue(step.on(com.mechanica.backpack.energy.BackpackLoad.LANTERN) && step.on(com.mechanica.backpack.energy.BackpackLoad.MAGNET), "os dois deviam ligar: " + step);
        helper.assertTrue(Math.abs(step.watts() - (3.0 + 8.0 + 26.0)) < 1e-6, "3 + 8 + 26 W: " + step.watts());
        ItemStack battery = BackpackEquipment.data(chest).items().get(BackpackLayout.Compartment.ENERGY.slot());
        var state = com.mechanica.backpack.minecraft.BackpackBatteryItem.state(battery);
        helper.assertTrue(Math.abs(state.charge() - (300_000.0 - 37.0 * 5.0)) < 1.0, "a bateria devia pagar 185 J: " + state.charge());
        helper.assertTrue(state.serial() != 0L, "a bateria ganha numero de serie");
        var status = chest.get(ModDataComponents.BACKPACK_STATUS.get());
        helper.assertTrue(status != null && status.capacity() == 600_000.0F, "o estado vai para o peitoral: " + status);
        // o magnetizador puxa o que esta a vista e nao o que esta atras da parede
        net.minecraft.world.entity.item.ItemEntity free = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), at.getX() + 4.5, at.getY(), at.getZ() + 0.5, new ItemStack(Items.COBBLESTONE));
        free.setNoPickUpDelay();
        free.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        helper.getLevel().addFreshEntity(free);
        BlockPos wall = new BlockPos(1, 2, 3);
        helper.setBlock(wall, net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(wall.above(), net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(wall.west(), net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(wall.east(), net.minecraft.world.level.block.Blocks.STONE);
        net.minecraft.world.entity.item.ItemEntity hidden = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 4.5, new ItemStack(Items.DIRT));
        hidden.setNoPickUpDelay();
        hidden.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        helper.getLevel().addFreshEntity(hidden);
        com.mechanica.backpack.minecraft.BackpackPower.magnet(player, 10);
        helper.assertTrue(free.getDeltaMovement().x < -0.1, "o item a vista devia vir: " + free.getDeltaMovement());
        helper.assertTrue(hidden.getDeltaMovement().lengthSqr() < 1e-6, "o item atras da parede fica: " + hidden.getDeltaMovement());
        // a lanterna poe a luz na cabeca e tira
        com.mechanica.backpack.minecraft.BackpackPower.light(player, 12);
        BlockPos head = player.blockPosition().above();
        helper.assertTrue(helper.getLevel().getBlockState(head).is(ModBlocks.BACKPACK_LIGHT.get()) && helper.getLevel().getBlockState(head).getValue(com.mechanica.backpack.minecraft.BackpackLightBlock.LEVEL) == 12, "a luz devia estar na cabeca");
        com.mechanica.backpack.minecraft.BackpackPower.light(player, 0);
        helper.assertTrue(helper.getLevel().getBlockState(head).isAir(), "apagada, a luz some");
        free.discard();
        hidden.discard();
        helper.succeed();
    }

    /** Regras das baterias e melhorias; com a tela aberta a carga passa pela tela; os botoes mudam as escolhas. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void batteryRulesAndPanel(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        chest.set(ModDataComponents.BACKPACK.get(), BackpackData.NEW);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        BackpackEquipment.open(player);
        BackpackMenu mk1 = (BackpackMenu) player.containerMenu;
        int energy = BackpackLayout.Compartment.ENERGY.slot();
        helper.assertTrue(!mk1.getSlot(energy).mayPlace(cell(com.mechanica.backpack.energy.BackpackCell.PRIMITIVE, 0)), "a MK-I nao tem sistema eletrico");
        helper.assertTrue(!mk1.getSlot(BackpackLayout.FIRST_UPGRADE).mayPlace(new ItemStack(BackpackItems.LANTERN.get())), "lanterna pede MK-II");
        player.closeContainer();
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK2, false);
        chest.set(ModDataComponents.BACKPACK.get(), BackpackData.NEW.withGeneration(2));
        BackpackEquipment.open(player);
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        helper.assertTrue(menu.getSlot(energy).mayPlace(cell(com.mechanica.backpack.energy.BackpackCell.INDUSTRIAL, 0)), "industrial na MK-II");
        helper.assertTrue(!menu.getSlot(energy).mayPlace(cell(com.mechanica.backpack.energy.BackpackCell.ADVANCED, 0)), "avancada pede MK-III");
        helper.assertTrue(!menu.getSlot(energy).mayPlace(cell(com.mechanica.backpack.energy.BackpackCell.AUXILIARY, 0)), "auxiliar nao e a principal");
        menu.getSlot(BackpackLayout.FIRST_UPGRADE).set(new ItemStack(BackpackItems.LANTERN.get()));
        helper.assertTrue(!menu.getSlot(BackpackLayout.FIRST_UPGRADE + 1).mayPlace(new ItemStack(BackpackItems.LANTERN.get())), "uma lanterna por mochila");
        helper.assertTrue(menu.getSlot(BackpackLayout.FIRST_UPGRADE + 1).mayPlace(cell(com.mechanica.backpack.energy.BackpackCell.PRIMITIVE, 0)), "bateria extra no espaco de melhoria");
        menu.getSlot(energy).set(cell(com.mechanica.backpack.energy.BackpackCell.INDUSTRIAL, 100_000.0));
        menu.clickMenuButton(player, BackpackMenu.LANTERN_MODE); // automatica -> desligada
        menu.clickMenuButton(player, BackpackMenu.LANTERN_MODE); // -> ligada
        helper.assertTrue(BackpackEquipment.data(chest).settings().lantern() == com.mechanica.backpack.energy.BackpackSettings.ON, "o botao liga a lanterna");
        com.mechanica.backpack.minecraft.BackpackPower.step(player, chest, 10.0);
        double inMenu = com.mechanica.backpack.minecraft.BackpackBatteryItem.state(menu.getSlot(energy).getItem()).charge();
        double inChest = com.mechanica.backpack.minecraft.BackpackBatteryItem.state(BackpackEquipment.data(chest).items().get(energy)).charge();
        helper.assertTrue(Math.abs(inMenu - (100_000.0 - 110.0)) < 1.0 && Math.abs(inMenu - inChest) < 1e-6, "com a tela aberta, a carga muda na tela e no peitoral: " + inMenu + " / " + inChest);
        menu.getSlot(3).set(new ItemStack(Items.STICK)); // mexer na tela nao devolve a carga antiga
        double after = com.mechanica.backpack.minecraft.BackpackBatteryItem.state(BackpackEquipment.data(chest).items().get(energy)).charge();
        helper.assertTrue(Math.abs(after - inChest) < 1e-6, "a carga nao volta: " + after);
        player.closeContainer();
        helper.succeed();
    }

    /** O carregador pede da rede so o que as baterias aceitam e entrega com o rendimento de carga. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void chargerFillsBatteries(GameTestHelper helper) {
        BlockPos at = MachineGameTests.at(2);
        helper.setBlock(at, ModBlocks.BACKPACK_CHARGER.get());
        var be = (com.mechanica.backpack.minecraft.BackpackChargerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        be.cells().setItem(0, cell(com.mechanica.backpack.energy.BackpackCell.INDUSTRIAL, 0.0));
        be.charge(helper.getLevel(), 120.0); // pede 200 W
        be.charge(helper.getLevel(), 120.0); // recebe 200 W por 0,5 s
        double c = com.mechanica.backpack.minecraft.BackpackBatteryItem.state(be.cells().getItem(0)).charge();
        helper.assertTrue(Math.abs(c - 200.0 * 0.5 * 0.85) < 1e-3, "200 W por 0,5 s com 85%: " + c);
        helper.assertTrue(com.mechanica.backpack.minecraft.BackpackBatteryItem.state(be.cells().getItem(0)).serial() != 0L, "ganha numero de serie");
        be.charge(helper.getLevel(), 200.0); // tensao acima do maximo: protege
        helper.assertTrue(Math.abs(com.mechanica.backpack.minecraft.BackpackBatteryItem.state(be.cells().getItem(0)).charge() - c) < 1e-6, "acima do maximo nao carrega");
        helper.succeed();
    }

    private static ItemStack wear(ServerPlayer player, int gen, java.util.function.Consumer<net.minecraft.core.NonNullList<ItemStack>> fill) {
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.of(Math.min(gen, 4)), false);
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
        fill.accept(items);
        chest.set(ModDataComponents.BACKPACK.get(), new BackpackData(gen, net.minecraft.world.item.component.ItemContainerContents.fromItems(items)));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        return chest;
    }

    private static ItemStack module(com.mechanica.backpack.propulsion.PropulsionKind kind, com.mechanica.backpack.propulsion.PropulsionState state) {
        ItemStack m = new ItemStack(BackpackItems.module(kind));
        m.set(ModDataComponents.BACKPACK_MODULE.get(), com.mechanica.backpack.minecraft.BackpackModuleData.NEW.withState(state));
        return m;
    }

    private static com.mechanica.backpack.minecraft.BackpackModuleData moduleData(ItemStack chest) {
        for (ItemStack s : BackpackEquipment.data(chest).items()) {
            if (s.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem) {
                return com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(s);
            }
        }
        return null;
    }

    /** Vapor: abastece agua e carvao dos compartimentos; fria nao empurra; quente empurra e zera a queda. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void steamFillsHeatsAndPushes(GameTestHelper helper) {
        ServerPlayer cold = helper.makeMockServerPlayerInLevel();
        ItemStack chest = wear(cold, 2, items -> {
            items.set(BackpackLayout.FIRST_UPGRADE, module(com.mechanica.backpack.propulsion.PropulsionKind.STEAM, com.mechanica.backpack.propulsion.PropulsionState.COLD));
            items.set(BackpackLayout.Compartment.WATER.slot(), new ItemStack(Items.WATER_BUCKET));
            items.set(BackpackLayout.Compartment.FUEL.slot(), new ItemStack(Items.COAL, 4));
        });
        com.mechanica.backpack.minecraft.BackpackPower.tick(cold);
        var items = BackpackEquipment.data(chest).items();
        helper.assertTrue(items.get(BackpackLayout.Compartment.WATER.slot()).is(Items.BUCKET), "o balde d'agua volta vazio: " + items.get(BackpackLayout.Compartment.WATER.slot()));
        helper.assertTrue(items.get(BackpackLayout.Compartment.FUEL.slot()).getCount() == 3, "um carvao vai para a fornalha");
        var md = moduleData(chest);
        helper.assertTrue(md != null && Math.abs(md.state().water() - 5.0) < 1e-6 && md.state().burnJ() > 1.0e7, "caldeira com 5 kg e o calor do carvao: " + md);
        com.mechanica.backpack.minecraft.BackpackPropulsion.input(cold, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(true, 1.0F, 1.0F));
        com.mechanica.backpack.minecraft.BackpackPower.tick(cold);
        var r = com.mechanica.backpack.minecraft.BackpackPropulsion.last(cold);
        helper.assertTrue(r.thrust() == 0.0 && r.status() == com.mechanica.backpack.propulsion.PropulsionSystem.Status.LOW_PRESSURE, "fria nao empurra: " + r.status());
        ServerPlayer hot = helper.makeMockServerPlayerInLevel();
        double k = com.mechanica.backpack.propulsion.SteamBoiler.kelvinAt(8.0);
        wear(hot, 2, it -> it.set(BackpackLayout.FIRST_UPGRADE, module(com.mechanica.backpack.propulsion.PropulsionKind.STEAM,
                new com.mechanica.backpack.propulsion.PropulsionState(5.0, k, 1.0e7, 0, 43e6, 293.15, 0))));
        hot.fallDistance = 10.0F;
        com.mechanica.backpack.minecraft.BackpackPropulsion.input(hot, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(true, 1.0F, 1.0F));
        com.mechanica.backpack.minecraft.BackpackPower.tick(hot);
        r = com.mechanica.backpack.minecraft.BackpackPropulsion.last(hot);
        helper.assertTrue(Math.abs(r.thrust() - com.mechanica.backpack.propulsion.PropulsionKind.STEAM.maxThrust()) < 1.0, "a 8 bar, empuxo total: " + r.thrust());
        helper.assertTrue(hot.fallDistance == 0.0F, "o empuxo zera a queda");
        com.mechanica.backpack.minecraft.BackpackPropulsion.input(hot, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(false, 0.0F, 0.0F));
        com.mechanica.backpack.minecraft.BackpackPower.tick(hot);
        helper.assertTrue(com.mechanica.backpack.minecraft.BackpackPropulsion.last(hot).thrust() == 0.0, "desarmada para");
        helper.succeed();
    }

    /** Eletrica: o empuxo e o que as baterias fornecem, e a energia e cobrada delas. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void electricPaysFromTheBatteries(GameTestHelper helper) {
        ServerPlayer p = helper.makeMockServerPlayerInLevel();
        ItemStack chest = wear(p, 3, items -> {
            items.set(BackpackLayout.FIRST_UPGRADE, module(com.mechanica.backpack.propulsion.PropulsionKind.ELECTRIC, com.mechanica.backpack.propulsion.PropulsionState.COLD));
            items.set(BackpackLayout.Compartment.ENERGY.slot(), cell(com.mechanica.backpack.energy.BackpackCell.ADVANCED, 1_000_000.0));
        });
        com.mechanica.backpack.minecraft.BackpackPower.tick(p); // a primeira conta passa a potencia que sobra
        for (int i = 0; i < 20; i++) {
            com.mechanica.backpack.minecraft.BackpackPropulsion.input(p, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(true, 1.0F, 1.0F));
            com.mechanica.backpack.minecraft.BackpackPower.tick(p);
        }
        var r = com.mechanica.backpack.minecraft.BackpackPropulsion.last(p);
        helper.assertTrue(Math.abs(r.thrust() - 997.0 / 3.0) < 1.0, "1 kW menos os 3 W do controlador: " + r.thrust() + " N");
        com.mechanica.backpack.minecraft.BackpackPower.step(p, chest, 0.0); // cobra o que as ventoinhas gastaram
        double left = com.mechanica.backpack.minecraft.BackpackBatteryItem.state(BackpackEquipment.data(chest).items().get(BackpackLayout.Compartment.ENERGY.slot())).charge();
        helper.assertTrue(Math.abs((1_000_000.0 - left) - 20 * 0.05 * 997.0) < 5.0, "gastou ~997 J: " + (1_000_000.0 - left));
        helper.succeed();
    }

    /** Combustivel: o galao vai para o tanque e a turbina gira devagar ate o empuxo; e so um modulo por mochila. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void fuelSpoolsAndOnlyOneModule(GameTestHelper helper) {
        ServerPlayer p = helper.makeMockServerPlayerInLevel();
        ItemStack chest = wear(p, 3, items -> {
            items.set(BackpackLayout.FIRST_UPGRADE, module(com.mechanica.backpack.propulsion.PropulsionKind.FUEL, com.mechanica.backpack.propulsion.PropulsionState.COLD));
            items.set(BackpackLayout.Compartment.FUEL.slot(), new ItemStack(com.mechanica.registry.ModItems.DIESEL.get(), 2));
        });
        com.mechanica.backpack.minecraft.BackpackPower.tick(p);
        helper.assertTrue(BackpackEquipment.data(chest).items().get(BackpackLayout.Compartment.FUEL.slot()).getCount() == 1, "um galao vai para o tanque");
        com.mechanica.backpack.minecraft.BackpackPropulsion.input(p, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(true, 1.0F, 1.0F));
        com.mechanica.backpack.minecraft.BackpackPower.tick(p);
        double first = com.mechanica.backpack.minecraft.BackpackPropulsion.last(p).thrust();
        for (int i = 0; i < 40; i++) {
            com.mechanica.backpack.minecraft.BackpackPropulsion.input(p, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(true, 1.0F, 1.0F));
            com.mechanica.backpack.minecraft.BackpackPower.tick(p);
        }
        double later = com.mechanica.backpack.minecraft.BackpackPropulsion.last(p).thrust();
        helper.assertTrue(first < 300.0 && later > 2_500.0, "gira devagar: " + first + " -> " + later);
        BackpackEquipment.open(p);
        BackpackMenu menu = (BackpackMenu) p.containerMenu;
        helper.assertTrue(!menu.getSlot(BackpackLayout.FIRST_UPGRADE + 1).mayPlace(new ItemStack(BackpackItems.module(com.mechanica.backpack.propulsion.PropulsionKind.STEAM))), "um modulo de propulsao por mochila");
        helper.assertTrue(!menu.getSlot(BackpackLayout.FIRST_UPGRADE + 1).mayPlace(new ItemStack(BackpackItems.module(com.mechanica.backpack.propulsion.PropulsionKind.HYBRID))), "a hibrida pede MK-IV");
        menu.clickMenuButton(p, BackpackMenu.THRUST_TOGGLE);
        p.closeContainer();
        helper.assertTrue(!moduleData(chest).enabled(), "o botao desliga a propulsao");
        helper.succeed();
    }

    /** Desgaste: voar gasta, peca gasta tira desempenho, o reparo em campo usa a peca do compartimento e a estacao deixa novo. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void wearRepairAndService(GameTestHelper helper) {
        ServerPlayer p = helper.makeMockServerPlayerInLevel();
        var tired = com.mechanica.backpack.minecraft.BackpackModuleData.NEW.withState(com.mechanica.backpack.propulsion.PropulsionState.COLD.withTank(3.0, 43e6)).withWear(0.0, 0.5);
        ItemStack chest = wear(p, 3, items -> {
            ItemStack m = new ItemStack(BackpackItems.module(com.mechanica.backpack.propulsion.PropulsionKind.FUEL));
            m.set(ModDataComponents.BACKPACK_MODULE.get(), tired);
            items.set(BackpackLayout.FIRST_UPGRADE, m);
            items.set(BackpackLayout.Compartment.SPARES.slot(), new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mechanica:bearing")), 3));
        });
        for (int i = 0; i < 60; i++) {
            com.mechanica.backpack.minecraft.BackpackPropulsion.input(p, new com.mechanica.backpack.minecraft.BackpackNetwork.Input(true, 1.0F, 1.0F));
            com.mechanica.backpack.minecraft.BackpackPower.tick(p);
        }
        var r = com.mechanica.backpack.minecraft.BackpackPropulsion.last(p);
        helper.assertTrue(r.thrust() <= 0.5 * com.mechanica.backpack.propulsion.PropulsionKind.FUEL.maxThrust() + 1.0, "turbina gasta: no maximo metade: " + r.thrust());
        helper.assertTrue(com.mechanica.backpack.minecraft.BackpackControls.apply(p, com.mechanica.backpack.minecraft.BackpackControls.FIELD_REPAIR), "o reparo em campo devia dar certo");
        var md = moduleData(chest);
        helper.assertTrue(Math.abs(md.wearA() - 0.25) < 0.01, "turbina +25%: " + md.wearA());
        helper.assertTrue(BackpackEquipment.data(chest).items().get(BackpackLayout.Compartment.SPARES.slot()).getCount() == 2, "gastou um rolamento");
        helper.assertTrue(md.wearB() < 0.5, "voar gastou a alimentacao: " + md.wearB());
        helper.assertTrue(com.mechanica.backpack.minecraft.BackpackControls.apply(p, com.mechanica.backpack.minecraft.BackpackControls.THRUST_MODE), "a tecla troca o modo");
        helper.assertTrue(moduleData(chest).thrustMode() == com.mechanica.backpack.propulsion.ThrustMode.HORIZONTAL, "ascensao -> horizontal: " + moduleData(chest).thrustMode());
        // manutencao completa na estacao
        BlockPos at = MachineGameTests.at(4);
        helper.setBlock(at, ModBlocks.BACKPACK_STATION.get());
        var be = (BackpackStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        ItemStack module = new ItemStack(BackpackItems.module(com.mechanica.backpack.propulsion.PropulsionKind.FUEL));
        module.set(ModDataComponents.BACKPACK_MODULE.get(), tired);
        be.items().setItem(BackpackStationBlockEntity.PACK, module);
        var stages = BackpackStationBlockEntity.service(module);
        fill(be, stages);
        helper.assertTrue(be.service(), "a manutencao devia comecar");
        run(be, stages);
        var fixed = com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(be.items().getItem(BackpackStationBlockEntity.PACK));
        helper.assertTrue(fixed.wearA() == 1.0 && fixed.wearB() == 1.0, "pecas novas: " + fixed);
        helper.assertTrue(fixed.state().tankKg() == 3.0, "o combustivel fica no modulo");
        helper.succeed();
    }

    /** Baias shulker: so na MK-V, guardam no modulo, nada de caixa cheia dentro, tirar o modulo leva os itens. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void shulkerBaysStoreInTheModule(GameTestHelper helper) {
        ServerPlayer weak = helper.makeMockServerPlayerInLevel();
        wear(weak, 4, items -> {});
        com.mechanica.backpack.minecraft.BackpackExpansionMenu.open(weak);
        var mk4 = (com.mechanica.backpack.minecraft.BackpackExpansionMenu) weak.containerMenu;
        helper.assertTrue(!mk4.getSlot(0).mayPlace(new ItemStack(BackpackItems.SHULKER_MODULE.get())), "MK-IV nao tem baias");
        weak.closeContainer();
        ServerPlayer p = helper.makeMockServerPlayerInLevel();
        ItemStack chest = wear(p, 5, items -> {});
        com.mechanica.backpack.minecraft.BackpackExpansionMenu.open(p);
        var menu = (com.mechanica.backpack.minecraft.BackpackExpansionMenu) p.containerMenu;
        int view = BackpackLayout.BAYS;
        helper.assertTrue(!menu.getSlot(view).isActive(), "sem modulo nao ha espacos");
        menu.getSlot(0).set(new ItemStack(BackpackItems.SHULKER_MODULE.get()));
        helper.assertTrue(menu.getSlot(view).isActive(), "com modulo aparecem os 27 espacos");
        menu.getSlot(view).set(new ItemStack(Items.COBBLESTONE, 64));
        menu.getSlot(view + 26).set(new ItemStack(Items.DIAMOND, 64));
        ItemStack stored = BackpackEquipment.data(chest).bayItems().get(0);
        var contents = com.mechanica.backpack.minecraft.ShulkerModuleItem.contents(stored);
        helper.assertTrue(contents.get(0).getCount() == 64 && contents.get(26).is(Items.DIAMOND), "os itens ficam no modulo da baia");
        helper.assertTrue(Math.abs(com.mechanica.backpack.minecraft.ShulkerModuleItem.massKg(stored) - (4.0 + 0.1 * 1.0)) < 1e-6, "10% do peso: " + com.mechanica.backpack.minecraft.ShulkerModuleItem.massKg(stored));
        ItemStack full = new ItemStack(Items.SHULKER_BOX);
        full.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.STONE))));
        helper.assertTrue(!menu.getSlot(view + 1).mayPlace(full), "caixa de shulker cheia nao entra");
        helper.assertTrue(menu.getSlot(view + 1).mayPlace(new ItemStack(Items.SHULKER_BOX)), "vazia entra");
        helper.assertTrue(!menu.getSlot(view + 1).mayPlace(new ItemStack(BackpackItems.SHULKER_MODULE.get())), "modulo dentro de modulo nao");
        helper.assertTrue(!new ItemStack(BackpackItems.SHULKER_MODULE.get()).getItem().canFitInsideContainerItems(), "nem em caixa de shulker ou saco");
        menu.clickMenuButton(p, 1);
        helper.assertTrue(menu.page() == 1 && !menu.getSlot(view).isActive(), "a baia 2 esta vazia");
        menu.clickMenuButton(p, 0);
        ItemStack taken = menu.getSlot(0).remove(1); // tira o modulo da baia
        helper.assertTrue(taken.getItem() instanceof com.mechanica.backpack.minecraft.ShulkerModuleItem
                && com.mechanica.backpack.minecraft.ShulkerModuleItem.contents(taken).get(0).getCount() == 64, "o modulo sai com os itens");
        menu.getSlot(view).set(new ItemStack(Items.GOLD_INGOT, 5)); // sem modulo, nada e guardado
        helper.assertTrue(BackpackEquipment.data(chest).bayItems().get(0).isEmpty(), "a baia ficou vazia");
        helper.assertTrue(!menu.getSlot(view).isActive() && menu.getSlot(view).getItem().isEmpty(), "sem copia velha dos itens");
        BackpackEquipment.open(p);
        helper.assertTrue(!p.containerMenu.getSlot(0).mayPlace(taken), "modulo cheio nao vai para os espacos da mochila");
        p.closeContainer();
        helper.succeed();
    }

    /** A estacao monta o modulo shulker em quatro etapas e nunca usa uma caixa de shulker que tenha itens dentro. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void stationBuildsTheShulkerModule(GameTestHelper helper) {
        BlockPos at = MachineGameTests.at(5);
        helper.setBlock(at, ModBlocks.BACKPACK_STATION.get());
        var be = (BackpackStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        var stages = BackpackStationBlockEntity.SHULKER_STAGES;
        fill(be, stages);
        ItemStack full = new ItemStack(Items.SHULKER_BOX);
        full.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.DIAMOND, 64))));
        be.items().setItem(1, full); // a primeira entrada e a caixa: trocada por uma cheia
        helper.assertTrue(be.shulker(), "devia comecar");
        helper.assertTrue(be.status() == BackpackStationBlockEntity.Status.NO_MATERIAL, "caixa cheia nao conta: " + be.status());
        helper.assertTrue(be.items().getItem(1).getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                .nonEmptyStream().findAny().isPresent(), "a caixa cheia continua inteira");
        be.items().setItem(9, new ItemStack(Items.SHULKER_BOX));
        run(be, stages);
        helper.assertTrue(be.items().getItem(BackpackStationBlockEntity.PACK).is(BackpackItems.SHULKER_MODULE.get()), "o modulo devia sair: " + be.items().getItem(BackpackStationBlockEntity.PACK));
        helper.assertTrue(be.items().getItem(1).is(Items.SHULKER_BOX), "a caixa cheia nao foi gasta");
        helper.succeed();
    }
}
