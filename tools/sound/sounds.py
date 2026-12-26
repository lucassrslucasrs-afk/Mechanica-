"""Os sons do mod. Os de LOOPS se repetem sem parar; os outros tocam uma vez."""
from synth import *

def rasp(x, drive=2.6):
    """Aspereza: poe harmonicos medios, que caixas de som pequenas conseguem tocar."""
    x = x / np.std(x); m = band(soft(x * .5, drive), 180, 1600)
    return .5 * x + .85 * m / np.std(m)

def pulses(seconds, hz, modes, seed, breath, order=(1, .82, .94, .76)):
    """Explosoes de um motor: cada cilindro soa um pouco diferente."""
    g = np.random.default_rng(seed); hits = []
    for i in range(8):
        size = 1 + g.uniform(-.08, .08); hits.append(ring(.16, [(f * size, a, d) for f, a, d in modes], seed + i) + breath * burst(.16, seed + 20 + i, 120, 1400, .018, slope=-.6))
    x = scatter(seconds, hits, every(seconds, hz, seed, .04), order)
    return rasp(x) + .3 * scatter(seconds, [burst(.07, seed + 40 + i, 320, 1300, .012, slope=-.3) for i in range(5)], every(seconds, hz, seed, .04), order)

# ---------- veiculos ----------
def engine_compact(): return pulses(2, 34, [(118, 1, .022), (236, .5, .014), (410, .25, .008)], 1, .35) + .10 * tone(2, 170, (1, .5, .3)) + .05 * noise(2, 2, 900, 4200)
def engine(): return pulses(2, 26, [(78, 1, .035), (156, .6, .02), (300, .22, .01)], 11, .32) + .10 * tone(2, 104, (1, .6, .3)) + .05 * noise(2, 12, 700, 3400)
def engine_heavy(): return pulses(2, 16, [(48, 1.1, .06), (96, .8, .035), (190, .3, .016)], 31, .38, (1, .7, .9, .62, .96, .74)) + .12 * tone(2, 64, (1, .7, .3)) + .05 * noise(2, 32, 500, 2600)
def propeller():
    blade = noise(2, 41, 70, 900, -.5) * wave(2, 13, .85) + .5 * noise(2, 42, 500, 2600, -.5) * wave(2, 13, .9, .7)
    return blade + .5 * tone(2, 52, (1, .6, .35))
# agua batida pela helice: borbulha grave e espuma
def wake(): return noise(2, 57, 60, 700, -.7) * wave(2, 9, .5) + .5 * noise(2, 58, 700, 4200, -.6) * wave(2, 5, .35, .4)
def rolling(): return noise(2, 51, 45, 420, -.8) * wave(2, 3, .25) + .18 * noise(2, 52, 500, 1800, -.6) * wave(2, 7, .4)

# ---------- maquinas ----------
def fuel_engine():
    puff = [ring(.3, [(62, 1, .06), (124, .5, .03)], i) + .5 * burst(.3, 60 + i, 160, 1800, .035, slope=-.6) for i in range(4)]
    return scatter(2, puff, every(2, 5, 3, .03), (1, .8, .9, .74, .95)) + .9 * scatter(2, [burst(.12, 66, 300, 1500, .025, slope=-.4)], every(2, 5, 3, .03), (1, .8, .9, .74, .95)) + .35 * scatter(2, [ring(.08, [(900, 1, .012), (1430, .5, .008)])], every(2, 10, 4, .02), (.5, .25)) + .05 * noise(2, 65, 200, 1500, -.5)
def gears():
    tick = [ring(.06, [(f, 1, .008), (f * 1.62, .5, .005), (f * 2.4, .25, .003)], i) for i, f in enumerate((780, 860, 730, 820))]
    return scatter(2, tick, every(2, 14, 5, .1), (1, .6, .8, .5)) + .16 * noise(2, 71, 160, 900, -.6)
def turbine(): return .55 * noise(2, 81, 1200, 7000, -.3) * wave(2, 9, .12) + .4 * tone(2, 392, (1, .35, .5, .15)) + .35 * tone(2, 98, (1, .5))
def electric(): return tone(2, 60, (.25, 1, .12, .6, .06, .35, .03, .2)) + .1 * noise(2, 91, 1500, 5000) * wave(2, 12, .5)
# motor de carro eletrico: um assobio de duas notas sobre um zumbido baixo
def engine_electric(): return .5 * tone(2, 330, (1, .3, .45, .1, .2)) + .3 * tone(2, 495, (1, .2, .3)) + .45 * tone(2, 82, (1, .5, .2)) + .07 * noise(2, 95, 2000, 7000)
def pump():
    push = [noise(.42, 100 + i, 140, 900, -.5) * np.sin(np.pi * clock(.42) / .42) ** 2 for i in range(3)]
    return scatter(2, push, every(2, 2, 6), (1, .85)) + .4 * scatter(2, [ring(.12, [(300 + 60 * i, 1, .025)], i) for i in range(5)], every(2, 9, 7, .35), (.7, .4, .55)) + .12 * tone(2, 70, (1, .4))
