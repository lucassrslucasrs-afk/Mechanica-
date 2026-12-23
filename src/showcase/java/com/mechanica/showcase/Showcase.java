package com.mechanica.showcase;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlocks;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Abre um mundo plano, monta todos os blocos e uma linha de maquinas trabalhando, tira fotos e fecha o jogo. */
@Mod(value = "mechanica_showcase", dist = Dist.CLIENT)
public final class Showcase {
    private static final int GROUND = -60;
    private static final int COLUMNS = 9;
    private static final int LINE_Z = 40;
    private static final int BUILD_AT = 60;
    private static final int WARM_UP = 900;
    private static final int SETTLE = 60;

    /** Foto: de onde, para onde (graus) e quantos ticks esperar depois da anterior. */
    private record Shot(String name, double x, double y, double z, float yaw, float pitch, int delay) {}

    private static final List<Shot> SHOTS = List.of(
            new Shot("blocos_1", 3.5, GROUND + 3.2, 13.0, 180.0F, 24.0F, WARM_UP),
            new Shot("blocos_2", 12.5, GROUND + 3.2, 13.0, 180.0F, 24.0F, SETTLE),
            new Shot("linha_1", 3.5, GROUND + 2.2, LINE_Z + 6.5, 180.0F, 22.0F, SETTLE),
            new Shot("linha_1b", 3.5, GROUND + 2.2, LINE_Z + 6.5, 180.0F, 22.0F, 5),
            new Shot("linha_2", 9.5, GROUND + 2.2, LINE_Z + 6.5, 180.0F, 22.0F, SETTLE),
            new Shot("linha_2b", 9.5, GROUND + 2.2, LINE_Z + 6.5, 180.0F, 22.0F, 5),
            new Shot("eixos", -4.0, GROUND + 2.2, LINE_Z + 4.0, 180.0F, 30.0F, SETTLE));

    /** Maquinas da linha e o que cada uma recebe. */
    private static final List<Map.Entry<String, List<String>>> LINE = List.of(
            Map.entry("crusher", List.of("minecraft:cobblestone")), Map.entry("shredder", List.of("minecraft:oak_log")),
            Map.entry("grinder", List.of("minecraft:gravel")), Map.entry("press", List.of("minecraft:iron_ingot")),
            Map.entry("mixer", List.of("minecraft:dirt", "minecraft:gravel")), Map.entry("separator", List.of("minecraft:gravel")),
            Map.entry("compactor", List.of("minecraft:sand")), Map.entry("saw", List.of("mechanica:diamond_tool_bit", "minecraft:oak_log")),
            Map.entry("lathe", List.of("mechanica:diamond_tool_bit", "minecraft:iron_ingot")),
            Map.entry("drill", List.of("mechanica:diamond_tool_bit", "minecraft:copper_ingot")),
            Map.entry("mill", List.of("mechanica:diamond_tool_bit", "mechanica:steel_gear")),
            Map.entry("assembler", List.of("mechanica:steel_plate", "mechanica:steel_rod")));

    private boolean asked;
    private int ticks;
    private int next;
    private int due = BUILD_AT;
    private boolean built;

    public Showcase() {
        NeoForge.EVENT_BUS.addListener(this::onTick);
    }

