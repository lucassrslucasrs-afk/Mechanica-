package com.mechanica.exoarmor.equipment;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.core.ExoWear;
import com.mechanica.registry.ModDataComponents;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Le e grava o estado das pecas nos itens e monta a protecao que o jogo usa. */
public final class ExoStacks {
    private ExoStacks() {}

    public static ExoCondition condition(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.EXO_CONDITION.get(), ExoCondition.NEW);
    }

    /** Bracadeiras montadas no peitoral, ou nulo. */
    public static ExoCondition arms(ItemStack chest) {
        return chest.get(ModDataComponents.EXO_ARMS.get());
    }

    public static ExoCell cell(ItemStack chest) {
        return chest.get(ModDataComponents.EXO_CELL.get());
    }

    public static void setCell(ItemStack chest, ExoCell cell) {
        if (cell == null) {
            chest.remove(ModDataComponents.EXO_CELL.get());
            chest.remove(ModDataComponents.EXO_POWER.get());
        } else {
            chest.set(ModDataComponents.EXO_CELL.get(), cell);
        }
    }

    public static ExoMechState mech(ItemStack chest) {
        return chest.getOrDefault(com.mechanica.registry.ModDataComponents.EXO_MECH.get(), ExoMechState.IDLE);
    }

    public static ExoSettings settings(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EXO_SETTINGS.get(), ExoSettings.DEFAULT);
    }

    public static ExoPowerState power(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EXO_POWER.get(), ExoPowerState.OFF);
    }

    /** Modulos e componentes de uma peca (para o peitoral, os dele; as bracadeiras montadas ficam em {@link #armsParts}). */
    public static com.mechanica.exoarmor.modules.ExoParts parts(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.EXO_PARTS.get(), com.mechanica.exoarmor.modules.ExoParts.EMPTY);
    }

    public static com.mechanica.exoarmor.modules.ExoParts armsParts(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EXO_ARMS_PARTS.get(), com.mechanica.exoarmor.modules.ExoParts.EMPTY);
    }

    /** Grava os modulos de uma peca; {@code arms} para as bracadeiras montadas no peitoral. */
    public static void setParts(ItemStack stack, com.mechanica.exoarmor.modules.ExoParts parts, boolean arms) {
        var type = arms ? ModDataComponents.EXO_ARMS_PARTS.get() : ModDataComponents.EXO_PARTS.get();
        if (parts.isEmpty()) {
            stack.remove(type);
        } else {
            stack.set(type, parts);
        }
        refresh(stack);
    }

    public static com.mechanica.exoarmor.mechanics.ExoThrusters.State thrust(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EXO_THRUST.get(), com.mechanica.exoarmor.mechanics.ExoThrusters.State.COLD);
    }

    public static void setThrust(ItemStack chest, com.mechanica.exoarmor.mechanics.ExoThrusters.State s) {
        if (com.mechanica.exoarmor.equipment.ExoThrustState.differs(s, chest.get(ModDataComponents.EXO_THRUST.get()))) {
            chest.set(ModDataComponents.EXO_THRUST.get(), s);
        }
    }

    /** Geracao da peca (MK-I se nunca evoluiu). */
    public static com.mechanica.exoarmor.core.ExoGeneration gen(ItemStack stack) {
        return com.mechanica.exoarmor.core.ExoGeneration.of(stack.getOrDefault(ModDataComponents.EXO_GEN.get(), 1));
    }

    /** Geracao das bracadeiras montadas no peitoral. */
    public static com.mechanica.exoarmor.core.ExoGeneration armsGen(ItemStack chest) {
        return com.mechanica.exoarmor.core.ExoGeneration.of(chest.getOrDefault(ModDataComponents.EXO_ARMS_GEN.get(), 1));
    }

    public static void setGen(ItemStack stack, com.mechanica.exoarmor.core.ExoGeneration gen, boolean arms) {
        var type = arms ? ModDataComponents.EXO_ARMS_GEN.get() : ModDataComponents.EXO_GEN.get();
        if (gen == com.mechanica.exoarmor.core.ExoGeneration.MK1) {
            stack.remove(type);
        } else {
            stack.set(type, gen.level());
        }
        refresh(stack);
    }

    public static double aux(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EXO_AUX.get(), 0.0);
    }

    /** O que os modulos e componentes das pecas vestidas somam. */
    public static com.mechanica.exoarmor.modules.ExoLoadout loadout(LivingEntity wearer) {
        Map<ExoPiece, com.mechanica.exoarmor.modules.ExoParts> out = new EnumMap<>(ExoPiece.class);
        Map<ExoPiece, com.mechanica.exoarmor.core.ExoGeneration> gens = new EnumMap<>(ExoPiece.class);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (stack.getItem() instanceof ExoArmorItem item && slot(item.piece()) == slot) {
                out.put(item.piece(), parts(stack));
                gens.put(item.piece(), gen(stack));
                if (item.piece() == ExoPiece.CHESTPLATE && arms(stack) != null) {
                    out.put(ExoPiece.ARMS, armsParts(stack));
                    gens.put(ExoPiece.ARMS, armsGen(stack));
                }
            }
        }
        return new com.mechanica.exoarmor.modules.ExoLoadout(out, true, gens);
    }

    /** O que um peitoral sozinho soma (ele e as bracadeiras montadas). */
    public static com.mechanica.exoarmor.modules.ExoLoadout loadoutOfChest(ItemStack chest) {
        Map<ExoPiece, com.mechanica.exoarmor.modules.ExoParts> out = new EnumMap<>(ExoPiece.class);
        out.put(ExoPiece.CHESTPLATE, parts(chest));
        Map<ExoPiece, com.mechanica.exoarmor.core.ExoGeneration> gens = new EnumMap<>(ExoPiece.class);
        gens.put(ExoPiece.CHESTPLATE, gen(chest));
        if (arms(chest) != null) {
            out.put(ExoPiece.ARMS, armsParts(chest));
            gens.put(ExoPiece.ARMS, armsGen(chest));
        }
        return new com.mechanica.exoarmor.modules.ExoLoadout(out, true, gens);
    }

    /** Peitoral da exoarmadura vestido, ou vazio. */
    public static ItemStack wornChest(LivingEntity wearer) {
        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof ExoArmorItem item && item.piece() == ExoPiece.CHESTPLATE ? chest : ItemStack.EMPTY;
    }

    public static void set(ItemStack stack, ExoCondition c) {
        stack.set(ModDataComponents.EXO_CONDITION.get(), c);
        refresh(stack);
    }

    public static void setArms(ItemStack chest, ExoCondition arms) {
        if (arms == null) {
            chest.remove(ModDataComponents.EXO_ARMS.get());
        } else {
            chest.set(ModDataComponents.EXO_ARMS.get(), arms);
        }
        refresh(chest);
    }

    /** Peca da exoarmadura que o item e, ou nulo. */
    public static ExoPiece piece(ItemStack stack) {
        return stack.getItem() instanceof ExoArmorItem a ? a.piece() : stack.getItem() instanceof ExoArmsItem ? ExoPiece.ARMS : null;
    }

    /** Armadura e resistencia do item conforme o estado; no peitoral somam as bracadeiras montadas. */
    public static void refresh(ItemStack stack) {
        if (stack.getItem() instanceof ExoArmorItem item) {
            boolean chest = item.piece() == ExoPiece.CHESTPLATE;
            com.mechanica.exoarmor.modules.ExoParts own = parts(stack);
            com.mechanica.exoarmor.modules.ExoParts arms = chest && arms(stack) != null ? armsParts(stack) : com.mechanica.exoarmor.modules.ExoParts.EMPTY;
            int plating = own.count(com.mechanica.exoarmor.modules.ExoModule.PLATING) + arms.count(com.mechanica.exoarmor.modules.ExoModule.PLATING);
            int stabilizers = own.count(com.mechanica.exoarmor.modules.ExoModule.STABILIZER);
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers(item.piece(), condition(stack), chest ? arms(stack) : null, plating, stabilizers,
                    gen(stack), chest ? armsGen(stack) : com.mechanica.exoarmor.core.ExoGeneration.MK1));
        }
    }

    static ItemAttributeModifiers modifiers(ExoPiece piece, ExoCondition c, ExoCondition arms) {
        return modifiers(piece, c, arms, 0, 0);
    }

    /** Placa extra: +2 de armadura cada, que tambem amassam com a peca. Estabilizador: 15% de resistencia a empurrao cada. */
    static ItemAttributeModifiers modifiers(ExoPiece piece, ExoCondition c, ExoCondition arms, int plating, int stabilizers) {
        return modifiers(piece, c, arms, plating, stabilizers, com.mechanica.exoarmor.core.ExoGeneration.MK1, com.mechanica.exoarmor.core.ExoGeneration.MK1);
    }

    /** Com as geracoes: chapas de liga melhor protegem mais (armadura e resistencia vezes o fator da geracao). */
    static ItemAttributeModifiers modifiers(ExoPiece piece, ExoCondition c, ExoCondition arms, int plating, int stabilizers,
            com.mechanica.exoarmor.core.ExoGeneration gen, com.mechanica.exoarmor.core.ExoGeneration armsGen) {
        double armor = ExoWear.armor(piece, c) * gen.armor();
        double tough = ExoWear.toughness(piece, c) * gen.armor();
        if (arms != null) {
            armor += ExoWear.armor(ExoPiece.ARMS, arms) * armsGen.armor();
            tough += ExoWear.toughness(ExoPiece.ARMS, arms) * armsGen.armor();
        }
        armor += plating * PLATE_ARMOR * ExoWear.protection(c);
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot(piece));
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "exo_" + piece.name().toLowerCase(java.util.Locale.ROOT));
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, armor, AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, tough, AttributeModifier.Operation.ADD_VALUE), group);
        if (stabilizers > 0) {
            b.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, 0.15 * stabilizers, AttributeModifier.Operation.ADD_VALUE), group);
        }
        return b.build();
    }

    public static final double PLATE_ARMOR = 2.0;

    public static EquipmentSlot slot(ExoPiece piece) {
        return switch (piece) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE, ARMS -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    /** As pecas vestidas e o estado de cada uma; as bracadeiras contam se estao no peitoral vestido. */
    public static Map<ExoPiece, ExoCondition> worn(LivingEntity wearer) {
        Map<ExoPiece, ExoCondition> out = new EnumMap<>(ExoPiece.class);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (stack.getItem() instanceof ExoArmorItem item && slot(item.piece()) == slot) {
                out.put(item.piece(), condition(stack));
                if (item.piece() == ExoPiece.CHESTPLATE && arms(stack) != null) {
                    out.put(ExoPiece.ARMS, arms(stack));
                }
            }
        }
        return out;
    }

    /** Grava de volta o estado novo de cada peca vestida. */
    public static void store(LivingEntity wearer, Map<ExoPiece, ExoCondition> after) {
        after.forEach((piece, c) -> {
            ItemStack stack = wearer.getItemBySlot(slot(piece));
            if (piece == ExoPiece.ARMS) {
                if (arms(stack) != null && !arms(stack).equals(c)) {
                    setArms(stack, c);
                }
            } else if (stack.getItem() instanceof ExoArmorItem && !condition(stack).equals(c)) {
                set(stack, c);
            }
        });
    }
}
