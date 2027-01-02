package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.electrical.minecraft.BatteryItem;
import com.mechanica.industrial.minecraft.DriveshaftItem;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.progression.manual.ManualItem;
import com.mechanica.structures.minecraft.BrakeItem;
import com.mechanica.structures.minecraft.RotorBladeItem;
import com.mechanica.structures.vehicle.RotorSpec;
import com.mechanica.structures.minecraft.DamperItem;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.minecraft.SpringItem;
import com.mechanica.structures.minecraft.StrongGlueItem;
import com.mechanica.structures.minecraft.TireItem;
import com.mechanica.structures.minecraft.TrackItem;
import com.mechanica.structures.vehicle.Damper;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.world.delivery.FreightCrateItem;
import com.mechanica.world.delivery.HeavyLoad;
import com.mechanica.world.delivery.WaybillItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de itens. */
public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(MechanicaConstants.MOD_ID);

    public static final DeferredItem<BlockItem> SHAFT = REGISTER.registerSimpleBlockItem(ModBlocks.SHAFT);
    public static final DeferredItem<BlockItem> COGWHEEL = REGISTER.registerSimpleBlockItem(ModBlocks.COGWHEEL);
    public static final DeferredItem<BlockItem> LARGE_COGWHEEL = REGISTER.registerSimpleBlockItem(ModBlocks.LARGE_COGWHEEL);
    public static final DeferredItem<BlockItem> PULLEY = REGISTER.registerSimpleBlockItem(ModBlocks.PULLEY);
    public static final DeferredItem<Item> DRIVE_BELT = REGISTER.registerSimpleItem("drive_belt");
    public static final DeferredItem<Item> WINDMILL_SAIL = REGISTER.registerSimpleItem("windmill_sail");
    public static final DeferredItem<Item> WINDMILL_TAIL = REGISTER.registerSimpleItem("windmill_tail");
    public static final DeferredItem<Item> SOLAR_CELL = REGISTER.registerSimpleItem("solar_cell");
    public static final DeferredItem<com.mechanica.electrical.minecraft.AerialCableItem> AERIAL_CABLE = REGISTER.registerItem("aerial_cable",
            com.mechanica.electrical.minecraft.AerialCableItem::new);
    public static final DeferredItem<com.mechanica.structures.minecraft.TetherItem> ROPE = REGISTER.registerItem("rope",
            p -> new com.mechanica.structures.minecraft.TetherItem(com.mechanica.structures.tether.TetherKind.ROPE, p.stacksTo(16)));
    public static final DeferredItem<com.mechanica.structures.minecraft.TetherItem> STEEL_CABLE = REGISTER.registerItem("steel_cable",
            p -> new com.mechanica.structures.minecraft.TetherItem(com.mechanica.structures.tether.TetherKind.CABLE, p.stacksTo(16)));
    public static final DeferredItem<com.mechanica.structures.minecraft.TetherItem> TOW_BAR = REGISTER.registerItem("tow_bar",
            p -> new com.mechanica.structures.minecraft.TetherItem(com.mechanica.structures.tether.TetherKind.TOW_BAR, p.stacksTo(16)));
    public static final DeferredItem<com.mechanica.structures.minecraft.TetherItem> HEAVY_SPRING = REGISTER.registerItem("heavy_spring",
            p -> new com.mechanica.structures.minecraft.TetherItem(com.mechanica.structures.tether.TetherKind.SPRING, p.stacksTo(16)));
    public static final DeferredItem<BlockItem> DRIVE_JOINT = REGISTER.registerSimpleBlockItem(ModBlocks.DRIVE_JOINT);
    /** Uma barra por alcance. */
    public static final Map<BeltKind, DeferredItem<DriveshaftItem>> DRIVESHAFTS = new EnumMap<>(Map.of(
            BeltKind.BAR, REGISTER.registerItem("driveshaft", p -> new DriveshaftItem(BeltKind.BAR, p)),
            BeltKind.REINFORCED_BAR, REGISTER.registerItem("reinforced_driveshaft", p -> new DriveshaftItem(BeltKind.REINFORCED_BAR, p)),
            BeltKind.HEAVY_BAR, REGISTER.registerItem("heavy_driveshaft", p -> new DriveshaftItem(BeltKind.HEAVY_BAR, p))));
    public static final DeferredItem<BlockItem> CARDAN = REGISTER.registerSimpleBlockItem(ModBlocks.CARDAN);
    public static final DeferredItem<BlockItem> REVERSER = REGISTER.registerSimpleBlockItem(ModBlocks.REVERSER);
    public static final DeferredItem<BlockItem> FUEL_ENGINE = REGISTER.registerSimpleBlockItem(ModBlocks.FUEL_ENGINE);

    static {
        com.mechanica.decoration.DecoBlocks.registerItems(REGISTER);
        com.mechanica.exoarmor.equipment.ExoItems.init();
        com.mechanica.backpack.minecraft.BackpackItems.init();
        REGISTER.registerSimpleBlockItem(ModBlocks.HAND_CRANK);
        REGISTER.registerSimpleBlockItem(ModBlocks.WATER_WHEEL);
        REGISTER.registerSimpleBlockItem(ModBlocks.LARGE_WATER_WHEEL);
    }

    public static final DeferredItem<Item> IRON_PLATE = REGISTER.registerSimpleItem("iron_plate");
    public static final DeferredItem<Item> COPPER_PLATE = REGISTER.registerSimpleItem("copper_plate");
    public static final DeferredItem<Item> IRON_DUST = REGISTER.registerSimpleItem("iron_dust");
    public static final DeferredItem<Item> COPPER_DUST = REGISTER.registerSimpleItem("copper_dust");
    public static final DeferredItem<Item> COAL_DUST = REGISTER.registerSimpleItem("coal_dust");
    public static final DeferredItem<Item> HYDRAULIC_OIL = REGISTER.registerSimpleItem("hydraulic_oil");
    public static final DeferredItem<Item> SAWDUST = REGISTER.registerSimpleItem("sawdust");
    public static final DeferredItem<Item> FUEL_BRIQUETTE = REGISTER.registerSimpleItem("fuel_briquette");
    public static final DeferredItem<Item> STEEL_INGOT = REGISTER.registerSimpleItem("steel_ingot");
    public static final DeferredItem<Item> STEEL_PLATE = REGISTER.registerSimpleItem("steel_plate");
    public static final DeferredItem<Item> HARDENED_STEEL_INGOT = REGISTER.registerSimpleItem("hardened_steel_ingot");
    public static final DeferredItem<Item> RED_ALLOY_INGOT = REGISTER.registerSimpleItem("red_alloy_ingot");
    public static final DeferredItem<Item> IRON_GEAR = REGISTER.registerSimpleItem("iron_gear");
    public static final DeferredItem<Item> STEEL_GEAR = REGISTER.registerSimpleItem("steel_gear");
    public static final DeferredItem<Item> INGOT_MOLD = REGISTER.registerSimpleItem("ingot_mold");
    public static final DeferredItem<Item> PLATE_MOLD = REGISTER.registerSimpleItem("plate_mold");
    public static final DeferredItem<Item> GEAR_MOLD = REGISTER.registerSimpleItem("gear_mold");
    public static final DeferredItem<Item> ENGINE_MOLD = REGISTER.registerSimpleItem("engine_mold");
    public static final DeferredItem<Item> V_ENGINE_MOLD = REGISTER.registerSimpleItem("v_engine_mold");
    public static final DeferredItem<Item> INDUSTRIAL_ENGINE_MOLD = REGISTER.registerSimpleItem("industrial_engine_mold");
    public static final DeferredItem<Item> STEEL_ROD = REGISTER.registerSimpleItem("steel_rod");
    public static final DeferredItem<Item> BEARING_RING = REGISTER.registerSimpleItem("bearing_ring");
    public static final DeferredItem<Item> VALVE_BODY = REGISTER.registerSimpleItem("valve_body");
    public static final DeferredItem<Item> NOZZLE = REGISTER.registerSimpleItem("nozzle");
    public static final DeferredItem<Item> PRECISION_GEAR = REGISTER.registerSimpleItem("precision_gear");
    public static final DeferredItem<Item> TURBINE_BLADE = REGISTER.registerSimpleItem("turbine_blade");
    public static final DeferredItem<Item> COPPER_WIRE = REGISTER.registerSimpleItem("copper_wire");
    public static final DeferredItem<Item> BEARING = REGISTER.registerSimpleItem("bearing");
    public static final DeferredItem<Item> VALVE = REGISTER.registerSimpleItem("valve");
    public static final DeferredItem<Item> COPPER_COIL = REGISTER.registerSimpleItem("copper_coil");
    /** Borracha: algas e po de carvao. */
    public static final DeferredItem<Item> RUBBER = REGISTER.registerSimpleItem("rubber");
    /** Um por modelo, menos as rodas simples. */
    public static final Map<Tire, DeferredItem<TireItem>> TIRES = new EnumMap<>(Tire.class);
    /** Pecas com que se fazem as esteiras. */
    public static final DeferredItem<Item> TRACK_LINK = REGISTER.registerSimpleItem("track_link");
    public static final DeferredItem<Item> TRACK_PIN = REGISTER.registerSimpleItem("track_pin");
    public static final Map<Tire, DeferredItem<TrackItem>> TRACKS = new EnumMap<>(Tire.class);
    public static final Map<Spring, DeferredItem<SpringItem>> SPRINGS = new EnumMap<>(Spring.class);
    public static final Map<Damper, DeferredItem<DamperItem>> DAMPERS = new EnumMap<>(Damper.class);
    public static final Map<Brake, DeferredItem<BrakeItem>> BRAKES = new EnumMap<>(Brake.class);
    /** Galoes de combustivel liquido do motor montado. */
    public static final DeferredItem<com.mechanica.industrial.minecraft.FuelCanisterItem> GASOLINE = REGISTER.registerItem("gasoline_canister",
            p -> new com.mechanica.industrial.minecraft.FuelCanisterItem(com.mechanica.thermal.combustion.FuelKind.GASOLINE, p));
    public static final DeferredItem<com.mechanica.industrial.minecraft.FuelCanisterItem> DIESEL = REGISTER.registerItem("diesel_canister",
            p -> new com.mechanica.industrial.minecraft.FuelCanisterItem(com.mechanica.thermal.combustion.FuelKind.DIESEL, p));
    public static final DeferredItem<com.mechanica.industrial.minecraft.FuelCanisterItem> BIOFUEL = REGISTER.registerItem("biofuel_canister",
            p -> new com.mechanica.industrial.minecraft.FuelCanisterItem(com.mechanica.thermal.combustion.FuelKind.BIOFUEL, p));
    /** Pas de rotor, uma por tipo. */
    public static final Map<RotorSpec.Blade, DeferredItem<RotorBladeItem>> ROTOR_BLADES = new EnumMap<>(RotorSpec.Blade.class);

    static {
        for (Tire tire : Tire.TIRES) {
            if (!tire.isPlain()) {
                TIRES.put(tire, REGISTER.registerItem(tire.id(), p -> new TireItem(tire, p)));
            }
        }
        for (Tire belt : Tire.TRACKS) {
            TRACKS.put(belt, REGISTER.registerItem(belt.id(), p -> new TrackItem(belt, p)));
        }
        for (Spring spring : Spring.values()) {
            SPRINGS.put(spring, REGISTER.registerItem(spring.id(), p -> new SpringItem(spring, p)));
        }
        for (Brake brake : Brake.values()) {
            BRAKES.put(brake, REGISTER.registerItem(brake.id(), p -> new BrakeItem(brake, p)));
        }
        for (Damper damper : Damper.values()) {
            DAMPERS.put(damper, REGISTER.registerItem(damper.id(), p -> new DamperItem(damper, p)));
        }
        for (RotorSpec.Blade blade : RotorSpec.Blade.values()) {
            ROTOR_BLADES.put(blade, REGISTER.registerItem(RotorBladeItem.id(blade), p -> new RotorBladeItem(blade, p)));
        }
    }

    public static final DeferredItem<Item> RADIATOR = REGISTER.registerSimpleItem("radiator");
    /** Pecas de motor: ver {@code EnginePlan}. */
    public static final DeferredItem<Item> CRANKSHAFT = REGISTER.registerSimpleItem("crankshaft");
    public static final DeferredItem<Item> ENGINE_PISTON = REGISTER.registerSimpleItem("engine_piston");
    public static final DeferredItem<Item> FUEL_FEEDER = REGISTER.registerSimpleItem("fuel_feeder");
    public static final DeferredItem<Item> IGNITER = REGISTER.registerSimpleItem("igniter");
    public static final DeferredItem<Item> HEAVY_CRANKSHAFT = REGISTER.registerSimpleItem("heavy_crankshaft");
    public static final DeferredItem<Item> REINFORCED_PISTON = REGISTER.registerSimpleItem("reinforced_piston");
    public static final DeferredItem<Item> WATER_PUMP = REGISTER.registerSimpleItem("engine_water_pump");
    public static final DeferredItem<Item> TURBOCHARGER = REGISTER.registerSimpleItem("turbocharger");
    public static final DeferredItem<Item> JET_FAN = REGISTER.registerSimpleItem("jet_fan");
    public static final DeferredItem<Item> JET_COMPRESSOR = REGISTER.registerSimpleItem("jet_compressor");
    public static final DeferredItem<Item> JET_COMBUSTOR = REGISTER.registerSimpleItem("jet_combustor");
    public static final DeferredItem<Item> JET_TURBINE = REGISTER.registerSimpleItem("jet_turbine");
    /** Vai em tudo que usa plasma. */
    public static final DeferredItem<Item> PLASMA_CORE = REGISTER.registerSimpleItem("plasma_core");
    /** Pecas de motor eletrico: ver {@code AssembledMotorBlock}. */
    public static final DeferredItem<Item> MAGNET = REGISTER.registerSimpleItem("magnet");
    public static final DeferredItem<Item> STATOR = REGISTER.registerSimpleItem("stator");
    public static final DeferredItem<Item> COPPER_ROTOR = REGISTER.registerSimpleItem("copper_rotor");
    public static final DeferredItem<Item> MAGNET_ROTOR = REGISTER.registerSimpleItem("magnet_rotor");
    public static final DeferredItem<Item> MOTOR_CONTROLLER = REGISTER.registerSimpleItem("motor_controller");
    public static final DeferredItem<Item> HYDROGEN_CYLINDER = REGISTER.registerSimpleItem("hydrogen_cylinder");
    /** Combustivel do nucleo experimental de fluxo. */
    public static final DeferredItem<Item> FLUX_CELL = REGISTER.registerSimpleItem("flux_cell");
    /** Combustivel do nucleo de eter, ficticio: dura muito. */
    public static final DeferredItem<Item> AETHER_ROD = REGISTER.registerSimpleItem("aether_rod");
    public static final DeferredItem<StrongGlueItem> STRONG_GLUE = REGISTER.registerItem("strong_glue", StrongGlueItem::new, new Item.Properties().durability(128));
    public static final DeferredItem<ManualItem> ENGINEER_MANUAL = REGISTER.registerItem("engineer_manual", ManualItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<WaybillItem> WAYBILL = REGISTER.registerItem("waybill", WaybillItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> MACHINE_FRAME = REGISTER.registerSimpleItem("machine_frame");

    // ferramentas de corte: a durabilidade e quanto material cortam (ver MachiningMath.toolDamage)
    public static final DeferredItem<Item> STEEL_TOOL_BIT = REGISTER.registerSimpleItem("steel_tool_bit", new Item.Properties().durability(400));
    public static final DeferredItem<Item> HARDENED_TOOL_BIT = REGISTER.registerSimpleItem("hardened_tool_bit", new Item.Properties().durability(1500));
    public static final DeferredItem<Item> DIAMOND_TOOL_BIT = REGISTER.registerSimpleItem("diamond_tool_bit", new Item.Properties().durability(5000));

    static {
        REGISTER.registerSimpleBlockItem(ModBlocks.FOUNDRY);
        REGISTER.registerSimpleBlockItem(ModBlocks.CASTING_TABLE);
        REGISTER.registerSimpleBlockItem(ModBlocks.HEAT_TREATER);
        REGISTER.registerSimpleBlockItem(ModBlocks.FLUID_PIPE);
        REGISTER.registerSimpleBlockItem(ModBlocks.FLUID_VALVE);
        REGISTER.registerSimpleBlockItem(ModBlocks.FLUID_PUMP);
        REGISTER.registerSimpleBlockItem(ModBlocks.EXO_CHARGER);
        REGISTER.registerSimpleBlockItem(ModBlocks.EXO_STATION);
        REGISTER.registerSimpleBlockItem(ModBlocks.BACKPACK_STATION);
        REGISTER.registerSimpleBlockItem(ModBlocks.BACKPACK_CHARGER);
        REGISTER.registerSimpleBlockItem(ModBlocks.STEAM_PIPE);
        REGISTER.registerSimpleBlockItem(ModBlocks.BOILER);
        REGISTER.registerSimpleBlockItem(ModBlocks.STEAM_TURBINE);
        REGISTER.registerSimpleBlockItem(ModBlocks.CONDENSER);
        REGISTER.registerSimpleBlockItem(ModBlocks.ELECTRIC_CABLE);
        REGISTER.registerSimpleBlockItem(ModBlocks.GENERATOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.ELECTRIC_MOTOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.MOTOR_HOUSING);
        REGISTER.registerSimpleBlockItem(ModBlocks.INDUSTRIAL_MOTOR_HOUSING);
        ModBlocks.BATTERIES.forEach((tier, block) -> REGISTER.register(BatteryBlock.id(tier), () -> new BatteryItem(block.get(), new Item.Properties())));
        REGISTER.registerSimpleBlockItem(ModBlocks.TRANSFORMER);
        REGISTER.registerSimpleBlockItem(ModBlocks.CIRCUIT_BREAKER);
        REGISTER.registerSimpleBlockItem(ModBlocks.FUSE_BOX);
        REGISTER.registerSimpleBlockItem(ModBlocks.ELECTRIC_LAMP);
        for (var b : java.util.List.of(ModBlocks.THIN_CABLE, ModBlocks.ARMORED_CABLE, ModBlocks.HIGH_VOLTAGE_CABLE, ModBlocks.SIGNAL_CABLE, ModBlocks.ENERGY_METER,
                ModBlocks.WOODEN_POLE, ModBlocks.STEEL_POLE, ModBlocks.SOLAR_PANEL, ModBlocks.SOLAR_TRACKER, ModBlocks.WIND_TURBINE, ModBlocks.WIND_TOWER,
                ModBlocks.BATTERY_BANK, ModBlocks.ANEMOMETER, ModBlocks.WINDMILL)) {
            REGISTER.registerSimpleBlockItem(b);
        }
        REGISTER.registerSimpleBlockItem(ModBlocks.ELECTRIC_HEATER);
        REGISTER.registerSimpleBlockItem(ModBlocks.HEAT_CONDUCTOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.PHYSICS_CORE);
        REGISTER.registerSimpleBlockItem(ModBlocks.SWIVEL_BEARING);
        REGISTER.registerSimpleBlockItem(ModBlocks.SCREW_PISTON);
        REGISTER.registerSimpleBlockItem(ModBlocks.COCKPIT);
        REGISTER.registerSimpleBlockItem(ModBlocks.VEHICLE_SEAT);
        REGISTER.registerSimpleBlockItem(ModBlocks.VEHICLE_FRAME);
        REGISTER.registerSimpleBlockItem(ModBlocks.MEDIUM_CHASSIS);
        REGISTER.registerSimpleBlockItem(ModBlocks.HEAVY_CHASSIS);
        REGISTER.registerSimpleBlockItem(ModBlocks.REINFORCED_CHASSIS);
        REGISTER.registerSimpleBlockItem(ModBlocks.INDUSTRIAL_CHASSIS);
        REGISTER.registerSimpleBlockItem(ModBlocks.MODULAR_CHASSIS);
        REGISTER.registerSimpleBlockItem(ModBlocks.ENGINE_BLOCK);
        REGISTER.registerSimpleBlockItem(ModBlocks.V_ENGINE_BLOCK);
        REGISTER.registerSimpleBlockItem(ModBlocks.INDUSTRIAL_ENGINE_BLOCK);
        REGISTER.registerSimpleBlockItem(ModBlocks.JET_ENGINE_BLOCK);
        REGISTER.registerSimpleBlockItem(ModBlocks.TURBOFAN_ENGINE_BLOCK);
        REGISTER.registerSimpleBlockItem(ModBlocks.FUEL_TANK);
        REGISTER.registerSimpleBlockItem(ModBlocks.PLASMA_THRUSTER);
        REGISTER.registerSimpleBlockItem(ModBlocks.LARGE_PLASMA_THRUSTER);
        REGISTER.registerSimpleBlockItem(ModBlocks.GYROSCOPE);
        REGISTER.registerSimpleBlockItem(ModBlocks.NAVIGATION_COMPUTER);
        REGISTER.registerSimpleBlockItem(ModBlocks.PLASMA_REACTOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.ENGINE_RADIATOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.INDUSTRIAL_RADIATOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.COMPACT_ENGINE);
        REGISTER.registerSimpleBlockItem(ModBlocks.VEHICLE_ENGINE);
        REGISTER.registerSimpleBlockItem(ModBlocks.HEAVY_ENGINE);
        REGISTER.registerSimpleBlockItem(ModBlocks.MARINE_ENGINE);
        REGISTER.registerSimpleBlockItem(ModBlocks.CAR_BODY);
        REGISTER.registerSimpleBlockItem(ModBlocks.CAR_SLOPE);
        REGISTER.registerSimpleBlockItem(ModBlocks.WINDSHIELD);
        REGISTER.registerSimpleBlockItem(ModBlocks.BOAT_HULL);
        REGISTER.registerSimpleBlockItem(ModBlocks.BOAT_BOW);
        REGISTER.registerSimpleBlockItem(ModBlocks.STERN_TUBE);
        REGISTER.registerSimpleBlockItem(ModBlocks.BOAT_SCREW);
        REGISTER.registerSimpleBlockItem(ModBlocks.SHIP_SCREW);
        REGISTER.registerSimpleBlockItem(ModBlocks.BOAT_RUDDER);
        REGISTER.registerSimpleBlockItem(ModBlocks.HULL_WINDOW);
        REGISTER.registerSimpleBlockItem(ModBlocks.HATCH);
        REGISTER.registerSimpleBlockItem(ModBlocks.BALLAST_TANK);
        REGISTER.registerSimpleBlockItem(ModBlocks.SEALED_ROD);
        REGISTER.registerSimpleBlockItem(ModBlocks.HEADLIGHT);
        REGISTER.registerSimpleBlockItem(ModBlocks.CAR_HORN);
        REGISTER.registerSimpleBlockItem(ModBlocks.CAR_TRUNK);
        REGISTER.registerSimpleBlockItem(ModBlocks.PROPELLER);
        REGISTER.registerSimpleBlockItem(ModBlocks.ROTOR_HUB);
        REGISTER.registerSimpleBlockItem(ModBlocks.WING);
        REGISTER.registerSimpleBlockItem(ModBlocks.CONTROL_SURFACE);
        REGISTER.registerSimpleBlockItem(ModBlocks.VEHICLE_WHEEL);
        REGISTER.registerSimpleBlockItem(ModBlocks.LANDING_GEAR);
        ModBlocks.SUSPENSIONS.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.TRACK_WHEELS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.TRACK_FRAME);
        ModBlocks.JOINTS.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.HYDRAULICS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.VEHICLE_WORKSHOP);
        ModBlocks.TRIMS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.TAIL_LIGHT);
        REGISTER.registerSimpleBlockItem(ModBlocks.EXHAUST_STACK);
        REGISTER.registerSimpleBlockItem(ModBlocks.ANCHOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.WINCH);
        REGISTER.registerSimpleBlockItem(ModBlocks.HYDRAULIC_HOSE);
        REGISTER.registerSimpleBlockItem(ModBlocks.DIGGING_BUCKET);
        REGISTER.registerSimpleBlockItem(ModBlocks.AIR_COMPRESSOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.STEERING_ROD);
        REGISTER.registerSimpleBlockItem(ModBlocks.TIE_ROD_END);
        REGISTER.registerSimpleBlockItem(ModBlocks.STEERING_BOX);
        REGISTER.registerSimpleBlockItem(ModBlocks.STEERING_SHAFT);
        REGISTER.registerSimpleBlockItem(ModBlocks.ENVELOPE);
        REGISTER.registerSimpleBlockItem(ModBlocks.SENSOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.CLUTCH);
        REGISTER.registerSimpleBlockItem(ModBlocks.SPEED_CONTROLLER);
        REGISTER.registerSimpleBlockItem(ModBlocks.HEAVY_GEARBOX);
        ModBlocks.GEARBOXES.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.GEAR_CASES.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.DIFFERENTIALS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.MACHINE_CONTROLLER);
        REGISTER.registerSimpleBlockItem(ModBlocks.LOGIC_MODULE);
        REGISTER.registerSimpleBlockItem(ModBlocks.CONTROLLER);
        REGISTER.registerSimpleBlockItem(ModBlocks.MONITOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.LOADER);
        REGISTER.registerSimpleBlockItem(ModBlocks.DISPATCHER);
        REGISTER.registerSimpleBlockItem(ModBlocks.SUPPLY_POST);
        REGISTER.registerSimpleBlockItem(ModBlocks.CONTRACT_BOARD);
        REGISTER.register("freight_crate", () -> new FreightCrateItem(ModBlocks.FREIGHT_CRATE.get(), new Item.Properties()));
        REGISTER.register("coal_lode", () -> new HeavyLoad.HeavyItem(ModBlocks.COAL_LODE.get(), new Item.Properties()));
        REGISTER.register("copper_lode", () -> new HeavyLoad.HeavyItem(ModBlocks.COPPER_LODE.get(), new Item.Properties()));
        REGISTER.register("iron_lode", () -> new HeavyLoad.HeavyItem(ModBlocks.IRON_LODE.get(), new Item.Properties()));
        REGISTER.registerSimpleBlockItem(ModBlocks.WAREHOUSE);
        REGISTER.registerSimpleBlockItem(ModBlocks.PRODUCTION_DESK);
        ModBlocks.STORAGES.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.TRANSPORTS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.ENGINE_CORE);
        REGISTER.registerSimpleBlockItem(ModBlocks.COMBUSTION_ENGINE);
        ModBlocks.ENGINE_PARTS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.BUILT_MOTOR);
        REGISTER.registerSimpleBlockItem(ModBlocks.MOTOR_OUTPUT);
        ModBlocks.MOTOR_PARTS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.BUILT_TURBINE);
        ModBlocks.TURBINE_PARTS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.ENERGY_CORE);
        REGISTER.registerSimpleBlockItem(ModBlocks.INDUSTRIAL_PANEL);
        ModBlocks.CORE_PARTS.values().forEach(REGISTER::registerSimpleBlockItem);
        REGISTER.registerSimpleBlockItem(ModBlocks.PROCESSOR_CORE);
        ModBlocks.MODULES.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.PROCESSING.values().forEach(REGISTER::registerSimpleBlockItem);
        ModBlocks.MACHINE_TOOLS.values().forEach(REGISTER::registerSimpleBlockItem);
    }
}
