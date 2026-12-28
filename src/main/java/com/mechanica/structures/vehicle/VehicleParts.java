package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.aero.FlightControls;
import com.mechanica.physics.aero.LiftingSurface;
import com.mechanica.physics.buoyancy.Aerostat;
import java.util.List;
import java.util.Set;
import org.joml.Vector3dc;

/**
 * Pecas que fazem uma estrutura andar. Qualquer combinacao vale.
 *
 * @param jets motores a jato
 * @param thrusters propulsores de plasma
 * @param gyros quantos giroscopios
 * @param compressors quantos compressores de ar
 * @param wings asas fixas
 * @param controls superficies moveis, ou nulo
 * @param aerostat envelopes de gas, ou nulo
 * @param extraDrag resistencia do ar de pecas que nao sao blocos da estrutura, ou nulo
 * @param screws helices de barco
 * @param rudders lemes de barco
 * @param ballast meio de cada tanque de lastro
 * @param drive motores ligados a rodas, em cada marcha
 * @param tracks lados de esteira
 * @param faults avisos que nao mudam enquanto o veiculo esta montado, como uma helice solta
 * @param installedWatts potencia de todos os motores, ligados ou nao
 */
public record VehicleParts(List<Engine> engines, List<Jet> jets, List<Thruster> thrusters, int gyros, int compressors, List<LiftingSurface> wings, FlightControls controls, Aerostat aerostat,
                           BodyDrag extraDrag, List<Wheel> wheels, List<Screw> screws, List<Rudder> rudders, List<Vector3dc> ballast, DriveSet drive, List<TrackRow> tracks, Set<VehicleState.Warning> faults, double installedWatts) {
    public static final VehicleParts NONE = new VehicleParts(List.of(), List.of(), List.of(), 0, 0, List.of(), null, null, null, List.of(), List.of(), List.of(), List.of(), DriveSet.fixed(List.of()), List.of(), Set.of(), 0.0);

    public VehicleParts {
        engines = List.copyOf(engines);
        jets = List.copyOf(jets);
        thrusters = List.copyOf(thrusters);
        wings = List.copyOf(wings);
        wheels = List.copyOf(wheels);
        screws = List.copyOf(screws);
        rudders = List.copyOf(rudders);
        ballast = List.copyOf(ballast);
        tracks = List.copyOf(tracks);
        faults = Set.copyOf(faults);
        if (!(installedWatts >= 0.0) || !Double.isFinite(installedWatts)) {
            throw new IllegalArgumentException("Potencia instalada invalida: " + installedWatts);
        }
    }

    /** Sem embreagem nem marchas. */
    VehicleParts(List<Engine> engines, List<LiftingSurface> wings, FlightControls controls, Aerostat aerostat, BodyDrag extraDrag, List<Wheel> wheels,
                 List<DriveLine> lines, Set<VehicleState.Warning> faults, double installedWatts) {
        this(engines, List.of(), List.of(), 0, 0, wings, controls, aerostat, extraDrag, wheels, List.of(), List.of(), List.of(), DriveSet.fixed(lines), List.of(), faults, installedWatts);
    }

    VehicleParts withWheels(List<Wheel> now) {
        return new VehicleParts(engines, jets, thrusters, gyros, compressors, wings, controls, aerostat, extraDrag, now, screws, rudders, ballast, drive, tracks, faults, installedWatts);
    }

    /** Motores ligados a rodas na marcha mais forte; as ligacoes sao as mesmas em todas. */
    List<DriveLine> lines() {
        return drive.gears().get(0).lines();
    }
}
