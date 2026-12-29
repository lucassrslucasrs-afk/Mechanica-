package com.mechanica.showcase;

import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.Tire;
import java.util.function.BiConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A oficina de perto, o caminhao que ela constroi, e a tela dela, usada como um jogador usaria. */
final class Repair {
    private static final int X = -240;
    /** Onde fica o painel do caminhao. */
    private static final int Z = 40;

    private final BiConsumer<Minecraft, String> camera;
    private int tick;

    Repair(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private static void server(Minecraft game, BiConsumer<ServerLevel, ServerPlayer> what) {
        game.getSingleplayerServer().execute(() -> what.accept(game.getSingleplayerServer().overworld(), game.getSingleplayerServer().getPlayerList().getPlayers().get(0)));
    }

    private static void look(Minecraft game, double x, double up, double z, float yaw, float pitch) {
        server(game, (level, player) -> player.connection.teleport(x, Garage.GROUND + up, z, yaw, pitch));
    }

    private static void press(Minecraft game, String key) {
        String text = Component.translatable("workshop.mechanica." + key).getString();
        game.screen.children().stream().filter(c -> c instanceof Button b && b.getMessage().getString().equals(text)).map(c -> (Button) c).findFirst().orElseThrow(() -> new IllegalStateException("sem botao " + text)).onPress();
    }

    private static void click(Minecraft game, int right, int down) {
        Screen s = game.screen;
        s.mouseClicked(s.width / 2.0 + right, s.height / 2.0 + down, 0);
        s.mouseReleased(s.width / 2.0 + right, s.height / 2.0 + down, 0);
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        game.options.setCameraType(CameraType.FIRST_PERSON);
        game.options.hideGui = true;
        BlockPos shop = new BlockPos(X, Garage.GROUND, Z - 13);
        tick++;
        if (tick >= 200 && tick < 260 && tick % 2 == 0) {
            game.screen.mouseDragged(game.screen.width / 2.0 - 92, game.screen.height / 2.0, 0, 5.0, 0.0);
            camera.accept(game, String.format("oficina_gira_%02d", (tick - 200) / 2));
        }
        switch (tick) {
            case 1 -> server(game, (level, player) -> {
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.connection.teleport(X + 1.6, Garage.GROUND + 0.3, Z - 10.4, 145.0F, 20.0F);
            });
            case 60 -> server(game, (level, player) -> Garage.dressed(new Garage.Yard(level, player, X, Z)));
            case 90 -> camera.accept(game, "oficina_bloco_00");
            case 92 -> look(game, X + 9.0, 3.0, Z + 7.0, 135.0F, 14.0F);
            case 130 -> camera.accept(game, "oficina_caminhao_00");
            case 132 -> look(game, X + 9.0, 3.0, Z - 17.0, 45.0F, 14.0F);
            case 170 -> {
                camera.accept(game, "oficina_caminhao_01");
                server(game, (level, player) -> {
                    player.connection.teleport(X + 1.5, Garage.GROUND, Z - 10.5, 145.0F, 20.0F);
                    player.getInventory().clearContent();
                    player.setGameMode(GameType.SURVIVAL);
                    for (ItemStack s : new ItemStack[] {new ItemStack(ModItems.TIRES.get(Tire.OFF_ROAD).get(), 1), new ItemStack(ModItems.TIRES.get(Tire.QUARRY).get()), new ItemStack(ModItems.SPRINGS.get(Spring.LEAF_PACK).get()),
                            new ItemStack(ModBlocks.INDUSTRIAL_CHASSIS.get(), 12), new ItemStack(ModBlocks.REINFORCED_CHASSIS.get(), 4), new ItemStack(ModBlocks.VEHICLE_WHEEL.get(), 6)}) {
                        player.getInventory().add(s);
                    }
                });
            }
            case 180 -> server(game, (level, player) -> level.getBlockState(shop).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(shop), Direction.SOUTH, shop, false)));
            case 198 -> camera.accept(game, "oficina_ficha_00");
            case 262 -> click(game, -92, 4);
            case 270 -> camera.accept(game, "oficina_pecas_00");
            case 272 -> press(game, "tab.projects");
            case 280 -> camera.accept(game, "oficina_projetos_00");
            case 282 -> click(game, 100, -70);
            case 296 -> camera.accept(game, "oficina_projeto_00");
            case 298 -> {
                game.setScreen(null);
                server(game, (level, player) -> {
                    player.getInventory().clearContent();
                    player.setGameMode(GameType.SPECTATOR);
                });
            }
            default -> { }
        }
        return tick < 300;
    }

    /** Oficina virada para o sul. */
    static BlockPos place(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.VEHICLE_WORKSHOP.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        return pos;
    }
}
