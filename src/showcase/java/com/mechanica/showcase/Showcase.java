package com.mechanica.showcase;

import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.automation.minecraft.AttachedBlock;
import com.mechanica.client.sound.Soundscape;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mechanica.industrial.minecraft.MachineToolBlock;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.minecraft.StructureManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Abre um mundo plano, monta todos os blocos e uma linha de maquinas trabalhando, tira fotos e fecha o jogo. */
@Mod(value = "mechanica_showcase", dist = Dist.CLIENT)
public final class Showcase {
    private static final int GROUND = -60;
    private static final int COLUMNS = 14;
    private static final int LINE_Z = 40;
    private static final int MAX_RECIPES = 30;
    private static final int CORE_X = 6;
    private static final int CORE_Z = LINE_Z - 20;
    private static final int GEARS_Z = LINE_Z - 10;
    private static final int WIRES_Z = LINE_Z + 16;
    /** Onde o conjunto colado comeca, no alto de uma escadaria. */
    private static final int DROP_X = -36;
    private static final int DROP_Z = 22;
    private static final int DROP_Y = GROUND + 8;
    private static final int PARK_Z = WIRES_Z + 34;
    /** Tempo para a caldeira chegar a pressao. */
    private static final int STEAM_UP = 1500;
    private static final int BUILD_AT = 60;
    private static final int WARM_UP = 260;
    /** Quadros de uma sequencia, um a cada dois ticks. */
    private static final int FRAMES = 24;
    private static final int FRAME_TICKS = 2;
    private static final int SETTLE = 60;

    /** Foto: de onde, para onde (graus), quantos ticks esperar depois da anterior e quantos quadros gravar. */
    private record Shot(String name, double x, double y, double z, float yaw, float pitch, int delay, int frames) {}

