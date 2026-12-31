"""Arquivos da estacao de engenharia: construcao MK-I das cinco pecas e as evolucoes ate a MK-IV.

Uso: python3 tools/data/exo_station.py
Cada fabricacao tem etapas; a energia (J) vem do eixo da estacao. A quantidade de chapa segue o tamanho da peca.
"""
import json, os

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src/main/resources/data/mechanica/mechanica/exo_station')
M = 'mechanica:'
V = 'minecraft:'
# chapas por peca (as mesmas da antiga receita da montadora) e o que cada uma tem de mecanismo
PLATES = {'helmet': 5, 'chestplate': 8, 'arms': 4, 'leggings': 6, 'boots': 4}
MECH = {
    'helmet': [(M + 'rubber', 1), (V + 'glass_pane', 2)],
    'chestplate': [(M + 'steel_gear', 2), (M + 'bearing', 2), (M + 'rubber', 2)],
    'arms': [(M + 'engine_piston', 2), (M + 'steel_gear', 2), (M + 'bearing', 2)],
    'leggings': [(M + 'engine_piston', 2), (M + 'bearing', 2)],
    'boots': [(M + 'rubber', 4)],
}
FRAME = {'helmet': [(M + 'iron_plate', 2)], 'chestplate': [(M + 'steel_rod', 2), (M + 'iron_plate', 2)], 'arms': [(M + 'steel_rod', 2)],
         'leggings': [(M + 'steel_rod', 2), (M + 'iron_plate', 1)], 'boots': [(M + 'steel_rod', 2)]}
ALLOY = {'helmet': 2, 'chestplate': 4, 'arms': 2, 'leggings': 3, 'boots': 2}   # chapas de liga na evolucao
MOTOR = {'arms', 'leggings', 'boots'}   # pecas com atuadores

def stage(name, inputs, kj):
    return {'name': name, 'inputs': [{'item': i, 'count': n} for i, n in inputs], 'energy_j': kj * 1000.0}

def blueprints(p):
    yield 'build', 0, 1, [
        stage('structure', FRAME[p], 20),
        stage('plates', [(M + 'steel_plate', PLATES[p])], 30),
        stage('mechanisms', MECH[p], 25),
        stage('calibration', [(V + 'redstone', 1)], 15),
    ]
    yield 'mk2', 1, 2, [   # eletromecanica: cobre, cabos, motores eletricos
        stage('plates', [(M + 'steel_plate', max(2, PLATES[p] // 2)), (M + 'copper_plate', 2)], 40),
        stage('electrics', [(M + 'copper_wire', 4), (M + 'copper_coil', 1)] + ([(M + 'motor_controller', 1)] if p in MOTOR else [(V + 'redstone', 2)]), 40),
        stage('calibration', [(V + 'redstone', 2), (V + 'quartz', 1)], 20),
    ]
    yield 'mk3', 2, 3, [   # industrial avancada: veridium
        stage('plates', [(M + 'veridium_plate', ALLOY[p])], 90),
        stage('actuators', [(M + 'precision_gear', 2), (M + 'reinforced_coil', 1), (M + 'magnet', 1)] if p in MOTOR
              else [(M + 'precision_gear', 1), (M + 'reinforced_coil', 1), (V + 'gold_ingot', 1)], 90),
        stage('control', [(M + 'veridium_ingot', 1), (V + 'quartz', 2), (V + 'redstone', 4)], 45),
    ]
    yield 'mk4', 3, 4, [   # experimental: zenithium
        stage('plates', [(M + 'zenithium_plate', ALLOY[p])], 180),
        stage('experimental', [(M + 'industrial_coil', 1), (V + 'amethyst_shard', 4), (V + 'ender_pearl', 2)], 180),
        stage('calibration', [(M + 'zenithium_ingot', 1), (V + 'diamond', 1), (V + 'quartz', 4)], 90),
    ]

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    n = 0
    for p in PLATES:
        for kind, a, b, stages in blueprints(p):
            name = f'{p}_{kind}'
            json.dump({'piece': p, 'from': a, 'to': b, 'stages': stages}, open(f'{OUT}/{name}.json', 'w'), indent=2)
            n += 1
    print(n, 'fabricacoes')
