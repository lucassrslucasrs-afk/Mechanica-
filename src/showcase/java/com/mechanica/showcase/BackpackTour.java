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
        if (tick == 150 || tick == 166 || tick == 180) {
            com.mechanica.Mechanica.LOGGER.info("vitrine mochila: tick {} y={} vy={}", tick, String.format("%.2f", game.player.getY()), String.format("%.3f", game.player.getDeltaMovement().y));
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
        return tick < 190;
    }
}