    private void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (!asked && game.screen instanceof TitleScreen && game.getOverlay() == null) {
            asked = true;
            game.createWorldOpenFlows().createFreshLevel("vitrine",
                    new LevelSettings("vitrine", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1L, false, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), game.screen);
        }
        if (game.player == null || game.level == null || game.getSingleplayerServer() == null) {
            return;
        }
        game.options.hideGui = true;
        if (game.screen != null) {
            game.setScreen(null);
        }
        ticks++;
        if (!built && ticks >= BUILD_AT) {
            built = true;
            game.getSingleplayerServer().execute(() -> build(game));
            aim(game, SHOTS.get(0));
            due = ticks + SHOTS.get(0).delay;
        } else if (built && ticks >= due) {
            save(game, SHOTS.get(next).name);
            next++;
            if (next == SHOTS.size()) {
                game.stop();
                return;
            }
            aim(game, SHOTS.get(next));
            due = ticks + SHOTS.get(next).delay;
        }
    }

    private static void aim(Minecraft game, Shot shot) {
        game.getSingleplayerServer().execute(() -> {
            ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            player.setGameMode(GameType.SPECTATOR);
            player.connection.teleport(shot.x, shot.y - player.getEyeHeight() + 1.6, shot.z, shot.yaw, shot.pitch);
        });
    }

    private static void save(Minecraft game, String name) {
        Path folder = game.gameDirectory.toPath().resolve("vitrine");
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            Files.createDirectories(folder);
            image.writeToFile(folder.resolve(name + ".png"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---------- cena ----------

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id.contains(":") ? id : MechanicaConstants.MOD_ID + ":" + id));
    }

    private static BlockState facing(Block block, Direction to) {
        BlockState s = block.defaultBlockState();
        if (s.hasProperty(BlockStateProperties.FACING)) {
            return s.setValue(BlockStateProperties.FACING, to);
        }
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, to) : s;
    }

    private static void build(Minecraft game) {
        ServerLevel level = game.getSingleplayerServer().overworld();
        ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
        level.setDayTime(5000L);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        for (BlockPos p : BlockPos.betweenClosed(-12, GROUND - 1, -4, 24, GROUND - 1, LINE_Z + 10)) {
            level.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int i = 0;
        for (var holder : ModBlocks.REGISTER.getEntries()) {
            BlockPos at = new BlockPos(2 * (i % COLUMNS), GROUND + 2 * (4 - i / COLUMNS), 2 * (i / COLUMNS));
            for (BlockPos p : BlockPos.betweenClosed(at.atY(GROUND), at.below())) {
                level.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            level.setBlock(at, facing(holder.get(), Direction.SOUTH), Block.UPDATE_CLIENTS);
            i++;
        }
        line(level, player);
    }

    private static void give(ServerLevel level, ServerPlayer player, BlockPos at, String item, int count) {
        if (level.getBlockEntity(at) instanceof Operable machine) {
            machine.useItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)), count), player);
        }
    }

    /** Motores e maquinas dos dois lados de uma esteira, que leva a rotacao de um para o outro. */
    private static void line(ServerLevel level, ServerPlayer player) {
        for (int x = 0; x < LINE.size(); x++) {
            BlockPos belt = new BlockPos(x, GROUND, LINE_Z);
            level.setBlock(belt, facing(block(x == 4 ? "sorter" : x == 8 ? "splitter" : "conveyor"), Direction.WEST), Block.UPDATE_ALL);
            level.setBlock(belt.north(), facing(block("fuel_engine"), Direction.NORTH), Block.UPDATE_ALL);
            give(level, player, belt.north(), "minecraft:coal", 64);
            level.setBlock(belt.south(), facing(block(LINE.get(x).getKey()), Direction.SOUTH), Block.UPDATE_ALL);
            for (String item : LINE.get(x).getValue()) {
                give(level, player, belt.south(), item, item.endsWith("tool_bit") ? 1 : 64);
            }
        }
        // eixos, embreagem e variador a mostra
        int x = -1;
        for (String id : List.of("shaft", "clutch", "shaft", "speed_controller", "shaft")) {
            BlockPos at = new BlockPos(x--, GROUND, LINE_Z);
            Block b = block(id);
            level.setBlock(at, b == ModBlocks.SHAFT.get() ? b.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X)
                    : facing(b, Direction.WEST), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(x, GROUND, LINE_Z), block("fuel_engine").defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
        // metal quente numa mesa de moldagem
        BlockPos table = new BlockPos(-3, GROUND, LINE_Z + 2);
        level.setBlock(table, block("casting_table").defaultBlockState(), Block.UPDATE_ALL);
        BlockEntity be = level.getBlockEntity(table);
        CompoundTag tag = be.saveWithFullMetadata(level.registryAccess());
        tag.putString("metal", "mechanica:iron");
        tag.putDouble("needed_kg", 5.0);
        CompoundTag metal = new CompoundTag();
        metal.putString("id", "mechanica:iron");
        metal.putDouble("kg", 5.0);
        metal.putDouble("melted_kg", 5.0);
        tag.getCompound("cast").putDouble("kelvin", 1850.0);
        ListTag metals = new ListTag();
        metals.add(metal);
        tag.getCompound("cast").put("metals", metals);
        be.loadWithComponents(tag, level.registryAccess());
        for (int j = 0; j < 2; j++) {
            BlockPos fire = new BlockPos(-5 - j * 2, GROUND, LINE_Z + 2);
            level.setBlock(fire, facing(block(j == 0 ? "foundry" : "heat_treater"), Direction.SOUTH).setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL);
        }
    }
}