def crushing():
    g = np.random.default_rng(9); crack = [burst(.14, 110 + i, 180 + 40 * i, 1500 + 260 * i, .02 + .004 * i, slope=-.4) + ring(.14, [(140 + 25 * i, .9, .03)], i) for i in range(7)]
    return scatter(3, crack, g.uniform(0, 3, 54), g.uniform(.25, 1, 54)) + .5 * noise(3, 118, 50, 380, -.7) * wave(3, 3, .3)
def cutting(): return .5 * noise(2, 121, 1800, 7500, -.4) * wave(2, 11, .35) + .34 * tone(2, 226, (1, .6, .45, .3, .25, .15, .1)) * wave(2, 5, .15) + .2 * noise(2, 122, 300, 1200)
def mixing():
    slosh = noise(3, 131, 180, 1100, -.6) * wave(3, 1.67, .8) + .5 * noise(3, 132, 700, 2600, -.5) * wave(3, 3.33, .9, 1)
    return slosh + .2 * tone(3, 82, (1, .5, .2))
def belt():
    slat = [burst(.05, 140 + i, 260, 1700, .009, slope=-.4) for i in range(4)]
    return .8 * scatter(2, slat, every(2, 7, 8, .05), (1, .7)) + .28 * noise(2, 145, 90, 620, -.6)

# jato: rugido grave de ar, com o assobio da ventoinha por cima
def jet(): return .9 * noise(2, 97, 50, 900, -.5) + .35 * noise(2, 98, 900, 6500, -.35) * wave(2, 6, .1) + .16 * tone(2, 620, (1, .4, .3)) + .12 * tone(2, 930, (1, .3))

# plasma: zumbido eletrico grosso com um sopro fino por cima
def plasma(): return .45 * tone(2, 55, (1, .7, .5, .35, .2)) * wave(2, 4, .12) + .22 * tone(2, 220, (1, .3, .5, .1, .2)) + .5 * noise(2, 99, 300, 2600, -.5) * wave(2, 8, .2) + .12 * noise(2, 100, 3000, 9000, -.3)

LOOPS = {'plasma': .17, 'jet': .19, 'engine_compact': .16, 'engine': .17, 'engine_heavy': .19, 'engine_electric': .1, 'propeller': .17, 'rolling': .14, 'wake': .15, 'fuel_engine': .13, 'gears': .07, 'turbine': .12, 'electric': .09, 'pump': .12,
         'crushing': .14, 'cutting': .12, 'mixing': .12, 'belt': .09}

# ---------- uma vez so ----------
def press(): return fade(ring(.55, [(58, 1.3, .07), (112, .8, .05), (640, .3, .09), (1010, .22, .07), (1570, .14, .05)]) + .5 * burst(.55, 201, 150, 2400, .03, slope=-.4))
def arm(): return fade(.35 * np.pad(sweep(.13, 420, 610, (1, .5, .3)), (0, int(.12 * RATE))) + np.pad(ring(.12, [(520, 1, .018), (1240, .5, .01)]), (int(.13 * RATE), 0))[:int(.25 * RATE)])
def fire(seed=0):
    g = np.random.default_rng(210 + seed); pop = [burst(.05, 211 + seed * 9 + i, 500 + 150 * i, 3800 + 500 * i, .004 + .001 * i) for i in range(6)]
    return fade(scatter(1.1, pop, g.uniform(.02, 1, 17), g.uniform(.15, 1, 17), False) + .3 * noise(1.1, 220 + seed, 60, 420, -.7), .15, .3)
def steam(): t = clock(1.3); return fade(noise(1.3, 231, 1400, 9000, -.3) * np.minimum(1, t / .05) * np.exp(-t / .55) + .3 * noise(1.3, 232, 250, 1200) * np.exp(-t / .35), .01, .3)
def zap(seed=0):
    g = np.random.default_rng(240 + seed); arc = [burst(.04, 241 + seed * 9 + i, 1100, 9500, .004) for i in range(5)]
    return fade(scatter(.45, arc, np.sort(g.uniform(0, .36, 15)), g.uniform(.3, 1, 15), False) + .25 * tone(.45, 120, (.3, 1, .5, .8, .4, .6)) * np.exp(-clock(.45) / .12))
