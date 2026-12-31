package com.mechanica.showcase;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Com [exo] na mensagem do envio: tres suportes de armadura com a exoarmadura (parada, andando e sem bracadeiras) e uma volta. */
final class ExoTour {
    private static final int FRAMES = 20;
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private int frame;
    private int since;
    private BlockPos o;

    ExoTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    /** Com [exohud]: o jogador veste tudo com bateria e visao noturna, de noite, olhando um aldeao. */
    private static final boolean HUD = String.valueOf(System.getenv("VITRINE_MSG")).contains("[exohud]") || String.valueOf(System.getenv("VITRINE_MSG")).contains("[exopanel]");
    /** Com [exopanel]: depois do visor, as seis abas do painel e um salto com os propulsores. */
    private static final boolean PANEL = String.valueOf(System.getenv("VITRINE_MSG")).contains("[exopanel]");

    boolean run(Minecraft game) {
        if (HUD) {
            return hud(game);
        }
        tick++;
        if (tick == 1) {
            o = game.player.blockPosition().offset(0, 0, 8);
            BlockPos at = o;
            game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld(), at));
            return true;
        }
        if (tick < 80) {
            return true;
        }
        Vec3 center = Vec3.atBottomCenterOf(o).add(0, 1.1, 0);
        if (frame < FRAMES) {
            if (since == 0) {
                double a = Math.PI + 2 * Math.PI * frame / FRAMES;
                Vec3 eye = center.add(Math.sin(a) * 4.2, 0.8, Math.cos(a) * 4.2);
                game.getSingleplayerServer().execute(() -> {
                    ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 0.0F);
                });
            }
            since++;
            if (since == 3) {
                game.player.lookAt(EntityAnchorArgument.Anchor.EYES, center);
            }
            if (since == 7) {
                camera.accept(game, String.format("exo_volta_%02d", frame));
                frame++;
                since = 0;
            }
            return true;
        }
        if (GEN) { // depois da volta, a tela da estacao
            since++;
            if (since == 2) {
                game.getSingleplayerServer().execute(() -> {
                    ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    BlockPos st = o.offset(0, 0, 2);
                    if (p.level().getBlockEntity(st) instanceof com.mechanica.exoarmor.crafting.ExoStationBlockEntity be) {
                        p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, pl) -> new com.mechanica.exoarmor.crafting.ExoStationMenu(id, inv, be),
                                net.minecraft.network.chat.Component.translatable("block.mechanica.exo_station")), buf -> buf.writeBlockPos(st));
                    }
                });
            }
            if (since == 14) {
                camera.accept(game, "exo_estacao_tela");
            }
            if (since == 16) {
                game.setScreen(null);
                game.getSingleplayerServer().execute(() -> {
                    ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    Vec3 eye = Vec3.atBottomCenterOf(o).add(0, 1.6, -3.4);
                    p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 15.0F);
                });
            }
            if (since == 22) {
                camera.accept(game, "exo_geracoes_frente");
            }
            return since < 24;
        }
        return false;
    }

    private static ItemStack chest(boolean arms) {
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        if (arms) {
            ExoStacks.setArms(chest, ExoCondition.NEW);
        }
        return chest;
    }

    private static void build(ServerLevel level, BlockPos o) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        if (GEN) {
            for (int g = 1; g <= 4; g++) {
                ArmorStand s = stand(level, o.offset(-3 + (g - 1) * 2, 0, 0), 0.0, true, g == 2);
                for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ExoStacks.setGen(s.getItemBySlot(slot), com.mechanica.exoarmor.core.ExoGeneration.of(g), false);
                }
                ExoStacks.setGen(s.getItemBySlot(EquipmentSlot.CHEST), com.mechanica.exoarmor.core.ExoGeneration.of(g), true);
            }
            BlockPos st = o.offset(0, 0, 2);
            level.setBlockAndUpdate(st, com.mechanica.registry.ModBlocks.EXO_STATION.get().defaultBlockState());
            level.setBlockAndUpdate(st.below(), com.mechanica.registry.ModBlocks.SHAFT.get().defaultBlockState()
                    .setValue(com.mechanica.industrial.minecraft.AxisPartBlock.AXIS, net.minecraft.core.Direction.Axis.Y));
            if (level.getBlockEntity(st) instanceof com.mechanica.exoarmor.crafting.ExoStationBlockEntity be) {
                ItemStack chest = chest(true);
                ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK2, false);
                ExoStacks.setParts(chest, com.mechanica.exoarmor.modules.ExoParts.EMPTY.with(com.mechanica.exoarmor.modules.ExoModule.AUX_BATTERY)
                        .with(com.mechanica.exoarmor.modules.ExoModule.COOLER).with(com.mechanica.exoarmor.modules.ExoUpgrade.COMPARTMENT), false);
                ExoStacks.set(chest, new ExoCondition(0.82, 0.64));
                be.items().setItem(0, chest);
                be.items().setItem(1, new ItemStack(ExoItems.VERIDIUM_PLATE.get(), 8));
                be.items().setItem(2, new ItemStack(ExoItems.VERIDIUM_INGOT.get(), 2));
                be.items().setItem(3, new ItemStack(com.mechanica.registry.ModItems.PRECISION_GEAR.get(), 2));
                be.items().setItem(4, new ItemStack(ExoItems.module(com.mechanica.exoarmor.modules.ExoModule.THRUSTER)));
                be.upgrade();
                be.deliver(37_000.0);
            }
            return;
        }
        stand(level, o, 0.0, true, false);
        stand(level, o.offset(-2, 0, 1), 30.0, true, true);
        stand(level, o.offset(2, 0, 1), -30.0, false, false);
    }

    /** Com [exomod]: os suportes vestem modulos instalados. */
    private static final boolean MODS = String.valueOf(System.getenv("VITRINE_MSG")).contains("[exomod]");
    /** Com [exogen]: as quatro geracoes lado a lado, a estacao e a tela dela. */
    private static final boolean GEN = String.valueOf(System.getenv("VITRINE_MSG")).contains("[exogen]");

    private static ItemStack with(ItemStack stack, boolean arms, com.mechanica.exoarmor.modules.ExoModule... modules) {
        com.mechanica.exoarmor.modules.ExoParts p = com.mechanica.exoarmor.modules.ExoParts.EMPTY;
        for (com.mechanica.exoarmor.modules.ExoModule m : modules) {
            p = p.with(m);
        }
        ExoStacks.setParts(stack, p, arms);
        return stack;
    }

    private static void mods(ArmorStand s, boolean first) {
        if (first) {
            with(s.getItemBySlot(EquipmentSlot.HEAD), false, com.mechanica.exoarmor.modules.ExoModule.ADV_SENSOR, com.mechanica.exoarmor.modules.ExoModule.PLATING);
            ItemStack chest = with(s.getItemBySlot(EquipmentSlot.CHEST), false, com.mechanica.exoarmor.modules.ExoModule.AUX_BATTERY, com.mechanica.exoarmor.modules.ExoModule.THRUSTER,
                    com.mechanica.exoarmor.modules.ExoModule.COOLER, com.mechanica.exoarmor.modules.ExoModule.PLATING);
            if (ExoStacks.arms(chest) != null) {
                with(chest, true, com.mechanica.exoarmor.modules.ExoModule.MAGNET, com.mechanica.exoarmor.modules.ExoModule.PLATING);
            }
            with(s.getItemBySlot(EquipmentSlot.LEGS), false, com.mechanica.exoarmor.modules.ExoModule.PLATING, com.mechanica.exoarmor.modules.ExoModule.STABILIZER);
            with(s.getItemBySlot(EquipmentSlot.FEET), false, com.mechanica.exoarmor.modules.ExoModule.THRUSTER, com.mechanica.exoarmor.modules.ExoModule.PLATING);
        } else {
            ItemStack chest = with(s.getItemBySlot(EquipmentSlot.CHEST), false, com.mechanica.exoarmor.modules.ExoModule.STORAGE, com.mechanica.exoarmor.modules.ExoModule.MAGNET,
                    com.mechanica.exoarmor.modules.ExoModule.AUTO_REPAIR);
            if (ExoStacks.arms(chest) != null) {
                with(chest, true, com.mechanica.exoarmor.modules.ExoModule.MECH_AMPLIFIER);
            }
            with(s.getItemBySlot(EquipmentSlot.LEGS), false, com.mechanica.exoarmor.modules.ExoModule.COOLER, com.mechanica.exoarmor.modules.ExoModule.MECH_AMPLIFIER);
            with(s.getItemBySlot(EquipmentSlot.FEET), false, com.mechanica.exoarmor.modules.ExoModule.STABILIZER, com.mechanica.exoarmor.modules.ExoModule.MECH_AMPLIFIER);
        }
    }

    private static ArmorStand stand(ServerLevel level, BlockPos at, double yaw, boolean arms, boolean walking) {
        ArmorStand s = EntityType.ARMOR_STAND.create(level);
        s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) yaw + 180.0F, 0.0F);
        s.setShowArms(true);
        s.setNoBasePlate(true);
        s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ExoItems.HELMET.get()));
        s.setItemSlot(EquipmentSlot.CHEST, chest(arms));
        s.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        s.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        if (walking) { // passo: perna e braco opostos para a frente, as hastes saem
            s.setRightLegPose(new Rotations(-35, 0, 0));
            s.setLeftLegPose(new Rotations(30, 0, 0));
            s.setRightArmPose(new Rotations(30, 0, 0));
            s.setLeftArmPose(new Rotations(-35, 0, 0));
        }
        if (MODS) {
            mods(s, yaw == 0.0);
        }
        level.addFreshEntity(s);
        return s;
    }

    private boolean hud(Minecraft game) {
        tick++;
        if (tick == 1) {
            game.getSingleplayerServer().execute(() -> {
                ServerLevel level = game.getSingleplayerServer().overworld();
                ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                level.setDayTime(18000);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ExoItems.HELMET.get()));
                ItemStack chest = chest(true);
                ItemStack battery = new ItemStack(com.mechanica.registry.ModBlocks.BATTERIES.get(com.mechanica.electrical.storage.BatteryTier.BASIC).get());
                battery.set(com.mechanica.registry.ModDataComponents.BATTERY.get(), new com.mechanica.electrical.minecraft.PackedBattery(7.6e5, 1.0, 0.0));
                ExoStacks.setCell(chest, com.mechanica.exoarmor.equipment.ExoBatteries.pack(battery, com.mechanica.electrical.storage.BatteryTier.BASIC));
                chest.set(com.mechanica.registry.ModDataComponents.EXO_SETTINGS.get(), new com.mechanica.exoarmor.equipment.ExoSettings(com.mechanica.exoarmor.energy.ExoProfile.EXPLORATION, true));
                p.setItemSlot(EquipmentSlot.CHEST, chest);
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
                ItemStack boots = new ItemStack(ExoItems.BOOTS.get());
                ExoStacks.set(boots, new ExoCondition(0.62, 0.9));
                p.setItemSlot(EquipmentSlot.FEET, boots);
                p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
                if (PANEL) {
                    with(p.getItemBySlot(EquipmentSlot.HEAD), false, com.mechanica.exoarmor.modules.ExoModule.ADV_SENSOR);
                    with(p.getItemBySlot(EquipmentSlot.CHEST), false, com.mechanica.exoarmor.modules.ExoModule.THRUSTER, com.mechanica.exoarmor.modules.ExoModule.AUX_BATTERY,
                            com.mechanica.exoarmor.modules.ExoModule.COOLER);
                    with(p.getItemBySlot(EquipmentSlot.CHEST), true, com.mechanica.exoarmor.modules.ExoModule.MAGNET);
                    with(p.getItemBySlot(EquipmentSlot.LEGS), false, com.mechanica.exoarmor.modules.ExoModule.PLATING);
                    with(p.getItemBySlot(EquipmentSlot.FEET), false, com.mechanica.exoarmor.modules.ExoModule.THRUSTER);
                    ItemStack c = p.getItemBySlot(EquipmentSlot.CHEST);
                    ExoStacks.setParts(c, ExoStacks.parts(c).with(com.mechanica.exoarmor.modules.ExoUpgrade.CORE), false);
                    c.set(com.mechanica.registry.ModDataComponents.EXO_AUX.get(), 2.1e5);
                    ExoStacks.setThrust(c, new com.mechanica.exoarmor.mechanics.ExoThrusters.State(24_000.0, 318.15, 12.0, false));
                    p.getInventory().setItem(3, new ItemStack(ExoItems.module(com.mechanica.exoarmor.modules.ExoModule.STORAGE)));
                    p.getInventory().setItem(4, new ItemStack(ExoItems.module(com.mechanica.exoarmor.modules.ExoModule.AUTO_REPAIR)));
                    p.getInventory().setItem(5, new ItemStack(ExoItems.upgrade(com.mechanica.exoarmor.modules.ExoUpgrade.DISTRIBUTOR)));
                }
                BlockPos at = p.blockPosition().offset(0, 0, 6);
                net.minecraft.world.entity.npc.Villager v = EntityType.VILLAGER.create(level);
                v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
                v.setNoAi(true);
                level.addFreshEntity(v);
                o = at;
                level.setBlockAndUpdate(at.offset(-2, 0, -2), com.mechanica.registry.ModBlocks.EXO_CHARGER.get().defaultBlockState());
                level.setBlockAndUpdate(at.offset(-2, 0, -1), com.mechanica.registry.ModBlocks.SHAFT.get().defaultBlockState()
                        .setValue(com.mechanica.industrial.minecraft.AxisPartBlock.AXIS, net.minecraft.core.Direction.Axis.Z));
            });
            return true;
        }
        if (tick >= 40 && tick <= 90) { // anda de lado a 4,3 m/s para os motores trabalharem
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.connection.teleport(p.getX() + 0.215, p.getY(), p.getZ(), p.getYRot(), p.getXRot());
            });
        }
        if (tick == 88) {
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atBottomCenterOf(o).add(0, 1.4, 0));
        }
        if (tick == 90) {
            camera.accept(game, "exo_visor_noite");
            game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().overworld().setDayTime(6000));
        }
        if (tick == 130) {
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atBottomCenterOf(o).add(0, 1.4, 0));
            camera.accept(game, "exo_visor_dia");
        }
        if (PANEL && tick >= 150 && tick < 222) {
            int i = (tick - 150) / 12;
            int at = (tick - 150) % 12;
            if (at == 0) {
                game.setScreen(com.mechanica.client.exoarmor.ExoScreen.at(i));
            }
            if (at == 10) {
                camera.accept(game, "exo_painel_" + i);
            }
        }
        if (PANEL && tick == 224) {
            game.setScreen(null);
            game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        }
        if (PANEL && tick >= 232 && tick <= 240) {
            if (tick == 232) {
                game.player.setDeltaMovement(0.0, 0.75, 0.0);
            }
            com.mechanica.exoarmor.equipment.ExoEvents.flames(game.player, 14);
            if (tick == 238) {
                camera.accept(game, "exo_propulsor");
            }
        }
        if (PANEL && tick == 245) {
            game.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        return tick < (PANEL ? 250 : 140);
    }
}