    private static final List<Shot> SHOTS = List.of(
            new Shot("linha_a", 1.5, GROUND + 1.9, LINE_Z + 3.4, 180.0F, 38.0F, WARM_UP, 70),
            new Shot("linha_b", 5.5, GROUND + 1.9, LINE_Z + 3.4, 180.0F, 38.0F, SETTLE, FRAMES),
            new Shot("linha_c", 10.0, GROUND + 1.9, LINE_Z + 3.4, 180.0F, 38.0F, SETTLE, 70),
            new Shot("fumaca", 5.5, GROUND + 3.4, LINE_Z - 7.0, 0.0F, 18.0F, SETTLE, 30),
            new Shot("grandes", 9.0, GROUND + 2.6, LINE_Z - 14.0, 180.0F, 20.0F, SETTLE, FRAMES),
            new Shot("eixos", -4.0, GROUND + 2.2, LINE_Z + 4.0, 180.0F, 36.0F, SETTLE, FRAMES),
            new Shot("transmissao_a", 1.5, GROUND + 2.6, GEARS_Z + 5.5, 180.0F, 24.0F, SETTLE, FRAMES),
            new Shot("transmissao_b", 0.5, GROUND + 1.4, GEARS_Z + 2.6, 150.0F, 12.0F, SETTLE, FRAMES),
            new Shot("vapor_a", 11.5, GROUND + 2.6, GEARS_Z + 6.5, 180.0F, 22.0F, STEAM_UP, 50),
            new Shot("vapor_b", 15.0, GROUND + 3.0, GEARS_Z + 4.5, 160.0F, 26.0F, SETTLE, 1),
            new Shot("vapor_solto", 16.0, GROUND + 2.2, GEARS_Z + 4.0, 145.0F, 14.0F, 30, 50),
            new Shot("eletrica_a", 2.5, GROUND + 2.4, WIRES_Z + 4.5, 180.0F, 20.0F, SETTLE, FRAMES),
            new Shot("eletrica_b", 10.5, GROUND + 2.4, WIRES_Z + 4.5, 180.0F, 20.0F, SETTLE, 1),
            new Shot("eletrica_c", 0.5, GROUND + 1.6, WIRES_Z + 2.6, 215.0F, 18.0F, SETTLE, FRAMES),
            new Shot("bateria", 5.5, GROUND + 0.6, WIRES_Z + 2.6, 180.0F, 14.0F, SETTLE, 40),
            new Shot("bateria_item", 5.5, GROUND + 0.6, WIRES_Z + 2.6, 180.0F, 14.0F, SETTLE, 1),
            new Shot("bateria_lados_a", 20.0, GROUND + 3.2, WIRES_Z + 5.0, 180.0F, 14.0F, SETTLE, 6),
            new Shot("bateria_lados_b", 29.0, GROUND + 3.2, WIRES_Z + 5.0, 180.0F, 14.0F, SETTLE, 6),
            new Shot("cabo_corrente", 3.5, GROUND + 0.9, WIRES_Z + 2.4, 180.0F, 6.0F, SETTLE, 24),
            new Shot("cabo_liga", 41.0, GROUND + 1.4, WIRES_Z + 3.2, 180.0F, 18.0F, 20, 30),
            new Shot("cabo_solta", 41.0, GROUND + 1.4, WIRES_Z + 3.2, 180.0F, 18.0F, 20, 30),
            new Shot("cabo_formas", 48.0, GROUND + 2.0, WIRES_Z + 4.5, 180.0F, 20.0F, SETTLE, 1),
            new Shot("roda_pequena", 86.0, GROUND + 2.0, WIRES_Z + 5.0, 180.0F, 4.0F, 160, 40),
            new Shot("roda_grande", 98.0, GROUND + 3.0, WIRES_Z + 7.0, 180.0F, 4.0F, 200, 40),
            new Shot("manivela", 109.5, GROUND + 1.6, WIRES_Z + 3.2, 180.0F, 14.0F, 40, 40),
            new Shot("carda_a", 122.0, GROUND + 2.6, WIRES_Z + 5.0, 180.0F, 14.0F, 160, 30),
            new Shot("carda_b", 136.0, GROUND + 5.0, WIRES_Z + 10.0, 180.0F, 18.0F, SETTLE, 6),
            new Shot("motor_etapas", 155.5, GROUND + 0.6, WIRES_Z + 4.6, 180.0F, 14.0F, 60, 1),
            new Shot("motor_ligado", 166.0, GROUND - 0.2, WIRES_Z + 2.4, 180.0F, 0.0F, 60, 40),
            new Shot("motor_tras", 165.2, GROUND + 1.0, WIRES_Z - 2.6, 8.0F, 20.0F, 20, 10),
            new Shot("motor_v_etapas", 187.5, GROUND + 0.9, WIRES_Z + 5.0, 180.0F, 14.0F, 60, 1),
            new Shot("motor_ind_etapas", 187.5, GROUND + 3.9, WIRES_Z + 5.0, 180.0F, 14.0F, 20, 1),
            new Shot("motor_grande", 201.6, GROUND + 1.0, WIRES_Z + 3.6, 180.0F, 14.0F, 60, 40),
            new Shot("eletrico_etapas", 221.5, GROUND + 0.9, WIRES_Z + 4.6, 180.0F, 14.0F, 60, 1),
            new Shot("eletrico_ligado", 236.6, GROUND + 0.6, WIRES_Z + 3.2, 180.0F, 12.0F, 260, 40),
            new Shot("curto", 7.5, GROUND + 2.0, WIRES_Z + 3.4, 180.0F, 20.0F, 2, 60),
            new Shot("caixa", DROP_X - 3.0, GROUND + 9.4, DROP_Z + 9.0, 205.0F, 14.0F, SETTLE, 1),
            new Shot("cola", DROP_X - 3.0, GROUND + 9.4, DROP_Z + 9.0, 205.0F, 14.0F, SETTLE, 1),
            new Shot("nucleo", DROP_X + 6.0, GROUND + 6.0, DROP_Z + 11.0, 180.0F, 14.0F, 4, 70),
            new Shot("moinho", Bearings.X + 5.0, GROUND + 4.0, 17.0, 165.0F, -8.0F, SETTLE, 60),
            new Shot("porta", Bearings.X + 19.0, GROUND + 4.0, 10.0, 160.0F, 6.0F, 4, 36),
            new Shot("porta_volta", Bearings.X + 19.0, GROUND + 4.0, 10.0, 160.0F, 6.0F, 40, 1),
            new Shot("ponte", Bearings.X + 38.0, GROUND + 5.0, 6.0, 128.0F, 10.0F, 4, 40),
            new Shot("ponte_perto", Bearings.X + 26.0, GROUND + 3.5, 4.5, 208.0F, 22.0F, SETTLE, 1),
            new Shot("elevador", Bearings.X + 8.0, GROUND + 3.0, 49.0, 145.0F, 4.0F, 4, 50),
            new Shot("elevador_desce", Bearings.X + 8.0, GROUND + 3.0, 49.0, 145.0F, 4.0F, 4, 50),
            new Shot("elevador_perto", Bearings.X + 4.5, GROUND + 3.4, 43.5, 145.0F, 26.0F, 4, 1),
            new Shot("portao", Bearings.X + 19.0, GROUND + 4.0, 50.0, 180.0F, 10.0F, 4, 50),
            new Shot("portao_perto", Bearings.X + 16.5, GROUND + 3.2, 43.0, 170.0F, 22.0F, 4, 1),
            new Shot("portao_volta", Bearings.X + 19.0, GROUND + 4.0, 50.0, 180.0F, 10.0F, 4, 50),
            new Shot("chassi", -4.6, GROUND + 1.9, PARK_Z - 7.0, 41.0F, 22.0F, SETTLE, 1),
            new Shot("chassi_frente", -4.4, GROUND + 1.6, PARK_Z + 3.4, 137.0F, 16.0F, SETTLE, 1),
            new Shot("correia", -27.0, GROUND + 3.4, PARK_Z - 8.5, 55.0F, 24.0F, SETTLE, 1),
            new Shot("rodas", Shelf.X + 4.8, GROUND + 1.4, Shelf.Z - 6.5, 0.0F, 0.0F, SETTLE, 1),
            new Shot("rodas_dentro", Shelf.X + 2.2, GROUND + 1.4, Shelf.Z + 2.4, 0.0F, -8.0F, SETTLE, 1),
            new Shot("motores", Shelf.X + 3.5, GROUND + 1.8, Shelf.Z + 11.4, 180.0F, 18.0F, SETTLE, 1),
            new Shot("pneus", Shelf.PARTS_X + 9.0, GROUND + 3.0, Shelf.Z - 9.0, 0.0F, -4.0F, 80, 1),
            new Shot("pneus_b", Shelf.PARTS_X + 26.0, GROUND + 3.0, Shelf.Z - 9.0, 0.0F, -4.0F, SETTLE, 1),
            new Shot("suspensoes", Shelf.PARTS_X + 4.0, GROUND + 0.8, Shelf.Z + 16.0, 0.0F, 6.0F, 60, 1),
            new Shot("suspensoes_b", Shelf.PARTS_X + 12.5, GROUND + 0.8, Shelf.Z + 16.0, 0.0F, 6.0F, SETTLE, 1),
            new Shot("caixas", Shelf.PARTS_X + 4.5, GROUND + 1.2, Shelf.Z + 30.5, 0.0F, 16.0F, 60, 1),
            new Shot("caixas_b", Shelf.PARTS_X + 14.5, GROUND + 1.2, Shelf.Z + 30.5, 0.0F, 16.0F, SETTLE, 1),
            new Shot("caixas_c", Shelf.PARTS_X + 24.5, GROUND + 1.2, Shelf.Z + 30.5, 0.0F, 16.0F, SETTLE, 1),
            new Shot("freios", Shelf.PARTS_X + 5.5, GROUND + 1.0, Shelf.Z + 43.5, 0.0F, 6.0F, SETTLE, 1),
            new Shot("esteiras", Shelf.PARTS_X + 6.5, GROUND + 2.6, Shelf.Z + 51.0, 0.0F, -2.0F, 60, 1),
            new Shot("esteiras_perto", Shelf.PARTS_X + 1.0, GROUND + 0.6, Shelf.Z + 56.5, -20.0F, 4.0F, SETTLE, 1),
            new Shot("rodas_esteira", Shelf.PARTS_X + 6.5, GROUND + 0.8, Shelf.Z + 67.5, 0.0F, 4.0F, SETTLE, 1),
            new Shot("chassis", Shelf.PARTS_X + 4.5, GROUND + 0.6, Shelf.Z - 26.5, 0.0F, 6.0F, SETTLE, 1),
            new Shot("chassis_b", Shelf.PARTS_X + 16.0, GROUND + 0.6, Shelf.Z - 27.0, 0.0F, 6.0F, SETTLE, 1),
            new Shot("monstro_parado", -44.0, GROUND + 3.0, PARK_Z + 3.0, 115.0F, 14.0F, SETTLE, 1),
            new Shot("eixo_rotor", 5.4, GROUND + 3.4, PARK_Z - 5.0, 52.0F, 12.0F, SETTLE, 1),
            new Shot("barras_aviao", 20.5, GROUND + 6.5, PARK_Z - 11.0, 45.0F, 38.0F, SETTLE, 1),
            new Shot("eixo_dirigivel", 35.6, GROUND + 2.4, PARK_Z - 8.0, 38.0F, 12.0F, SETTLE, 1),
            new Shot("veiculos_a", 4.5, GROUND + 4.0, PARK_Z + 13.0, 180.0F, 14.0F, SETTLE, 1),
            new Shot("veiculos_b", 26.0, GROUND + 6.0, PARK_Z + 20.0, 190.0F, 8.0F, SETTLE, 1),
            new Shot("blocos_1", 4.5, GROUND + 4.5, 15.5, 180.0F, 12.0F, SETTLE, 1),
            new Shot("blocos_2", 13.0, GROUND + 4.5, 15.5, 180.0F, 12.0F, SETTLE, 1),
            new Shot("blocos_3", 21.5, GROUND + 4.5, 15.5, 180.0F, 12.0F, SETTLE, 1));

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

