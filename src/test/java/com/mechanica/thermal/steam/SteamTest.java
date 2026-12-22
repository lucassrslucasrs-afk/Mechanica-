package com.mechanica.thermal.steam;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.electrical.generator.DcGenerator;
import com.mechanica.fluid.FluidContents;
import com.mechanica.fluid.FluidNetwork;
import com.mechanica.fluid.FluidPhase;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.fluid.TankSpec;
import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.Constants;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.combustion.CombustionStep;
import com.mechanica.thermal.combustion.Firebox;
import com.mechanica.thermal.combustion.FireboxControl;
import com.mechanica.thermal.combustion.FireboxSpec;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import com.mechanica.thermal.transfer.ConvectionMode;
import com.mechanica.thermal.transfer.SurfaceExchange;
import com.mechanica.thermal.transfer.SurfaceFinish;
import com.mechanica.thermal.transfer.ThermalNetwork;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SteamTest {
    private static final double ATM = Constants.STANDARD_ATMOSPHERE;
    /** 1 m³, alivio a 1,2 MPa, ruptura a 2 MPa. */
    private static final VesselSpec BOILER = new VesselSpec(1, 0.8, 0.2, 1.2e6, 1e-3, 2.0e6);
    private static final VesselSpec CONDENSER = new VesselSpec(2, 0.5, 0, 2.0e5, 1e-3, 5.0e5);

    // ---------- propriedades ----------

    @Test
    void saturationMatchesTheIapwsVerificationTable() {
        // valores de verificacao publicados da IAPWS-IF97, regiao 4
        assertEquals(0.353658941e4, SteamMath.saturationPressure(300), 1e-5);
        assertEquals(0.263889776e7, SteamMath.saturationPressure(500), 1e-2);
        assertEquals(0.123443146e8, SteamMath.saturationPressure(600), 1e-1);
        assertEquals(373.124, SteamMath.saturationTemperature(ATM), 0.01); // ferve a 100 °C ao nivel do mar
        for (double t = 280; t < 640; t += 30) {
            assertEquals(t, SteamMath.saturationTemperature(SteamMath.saturationPressure(t)), 1e-8);
        }
        assertThrows(IllegalArgumentException.class, () -> SteamMath.saturationPressure(200));
    }

    @Test
    void simplifiedPropertiesStayCloseToSteamTables() {
        // calor latente de tabela (kJ/kg)
        double[][] table = {{300, 2438}, {350, 2317}, {373.15, 2257}, {400, 2183}, {450, 2025}, {500, 1827}};
        for (double[] row : table) {
            assertEquals(row[1] * 1e3, SteamMath.latentHeat(row[0]), 0.09 * row[1] * 1e3, "" + row[0]);
        }
        assertEquals(1.30, SteamMath.KAPPA, 0.01);
        // expansao de 1 MPa saturado a 0,1 MPa: ~390 kJ/kg de tabela
        assertEquals(390e3, SteamMath.isentropicDrop(1e6, 453, 1e5), 30e3);
        assertEquals(0.0, SteamMath.isentropicDrop(1e5, 400, 1e6), 0.0);
    }

    // ---------- vaso ----------

    @Test
    void boilingRaisesPressureAlongTheSaturationCurve() {
        SteamVessel v = SteamVessel.filled(BOILER, 600, 300);
        assertEquals(300, v.kelvin(), 1e-6);
        assertEquals(VesselStatus.NO_PRESSURE, v.status()); // frio: vacuo
        double last = v.pressure();
        for (int i = 0; i < 40; i++) {
            v.addHeat(1e7);
            assertTrue(v.pressure() > last);
            assertEquals(SteamMath.saturationPressure(v.kelvin()), v.pressure(), 1e-6 * v.pressure());
            last = v.pressure();
        }
        assertEquals(600, v.liquidKg() + v.vaporKg(), 1e-9);
        assertTrue(v.kelvin() > 440 && v.kelvin() < 460, "" + v.kelvin());
        assertEquals(VesselStatus.NORMAL, v.status());
    }

    @Test
    void smallAmountOfWaterDriesOutAndSuperheats() {
        SteamVessel v = SteamVessel.filled(BOILER, 1, 300);
        v.addHeat(4e6);
        assertEquals(0.0, v.liquidKg(), 0.0);
        assertEquals(1 * SteamMath.GAS_CONSTANT * v.kelvin() / 1, v.pressure(), 1e-6);
        assertTrue(v.kelvin() > SteamMath.saturationTemperature(v.pressure()));
        assertEquals(VesselStatus.LOW_WATER, v.status());
        // esfriar volta a condensar, com a mesma energia
        v.addHeat(-4e6);
        assertEquals(300, v.kelvin(), 1e-6);
        // o resfriamento para no ponto triplo e informa o que foi trocado
        double removed = v.addHeat(-1e9);
        assertTrue(removed < 0 && removed > -1e7);
        assertEquals(SteamMath.MIN_KELVIN, v.kelvin(), 1e-6);
    }

    @Test
    void heatCapacityPredictsTheTemperatureChange() {
        SteamVessel v = SteamVessel.filled(BOILER, 500, 420);
        double c = v.heatCapacity();
        assertTrue(c > 500 * 4186);
        v.addHeat(c * 0.01);
        assertEquals(420.01, v.kelvin(), 1e-5);
    }

    @Test
    void feedingColdWaterDropsPressureAndRespectsTheLimit() {
        SteamVessel v = SteamVessel.filled(BOILER, 500, 450);
        double p = v.pressure();
        double e = v.energyJoules();
        assertEquals(100 * (p - ATM) / 1000, v.pumpWork(100, ATM), 1e-6);
        assertEquals(100, v.feedWater(100, 300), 1e-9);
        assertTrue(v.pressure() < p);
        assertEquals(e + 100 * SteamMath.liquidEnthalpy(300, p), v.energyJoules(), 1e-3);
        v.feedWater(1e6, 300);
        assertTrue(v.liquidFraction() <= 0.81);
        assertTrue(v.feedWater(1e6, 300) < 20); // ja esta no nivel maximo
    }

    @Test
    void feedsFromTheFluidNetwork() {
        FluidProperties water = new FluidProperties(FluidPhase.LIQUID, 1000, 0, 1e-3, 4186, 273.15, 373.15);
        FluidNetwork n = new FluidNetwork(4);
        int tank = n.addTank(water, TankSpec.open(1, 1, 1e6), 0, new FluidContents(200, 310));
        SteamVessel v = SteamVessel.filled(BOILER, 300, 350);
        assertEquals(150, v.feedFrom(n, tank, 150), 1e-9);
        assertEquals(50, n.state(tank).massKg(), 1e-9);
        assertEquals(450, v.massKg(), 1e-9);
        assertEquals(50, v.feedFrom(n, tank, 1000), 1e-9); // so o que havia
    }

    // ---------- protecao ----------

    @Test
    void reliefValveHoldsThePressureAndCloses() {
        SteamVessel v = SteamVessel.filled(BOILER, 600, 455);
        double max = 0;
        for (int i = 0; i < 6000; i++) {
            v.addHeat(500_000 * 0.05); // 500 kW sem consumo
            v.protect(0.05);
            max = Math.max(max, v.pressure());
        }
        assertTrue(max < 1.05 * BOILER.reliefPressurePa(), "" + max);
        assertTrue(v.ventedKg() > 10);
        assertEquals(600, v.massKg() + v.ventedKg(), 1e-6);
        for (int i = 0; i < 2000; i++) {
            v.protect(0.05);
        }
        assertFalse(v.state().reliefOpen());
        assertTrue(v.pressure() < 1.2e6 && v.pressure() > 0.99 * SteamVessel.RELIEF_CLOSE_FRACTION * 1.2e6);
    }

    @Test
    void withoutReliefTheVesselRupturesOnce() {
        SteamVessel v = SteamVessel.filled(new VesselSpec(1, 0.8, 0.2, 1.2e6, 0, 2e6), 600, 455);
        boolean warned = false;
        for (int i = 0; i < 100_000 && v.status() != VesselStatus.RUPTURED; i++) {
            warned |= v.status() == VesselStatus.OVERPRESSURE;
            v.addHeat(500_000 * 0.05);
            v.protect(0.05);
        }
        assertTrue(warned); // avisa antes de romper
        assertEquals(VesselStatus.RUPTURED, v.status());
        assertEquals(600, v.ventedKg(), 1e-9);
        assertEquals(0.0, v.massKg(), 0.0);
        assertEquals(0.0, v.feedWater(10, 300), 0.0);
        assertEquals(0.0, v.pressure(), 0.0);
        // um aquecimento absurdo num passo so tambem termina em ruptura, sem travar
        SteamVessel w = SteamVessel.filled(BOILER, 600, 400);
        w.addHeat(1e10);
        w.protect(0.05);
        assertEquals(VesselStatus.RUPTURED, w.status());
    }

    @Test
    void uncoveredWallTransfersLittleHeat() {
        SteamVessel wet = SteamVessel.filled(BOILER, 500, 400);
        SteamVessel low = SteamVessel.filled(BOILER, 100, 400);
        SteamVessel dry = SteamVessel.filled(BOILER, 1, 400);
        assertEquals(1000, wet.wettedConductance(1000), 1e-9);
        assertTrue(low.wettedConductance(1000) < 600);
        assertEquals(1000 * SteamVessel.DRY_CONTACT, dry.wettedConductance(1000), 1);
    }

    @Test
    void regulatorIsProportional() {
        PressureRegulator r = new PressureRegulator(1e6, 1e5);
        assertEquals(1.0, r.demand(0), 0.0);
        assertEquals(0.5, r.demand(0.95e6), 1e-9);
        assertEquals(0.0, r.demand(1.1e6), 0.0);
    }

    // ---------- turbina ----------

    private static final TurbineSpec TURBINE = TurbineSpec.rated(1e6, 1e4, 0.2, 0.7, 1500, 2500);

    @Test
    void ratedPointMatchesTheDesign() {
        SteamVessel b = SteamVessel.filled(BOILER, 600, SteamMath.saturationTemperature(1e6));
        SteamVessel c = SteamVessel.filled(CONDENSER, 100, SteamMath.saturationTemperature(1e4));
        double omega = Rotation.rpmToRadPerSecond(1500);
        TurbineStep s = new SteamTurbine(TURBINE, false).run(b, c, omega, 1, 0.05);
        assertEquals(TurbineStep.Status.RUNNING, s.status());
        assertEquals(0.2 * 0.05, s.exhaust().massKg(), 1e-6);
        assertEquals(0.7 * s.inputWatts() * 0.05, s.shaftJoules(), 1e-6 * s.shaftJoules());
        assertEquals(0.2 * SteamMath.isentropicDrop(1e6, b.kelvin(), 1e4), s.inputWatts(), 0.01 * s.inputWatts());
    }

    @Test
    void energyClosesAtEverySpeedAndPeaksAtTheRatedOne() {
        double best = 0;
        double bestRpm = 0;
        for (double rpm = 0; rpm <= 2500; rpm += 250) {
            SteamVessel b = SteamVessel.filled(BOILER, 600, 450);
            SteamVessel c = SteamVessel.filled(CONDENSER, 100, 320);
            double before = b.energyJoules() + c.energyJoules();
            TurbineStep s = new SteamTurbine(TURBINE, false).run(b, c, Rotation.rpmToRadPerSecond(rpm), 1, 1);
            assertEquals(before, b.energyJoules() + c.energyJoules() + s.shaftJoules(), 1e-6 * before);
            assertEquals(700, b.massKg() + c.massKg(), 1e-9);
            if (s.shaftJoules() > best) {
                best = s.shaftJoules();
                bestRpm = rpm;
            }
        }
        assertEquals(1500, bestRpm, 0.0);
    }

    @Test
    void turbineStopsWithoutPressureOrWhenOverspeeding() {
        SteamVessel cold = SteamVessel.filled(BOILER, 600, 300);
        SteamVessel hot = SteamVessel.filled(BOILER, 600, 450);
        SteamTurbine t = new SteamTurbine(TURBINE, false);
        assertEquals(TurbineStep.Status.NO_PRESSURE, t.run(cold, null, 0, 1, 0.05).status());
        assertEquals(TurbineStep.Status.CLOSED, t.run(hot, null, 0, 0, 0.05).status());
        double max = Rotation.rpmToRadPerSecond(2500);
        assertEquals(TurbineStep.Status.OVERSPEED_TRIP, t.run(hot, null, 1.01 * max, 1, 0.05).status());
        assertTrue(t.tripped());
        assertEquals(TurbineStep.Status.OVERSPEED_TRIP, t.run(hot, null, 0.95 * max, 1, 0.05).status());
        TurbineStep free = t.run(hot, null, 0.5 * max, 1, 0.05);
        assertEquals(TurbineStep.Status.RUNNING, free.status()); // rearmou
        assertTrue(free.exhaust().massKg() > 0);
    }

    @Test
    void condenserVacuumIncreasesTheWork() {
        double omega = Rotation.rpmToRadPerSecond(1500);
        SteamVessel a = SteamVessel.filled(BOILER, 600, 420);
        SteamVessel b = SteamVessel.filled(BOILER, 600, 420);
        TurbineStep open = new SteamTurbine(TURBINE, false).run(a, null, omega, 1, 1);
        TurbineStep vacuum = new SteamTurbine(TURBINE, false).run(b, SteamVessel.filled(CONDENSER, 100, 310), omega, 1, 1);
        assertTrue(vacuum.shaftJoules() / vacuum.exhaust().massKg() > 1.5 * open.shaftJoules() / open.exhaust().massKg());
    }

    @Test
    void condenserTurnsSteamBackIntoWater() {
        SteamVessel c = SteamVessel.filled(CONDENSER, 50, 330);
        double before = c.energyJoules();
        c.receive(new SteamFlow(5, SteamMath.vaporEnthalpy(400)));
        double hot = c.kelvin();
        assertTrue(hot > 330);
        double removed = 0;
        for (int i = 0; i < 20_000; i++) {
            removed += c.coolWithStream(2, 4186, 290, 5000, 0.05);
        }
        assertTrue(c.kelvin() < 300 && c.kelvin() > 290);
        assertEquals(before + 5 * SteamMath.vaporEnthalpy(400), c.energyJoules() + removed, 1);
        assertTrue(c.liquidKg() > 54.9);
        assertEquals(0.0, c.coolWithStream(2, 4186, 400, 5000, 1), 0.0); // corrente quente nao resfria
        // retorno a caldeira: massa e energia conservadas, com o trabalho da bomba
        SteamVessel b = SteamVessel.filled(BOILER, 400, 450);
        double total = b.energyJoules() + c.energyJoules();
        double work = c.pumpWaterTo(b, 20);
        assertTrue(work > 0);
        assertEquals(420, b.massKg(), 1e-9);
        assertEquals(total + work, b.energyJoules() + c.energyJoules(), 1e-3);
    }

    // ---------- robustez e usina ----------

    @Test
    void randomOperationConservesMassAndEnergy() {
        Random r = new Random(25);
        for (int trial = 0; trial < 60; trial++) {
            SteamVessel b = SteamVessel.filled(BOILER, 5 + 700 * r.nextDouble(), 300 + 150 * r.nextDouble());
            SteamVessel c = SteamVessel.filled(CONDENSER, 1 + 500 * r.nextDouble(), 280 + 60 * r.nextDouble());
            SteamTurbine t = new SteamTurbine(TURBINE, false);
            double mass = b.massKg() + c.massKg();
            double energy = b.energyJoules() + c.energyJoules();
            for (int i = 0; i < 300; i++) {
                switch (r.nextInt(6)) {
                    case 0 -> energy += b.addHeat(3e6 * (r.nextDouble() - 0.2));
                    case 1 -> energy -= t.run(b, c, 200 * r.nextDouble(), r.nextDouble(), 0.05 + r.nextDouble()).shaftJoules();
                    case 2 -> energy -= c.coolWithStream(3 * r.nextDouble(), 4186, 285, 8000, 1);
                    case 3 -> energy += c.pumpWaterTo(b, 20 * r.nextDouble());
                    case 4 -> {
                        double p = b.pressure();
                        double kg = b.feedWater(5 * r.nextDouble(), 300);
                        mass += kg;
                        energy += kg * SteamMath.liquidEnthalpy(300, p);
                    }
                    default -> {
                        b.protect(1);
                        c.protect(1);
                    }
                }
                assertTrue(b.kelvin() >= SteamMath.MIN_KELVIN - 1e-6 && Double.isFinite(b.pressure()));
                assertTrue(b.liquidKg() >= 0 && b.vaporKg() >= 0);
            }
            assertEquals(mass, b.massKg() + c.massKg() + b.ventedKg() + c.ventedKg(), 1e-8 * mass);
            assertEquals(energy, b.energyJoules() + c.energyJoules() + b.ventedJoules() + c.ventedJoules(), 1e-7 * energy + 1);
        }
    }

    /** Carvao -> chama -> metal -> vapor -> turbina -> eixo -> gerador, com condensador e retorno de agua. */
    @Test
    void coalPlantRunsInSteadyStateAndEveryJouleIsAccounted() {
        double dt = 0.05;
        ThermalNetwork heat = new ThermalNetwork(4);
        int metal = heat.addBody(150_000, SurfaceExchange.of(3, ConvectionMode.STILL_AIR, SurfaceFinish.OXIDIZED_METAL), 300, 300, 0);
        Firebox fire = new Firebox(FireboxSpec.withAirRatio(300_000, 1.2, 400, 900), FireboxState.EMPTY);
        FuelSpec coal = FuelSpec.ofBurnTicks(FuelKind.COAL, 1600);
        FuelSupply supply = new FuelSupply() {
            @Override
            public Optional<FuelSpec> peek() {
                return Optional.of(coal);
            }

            @Override
            public void take() {}
        };
        SteamVessel boiler = SteamVessel.filled(BOILER, 500, 300);
        SteamVessel condenser = SteamVessel.filled(CONDENSER, 50, 300);
        PressureRegulator regulator = new PressureRegulator(1e6, 1e5);
        TurbineSpec spec = TurbineSpec.rated(9e5, 1e4, 0.07, 0.7, 1500, 2500);
        SteamTurbine turbine = new SteamTurbine(spec, false);
        MechanicalNetwork shaft = new MechanicalNetwork(4);
        int rotor = shaft.addNode(NodeSpec.source(spec.torque(), 0, 1).withInertia(5));
        // dimensionado para ~25 kW perto de 1500 RPM
        DcGenerator generator = new DcGenerator(1.5, 0.05, 1, 0.005, 300, 3000);
        double load = 2.0;
        int gen = shaft.addNode(NodeSpec.load(generator.equivalentMechanicalLoad(load + 0.05)));
        shaft.connect(rotor, gen, 1.0);

        double start = boiler.energyJoules() + condenser.energyJoules() + heat.heatCapacity(metal) * heat.temperature(metal);
        double fuel = 0;
        double lost = 0;
        double work = 0;
        double rejected = 0;
        double pumps = 0;
        double lastFuel = 0;
        double lastWork = 0;
        double mechanical = 0;
        double omega = 0;
        int ticks = 80_000;
        for (int i = 0; i < ticks; i++) {
            CombustionStep s = fire.heat(heat, metal, dt, new FireboxControl(regulator.demand(boiler.pressure()), 1), supply, 300);
            heat.advance(dt);
            boiler.exchange(heat, metal, boiler.wettedConductance(6000), dt);
            boolean open = boiler.pressure() > 7e5 || omega > 1;
            TurbineStep t = turbine.run(boiler, condenser, omega, open ? 1 : 0, dt);
            shaft.setInputPower(rotor, t.inputWatts());
            shaft.advance(dt);
            omega = shaft.state(rotor).omega();
            rejected += condenser.coolWithStream(5, 4186, 290, 20_000, dt);
            pumps += condenser.pumpWaterTo(boiler, Math.max(0, condenser.liquidKg() - 50));
            boiler.protect(dt);
            condenser.protect(dt);
            fuel += s.fuelJoules();
            lost += s.flueJoules() + s.unburntJoules();
            work += t.shaftJoules();
            if (i >= ticks / 2) {
                lastFuel += s.fuelJoules();
                lastWork += t.shaftJoules();
                mechanical += -shaft.state(gen).powerWatts() * dt;
            }
        }
        double end = boiler.energyJoules() + condenser.energyJoules() + heat.heatCapacity(metal) * heat.temperature(metal);
        double balance = fuel + pumps - lost - heat.lostJoules() - work - rejected - boiler.ventedJoules() - condenser.ventedJoules();
        assertEquals(end - start, balance, 1e-6 * fuel);
        assertEquals(550, boiler.massKg() + condenser.massKg() + boiler.ventedKg() + condenser.ventedKg(), 1e-6);
        assertEquals(0.0, boiler.ventedKg(), 0.0); // o regulador evita o alivio
        // o trabalho tirado do vapor e o que o gerador recebe
        assertEquals(lastWork, mechanical, 0.01 * lastWork);
        double efficiency = lastWork / lastFuel;
        double carnot = 1 - condenser.kelvin() / boiler.kelvin();
        assertTrue(efficiency > 0.05 && efficiency < 0.7 * carnot, "rendimento " + efficiency + " carnot " + carnot);
        assertTrue(generator.emf(omega) > 100);
        assertEquals(VesselStatus.NORMAL, boiler.status());
    }

    @Test
    void stateSurvivesSavingAndRejectsCorruption() throws Exception {
        SteamVessel v = SteamVessel.filled(BOILER, 500, 440);
        VesselState s = v.state();
        assertEquals(s, VesselState.fromStored(s.massKg(), s.energyJoules(), s.reliefOpen(), s.ruptured()));
        SteamVessel back = new SteamVessel(BOILER, s);
        assertEquals(v.kelvin(), back.kelvin(), 1e-8);
        assertThrows(DataCorruptionException.class, () -> VesselState.fromStored(-1, 0, false, false));
        assertThrows(DataCorruptionException.class, () -> VesselState.fromStored(1, 1e9, false, false));
        assertThrows(DataCorruptionException.class, () -> VesselState.fromStored(0, 10, false, false));
        assertThrows(DataCorruptionException.class, () -> VesselState.fromStored(1, Double.NaN, false, false));
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new VesselSpec(0, 0.8, 0.2, 1e6, 0, 2e6));
        assertThrows(IllegalArgumentException.class, () -> new VesselSpec(1, 0.1, 0.2, 1e6, 0, 2e6));
        assertThrows(IllegalArgumentException.class, () -> new VesselSpec(1, 0.8, 0.2, 3e6, 0, 2e6));
        assertThrows(IllegalArgumentException.class, () -> new VesselSpec(1, 0.8, 0.2, 1e6, 0, 5e7));
        assertThrows(IllegalArgumentException.class, () -> SteamVessel.filled(BOILER, 900, 300));
        assertThrows(IllegalArgumentException.class, () -> SteamVessel.filled(BOILER, 100, 200));
        assertThrows(IllegalArgumentException.class, () -> TurbineSpec.rated(1e5, 1e6, 1, 0.7, 1000, 2000));
        SteamVessel v = SteamVessel.filled(BOILER, 100, 400);
        assertThrows(IllegalArgumentException.class, () -> new SteamTurbine(TURBINE, false).run(v, null, 0, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> v.addHeat(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> v.feedWater(-1, 300));
    }
}
