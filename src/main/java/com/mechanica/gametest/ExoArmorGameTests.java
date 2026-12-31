package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Exoarmadura no jogo de verdade: protecao pelo estado, bracadeiras no peitoral, golpe, queda e o estado salvo no item. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExoArmorGameTests {
    private ExoArmorGameTests() {}

    private static double armor(ItemStack stack) {
        double[] sum = {0};
        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY)
                .forEach(EquipmentSlot.CHEST, (attr, mod) -> {
                    if (attr.is(Attributes.ARMOR)) {
                        sum[0] += mod.amount();
                    }
                });
        return sum[0];
    }

    /** O peitoral protege conforme a integridade, ganha a armadura das bracadeiras montadas e devolve elas com o estado. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void chestplateCarriesTheArms(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        ExoStacks.refresh(chest);
        helper.assertTrue(Math.abs(armor(chest) - 7.0) < 1e-6, "peitoral novo: 7, deu " + armor(chest));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        ItemStack arms = new ItemStack(ExoItems.ARMS.get());
        ExoStacks.set(arms, new ExoCondition(0.5, 0.8));
        player.setItemInHand(InteractionHand.MAIN_HAND, arms);
        arms.use(player.level(), player, InteractionHand.MAIN_HAND);
        ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(ExoStacks.arms(worn) != null && Math.abs(ExoStacks.arms(worn).mechanism() - 0.8) < 1e-9, "bracadeiras nao montaram com o estado delas");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "as bracadeiras deviam sair da mao");
        double expected = 7.0 + 1.0 * (0.25 + 0.75 * 0.5);
        helper.assertTrue(Math.abs(armor(worn) - expected) < 1e-6, "peitoral com bracadeiras meio amassadas: " + expected + ", deu " + armor(worn));
        ExoStacks.set(worn, new ExoCondition(0.0, 1.0));
        helper.assertTrue(Math.abs(armor(worn) - (7.0 * 0.25 + 1.0 * 0.625)) < 1e-6, "destruido ainda protege 25%: deu " + armor(worn));
        helper.succeed();
    }

    /** Um golpe amassa as chapas vestidas; uma queda gasta os amortecedores e chega mais fraca. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void hitsAndFallsWearThePieces(GameTestHelper helper) {
        // um zumbi parado veste a armadura: o jogador de teste do jogo nao recebe dano
        net.minecraft.world.entity.monster.Zombie player = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 2, 2);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ExoItems.HELMET.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        player.hurt(player.damageSources().cactus(), 6.0F); // generico e queda passam por cima da armadura no jogo; cacto nao
        ExoCondition helmet = ExoStacks.condition(player.getItemBySlot(EquipmentSlot.HEAD));
        helper.assertTrue(helmet.integrity() < 1.0 && helmet.mechanism() == 1.0, "o golpe devia amassar so as chapas: " + helmet);
        float before = player.getHealth();
        player.causeFallDamage(6.0F, 1.0F, player.damageSources().fall());
        ExoCondition legs = ExoStacks.condition(player.getItemBySlot(EquipmentSlot.LEGS));
        helper.assertTrue(legs.mechanism() < 1.0, "a queda devia gastar o amortecedor das calcas");
        float lost = before - player.getHealth();
        helper.assertTrue(lost < 3.0F, "6 blocos sem armadura tiram 3 de vida; com amortecedor tirou " + lost);
        player.discard();
        helper.assertTrue(ExoStacks.worn(player).size() == 3 && ExoStacks.worn(player).containsKey(ExoPiece.BOOTS), "pecas vestidas erradas");
        helper.succeed();
    }
}
