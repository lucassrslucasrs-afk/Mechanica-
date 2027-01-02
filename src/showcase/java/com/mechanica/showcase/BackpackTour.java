package com.mechanica.showcase;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.minecraft.BackpackData;
import com.mechanica.backpack.minecraft.BackpackEquipment;
import com.mechanica.backpack.minecraft.BackpackItems;
import com.mechanica.backpack.station.BackpackStationBlockEntity;
import com.mechanica.backpack.station.BackpackStationMenu;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Com [mochila] na mensagem do envio: a tela da mochila cheia, a tela da estacao de montagem e a estacao no mundo. */
final class BackpackTour {
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private BlockPos station;

    BackpackTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static ServerPlayer player(Minecraft game) {
        return game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    private static void setup(ServerPlayer p, BlockPos st) {
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK3, false);
        NonNullList<ItemStack> items = NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
        Item[] stuff = {Items.COBBLESTONE, Items.OAK_LOG, Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.TORCH, Items.BREAD, Items.DIRT,
                item("mechanica:steel_plate"), item("mechanica:steel_rod"), item("mechanica:copper_wire"), Items.COAL, Items.GLASS, Items.STONE_BRICKS};
        for (int i = 0; i < 31; i++) {
            Item it = stuff[(i * 5) % stuff.length];
            items.set(i, new ItemStack(it, Math.min(it.getDefaultMaxStackSize(), 7 + (i * 13) % 58)));
        }
        items.set(BackpackLayout.Compartment.FUEL.slot(), new ItemStack(Items.COAL, 48));
        items.set(BackpackLayout.Compartment.WATER.slot(), new ItemStack(Items.WATER_BUCKET));
        ItemStack battery = new ItemStack(BackpackItems.cell(com.mechanica.backpack.energy.BackpackCell.ADVANCED));
        battery.set(ModDataComponents.BACKPACK_CELL.get(), new com.mechanica.backpack.minecraft.BackpackCodecs.Cell(960_000.0, 0x4F2A19C3L));
        items.set(BackpackLayout.Compartment.ENERGY.slot(), battery);
        items.set(BackpackLayout.FIRST_UPGRADE, new ItemStack(BackpackItems.LANTERN.get()));
        items.set(BackpackLayout.FIRST_UPGRADE + 1, new ItemStack(BackpackItems.MAGNET.get()));
        ItemStack aux = new ItemStack(BackpackItems.cell(com.mechanica.backpack.energy.BackpackCell.AUXILIARY));
        aux.set(ModDataComponents.BACKPACK_CELL.get(), new com.mechanica.backpack.minecraft.BackpackCodecs.Cell(300_000.0, 0x1B77E0A2L));
        items.set(BackpackLayout.FIRST_UPGRADE + 2, aux);
        items.set(BackpackLayout.Compartment.TOOLS.slot(), new ItemStack(Items.IRON_PICKAXE));
        items.set(BackpackLayout.Compartment.SPARES.slot(), new ItemStack(item("mechanica:bearing"), 12));
        chest.set(ModDataComponents.BACKPACK.get(), new BackpackData(3, net.minecraft.world.item.component.ItemContainerContents.fromItems(items),
                new com.mechanica.backpack.energy.BackpackSettings(com.mechanica.backpack.energy.BackpackSettings.AUTO, 3, true, 12, false)));
        p.setItemSlot(EquipmentSlot.CHEST, chest);
        p.getInventory().setItem(0, new ItemStack(BackpackItems.BACKPACK.get()));
        p.getInventory().setItem(1, new ItemStack(BackpackItems.FRAME.get()));
        p.getInventory().setItem(2, new ItemStack(BackpackItems.COMPARTMENT.get(), 3));
        p.getInventory().setItem(3, new ItemStack(BackpackItems.CONTROL_PANEL.get()));
        p.getInventory().setItem(4, new ItemStack(ModBlocks.BACKPACK_STATION.get()));
        p.level().setBlockAndUpdate(st, ModBlocks.BACKPACK_STATION.get().defaultBlockState());
        p.level().setBlockAndUpdate(st.east(2), ModBlocks.BACKPACK_CHARGER.get().defaultBlockState());
        if (p.level().getBlockEntity(st) instanceof BackpackStationBlockEntity be) {
            ItemStack pack = new ItemStack(BackpackItems.BACKPACK.get());
            pack.set(ModDataComponents.BACKPACK.get(), BackpackData.NEW);
            be.items().setItem(BackpackStationBlockEntity.PACK, pack);
            be.items().setItem(1, new ItemStack(item("mechanica:copper_wire"), 6));
            be.items().setItem(2, new ItemStack(item("mechanica:copper_coil"), 1));
            be.items().setItem(3, new ItemStack(item("mechanica:steel_plate"), 2));
            be.items().setItem(4, new ItemStack(Items.REDSTONE, 4));
            be.upgrade();
            be.deliver(18_000.0); // metade da primeira etapa, como se o eixo ja tivesse girado um pouco
        }
    }