    private static final Bearings BEARINGS = new Bearings(GROUND);

    private boolean asked;
    private int ticks;
    private int next;
    private int due = BUILD_AT;
    private int frame;
    private boolean built;
    /** Depois de tudo: sair do mundo e voltar. */
    private ComeBack comeBack;
    /** Penultima parte: pilotar os veiculos. */
    private TestDrive drive;
    /** Antes dela: o manual e a mao. */
    private Tour tour;
    private Handling handling;
    private Freight freight;
    private Repair repair;
    /** So o catalogo, se a mensagem do envio pede: [catalogo] ou [catalogo:N]. */
    private CatalogTour catalog;
    private boolean catalogDone;
    /** So o painel industrial, com [painel] na mensagem. */
    private PanelTour panel;
    /** So os motores montados funcionando, com [motores] na mensagem. */
    private AssemblyTour assembly;
    /** So os blocos de decoracao, com [deco] na mensagem. */
    private DecoTour deco;
    /** So a helice de navio fora d'agua, com [helice] na mensagem. */
    private ScrewTour screw;
    /** So os cabos, molas e guincho, com [cabo] na mensagem. */
    private CableTour cable;
    /** Vento, sol, postes e central de baterias, com [energia] na mensagem. */
    private EnergyTour energy;
    /** So a exoarmadura em suportes, com [exo] na mensagem. */
    private ExoTour exo;
    /** A mochila mecanica e a estacao de montagem, com [mochila] na mensagem. */
    private BackpackTour backpack;

