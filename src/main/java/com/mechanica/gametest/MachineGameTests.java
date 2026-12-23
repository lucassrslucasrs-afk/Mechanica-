package com.mechanica.gametest;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mechanica.industrial.minecraft.ShaftBlock;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.registry.ModItems;
import com.mechanica.storage.bulk.StorageKind;
import com.mechanica.storage.minecraft.TransportBlock;
import com.mechanica.storage.transport.TransportKind;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.minecraft.BlockSnapshot;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** As maquinas funcionam no mundo: motor, eixo, prensa, esteira, armazenamento e estruturas. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private static final int Y = 4;
    private static final int Z = 4;
    private static final int ONE_MINUTE = 1200;

    private MachineGameTests() {}

    private static BlockPos at(int x) {
        return new BlockPos(x, Y, Z);
    }

    private static IItemHandler inventory(GameTestHelper helper, BlockPos pos, Direction side) {
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), side);
        helper.assertTrue(handler != null, "sem inventario em " + pos);
        return handler;
    }

    private static void put(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        helper.assertTrue(ItemHandlerHelper.insertItem(inventory(helper, pos, Direction.UP), stack, false).isEmpty(), "nao coube em " + pos);
    }

    private static int count(IItemHandler handler, Item item) {
        int sum = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            sum += handler.getStackInSlot(i).is(item) ? handler.getStackInSlot(i).getCount() : 0;
        }
        return sum;
    }

    /** Motor em x = 1 com o eixo para o leste, ja com carvao. */
    private static void engine(GameTestHelper helper) {
        helper.setBlock(at(1), ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        put(helper, at(1), new ItemStack(Items.COAL, 16));
    }

    /** Carvao, motor, dois eixos e prensa: um lingote vira uma chapa. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 3 * ONE_MINUTE)
    public static void enginePressesAPlate(GameTestHelper helper) {
        engine(helper);
        for (int x = 2; x <= 3; x++) {
            helper.setBlock(at(x), ModBlocks.SHAFT.get().defaultBlockState().setValue(ShaftBlock.AXIS, Direction.Axis.X));
        }
        helper.setBlock(at(4), ModBlocks.PROCESSING.get(ProcessKind.PRESS).get().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        put(helper, at(4), new ItemStack(Items.IRON_INGOT, 1));
        helper.succeedWhen(() -> helper.assertTrue(count(inventory(helper, at(4), Direction.DOWN), ModItems.IRON_PLATE.get()) == 1, "sem chapa ainda"));
    }

    /** O motor move uma esteira que enche um bau. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void conveyorFillsAChest(GameTestHelper helper) {
        engine(helper);
        for (int x = 2; x <= 4; x++) {
            helper.setBlock(at(x), ModBlocks.TRANSPORTS.get(TransportKind.CONVEYOR).get().defaultBlockState().setValue(TransportBlock.FACING, Direction.EAST));
        }
        helper.setBlock(at(5), Blocks.CHEST);
        put(helper, at(2), new ItemStack(Items.COBBLESTONE, 4));
        helper.succeedWhen(() -> helper.assertTrue(count(inventory(helper, at(5), Direction.UP), Items.COBBLESTONE) == 4, "o bau ainda nao recebeu tudo"));
    }

    /** Quebrar um contêiner cheio solta um item so, com tudo dentro. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void brokenContainerKeepsItsContents(GameTestHelper helper) {
        BlockPos pos = at(4);
        helper.setBlock(pos, ModBlocks.STORAGES.get(StorageKind.CONTAINER).get());
        put(helper, pos, new ItemStack(Items.DIAMOND, 5));
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.runAfterDelay(2, () -> {
            List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(3.0));
            helper.assertTrue(dropped.size() == 1, dropped.size() + " itens no chao");
            helper.assertTrue(dropped.get(0).getItem().has(ModDataComponents.STORED.get()), "o conteudo se perdeu");
            helper.succeed();
        });
    }

    /** Dados estragados: nada sai do bloco, e o original continua guardado, sem duplicar. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void unreadableContainerIsPreserved(GameTestHelper helper) {
        BlockPos pos = at(4);
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        helper.setBlock(pos, ModBlocks.STORAGES.get(StorageKind.CONTAINER).get());
        put(helper, pos, new ItemStack(Items.DIAMOND, 5));
        PersistentBlockEntity block = (PersistentBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        CompoundTag broken = block.saveWithFullMetadata(registries);
        broken.getCompound("items").putInt("Size", 3);
        block.loadWithComponents(broken, registries);
        helper.assertTrue(block.hasUnreadableData(), "aceitou um inventario do tamanho errado");
        helper.assertTrue(count(inventory(helper, pos, Direction.UP), Items.DIAMOND) == 0, "da para tirar itens que tambem estao na copia");
        helper.assertTrue(broken.getCompound("items").equals(block.saveWithFullMetadata(registries).getCompound("items")), "a copia mudou");
        helper.succeed();
    }

    /** Montar tira os blocos do mundo; desmontar devolve todos ao lugar. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void structureComesApartAndBack(GameTestHelper helper) {
        List<BlockPos> blocks = List.of(at(3), at(4), at(5), at(4).above());
        blocks.forEach(p -> helper.setBlock(p, Blocks.OAK_PLANKS));
        StructureManager manager = StructureManager.get(helper.getLevel());
        AssemblyResult<BlockSnapshot> made = manager.assemble(SelectionRequest.of(LevelStructureView.toGridPos(helper.absolutePos(at(4))), SelectionMode.CONNECTED,
                StructureLimits.of(MechanicaConfig.serverSettings())));
        helper.assertTrue(made.structure() != null && made.structure().parts().size() == blocks.size(), "montagem: " + made.status());
        blocks.forEach(p -> helper.assertBlockPresent(Blocks.AIR, p));
        StructureManager.Disassembly back = manager.disassemble(made.structure().id());
        helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "desmontagem falhou");
        blocks.forEach(p -> helper.assertBlockPresent(Blocks.OAK_PLANKS, p));
        helper.succeed();
    }
}
