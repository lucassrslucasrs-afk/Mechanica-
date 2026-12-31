package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Exoarmadura no jogo de verdade: protecao pelo estado, bracadeiras no peitoral, golpe, queda e o estado salvo no item. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExoArmorGameTests {
    private ExoArmorGameTests() {}

    private static double armor(ItemStack stack) {
        double[] sum = {0};
        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY)
                .forEach(EquipmentSlot.CHEST, (attr, mod) -> {
                    if (attr.is(Attributes.ARMOR)) {
                        sum[0] += mod.amount();
                    }
                });
        return sum[0];
    }

    /** O peitoral protege conforme a integridade, ganha a armadura das bracadeiras montadas e devolve elas com o estado. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void chestplateCarriesTheArms(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        ExoStacks.refresh(chest);
        helper.assertTrue(Math.abs(armor(chest) - 7.0) < 1e-6, "peitoral novo: 7, deu " + armor(chest));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        ItemStack arms = new ItemStack(ExoItems.ARMS.get());
        ExoStacks.set(arms, new ExoCondition(0.5, 0.8));
        player.setItemInHand(InteractionHand.MAIN_HAND, arms);
        arms.use(player.level(), player, InteractionHand.MAIN_HAND);
        ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(ExoStacks.arms(worn) != null && Math.abs(ExoStacks.arms(worn).mechanism() - 0.8) < 1e-9, "bracadeiras nao montaram com o estado delas");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "as bracadeiras deviam sair da mao");
        double expected = 7.0 + 1.0 * (0.25 + 0.75 * 0.5);
        helper.assertTrue(Math.abs(armor(worn) - expected) < 1e-6, "peitoral com bracadeiras meio amassadas: " + expected + ", deu " + armor(worn));
        ExoStacks.set(worn, new ExoCondition(0.0, 1.0));
        helper.assertTrue(Math.abs(armor(worn) - (7.0 * 0.25 + 1.0 * 0.625)) < 1e-6, "destruido ainda protege 25%: deu " + armor(worn));
        helper.succeed();
    }

    /** Um golpe amassa as chapas vestidas; uma queda gasta os amortecedores e chega mais fraca. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void hitsAndFallsWearThePieces(GameTestHelper helper) {
        // um zumbi parado veste a armadura: o jogador de teste do jogo nao recebe dano
        net.minecraft.world.entity.monster.Zombie player = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 2, 2);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ExoItems.HELMET.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        player.hurt(player.damageSources().cactus(), 6.0F); // generico e queda passam por cima da armadura no jogo; cacto nao
        ExoCondition helmet = ExoStacks.condition(player.getItemBySlot(EquipmentSlot.HEAD));
        helper.assertTrue(helmet.integrity() < 1.0 && helmet.mechanism() == 1.0, "o golpe devia amassar so as chapas: " + helmet);
        float before = player.getHealth();
        player.causeFallDamage(6.0F, 1.0F, player.damageSources().fall());
        ExoCondition legs = ExoStacks.condition(player.getItemBySlot(EquipmentSlot.LEGS));
        helper.assertTrue(legs.mechanism() < 1.0, "a queda devia gastar o amortecedor das calcas");
        float lost = before - player.getHealth();
        helper.assertTrue(lost < 3.0F, "6 blocos sem armadura tiram 3 de vida; com amortecedor tirou " + lost);
        player.discard();
        helper.assertTrue(ExoStacks.worn(player).size() == 3 && ExoStacks.worn(player).containsKey(ExoPiece.BOOTS), "pecas vestidas erradas");
        helper.succeed();
    }

    /** A bateria do mod entra no peitoral, paga o consumo, liga a visao noturna e sai com a carga que sobrou. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void batteryPowersTheElectronics(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ExoItems.HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ExoItems.CHESTPLATE.get()));
        ItemStack battery = new ItemStack(com.mechanica.registry.ModBlocks.BATTERIES.get(com.mechanica.electrical.storage.BatteryTier.BASIC).get());
        battery.set(com.mechanica.registry.ModDataComponents.BATTERY.get(), new com.mechanica.electrical.minecraft.PackedBattery(5.0e5, 1.0, 0.0));
        com.mechanica.exoarmor.equipment.ExoBatteries.mount(player, battery);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(ExoStacks.cell(chest) != null && battery.isEmpty(), "a bateria nao entrou no peitoral");
        ItemStack heavy = new ItemStack(com.mechanica.registry.ModBlocks.BATTERIES.get(com.mechanica.electrical.storage.BatteryTier.INDUSTRIAL).get());
        com.mechanica.exoarmor.equipment.ExoBatteries.mount(player, heavy);
        helper.assertTrue(!heavy.isEmpty(), "a industrial pesa 280 kg e nao devia entrar");
        chest.set(com.mechanica.registry.ModDataComponents.EXO_SETTINGS.get(), new com.mechanica.exoarmor.equipment.ExoSettings(com.mechanica.exoarmor.energy.ExoProfile.BALANCED, true));
        double before = ExoStacks.cell(chest).charge().joules();
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        double after = ExoStacks.cell(chest).charge().joules();
        com.mechanica.exoarmor.equipment.ExoPowerState power = ExoStacks.power(chest);
        helper.assertTrue(Math.abs(power.watts() - 39.0F) < 0.01F, "processador, visor, termico, identificacao e visao noturna: 39 W, deu " + power.watts());
        helper.assertTrue(before - after > 39.0 && before - after < 50.0, "1 s a 39 W com perdas: gastou " + (before - after) + " J");
        helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "visao noturna ligada sem efeito");
        helper.assertTrue(com.mechanica.exoarmor.core.ExoWear.felt(ExoStacks.worn(player), ExoStacks.cell(chest).massKg()) > com.mechanica.exoarmor.core.ExoWear.felt(ExoStacks.worn(player)), "a bateria de 40 kg devia pesar");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        helper.assertTrue(Math.abs(ExoStacks.power(chest).watts() - 12.0F) < 0.01F, "sem capacete so o processador fica: " + ExoStacks.power(chest).watts());
        helper.assertTrue(!player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "sem capacete a visao noturna devia apagar");
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, chest.copy());
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ExoStacks.cell(player.getMainHandItem()) == null, "agachado devia tirar a bateria");
        boolean back = false;
        for (ItemStack s : player.getInventory().items) {
            com.mechanica.electrical.minecraft.PackedBattery c = s.get(com.mechanica.registry.ModDataComponents.BATTERY.get());
            back |= c != null && Math.abs(c.joules() - after + 12.0) < 20.0;
        }
        helper.assertTrue(back, "a bateria devia voltar ao inventario com a carga que sobrou");
        helper.succeed();
    }

    private static ItemStack poweredChest() {
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        ExoStacks.setArms(chest, ExoCondition.NEW);
        ExoStacks.setCell(chest, new com.mechanica.exoarmor.equipment.ExoCell(com.mechanica.electrical.storage.BatteryTier.BASIC,
                new com.mechanica.electrical.minecraft.PackedBattery(9.0e5, 1.0, 0.0)));
        return chest;
    }

    /** Andando com a bateria, os motores das pernas cobrem o peso: a lentidao some, o visor ve torque e rotacao e a bateria paga. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void motorsCarryTheWeight(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, poweredChest());
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        player.setOnGround(true);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player); // primeira leitura da posicao
        double charge = ExoStacks.cell(player.getItemBySlot(EquipmentSlot.CHEST)).charge().joules();
        player.setPos(player.getX() + 4.3, player.getY(), player.getZ());
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        com.mechanica.exoarmor.equipment.ExoMechState mech = ExoStacks.mech(chest);
        helper.assertTrue(mech.legs() > 0.99F, "a bateria devia cobrir as pernas: " + mech.legs());
        helper.assertTrue(mech.joint() >= 0 && com.mechanica.exoarmor.mechanics.ExoJoint.values()[mech.joint()].leg() && mech.rpm() > 50.0F && mech.torque() > 1.0F, "articulacao da perna no visor: " + mech);
        double used = charge - ExoStacks.cell(chest).charge().joules();
        helper.assertTrue(used > mech.watts() / 0.80, "a bateria pagou " + used + " J por " + mech.watts() + " W mecanicos");
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoEvents.slowdown(player) < 0.01, "com os motores o peso nao devia pesar: " + com.mechanica.exoarmor.equipment.ExoEvents.slowdown(player));
        helper.assertTrue(mech.kelvinOf(ExoPiece.LEGGINGS.ordinal()) > 0.0F, "temperatura dos motores nao gravada");
        helper.succeed();
    }

    /** Uma manivela girando o carregador enche o volante de quem esta em cima. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2400)
    public static void chargerFillsTheFlywheel(GameTestHelper helper) {
        net.minecraft.core.BlockPos crank = MachineGameTests.at(2);
        net.minecraft.core.BlockPos charger = MachineGameTests.at(3);
        helper.setBlock(crank, com.mechanica.registry.ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.HandCrankBlock.FACING, net.minecraft.core.Direction.WEST));
        helper.setBlock(charger, com.mechanica.registry.ModBlocks.EXO_CHARGER.get());
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        net.minecraft.core.BlockPos top = helper.absolutePos(charger.above());
        player.teleportTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ExoItems.CHESTPLATE.get()));
        helper.onEachTick(() -> {
            ((com.mechanica.industrial.minecraft.HandCrankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(crank))).turn(false);
            player.teleportTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
        });
        helper.succeedWhen(() -> {
            float fly = ExoStacks.mech(player.getItemBySlot(EquipmentSlot.CHEST)).flywheel();
            helper.assertTrue(fly > 200.0F, "o volante tem " + fly + " J");
        });
    }

    private static ItemStack part(com.mechanica.exoarmor.modules.ExoModule m, int count) {
        return new ItemStack(ExoItems.module(m), count);
    }

    /** Modulos entram so onde cabem, mudam a armadura e o consumo, aparecem nos componentes e voltam agachando. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void modulesInstallAndComeBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, poweredChest());
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        ItemStack plates = part(com.mechanica.exoarmor.modules.ExoModule.PLATING, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, plates);
        for (int i = 0; i < 3; i++) {
            com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, plates);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(plates.isEmpty(), "as tres placas deviam entrar");
        helper.assertTrue(ExoStacks.parts(chest).count(com.mechanica.exoarmor.modules.ExoModule.PLATING) == 2, "duas no peitoral (limite)");
        helper.assertTrue(ExoStacks.parts(player.getItemBySlot(EquipmentSlot.LEGS)).count(com.mechanica.exoarmor.modules.ExoModule.PLATING) == 1, "a terceira vai para as calcas");
        helper.assertTrue(Math.abs(armor(chest) - (7.0 + 1.0 + 4.0)) < 1e-6, "peitoral com bracadeiras e duas placas: 12, deu " + armor(chest));
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK3, false); // propulsor e sensor pedem MK-III
        ItemStack sensor = part(com.mechanica.exoarmor.modules.ExoModule.ADV_SENSOR, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, sensor);
        helper.assertTrue(!com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, sensor) && sensor.getCount() == 1, "sensor sem capacete nao entra");
        ItemStack helmet = new ItemStack(ExoItems.HELMET.get());
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        helper.assertTrue(!com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, sensor), "capacete MK-I nao leva sensor avancado");
        ExoStacks.setGen(helmet, com.mechanica.exoarmor.core.ExoGeneration.MK3, false);
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, sensor), "com capacete MK-III entra");
        ItemStack visor = new ItemStack(ExoItems.upgrade(com.mechanica.exoarmor.modules.ExoUpgrade.VISOR));
        ItemStack processor = new ItemStack(ExoItems.upgrade(com.mechanica.exoarmor.modules.ExoUpgrade.PROCESSOR));
        player.setItemInHand(InteractionHand.MAIN_HAND, visor);
        com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, visor);
        player.setItemInHand(InteractionHand.MAIN_HAND, processor);
        com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, processor);
        ItemStack thruster = part(com.mechanica.exoarmor.modules.ExoModule.THRUSTER, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, thruster);
        com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, thruster);
        com.mechanica.exoarmor.modules.ExoLoadout l = ExoStacks.loadout(player);
        helper.assertTrue(Math.abs(l.visorWatts() - 3.0 * 0.75) < 1e-9 && Math.abs(l.processorWatts() - 7.0 * 0.75) < 1e-9 && l.thrust() == 1.0, "componentes nao valeram: " + l);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        com.mechanica.exoarmor.equipment.ExoPowerState power = ExoStacks.power(chest);
        // processador 7 e visor 3 vezes 0,75 da MK-III, termico 3, identificacao 10, o sensor avancado 8 e o capacitor a 1 kW
        helper.assertTrue(Math.abs(power.watts() - 1028.5F) < 0.01F && power.modules() >= 7.99F, "consumo com componentes e sensor: " + power);
        double heavy = com.mechanica.exoarmor.core.ExoWear.felt(ExoStacks.worn(player), l.massKg());
        helper.assertTrue(heavy > com.mechanica.exoarmor.core.ExoWear.felt(ExoStacks.worn(player)), "os modulos deviam pesar");
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, chest.copy());
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND); // primeiro a bateria
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND); // depois o ultimo modulo
        helper.assertTrue(ExoStacks.parts(player.getMainHandItem()).count(com.mechanica.exoarmor.modules.ExoModule.THRUSTER) == 0, "agachado devia tirar o propulsor");
        helper.assertTrue(player.getInventory().contains(new ItemStack(ExoItems.module(com.mechanica.exoarmor.modules.ExoModule.THRUSTER))), "o propulsor devia voltar ao inventario");
        helper.succeed();
    }

    /** A bateria auxiliar segura a principal; o reparador conserta gastando chapa de aco. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void auxBatteryAndRepair(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = poweredChest();
        ExoStacks.setCell(chest, new com.mechanica.exoarmor.equipment.ExoCell(com.mechanica.electrical.storage.BatteryTier.BASIC,
                new com.mechanica.electrical.minecraft.PackedBattery(5.0e5, 1.0, 0.0)));
        ExoStacks.setParts(chest, com.mechanica.exoarmor.modules.ExoParts.EMPTY.with(com.mechanica.exoarmor.modules.ExoModule.AUX_BATTERY)
                .with(com.mechanica.exoarmor.modules.ExoModule.AUTO_REPAIR), false);
        chest.set(com.mechanica.registry.ModDataComponents.EXO_AUX.get(), 1.0e5);
        ExoStacks.set(chest, new ExoCondition(0.5, 1.0));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.getInventory().add(new ItemStack(com.mechanica.registry.ModItems.STEEL_PLATE.get()));
        com.mechanica.exoarmor.equipment.ExoEvents.second(player); // liga a eletronica
        double aux = ExoStacks.aux(player.getItemBySlot(EquipmentSlot.CHEST));
        helper.assertTrue(Math.abs(aux - (1.0e5 - 400.0)) < 1.0, "a auxiliar devia mandar 400 J para a principal a 50%: tem " + aux);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player); // agora o reparador trabalha
        ExoCondition after = ExoStacks.condition(player.getItemBySlot(EquipmentSlot.CHEST));
        helper.assertTrue(Math.abs(after.integrity() - 0.505) < 1e-6, "0,5% por segundo: " + after);
        helper.assertTrue(!player.getInventory().contains(new ItemStack(com.mechanica.registry.ModItems.STEEL_PLATE.get())), "a chapa devia ser gasta");
        helper.succeed();
    }

    /** O ima puxa itens soltos; o armazenamento guarda os itens dentro da peca. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void magnetAndStorage(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        net.minecraft.core.BlockPos at = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        ItemStack chest = poweredChest();
        ExoStacks.setParts(chest, com.mechanica.exoarmor.modules.ExoParts.EMPTY.with(com.mechanica.exoarmor.modules.ExoModule.MAGNET)
                .with(com.mechanica.exoarmor.modules.ExoModule.STORAGE), false);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), at.getX() + 4.5, at.getY(), at.getZ() + 0.5, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE));
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        com.mechanica.exoarmor.equipment.ExoEvents.magnet(player, ExoStacks.loadout(player).magnetRange());
        helper.assertTrue(item.getDeltaMovement().x < -0.2, "o ima devia puxar o item para o jogador: " + item.getDeltaMovement());
        com.mechanica.exoarmor.equipment.ExoStorage.open(player);
        helper.assertTrue(player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, "o armazenamento nao abriu");
        player.containerMenu.getSlot(0).set(new ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
        net.minecraft.world.item.component.ItemContainerContents held = player.getItemBySlot(EquipmentSlot.CHEST).get(DataComponents.CONTAINER);
        helper.assertTrue(held != null && held.copyOne().is(net.minecraft.world.item.Items.DIAMOND) && held.copyOne().getCount() == 3, "os diamantes deviam ficar na peca");
        player.closeContainer();
        item.discard();
        helper.succeed();
    }

    /** O capacitor carrega da bateria; o impulso e o planar gastam dele pela fisica e param quando os propulsores sao desligados. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void thrustersDashAndHover(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack chest = poweredChest();
        ExoStacks.setParts(chest, com.mechanica.exoarmor.modules.ExoParts.EMPTY.with(com.mechanica.exoarmor.modules.ExoModule.THRUSTER), false);
        ExoStacks.setThrust(chest, new com.mechanica.exoarmor.mechanics.ExoThrusters.State(10_000.0, 298.15, 0.0, false));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        double cap = com.mechanica.exoarmor.equipment.ExoEvents.thrust(player, chest).capacitor();
        helper.assertTrue(Math.abs(cap - 10_950.0) < 1.0, "1 s a 1 kW com 95%: devia ter 10950 J, tem " + cap);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoEvents.dash(player), "o impulso devia sair");
        double kg = 70.0 + 14.0 + 6.0 + 40.0 + 4.0; // corpo, peitoral, bracadeiras, bateria, propulsor
        double dashCost = com.mechanica.exoarmor.mechanics.ExoThrusters.dashCost(kg, 5.0);
        double after = com.mechanica.exoarmor.equipment.ExoEvents.thrust(player, chest).capacitor();
        helper.assertTrue(Math.abs(cap - after - dashCost) < 1.0, "impulso de 5 m/s com " + kg + " kg custa " + dashCost + " J, gastou " + (cap - after));
        helper.assertTrue(player.getDeltaMovement().z > 0.24, "devia ir para a frente a 0,25 bloco/tick: " + player.getDeltaMovement());
        helper.assertTrue(!com.mechanica.exoarmor.equipment.ExoEvents.dash(player), "um impulso por segundo");
        player.fallDistance = 8.0F;
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoEvents.hover(player, 5), "planar devia sair");
        helper.assertTrue(player.fallDistance == 0.0F, "planar controla a queda");
        double hovered = after - com.mechanica.exoarmor.equipment.ExoEvents.thrust(player, chest).capacitor();
        helper.assertTrue(Math.abs(hovered - com.mechanica.exoarmor.mechanics.ExoThrusters.hoverCost(kg, 0.25)) < 1.0, "planar 0,25 s gastou " + hovered);
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoEvents.thrust(player, chest).kelvin() > 300.0, "as perdas deviam esquentar os propulsores");
        chest.set(com.mechanica.registry.ModDataComponents.EXO_SETTINGS.get(), ExoStacks.settings(chest).withThrusters(false));
        helper.assertTrue(!com.mechanica.exoarmor.equipment.ExoEvents.hover(player, 5), "desligados nao planam");
        helper.succeed();
    }

    /** O painel tira o modulo escolhido, instala do inventario e o reparador desligado nao gasta chapa. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void panelActions(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = poweredChest();
        ExoStacks.setParts(chest, com.mechanica.exoarmor.modules.ExoParts.EMPTY.with(com.mechanica.exoarmor.modules.ExoModule.AUTO_REPAIR)
                .with(com.mechanica.exoarmor.modules.ExoModule.MAGNET).with(com.mechanica.exoarmor.modules.ExoUpgrade.CORE), false);
        ExoStacks.set(chest, new ExoCondition(0.5, 1.0));
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK3, false); // reparador e ima pedem MK-III e MK-II
        chest.set(com.mechanica.registry.ModDataComponents.EXO_SETTINGS.get(), com.mechanica.exoarmor.equipment.ExoSettings.DEFAULT.withRepair(false));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.getInventory().add(new ItemStack(com.mechanica.registry.ModItems.STEEL_PLATE.get()));
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        helper.assertTrue(ExoStacks.condition(player.getItemBySlot(EquipmentSlot.CHEST)).integrity() == 0.5, "reparador desligado nao conserta");
        helper.assertTrue(player.getInventory().contains(new ItemStack(com.mechanica.registry.ModItems.STEEL_PLATE.get())), "nem gasta chapa");
        int magnet = ExoPiece.CHESTPLATE.ordinal() * 100 + 1;
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoInstall.remove(player, magnet), "o painel devia tirar o ima");
        com.mechanica.exoarmor.modules.ExoParts left = ExoStacks.parts(player.getItemBySlot(EquipmentSlot.CHEST));
        helper.assertTrue(left.modules().equals(java.util.List.of(com.mechanica.exoarmor.modules.ExoModule.AUTO_REPAIR)), "so o ima sai: " + left);
        int core = ExoPiece.CHESTPLATE.ordinal() * 100 + 50 + com.mechanica.exoarmor.modules.ExoUpgrade.CORE.ordinal();
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoInstall.remove(player, core) && !ExoStacks.parts(player.getItemBySlot(EquipmentSlot.CHEST)).has(com.mechanica.exoarmor.modules.ExoUpgrade.CORE), "componente escolhido sai");
        int slot = -1;
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).is(ExoItems.module(com.mechanica.exoarmor.modules.ExoModule.MAGNET))) {
                slot = i;
            }
        }
        helper.assertTrue(slot >= 0, "o ima devia estar no inventario");
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoInstall.installFromSlot(player, slot), "instalar do inventario");
        helper.assertTrue(ExoStacks.parts(player.getItemBySlot(EquipmentSlot.CHEST)).count(com.mechanica.exoarmor.modules.ExoModule.MAGNET) == 1, "ima de volta");
        helper.succeed();
    }

    private static void fill(com.mechanica.exoarmor.crafting.ExoStationBlockEntity be, java.util.List<com.mechanica.exoarmor.crafting.ExoBlueprint.Stage> stages) {
        int slot = 1;
        java.util.Map<String, Integer> need = new java.util.LinkedHashMap<>();
        for (var st : stages) {
            for (var in : st.inputs()) {
                need.merge(in.item(), in.count(), Integer::sum);
            }
        }
        for (var e : need.entrySet()) {
            be.items().setItem(slot++, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(e.getKey())), e.getValue()));
        }
    }

    /** A estacao constroi o capacete em quatro etapas, espera material, e evolui ele para MK-II com a armadura maior. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void stationBuildsAndUpgrades(GameTestHelper helper) {
        net.minecraft.core.BlockPos at = MachineGameTests.at(3);
        helper.setBlock(at, com.mechanica.registry.ModBlocks.EXO_STATION.get());
        var be = (com.mechanica.exoarmor.crafting.ExoStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        var level = helper.getLevel();
        var build = com.mechanica.exoarmor.crafting.ExoStationBlockEntity.registry(level).get(com.mechanica.exoarmor.crafting.ExoStationBlockEntity.find(level, ExoPiece.HELMET, 1));
        helper.assertTrue(build != null && build.stages().size() == 4, "o capacete MK-I devia ter 4 etapas");
        helper.assertTrue(be.build(ExoPiece.HELMET), "devia comecar");
        helper.assertTrue(be.status() == com.mechanica.exoarmor.crafting.ExoStationBlockEntity.Status.NO_MATERIAL, "sem material devia esperar: " + be.status());
        fill(be, build.stages());
        for (var st : build.stages()) {
            be.deliver(0.0); // tira o material da etapa
            helper.assertTrue(be.work().fed(), "a etapa " + st.name() + " devia ter o material");
            be.deliver(st.energyJoules());
        }
        ItemStack helmet = be.items().getItem(com.mechanica.exoarmor.crafting.ExoStationBlockEntity.PIECE);
        helper.assertTrue(helmet.is(ExoItems.HELMET.get()), "o capacete devia sair pronto: " + helmet);
        for (int i = 1; i <= 9; i++) {
            helper.assertTrue(be.items().getItem(i).isEmpty(), "o material devia ser todo gasto");
        }
        var up = com.mechanica.exoarmor.crafting.ExoStationBlockEntity.registry(level).get(com.mechanica.exoarmor.crafting.ExoStationBlockEntity.find(level, ExoPiece.HELMET, 2));
        fill(be, up.stages());
        helper.assertTrue(be.upgrade(), "devia evoluir");
        for (var st : up.stages()) {
            be.deliver(0.0);
            be.deliver(st.energyJoules());
        }
        helmet = be.items().getItem(com.mechanica.exoarmor.crafting.ExoStationBlockEntity.PIECE);
        helper.assertTrue(ExoStacks.gen(helmet) == com.mechanica.exoarmor.core.ExoGeneration.MK2, "devia ser MK-II: " + ExoStacks.gen(helmet));
        double[] sum = {0};
        helmet.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY)
                .forEach(EquipmentSlot.HEAD, (attr, mod) -> {
                    if (attr.is(Attributes.ARMOR)) {
                        sum[0] += mod.amount();
                    }
                });
        helper.assertTrue(Math.abs(sum[0] - 3.0 * 1.15) < 1e-6, "MK-II protege 15% mais: " + sum[0]);
        helper.assertTrue(helmet.getHoverName().getString().contains("MK-II"), "nome com a geracao: " + helmet.getHoverName().getString());
        ExoStacks.set(helmet, new ExoCondition(0.5, 0.5));
        fill(be, java.util.List.of(com.mechanica.exoarmor.crafting.ExoService.REPAIR.stage(com.mechanica.exoarmor.core.ExoGeneration.MK2)));
        helper.assertTrue(be.service(com.mechanica.exoarmor.crafting.ExoService.REPAIR), "devia consertar");
        be.deliver(0.0);
        be.deliver(1.0e6);
        helper.assertTrue(Math.abs(ExoStacks.condition(helmet).integrity() - 0.75) < 1e-9, "conserto devolve 25%: " + ExoStacks.condition(helmet));
        helper.succeed();
    }

    /** O eixo de verdade da energia a estacao: uma manivela girando faz a etapa andar. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 1200)
    public static void stationRunsOnTheShaft(GameTestHelper helper) {
        net.minecraft.core.BlockPos crank = MachineGameTests.at(2);
        net.minecraft.core.BlockPos at = MachineGameTests.at(3);
        helper.setBlock(crank, com.mechanica.registry.ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.HandCrankBlock.FACING, net.minecraft.core.Direction.WEST));
        helper.setBlock(at, com.mechanica.registry.ModBlocks.EXO_STATION.get());
        var be = (com.mechanica.exoarmor.crafting.ExoStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at));
        var level = helper.getLevel();
        fill(be, com.mechanica.exoarmor.crafting.ExoStationBlockEntity.registry(level).get(com.mechanica.exoarmor.crafting.ExoStationBlockEntity.find(level, ExoPiece.BOOTS, 1)).stages());
        be.build(ExoPiece.BOOTS);
        helper.onEachTick(() -> ((com.mechanica.industrial.minecraft.HandCrankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(crank))).turn(false));
        helper.succeedWhen(() -> helper.assertTrue(be.work().energy() > 300.0 && be.watts() > 0.0, "a estacao recebeu " + be.work().energy() + " J do eixo"));
    }

    /** A geracao trava modulos e baterias; a bateria quantica so entra no peitoral MK-IV. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void generationsGateModulesAndBatteries(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ExoItems.CHESTPLATE.get()));
        ItemStack thruster = part(com.mechanica.exoarmor.modules.ExoModule.THRUSTER, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, thruster);
        helper.assertTrue(!com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, thruster), "propulsor nao entra na MK-I");
        ItemStack advanced = new ItemStack(com.mechanica.registry.ModBlocks.BATTERIES.get(com.mechanica.electrical.storage.BatteryTier.ADVANCED).get());
        com.mechanica.exoarmor.equipment.ExoBatteries.mount(player, advanced);
        helper.assertTrue(!advanced.isEmpty(), "a avancada pede MK-II");
        ExoStacks.setGen(player.getItemBySlot(EquipmentSlot.CHEST), com.mechanica.exoarmor.core.ExoGeneration.MK3, false);
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoInstall.install(player, InteractionHand.MAIN_HAND, thruster), "na MK-III entra");
        ItemStack quantum = new ItemStack(ExoItems.QUANTUM_CELL.get());
        com.mechanica.exoarmor.equipment.ExoBatteries.mount(player, quantum);
        helper.assertTrue(!quantum.isEmpty(), "a quantica pede MK-IV");
        ExoStacks.setGen(player.getItemBySlot(EquipmentSlot.CHEST), com.mechanica.exoarmor.core.ExoGeneration.MK4, false);
        com.mechanica.exoarmor.equipment.ExoBatteries.mount(player, quantum);
        com.mechanica.exoarmor.equipment.ExoCell cell = ExoStacks.cell(player.getItemBySlot(EquipmentSlot.CHEST));
        helper.assertTrue(quantum.isEmpty() && cell != null && cell.quantum() && cell.massKg() == 25.0, "a quantica devia entrar: " + cell);
        com.mechanica.exoarmor.modules.ExoLoadout l = ExoStacks.loadout(player);
        helper.assertTrue(l.processorWatts() < 12.0 * 0.61 && l.massKg() < 0.0 + 4.0, "MK-IV gasta menos e pesa menos: " + l.processorWatts() + " W, " + l.massKg() + " kg");
        helper.succeed();
    }

    /** Tudo o que a armadura guarda volta igual do disco e da rede. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void stateSurvivesSaveAndNetwork(GameTestHelper helper) {
        var ops = net.minecraft.nbt.NbtOps.INSTANCE;
        com.mechanica.exoarmor.modules.ExoParts parts = com.mechanica.exoarmor.modules.ExoParts.EMPTY.with(com.mechanica.exoarmor.modules.ExoModule.PLATING)
                .with(com.mechanica.exoarmor.modules.ExoModule.PLATING).with(com.mechanica.exoarmor.modules.ExoUpgrade.CORE);
        roundTrip(helper, com.mechanica.exoarmor.equipment.ExoCodecs.PARTS, com.mechanica.exoarmor.equipment.ExoCodecs.PARTS_STREAM, parts);
        roundTrip(helper, com.mechanica.exoarmor.equipment.ExoSettings.CODEC, com.mechanica.exoarmor.equipment.ExoSettings.STREAM,
                new com.mechanica.exoarmor.equipment.ExoSettings(com.mechanica.exoarmor.energy.ExoProfile.MOBILITY, true, false, true, 3));
        roundTrip(helper, com.mechanica.exoarmor.equipment.ExoThrustState.CODEC, com.mechanica.exoarmor.equipment.ExoThrustState.STREAM,
                new com.mechanica.exoarmor.mechanics.ExoThrusters.State(1234.5, 333.0, 12.0, true));
        roundTrip(helper, com.mechanica.exoarmor.equipment.ExoCell.CODEC, com.mechanica.exoarmor.equipment.ExoCell.STREAM,
                com.mechanica.exoarmor.equipment.ExoCell.quantum(new com.mechanica.electrical.minecraft.PackedBattery(5.0e6, 0.9, 1.0e7)));
        roundTrip(helper, com.mechanica.exoarmor.equipment.ExoPowerState.CODEC, com.mechanica.exoarmor.equipment.ExoPowerState.STREAM,
                new com.mechanica.exoarmor.equipment.ExoPowerState(7, 31.0F, 2.0F, 0.8F, 8, 8.0F));
        // e um item inteiro, com geracao, modulos e estado, pelo codigo de itens do jogo
        ItemStack chest = poweredChest();
        ExoStacks.setParts(chest, parts, false);
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK3, false);
        ExoStacks.set(chest, new ExoCondition(0.4, 0.7));
        net.minecraft.nbt.Tag saved = ItemStack.CODEC.encodeStart(helper.getLevel().registryAccess().createSerializationContext(ops), chest).getOrThrow();
        ItemStack back = ItemStack.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(ops), saved).getOrThrow();
        helper.assertTrue(ExoStacks.gen(back) == com.mechanica.exoarmor.core.ExoGeneration.MK3 && ExoStacks.parts(back).equals(parts)
                && ExoStacks.condition(back).equals(new ExoCondition(0.4, 0.7)) && ExoStacks.cell(back).equals(ExoStacks.cell(chest)), "o peitoral salvo voltou diferente");
        net.minecraft.network.RegistryFriendlyByteBuf buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        ItemStack.STREAM_CODEC.encode(buf, chest);
        ItemStack sent = ItemStack.STREAM_CODEC.decode(buf);
        helper.assertTrue(ExoStacks.gen(sent) == com.mechanica.exoarmor.core.ExoGeneration.MK3 && ExoStacks.parts(sent).equals(parts), "o peitoral pela rede voltou diferente");
        helper.succeed();
    }

    private static <T> void roundTrip(GameTestHelper helper, com.mojang.serialization.Codec<T> codec, net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, T> stream, T value) {
        T disk = codec.parse(net.minecraft.nbt.NbtOps.INSTANCE, codec.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, value).getOrThrow()).getOrThrow();
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
        stream.encode(buf, value);
        T net = stream.decode(buf);
        helper.assertTrue(disk.equals(value) && net.equals(value), value + " -> disco " + disk + ", rede " + net);
    }

    /** Bateria vazia: a eletronica e os motores param, mas a protecao passiva continua. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void emptyBatteryKeepsPassiveProtection(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = poweredChest();
        ExoStacks.setCell(chest, new com.mechanica.exoarmor.equipment.ExoCell(com.mechanica.electrical.storage.BatteryTier.BASIC,
                new com.mechanica.electrical.minecraft.PackedBattery(0.0, 1.0, 0.0)));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        player.setOnGround(true);
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        player.setPos(player.getX() + 4.0, player.getY(), player.getZ());
        com.mechanica.exoarmor.equipment.ExoEvents.second(player);
        com.mechanica.exoarmor.equipment.ExoPowerState power = ExoStacks.power(player.getItemBySlot(EquipmentSlot.CHEST));
        helper.assertTrue(power.mask() == 0 && power.watts() == 0.0F, "bateria vazia: nada liga: " + power);
        helper.assertTrue(ExoStacks.mech(player.getItemBySlot(EquipmentSlot.CHEST)).legs() < 0.01F, "sem energia os motores nao ajudam");
        helper.assertTrue(com.mechanica.exoarmor.equipment.ExoEvents.slowdown(player) > 0.05, "o peso volta a pesar: " + com.mechanica.exoarmor.equipment.ExoEvents.slowdown(player));
        helper.assertTrue(armor(player.getItemBySlot(EquipmentSlot.CHEST)) > 7.0, "a protecao passiva continua: " + armor(player.getItemBySlot(EquipmentSlot.CHEST)));
        helper.succeed();
    }
}