    public Showcase() {
        String role = System.getProperty(DuoServer.ROLE);
        if (role != null) {
            new DuoClient(role);
            return;
        }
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
        if (comeBack != null) {
            comeBack.run(game);
            return;
        }
        if (game.player == null || game.level == null || game.getSingleplayerServer() == null) {
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[mochila]")) {
            if (backpack == null && game.player.tickCount > 100) {
                backpack = new BackpackTour(Showcase::save);
            }
            if (backpack != null && !backpack.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[exo")) {
            if (exo == null && game.player.tickCount > 100) {
                exo = new ExoTour(Showcase::save);
            }
            if (exo != null && !exo.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[energia]")) {
            if (energy == null && game.player.tickCount > 100) {
                energy = new EnergyTour(Showcase::save);
            }
            if (energy != null && !energy.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[cabo]")) {
            if (cable == null && game.player.tickCount > 100) {
                cable = new CableTour(Showcase::save);
            }
            if (cable != null && !cable.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[helice]")) {
            if (screw == null && game.player.tickCount > 100) {
                screw = new ScrewTour(Showcase::save);
            }
            if (screw != null && !screw.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[deco]")) {
            if (deco == null && game.player.tickCount > 100) {
                deco = new DecoTour(Showcase::save);
            }
            if (deco != null && !deco.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[motores]")) {
            if (assembly == null && game.player.tickCount > 100) {
                assembly = new AssemblyTour(Showcase::save);
            }
            if (assembly != null && !assembly.run(game)) {
                game.stop();
            }
            return;
        }
        if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[painel]")) {
            if (panel == null && game.player.tickCount > 100) {
                panel = new PanelTour(Showcase::save);
            }
            if (panel != null && !panel.run(game)) {
                game.stop();
            }
            return;
        }
        java.util.regex.Matcher wants = java.util.regex.Pattern.compile("\\[catalogo(?::(\\d))?]").matcher(String.valueOf(System.getenv("VITRINE_MSG")));
        if (!catalogDone && wants.find()) {
            if (catalog == null && game.player.tickCount > 100) {
                catalog = new CatalogTour(Showcase::save, wants.group(1) == null ? 0 : Integer.parseInt(wants.group(1)));
            }
            if (catalog != null && !catalog.run(game)) {
                catalogDone = true;
                game.stop();
            }
            return;
        }
        if (tour != null) {
            if (!tour.run(game)) {
                tour = null;
                handling = new Handling(Showcase::save);
            }
            return;
        }
        if (handling != null) {
            if (!handling.run(game)) {
                handling = null;
                freight = new Freight(Showcase::save);
            }
            return;
        }
        if (freight != null) {
            if (!freight.run(game)) {
                freight = null;
                repair = new Repair(Showcase::save);
            }
            return;
        }
        if (repair != null) {
            if (!repair.run(game)) {
                repair = null;
                drive = new TestDrive(PARK_Z, Showcase::save);
            }
            return;
        }
        game.options.hideGui = !(built && next < SHOTS.size() && SHOTS.get(next).name.equals("bateria_item"));
        if (game.screen != null) {
            game.setScreen(null);
        }
        if (drive != null) {
            if (!drive.run(game)) {
                drive = null;
                if (String.valueOf(System.getenv("VITRINE_MSG")).contains("[carro]")) {
                    game.stop();
                    return;
                }
                comeBack = new ComeBack(Showcase::save);
            }
            return;
        }
        ticks++;
        if (built && next < SHOTS.size() && SHOTS.get(next).name.equals("manivela")) {
            game.getSingleplayerServer().execute(() -> {
                if (game.getSingleplayerServer().overworld().getBlockEntity(new BlockPos(109, GROUND + 1, WIRES_Z)) instanceof com.mechanica.industrial.minecraft.HandCrankBlockEntity crank) {
                    crank.turn(false);
                }
            });
        }
        if (!built && ticks >= BUILD_AT) {
            built = true;
            game.getSingleplayerServer().execute(() -> build(game));
            aim(game, SHOTS.get(0));
            due = ticks + SHOTS.get(0).delay;
        } else if (built && ticks >= due && drive == null && String.valueOf(System.getenv("VITRINE_MSG")).contains("[carro]")) {
            drive = new TestDrive(PARK_Z, Showcase::save); // so o passeio dos veiculos, pulando as fotos e as outras voltas
            next = SHOTS.size();
        } else if (built && ticks >= due && next < SHOTS.size()) {
            Shot shot = SHOTS.get(next);
            save(game, shot.name + String.format("_%02d", frame));
            if (frame == 3) {
                game.getSingleplayerServer().execute(() -> act(shot.name, game.getSingleplayerServer().overworld()));
            }
            if (++frame < shot.frames) {
                due = ticks + FRAME_TICKS;
                return;
            }
            frame = 0;
            heard(game, shot.name);
            game.getSingleplayerServer().execute(() -> report(game));
            next++;
            if (next == SHOTS.size()) {
                tour = new Tour(Showcase::save);
                return;
            }
            aim(game, SHOTS.get(next));
            due = ticks + SHOTS.get(next).delay;
        }
    }

    private static void aim(Minecraft game, Shot shot) {
        game.getSingleplayerServer().execute(() -> prepare(shot.name, game.getSingleplayerServer().overworld(), game.getSingleplayerServer().getPlayerList().getPlayers().get(0)));
        game.getSingleplayerServer().execute(() -> {
            ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            player.setGameMode(shot.name.equals("bateria_item") ? GameType.CREATIVE : GameType.SPECTATOR); // a barra de itens some para quem so assiste
            player.connection.teleport(shot.x, shot.y - player.getEyeHeight() + 1.6, shot.z, shot.yaw, shot.pitch);
        });
    }

    static void save(Minecraft game, String name) {
        Path folder = game.gameDirectory.toPath().resolve("vitrine");
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            Files.createDirectories(folder);
            image.writeToFile(folder.resolve(name + ".png"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** O que esta soando e quantas particulas ha. */
    static void heard(Minecraft game, String when) {
        LogUtils.getLogger().info("[vitrine] sons em {}: {} / jogo: {} / particulas: {}", when, Soundscape.playing(), game.getSoundManager().getDebugString(), game.particleEngine.countParticles());
    }

    private static void report(Minecraft game) {
        ServerLevel level = game.getSingleplayerServer().overworld();
        for (int x = 0; x < LINE.size(); x++) {
            if (level.getBlockEntity(new BlockPos(x, GROUND, LINE_Z + 1)) instanceof Operable machine) {
                LogUtils.getLogger().info("[vitrine] {}: {}", LINE.get(x).getKey(), machine.report().getString());
            }
        }
        if (level.getBlockEntity(new BlockPos(11, GROUND, GEARS_Z)) instanceof Operable boiler && level.getBlockEntity(new BlockPos(13, GROUND, GEARS_Z)) instanceof Operable condenser
                && level.getBlockEntity(new BlockPos(13, GROUND + 1, GEARS_Z)) instanceof ShaftNodeBlockEntity turbine) {
            LogUtils.getLogger().info("[vitrine] caldeira: {} / condensador: {} / turbina a {} rad/s", boiler.report().getString(), condenser.report().getString(),
                    turbine.shaftState().omega());
        }
        for (BlockPos p : BlockPos.betweenClosed(0, GROUND, WIRES_Z, 13, GROUND + 2, WIRES_Z)) {
            if (level.getBlockEntity(p) instanceof Operable part) {
                LogUtils.getLogger().info("[vitrine] {}: {}", level.getBlockState(p).getBlock().getName().getString(), part.report().getString());
            } else if (level.getBlockEntity(p) instanceof IMeasurable part) {
                LogUtils.getLogger().info("[vitrine] {}: {}", level.getBlockState(p).getBlock().getName().getString(), part.measurements());
            }
        }
        StructureManager.get(level).records().forEach((id, r) -> LogUtils.getLogger().info("[vitrine] solto: {} blocos, {} kg em {}, girando a {} rad/s", r.structure().parts().size(),
                Math.round(r.structure().massKg()), r.state().position(), r.state().angularVelocity().length()));
        BEARINGS.report(level);
        for (int x : new int[] {CORE_X, CORE_X + 5}) {
            if (level.getBlockEntity(new BlockPos(x, GROUND, CORE_Z)) instanceof Operable machine) {
                LogUtils.getLogger().info("[vitrine] nucleo: {}", machine.report().getString());
            }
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
        for (BlockPos p : BlockPos.betweenClosed(-12, GROUND - 1, -4, 44, GROUND - 1, PARK_Z + 20)) {
            level.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int i = 0;
        for (var holder : ModBlocks.REGISTER.getEntries()) {
            BlockPos at = new BlockPos(2 * (i % COLUMNS), GROUND + 2 * (4 - i / COLUMNS), 2 * (i / COLUMNS));
            for (BlockPos p : BlockPos.betweenClosed(at.atY(GROUND), at.below())) {
                level.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            // estes ficam presos no bloco para onde apontam
            boolean attached = holder.get() instanceof AttachedBlock;
            level.setBlock(at, facing(holder.get(), attached ? Direction.NORTH : Direction.SOUTH), Block.UPDATE_CLIENTS);
            i++;
        }
        line(level, player);
        large(level, player);
        gears(level, player);
        steam(level, player);
        wires(level, player);
        drop(level);
        BEARINGS.build(level, player);
        TestDrive.build(level, player, PARK_Z);
    }

    /** Um conjunto de blocos variados em volta de um nucleo, na beira de uma escadaria. */
    private static void drop(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(DROP_X - 6, GROUND - 1, DROP_Z - 7, DROP_X + 24, GROUND - 1, DROP_Z + 14)) {
            level.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int step = 0; step < DROP_Y - GROUND; step++) {
            for (BlockPos p : BlockPos.betweenClosed(DROP_X - 5, GROUND, DROP_Z - 5, DROP_X + step + 1, DROP_Y - 1 - step, DROP_Z + 5)) {
                level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        List<Block> mix = List.of(Blocks.OAK_PLANKS, Blocks.COPPER_BLOCK, Blocks.GLASS, Blocks.RED_WOOL, Blocks.BRICKS);
        for (BlockPos p : BlockPos.betweenClosed(DROP_X + 1, DROP_Y, DROP_Z - 1, DROP_X + 3, DROP_Y + 3, DROP_Z + 1)) {
            level.setBlock(p, mix.get(Math.floorMod(p.getX() + 2 * p.getY() + 3 * p.getZ(), mix.size())).defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(core(), block("physics_core").defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(DROP_X - 1, DROP_Y, DROP_Z), Blocks.HAY_BLOCK.defaultBlockState(), Block.UPDATE_ALL); // sem cola: fica
    }

    private static BlockPos core() {
        return new BlockPos(DROP_X + 2, DROP_Y + 1, DROP_Z + 1);
    }

    /** O que o jogador faz antes de cada foto do nucleo: marcar um canto, colar, soltar. */
    private static void prepare(String shot, ServerLevel level, ServerPlayer player) {
        ItemStack glue = shot.equals("caixa") || shot.equals("cola") ? new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mechanica:strong_glue"))) : ItemStack.EMPTY;
        player.setItemInHand(InteractionHand.MAIN_HAND, glue);
        BEARINGS.prepare(shot, level, player);
        BlockPos bench = new BlockPos(41, GROUND, WIRES_Z);
        if (shot.equals("cabo_liga")) {
            place(level, bench.west(), charged("basic_battery", Direction.EAST));
            charge(level, bench.west(), 5.0e5);
            place(level, bench.east(), block("electric_lamp").defaultBlockState());
        } else if (shot.equals("bateria_item")) { // cargas diferentes na barra, e uma na mao
            for (int i = 0; i < 9; i++) {
                ItemStack battery = new ItemStack(block(List.of("basic_battery", "advanced_battery", "industrial_battery").get(i % 3)));
                if (i > 0) {
                    battery.set(com.mechanica.registry.ModDataComponents.BATTERY.get(), new com.mechanica.electrical.minecraft.PackedBattery(i * 1.25e5 * List.of(1, 5, 20).get(i % 3), 1.0, 0.0));
                }
                player.getInventory().setItem(i, battery);
            }
            player.getInventory().selected = 4;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(4));
        } else if (shot.equals("vapor_solto")) { // sem condensador, a turbina solta o vapor no ar
            level.setBlock(new BlockPos(13, GROUND, GEARS_Z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } else if (shot.equals("curto")) { // mais aquecedores do que o fusivel aguenta
            BlockPos cable = new BlockPos(7, GROUND + 1, WIRES_Z);
            List.of(cable.below(), cable.north()).forEach(p -> place(level, p, block("electric_heater").defaultBlockState()));
        }
        if (!glue.isEmpty()) {
            player.setGameMode(GameType.CREATIVE);
            BlockPos p = shot.equals("caixa") ? new BlockPos(DROP_X + 1, DROP_Y, DROP_Z - 1) : new BlockPos(DROP_X + 3, DROP_Y + 3, DROP_Z + 1);
            glue.onItemUseFirst(new UseOnContext(level, player, InteractionHand.MAIN_HAND, glue, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
        } else if (shot.equals("nucleo") && level.getBlockEntity(core()) instanceof Operable core) {
            LogUtils.getLogger().info("[vitrine] nucleo de fisica: {}", core.report().getString());
            LogUtils.getLogger().info("[vitrine] nucleo de fisica: {}", core.useEmptyHand(player).getString());
        }
    }

    /** No meio das fotos: o cabo fecha o caminho entre a bateria e a lampada, e depois a lampada sai. */
    private static void act(String shot, ServerLevel level) {
        BlockPos bench = new BlockPos(41, GROUND, WIRES_Z);
        if (shot.equals("cabo_liga")) {
            place(level, bench, block("electric_cable").defaultBlockState());
        } else if (shot.equals("cabo_solta")) {
            level.setBlock(bench.east(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static BlockState charged(String battery, Direction terminals) {
        return block(battery).defaultBlockState().setValue(com.mechanica.electrical.minecraft.BatteryBlock.TERMINALS, terminals);
    }

    private static void charge(ServerLevel level, BlockPos at, double joules) {
        ItemStack stack = new ItemStack(level.getBlockState(at).getBlock());
        stack.set(com.mechanica.registry.ModDataComponents.BATTERY.get(), new com.mechanica.electrical.minecraft.PackedBattery(joules, 1.0, 0.0));
        level.getBlockEntity(at).applyComponentsFromItemStack(stack);
    }

    /** Motor virado para o oeste, um carda para o leste, a barra e o outro carda com um eixo e uma engrenagem atras. */
    private static void cardan(ServerLevel level, ServerPlayer player, BlockPos engine, BlockPos to, Direction far, String bar) {
        level.setBlock(engine, facing(block("fuel_engine"), Direction.WEST), Block.UPDATE_ALL);
        give(level, player, engine, "minecraft:coal", 64);
        BlockPos first = engine.east();
        BlockPos second = first.offset(to);
        place(level, first, facing(block("drive_joint"), Direction.EAST));
        place(level, second, facing(block("drive_joint"), far));
        along(level, second.relative(far.getOpposite()), "cogwheel", far.getAxis());
        Garage.belt(level, player, first, second, "mechanica:" + bar);
    }

    private static void wheel(ServerLevel level, BlockPos hub, String id, int radius) {
        place(level, hub, block(id).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        place(level, hub.north(), facing(block("generator"), Direction.NORTH));
        place(level, hub.north().above(), block("electric_lamp").defaultBlockState());
        BlockPos spring = hub.offset(radius + 1, radius + 1, 0); // canal que despeja a agua na borda da roda
        for (BlockPos p : List.of(spring.below(), spring.east(), spring.north(), spring.south())) {
            place(level, p, Blocks.STONE_BRICKS.defaultBlockState());
        }
        level.setBlock(spring, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** Dois geradores, disjuntor, motor, lampada, bateria, fusivel, transformador e aquecedor esquentando uma fundicao. */
    private static void wires(ServerLevel level, ServerPlayer player) {
        BlockPos o = new BlockPos(0, GROUND, WIRES_Z);
        for (int x : new int[] {0, 1, 9}) {
            level.setBlock(o.offset(x, 0, -1), facing(block("fuel_engine"), Direction.NORTH), Block.UPDATE_ALL);
            give(level, player, o.offset(x, 0, -1), "minecraft:coal", 64);
            place(level, o.east(x), facing(block("generator"), Direction.SOUTH));
        }
        place(level, o.east(3), facing(block("electric_motor"), Direction.SOUTH));
        along(level, o.offset(3, 0, -1), "shaft", Direction.Axis.Z);
        place(level, o.offset(4, 2, 0), block("electric_lamp").defaultBlockState());
        place(level, o.east(5), block("basic_battery").defaultBlockState());
        place(level, o.east(11), block("electric_heater").defaultBlockState());
        place(level, o.east(13), facing(block("foundry"), Direction.SOUTH));
        give(level, player, o.east(13), "minecraft:copper_ingot", 4);
        place(level, o.offset(2, 1, 0), facing(block("circuit_breaker"), Direction.EAST));
        place(level, o.offset(6, 1, 0), facing(block("fuse_box"), Direction.EAST));
        place(level, o.offset(7, 2, 0), block("electric_lamp").defaultBlockState());
        place(level, o.offset(10, 1, 0), facing(block("transformer"), Direction.EAST));
        for (int x : new int[] {0, 1, 3, 4, 5, 7, 9, 11}) {
            place(level, o.offset(x, 1, 0), block("electric_cable").defaultBlockState());
        }
        place(level, o.east(12), block("heat_conductor").defaultBlockState());
        // rodas de agua com um gerador atras e uma lampada, e uma manivela
        wheel(level, o.offset(86, 1, 0), "water_wheel", 1);
        wheel(level, o.offset(98, 2, 0), "large_water_wheel", 2);
        BlockPos crank = o.offset(109, 1, 0);
        place(level, crank, facing(block("hand_crank"), Direction.WEST));
        place(level, crank.east(), facing(block("generator"), Direction.EAST));
        place(level, crank.east(2), block("electric_lamp").defaultBlockState());
        place(level, crank.east().below(), Blocks.OAK_PLANKS.defaultBlockState());
        // motor por pecas: as seis etapas, e um ligado movendo um gerador com lampada
        BlockState motor = facing(ModBlocks.ENGINE_BLOCK.get(), Direction.EAST);
        for (int i = 0; i < 6; i++) {
            place(level, o.offset(150 + 2 * i, 1, 0), motor.setValue(com.mechanica.structures.minecraft.AssembledEngineBlock.PARTS, i));
            place(level, o.offset(150 + 2 * i, 0, 0), Blocks.SMOOTH_STONE.defaultBlockState());
        }
        BlockPos on = o.offset(165, 1, 0);
        place(level, on.below(), Blocks.SMOOTH_STONE.defaultBlockState());
        place(level, on, motor.setValue(com.mechanica.structures.minecraft.AssembledEngineBlock.PARTS, 5));
        place(level, on.east(), ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        place(level, on.east(2), facing(block("generator"), Direction.EAST));
        place(level, on.east(3), block("electric_lamp").defaultBlockState());
        give(level, player, on, "minecraft:coal", 32);
        ((Operable) level.getBlockEntity(on)).useEmptyHand(player);
        // motor eletrico por pecas: as etapas das duas carcacas, e um motor a carvao, gerador, cabo e os dois motores girando
        for (int i = 0; i < 6; i++) {
            for (int row = 0; row < 2; row++) {
                BlockState box = facing(row == 0 ? ModBlocks.MOTOR_HOUSING.get() : ModBlocks.INDUSTRIAL_MOTOR_HOUSING.get(), Direction.SOUTH)
                        .setValue(com.mechanica.electrical.minecraft.AssembledMotorBlock.PARTS, Math.min(i, 4))
                        .setValue(com.mechanica.electrical.minecraft.AssembledMotorBlock.ROTOR, com.mechanica.electrical.minecraft.AssembledMotorBlock.Fitted.values()[i < 3 ? 0 : i < 5 ? 1 : 2]);
                place(level, o.offset(216 + 2 * i, 1 + row, -2 * row), box);
                place(level, o.offset(216 + 2 * i, row, -2 * row), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        BlockPos coal = o.offset(232, 1, 0);
        place(level, coal, facing(ModBlocks.ENGINE_BLOCK.get(), Direction.EAST).setValue(com.mechanica.structures.minecraft.AssembledEngineBlock.PARTS, 5));
        place(level, coal.east(), facing(block("generator"), Direction.EAST));
        for (int i = 2; i <= 5; i++) {
            if (i != 3 && i != 5) {
                place(level, coal.east(i), block("electric_cable").defaultBlockState());
            }
        }
        place(level, coal.east(3).below(), block("electric_cable").defaultBlockState());
        place(level, coal.east(2).below(), block("electric_cable").defaultBlockState());
        place(level, coal.east(4).below(), block("electric_cable").defaultBlockState());
        for (int i = 0; i < 2; i++) {
            BlockPos at = coal.east(3 + 2 * i);
            place(level, at, facing(ModBlocks.MOTOR_HOUSING.get(), Direction.SOUTH).setValue(com.mechanica.electrical.minecraft.AssembledMotorBlock.PARTS, 4)
                    .setValue(com.mechanica.electrical.minecraft.AssembledMotorBlock.ROTOR, com.mechanica.electrical.minecraft.AssembledMotorBlock.Fitted.values()[1 + i]));
            place(level, at.north(), ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            ((com.mechanica.electrical.minecraft.AssembledMotorBlockEntity) level.getBlockEntity(at)).switchOn(true);
        }
        give(level, player, coal, "minecraft:coal", 32);
        ((Operable) level.getBlockEntity(coal)).useEmptyHand(player);
        // motores maiores: as etapas em duas fileiras, e um de cada ligado com radiadores
        for (int i = 0; i < 8; i++) {
            place(level, o.offset(180 + 2 * i, 4, 0), facing(ModBlocks.INDUSTRIAL_ENGINE_BLOCK.get(), Direction.NORTH).setValue(com.mechanica.structures.minecraft.AssembledEngineBlock.PARTS, i));
            if (i < 7) {
                place(level, o.offset(180 + 2 * i, 1, 0), facing(ModBlocks.V_ENGINE_BLOCK.get(), Direction.NORTH).setValue(com.mechanica.structures.minecraft.AssembledEngineBlock.PARTS, i));
                place(level, o.offset(180 + 2 * i, 0, 0), Blocks.SMOOTH_STONE.defaultBlockState());
            }
            place(level, o.offset(180 + 2 * i, 3, 0), Blocks.SMOOTH_STONE.defaultBlockState());
        }
        for (int i = 0; i < 2; i++) {
            BlockPos big = o.offset(200 + 3 * i, 1, 0);
            place(level, big, facing(i == 0 ? ModBlocks.V_ENGINE_BLOCK.get() : ModBlocks.INDUSTRIAL_ENGINE_BLOCK.get(), Direction.SOUTH)
                    .setValue(com.mechanica.structures.minecraft.AssembledEngineBlock.PARTS, 6 + i));
            place(level, big.east(), facing(i == 0 ? ModBlocks.ENGINE_RADIATOR.get() : ModBlocks.INDUSTRIAL_RADIATOR.get(), Direction.SOUTH));
            give(level, player, big, "minecraft:coal", 32);
            ((Operable) level.getBlockEntity(big)).useEmptyHand(player);
        }
        // cardas: na diagonal com cada barra, e um que muda de direcao
        cardan(level, player, o.offset(119, 0, 0), new BlockPos(4, 1, -2), Direction.WEST, "driveshaft");
        cardan(level, player, o.offset(119, 2, -4), new BlockPos(4, 0, 3), Direction.NORTH, "driveshaft");
        cardan(level, player, o.offset(130, 0, 0), new BlockPos(9, 3, -2), Direction.WEST, "reinforced_driveshaft");
        cardan(level, player, o.offset(129, 0, 3), new BlockPos(14, 5, 0), Direction.WEST, "heavy_driveshaft");
        // o cabo em todas as formas: solto, reto deitado e em pe, curva, cruzamento nas tres direcoes
        List.of(new BlockPos(45, 0, 0), new BlockPos(47, 0, 0), new BlockPos(48, 0, 0), new BlockPos(49, 0, 0), new BlockPos(48, 1, 0), new BlockPos(48, 2, 0), new BlockPos(48, 0, 1), new BlockPos(48, 0, -1),
                new BlockPos(51, 0, 0), new BlockPos(51, 0, 1), new BlockPos(51, 1, 0)).forEach(p -> place(level, o.offset(p), block("electric_cable").defaultBlockState()));
        // baterias carregadas para os seis lados, cada uma com cabo e lampada; a ultima esta gasta
        for (Direction side : Direction.values()) {
            BlockPos at = o.offset(17 + 3 * side.ordinal(), 2, 0);
            BlockState state = block(side.getAxis() == Direction.Axis.Z ? "advanced_battery" : "basic_battery").defaultBlockState().setValue(com.mechanica.electrical.minecraft.BatteryBlock.TERMINALS, side);
            place(level, at, state);
            ItemStack stack = new ItemStack(state.getBlock());
            stack.set(com.mechanica.registry.ModDataComponents.BATTERY.get(), new com.mechanica.electrical.minecraft.PackedBattery(1.5e5 * (1 + side.ordinal()) * 0.6, side == Direction.EAST ? 0.6 : 1.0, 0.0));
            level.getBlockEntity(at).applyComponentsFromItemStack(stack);
            place(level, at.relative(side, 2), block("electric_lamp").defaultBlockState());
            place(level, at.relative(side), block("electric_cable").defaultBlockState());
        }
    }

    private static void give(ServerLevel level, ServerPlayer player, BlockPos at, String item, int count) {
        if (level.getBlockEntity(at) instanceof Operable machine) {
            // ferramentas so aceitam o material da peca escolhida: agachado passa para a proxima
            boolean tool = level.getBlockState(at).getBlock() instanceof MachineToolBlock;
            for (int i = 0; i < MAX_RECIPES && !machine.useItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)), count), player) && tool; i++) {
                machine.useSneaking(player);
            }
        }
    }

    /** Motor grande, eixo e processador grande, de costas um para o outro ao longo de uma parede de modulos. */
    private static void large(ServerLevel level, ServerPlayer player) {
        BlockPos engine = new BlockPos(CORE_X, GROUND, CORE_Z);
        level.setBlock(engine, facing(block("engine_core"), Direction.WEST), Block.UPDATE_ALL);
        module(level, engine.above(), "casing_module");
        module(level, engine.above().west(), "turbine_module");
        module(level, engine.above().north(), "burner_module");
        module(level, engine.above().south(), "turbine_module");
        module(level, engine.above(2), "casing_module");
        module(level, engine.above(2).south(), "bearing_module");
        module(level, engine.above(2).west(), "cooling_module");
        module(level, engine.above(2).north(), "burner_module");
        give(level, player, engine, "minecraft:coal", 64);
        for (int i = 1; i < 5; i++) {
            level.setBlock(engine.east(i), ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X), Block.UPDATE_ALL);
        }
        BlockPos processor = engine.east(5);
        level.setBlock(processor, facing(block("processor_core"), Direction.EAST), Block.UPDATE_ALL);
        module(level, processor.above(), "casing_module");
        module(level, processor.above().south(), "drive_module");
        module(level, processor.above().east(), "bearing_module");
        module(level, processor.above(2), "casing_module");
        module(level, processor.above(2).south(), "drive_module");
        module(level, processor.above(2).east(), "bearing_module");
        give(level, player, processor, "mechanica:crusher", 1);
        give(level, player, processor, "minecraft:cobblestone", 64);
    }

    private static void place(ServerLevel level, BlockPos at, BlockState state) {
        level.setBlock(at, Block.updateFromNeighbourShapes(state, level, at), Block.UPDATE_ALL);
    }

    /** Reservatorio, bomba, valvula, caldeira, turbina e condensador encostado em agua. */
    private static void steam(ServerLevel level, ServerPlayer player) {
        BlockPos o = new BlockPos(11, GROUND, GEARS_Z);
        BlockPos turbine = o.offset(2, 1, 0);
        place(level, o, facing(block("boiler"), Direction.SOUTH));
        place(level, turbine, facing(block("steam_turbine"), Direction.SOUTH));
        place(level, turbine.below(), block("condenser").defaultBlockState());
        for (BlockPos p : List.of(turbine.below().east(), turbine.below().south().east())) {
            level.setBlock(p.below(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(turbine.below().below(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos p : List.of(o.above(), o.above(2), o.above(2).east(), o.above(2).east(2))) {
            place(level, p, block("steam_pipe").defaultBlockState());
        }
        along(level, turbine.north(), "shaft", Direction.Axis.Z);
        // agua: reservatorio, bomba com motor, valvula e caldeira
        BlockPos pump = o.west(3);
        level.setBlock(pump.west().below(), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
        place(level, pump.west(), block("storage_tank").defaultBlockState());
        Garage.belt(level, player, pump.west(), pump.west(), "minecraft:water_bucket");
        place(level, pump, facing(block("fluid_pump"), Direction.EAST));
        level.setBlock(pump.north(), facing(block("fuel_engine"), Direction.NORTH), Block.UPDATE_ALL);
        give(level, player, pump.north(), "minecraft:coal", 64);
        along(level, o.west(2), "fluid_valve", Direction.Axis.X);
        place(level, o.west(1), block("fluid_pipe").defaultBlockState());
        Garage.belt(level, player, o, o, "minecraft:water_bucket");
        give(level, player, o, "minecraft:coal", 64);
    }

    private static void along(ServerLevel level, BlockPos at, String id, Direction.Axis axis) {
        level.setBlock(at, block(id).defaultBlockState().setValue(BlockStateProperties.AXIS, axis), Block.UPDATE_ALL);
    }

    /** Todas as transmissoes numa parede, com os eixos apontando para a camera. */
    private static void gears(ServerLevel level, ServerPlayer player) {
        BlockPos o = new BlockPos(0, GROUND, GEARS_Z);
        level.setBlock(o.offset(0, 0, -1), facing(block("fuel_engine"), Direction.NORTH), Block.UPDATE_ALL);
        give(level, player, o.offset(0, 0, -1), "minecraft:coal", 64);
        along(level, o, "cogwheel", Direction.Axis.Z);
        along(level, o.east(), "cogwheel", Direction.Axis.Z);
        along(level, o.offset(2, 1, 0), "large_cogwheel", Direction.Axis.Z);
        along(level, o.offset(2, 1, 1), "pulley", Direction.Axis.Z);
        along(level, o.offset(5, 2, 1), "pulley", Direction.Axis.Z);
        along(level, o.offset(5, 2, 2), "shaft", Direction.Axis.Z);
        along(level, o.offset(0, 0, 1), "pulley", Direction.Axis.Z);
        along(level, o.offset(-2, 1, 1), "pulley", Direction.Axis.Z);
        level.setBlock(o.offset(-2, 1, 0), block("cardan").defaultBlockState().setValue(CardanBlock.FACING, Direction.SOUTH).setValue(CardanBlock.TURN, CardanBlock.Turn.UP), Block.UPDATE_ALL);
        level.setBlock(o.offset(-2, 2, 0), facing(block("reverser"), Direction.UP), Block.UPDATE_ALL);
        level.setBlock(o.offset(-2, 3, 0), block("cardan").defaultBlockState().setValue(CardanBlock.FACING, Direction.EAST).setValue(CardanBlock.TURN, CardanBlock.Turn.DOWN), Block.UPDATE_ALL);
        along(level, o.offset(-1, 3, 0), "shaft", Direction.Axis.X);
        level.setBlock(o.offset(0, 3, 0), block("cardan").defaultBlockState().setValue(CardanBlock.FACING, Direction.SOUTH).setValue(CardanBlock.TURN, CardanBlock.Turn.SIDE), Block.UPDATE_ALL);
        along(level, o.offset(0, 3, 1), "shaft", Direction.Axis.Z);
        Garage.belt(level, player, o.offset(2, 1, 1), o.offset(5, 2, 1), "mechanica:drive_belt");
        Garage.belt(level, player, o.offset(0, 0, 1), o.offset(-2, 1, 1), "minecraft:chain");
    }


    private static void module(ServerLevel level, BlockPos at, String id) {
        level.setBlock(at, block(id).defaultBlockState(), Block.UPDATE_ALL);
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
