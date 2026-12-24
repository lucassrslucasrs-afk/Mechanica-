package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.machining.CuttingTool;
import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.machining.MachiningMath;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModMachineCategories;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Maquina de fabricacao. Um mesmo lingote vira muitas pecas, entao ela segue um programa: agachar e clicar troca a peca, e
 * a ultima opcao desliga.
 */
public final class MachineToolBlockEntity extends BatchMachineBlockEntity {
    private static final int TOOL_SLOT = MachineTool.INPUT_SLOTS + MachineTool.OUTPUT_SLOTS;
    private static final String PROGRAM = "program";
    private static final String TOOL_DAMAGE = "tool_damage";

    /** Id da operacao escolhida; vazio = a primeira. */
    private String program = "";
    /** Desgaste da ferramenta ainda menor que um ponto de durabilidade. */
    private double pendingDamage;

    public MachineToolBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.MACHINE_TOOL.get(), pos, blockState, kind(blockState).spec(), MachineTool.ratedOmega(),
                MachineTool.INPUT_SLOTS, MachineTool.OUTPUT_SLOTS, 1);
    }

    private static MachineTool kind(BlockState state) {
        return ((MachineToolBlock) state.getBlock()).kind();
    }

    private MachineTool kind() {
        return kind(getBlockState());
    }

    private MachiningBook book() {
        return MachiningBook.of(level.registryAccess());
    }

    // ---------- programa ----------

    private Optional<Recipe> selected() {
        List<Recipe> all = book().recipes(kind());
        return all.stream().filter(r -> r.id().equals(program)).findFirst().or(() -> all.stream().findFirst());
    }

    @Override
    List<Recipe> recipes() {
        return selected().map(List::of).orElse(List.of());
    }

    @Override
    boolean cuts() {
        return kind().cuts();
    }

    /** Passa para a proxima peca; depois da ultima, desliga. */
    @Override
    public Component useSneaking(Player player) {
        List<Recipe> all = book().recipes(kind());
        int next = !machine().isOn() || all.isEmpty() ? 0 : all.indexOf(selected().orElseThrow()) + 1;
        machine().setOn(next < all.size());
        if (next < all.size()) {
            choose(all.get(next), player);
        }
        setChanged();
        return machine().isOn() ? describe(all, next) : Component.translatable("machine.mechanica.switched_off");
    }

    private void choose(Recipe recipe, Player player) {
        program = recipe.id();
        returnInputs(player); // o material da peca anterior pode nao servir
        replan();
        setChanged();
    }

    /** Peca escolhida e o material que ela pede. */
    private static Component describe(List<Recipe> all, int index) {
        return Component.translatable("machine.mechanica.program", index + 1, all.size(), all.get(index).products().get(0).getHoverName(),
                RecipeText.inputs(all.get(index)));
    }

    /** Clicar com a peca pronta escolhe a operacao que a faz, sem passar pelas outras; falso se o item e material da atual. */
    private boolean chooseByProduct(ItemStack stack, Player player) {
        if (stack.isEmpty() || recipes().stream().flatMap(r -> r.inputs().stream()).anyMatch(i -> ItemRefs.matches(stack, i.item()))) {
            return false;
        }
        for (Recipe r : book().recipes(kind())) {
            if (r.products().get(0).is(stack.getItem())) {
                choose(r, player);
                return true;
            }
        }
        return false;
    }

    // ---------- operacao ----------

    private MachiningMath.Mounted mounted() {
        ItemStack stack = items.getStackInSlot(TOOL_SLOT);
        CuttingTool tool = book().tool(stack);
        return tool == null ? MachiningMath.Mounted.NONE : new MachiningMath.Mounted(tool,
                stack.getMaxDamage() > 0 ? Math.clamp((double) stack.getDamageValue() / stack.getMaxDamage(), 0.0, 1.0) : 0.0);
    }

    @Override
    MachineWork.Job job(Recipe recipe) {
        MachiningBook.Entry e = book().entry(recipe.id());
        return MachiningMath.job(recipe.id(), kind(), e.definition(), e.material(), mounted(), machine().wear().effectiveWear());
    }

    @Override
    Optional<MachineIssue> refusal(Recipe recipe) {
        MachiningBook.Entry e = book().entry(recipe.id());
        return MachiningMath.refusal(kind(), e.definition(), e.material(), mounted(), machine().wear().effectiveWear());
    }

    @Override
    void finished(Recipe recipe) {
        MachiningMath.Mounted m = mounted();
        if (m.tool() == null) {
            return;
        }
        MachiningBook.Entry e = book().entry(recipe.id());
        pendingDamage += MachiningMath.toolDamage(kind(), e.definition(), e.material(), m.tool());
        int whole = (int) pendingDamage;
        pendingDamage -= whole;
        ItemStack tool = items.getStackInSlot(TOOL_SLOT).copy();
        int damage = tool.getDamageValue() + whole;
        if (tool.getMaxDamage() > 0 && damage >= tool.getMaxDamage()) {
            tool = ItemStack.EMPTY; // quebrou
        } else {
            tool.setDamageValue(damage);
        }
        items.setStackInSlot(TOOL_SLOT, tool);
    }

    // ---------- ferramenta ----------

    @Override
    boolean acceptsExtra(int index, ItemStack stack) {
        return kind().cuts() && book().tool(stack) != null;
    }

    /** Ferramenta nova na mao troca com a montada. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        ItemStack old = items.getStackInSlot(TOOL_SLOT);
        if (acceptsExtra(0, stack) && !old.isEmpty()) {
            items.setStackInSlot(TOOL_SLOT, stack.copyWithCount(1));
            stack.consume(1, player);
            player.getInventory().placeItemBackInInventory(old);
            return true;
        }
        return super.useItem(stack, player) || chooseByProduct(stack, player);
    }

    @Override
    protected Component details() {
        var text = super.details().copy().append(" | ").append(selected().map(r -> r.products().get(0).getHoverName()).orElse(Component.empty()));
        if (!kind().cuts()) {
            return text;
        }
        MachiningMath.Mounted m = mounted();
        return m.tool() == null ? text : text.append(" | ").append(Component.translatable("machine.mechanica.tool",
                items.getStackInSlot(TOOL_SLOT).getHoverName(), number("%.0f", 100.0 * (1.0 - m.wear())),
                number("%.3f", MachiningMath.toleranceAtFullFeed(kind(), m, machine().wear().effectiveWear()))));
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.FABRICATION.get();
    }

    // ---------- persistencia ----------

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        tag.putString(PROGRAM, program);
        tag.putDouble(TOOL_DAMAGE, pendingDamage);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        double damage = Validate.inRange(tag.getDouble(TOOL_DAMAGE), 0.0, 1.0, TOOL_DAMAGE);
        super.readData(tag, registries);
        program = tag.getString(PROGRAM);
        pendingDamage = damage;
    }
}