def breaker(): return fade(scatter(.22, [ring(.12, [(340, 1, .016), (820, .7, .012), (1900, .35, .006)]) + .5 * burst(.12, 251, 700, 5000, .005)], (0, .045), (1, .55), False))
# um toque do motor de arranque: o jogo o repete ate o motor pegar
def engine_crank(): return fade(ring(.16, [(92, 1, .035), (210, .5, .022)]) + .4 * burst(.16, 261, 200, 1600, .02) + .16 * sweep(.16, 300, 360, (1, .4, .3)), .005, .05)
def engine_start():
    t = clock(1.05); at = np.cumsum(1 / np.linspace(13, 30, 24)); roar = scatter(1.05, [.9 * burst(.16, 263, 300, 1400, .014) + ring(.16, [(72, 1.2, .04), (150, .7, .022)]) + .5 * burst(.16, 262, 120, 1500, .02, slope=-.5)], at[at < 1.0], (1, .8, .9), False) * np.exp(-np.maximum(0, t - .35) / .3)
    return fade(roar, .01, .25)
def engine_stop():
    at = np.cumsum(1 / np.linspace(22, 5, 13)); at = at[at < 1.15]
    return fade(scatter(1.3, [.8 * burst(.18, 272, 300, 1300, .016) + ring(.18, [(68, 1.1, .045), (140, .6, .025)]) + .45 * burst(.18, 271, 120, 1300, .025, slope=-.5)], at, tuple(np.linspace(1, .45, len(at))), False), .005, .15)
def gear_shift(): return fade(scatter(.3, [ring(.2, [(170, 1, .03), (430, .6, .022), (980, .35, .012)]) + .4 * burst(.2, 281, 300, 3000, .008)], (0, .085), (.55, 1), False))
def clutch(): return fade(.7 * burst(.32, 291, 250, 1800, .07, .03, -.4) + np.pad(ring(.2, [(120, 1, .035), (310, .5, .02)]), (int(.12 * RATE), 0))[:int(.32 * RATE)])
# buzina de duas notas
def horn():
    t = clock(.7); return fade((tone(.7, 311, (1, .8, .7, .5, .4, .3, .2)) + .8 * tone(.7, 392, (1, .8, .6, .5, .3, .2, .1))) * np.minimum(1, t / .02), .005, .08)
def hold(): return fade(scatter(.5, [ring(.2, [(250, 1, .03), (610, .7, .03), (1330, .4, .02)]) + .3 * burst(.2, 301, 500, 4000, .006), ring(.3, [(95, 1.4, .06), (240, .6, .04)]) + .4 * burst(.3, 302, 150, 1200, .03)], (0, .09, .2), (.5, .6, 1), False))
def halt(): return fade(ring(.45, [(64, 1.1, .07), (142, .9, .05), (355, .6, .05)]) + .45 * burst(.45, 311, 90, 900, .04, slope=-.5))
def core_on():
    t = clock(1.3); rise = sweep(1.3, 98, 294, (1, .5, .25)) * np.sin(np.pi * t / 1.3) ** .7
    return fade(.5 * rise + np.pad(ring(.8, [(294, .7, .25), (440, .5, .25), (588, .35, .2), (72, 1.2, .08)]), (int(round(.5 * RATE)), 0)) + .16 * noise(1.3, 321, 300, 2400, -.5) * np.sin(np.pi * t / 1.3), .03, .2)
def core_off():
    t = clock(1.1); return fade(.55 * sweep(1.1, 294, 82, (1, .5, .25)) * np.exp(-t / .5) + np.pad(ring(.6, [(74, 1.4, .08), (180, .6, .05)]) + .4 * burst(.6, 331, 100, 1000, .04), (int(round(.5 * RATE)), 0)), .01, .15)
def refuse(): return fade(scatter(.4, [soft(ring(.16, [(118, 1, .08), (236, .6, .06), (354, .4, .05)]), 2) * np.minimum(1, (.16 - clock(.16)) / .03)], (0, .17), (1, .9), False))
def adjust(): return fade(scatter(.26, [ring(.06, [(1150, 1, .009), (2300, .5, .006), (520, .5, .012)]) + .3 * burst(.06, 341, 1500, 6000, .003)], (0, .06, .12), (.6, .75, 1), False))

ONCE = {'press': .2, 'arm': .1, 'fire': .1, 'fire2': .1, 'steam': .14, 'zap': .14, 'zap2': .14, 'breaker': .15, 'engine_crank': .12, 'engine_start': .17, 'engine_stop': .15, 'gear_shift': .14, 'clutch': .11, 'hold': .15, 'horn': .2,
        'halt': .16, 'core_on': .15, 'core_off': .15, 'refuse': .13, 'adjust': .11}

def make(name):
    if name in LOOPS: return level(globals()[name](), LOOPS[name])
    x = globals()[name[:-1]](1) if name[-1] == '2' else globals()[name]()
    return level(x, ONCE[name])
