package com.mechanica.materials;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.progression.Crafting;
import com.mechanica.testing.Json;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.Damper;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.Tire;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Todo material tem um papel, uma funcao de verdade e um texto que a explica. */
class MaterialRoleTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    private static Map<String, Object> read(String path) throws IOException {
        return Json.object(Json.parse(Files.readString(RESOURCES.resolve(path))));
    }

    private static Map<String, MaterialRole> roles() throws IOException {
        Map<String, MaterialRole> out = new TreeMap<>();
        for (MaterialRole role : MaterialRole.values()) {
            for (Object item : Json.list(read("data/mechanica/tags/item/" + role.tagPath() + ".json").get("values"))) {
                assertNull(out.put(item.toString(), role), item + " com dois papeis");
            }
        }
        return out;
    }

    /** Para que cada item serve: o que se faz com ele, mais "combustivel", "corte" e "ligar polias". */
    private static Map<String, Set<String>> uses() throws IOException {
        Map<String, Set<String>> out = new TreeMap<>();
        for (Crafting.Way w : new Crafting().ways()) {
            w.inputs().forEach(i -> out.computeIfAbsent(i, k -> new TreeSet<>()).add(w.output()));
        }
        Json.object(read("data/neoforge/data_maps/item/furnace_fuels.json").get("values"))
                .keySet().forEach(i -> out.computeIfAbsent(i, k -> new TreeSet<>()).add("combustivel"));
        out.computeIfAbsent("mechanica:drive_belt", k -> new TreeSet<>()).add("ligar polias"); // usada direto no mundo
        out.computeIfAbsent("mechanica:heavy_driveshaft", k -> new TreeSet<>()).add("ligar cardas"); // usada direto no mundo
        out.computeIfAbsent("mechanica:strong_glue", k -> new TreeSet<>()).add("colar blocos"); // usado direto no mundo
        out.computeIfAbsent("mechanica:steel_cable", k -> new TreeSet<>()).add("amarrar com cabo"); // usados direto entre olhais
        out.computeIfAbsent("mechanica:tow_bar", k -> new TreeSet<>()).add("rebocar com barra");
        out.computeIfAbsent("mechanica:heavy_spring", k -> new TreeSet<>()).add("amortecer com mola");
        out.computeIfAbsent("mechanica:rope", k -> new TreeSet<>()).add("amarrar com corda");
        out.computeIfAbsent("mechanica:windmill_sail", k -> new TreeSet<>()).add("vela no moinho"); // encaixadas na cabeca do moinho
        out.computeIfAbsent("mechanica:windmill_tail", k -> new TreeSet<>()).add("cauda no moinho");
        out.computeIfAbsent("mechanica:aerial_cable", k -> new TreeSet<>()).add("ligar postes");
        out.computeIfAbsent("mechanica:engineer_manual", k -> new TreeSet<>()).add("ensinar"); // aberto na mao
        out.computeIfAbsent("mechanica:waybill", k -> new TreeSet<>()).add("encaixotar"); // usada na mao
        for (String part : List.of("crankshaft", "engine_piston", "fuel_feeder", "igniter", "heavy_crankshaft", "reinforced_piston", "engine_water_pump", "turbocharger", "stator", "copper_rotor", "magnet_rotor", "motor_controller",
                "jet_fan", "jet_compressor", "jet_combustor", "jet_turbine")) {
            out.computeIfAbsent("mechanica:" + part, k -> new TreeSet<>()).add("encaixar no motor: " + part); // direto no bloco de motor
        }
        for (Tire t : Tire.TIRES) {
            if (!t.isPlain()) {
                out.computeIfAbsent("mechanica:" + t.id(), k -> new TreeSet<>()).add("encaixar na roda: " + t.id()); // direto na roda
            }
        }
        for (Tire t : Tire.TRACKS) {
            out.computeIfAbsent("mechanica:" + t.id(), k -> new TreeSet<>()).add("encaixar nas rodas de esteira: " + t.id()); // direto na fila
        }
        for (Spring p : Spring.values()) {
            out.computeIfAbsent("mechanica:" + p.id(), k -> new TreeSet<>()).add("encaixar na suspensao: " + p.id()); // direto na roda
        }
        for (Brake b : Brake.values()) {
            out.computeIfAbsent("mechanica:" + b.id(), k -> new TreeSet<>()).add("encaixar na roda: " + b.id()); // direto na roda
        }
        for (Damper p : Damper.values()) {
            out.computeIfAbsent("mechanica:" + p.id(), k -> new TreeSet<>()).add("encaixar na suspensao: " + p.id());
        }
        out.computeIfAbsent("mechanica:hydraulic_oil", k -> new TreeSet<>()).add("encher um reservatorio hidraulico");
        for (com.mechanica.structures.vehicle.RotorSpec.Blade b : com.mechanica.structures.vehicle.RotorSpec.Blade.values()) {
            out.computeIfAbsent("mechanica:rotor_blade_" + b.name().toLowerCase(java.util.Locale.ROOT), k -> new TreeSet<>()).add("encaixar no cubo de rotor: " + b.name()); // direto no cubo; cada tipo faz um rotor de tamanho diferente
        }
        out.computeIfAbsent("mechanica:hydrogen_cylinder", k -> new TreeSet<>()).add("encher envelopes"); // usado direto no painel
        for (String fuel : List.of("gasoline", "diesel", "biofuel")) {
            out.computeIfAbsent("mechanica:" + fuel + "_canister", k -> new TreeSet<>()).add("abastecer o motor montado: " + fuel); // vai no controlador
        }
        for (String fuel : List.of("flux_cell", "aether_rod")) {
            out.computeIfAbsent("mechanica:" + fuel, k -> new TreeSet<>()).add("abastecer o nucleo energetico: " + fuel); // vai no controlador
        }
        for (com.mechanica.exoarmor.core.ExoPiece piece : com.mechanica.exoarmor.core.ExoPiece.values()) {
            out.computeIfAbsent("mechanica:" + piece.id(), k -> new TreeSet<>()).add("vestir: " + piece.id()); // equipamento, vai no corpo
        }
        out.computeIfAbsent("mechanica:exo_quantum_cell", k -> new TreeSet<>()).add("montar no peitoral MK-IV"); // bateria, vai direto no peitoral
        out.computeIfAbsent("mechanica:mechanical_backpack", k -> new TreeSet<>()).add("montar nas costas do peitoral"); // vai direto no peitoral vestido
        out.computeIfAbsent("mechanica:shulker_storage_module", k -> new TreeSet<>()).add("baia da mochila MK-V"); // vai direto na baia
        for (String part : List.of("backpack_steam_module", "backpack_electric_module", "backpack_fuel_module", "backpack_hybrid_module", "backpack_battery_primitive", "backpack_battery_industrial", "backpack_battery_advanced", "backpack_battery_high_density", "backpack_battery_quantum", "backpack_aux_battery", "backpack_lantern", "backpack_magnetizer")) {
            out.computeIfAbsent("mechanica:" + part, k -> new TreeSet<>()).add("instalar na mochila: " + part); // vai direto nos espacos da mochila
        }
        for (com.mechanica.exoarmor.modules.ExoModule m : com.mechanica.exoarmor.modules.ExoModule.values()) {
            out.computeIfAbsent("mechanica:" + m.id(), k -> new TreeSet<>()).add("instalar na exoarmadura: " + m.id()); // vai direto na peca
        }
        for (com.mechanica.exoarmor.modules.ExoUpgrade u : com.mechanica.exoarmor.modules.ExoUpgrade.values()) {
            out.computeIfAbsent("mechanica:" + u.id(), k -> new TreeSet<>()).add("instalar na exoarmadura: " + u.id());
        }
        return out;
    }

    @Test
    void everyItemHasOneRoleAndItsTexts() throws IOException {
        for (String lang : List.of("pt_br", "en_us")) {
            Map<String, Object> texts = read("assets/mechanica/lang/" + lang + ".json");
            Set<String> items = texts.keySet().stream().filter(k -> k.startsWith("item.mechanica.")).map(k -> k.substring("item.mechanica.".length()))
                    .collect(Collectors.toCollection(TreeSet::new));
            assertEquals(items, roles().keySet().stream().map(k -> k.substring("mechanica:".length())).collect(Collectors.toCollection(TreeSet::new)));
            items.forEach(i -> assertTrue(texts.containsKey("material.mechanica.use." + i), i));
            for (MaterialRole r : MaterialRole.values()) {
                assertTrue(texts.containsKey("material.mechanica.role." + r.id()), r.id());
            }
        }
    }

    @Test
    void everyItemIsUsefulAndNoneIsRedundant() throws IOException {
        Map<String, Set<String>> uses = uses();
        Map<String, MaterialRole> roles = roles();
        List<String> problems = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        roles.forEach((item, role) -> {
            Set<String> mine = uses.getOrDefault(item, Set.of());
            // derreter de volta nao conta: serviria para qualquer peca de metal
            if (mine.stream().allMatch(Crafting::isMelt)) {
                problems.add(item + " nao serve para nada");
            }
            for (String other : seen) {
                if (roles.get(other) == role && uses.getOrDefault(other, Set.of()).equals(mine)) {
                    problems.add(item + " faz o mesmo que " + other);
                }
            }
            seen.add(item);
        });
        assertEquals(List.of(), problems);
    }
}
