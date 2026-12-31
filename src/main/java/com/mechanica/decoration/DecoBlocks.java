package com.mechanica.decoration;

import com.mechanica.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocos de decoracao: construcao, fabrica e motor, veiculo e fazenda. Nenhum tem funcao de maquina.
 *
 * <p>ARQUIVO GERADO por tools/art/deco.py, junto com texturas, modelos, receitas e nomes: mude la, nao aqui.
 */
public final class DecoBlocks {
    private DecoBlocks() {}

    private static final List<DeferredBlock<? extends Block>> ALL = new ArrayList<>();
    /** Grupo de cada bloco (construcao, fabrica, veiculo, fazenda), para a aba e o catalogo. */
    public static final Map<String, String> GROUPS = new LinkedHashMap<>();
    private static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();

    private static <T extends Block> DeferredBlock<T> block(String id, Function<BlockBehaviour.Properties, T> make, BlockBehaviour.Properties properties) {
        DeferredBlock<T> b = ModBlocks.REGISTER.registerBlock(id, make, properties);
        ALL.add(b);
        return b;
    }

    public static final DeferredBlock<Block> INDUSTRIAL_BRICKS = block("industrial_bricks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> INDUSTRIAL_BRICKS_STAIRS = block("industrial_bricks_stairs", p -> new StairBlock(INDUSTRIAL_BRICKS.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> INDUSTRIAL_BRICKS_SLAB = block("industrial_bricks_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<WallBlock> INDUSTRIAL_BRICKS_WALL = block("industrial_bricks_wall", WallBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> SOOTY_BRICKS = block("sooty_bricks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> SOOTY_BRICKS_STAIRS = block("sooty_bricks_stairs", p -> new StairBlock(SOOTY_BRICKS.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> SOOTY_BRICKS_SLAB = block("sooty_bricks_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<WallBlock> SOOTY_BRICKS_WALL = block("sooty_bricks_wall", WallBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CONCRETE_BLOCK = block("concrete_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> CONCRETE_BLOCK_STAIRS = block("concrete_block_stairs", p -> new StairBlock(CONCRETE_BLOCK.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> CONCRETE_BLOCK_SLAB = block("concrete_block_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<WallBlock> CONCRETE_BLOCK_WALL = block("concrete_block_wall", WallBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CONCRETE_TILES = block("concrete_tiles", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> CONCRETE_TILES_STAIRS = block("concrete_tiles_stairs", p -> new StairBlock(CONCRETE_TILES.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> CONCRETE_TILES_SLAB = block("concrete_tiles_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> ASPHALT = block("asphalt", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> ASPHALT_STAIRS = block("asphalt_stairs", p -> new StairBlock(ASPHALT.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> ASPHALT_SLAB = block("asphalt_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<DecoAxisBlock> ASPHALT_LINE = block("asphalt_line", DecoAxisBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<DecoAxisBlock> ASPHALT_CROSSING = block("asphalt_crossing", DecoAxisBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> RIVETED_STEEL = block("riveted_steel", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> RIVETED_STEEL_STAIRS = block("riveted_steel_stairs", p -> new StairBlock(RIVETED_STEEL.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> RIVETED_STEEL_SLAB = block("riveted_steel_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> TREAD_PLATE = block("tread_plate", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> TREAD_PLATE_STAIRS = block("tread_plate_stairs", p -> new StairBlock(TREAD_PLATE.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> TREAD_PLATE_SLAB = block("tread_plate_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> RUSTY_STEEL = block("rusty_steel", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> RUSTY_STEEL_STAIRS = block("rusty_steel_stairs", p -> new StairBlock(RUSTY_STEEL.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> RUSTY_STEEL_SLAB = block("rusty_steel_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> COPPER_SHEET = block("copper_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> COPPER_SHEET_STAIRS = block("copper_sheet_stairs", p -> new StairBlock(COPPER_SHEET.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> COPPER_SHEET_SLAB = block("copper_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> PATINA_COPPER_SHEET = block("patina_copper_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> PATINA_COPPER_SHEET_STAIRS = block("patina_copper_sheet_stairs", p -> new StairBlock(PATINA_COPPER_SHEET.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> PATINA_COPPER_SHEET_SLAB = block("patina_copper_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> HAZARD_STRIPES = block("hazard_stripes", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> HAZARD_STRIPES_SLAB = block("hazard_stripes_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> WARNING_STRIPES = block("warning_stripes", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> WARNING_STRIPES_SLAB = block("warning_stripes_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> STEEL_GRATE = block("steel_grate", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
    public static final DeferredBlock<SlabBlock> STEEL_GRATE_SLAB = block("steel_grate_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
    public static final DeferredBlock<RotatedPillarBlock> STEEL_BEAM = block("steel_beam", RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> VENT_GRILLE = block("vent_grille", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<IronBarsBlock> STEEL_RAILING = block("steel_railing", IronBarsBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
    public static final DeferredBlock<TransparentBlock> REINFORCED_GLASS = block("reinforced_glass", TransparentBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.6F, 1.0F).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false));
    public static final DeferredBlock<IronBarsBlock> REINFORCED_GLASS_PANE = block("reinforced_glass_pane", IronBarsBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.6F, 1.0F).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
    public static final DeferredBlock<Block> FACTORY_LAMP = block("factory_lamp", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> 15));
    public static final DeferredBlock<Block> WARNING_LAMP = block("warning_lamp", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> 11));
    public static final DeferredBlock<DecoFacingBlock> GAUGE_PANEL = block("gauge_panel", DecoFacingBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<RotatedPillarBlock> PIPE_COLUMN = block("pipe_column", RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> WHITE_PAINTED_SHEET = block("white_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> WHITE_PAINTED_SHEET_SLAB = block("white_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> ORANGE_PAINTED_SHEET = block("orange_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> ORANGE_PAINTED_SHEET_SLAB = block("orange_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> MAGENTA_PAINTED_SHEET = block("magenta_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> MAGENTA_PAINTED_SHEET_SLAB = block("magenta_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> LIGHT_BLUE_PAINTED_SHEET = block("light_blue_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> LIGHT_BLUE_PAINTED_SHEET_SLAB = block("light_blue_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> YELLOW_PAINTED_SHEET = block("yellow_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> YELLOW_PAINTED_SHEET_SLAB = block("yellow_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> LIME_PAINTED_SHEET = block("lime_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> LIME_PAINTED_SHEET_SLAB = block("lime_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> PINK_PAINTED_SHEET = block("pink_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> PINK_PAINTED_SHEET_SLAB = block("pink_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> GRAY_PAINTED_SHEET = block("gray_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> GRAY_PAINTED_SHEET_SLAB = block("gray_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> LIGHT_GRAY_PAINTED_SHEET = block("light_gray_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> LIGHT_GRAY_PAINTED_SHEET_SLAB = block("light_gray_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CYAN_PAINTED_SHEET = block("cyan_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> CYAN_PAINTED_SHEET_SLAB = block("cyan_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> PURPLE_PAINTED_SHEET = block("purple_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> PURPLE_PAINTED_SHEET_SLAB = block("purple_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BLUE_PAINTED_SHEET = block("blue_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> BLUE_PAINTED_SHEET_SLAB = block("blue_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BROWN_PAINTED_SHEET = block("brown_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> BROWN_PAINTED_SHEET_SLAB = block("brown_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> GREEN_PAINTED_SHEET = block("green_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> GREEN_PAINTED_SHEET_SLAB = block("green_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> RED_PAINTED_SHEET = block("red_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> RED_PAINTED_SHEET_SLAB = block("red_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BLACK_PAINTED_SHEET = block("black_painted_sheet", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> BLACK_PAINTED_SHEET_SLAB = block("black_painted_sheet_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<DecoFacingBlock> RADIATOR_GRILLE = block("radiator_grille", DecoFacingBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CHROME_BLOCK = block("chrome_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> CHROME_BLOCK_SLAB = block("chrome_block_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> UPHOLSTERY = block("upholstery", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8F, 0.8F).sound(SoundType.WOOL));
    public static final DeferredBlock<SlabBlock> UPHOLSTERY_SLAB = block("upholstery_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8F, 0.8F).sound(SoundType.WOOL));
    public static final DeferredBlock<Block> REINFORCED_PLANKS = block("reinforced_planks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<StairBlock> REINFORCED_PLANKS_STAIRS = block("reinforced_planks_stairs", p -> new StairBlock(REINFORCED_PLANKS.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<SlabBlock> REINFORCED_PLANKS_SLAB = block("reinforced_planks_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<Block> BARN_PLANKS = block("barn_planks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<StairBlock> BARN_PLANKS_STAIRS = block("barn_planks_stairs", p -> new StairBlock(BARN_PLANKS.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<SlabBlock> BARN_PLANKS_SLAB = block("barn_planks_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<Block> CORRUGATED_IRON = block("corrugated_iron", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<StairBlock> CORRUGATED_IRON_STAIRS = block("corrugated_iron_stairs", p -> new StairBlock(CORRUGATED_IRON.get().defaultBlockState(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SlabBlock> CORRUGATED_IRON_SLAB = block("corrugated_iron_slab", SlabBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> WOODEN_CRATE = block("wooden_crate", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<Block> FEED_SACKS = block("feed_sacks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.8F, 0.8F).sound(SoundType.WOOL));
    public static final DeferredBlock<FenceBlock> STEEL_FENCE = block("steel_fence", FenceBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> OIL_DRUM = block("oil_drum", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());

    static {
        GROUPS.put("industrial_bricks", "build");
        GROUPS.put("industrial_bricks_stairs", "build");
        GROUPS.put("industrial_bricks_slab", "build");
        GROUPS.put("industrial_bricks_wall", "build");
        GROUPS.put("sooty_bricks", "build");
        GROUPS.put("sooty_bricks_stairs", "build");
        GROUPS.put("sooty_bricks_slab", "build");
        GROUPS.put("sooty_bricks_wall", "build");
        GROUPS.put("concrete_block", "build");
        GROUPS.put("concrete_block_stairs", "build");
        GROUPS.put("concrete_block_slab", "build");
        GROUPS.put("concrete_block_wall", "build");
        GROUPS.put("concrete_tiles", "build");
        GROUPS.put("concrete_tiles_stairs", "build");
        GROUPS.put("concrete_tiles_slab", "build");
        GROUPS.put("asphalt", "build");
        GROUPS.put("asphalt_stairs", "build");
        GROUPS.put("asphalt_slab", "build");
        GROUPS.put("asphalt_line", "build");
        GROUPS.put("asphalt_crossing", "build");
        GROUPS.put("riveted_steel", "factory");
        GROUPS.put("riveted_steel_stairs", "factory");
        GROUPS.put("riveted_steel_slab", "factory");
        GROUPS.put("tread_plate", "factory");
        GROUPS.put("tread_plate_stairs", "factory");
        GROUPS.put("tread_plate_slab", "factory");
        GROUPS.put("rusty_steel", "factory");
        GROUPS.put("rusty_steel_stairs", "factory");
        GROUPS.put("rusty_steel_slab", "factory");
        GROUPS.put("copper_sheet", "factory");
        GROUPS.put("copper_sheet_stairs", "factory");
        GROUPS.put("copper_sheet_slab", "factory");
        GROUPS.put("patina_copper_sheet", "factory");
        GROUPS.put("patina_copper_sheet_stairs", "factory");
        GROUPS.put("patina_copper_sheet_slab", "factory");
        GROUPS.put("hazard_stripes", "factory");
        GROUPS.put("hazard_stripes_slab", "factory");
        GROUPS.put("warning_stripes", "factory");
        GROUPS.put("warning_stripes_slab", "factory");
        GROUPS.put("steel_grate", "factory");
        GROUPS.put("steel_grate_slab", "factory");
        GROUPS.put("steel_beam", "factory");
        GROUPS.put("vent_grille", "factory");
        GROUPS.put("steel_railing", "factory");
        GROUPS.put("reinforced_glass", "factory");
        GROUPS.put("reinforced_glass_pane", "factory");
        GROUPS.put("factory_lamp", "factory");
        GROUPS.put("warning_lamp", "factory");
        GROUPS.put("gauge_panel", "factory");
        GROUPS.put("pipe_column", "factory");
        GROUPS.put("white_painted_sheet", "vehicle");
        GROUPS.put("white_painted_sheet_slab", "vehicle");
        GROUPS.put("orange_painted_sheet", "vehicle");
        GROUPS.put("orange_painted_sheet_slab", "vehicle");
        GROUPS.put("magenta_painted_sheet", "vehicle");
        GROUPS.put("magenta_painted_sheet_slab", "vehicle");
        GROUPS.put("light_blue_painted_sheet", "vehicle");
        GROUPS.put("light_blue_painted_sheet_slab", "vehicle");
        GROUPS.put("yellow_painted_sheet", "vehicle");
        GROUPS.put("yellow_painted_sheet_slab", "vehicle");
        GROUPS.put("lime_painted_sheet", "vehicle");
        GROUPS.put("lime_painted_sheet_slab", "vehicle");
        GROUPS.put("pink_painted_sheet", "vehicle");
        GROUPS.put("pink_painted_sheet_slab", "vehicle");
        GROUPS.put("gray_painted_sheet", "vehicle");
        GROUPS.put("gray_painted_sheet_slab", "vehicle");
        GROUPS.put("light_gray_painted_sheet", "vehicle");
        GROUPS.put("light_gray_painted_sheet_slab", "vehicle");
        GROUPS.put("cyan_painted_sheet", "vehicle");
        GROUPS.put("cyan_painted_sheet_slab", "vehicle");
        GROUPS.put("purple_painted_sheet", "vehicle");
        GROUPS.put("purple_painted_sheet_slab", "vehicle");
        GROUPS.put("blue_painted_sheet", "vehicle");
        GROUPS.put("blue_painted_sheet_slab", "vehicle");
        GROUPS.put("brown_painted_sheet", "vehicle");
        GROUPS.put("brown_painted_sheet_slab", "vehicle");
        GROUPS.put("green_painted_sheet", "vehicle");
        GROUPS.put("green_painted_sheet_slab", "vehicle");
        GROUPS.put("red_painted_sheet", "vehicle");
        GROUPS.put("red_painted_sheet_slab", "vehicle");
        GROUPS.put("black_painted_sheet", "vehicle");
        GROUPS.put("black_painted_sheet_slab", "vehicle");
        GROUPS.put("radiator_grille", "vehicle");
        GROUPS.put("chrome_block", "vehicle");
        GROUPS.put("chrome_block_slab", "vehicle");
        GROUPS.put("upholstery", "vehicle");
        GROUPS.put("upholstery_slab", "vehicle");
        GROUPS.put("reinforced_planks", "farm");
        GROUPS.put("reinforced_planks_stairs", "farm");
        GROUPS.put("reinforced_planks_slab", "farm");
        GROUPS.put("barn_planks", "farm");
        GROUPS.put("barn_planks_stairs", "farm");
        GROUPS.put("barn_planks_slab", "farm");
        GROUPS.put("corrugated_iron", "farm");
        GROUPS.put("corrugated_iron_stairs", "farm");
        GROUPS.put("corrugated_iron_slab", "farm");
        GROUPS.put("wooden_crate", "farm");
        GROUPS.put("feed_sacks", "farm");
        GROUPS.put("steel_fence", "farm");
        GROUPS.put("oil_drum", "farm");
    }

    /** Chamado no fim do registro de blocos: so garante que esta classe carregou a tempo. */
    public static void init() {}

    /** Os itens dos blocos, no registro de itens do mod. */
    public static void registerItems(DeferredRegister.Items items) {
        ALL.forEach(b -> ITEMS.add(items.registerSimpleBlockItem(b)));
    }

    public static List<DeferredBlock<? extends Block>> blocks() {
        return Collections.unmodifiableList(ALL);
    }

    public static List<DeferredItem<BlockItem>> items() {
        return Collections.unmodifiableList(ITEMS);
    }
}