    /** Troca o modulo de propulsao (no terceiro espaco de melhoria), cheio e quente para mostrar. */
    private static void swap(ServerPlayer p, com.mechanica.backpack.propulsion.PropulsionKind kind) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        BackpackData d = chest.get(ModDataComponents.BACKPACK.get());
        var items = d.items();
        ItemStack m = new ItemStack(BackpackItems.module(kind));
        m.set(ModDataComponents.BACKPACK_MODULE.get(), com.mechanica.backpack.minecraft.BackpackModuleData.NEW.withState(
                new com.mechanica.backpack.propulsion.PropulsionState(5.0, com.mechanica.backpack.propulsion.SteamBoiler.kelvinAt(9.0), 1.0e7, 3.0, 43e6, 293.15, 0)).withWear(0.82, 0.64));
        items.set(BackpackLayout.FIRST_UPGRADE + 2, m);
        chest.set(ModDataComponents.BACKPACK.get(), d.withItems(items));
    }

    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            station = game.player.blockPosition().offset(0, 0, 3);
            BlockPos st = station;
            game.getSingleplayerServer().execute(() -> setup(player(game), st));
            return true;
        }
        if (tick == 30) {
            game.getSingleplayerServer().execute(() -> BackpackEquipment.open(player(game)));
        }
        if (tick == 44) {
            camera.accept(game, "mochila_tela");
        }
        if (tick == 46) {
            game.setScreen(null);
        }
        if (tick == 50) {
            BlockPos st = station;
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = player(game);
                if (p.level().getBlockEntity(st) instanceof BackpackStationBlockEntity be) {
                    p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new BackpackStationMenu(id, inv, be), Component.translatable("block.mechanica.backpack_station")),
                            buf -> buf.writeBlockPos(st));
                }
            });
        }
        if (tick == 64) {
            camera.accept(game, "mochila_estacao_tela");
        }
        if (tick == 66) {
            game.setScreen(null);
            Vec3 eye = Vec3.atBottomCenterOf(station).add(1.6, 1.5, -1.9);
            game.getSingleplayerServer().execute(() -> player(game).connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 0.0F));
        }
        if (tick == 72) {
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atBottomCenterOf(station).add(0, 0.6, 0));
        }
        if (tick == 78) {
            camera.accept(game, "mochila_estacao");
        }
        if (tick == 82) {
            Vec3 eye = Vec3.atBottomCenterOf(station).add(-6.0, 1.62, -4.0);
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = player(game);
                p.serverLevel().setDayTime(18000);
                p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 70.0F);
                com.mechanica.backpack.minecraft.BackpackPower.touch(p);
            });
        }
        if (tick == 88) {
            game.getSingleplayerServer().execute(() -> com.mechanica.backpack.minecraft.BackpackPower.touch(player(game)));
        }
        if (tick == 110) {
            camera.accept(game, "mochila_lanterna_noite");
        }
        if (tick == 112) {
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = player(game);
                ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
                BackpackData d = chest.get(ModDataComponents.BACKPACK.get());
                chest.set(ModDataComponents.BACKPACK.get(), d.withSettings(d.settings().nextLantern())); // automatica -> desligada
                com.mechanica.backpack.minecraft.BackpackPower.touch(p);
            });
        }
        if (tick == 130) {
            camera.accept(game, "mochila_lanterna_apagada");
        }
        if (tick == 136) { // voo a vapor: caldeira quente, de dia, no modo sobrevivencia
            Vec3 eye = Vec3.atBottomCenterOf(station).add(-10.0, 1.62, 2.0);
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = player(game);
                p.serverLevel().setDayTime(6000);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
                BackpackData d = chest.get(ModDataComponents.BACKPACK.get());
                var items = d.items();
                ItemStack steam = new ItemStack(BackpackItems.module(com.mechanica.backpack.propulsion.PropulsionKind.STEAM));
                steam.set(ModDataComponents.BACKPACK_MODULE.get(), com.mechanica.backpack.minecraft.BackpackModuleData.NEW.withState(
                        new com.mechanica.backpack.propulsion.PropulsionState(5.0, com.mechanica.backpack.propulsion.SteamBoiler.kelvinAt(9.0), 1.0e7, 0, 43e6, 293.15, 0)));
                items.set(BackpackLayout.FIRST_UPGRADE + 2, steam); // no lugar da auxiliar
                chest.set(ModDataComponents.BACKPACK.get(), d.withItems(items));
                p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 90.0F, 0.0F);
            });
            game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        }
        if (tick == 150) {
            game.player.jumpFromGround();
        }
        if (tick == 153) {
            com.mechanica.client.backpack.BackpackThrustClient.arm();
            game.options.keyJump.setDown(true);
        }
        if (tick == 166) {
            camera.accept(game, "mochila_vapor_subindo");
        }
        if (tick == 160) {
            game.options.keyUp.setDown(true);
        }
        if (tick == 180) {
            camera.accept(game, "mochila_vapor_voando");
        }
        if (tick == 182) {
            game.options.keyJump.setDown(false);
            game.options.keyUp.setDown(false);
        }
        if (tick == 186) {
            game.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (tick == 192) {
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = player(game);
                ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
                ExoStacks.setGen(chest, com.mechanica.exoarmor.core.ExoGeneration.MK4, false);
                BackpackData d = chest.get(ModDataComponents.BACKPACK.get());
                chest.set(ModDataComponents.BACKPACK.get(), d.withGeneration(4).withSettings(d.settings().nextLantern())); // desligada -> ligada
                com.mechanica.backpack.minecraft.BackpackPower.touch(p);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 200.0F, 25.0F);
            });
            game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        }
        String[] kinds = {"vapor", "eletrica", "combustivel", "hibrida"};
        for (int k = 0; k < 4; k++) {
            int at = 196 + k * 14;
            if (k > 0 && tick == at) {
                int kk = k;
                game.getSingleplayerServer().execute(() -> swap(player(game), com.mechanica.backpack.propulsion.PropulsionKind.values()[kk]));
            }
            if (tick == at + 12) {
                camera.accept(game, "mochila_modelo_" + kinds[k]);
            }
        }
        if (tick == 254) {
            game.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            game.setScreen(com.mechanica.client.backpack.BackpackCentralScreen.at(0));
        }
        if (tick == 262) {
            camera.accept(game, "mochila_central_energia");
            game.setScreen(com.mechanica.client.backpack.BackpackCentralScreen.at(1));
        }
        if (tick == 270) {
            camera.accept(game, "mochila_central_propulsao");
            game.setScreen(com.mechanica.client.backpack.BackpackCentralScreen.at(2));
        }
        if (tick == 278) {
            camera.accept(game, "mochila_central_melhorias");
            game.setScreen(null);
            game.getSingleplayerServer().execute(() -> swap(player(game), com.mechanica.backpack.propulsion.PropulsionKind.FUEL));
            game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        }
        if (tick == 284) {
            game.player.jumpFromGround();
        }
        if (tick == 287) {
            com.mechanica.client.backpack.BackpackThrustClient.arm();
            game.options.keyJump.setDown(true);
        }
        if (tick == 308) {
            camera.accept(game, "mochila_voo_turbina");
        }
        if (tick == 310) {
            game.options.keyJump.setDown(false);
            game.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (tick == 316) { // expansoes shulker: MK-V com quatro modulos, o primeiro cheio
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = player(game);
                ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
                BackpackData d = chest.get(ModDataComponents.BACKPACK.get()).withGeneration(5);
                var bays = net.minecraft.core.NonNullList.withSize(BackpackLayout.BAYS, ItemStack.EMPTY);
                Item[] stuff = {Items.COBBLESTONE, Items.OAK_LOG, Items.IRON_INGOT, Items.DIAMOND, Items.REDSTONE, Items.GLASS, Items.COAL, Items.COPPER_INGOT, Items.EMERALD};
                for (int b = 0; b < 4; b++) {
                    ItemStack m = new ItemStack(BackpackItems.SHULKER_MODULE.get());
                    var inside = net.minecraft.core.NonNullList.withSize(BackpackLayout.MODULE_SLOTS, ItemStack.EMPTY);
                    for (int i = 0; i < (b == 0 ? 27 : 9 * b); i++) {
                        inside.set(i, new ItemStack(stuff[(i + b) % stuff.length], 64));
                    }
                    m.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(inside));
                    bays.set(b, m);
                }
                p.getInventory().setItem(5, new ItemStack(BackpackItems.SHULKER_MODULE.get()));
                p.getInventory().setItem(6, new ItemStack(BackpackItems.SHULKER_LATTICE.get(), 2));
                p.getInventory().setItem(7, new ItemStack(BackpackItems.DIMENSIONAL_CORE.get()));
                chest.set(ModDataComponents.BACKPACK.get(), d.withBays(bays));
                com.mechanica.backpack.minecraft.BackpackExpansionMenu.open(p);
            });
        }
        if (tick == 330) {
            camera.accept(game, "mochila_expansoes");
        }
        if (tick == 332) {
            game.setScreen(null);
        }
        return tick < 336;
    }
}
