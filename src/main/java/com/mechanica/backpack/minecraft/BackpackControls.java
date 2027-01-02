package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.propulsion.PropulsionWear;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * As ordens da mochila, iguais venham da tela da mochila, das teclas ou da Central de Controle. Tudo conferido aqui, no
 * servidor, na mochila vestida: escolhas do sistema eletrico ficam na mochila, as da propulsao no modulo.
 */
public final class BackpackControls {
    private BackpackControls() {}

    public static final int LANTERN_MODE = 0;
    public static final int LANTERN_LEVEL = 1;
    public static final int MAGNET = 2;
    public static final int RADIUS_DOWN = 3;
    public static final int RADIUS_UP = 4;
    public static final int PRIORITY = 5;
    public static final int THRUST_TOGGLE = 6;
    public static final int THRUST_INTENSITY = 7;
    public static final int THRUST_PRIMARY = 8;
    public static final int THRUST_MODE = 9;
    public static final int FIELD_REPAIR = 10;
    public static final int RADIUS_DOWN_5 = 11;
    public static final int RADIUS_UP_5 = 12;

    public static boolean apply(ServerPlayer p, int action) {
        ItemStack chest = BackpackEquipment.worn(p);
        if (chest.isEmpty() || BackpackEquipment.data(chest).generation() < 2) {
            return false;
        }
        boolean ok = action >= THRUST_TOGGLE && action <= FIELD_REPAIR ? module(p, chest, action) : electric(chest, action);
        if (ok) {
            BackpackPower.touch(p);
        }
        return ok;
    }

    private static boolean electric(ItemStack chest, int action) {
        BackpackData d = BackpackEquipment.data(chest);
        var s = d.settings();
        var next = switch (action) {
            case LANTERN_MODE -> s.nextLantern();
            case LANTERN_LEVEL -> s.nextLevel();
            case MAGNET -> s.toggleMagnet();
            case RADIUS_DOWN -> s.radius(-1);
            case RADIUS_UP -> s.radius(1);
            case RADIUS_DOWN_5 -> s.radius(-5);
            case RADIUS_UP_5 -> s.radius(5);
            case PRIORITY -> s.swapPriority();
            default -> null;
        };
        if (next == null) {
            return false;
        }
        chest.set(ModDataComponents.BACKPACK.get(), d.withSettings(next)); // a tela aberta le a mochila de novo ao gravar
        return true;
    }

    private static boolean module(ServerPlayer p, ItemStack chest, int action) {
        NonNullList<ItemStack> items = BackpackPower.Access.items(p, chest);
        BackpackData d = BackpackEquipment.data(chest);
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            ItemStack m = items.get(i);
            if (!(m.getItem() instanceof BackpackPropulsionItem pi) || !BackpackLayout.unlocked(i, d.gen())) {
                continue;
            }
            BackpackModuleData md = BackpackPropulsion.current(p, i, BackpackPropulsionItem.data(m));
            BackpackModuleData next;
            if (action == FIELD_REPAIR) {
                if (Math.min(md.wearA(), md.wearB()) >= 0.85) {
                    p.displayClientMessage(Component.translatable("backpack.mechanica.repair.fine"), true);
                    return false;
                }
                int spares = BackpackLayout.Compartment.SPARES.slot();
                ItemStack part = items.get(spares);
                if (!spare(pi, part)) {
                    p.displayClientMessage(Component.translatable("backpack.mechanica.repair.no_part"), true);
                    return false;
                }
                ItemStack left = part.copy();
                left.shrink(1);
                items.set(spares, left);
                double[] w = PropulsionWear.fieldRepair(md.wearA(), md.wearB());
                next = md.withWear(w[0], w[1]);
                p.displayClientMessage(Component.translatable("backpack.mechanica.repair.done", part.getHoverName()), true);
            } else {
                next = switch (action) {
                    case THRUST_TOGGLE -> md.toggle();
                    case THRUST_INTENSITY -> md.nextIntensity();
                    case THRUST_PRIMARY -> md.swapPrimary();
                    default -> md.nextMode();
                };
            }
            ItemStack copy = m.copy();
            copy.set(ModDataComponents.BACKPACK_MODULE.get(), next);
            items.set(i, copy);
            BackpackPropulsion.replace(p, next);
            BackpackPower.Access.commit(p, chest, items);
            return true;
        }
        return false;
    }

    /** Serve para o reparo em campo: uma das pecas da manutencao deste modulo, ou algo da tag de pecas de reposicao. */
    static boolean spare(BackpackPropulsionItem module, ItemStack part) {
        if (part.isEmpty()) {
            return false;
        }
        for (var e : PropulsionWear.service(module.kind())) {
            if (part.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getKey())))) {
                return true;
            }
        }
        return part.is(BackpackRules.tag("spares"));
    }
}
