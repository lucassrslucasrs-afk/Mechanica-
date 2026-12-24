package com.mechanica.world.delivery;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeliveryTest {
    private static final String WORLD = "minecraft:overworld";

    private static Contract order(long seed, int level) {
        return ContractMaker.village("quadro", seed, level, null, WORLD, 1000, 0);
    }

    private static Ledger veteran(int completed) {
        return new Ledger(List.of(), List.of(), completed);
    }

    /** O motivo de tudo: quanto mais entregas, maior a carga. */
    @Test
    void ordersGrow() {
        double before = 0;
        for (int level : new int[] {0, 2, 4, 7, 10, 15}) {
            double mean = 0;
            for (int seed = 0; seed < 200; seed++) {
                mean += order(seed, level).massKg() / 200;
            }
            assertTrue(mean > 1.3 * before, "nivel " + level + ": " + mean + " kg");
            before = mean;
        }
        for (int seed = 0; seed < 50; seed++) {
            assertEquals(300.0, order(seed, 0).massKg(), "o primeiro pedido cabe num carro pequeno");
            assertTrue(order(seed, 50).massKg() <= 12 * 2600);
        }
    }

    @Test
    void theSameOfferIsAlwaysTheSame() {
        assertEquals(order(7, 3), order(7, 3));
        Set<UUID> ids = new HashSet<>();
        for (int seed = 0; seed < 100; seed++) {
            ids.add(order(seed, 0).id());
        }
        assertEquals(100, ids.size());
    }

    /** Ninguem pede a um iniciante o que ele ainda nao sabe fazer. */
    @Test
    void beginnersGetVanillaGoods() {
        for (int seed = 0; seed < 300; seed++) {
            assertTrue(order(seed, 0).item().startsWith("minecraft:"), order(seed, 0).item());
            assertEquals("minecraft:wheat", ContractMaker.village("aldeao", seed, 5, "farmer", WORLD, 0, 0).item());
        }
    }

    @Test
    void everyGoodExistsAndHasAName() throws IOException {
        String names = Files.readString(Path.of("src/main/resources/assets/mechanica/lang/pt_br.json"));
        for (Goods.Good g : Goods.ALL) {
            assertTrue(!g.item().startsWith("mechanica:") || names.contains("\"item.mechanica." + g.item().substring("mechanica:".length()) + "\""), g.item());
            assertTrue(g.count() >= 1 && g.count() <= 64, g.item());
        }
    }

    @Test
    void levelsAskForMoreEachTime() {
        assertEquals(0, veteran(1).level());
        assertEquals(1, veteran(2).level());
        assertEquals(2, veteran(5).level());
        assertEquals(3, veteran(9).level());
        assertEquals(4, veteran(5).toNextLevel());
        assertEquals(1, veteran(1).toNextLevel());
    }

    @Test
    void anOrderIsDeliveredCrateByCrate() {
        Ledger ledger = veteran(1);
        Contract c = new Contract(new UUID(1, 2), Contract.Kind.VILLAGE, "minecraft:coal", 64, 3, LoadSize.SMALL, WORLD, 0, 0);
        assertTrue(ledger.accept(c));
        assertFalse(ledger.accept(c), "duas vezes");
        assertEquals(Ledger.Result.PARTIAL, ledger.deliver(c.id()));
        assertEquals(Ledger.Result.PARTIAL, ledger.deliver(c.id()));
        assertEquals(1, ledger.find(c.id()).left());
        assertEquals(Ledger.Result.LEVEL_UP, ledger.deliver(c.id()));
        assertEquals(Ledger.Result.UNKNOWN, ledger.deliver(c.id()), "um caixote a mais nao vale nada");
        assertFalse(ledger.accept(c), "o mesmo pedido nao volta");
        assertEquals(1, ledger.level());
    }

    @Test
    void onlyAFewAtOnceAndGivingUpFreesAPlace() {
        Ledger ledger = new Ledger();
        for (int i = 0; i < Ledger.MAX_ACTIVE; i++) {
            assertTrue(ledger.accept(order(i, 0)));
        }
        assertFalse(ledger.accept(order(9, 0)));
        assertTrue(ledger.abandon(order(0, 0).id()));
        assertFalse(ledger.abandon(order(0, 0).id()));
        assertTrue(ledger.accept(order(9, 0)));
        assertEquals(0, ledger.completed());
    }

    /** Arrumar o caixote na porta da vila nao vale. */
    @Test
    void theTripHasToHappen() {
        Contract c = order(1, 0);
        assertFalse(c.farEnough(WORLD, 1000, 299));
        assertTrue(c.farEnough(WORLD, 1000, 301));
        assertTrue(c.farEnough("minecraft:the_nether", 1000, 0));
        assertTrue(c.arrived(WORLD, 1050, 50));
        assertFalse(c.arrived(WORLD, 1050, 60));
        assertFalse(c.arrived("minecraft:the_nether", 1000, 0));
    }

    /** Uma viagem com dois blocos ja vale mais que uma ida a mina, e o britador so devolve minerio do jogo. */
    @Test
    void lodesBecomeTheOreOfTheGame() throws IOException {
        for (LodeKind k : LodeKind.values()) {
            String process = Files.readString(Path.of("src/main/resources/data/mechanica/mechanica/process/crusher/" + k.id() + ".json"));
            assertTrue(process.contains("\"mechanica:" + k.id() + "\"") && process.contains(k == LodeKind.COAL ? "\"minecraft:coal\"" : "\"minecraft:raw_" + k.name().toLowerCase(java.util.Locale.ROOT) + "\""), k.id());
            assertTrue(Files.exists(Path.of("src/main/resources/data/mechanica/structure/" + k.id() + ".nbt")), k.id());
        }
    }

    @Test
    void lodesAreRecognized() {
        for (LodeKind k : LodeKind.values()) {
            Contract c = ContractMaker.lode("quadro", 3, 4, k, WORLD, 0, 0);
            assertEquals(k, LodeKind.of(c.item()));
            assertEquals(1, c.perCrate());
        }
        assertNull(LodeKind.of("minecraft:coal"));
    }
}
