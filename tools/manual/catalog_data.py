"""Paginas do catalogo: um item por linha, na ordem da evolucao. Texto em portugues e ingles.

E(id, etapa, pt, en, host=..., spin=..., ex=[...]):
- host: a cena em que o item aparece sozinho (padrao: o proprio bloco). Itens que nao sao blocos aparecem no bloco onde encaixam.
- spin: as pecas do host giram.
- ex: exemplos montados a mao, alem dos que vem das licoes do manual. Cada um: dict(add={pos: bloco}, text=(pt, en), turn=..., mark=..., belts=..., yaw=...).
"""
import json, os
FAST = 20.0
ENTRIES = []


def E(id, stage, pt, en, host=None, spin=False, ex=(), yaw=35):
    ENTRIES.append(dict(id=id, stage=stage, text=(pt, en), host=host, spin=spin, ex=list(ex), yaw=yaw))


def line(*cells): return {(x, 0, 0): s for x, s in enumerate(cells)}
def spin(cells, rate=FAST): return {p: (rate, rate) for p in cells}
def engine_line(machine, facing='east'):
    """Motor a combustivel, dois eixos e a maquina de costas para ele."""
    cells = line('fuel_engine[facing=west,lit=true]', 'shaft[axis=x]', 'shaft[axis=x]', f'{machine}[facing={facing}]')
    return dict(add=cells, turn=spin(cells), mark=[(3, 0, 0)])
def made_in(machine, pt, en, facing='east'):
    """Exemplo: a maquina que faz o item, girando."""
    e = engine_line(machine, facing)
    e['text'] = (pt, en)
    return e
def wheel(tire=0, facing='north'): return f'vehicle_wheel[facing={facing},spring=0,tire={tire}]'
def hub(kind, spring=0, damper='false', tire=0): return f'{kind}_suspension[facing=north,tire={tire},damper={damper}' + ('' if kind in ('air', 'hydraulic') else f',spring={spring}') + ']'
def track(z, role, belt, lo=-2, hi=2):
    south, north = z < hi, z > lo
    return f"{role}[facing=west,belt={belt},left={str(bool(belt) and south).lower()},right={str(bool(belt) and north).lower()}]"
ROLES = {-2: 'track_sprocket', -1: 'track_roller', 0: 'sprung_track_roller', 1: 'track_roller', 2: 'track_tensioner'}
def track_row(belt): return {(0, 0, z): track(z, r, belt) for z, r in ROLES.items()}
def oil(part, side='north', opened=4): return f'hydraulic_{part}[facing={side},open={opened}]'
def trim(kind, finish='paint', color='blue'): return f'{kind}[color={color},facing=north,finish={finish}]'

# ===================================================== 1: forca mecanica e processamento
E('hand_crank', 1, 'Gira uma máquina leve ou um gerador com a força do braço. Segure o clique com a mão vazia; agachado, gira ao contrário. Gasta um pouco de fome.', 'Turns a light machine or a generator by arm. Hold right click with an empty hand; sneak to turn the other way. It makes you a little hungry.', host={(0, 0, 0): 'hand_crank[facing=south]'}, spin=True)
E('water_wheel', 1, 'Dá 3 kW de graça. Faça a água cair num dos lados dela: uma queda de um bloco de largura já dá a força toda. Num riacho, dá metade.', 'Gives 3 kW for free. Let water fall on one side of it: a fall one block wide already gives full power. In a stream it gives half.', host={(0, 0, 0): 'water_wheel[axis=z]'}, spin=True)
E('large_water_wheel', 1, 'A roda de água grande dá 9 kW, também de graça, com uma queda de água ou metade num riacho. Ocupa mais espaço.', 'The large water wheel gives 9 kW, also for free, with a waterfall, or half in a stream. It takes more room.', host={(0, 0, 0): 'large_water_wheel[axis=z]'}, spin=True)
E('fuel_engine', 1, 'Queima carvão, briquete ou outro combustível e gira um eixo, até 15 kW. O eixo sai por trás. Clique com carvão; agachado, liga e desliga.', 'Burns coal, briquettes or other fuel and turns a shaft, up to 15 kW. The shaft comes out of the back. Click with coal; sneak to switch it on and off.', host={(0, 0, 0): 'fuel_engine[facing=west,lit=true]'}, spin=True)
E('shaft', 1, 'Leva a rotação em linha reta. Encoste ponta com ponta: sem encostar, nada gira.', 'Carries rotation in a straight line. Put them end to end: if they do not touch, nothing turns.', host=line('shaft[axis=x]', 'shaft[axis=x]', 'shaft[axis=x]'), spin=True)
E('cogwheel', 1, 'Passa a rotação para o lado, girando ao contrário. Ponha duas lado a lado. Também atravessa, como um eixo.', 'Passes rotation sideways, turning the other way. Put two side by side. It also carries straight through, like a shaft.', host={(0, 0, 0): 'cogwheel[axis=z]', (1, 0, 0): 'cogwheel[axis=z]'}, spin=True)
E('large_cogwheel', 1, 'Muda a velocidade. Encaixe-a na diagonal de uma pequena: da pequena para a grande, metade da velocidade e quase o dobro da força. Duas grandes não encaixam.', 'Changes speed. Fit it diagonally to a small one: from small to large, half the speed and almost twice the force. Two large ones do not mesh.', host={(0, 0, 0): 'large_cogwheel[axis=z]'}, spin=True)
E('pulley', 1, 'Leva a rotação para longe. Clique em duas polias com uma correia (até 8 blocos) ou uma corrente (até 4). As duas giram no mesmo sentido.', 'Carries rotation far away. Click two pulleys with a belt (up to 8 blocks) or a chain (up to 4). Both turn the same way.', host={(0, 0, 0): 'pulley[axis=z]'}, spin=True)
E('drive_belt', 1, 'Liga duas polias, até 8 blocos. Clique numa polia e depois na outra; agachado, recolhe.', 'Links two pulleys, up to 8 blocks apart. Click one pulley, then the other; sneak to take it back.', host={(0, 0, 0): 'pulley[axis=z]', (4, 0, 0): 'pulley[axis=z]'})
E('cardan', 1, 'O Eixo de Curva vira a rotação em ângulo reto. Agachado e de mão vazia, troca o lado da saída.', 'The bend shaft turns rotation through a right angle. Sneak with an empty hand to change the output side.', host={(0, 0, 0): 'cardan[facing=north,turn=up]'}, spin=True)
E('drive_joint', 1, 'O cardã leva a rotação na diagonal, em qualquer direção, até outro cardã, presos por uma barra de cardã. Funciona também em veículos.', 'The driveshaft joint carries rotation diagonally, in any direction, to another joint, linked by a driveshaft bar. It also works in vehicles.', host={(0, 0, 0): 'drive_joint[facing=east]'})
E('driveshaft', 1, 'Barra de cardã de até 5 blocos. Clique num cardã e depois no outro.', 'Driveshaft bar up to 5 blocks. Click one joint, then the other.', host={(0, 0, 0): 'drive_joint[facing=east]', (3, 1, 0): 'drive_joint[facing=west]'})
E('reinforced_driveshaft', 1, 'Barra de cardã reforçada, de até 10 blocos e mais forte.', 'Reinforced driveshaft bar, up to 10 blocks and stronger.', host={(0, 0, 0): 'drive_joint[facing=east]', (6, 1, 0): 'drive_joint[facing=west]'})
E('heavy_driveshaft', 1, 'Barra de cardã pesada, de até 15 blocos, para a força dos motores grandes.', 'Heavy driveshaft bar, up to 15 blocks, for the force of large engines.', host={(0, 0, 0): 'drive_joint[facing=east]', (9, 1, 0): 'drive_joint[facing=west]'})
E('reverser', 1, 'Faz a saída girar ao contrário da entrada. Ponha no meio da linha de eixos.', 'Makes the output turn opposite to the input. Put it in the middle of a shaft line.', host=line('shaft[axis=x]', 'reverser[facing=east]', 'shaft[axis=x]'), spin=True)
E('clutch', 1, 'Separa a máquina do motor sem desligá-lo. Sinal de redstone ou um clique agachado solta. Num veículo, a tecla B solta e prende.', 'Separates the machine from the engine without stopping it. A redstone signal or a sneak-click releases it. In a vehicle, B releases and engages.', host=line('shaft[axis=x]', 'clutch[facing=east]', 'shaft[axis=x]'))
E('speed_controller', 1, 'Muda a velocidade, de 0,25 a 3,36 vezes. Agachado troca a marcha; a força do redstone também escolhe. Num veículo, vira uma caixa de 5 marchas.', 'Changes speed, from 0.25 to 3.36 times. Sneak to change gear; redstone strength also picks one. In a vehicle it becomes a 5-speed gearbox.', host=line('shaft[axis=x]', 'speed_controller[facing=east]', 'shaft[axis=x]'))
E('press', 1, 'Achata metal: lingote de ferro ou de cobre vira chapa. Recebe o eixo por trás. Clique com o lingote; com a mão vazia, pega a chapa.', 'Flattens metal: an iron or copper ingot becomes a plate. Takes the shaft from behind. Click with the ingot; with an empty hand, take the plate.', host={(0, 0, 0): 'press[facing=east]'}, spin=True)
E('crusher', 1, 'Esmaga pedra e blocos de jazida: pedregulho vira cascalho, uma jazida de ferro dá 24 ferros brutos. Eixo por trás.', 'Crushes stone and lode blocks: cobblestone becomes gravel, an iron lode gives 24 raw iron. Shaft from behind.', host={(0, 0, 0): 'crusher[facing=east]'}, spin=True, ex=[made_in('crusher', 'Como toda máquina de processamento, recebe a rotação por trás. Funis também abastecem e esvaziam.', 'Like every processing machine, it takes rotation from behind. Hoppers also feed and empty it.')])
E('grinder', 1, 'Reduz a pó: minério bruto vira pó, 25% a mais em média; carvão vira pó de carvão; cascalho vira areia.', 'Grinds to dust: raw ore becomes dust, 25% more on average; coal becomes coal dust; gravel becomes sand.', host={(0, 0, 0): 'grinder[facing=east]'}, spin=True, ex=[made_in('grinder', 'Ligue-o a um motor por eixos, de costas para ele. O pó de ferro vira lingote na fornalha.', 'Link it to an engine with shafts, back facing it. Iron dust becomes an ingot in a furnace.')])
E('shredder', 1, 'Corta madeira, lã e folhas: 1 tora vira 8 serragens; 1 lã vira 3 ou 4 linhas.', 'Shreds wood, wool and leaves: 1 log becomes 8 sawdust; 1 wool becomes 3 or 4 string.', host={(0, 0, 0): 'shredder[facing=east]'}, spin=True, ex=[made_in('shredder', 'A serragem vira briquete no compactador, um bom combustível.', 'Sawdust becomes briquettes in the compactor, a good fuel.')])
E('mixer', 1, 'Mistura ingredientes: concreto em pó; borracha (4 algas secas e 1 pó de carvão); óleo hidráulico (8 sementes e 1 pó de carvão).', 'Mixes ingredients: concrete powder; rubber (4 dried kelp and 1 coal dust); hydraulic oil (8 seeds and 1 coal dust).', host={(0, 0, 0): 'mixer[facing=east]'}, spin=True, ex=[made_in('mixer', 'Clique com cada ingrediente. Com a mão vazia, pega o que ficou pronto.', 'Click with each ingredient. With an empty hand, take the result.')])
E('separator', 1, 'Peneira: cascalho pode dar sílex e pepita de ferro; areia das almas pode dar quartzo.', 'Sifts: gravel can give flint and iron nuggets; soul sand can give quartz.', host={(0, 0, 0): 'separator[facing=east]'}, spin=True, ex=[made_in('separator', 'Recebe o eixo por trás, como as outras máquinas.', 'Takes the shaft from behind, like the other machines.')])
E('compactor', 1, 'Aperta pós e farelos: 8 serragens viram 1 briquete; 4 areias viram 1 arenito.', 'Presses dust and scraps: 8 sawdust become 1 briquette; 4 sand become 1 sandstone.', host={(0, 0, 0): 'compactor[facing=east]'}, spin=True, ex=[made_in('compactor', 'Ligue-o por eixos a um motor, de costas para ele.', 'Link it to an engine with shafts, back facing it.')])
E('iron_plate', 1, 'Chapa de ferro: vai em quase todas as máquinas. Sai da prensa ou do molde de chapa.', 'Iron plate: goes into almost every machine. Made by the press or the plate mold.', host={(0, 0, 0): 'press[facing=east]'}, spin=True)
E('copper_plate', 1, 'Chapa de cobre: fio, radiador, baterias e máquinas. Sai da prensa ou do molde de chapa.', 'Copper plate: wire, radiators, batteries and machines. Made by the press or the plate mold.', host={(0, 0, 0): 'press[facing=east]'}, spin=True)
E('iron_dust', 1, 'Pó de ferro: na fornalha vira lingote, rendendo 25% a mais que o minério. Sai do moedor.', 'Iron dust: smelts into an ingot, yielding 25% more than ore. Made by the grinder.', host={(0, 0, 0): 'grinder[facing=east]'}, spin=True)
E('copper_dust', 1, 'Pó de cobre: na fornalha vira lingote. Sai do moedor.', 'Copper dust: smelts into an ingot. Made by the grinder.', host={(0, 0, 0): 'grinder[facing=east]'}, spin=True)
E('coal_dust', 1, 'Pó de carvão: junto com o ferro faz aço na fundição, e entra na borracha e no óleo. Sai do moedor.', 'Coal dust: with iron it makes steel in the foundry, and goes into rubber and oil. Made by the grinder.', host={(0, 0, 0): 'grinder[facing=east]'}, spin=True)
E('sawdust', 1, 'Serragem: vira briquete no compactador. Sai do triturador ou da serra.', 'Sawdust: becomes briquettes in the compactor. Made by the shredder or the saw.', host={(0, 0, 0): 'shredder[facing=east]'}, spin=True)
E('fuel_briquette', 1, 'Briquete: combustível para motores, caldeiras e fundição. Sai do compactador.', 'Briquette: fuel for engines, boilers and the foundry. Made by the compactor.', host={(0, 0, 0): 'compactor[facing=east]'}, spin=True)
E('rubber', 1, 'Borracha: pneus, mangueiras e esteiras de borracha. Na bigorna, conserta pneu gasto. Sai do misturador: 4 algas secas e 1 pó de carvão.', 'Rubber: tires, hoses and rubber tracks. On an anvil it repairs worn tires. Made in the mixer: 4 dried kelp and 1 coal dust.', host={(0, 0, 0): 'mixer[facing=east]'}, spin=True)
E('strong_glue', 1, 'Junta blocos para o núcleo de física, o mancal, o pistão e os veículos. Clique em dois cantos de uma caixa, até 64 blocos. Agachado, tira a cola. Dura 128 usos.', 'Glues blocks for the physics core, the bearing, the piston and vehicles. Click two corners of a box, up to 64 blocks. Sneak to remove glue. Lasts 128 uses.', host={(0, 0, 0): 'physics_core', (1, 0, 0): 'minecraft:oak_planks', (0, 1, 0): 'minecraft:oak_planks'})
E('physics_core', 1, 'Solta no mundo tudo que estiver colado nele: cai, bate e rola. Clique de mão vazia ou dê redstone; outro clique devolve os blocos ao lugar.', 'Releases everything glued to it into the world: it falls, bumps and rolls. Click with an empty hand or give it redstone; another click puts the blocks back.')
E('swivel_bearing', 1, 'Gira o que estiver colado na frente: portas, moinhos, pontes. Eixo por trás. Clique prende; agachado escolhe um quarto, meia volta ou sem parar; redstone inverte.', 'Turns what is glued in front of it: doors, mills, bridges. Shaft from behind. Click to attach; sneak to choose a quarter, half turn or nonstop; redstone reverses.')
E('screw_piston', 1, 'Empurra e puxa até 8 blocos: elevadores, portões. Eixo por trás. Clique prende; agachado muda o alcance; redstone inverte.', 'Pushes and pulls up to 8 blocks: lifts, gates. Shaft from behind. Click to attach; sneak to change the reach; redstone reverses.')
E('container', 1, 'Guarda 54 pilhas. Abre como um baú duplo e, quebrado, leva tudo junto. Num veículo, pesa o que leva.', 'Holds 54 stacks. Opens like a double chest and keeps its contents when broken. In a vehicle, it weighs what it carries.')
E('storage_bin', 1, 'Guarda 64 pilhas de um item só. Clique com o item para guardar; mão vazia tira uma pilha.', 'Holds 64 stacks of a single item. Click with the item to store it; an empty hand takes a stack.')

# ===================================================== 2: metalurgia e usinagem
E('foundry', 2, 'Derrete metal e faz ligas. Ponha carvão como combustível e depois o metal. Para aço: 1 pó de carvão antes de 8 ferros, acima de 1538 °C. Liga vermelha: 1 cobre e 1 redstone.', 'Melts metal and makes alloys. Add coal as fuel, then the metal. For steel: 1 coal dust before 8 iron, above 1538 °C. Red alloy: 1 copper and 1 redstone.', host={(0, 0, 0): 'foundry[facing=south,lit=true]'})
E('casting_table', 2, 'Dá forma ao metal derretido. Encoste-a na frente da fundição e ponha um molde, que não se gasta. Água encostada esfria mais depressa.', 'Shapes molten metal. Put it against the front of the foundry with a mold, which is not used up. Water next to it cools faster.', host={(0, 0, 0): 'casting_table[facing=south]'})
E('ingot_mold', 2, 'Molde de lingote: na mesa de moldagem, o metal sai em lingotes. Não se gasta.', 'Ingot mold: on the casting table, metal comes out as ingots. Not used up.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('plate_mold', 2, 'Molde de chapa: o metal sai em chapas, como a de aço.', 'Plate mold: metal comes out as plates, like steel plate.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('gear_mold', 2, 'Molde de engrenagem: 2 lingotes de metal viram uma engrenagem de ferro ou de aço.', 'Gear mold: 2 ingots of metal become an iron or steel gear.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('engine_mold', 2, 'Molde de bloco de motor: com 8 lingotes de aço, sai o bloco do motor montado por peças.', 'Engine block mold: with 8 steel ingots, it casts the block of the engine built from parts.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('v_engine_mold', 2, 'Molde de motor em V: com 14 lingotes de aço, sai o bloco do motor em V.', 'V engine mold: with 14 steel ingots, it casts the V engine block.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('industrial_engine_mold', 2, 'Molde de motor industrial: com 17 lingotes de aço, sai o bloco do motor industrial.', 'Industrial engine mold: with 17 steel ingots, it casts the industrial engine block.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('iron_gear', 2, 'Engrenagem de ferro: esteiras de itens e transmissões. Molde de engrenagem e 2 lingotes de ferro.', 'Iron gear: conveyors and transmissions. Gear mold and 2 iron ingots.', host={(0, 0, 0): 'casting_table[facing=south]'})
E('steel_ingot', 2, 'Lingote de aço: hastes, ferramentas, motores. Fundição com ferro e pó de carvão, e molde de lingote.', 'Steel ingot: rods, tools, engines. Foundry with iron and coal dust, and the ingot mold.', host={(0, 0, 0): 'foundry[facing=south,lit=true]', (0, 0, 1): 'casting_table[facing=south]'})
E('steel_plate', 2, 'Chapa de aço: máquinas, motores e veículos. Molde de chapa com aço derretido.', 'Steel plate: machines, engines and vehicles. Plate mold with molten steel.', host={(0, 0, 0): 'casting_table[facing=south]'})
E('steel_gear', 2, 'Engrenagem de aço: motores e usinagem. Molde de engrenagem e 2 lingotes de aço.', 'Steel gear: engines and machining. Gear mold and 2 steel ingots.', host={(0, 0, 0): 'casting_table[facing=south]'})
E('red_alloy_ingot', 2, 'Lingote de liga vermelha: vai no módulo lógico. Fundição com 1 cobre e 1 redstone.', 'Red alloy ingot: goes into the logic module. Foundry with 1 copper and 1 redstone.', host={(0, 0, 0): 'foundry[facing=south,lit=true]'})
E('heat_treater', 2, 'Endurece o aço: lingote de aço vira aço temperado. Ponha o lingote e combustível, com água encostada para temperar.', 'Hardens steel: a steel ingot becomes hardened steel. Add the ingot and fuel, with water next to it to quench.', host={(0, 0, 0): 'heat_treater[facing=south,lit=true]', (1, 0, 0): 'minecraft:water'})
E('hardened_steel_ingot', 2, 'Aço temperado: ferramentas que cortam aço, pás de turbina, chassi reforçado. Sai do forno de tratamento.', 'Hardened steel: tools that cut steel, turbine blades, reinforced chassis. Made in the heat treater.', host={(0, 0, 0): 'heat_treater[facing=south,lit=true]'})
E('saw', 2, 'Corta madeira e chapa: 6 tábuas por tora, 3 fios de cobre por chapa. Precisa de uma ferramenta de corte e do eixo por trás. Agachado escolhe a peça.', 'Cuts wood and plate: 6 planks per log, 3 copper wires per plate. Needs a cutting tool and the shaft from behind. Sneak to choose the part.', host={(0, 0, 0): 'saw[facing=east]'}, spin=True, ex=[made_in('saw', 'Clique com a ferramenta de corte e depois com o material. Ela se gasta com o uso.', 'Click with the cutting tool, then with the material. It wears with use.')])
E('lathe', 2, 'Faz peças redondas: haste de aço, anel de rolamento, virabrequim e pistões. Precisa de ferramenta de corte; agachado escolhe a peça.', 'Makes round parts: steel rod, bearing ring, crankshaft and pistons. Needs a cutting tool; sneak to choose the part.', host={(0, 0, 0): 'lathe[facing=east]'}, spin=True, ex=[made_in('lathe', 'Eixo por trás, ferramenta e material na frente. O acabamento depende da ferramenta.', 'Shaft from behind, tool and material in front. The finish depends on the tool.')])
E('drill', 2, 'Fura metal: bico e corpo de válvula. Precisa de ferramenta de corte; agachado escolhe a peça.', 'Drills metal: nozzle and valve body. Needs a cutting tool; sneak to choose the part.', host={(0, 0, 0): 'drill[facing=east]'}, spin=True, ex=[made_in('drill', 'Ligue-a ao motor por eixos, de costas para ele.', 'Link it to the engine with shafts, back facing it.')])
E('mill', 2, 'Corta com precisão: engrenagem de precisão e pá de turbina. Precisa de ferramenta de corte; agachado escolhe a peça.', 'Precision cutting: precision gear and turbine blade. Needs a cutting tool; sneak to choose the part.', host={(0, 0, 0): 'mill[facing=east]'}, spin=True, ex=[made_in('mill', 'A fresadora pede mais força que as outras: use um motor maior ou o vapor.', 'The mill needs more power than the others: use a bigger engine or steam.')])
E('assembler', 2, 'Junta peças sem ferramenta: rolamentos, válvulas, bobinas, radiadores, motores e quase todas as peças de veículo. Agachado escolhe; clicar com a peça pronta escolhe direto.', 'Joins parts with no tool: bearings, valves, coils, radiators, engines and almost every vehicle part. Sneak to choose; clicking with the finished part picks it directly.', host={(0, 0, 0): 'assembler[facing=east]'}, spin=True, ex=[made_in('assembler', 'Use /mechanica recipe com o item na mão para ver o que ela pede.', 'Use /mechanica recipe holding the item to see what it needs.')])
E('steel_tool_bit', 2, 'Ferramenta de corte de aço: corta madeira, cobre e ferro. Clique na serra, torno, furadeira ou fresadora. Se gasta.', 'Steel cutting tool: cuts wood, copper and iron. Click it into the saw, lathe, drill or mill. Wears out.', host={(0, 0, 0): 'lathe[facing=east]'}, spin=True)
E('hardened_tool_bit', 2, 'Ferramenta de aço temperado: corta também aço.', 'Hardened steel tool: also cuts steel.', host={(0, 0, 0): 'lathe[facing=east]'}, spin=True)
E('diamond_tool_bit', 2, 'Ferramenta de diamante: corta até aço temperado, com o melhor acabamento, e dura mais.', 'Diamond tool: cuts even hardened steel, with the best finish, and lasts longer.', host={(0, 0, 0): 'mill[facing=east]'}, spin=True)
E('steel_rod', 2, 'Haste de aço: veículos, rolamentos, pistão. Também desentorta um chassi torto. Sai do torno.', 'Steel rod: vehicles, bearings, piston. Also straightens a bent chassis. Made on the lathe.', host={(0, 0, 0): 'lathe[facing=east]'}, spin=True)
E('bearing_ring', 2, 'Anel de rolamento: vira rolamento na montadora. Sai do torno.', 'Bearing ring: becomes a bearing in the assembler. Made on the lathe.', host={(0, 0, 0): 'lathe[facing=east]'}, spin=True)
E('bearing', 2, 'Rolamento: motores, rodas, bombas, mancal. Sai da montadora.', 'Bearing: engines, wheels, pumps, bearings. Made in the assembler.', host={(0, 0, 0): 'assembler[facing=east]'}, spin=True)
E('valve_body', 2, 'Corpo de válvula: vira válvula na montadora. Sai da furadeira.', 'Valve body: becomes a valve in the assembler. Made on the drill.', host={(0, 0, 0): 'drill[facing=east]'}, spin=True)
E('valve', 2, 'Válvula: motores, caldeira, reservatórios e peças hidráulicas. Sai da montadora.', 'Valve: engines, boilers, tanks and hydraulic parts. Made in the assembler.', host={(0, 0, 0): 'assembler[facing=east]'}, spin=True)
E('nozzle', 2, 'Bico: canos e módulo queimador. Sai da furadeira.', 'Nozzle: pipes and burner module. Made on the drill.', host={(0, 0, 0): 'drill[facing=east]'}, spin=True)
E('precision_gear', 2, 'Engrenagem de precisão: máquinas grandes e jatos. Sai da fresadora.', 'Precision gear: large machines and jets. Made on the mill.', host={(0, 0, 0): 'mill[facing=east]'}, spin=True)
E('turbine_blade', 2, 'Pá de turbina: módulo de turbina e motores a jato. Sai da fresadora.', 'Turbine blade: turbine module and jet engines. Made on the mill.', host={(0, 0, 0): 'mill[facing=east]'}, spin=True)
E('copper_wire', 2, 'Fio de cobre: cabos, sensores, bobina. Também conserta a caixa de fusível. Sai da serra.', 'Copper wire: cables, sensors, coils. Also repairs the fuse box. Made on the saw.', host={(0, 0, 0): 'saw[facing=east]'}, spin=True)
E('copper_coil', 2, 'Bobina de cobre: gerador, motor elétrico, transformador. Sai da montadora.', 'Copper coil: generator, electric motor, transformer. Made in the assembler.', host={(0, 0, 0): 'assembler[facing=east]'}, spin=True)
E('radiator', 2, 'Radiador: condensador e módulo de resfriamento. Sai da montadora.', 'Radiator: condenser and cooling module. Made in the assembler.', host={(0, 0, 0): 'assembler[facing=east]'}, spin=True)
E('machine_frame', 2, 'Estrutura de máquina: máquinas grandes e automação avançada. Sai da montadora.', 'Machine frame: large machines and advanced automation. Made in the assembler.', host={(0, 0, 0): 'assembler[facing=east]'}, spin=True)
E('engine_core', 2, 'Centro de um motor grande, a partir de 31 kW. Encoste 2 estruturas, 1 queimador, 1 turbina e 1 mancal, em qualquer formato. Clique nele e ele diz o que falta. Eixo por trás.', 'Heart of a large engine, from 31 kW. Attach 2 casings, 1 burner, 1 turbine and 1 bearing, in any shape. Click it and it says what is missing. Shaft from behind.')
E('processor_core', 2, 'Centro de uma máquina de processamento grande. Precisa de 2 estruturas, 1 acionamento e 1 mancal. Clique com um britador ou outra máquina para escolher o que ela faz.', 'Heart of a large processing machine. Needs 2 casings, 1 drive and 1 bearing. Click it with a crusher or another machine to choose what it does.')
E('casing_module', 2, 'Módulo de estrutura: sustenta 3 outros módulos. Encoste no núcleo ou noutra estrutura.', 'Casing module: holds up to 3 other modules. Attach it to a core or another casing.')
E('burner_module', 2, 'Módulo queimador: queima 100 kW de combustível no motor grande.', 'Burner module: burns 100 kW of fuel in a large engine.')
E('turbine_module', 2, 'Módulo de turbina: dá até 40 kW ao eixo do motor grande.', 'Turbine module: gives up to 40 kW to the large engine shaft.')
E('cooling_module', 2, 'Módulo de resfriamento: evita que o núcleo superaqueça. Vale nos dois núcleos.', 'Cooling module: keeps the core from overheating. Works on both cores.')
E('bearing_module', 2, 'Módulo de mancal: aguenta 3000 N·m de torque. Vale nos dois núcleos.', 'Bearing module: holds 3000 N·m of torque. Works on both cores.')
E('drive_module', 2, 'Módulo de acionamento: multiplica o ritmo da máquina de processamento grande.', 'Drive module: multiplies the speed of a large processing machine.')

# ===================================================== 3: energia
E('fluid_pipe', 3, 'Leva água, lava e outros líquidos. Liga-se sozinho. Sem bomba, o líquido só desce.', 'Carries water, lava and other liquids. Connects by itself. Without a pump, liquid only goes down.')
E('fluid_pump', 3, 'Empurra o líquido, também para cima, e puxa água ou lava do mundo. O eixo entra por um dos quatro lados.', 'Pushes liquid, upward too, and pulls water or lava from the world. The shaft enters from one of four sides.')
E('fluid_valve', 3, 'Fecha a passagem do cano. Clique abre e fecha; redstone fecha aos poucos.', 'Closes the pipe. Click to open and close; redstone closes it gradually.')
E('storage_tank', 3, 'Guarda 16 baldes. Clique com o balde. Quebrado, leva o líquido. Num veículo, pesa o que leva.', 'Holds 16 buckets. Click with a bucket. Keeps the liquid when broken. In a vehicle, it weighs what it holds.')
E('boiler', 3, 'Faz vapor. Encha com água e ponha carvão; leva cerca de um minuto e meio para chegar à pressão.', 'Makes steam. Fill it with water and add coal; it takes about a minute and a half to reach pressure.')
E('steam_pipe', 3, 'Leva o vapor, de cima da caldeira até cima da turbina.', 'Carries steam, from the top of the boiler to the top of the turbine.')
E('steam_turbine', 3, 'Transforma vapor em rotação, até uns 49 kW. O eixo sai por trás; agachado, liga e desliga.', 'Turns steam into rotation, up to about 49 kW. The shaft comes out of the back; sneak to switch on and off.')
E('condenser', 3, 'Devolve a água para a caldeira e aumenta a potência. Ponha embaixo da turbina, com água encostada.', 'Returns water to the boiler and raises power. Put it under the turbine, with water next to it.')
E('generator', 3, 'Transforma rotação em eletricidade. O eixo entra por trás; os outros lados ligam aos cabos. O clique mostra quanto ele rende.', 'Turns rotation into electricity. The shaft enters from behind; the other sides connect to cables. A click shows its output.')
E('electric_cable', 3, 'Leva a energia, a 120 V. Liga-se sozinho. Pulsos de luz mostram a corrente; vermelho quer dizer perto de derreter (150 A).', 'Carries power, at 120 V. Connects by itself. Light pulses show the current; red means close to melting (150 A).', host=line('electric_cable[down=false,east=true,north=false,south=false,up=false,west=false]', 'electric_cable[down=false,east=true,north=false,south=false,up=false,west=true]', 'electric_cable[down=false,east=false,north=false,south=false,up=false,west=true]'))
E('electric_motor', 3, 'Transforma eletricidade em rotação, até 17 kW. Eixo atrás; agachado liga e desliga; redstone desliga.', 'Turns electricity into rotation, up to 17 kW. Shaft behind; sneak to switch on and off; redstone stops it.')
E('motor_housing', 3, 'Motor elétrico montado por peças: 30 kW, e 60 kW num veículo. Clique com rolamentos, estator, rotor e controlador. O eixo sai só por trás.', 'Electric motor built from parts: 30 kW, and 60 kW in a vehicle. Click it with bearings, stator, rotor and controller. The shaft only comes out of the back.', host={(0, 0, 0): 'motor_housing[facing=east,parts=4,rotor=magnet]'}, spin=True)
E('industrial_motor_housing', 3, 'O motor elétrico industrial: 120 kW, e 240 kW num veículo. Monta-se como o comum, com mais peças.', 'The industrial electric motor: 120 kW, and 240 kW in a vehicle. Built like the common one, with more parts.', host={(0, 0, 0): 'industrial_motor_housing[facing=east,parts=4,rotor=magnet]'}, spin=True)
E('magnet', 3, 'Ímã: vai no rotor de ímãs.', 'Magnet: goes into the magnet rotor.', host={(0, 0, 0): 'motor_housing[facing=east,parts=4,rotor=magnet]'}, spin=True)
E('stator', 3, 'Estator: as bobinas que ficam paradas no motor elétrico por peças.', 'Stator: the coils that stay still in the electric motor built from parts.', host={(0, 0, 0): 'motor_housing[facing=east,parts=4,rotor=copper]'}, spin=True)
E('copper_rotor', 3, 'Rotor de cobre: barato, aproveita 88% da energia.', 'Copper rotor: cheap, uses 88% of the energy.', host={(0, 0, 0): 'motor_housing[facing=east,parts=4,rotor=copper]'}, spin=True)
E('magnet_rotor', 3, 'Rotor de ímãs: aproveita 95% da energia e arranca com o dobro da força.', 'Magnet rotor: uses 95% of the energy and starts with twice the force.', host={(0, 0, 0): 'motor_housing[facing=east,parts=4,rotor=magnet]'}, spin=True)
E('motor_controller', 3, 'Controlador de motor: a última peça do motor elétrico por peças.', 'Motor controller: the last part of the electric motor built from parts.', host={(0, 0, 0): 'motor_housing[facing=east,parts=4,rotor=magnet]'}, spin=True)
E('basic_battery', 3, 'Guarda 1 MJ e entrega até 2 kW. Colocada como um pistão, só carrega e entrega por um cabo preso no encaixe de cobre. Quebrada, guarda a carga.', 'Stores 1 MJ and delivers up to 2 kW. Placed like a piston, it only charges and delivers through a cable on its copper terminal. Keeps its charge when broken.', host={(0, 0, 0): 'basic_battery[terminals=up,charge=4,light=charging]'})
E('advanced_battery', 3, 'Guarda 5 MJ e entrega até 8 kW. Igual à básica.', 'Stores 5 MJ and delivers up to 8 kW. Like the basic one.', host={(0, 0, 0): 'advanced_battery[terminals=up,charge=4,light=charging]'})
E('industrial_battery', 3, 'Guarda 20 MJ e entrega até 25 kW. Num veículo, duas movem bem um carro elétrico.', 'Stores 20 MJ and delivers up to 25 kW. In a vehicle, two move an electric car well.', host={(0, 0, 0): 'industrial_battery[terminals=up,charge=4,light=charging]'})
E('transformer', 3, 'Sobe para 480 V ou desce para 120 V, para levar energia longe sem derreter cabos. Agachado troca o sentido.', 'Steps up to 480 V or down to 120 V, to carry power far without melting cables. Sneak to change direction.')
E('circuit_breaker', 3, 'Desliga a rede acima de 120 A. Clique liga e desliga; redstone desliga. Serve de chave geral num veículo.', 'Cuts the grid above 120 A. Click to switch on and off; redstone switches it off. Works as a master switch in a vehicle.')
E('fuse_box', 3, 'Queima acima de 60 A, protegendo o resto. Conserte com um fio de cobre.', 'Blows above 60 A, protecting the rest. Repair it with copper wire.')
E('electric_lamp', 3, 'Ilumina; o brilho segue a tensão. Encoste num cabo. Gasta 100 W.', 'Gives light; brightness follows the voltage. Put it against a cable. Uses 100 W.', host={(0, 0, 0): 'electric_lamp[level=15]'})
E('electric_heater', 3, 'Esquenta caldeira, fundição e forno sem carvão, até 30 kW. Encoste na máquina e use um transformador perto, para não derreter o cabo.', 'Heats a boiler, foundry or furnace without coal, up to 30 kW. Put it against the machine and use a transformer nearby so the cable does not melt.')
E('heat_conductor', 3, 'Leva calor de um bloco a outro. Ponha entre o aquecedor e a máquina.', 'Carries heat from one block to another. Put it between the heater and the machine.')

# ===================================================== 4: automacao, transporte e entregas
E('conveyor', 4, 'Leva itens até o próximo bloco ou baú. Aponta para onde você olha ao colocar. Encoste um eixo: esteiras encostadas passam a rotação umas às outras.', 'Carries items to the next block or chest. Points where you look when placing it. Touch it with a shaft: conveyors pass rotation to each other.', host=line('conveyor[facing=east]', 'conveyor[facing=east]', 'conveyor[facing=east]', 'minecraft:chest[facing=west]'), spin=True)
E('item_elevator', 4, 'Sobe itens. Empilhe quantos quiser; entrega na frente, no topo. Precisa de eixo.', 'Lifts items. Stack as many as you want; delivers at the front, at the top. Needs a shaft.', host={(0, y, 0): 'item_elevator[facing=east]' for y in range(3)}, spin=True)
E('item_chute', 4, 'Desce itens, sem eixo. Ponha uma embaixo da outra.', 'Drops items down, no shaft needed. Put one under the other.', host={(0, y, 0): 'item_chute' for y in range(3)})
E('sorter', 4, 'Separa: o que está no filtro segue em frente, o resto sai pelos lados. Clique com até 9 itens para montar o filtro.', 'Sorts: what is in the filter goes straight on, the rest leaves at the sides. Click with up to 9 items to set the filter.', host=line('conveyor[facing=east]', 'sorter[facing=east]', 'conveyor[facing=east]'), spin=True)
E('splitter', 4, 'Divide os itens entre a frente e os lados. Ponha no meio da esteira.', 'Splits items between the front and the sides. Put it in the middle of a conveyor.', host=line('conveyor[facing=east]', 'splitter[facing=east]', 'conveyor[facing=east]'), spin=True)
E('item_loader', 4, 'Tira itens de um baú e põe na esteira ou na máquina. Prenda no baú; precisa de eixo; redstone pausa.', 'Takes items from a chest and puts them on a conveyor or into a machine. Attach it to the chest; needs a shaft; redstone pauses it.')
E('dispatcher', 4, 'Manda do armazém o que os postos de abastecimento pedem. Prenda no armazém, com uma esteira na frente e eixo.', 'Sends from the warehouse what the supply posts ask for. Attach it to the warehouse, with a conveyor in front and a shaft.')
E('supply_post', 4, 'Mantém o estoque de uma máquina. Prenda nela e clique com os itens que ela usa.', 'Keeps a machine stocked. Attach it and click it with the items the machine uses.')
E('warehouse', 4, 'Junta até 64 contêineres, caixas e baús encostados num estoque só. Agachado organiza.', 'Joins up to 64 touching containers, bins and chests into one stock. Sneak to sort.')
E('sensor', 4, 'Mede rotação, temperatura, itens, nível e mais, e dá sinal de redstone. Agache para prender numa máquina; agachado troca o que mede; pó de redstone usa a leitura atual como limite.', 'Measures speed, temperature, items, level and more, and gives a redstone signal. Sneak to attach it to a machine; sneak to change what it reads; redstone dust sets the current reading as the threshold.')
E('machine_controller', 4, 'O acionador liga e desliga a máquina por redstone, ou regula um motor. Prenda na máquina; agachado troca entre interruptor, ritmo e regulador.', 'The actuator switches a machine by redstone, or regulates an engine. Attach it to the machine; sneak to switch between switch, rate and governor.')
E('logic_module', 4, 'Decide com redstone: E, OU, atraso, memória, sequência. Ponha no chão como um repetidor; agachado troca a função.', 'Decides with redstone: AND, OR, delay, memory, sequence. Place it on the ground like a repeater; sneak to change the function.')
E('controller', 4, 'Roda um programa escrito por você. Escreva num livro e pena, por exemplo "se norte entao leste = 15", e clique no bloco com ele.', 'Runs a program you write. Write in a book and quill, for example "se norte entao leste = 15", and click the block with it.')
E('monitor', 4, 'Mostra leituras, gráfico e problemas de uma máquina. Prenda nela e clique com a mão vazia para abrir a tela.', 'Shows readings, a chart and problems of a machine. Attach it and click with an empty hand to open the screen.')
E('production_desk', 4, 'Mostra gargalos, estoque e máquinas paradas em volta. Mão vazia abre a tela; agachado muda o alcance, de 8 a 32 blocos.', 'Shows bottlenecks, stock and idle machines around it. Empty hand opens the screen; sneak to change the range, from 8 to 32 blocks.')
E('contract_board', 4, 'Mostra pedidos de vilas e de minério, e a jazida mais próxima. Clique para abrir; até 3 pedidos por pessoa. Entregas não pagam: fazem os próximos pedidos crescerem.', 'Shows village and ore orders, and the nearest lode. Click to open; up to 3 orders per person. Deliveries do not pay: they make the next orders grow.', host={(0, 0, 0): 'contract_board[facing=south]'})
E('waybill', 4, 'Guia de transporte: com os itens do pedido na mochila, clique com ela a pelo menos 300 blocos da vila. Ela vira o caixote do pedido.', 'Waybill: with the order items in your pack, use it at least 300 blocks from the village. It turns into the order crate.', host={(0, 0, 0): 'freight_crate[load=1]'})
E('freight_crate', 4, 'A carga do pedido, de 300 a 2600 kg. Encoste no veículo antes de montar e leve à vila; lá, clique num aldeão com ele.', 'The order cargo, from 300 to 2600 kg. Put it against your vehicle before assembling and take it to the village; there, click a villager with it.', host={(0, 0, 0): 'freight_crate[load=2]'})
E('coal_lode', 4, 'Minério de carvão concentrado, 500 kg. Leve num veículo; no britador dá 36 carvões.', 'Concentrated coal ore, 500 kg. Carry it by vehicle; the crusher gives 36 coal.')
E('copper_lode', 4, 'Minério de cobre concentrado, 500 kg. No britador dá 48 cobres brutos.', 'Concentrated copper ore, 500 kg. The crusher gives 48 raw copper.')
E('iron_lode', 4, 'Minério de ferro concentrado, 500 kg. No britador dá 24 ferros brutos.', 'Concentrated iron ore, 500 kg. The crusher gives 24 raw iron.')

# ===================================================== 5: primeiros veiculos e motores
E('cockpit', 5, 'Monta o veículo e o pilota. Precisa de um assento a até 2 blocos. Clique com a mão vazia para montar e sentar; G desmonta.', 'Assembles the vehicle and drives it. Needs a seat within 2 blocks. Click with an empty hand to assemble and sit; G takes it apart.', host={(0, 0, 0): 'cockpit[facing=north]', (0, 0, 1): 'vehicle_seat[facing=south]'})
E('vehicle_seat', 5, 'Lugar do piloto e dos passageiros. Olha para onde você olha ao colocar. Assentos a mais levam carona.', 'Seat for the pilot and passengers. Faces where you look when placing it. Extra seats carry passengers.', host={(0, 0, 0): 'vehicle_seat[facing=south]'})
E('vehicle_frame', 5, 'Chassi leve, 25 kg por bloco: liga as peças do veículo. Num vão de 5 blocos, uma fileira segura 28 t.', 'Light chassis, 25 kg per block: links the vehicle parts. Over a 5-block span, one row holds 28 t.')
E('vehicle_wheel', 5, 'A roda: o eixo entra pelo lado de dentro. Agachado troca o tamanho (1, 2 ou 3 blocos) ou tira o pneu; em pé troca a mola. Aceita 15 pneus.', 'The wheel: the shaft enters from the inside. Sneak to change size (1, 2 or 3 blocks) or remove the tire; stand to change the spring. Takes 15 tires.', host={(0, 0, 0): wheel(0), (1, 0, 0): wheel(1), (3, 0, 0): wheel(2)}, spin=True)
E('steering_rod', 5, 'Leva os comandos do painel até as rodas, as asas móveis e o leme. Faça uma linha do painel até a peça; liga-se sozinha ao que encosta.', 'Carries the cockpit controls to the wheels, control surfaces and rudder. Make a line from the cockpit to the part; it joins what it touches.', host={(0, 1, 0): 'cockpit[facing=north]', (0, 0, 0): 'steering_rod', (-1, 0, 0): wheel(0, 'west'), (1, 0, 0): wheel(0, 'east')})
E('compact_engine', 5, 'Motor compacto: 100 kW, 60 kg, 128 carvões. O eixo sai pelas duas pontas. Clique com carvão, também montado; R dá a partida.', 'Compact engine: 100 kW, 60 kg, 128 coal. The shaft comes out of both ends. Click with coal, even assembled; R starts it.', host={(0, 0, 0): 'compact_engine[facing=north]'}, spin=True)
E('vehicle_engine', 5, 'Motor de veículo: 300 kW, 150 kg, 256 carvões. O eixo sai pelas duas pontas.', 'Vehicle engine: 300 kW, 150 kg, 256 coal. The shaft comes out of both ends.', host={(0, 0, 0): 'vehicle_engine[facing=north]'}, spin=True)
E('heavy_engine', 5, 'Motor pesado: 900 kW, 380 kg, 640 carvões. Gasta muito: use quando o veículo pede.', 'Heavy engine: 900 kW, 380 kg, 640 coal. It burns a lot: use it when the vehicle needs it.', host={(0, 0, 0): 'heavy_engine[facing=north]'}, spin=True)
E('engine_block', 5, 'Motor montado por peças: 120 kW num veículo, 40 kW parado no chão. Clique com virabrequim, 2 pistões, alimentador de carvão e magneto, nessa ordem.', 'Engine built from parts: 120 kW in a vehicle, 40 kW standing on the ground. Click it with crankshaft, 2 pistons, coal feeder and magneto, in that order.', host={(0, 0, 0): 'engine_block[facing=north,parts=6]'}, spin=True)
E('v_engine_block', 5, 'Motor em V: 400 kW num veículo, 130 kW no chão. Pede virabrequim reforçado, 4 pistões, bomba de água, alimentador e magneto, e 2 radiadores.', 'V engine: 400 kW in a vehicle, 130 kW on the ground. Needs a heavy crankshaft, 4 pistons, water pump, feeder and magneto, and 2 radiators.', host={(0, 0, 0): 'v_engine_block[facing=north,parts=6]'}, spin=True)
E('industrial_engine_block', 5, 'Motor industrial: 1200 kW num veículo, 400 kW no chão. Pede peças reforçadas, turbocompressor e 2 radiadores industriais.', 'Industrial engine: 1200 kW in a vehicle, 400 kW on the ground. Needs reinforced parts, a turbocharger and 2 industrial radiators.', host={(0, 0, 0): 'industrial_engine_block[facing=north,parts=6]'}, spin=True)
E('crankshaft', 5, 'Virabrequim: a primeira peça do motor por peças. Sai do torno.', 'Crankshaft: the first part of the engine built from parts. Made on the lathe.', host={(0, 0, 0): 'engine_block[facing=north,parts=6]'}, spin=True)
E('engine_piston', 5, 'Pistão: vai no motor por peças e no em V. Se gasta com o trabalho; pistões novos revisam o motor.', 'Piston: goes into the engine built from parts and the V engine. Wears with work; new pistons overhaul the engine.', host={(0, 0, 0): 'engine_block[facing=north,parts=6]'}, spin=True)
E('fuel_feeder', 5, 'Alimentador de carvão: leva o combustível ao motor por peças.', 'Coal feeder: feeds fuel to the engine built from parts.', host={(0, 0, 0): 'engine_block[facing=north,parts=6]'}, spin=True)
E('igniter', 5, 'Magneto de ignição: a última peça do motor por peças.', 'Ignition magneto: the last part of the engine built from parts.', host={(0, 0, 0): 'engine_block[facing=north,parts=6]'}, spin=True)
E('heavy_crankshaft', 5, 'Virabrequim reforçado: vai no motor em V e no industrial.', 'Heavy crankshaft: goes into the V and industrial engines.', host={(0, 0, 0): 'v_engine_block[facing=north,parts=6]'}, spin=True)
E('reinforced_piston', 5, 'Pistão reforçado: vai no motor industrial.', 'Reinforced piston: goes into the industrial engine.', host={(0, 0, 0): 'industrial_engine_block[facing=north,parts=6]'}, spin=True)
E('engine_water_pump', 5, 'Bomba de água de motor: vai no em V e no industrial, que esquentam.', 'Engine water pump: goes into the V and industrial engines, which run hot.', host={(0, 0, 0): 'v_engine_block[facing=north,parts=6]'}, spin=True)
E('turbocharger', 5, 'Turbocompressor: vai no motor industrial.', 'Turbocharger: goes into the industrial engine.', host={(0, 0, 0): 'industrial_engine_block[facing=north,parts=6]'}, spin=True)
E('engine_radiator', 5, 'Radiador de motor: encostado no motor por peças, ou num outro radiador, leva o calor. Acima de 110 °C o motor solta vapor e perde força.', 'Engine radiator: against an engine built from parts, or another radiator, it takes the heat away. Above 110 °C the engine steams and loses power.', host={(0, 0, 0): 'v_engine_block[facing=north,parts=6]', (1, 0, 0): 'engine_radiator[facing=east]', (-1, 0, 0): 'engine_radiator[facing=west]'})
E('industrial_radiator', 5, 'Radiador industrial: leva muito mais calor, para o motor industrial.', 'Industrial radiator: takes much more heat, for the industrial engine.', host={(0, 0, 0): 'industrial_engine_block[facing=north,parts=6]', (1, 0, 0): 'industrial_radiator[facing=east]', (-1, 0, 0): 'industrial_radiator[facing=west]'})
E('car_body', 5, 'Lataria: 10 kg, segura o veículo sem cola. Clique com um corante para pintar; a cor vai junto ao quebrar.', 'Body panel: 10 kg, holds the vehicle together without glue. Click with a dye to paint it; the color stays when broken.', host={(0, 0, 0): 'car_body[color=red,facing=north]', (1, 0, 0): 'car_body[color=blue,facing=north]', (2, 0, 0): 'car_body[color=yellow,facing=north]'})
E('car_slope', 5, 'Lataria inclinada: corta o vento, e o veículo anda mais rápido. Pinta-se com corante.', 'Sloped body panel: cuts the wind, so the vehicle goes faster. Paint it with dye.', host={(0, 0, 0): 'car_slope[color=red,facing=north]'})
E('windshield', 5, 'Para-brisa: vidro inclinado, com moldura pintável.', 'Windshield: sloped glass with a paintable frame.', host={(0, 0, 0): 'windshield[color=red,facing=north]'})
E('headlight', 5, 'Farol: ilumina o caminho. No chão, um clique acende; pilotando, J acende ou apaga todos.', 'Headlight: lights the way. On the ground, a click lights it; when driving, J switches all of them.', host={(0, 0, 0): 'headlight[facing=north,lit=true]'})
E('car_horn', 5, 'Buzina: clique no chão, ou N pilotando.', 'Horn: click it on the ground, or press N when driving.', host={(0, 0, 0): 'car_horn[facing=north]'})
E('car_trunk', 5, 'Porta-malas: um baú de 27 espaços que abre com um clique mesmo montado e andando.', 'Trunk: a 27-slot chest that opens with a click even assembled and moving.', host={(0, 0, 0): 'car_trunk[facing=north]'})
E('heavy_gearbox', 5, 'Caixa de marchas pesada: 7 marchas, e a primeira puxa 5,6 vezes. No caminho entre o motor e as rodas. V sobe, Z desce.', 'Heavy gearbox: 7 gears, and first pulls 5.6 times. Between the engine and the wheels. V shifts up, Z down.', host=line('shaft[axis=x]', 'heavy_gearbox[facing=east]', 'shaft[axis=x]'), spin=True)

# ===================================================== 6: engenharia veicular
TIRES = [('metal_tire', 3, 'Roda metálica: 8 t por roda, 60 km/h, quase não se gasta, mas escorrega.', 'Metal wheel: 8 t per wheel, 60 km/h, barely wears, but slips.'),
         ('solid_rubber_tire', 4, 'Borracha sólida: 7 t, 50 km/h, firme no chão de fábrica.', 'Solid rubber: 7 t, 50 km/h, firm on factory floors.'),
         ('reinforced_tire', 5, 'Industrial reforçada: 2 blocos, 16 t, a melhor na pedra.', 'Reinforced industrial: 2 blocks, 16 t, the best on stone.'),
         ('forklift_tire', 6, 'Empilhadeira: 9 t, 35 km/h, muito agarrada na estrada.', 'Forklift: 9 t, 35 km/h, very grippy on roads.'),
         ('road_tire', 7, 'Convencional: 1,5 t, 160 km/h, para carros de passeio.', 'Road tire: 1.5 t, 160 km/h, for passenger cars.'),
         ('sport_tire', 8, 'Esportivo: a maior aderência na estrada, 210 km/h, mas dura pouco.', 'Sport tire: the most road grip, 210 km/h, but short-lived.'),
         ('high_speed_tire', 9, 'Alta velocidade: até 320 km/h.', 'High-speed tire: up to 320 km/h.'),
         ('off_road_tire', 10, 'Off-road: 2 blocos, bom na terra, na lama e na areia.', 'Off-road: 2 blocks, good on dirt, mud and sand.'),
         ('farm_narrow_tire', 11, 'Agrícola estreito: 2 blocos, agarra na terra e na lama.', 'Narrow farm tire: 2 blocks, grips dirt and mud.'),
         ('farm_wide_tire', 12, 'Agrícola largo: o melhor na areia, afunda pouco.', 'Wide farm tire: the best on sand, sinks little.'),
         ('deep_tread_tire', 13, 'Tração profunda: 3 blocos, o melhor na terra e na lama.', 'Deep tread: 3 blocks, the best on dirt and mud.'),
         ('heavy_farm_tire', 14, 'Trator pesado: 3 blocos, 16 t, para tratores grandes.', 'Heavy tractor tire: 3 blocks, 16 t, for big tractors.'),
         ('quarry_tire', 15, 'Mineração: 3 blocos, 45 t por roda.', 'Quarry tire: 3 blocks, 45 t per wheel.'),
         ('armored_tire', 16, 'Mineração reforçado: 60 t, dura o dobro na pedra.', 'Armored quarry tire: 60 t, lasts twice as long on stone.'),
         ('extreme_tire', 17, 'Carga extrema: 4 blocos de altura e 110 t por roda.', 'Extreme load: 4 blocks tall and 110 t per wheel.')]
for i, (tid, idx, pt, en) in enumerate(TIRES):
    E(tid, 6, pt + ' Clique numa roda com ele, com o veículo desmontado; o pneu velho volta para a mochila. Borracha na bigorna conserta.', en + ' Click a wheel with it while the vehicle is not assembled; the old tire returns to your pack. Rubber on an anvil repairs it.', host={(0, 0, 0): wheel(idx)}, spin=True)
E('medium_chassis', 6, 'Chassi médio: 60 kg; num vão de 5 blocos, uma fileira segura 52 t. Acima do limite, entorta; uma haste de aço conserta.', 'Medium chassis: 60 kg; over a 5-block span, one row holds 52 t. Above the limit it bends; a steel rod repairs it.')
E('heavy_chassis', 6, 'Chassi pesado: 140 kg, segura 139 t num vão de 5 blocos.', 'Heavy chassis: 140 kg, holds 139 t over a 5-block span.')
E('reinforced_chassis', 6, 'Chassi reforçado: 180 kg, 179 t, e demora 6 vezes mais para entortar.', 'Reinforced chassis: 180 kg, 179 t, and takes 6 times longer to bend.')
E('industrial_chassis', 6, 'Chassi industrial: 450 kg, segura 587 t. Para máquinas de mineração.', 'Industrial chassis: 450 kg, holds 587 t. For mining machines.')
E('modular_chassis', 6, 'Chassi modular: leve, liga-se sozinho às peças vizinhas em qualquer desenho. Clique com chapa de ferro ou de aço para reforçar.', 'Modular chassis: light, joins neighbouring parts by itself in any layout. Click with an iron or steel plate to reinforce it.', host={(0, 0, 0): 'modular_chassis[plates=0]', (1, 0, 0): 'modular_chassis[plates=1]', (2, 0, 0): 'modular_chassis[plates=2]'})
SUSP = [('rigid', 'Rígida: a mais forte por mola, mas perde aderência se um lado sobe e o outro não.', 'Rigid: the strongest per spring, but loses grip when one side rises and the other does not.'),
        ('independent', 'Independente: agarra no chão irregular.', 'Independent: grips on uneven ground.'),
        ('front', 'Dianteira independente: vira 30% mais.', 'Front independent: steers 30% more.'),
        ('rear', 'Traseira independente: leva mais peso, mas não vira.', 'Rear independent: carries more weight, but does not steer.'),
        ('leaf', 'Feixe de molas: amortece um pouco sozinha; leva o feixe de molas.', 'Leaf spring: damps a little by itself; takes the leaf pack.'),
        ('torsion', 'Barra de torção: leve, e deixa o veículo 15 cm mais baixo.', 'Torsion bar: light, and lowers the vehicle 15 cm.'),
        ('air', 'A ar: mesma altura com qualquer carga; precisa de compressor. Y sobe e desce.', 'Air: same height with any load; needs a compressor. Y raises and lowers.'),
        ('articulated', 'Articulada: duas rodas repartem o peso e passam por pedras.', 'Articulated: two wheels share the weight and roll over rocks.')]
for kind, pt, en in SUSP:
    E(f'{kind}_suspension', 6, pt + ' Clique nela com mola, amortecedor e pneu; agachado e de mão vazia, sai uma peça por vez.', en + ' Click it with a spring, a damper and a tire; sneak with an empty hand to remove one part at a time.', host={(0, 0, 0): hub(kind, 1 if kind not in ('air',) else 0, 'true')}, spin=True)
E('air_compressor', 6, 'Enche as suspensões a ar. Ponha em qualquer lugar do veículo; com o motor ligado, enche em uns 4 segundos por roda, usando 5 kW.', 'Fills air suspensions. Put it anywhere on the vehicle; with the engine running it fills in about 4 seconds per wheel, using 5 kW.')
SPRINGS = [('light_coil', 'independent', 1, 'Mola leve: 700 kg por roda, macia.', 'Light coil: 700 kg per wheel, soft.'),
           ('reinforced_coil', 'independent', 2, 'Mola reforçada: 2,2 t por roda.', 'Reinforced coil: 2.2 t per wheel.'),
           ('progressive_coil', 'independent', 3, 'Mola progressiva: macia no começo, firme no fim.', 'Progressive coil: soft at first, firm at the end.'),
           ('high_strength_coil', 'independent', 4, 'Mola de alta resistência: 5,5 t por roda.', 'High-strength coil: 5.5 t per wheel.'),
           ('industrial_coil', 'independent', 5, 'Mola industrial pesada: 16 t por roda.', 'Heavy industrial coil: 16 t per wheel.'),
           ('leaf_pack', 'leaf', 1, 'Feixe de molas: 9 t por roda, para a suspensão de feixe.', 'Leaf pack: 9 t per wheel, for the leaf suspension.'),
           ('torsion_bar', 'torsion', 1, 'Barra de torção: 3,5 t por roda, para a suspensão de barra de torção.', 'Torsion bar: 3.5 t per wheel, for the torsion suspension.')]
for sid, kind, k, pt, en in SPRINGS:
    E(sid, 6, pt + ' Escolha pela carga: forte demais sacode, fraca demais bate no fundo.', en + ' Choose by load: too strong shakes, too weak bottoms out.', host={(0, 0, 0): hub(kind, k)})
DAMPERS = [('conventional_damper', 'Amortecedor convencional: para o balanço de um carro comum.', 'Conventional damper: stops the bounce of an ordinary car.'),
           ('reinforced_damper', 'Amortecedor reforçado: para veículos pesados.', 'Reinforced damper: for heavy vehicles.'),
           ('hydraulic_damper', 'Amortecedor hidráulico: firme e durável.', 'Hydraulic damper: firm and durable.'),
           ('industrial_damper', 'Amortecedor industrial: o mais forte, para mineração.', 'Industrial damper: the strongest, for mining.'),
           ('adjustable_damper', 'Amortecedor ajustável: um clique troca entre 30, 60 e 96%.', 'Adjustable damper: a click switches between 30, 60 and 96%.')]
for did, pt, en in DAMPERS:
    E(did, 6, pt + ' Sem amortecedor, o veículo continua pulando depois de cada buraco. Clique na suspensão com ele.', en + ' Without a damper the vehicle keeps bouncing after every bump. Click a suspension with it.', host={(0, 0, 0): hub('independent', 1, 'true')})
for gid, pt, en in [('manual_gearbox', 'Transmissão manual: 6 marchas, passa 98,5% da força; só você troca (V e Z).', 'Manual gearbox: 6 gears, passes 98.5% of the power; only you shift (V and Z).'),
                    ('automatic_gearbox', 'Transmissão automática: 6 marchas, troca sozinha quase sem cortar a força.', 'Automatic gearbox: 6 gears, shifts by itself with almost no power cut.'),
                    ('multi_gearbox', 'Transmissão de múltiplas marchas: 12 marchas bem juntas, aguenta 35 kN·m.', 'Multi-speed gearbox: 12 close gears, holds 35 kN·m.'),
                    ('industrial_transmission', 'Transmissão industrial: 4 marchas, de 16 a 2 vezes a força, aguenta 90 kN·m.', 'Industrial transmission: 4 gears, from 16 to 2 times the force, holds 90 kN·m.'),
                    ('reduction_box', 'Caixa redutora: um terço da velocidade, três vezes a força.', 'Reduction box: a third of the speed, three times the force.'),
                    ('multiplier_box', 'Caixa multiplicadora: três vezes a velocidade, um terço da força.', 'Multiplier box: three times the speed, a third of the force.'),
                    ('shaft_coupling', 'Acoplamento elástico: metade da força continua durante a troca de marcha.', 'Flexible coupling: half the power keeps going during a gear change.')]:
    E(gid, 6, pt + ' Vai na linha de eixos entre o motor e as rodas; acima do torque que aguenta, patina.', en + ' Goes in the shaft line between the engine and the wheels; above its torque limit, it slips.', host=line('shaft[axis=x]', f'{gid}[facing=east]', 'shaft[axis=x]'), spin=True)
for did, pt, en in [('open_differential', 'Diferencial aberto: leva o eixo às rodas dos dois lados, reduz 2 vezes.', 'Open differential: takes the shaft to both side wheels, reduces 2 times.'),
                    ('lockable_differential', 'Diferencial bloqueável: igual ao aberto; I prende as duas rodas para sair do atoleiro.', 'Locking differential: like the open one; I locks both wheels to get out of mud.'),
                    ('industrial_differential', 'Diferencial industrial: reduz 4 vezes e aguenta 250 kN·m.', 'Industrial differential: reduces 4 times and holds 250 kN·m.')]:
    E(did, 6, pt, en, host={(0, 0, 0): f'{did}[facing=north]', (-1, 0, 0): 'shaft[axis=x]', (1, 0, 0): 'shaft[axis=x]', (-2, 0, 0): wheel(0, 'west'), (2, 0, 0): wheel(0, 'east'), (0, 0, 1): 'shaft[axis=z]'}, spin=True)
E('transfer_case', 6, 'Caixa de transferência: tração nas quatro, mandando o motor para a frente e para trás. Agachado engata a reduzida (2,5 vezes a força).', 'Transfer case: four-wheel drive, sending the engine forward and back. Sneak to engage low range (2.5 times the force).', host={(0, 0, 0): 'transfer_case[facing=north]', (0, 0, -1): 'shaft[axis=z]', (0, 0, 1): 'shaft[axis=z]'}, spin=True)
E('torque_distributor', 6, 'Distribuidor de torque: tração nas quatro que aceita rodas de tamanhos diferentes. Agachado escolhe a divisão, de 30 a 70%.', 'Torque distributor: four-wheel drive that accepts different wheel sizes. Sneak to choose the split, from 30 to 70%.', host={(0, 0, 0): 'torque_distributor[facing=north]', (0, 0, -1): 'shaft[axis=z]', (0, 0, 1): 'shaft[axis=z]'}, spin=True)
E('steering_box', 6, 'Caixa de direção: entre o painel e as rodas, faz o volante virar 35% mais.', 'Steering box: between the cockpit and the wheels, makes the wheel turn 35% more.')
E('steering_shaft', 6, 'Eixo de direção: só liga pelas pontas, e passa ao lado de outras linhas sem se misturar.', 'Steering shaft: only connects at its ends, and passes beside other lines without mixing.')
E('tie_rod_end', 6, 'Terminal de direção: encostado na roda, faz a de dentro da curva virar mais que a de fora.', 'Tie rod end: against the wheel, makes the inner wheel turn more than the outer one.')
for bid, pt, en in [('mechanical_brake', 'Freio mecânico: até 5 t por roda.', 'Mechanical brake: up to 5 t per wheel.'),
                    ('disc_brake', 'Freio a disco: 7 t por roda, esfria correndo.', 'Disc brake: 7 t per wheel, cools at speed.'),
                    ('drum_brake', 'Freio a tambor: 14 t, guarda muito calor.', 'Drum brake: 14 t, stores a lot of heat.'),
                    ('hydraulic_brake', 'Freio hidráulico: 26 t, com o motor ligado.', 'Hydraulic brake: 26 t, with the engine running.'),
                    ('industrial_brake', 'Freio industrial: 60 t, para mineração.', 'Industrial brake: 60 t, for mining.'),
                    ('parking_brake', 'Freio de estacionamento: encaixa junto de outro; M prende as rodas.', 'Parking brake: fits beside another one; M holds the wheels.')]:
    E(bid, 6, pt + ' Clique na roda com ele. Esquenta e se gasta; aço na bigorna conserta.', en + ' Click a wheel with it. It heats and wears; steel on an anvil repairs it.', host={(0, 0, 0): wheel(0, 'east')})
for rid, pt, en in [('track_sprocket', 'Roda motriz: numa ponta da fila; a única que recebe o eixo do motor.', 'Sprocket: at one end of the row; the only one that takes the engine shaft.'),
                    ('track_idler', 'Roda guia: na outra ponta da fila.', 'Idler: at the other end of the row.'),
                    ('track_tensioner', 'Tensor: no lugar da guia, mantém a esteira esticada.', 'Tensioner: instead of the idler, keeps the track tight.'),
                    ('track_roller', 'Rolete inferior: no meio da fila, aguenta todo o peso.', 'Bottom roller: in the middle of the row, carries full load.'),
                    ('sprung_track_roller', 'Rolete com suspensão: acompanha o chão irregular.', 'Sprung roller: follows uneven ground.'),
                    ('track_carrier', 'Rolete superior: um a cada 5 rodas, em filas compridas.', 'Carrier roller: one per 5 wheels, in long rows.'),
                    ('track_frame', 'Estrutura de esteira: do lado de dentro, cada roda encostada aguenta 25% mais.', 'Track frame: on the inside, each wheel it touches carries 25% more.')]:
    E(rid, 6, pt + ' As rodas de esteira vão em fila, viradas para fora.', en + ' Track wheels go in a row, facing out.', host=track_row(3) if rid != 'track_frame' else {**track_row(3), **{(1, 0, z): 'track_frame' for z in range(-1, 2)}})
TRACKS = [('light_rubber_track', 'Esteira de borracha leve: rápida e macia, para veículos leves.', 'Light rubber track: fast and soft, for light vehicles.'),
          ('reinforced_rubber_track', 'Esteira de borracha reforçada: mais carga, ainda macia.', 'Reinforced rubber track: more load, still soft.'),
          ('steel_track', 'Esteira metálica: forte e agarrada.', 'Steel track: strong and grippy.'),
          ('heavy_steel_track', 'Esteira metálica pesada: para máquinas grandes.', 'Heavy steel track: for big machines.'),
          ('mining_track', 'Esteira de mineração: a mais forte, devagar.', 'Mining track: the strongest, slow.'),
          ('wide_track', 'Esteira larga: afunda pouco na lama e na areia.', 'Wide track: sinks little in mud and sand.'),
          ('narrow_track', 'Esteira estreita: leve, para espaços apertados.', 'Narrow track: light, for tight spaces.'),
          ('modular_track', 'Esteira industrial modular: equilibrada.', 'Modular industrial track: balanced.'),
          ('high_grip_track', 'Esteira de alta aderência: agarra em tudo.', 'High-grip track: grips everything.')]
for k, (tid, pt, en) in enumerate(TRACKS):
    E(tid, 6, pt + ' Clique em qualquer roda da fila: ela dá a volta em todas.', en + ' Click any wheel of the row: it wraps around all of them.', host=track_row(k + 1), spin=True)
E('track_link', 6, 'Elo de esteira: peça das esteiras metálicas. Sai da montadora.', 'Track link: part of steel tracks. Made in the assembler.', host=track_row(3))
E('track_pin', 6, 'Pino de esteira: prende os elos. Sai do torno.', 'Track pin: holds the links together. Made on the lathe.', host=track_row(3))
E('track_differential', 6, 'Diferencial para esteiras: entre as duas rodas motrizes, faz a máquina virar no lugar. Ligue o painel a ele com barras de direção.', 'Track differential: between the two sprockets, makes the machine spin on the spot. Link the cockpit to it with steering rods.', host={(0, 0, 0): 'track_differential[facing=south]', (0, 0, 1): 'shaft[axis=z]', (0, 0, 2): 'vehicle_engine[facing=north]'}, spin=True)
E('articulated_joint', 6, 'Articulação de chassi: dobra o veículo no meio, até 40° para cada lado, com o volante. Vai entre duas metades que só se tocam por ela.', 'Chassis joint: bends the vehicle in the middle, up to 40° each way, with the steering wheel. Goes between two halves that touch only through it.', host={(0, 0, 0): 'articulated_joint[facing=south]'})
E('arm_joint', 6, 'Junta de braço: sobe e desce o que está na frente, até 90°. Precisa de eixo do motor atrás (ou óleo) e de barra de direção. Setas ↑ e ↓.', 'Arm joint: raises and lowers what is in front, up to 90°. Needs an engine shaft behind (or oil) and a steering rod. Arrows ↑ and ↓.', host={(0, 0, 0): 'arm_joint[facing=north,rolled=false,keys=0]', (0, 0, -1): 'vehicle_frame', (0, 0, -2): 'vehicle_frame'})
E('turntable', 6, 'Base giratória: gira sem parar o que está em cima. Eixo ou óleo e barra de direção; setas → e ←. Eixo, mangueira e barra atravessam.', 'Turntable: turns what is on top without end. Shaft or oil and a steering rod; arrows → and ←. Shaft, hose and rod pass through.', host={(0, 0, 0): 'turntable[facing=up]'})
E('hydraulic_oil', 6, 'Óleo hidráulico: clique num reservatório, 25 L por lata. São 20 L por peça movida. Sai do misturador: 8 sementes e 1 pó de carvão.', 'Hydraulic oil: click a reservoir, 25 L per can. Each moving part needs 20 L. Made in the mixer: 8 seeds and 1 coal dust.', host={(0, 0, 0): oil('reservoir')})
E('hydraulic_hose', 6, 'Mangueira hidráulica: leva o óleo. Liga-se sozinha às peças hidráulicas, juntas, bases e suspensões hidráulicas ao lado.', 'Hydraulic hose: carries oil. Joins hydraulic parts, joints, turntables and hydraulic suspensions beside it by itself.', host={(0, 0, 0): oil('pump', 'south'), (0, 1, 0): 'hydraulic_hose', (0, 1, -1): 'hydraulic_hose', (0, 0, -1): oil('reservoir')})
E('hydraulic_pump', 6, 'Bomba hidráulica: com a ponta de eixo num motor, empurra 8 litros por segundo a 250 bar para tudo que as mangueiras juntam.', 'Hydraulic pump: with its shaft end on an engine, pushes 8 litres per second at 250 bar to everything the hoses join.', host={(0, 0, 1): 'vehicle_engine[facing=north]', (0, 0, 0): oil('pump', 'south')}, spin=True)
E('hydraulic_reservoir', 6, 'Reservatório hidráulico: guarda 100 L de óleo. Clique com óleo para encher; agachado e de mão vazia, esvazia.', 'Hydraulic reservoir: holds 100 L of oil. Click with oil to fill; sneak with an empty hand to drain.', host={(0, 0, 0): oil('reservoir')})
E('hydraulic_filter', 6, 'Filtro de óleo: encostado no circuito, o óleo se suja 25 vezes mais devagar.', 'Oil filter: on the circuit, oil gets dirty 25 times more slowly.', host={(0, 0, 0): oil('filter')})
E('hydraulic_valve', 6, 'Válvula hidráulica: um clique escolhe 25, 50, 75 ou 100%; o que vem depois dela anda mais devagar.', 'Hydraulic valve: a click picks 25, 50, 75 or 100%; what comes after it moves more slowly.', host={(0, 0, 0): oil('valve', 'west', 2)})
E('hydraulic_distributor', 6, 'Distribuidor hidráulico: ligado ao painel por barras de direção, comanda todos os braços e cilindros do circuito.', 'Hydraulic distributor: linked to the cockpit by steering rods, it commands every arm and cylinder on the circuit.', host={(0, 0, 0): oil('distributor')})
E('hydraulic_motor', 6, 'Motor hidráulico: o óleo gira a roda ou a esteira encostada nele, sem eixo até o motor. Com um de cada lado e o distribuidor comandado, a esteira vira no lugar.', 'Hydraulic motor: oil turns the wheel or track against it, with no shaft to the engine. With one per side and the distributor commanded, tracks spin on the spot.', host={(0, 0, 0): oil('motor', 'east'), (1, 0, 0): wheel(0, 'east')}, spin=True)
E('hydraulic_steering', 6, 'Direção hidráulica: no meio das barras, com uma mangueira, as rodas viram 55% mais. Sem pressão, o volante fica duro.', 'Hydraulic steering: among the rods, with a hose, the wheels turn 55% more. Without pressure, steering is stiff.', host={(0, 0, 0): oil('steering')})
E('hydraulic_cylinder', 6, 'Cilindro hidráulico: empurra em linha reta o que está na frente, até 2 blocos e 22 t. Só funciona com óleo.', 'Hydraulic cylinder: pushes what is in front in a straight line, up to 2 blocks and 22 t. Only works with oil.', host={(0, 0, 0): 'hydraulic_cylinder[facing=up,rolled=false,keys=0]', (0, 1, 0): 'medium_chassis'})
E('hydraulic_suspension', 6, 'Suspensão hidráulica: sempre na mesma altura, aguenta 45 t por roda. Precisa de uma mangueira com óleo sob pressão; Y muda a altura.', 'Hydraulic suspension: always at the same height, holds 45 t per wheel. Needs a hose with pressurised oil; Y changes the height.', host={(0, 0, 0): hub('hydraulic', 0, 'true')}, spin=True)
E('digging_bucket', 6, 'Caçamba de escavação: na ponta de um braço ou na frente do veículo, quebra e guarda os blocos para onde você a empurra. Com óleo cava pedra. X despeja.', 'Digging bucket: at the end of an arm or on the front of a vehicle, breaks and keeps the blocks you push it into. With oil it digs stone. X dumps it.', host={(0, 0, 0): 'digging_bucket[facing=north,filled=true]'})
E('vehicle_workshop', 6, 'Oficina Mecânica: lê o veículo desmontado mais perto e mostra a ficha dele, troca peças, salva projetos e constrói seis chassis prontos, com o que você e os baús encostados têm.', 'Vehicle Workshop: reads the nearest unassembled vehicle and shows its specs, swaps parts, saves projects and builds six ready chassis, with what you and the chests against it hold.', host={(0, 0, 0): 'vehicle_workshop[facing=north]', (1, 0, 0): 'minecraft:chest[facing=north]'})
for tid in ('bumper', 'fender', 'hood', 'grille', 'cab_door', 'side_ladder', 'roll_bar', 'roof_rack', 'body_bracket', 'dashboard'):
    names = {'bumper': ('Para-choque', 'Bumper'), 'fender': ('Para-lama', 'Fender'), 'hood': ('Capô', 'Hood'), 'grille': ('Grade', 'Grille'), 'cab_door': ('Porta de cabine: abre com um clique.', 'Cab door: opens with a click.'),
             'side_ladder': ('Escada lateral: dá para subir.', 'Side ladder: you can climb it.'), 'roll_bar': ('Barra de proteção', 'Roll bar'), 'roof_rack': ('Bagageiro de teto', 'Roof rack'), 'body_bracket': ('Suporte de lataria', 'Body bracket'), 'dashboard': ('Painel interno', 'Dashboard')}[tid]
    pt = names[0] if names[0].endswith('.') else names[0] + ': acabamento com peso próprio.'
    en = names[1] if names[1].endswith('.') else names[1] + ': trim with its own weight.'
    E(tid, 6, pt + ' Gruda no veículo como a lataria. Corante pinta; um clique de mão vazia troca entre tinta, aço e madeira.', en + ' Sticks to the vehicle like body panels. Dye paints it; an empty-hand click switches between paint, steel and wood.',
      host={(0, 0, 0): trim(tid), (1, 0, 0): trim(tid, 'steel'), (2, 0, 0): trim(tid, 'wood')})
E('tail_light', 6, 'Lanterna traseira: acende com os faróis e brilha forte quando o veículo freia.', 'Tail light: comes on with the headlights and glows bright when the vehicle brakes.', host={(0, 0, 0): 'tail_light[facing=north,glow=0]', (1, 0, 0): 'tail_light[facing=north,glow=1]', (2, 0, 0): 'tail_light[facing=north,glow=2]'})
E('exhaust_stack', 6, 'Escapamento: a fumaça dos motores a combustão do veículo sai pela ponta dele.', 'Exhaust stack: smoke from the vehicle\'s combustion engines comes out of its tip.', host={(0, 0, 0): 'exhaust_stack[facing=up]', (0, 1, 0): 'exhaust_stack[facing=up]'})

# ===================================================== 7: agua e ar
E('boat_hull', 7, 'Casco de barco: segura a água; o vazio dentro faz boiar. Fundo e lados sem furos. Corante pinta.', 'Boat hull: holds water out; the empty space inside makes it float. Bottom and sides with no holes. Dye paints it.', host={(0, 0, 0): 'boat_hull[color=red,facing=south]', (1, 0, 0): 'boat_hull[color=white,facing=south]'})
E('boat_bow', 7, 'Proa de barco: a frente inclinada corta a água e deixa o barco bem mais rápido.', 'Boat bow: the sloped front cuts the water and makes the boat much faster.', host={(0, 0, 0): 'boat_bow[color=red,facing=south]'})
E('stern_tube', 7, 'Eixo vedado: leva o eixo através do casco sem deixar a água entrar.', 'Stern tube: carries the shaft through the hull without letting water in.', host={(0, 0, 0): 'stern_tube[axis=z]'}, spin=True)
E('boat_screw', 7, 'Hélice de barco: empurra o barco, só dentro da água. 1 bloco até 200 kW; agachado passa para 3 blocos, até 1500 kW.', 'Boat screw: pushes the boat, only underwater. 1 block up to 200 kW; sneak for 3 blocks, up to 1500 kW.', host={(0, 0, 0): 'boat_screw[facing=north,size=0]'}, spin=True)
E('ship_screw', 7, 'Hélice de navio: sete blocos de bronze, até 12 MW. Feita para os motores montados grandes: o disco maior empurra muito mais com a mesma força e gira devagar, como a de um navio de verdade.', 'Ship propeller: seven blocks of bronze, up to 12 MW. Made for the big built engines: the larger disc pushes much more with the same power and turns slowly, like a real ship.', host={(0, 0, 0): 'ship_screw[facing=north]'}, spin=True)
E('boat_rudder', 7, 'Leme de barco: logo atrás da hélice, ligado ao painel por barras. Num navio, empilhe vários.', 'Boat rudder: right behind the screw, linked to the cockpit by rods. On a ship, stack several.', host={(0, 0, 0): 'boat_rudder[facing=south]'})
E('ballast_tank', 7, 'Tanque de lastro: leva 1000 kg de água e faz o submarino descer e subir. Um para cada 10 blocos de volume, pelo fundo.', 'Ballast tank: takes 1000 kg of water and makes the submarine dive and surface. One per 10 blocks of volume, along the bottom.')
E('hull_window', 7, 'Janela de casco: parede de submarino que deixa ver o mar.', 'Hull window: a submarine wall you can see the sea through.')
E('hatch', 7, 'Escotilha: um clique leva você para dentro ou para fora do submarino, até debaixo da água. Deixe 2 blocos livres embaixo.', 'Hatch: a click takes you in or out of the submarine, even underwater. Leave 2 free blocks under it.')
E('sealed_rod', 7, 'Barra vedada: leva a direção através da parede do casco, até o leme.', 'Sealed rod: carries steering through the hull wall, to the rudder.')
E('rotor_hub', 7, 'Cubo de rotor: clique nele com pás, de 2 a 6 do mesmo tipo, e ligue ao motor por eixo por trás. Para cima sustenta; de lado é rotor de cauda. Com a mão vazia troca o sentido do giro; agachado tira uma pá.', 'Rotor hub: click it with blades, 2 to 6 of one type, and link it to the engine by a shaft from behind. Facing up it lifts; sideways it is a tail rotor. An empty hand flips the spin; sneak to take a blade off.', host={(0, 0, 0): 'rotor_hub[facing=up,blades=4,blade=1,reversed=false]'}, spin=True)
E('rotor_blade_wood', 7, 'Pá de madeira: curta (rotor de 5 m), para rotor de cauda e helicóptero pequeno.', 'Wooden blade: short (5 m rotor), for tail rotors and small helicopters.', host={(0, 0, 0): 'rotor_hub[facing=up,blades=2,blade=0,reversed=false]'}, spin=True)
E('rotor_blade_steel', 7, 'Pá de aço: média (rotor de 9 m), o rotor de um helicóptero comum.', 'Steel blade: medium (9 m rotor), the rotor of an ordinary helicopter.', host={(0, 0, 0): 'rotor_hub[facing=up,blades=4,blade=1,reversed=false]'}, spin=True)
E('rotor_blade_composite', 7, 'Pá composta: longa (rotor de 13 m) e forte, para helicóptero grande ou de carga.', 'Composite blade: long (13 m rotor) and strong, for big or cargo helicopters.', host={(0, 0, 0): 'rotor_hub[facing=up,blades=6,blade=2,reversed=false]'}, spin=True)
E('rotor_blade_giant', 7, 'Pá gigante: doze blocos, de helicóptero de carga pesada. Seis fazem um rotor de 25 m que aguenta 9 MW: é para os motores fortes. Deixe o disco inteiro livre em volta do eixo.', 'Giant blade: twelve blocks, for heavy-lift helicopters. Six make a 25 m rotor that takes 9 MW: it is for the strong engines. Keep the whole disc clear around the shaft.', host={(0, 0, 0): 'rotor_hub[facing=up,blades=6,blade=3,reversed=false]'}, spin=True)
E('propeller', 7, 'Hélice: puxa avião e dirigível ou, para cima, ergue o helicóptero. Ligada ao motor por eixo. Agachado troca o tamanho: 3, 5 ou 9 blocos.', 'Propeller: pulls planes and airships or, facing up, lifts a helicopter. Linked to the engine by a shaft. Sneak to change size: 3, 5 or 9 blocks.', host={(0, 0, 0): 'propeller[facing=south,size=1]'}, spin=True)
E('wing', 7, 'Asa: sustenta o avião. Agachado com a mão vazia, inclina para um lado ou outro (pontas para cima fazem diedro, a 45 graus faz cauda em V) e, no fim, fica em pé como deriva. Pontas mais para trás fazem asa enflechada. Esforço demais rasga a lona; troque na oficina.', 'Wing: holds the plane up. Sneak-click with an empty hand to tilt it either way (tips up make dihedral, 45 degrees makes a V-tail) and finally stand it up as a fin. Tips further back make a swept wing. Too much load tears the canvas; replace it in the workshop.', host={(0, 0, 0): 'wing[facing=south,upright=false]', (1, 0, 0): 'wing[facing=south,upright=false]'})
E('control_surface', 7, 'Superfície de controle: parte móvel da asa e da cauda, ligada ao painel por barra. O lugar decide o papel: aileron, profundor, leme, ou os dois numa cauda em V. Inclina como a asa. Na asa, vira flape com U.', 'Control surface: moving part of the wing and tail, linked to the cockpit by a rod. Its place decides the job: aileron, elevator, rudder, or both on a V-tail. It tilts like the wing. On the wing, U makes it a flap.', host={(0, 0, 0): 'control_surface[facing=south,upright=false]'})
E('landing_gear', 7, 'Trem de pouso: roda numa perna que se recolhe com K. Ponha o bloco um acima do chão.', 'Landing gear: a wheel on a leg that retracts with K. Place the block one above the ground.', host={(0, 1, 0): 'landing_gear[facing=east,spring=0,tire=0]'})
E('envelope', 7, 'Envelope de balão: feche uma caixa oca com ele para o dirigível.', 'Balloon envelope: close a hollow box with it for an airship.', host={(x, y, 0): 'envelope' for x in range(3) for y in range(2)})
E('hydrogen_cylinder', 7, 'Cilindro de hidrogênio: clique no painel de comando com ele, e o dirigível sobe. Só entra o que equilibra o peso.', 'Hydrogen cylinder: click the cockpit with it and the airship rises. Only what balances the weight goes in.', host={(0, 0, 0): 'cockpit[facing=north]', (0, 1, 0): 'envelope'})
E('jet_engine_block', 7, 'Motor a jato: 15 kN de empuxo, sem eixo nem hélice. Olhando para a frente; clique com ventoinha, compressor, câmara de combustão, turbina, alimentador e ignição.', 'Jet engine: 15 kN of thrust, no shaft or propeller. Facing forward; click it with fan, compressor, combustor, turbine, feeder and igniter.', host={(0, 0, 0): 'jet_engine_block[facing=south,parts=6]'}, spin=True)
E('turbofan_engine_block', 7, 'Turbofan: 60 kN, 3 × 3 de frente. As mesmas peças do jato, em maior quantidade.', 'Turbofan: 60 kN, 3 × 3 across. The same parts as the jet, in larger numbers.')
E('jet_fan', 7, 'Ventoinha de jato: a primeira peça do motor a jato.', 'Jet fan: the first part of the jet engine.', host={(0, 0, 0): 'jet_engine_block[facing=south,parts=6]'}, spin=True)
E('jet_compressor', 7, 'Compressor de jato: comprime o ar no motor a jato.', 'Jet compressor: compresses the air in the jet engine.', host={(0, 0, 0): 'jet_engine_block[facing=south,parts=6]'}, spin=True)
E('jet_combustor', 7, 'Câmara de combustão: queima o combustível no motor a jato.', 'Combustor: burns the fuel in the jet engine.', host={(0, 0, 0): 'jet_engine_block[facing=south,parts=6]'}, spin=True)
E('jet_turbine', 7, 'Turbina de jato: gira o compressor com o gás quente.', 'Jet turbine: turns the compressor with the hot gas.', host={(0, 0, 0): 'jet_engine_block[facing=south,parts=6]'}, spin=True)
E('fuel_tank', 7, 'Tanque de combustível: 2304 carvões para todos os motores do veículo.', 'Fuel tank: 2304 coal for every engine in the vehicle.')

# ===================================================== 8: naves
E('plasma_core', 8, 'Núcleo de plasma: a peça das outras partes de plasma. Sai da montadora.', 'Plasma core: the part behind every plasma block. Made in the assembler.', host={(0, 0, 0): 'plasma_thruster[facing=up]'})
E('plasma_thruster', 8, 'Propulsor de plasma: 30 kN com 600 kW de eletricidade. Empurra para onde você olha ao colocar; o cabo entra por qualquer lado menos o bocal. 1 kN segura uns 100 kg.', 'Plasma thruster: 30 kN with 600 kW of electricity. Pushes where you look when placing it; the cable enters any side but the nozzle. 1 kN holds about 100 kg.', host={(0, 0, 0): 'plasma_thruster[facing=up]'})
E('large_plasma_thruster', 8, 'Propulsor de plasma grande: 300 kN com 6 MW, 3 × 3 de frente.', 'Large plasma thruster: 300 kN with 6 MW, 3 × 3 across.')
E('plasma_reactor', 8, 'Reator de plasma: até 5 MW de eletricidade, sem eixo. Clique com pó ou vara de blaze. No chão, também acende a rede.', 'Plasma reactor: up to 5 MW of electricity, no shaft. Click with blaze powder or rods. On the ground it also powers the grid.', host={(0, 0, 0): 'plasma_reactor[lit=true]'})
E('crystal_battery', 8, 'Bateria de cristal: guarda 400 MJ e entrega até 3 MW. Ligada por cabo como as outras baterias.', 'Crystal battery: stores 400 MJ and delivers up to 3 MW. Wired by cable like the other batteries.', host={(0, 0, 0): 'crystal_battery[terminals=up,charge=4,light=charging]'})
E('gyroscope', 8, 'Giroscópio: vira a nave e a mantém nivelada. Um numa nave pequena, uns seis numa de 100 t. Não leva cabo.', 'Gyroscope: turns the craft and keeps it level. One on a small craft, about six on a 100 t one. Needs no cable.')
E('navigation_computer', 8, 'Computador de navegação: clique com uma bússola ligada a uma magnetita. Ligada a nave, O a leva até lá e pousa.', 'Navigation computer: click it with a compass linked to a lodestone. With the craft running, O flies it there and lands.', host={(0, 0, 0): 'navigation_computer[facing=north]'})
E('engineer_manual', 1, 'Manual do engenheiro: 42 lições em 3D, do eixo à nave. Você ganha um ao entrar no mundo; H abre a lição do bloco na mira, e Shift + H abre este catálogo.', 'Engineer\'s manual: 42 3D lessons, from the shaft to the spacecraft. You get one when you join; H opens the lesson for the block you aim at, and Shift + H opens this catalogue.', host={(0, 0, 0): 'minecraft:lectern[facing=south]'})

# ===================================================== maquinas que fazem materiais: exemplo automatico
def _maker(machine, pt, en):
    x = engine_line(machine)
    x['text'] = (pt, en)
    return x
MAKERS = {m: _maker(m, f'Sai desta máquina, ligada a um motor por eixos e de costas para ele. Clique nela com o material e, com a mão vazia, pegue o que ficou pronto. /mechanica recipe mostra a receita.',
                    'Made by this machine, linked to an engine by shafts with its back to it. Click it with the material and take the result with an empty hand. /mechanica recipe shows the recipe.')
          for m in ('press', 'grinder', 'shredder', 'mixer', 'compactor', 'saw', 'lathe', 'drill', 'mill', 'assembler')}

# ===================================================== exemplos montados a mao
def ex(page, add, pt, en, mark=(), turn=None, belts=(), yaw=35):
    for e in ENTRIES:
        if e['id'] == page:
            e['ex'].append(dict(add=add, text=(pt, en), mark=list(mark), turn=turn or {}, belts=list(belts), yaw=yaw))
            return
    raise KeyError(page)

ENGINE = 'fuel_engine[facing=west,lit=true]'
SH = 'shaft[axis=x]'
# transmissao basica
for part, pt, en in (('clutch[facing=east]', 'Entre o motor e a máquina: solta, a prensa para e o motor continua.', 'Between the engine and the machine: released, the press stops and the engine keeps running.'),
                     ('reverser[facing=east]', 'No meio da linha, a prensa gira ao contrário do motor.', 'In the middle of the line, the press turns opposite to the engine.'),
                     ('speed_controller[facing=east]', 'No meio da linha: a prensa gira mais devagar e com mais força, ou o contrário.', 'In the middle of the line: the press turns slower and stronger, or the other way round.')):
    cells = line(ENGINE, SH, part, SH, 'press[facing=east]')
    ex(part.split('[')[0], cells, pt, en, mark=[(2, 0, 0)], turn=spin(cells))
belt = {(0, 0, 0): ENGINE, (1, 0, 0): 'pulley[axis=x]', (1, 0, 4): 'pulley[axis=x]', (2, 0, 4): SH, (3, 0, 4): 'press[facing=east]'}
ex('drive_belt', belt, 'O motor gira a primeira polia; a correia leva a força até a outra, a 4 blocos, e à prensa.', 'The engine turns the first pulley; the belt carries the power to the other one, 4 blocks away, and to the press.', mark=[(1, 0, 0), (1, 0, 4)], turn=spin(belt), belts=[((1, 0, 0), (1, 0, 4))], yaw=125)
ex('pulley', belt, 'Duas polias e uma correia levam a força para o lado, sem eixos no caminho.', 'Two pulleys and a belt carry the power sideways, with no shafts in between.', mark=[(1, 0, 0), (1, 0, 4)], turn=spin(belt), belts=[((1, 0, 0), (1, 0, 4))], yaw=125)
for bar, far in (('driveshaft', 3), ('reinforced_driveshaft', 6), ('heavy_driveshaft', 9)):
    cells = {(0, 0, 0): ENGINE, (1, 0, 0): 'drive_joint[facing=west]', (far + 1, 2, 0): 'drive_joint[facing=east]', (far + 2, 2, 0): 'press[facing=east]'}
    ex(bar, cells, 'Um cardã em cada ponta, em alturas diferentes. A barra leva a rotação na diagonal.', 'One joint at each end, at different heights. The bar carries rotation diagonally.', mark=[(1, 0, 0), (far + 1, 2, 0)], turn=spin(cells), belts=[((1, 0, 0), (far + 1, 2, 0))])
# maquinas grandes
BIG_ENGINE = {(0, 0, 0): 'engine_core[facing=north,lit=true]', (1, 0, 0): 'casing_module', (-1, 0, 0): 'casing_module', (1, 1, 0): 'burner_module', (-1, 1, 0): 'turbine_module', (0, 1, 0): 'bearing_module', (0, 0, 1): 'shaft[axis=z]', (0, 0, 2): 'shaft[axis=z]'}
for page in ('engine_core', 'casing_module', 'burner_module', 'turbine_module', 'bearing_module'):
    ex(page, BIG_ENGINE, 'Um motor grande completo: núcleo, duas estruturas, queimador, turbina e mancal, encostados em qualquer formato. O eixo sai por trás do núcleo.', 'A complete large engine: core, two casings, burner, turbine and bearing, touching in any shape. The shaft comes out of the back of the core.', mark=[p for p, v in BIG_ENGINE.items() if v.startswith(page)], turn=spin([(0, 0, 0), (0, 0, 1), (0, 0, 2)]))
BIG_MACHINE = {(0, 0, 0): 'processor_core[facing=north]', (1, 0, 0): 'casing_module', (-1, 0, 0): 'casing_module', (0, 1, 0): 'bearing_module', (1, 1, 0): 'drive_module', (-1, 1, 0): 'cooling_module', (0, 0, 1): 'shaft[axis=z]'}
for page in ('processor_core', 'drive_module', 'cooling_module'):
    ex(page, BIG_MACHINE, 'Uma máquina de processamento grande: núcleo, duas estruturas, mancal e acionamento, com resfriamento. Clique no núcleo com um britador para ela britar.', 'A large processing machine: core, two casings, bearing and drive, with cooling. Click the core with a crusher to make it crush.', mark=[p for p, v in BIG_MACHINE.items() if v.startswith(page)], turn=spin([(0, 0, 0), (0, 0, 1)]))
# eletricidade
ex('transformer', {(0, 0, 0): 'generator[facing=west]', (-1, 0, 0): SH, (-2, 0, 0): ENGINE, (1, 0, 0): 'electric_cable', (2, 0, 0): 'transformer[enabled=true,facing=east]', (3, 0, 0): 'electric_cable', (4, 0, 0): 'electric_cable', (5, 0, 0): 'transformer[enabled=true,facing=west]', (6, 0, 0): 'electric_cable', (7, 0, 0): 'electric_lamp[level=15]'},
   'Um transformador sobe a tensão para levar a energia longe; outro, virado ao contrário, desce de novo perto da lâmpada.', 'One transformer raises the voltage to carry power far; another, facing the other way, lowers it again near the lamp.', mark=[(2, 0, 0), (5, 0, 0)], turn=spin([(-2, 0, 0), (-1, 0, 0), (0, 0, 0)]))
for page, state in (('fuse_box', 'fuse_box[enabled=true,facing=east]'), ('circuit_breaker', 'circuit_breaker[enabled=true,facing=east]')):
    cells = {(0, 0, 0): 'generator[facing=west]', (-1, 0, 0): SH, (-2, 0, 0): ENGINE, (1, 0, 0): 'electric_cable', (2, 0, 0): state, (3, 0, 0): 'electric_cable', (4, 0, 0): 'electric_lamp[level=15]'}
    ex(page, cells, 'No meio do cabo, entre o gerador e o que gasta energia: protege a rede quando a corrente passa do limite.', 'In the middle of the cable, between the generator and what uses power: protects the grid when the current goes over the limit.', mark=[(2, 0, 0)], turn=spin([(-2, 0, 0), (-1, 0, 0), (0, 0, 0)]))
heat = {(0, 0, 0): 'electric_heater[lit=true]', (1, 0, 0): 'heat_conductor', (2, 0, 0): 'foundry[facing=south,lit=true]', (-1, 0, 0): 'electric_cable', (-2, 0, 0): 'industrial_battery[terminals=east,charge=4,light=giving]'}
ex('electric_heater', heat, 'O aquecedor, com energia de uma bateria pelo cabo, esquenta a fundição pelo condutor de calor, sem carvão.', 'The heater, powered by a battery through the cable, heats the foundry through the heat conductor, with no coal.', mark=[(0, 0, 0)])
ex('heat_conductor', heat, 'O condutor leva o calor do aquecedor até a fundição.', 'The conductor carries heat from the heater to the foundry.', mark=[(1, 0, 0)])
for page in ('advanced_battery',):
    cells = {(0, 0, 0): 'advanced_battery[terminals=east,charge=4,light=giving]', (1, 0, 0): 'electric_cable', (2, 0, 0): 'electric_cable', (3, 0, 0): 'electric_lamp[level=15]'}
    ex(page, cells, 'O cabo precisa sair do encaixe de cobre da bateria. Pelos outros lados ela não carrega nem entrega.', 'The cable has to leave from the battery\'s copper terminal. Through the other sides it neither charges nor delivers.', mark=[(0, 0, 0)])
# automacao e transporte
LINE = line(ENGINE, SH, SH, 'press[facing=east]')
for page, state, pt, en in (('sensor', 'sensor[facing=south,power=15]', 'Preso na prensa, o sensor lê a rotação dela e dá um sinal de redstone quando passa do limite.', 'Attached to the press, the sensor reads its speed and gives a redstone signal when it passes the threshold.'),
                            ('monitor', 'monitor[facing=south,lit=true,triggered=false]', 'Preso na prensa: um clique abre a tela com as leituras, o gráfico e os problemas dela.', 'Attached to the press: a click opens the screen with its readings, chart and problems.'),
                            ('machine_controller', 'machine_controller[facing=south]', 'Preso na prensa, o acionador a liga e desliga pelo redstone.', 'Attached to the press, the actuator switches it by redstone.'),
                            ('supply_post', 'supply_post[facing=south]', 'Preso na prensa, o posto pede ao armazém os lingotes que ela usa.', 'Attached to the press, the post asks the warehouse for the ingots it uses.')):
    ex(page, {**LINE, (3, 0, 1): state}, pt, en, mark=[(3, 0, 1)], turn=spin(LINE))
CONV = lambda n, x0=1: {(x0 + i, 0, 0): 'conveyor[facing=east]' for i in range(n)}
chest = 'minecraft:chest[facing=north]'
ex('item_loader', {(0, 0, 0): chest, (1, 0, 0): 'item_loader[facing=east]', (1, 1, 0): 'shaft[axis=y]', **CONV(3, 2), (5, 0, 0): chest},
   'O carregador tira os itens do baú e os põe na esteira, que leva até o outro baú. Precisa de eixo.', 'The loader takes items out of the chest and puts them on the conveyor, which carries them to the other chest. Needs a shaft.', mark=[(1, 0, 0)], turn=spin([(1, 0, 0), (1, 1, 0), (2, 0, 0), (3, 0, 0), (4, 0, 0)]))
for page, pt, en in (('sorter', 'O que está no filtro segue para o baú da frente; o resto sai para os baús dos lados.', 'What is in the filter goes on to the front chest; the rest leaves to the side chests.'),
                     ('splitter', 'Os itens se dividem entre o baú da frente e os dos lados.', 'Items are shared between the front chest and the side chests.')):
    cells = {**CONV(2, 0), (2, 0, 0): f'{page}[facing=east]', (3, 0, 0): 'conveyor[facing=east]', (4, 0, 0): chest, (2, 0, -1): chest, (2, 0, 1): chest}
    ex(page, cells, pt, en, mark=[(2, 0, 0)], turn=spin([p for p, v in cells.items() if 'chest' not in v]))
up = {(0, 0, 0): 'conveyor[facing=east]', **{(1, y, 0): 'item_elevator[facing=east]' for y in range(3)}, (2, 2, 0): 'conveyor[facing=east]', (3, 2, 0): chest}
ex('item_elevator', up, 'A esteira entrega embaixo; o elevador sobe os itens e os solta na frente, lá em cima.', 'The conveyor feeds it at the bottom; the elevator lifts the items and drops them at the front, at the top.', mark=[(1, y, 0) for y in range(3)], turn=spin([p for p, v in up.items() if 'chest' not in v]))
ex('item_chute', {(0, 3, 0): chest, **{(0, y, 0): 'item_chute' for y in range(1, 3)}, (0, 0, 0): chest}, 'As calhas descem os itens do baú de cima para o de baixo, sem eixo.', 'Chutes drop items from the top chest to the bottom one, with no shaft.', mark=[(0, 1, 0), (0, 2, 0)])
store = {(0, 0, 0): 'warehouse', (1, 0, 0): 'container', (-1, 0, 0): 'container', (0, 0, 1): 'storage_bin', (0, 0, -1): chest, (0, 1, 0): 'container'}
ex('warehouse', store, 'Contêineres, caixas e baús encostados na central viram um estoque só.', 'Containers, bins and chests touching the warehouse become one stock.', mark=[(0, 0, 0)])
ex('storage_bin', store, 'Encostada numa central de armazém, a caixa entra no estoque junto com os contêineres.', 'Against a warehouse, the bin joins the stock with the containers.', mark=[(0, 0, 1)])
disp = {(0, 0, 0): 'warehouse', (1, 0, 0): 'container', (0, 0, 1): 'dispatcher[facing=south]', (0, 1, 1): 'shaft[axis=y]', **{(0, 0, z): 'conveyor[facing=south]' for z in (2, 3, 4)}, (0, 0, 5): 'press[facing=north]', (1, 0, 5): 'supply_post[facing=east]'}
ex('dispatcher', disp, 'O expedidor tira do armazém o que o posto pede e põe na esteira, até a máquina.', 'The dispatcher takes from the warehouse what the post asks for and puts it on the conveyor, to the machine.', mark=[(0, 0, 1)], turn=spin([(0, 0, 1), (0, 1, 1), (0, 0, 2), (0, 0, 3), (0, 0, 4)]))
ex('production_desk', {**LINE, (3, 0, 3): 'production_desk[facing=north]', **{(x, 0, 3): 'crusher[facing=east]' for x in (0,)}}, 'Perto das máquinas, a mesa mostra quais estão paradas, o estoque e onde está o gargalo.', 'Near the machines, the desk shows which are idle, the stock and where the bottleneck is.', mark=[(3, 0, 3)], turn=spin(LINE))
# veiculos: pecas de encaixe numa roda montada
for page in ('conventional_damper', 'reinforced_damper', 'hydraulic_damper', 'industrial_damper', 'adjustable_damper'):
    cells = {(0, 1, 0): 'medium_chassis', (-1, 0, 0): hub('front', 1, 'true', 10).replace('north', 'west'), (1, 0, 0): hub('front', 1, 'true', 10).replace('north', 'east'), (0, 0, 0): 'steering_rod'}
    ex(page, cells, 'Mola e amortecedor encaixados nas duas rodas da frente. Com o veículo desmontado, clique em cada roda com a peça.', 'Spring and damper fitted to both front wheels. With the vehicle unassembled, click each wheel with the part.', mark=[(-1, 0, 0), (1, 0, 0)])
ex('digging_bucket', {(0, 0, 0): 'arm_joint[facing=north,rolled=false,keys=0]', (0, 0, -1): 'vehicle_frame', (0, 0, -2): 'vehicle_frame', **{(x, 0, -3): 'digging_bucket[facing=north,filled=false]' for x in (-1, 0, 1)}, **{(x, -1, z): 'minecraft:dirt' for x in (-1, 0, 1) for z in (-4, -5)}},
   'Três caçambas lado a lado na ponta de um braço cavam mais largo. Desça o braço contra a terra; com óleo na junta, elas quebram até pedra.', 'Three buckets side by side at the end of an arm dig wider. Lower the arm into the dirt; with oil in the joint they break even stone.', mark=[(x, 0, -3) for x in (-1, 0, 1)])
ex('hydraulic_steering', {(0, 1, 0): 'cockpit[facing=north]', (0, 0, 0): oil('steering'), (0, 0, -1): 'steering_rod', (-1, 0, -1): wheel(0, 'west'), (1, 0, -1): wheel(0, 'east'), (1, 0, 0): 'hydraulic_hose', (1, 0, 1): oil('pump', 'south'), (1, 0, 2): 'vehicle_engine[facing=north]'},
   'A direção hidráulica fica no caminho das barras, entre o painel e as rodas, com uma mangueira até a bomba.', 'The hydraulic steering sits on the rod line, between the cockpit and the wheels, with a hose to the pump.', mark=[(0, 0, 0)])
ex('hydraulic_suspension', {(-1, 0, 0): hub('hydraulic', 0, 'true').replace('north', 'west'), (1, 0, 0): hub('hydraulic', 0, 'true').replace('north', 'east'), (-1, 1, 0): 'hydraulic_hose', (1, 1, 0): 'hydraulic_hose', (0, 1, 0): 'hydraulic_hose', (0, 1, 1): oil('reservoir'), (0, 0, 1): oil('pump', 'south'), (0, 0, 2): 'vehicle_engine[facing=north]'},
   'Cada suspensão hidráulica precisa de uma mangueira até ela, com óleo sob pressão da bomba.', 'Each hydraulic suspension needs a hose to it, with pressurised oil from the pump.', mark=[(-1, 0, 0), (1, 0, 0)])

# ===================================================== motor montado bloco a bloco
def built_engine(v=True, cooled=True):
    """Diesel em V de 8 (ou em linha de 4) virado para leste: controlador em x = 0 e o eixo saindo por oeste."""
    s = {(0, 0, 0): 'combustion_engine[facing=south,lit=true]', (-1, 0, 0): 'shaft[axis=x]', (0, -1, 0): 'engine_fuel_tank[facing=up]', (2, -1, 0): 'engine_starter[facing=down]'}
    for x in range(1, 5):
        s[(x, 0, 0)] = 'engine_crankshaft[facing=east]'
        s[(x, 1, 0)] = 'engine_cylinder[facing=up]'
        s[(x, 2, 0)] = 'engine_diesel_head[facing=up]'
        if v:
            s[(x, 0, -1)] = 'engine_cylinder[facing=north]'
            s[(x, 0, -2)] = 'engine_diesel_head[facing=north]'
    s[(1, 3, 0)] = 'engine_intake[facing=up]'
    s[(2, 3, 0)] = 'engine_exhaust[facing=up]'
    if v:
        s[(1, 0, -3)] = 'engine_intake[facing=north]'
        s[(2, 0, -3)] = 'engine_exhaust[facing=north]'
    if cooled:
        s[(3, -1, 0)] = 'engine_cooler[facing=down]'
        s[(4, -1, 0)] = 'engine_cooler[facing=down]'
        s[(1, -1, 0)] = 'engine_mount[facing=down]'
    return s
ENGINE_V8 = built_engine()
ENGINE_I4 = built_engine(v=False)
def engine_ex(page, mark, pt, en, scene=ENGINE_V8):
    ex(page, scene, pt, en, mark=[p for p, b in scene.items() if b.split('[')[0] in mark], turn=spin(list(scene)), yaw=215)

E('combustion_engine', 5, 'Controlador do motor montado: encoste na ponta do virabrequim, na linha dele; a força sai pelo outro lado. Ponha galões de combustível nele. Clique e ele diz o motor reconhecido (tipo, cilindros, classe M1 a M5, kW, RPM e torque) ou o que falta.', 'Built engine controller: put it at the end of the crankshaft, in line with it; power leaves through the other side. Put fuel canisters in it. Click it to see the recognised engine (type, cylinders, class M1 to M5, kW, RPM and torque) or what is missing.', host={(0, 0, 0): 'combustion_engine[facing=south,lit=false]'})
engine_ex('combustion_engine', ('combustion_engine',), 'Um diesel em V de 8: controlador na ponta do virabrequim, eixo saindo por fora.', 'A diesel V8: controller at the end of the crankshaft, shaft leaving outward.')
E('engine_crankshaft', 5, 'Bloco de virabrequim: uma fila reta deles é o eixo do motor. Cada bloco leva até 2 cilindros, um de cada lado, e aguenta um torque; virabrequim mais comprido segura mais cilindros e mais força.', 'Crankshaft block: a straight row of them is the engine\'s shaft. Each block carries up to 2 cylinders, one per side, and takes a set torque; a longer crankshaft holds more cylinders and more power.', host={(0, 0, 0): 'engine_crankshaft[facing=east]'}, spin=True)
engine_ex('engine_crankshaft', ('engine_crankshaft',), 'Quatro blocos em fila: oito cilindros, dois em cada bloco.', 'Four blocks in a row: eight cylinders, two on each block.')
E('engine_cylinder', 5, 'Cilindro com pistão e biela: encoste de lado no virabrequim e feche a ponta com um cabeçote. Todos para o mesmo lado fazem motor em linha; dois lados em ângulo reto, em V; lados opostos, contrapostos. Cada um soma potência, consumo e calor.', 'Cylinder with piston and rod: put it beside the crankshaft and close the end with a head. All on one side make an inline engine; two sides at right angles, a V; opposite sides, an opposed engine. Each adds power, fuel use and heat.', host={(0, 0, 0): 'engine_cylinder[facing=up]'}, spin=True)
engine_ex('engine_cylinder', ('engine_cylinder',), 'Em linha de 4: os cilindros todos para cima.', 'Inline four: every cylinder pointing up.', ENGINE_I4)
engine_ex('engine_cylinder', ('engine_cylinder',), 'Em V de 8: uma fileira para cima e outra para o lado.', 'V8: one bank up and the other sideways.')
E('engine_spark_head', 5, 'Cabeçote com vela: na ponta de cada cilindro, faz o motor a gasolina (gira alto, a 3000 RPM). Aceita biocombustível também. Não misture com cabeçote de injetor.', 'Spark-plug head: on the end of each cylinder, it makes a gasoline engine (revving high, 3000 RPM). Takes biofuel too. Do not mix with injector heads.', host={(0, 0, 0): 'engine_spark_head[facing=up]'}, spin=True)
E('engine_diesel_head', 5, 'Cabeçote com injetor: na ponta de cada cilindro, faz o motor diesel (1800 RPM, mais torque e rendimento). Aceita biocombustível também.', 'Injector head: on the end of each cylinder, it makes a diesel engine (1800 RPM, more torque and efficiency). Takes biofuel too.', host={(0, 0, 0): 'engine_diesel_head[facing=up]'}, spin=True)
engine_ex('engine_diesel_head', ('engine_diesel_head',), 'Um cabeçote na ponta de cada cilindro.', 'One head on the end of every cylinder.')
E('engine_intake', 5, 'Coletor de admissão: encostado nos cabeçotes, dá ar para até 4 cilindros.', 'Intake manifold: against the heads, it feeds air to up to 4 cylinders.', host={(0, 0, 0): 'engine_intake[facing=up]'})
engine_ex('engine_intake', ('engine_intake',), 'Um por fileira de até 4 cilindros, tocando os cabeçotes.', 'One per bank of up to 4 cylinders, touching the heads.')
E('engine_exhaust', 5, 'Coletor de escape: encostado nos cabeçotes, leva os gases de até 4 cilindros.', 'Exhaust manifold: against the heads, it carries the gases of up to 4 cylinders.', host={(0, 0, 0): 'engine_exhaust[facing=up]'})
engine_ex('engine_exhaust', ('engine_exhaust',), 'Um por fileira de até 4 cilindros, tocando os cabeçotes.', 'One per bank of up to 4 cylinders, touching the heads.')
E('engine_cooler', 5, 'Arrefecedor: encostado em qualquer peça do motor, tira calor. Sem o bastante, o motor passa de 120 °C a plena carga e desliga para se proteger; o controlador diz quantos faltam.', 'Cooler: against any part of the engine, it removes heat. Without enough, the engine passes 120 °C at full load and shuts down to protect itself; the controller says how many are missing.', host={(0, 0, 0): 'engine_cooler[facing=up]'}, spin=True)
engine_ex('engine_cooler', ('engine_cooler',), 'Dois arrefecedores embaixo do virabrequim seguram o V8 a plena carga.', 'Two coolers under the crankshaft keep the V8 cool at full load.')
E('engine_fuel_tank', 5, 'Tanque do motor: pelo menos um encostado no motor. O combustível entra no controlador, em galões.', 'Engine fuel tank: at least one touching the engine. Fuel goes into the controller, in canisters.', host={(0, 0, 0): 'engine_fuel_tank[facing=up]'})
E('engine_starter', 5, 'Motor de partida: encostado no virabrequim. Sem ele o motor não é reconhecido.', 'Starter motor: against the crankshaft. Without it the engine is not recognised.', host={(0, 0, 0): 'engine_starter[facing=up]'})
engine_ex('engine_starter', ('engine_starter', 'engine_fuel_tank'), 'Partida embaixo do virabrequim e tanque embaixo do controlador.', 'Starter under the crankshaft and tank under the controller.')
E('engine_mount', 5, 'Base de motor: encostada no motor, corta 10% da vibração (até a metade). Motor que vibra gasta mais depressa: em linha com poucos cilindros vibra mais; V8 e contrapostos são lisos.', 'Engine mount: touching the engine, it cuts 10% of the vibration (up to half). A shaking engine wears faster: inline engines with few cylinders shake most; V8s and opposed engines are smooth.', host={(0, 0, 0): 'engine_mount[facing=up]'})
E('gasoline_canister', 5, 'Galão de gasolina: 3 kg, para motor com cabeçote de vela. Sai do misturador.', 'Gasoline canister: 3 kg, for engines with spark-plug heads. Made in the mixer.', host={(0, 0, 0): 'combustion_engine[facing=south,lit=true]'})
E('diesel_canister', 5, 'Galão de diesel: 3 kg, para motor com cabeçote de injetor. Sai do misturador.', 'Diesel canister: 3 kg, for engines with injector heads. Made in the mixer.', host={(0, 0, 0): 'combustion_engine[facing=south,lit=true]'})
E('biofuel_canister', 5, 'Galão de biocombustível: de cana e sementes no misturador. Serve nos dois tipos de motor, com 15% menos força.', 'Biofuel canister: from sugar cane and seeds in the mixer. Works in both engine types, with 15% less power.', host={(0, 0, 0): 'combustion_engine[facing=south,lit=true]'})

# ===================================================== motor eletrico montado bloco a bloco
def built_motor(sync=False, output=True):
    """Motor de inducao com 3 blocos de rotor, controlador em x = 0 e eixo saindo por oeste; saida extra em x = 4."""
    s = {(0, 0, 0): 'built_motor[facing=south]', (-1, 0, 0): 'shaft[axis=x]', (1, 1, -1): 'motor_casing[facing=north]',
         (1, -1, 0): 'motor_bearing[facing=down]', (2, -1, 0): 'motor_starter[facing=down]', (3, -1, 0): 'motor_inverter[facing=down]', (2, 3, 0): 'motor_fan[facing=up]'}
    for x in range(1, 4):
        s[(x, 0, 0)] = 'motor_rotor[facing=east]'
        s[(x, 1, 0)] = 'motor_stator[facing=up]'
        s[(x, 2, 0)] = 'motor_coil[facing=up]'
        s[(x, 1, 1)] = 'motor_coil[facing=south]'
    if sync:
        s[(1, 0, -1)] = 'motor_exciter[facing=north]'
    if output:
        s[(4, 0, 0)] = 'motor_output'
        s[(5, 0, 0)] = 'shaft[axis=x]'
    return s
MOTOR = built_motor()
MOTOR_SYNC = built_motor(sync=True)
def motor_ex(page, mark, pt, en, scene=MOTOR):
    ex(page, scene, pt, en, mark=[p for p, b in scene.items() if b.split('[')[0] in mark], turn=spin(list(scene)), yaw=215)

E('built_motor', 3, 'Controlador do motor elétrico montado: encoste na ponta do rotor, na linha dele; a força sai pelo outro lado. Ligue cabos em qualquer lado: cada cabo deixa passar uns 16 kW na rede comum, então motor grande pede vários cabos ou alta tensão. Clique e ele diz tipo, classe, kW, RPM, torque e temperatura, ou o que falta; agachado liga e desliga.', 'Built electric motor controller: put it at the end of the rotor, in line with it; power leaves through the other side. Connect cables on any side: each cable carries about 16 kW on the common grid, so a big motor needs several cables or high voltage. Click it to see type, class, kW, RPM, torque and temperature, or what is missing; sneak to switch it on and off.', host={(0, 0, 0): 'built_motor[facing=south]'})
motor_ex('built_motor', ('built_motor',), 'Motor de indução de 36 kW: controlador na ponta do rotor, eixo saindo por fora.', 'A 36 kW induction motor: controller at the end of the rotor, shaft leaving outward.')
E('motor_rotor', 3, 'Bloco de rotor: uma fila reta deles é o eixo do motor. Cada bloco aguenta 120 N·m (uns 22 kW a 1800 RPM); rotor mais comprido segura mais bobinados.', 'Rotor block: a straight row of them is the motor\'s shaft. Each block takes 120 N·m (about 22 kW at 1800 RPM); a longer rotor holds more windings.', host={(0, 0, 0): 'motor_rotor[facing=east]'}, spin=True)
motor_ex('motor_rotor', ('motor_rotor',), 'Três blocos de rotor em fila.', 'Three rotor blocks in a row.')
E('motor_stator', 3, 'Estator: encoste do lado do rotor (até 4 por bloco de rotor, um em cada lado). Ele segura até 2 bobinados.', 'Stator: put it beside the rotor (up to 4 per rotor block, one on each side). It holds up to 2 windings.', host={(0, 0, 0): 'motor_stator[facing=up]'})
motor_ex('motor_stator', ('motor_stator',), 'Um estator em cima de cada bloco de rotor.', 'One stator on top of each rotor block.')
E('motor_coil', 3, 'Bobinado de cobre: encoste num estator. Cada um soma 6 kW, consumo e calor; até 2 por estator.', 'Copper winding: put it against a stator. Each adds 6 kW, power draw and heat; up to 2 per stator.', host={(0, 0, 0): 'motor_coil[facing=up]'})
motor_ex('motor_coil', ('motor_coil',), 'Dois bobinados em cada estator: 6 ao todo, 36 kW.', 'Two windings on each stator: 6 in all, 36 kW.')
E('motor_casing', 3, 'Carcaça magnética: fecha o campo. Precisa de 1 a cada 4 estatores, tocando estator ou bobinado.', 'Magnetic casing: closes the field. Needs 1 for every 4 stators, touching a stator or winding.', host={(0, 0, 0): 'motor_casing[facing=up]'})
E('motor_bearing', 3, 'Mancal de motor: pelo menos um encostado no rotor.', 'Motor bearing: at least one touching the rotor.', host={(0, 0, 0): 'motor_bearing[facing=up]'}, spin=True)
motor_ex('motor_bearing', ('motor_bearing', 'motor_casing'), 'Mancal embaixo do rotor e carcaça ao lado dos estatores.', 'Bearing under the rotor and casing beside the stators.')
E('motor_inverter', 3, 'Inversor de frequência: deixa escolher o giro de 25% a 100% num painel de controle ou controlador programável. O torque fica igual e a potência cai junto com o giro. Também ganha 3% de rendimento.', 'Frequency inverter: lets you choose the speed from 25% to 100% with a control panel or programmable controller. Torque stays the same and power drops with speed. It also adds 3% efficiency.', host={(0, 0, 0): 'motor_inverter[facing=up]'})
E('motor_exciter', 3, 'Excitatriz: encostada no rotor, o motor vira síncrono: giro firme e 91% de rendimento (de indução: 85%). Mas forçado abaixo de 85% do giro, perde o sincronismo em 1 s e desarma por 10 s.', 'Exciter: touching the rotor, the motor becomes synchronous: steady speed and 91% efficiency (induction: 85%). But forced below 85% of its speed, it loses synchronism in 1 s and trips for 10 s.', host={(0, 0, 0): 'motor_exciter[facing=up]'}, spin=True)
motor_ex('motor_exciter', ('motor_exciter',), 'Com a excitatriz no rotor, o mesmo motor fica síncrono.', 'With the exciter on the rotor, the same motor becomes synchronous.', MOTOR_SYNC)
E('motor_starter', 3, 'Partida suave: acima de 30 kW é obrigatória. Sobe a potência em 3 s em vez de 1, para não derrubar a rede.', 'Soft starter: required above 30 kW. It ramps power up over 3 s instead of 1, so the grid does not drop.', host={(0, 0, 0): 'motor_starter[facing=up]'})
E('motor_fan', 3, 'Ventilador de motor: tira calor dos bobinados. Acima de 155 °C o motor desarma até esfriar; o controlador diz quantos faltam para plena carga.', 'Motor fan: removes heat from the windings. Above 155 °C the motor trips until it cools; the controller says how many are missing for full load.', host={(0, 0, 0): 'motor_fan[facing=up]'}, spin=True)
motor_ex('motor_fan', ('motor_fan', 'motor_starter', 'motor_inverter'), 'Ventilador em cima; partida suave e inversor embaixo do rotor.', 'Fan on top; soft starter and inverter under the rotor.')
E('motor_output', 3, 'Saída extra: encoste na outra ponta do rotor, na linha dele. A força se divide igual entre o controlador e as saídas (até 2), cada uma no seu eixo. Dois motores no mesmo eixo somam a força.', 'Extra output: put it at the other end of the rotor, in line with it. Power splits equally between the controller and the outputs (up to 2), each on its own shaft. Two motors on the same shaft add their power.', host={(0, 0, 0): 'motor_output'}, spin=True)
motor_ex('motor_output', ('motor_output',), 'Saída extra na outra ponta: metade da força sai de cada lado.', 'Extra output at the other end: half the power leaves each side.')

# ===================================================== turbinas e maquina a vapor montadas
def built_turbine(kind='steam'):
    s = {(0, 0, 0): 'built_turbine[facing=south]', (-1, 0, 0): 'shaft[axis=x]'}
    for x in range(1, 4):
        s[(x, 0, 0)] = 'turbine_rotor[facing=east]'
        if kind == 'engine':
            s[(x, 1, 0)] = 'turbine_piston[facing=up]'
            s[(x, 0, -1)] = 'turbine_piston[facing=north]'
        else:
            s[(x, 1, 0)] = 'turbine_blades[facing=up]'
            s[(x, -1, 0)] = 'turbine_blades[facing=down]'
    if kind == 'engine':
        s[(1, 2, 0)] = 'turbine_distributor[facing=up]'
        s[(2, 2, 0)] = 'turbine_distributor[facing=up]'
        s[(3, 2, 0)] = 'turbine_expansion_chamber[facing=up]'
    else:
        s[(1, 2, 0)] = 'turbine_casing[facing=up]'
        s[(3, 2, 0)] = 'turbine_casing[facing=up]'
    feed = {'steam': 'turbine_steam_inlet', 'engine': 'turbine_steam_inlet', 'water': 'turbine_water_intake', 'gas': 'turbine_combustor'}[kind]
    s[(1, 0, 1)] = feed + '[facing=south]'
    if kind in ('steam', 'engine'):
        s[(2, 0, 1)] = 'turbine_regulator[facing=south]'
        s[(1, 0, 2)] = 'steam_pipe'
        s[(1, 0, 3)] = 'boiler[facing=south,lit=true]'
    if kind == 'gas':
        for x in range(1, 4):
            s[(x, 0, -1)] = 'turbine_cooling[facing=north]'
    return s
TURB = {k: built_turbine(k) for k in ('steam', 'engine', 'water', 'gas')}
def turb_ex(page, mark, pt, en, kind='steam'):
    scene = TURB[kind]
    ex(page, scene, pt, en, mark=[p for p, b in scene.items() if b.split('[')[0] in mark], turn=spin(list(scene)), yaw=215)

E('built_turbine', 3, 'Controlador de turbina montada: encoste na ponta do rotor, na linha dele; a força sai pelo outro lado. A alimentação decide o tipo: câmara de vapor com pás é turbina a vapor, com pistões é máquina a vapor; tomada d\'água faz turbina hidráulica; câmara de combustão, turbina a gás (ponha os galões no controlador). Clique para ver tipo, estágios, kW, giro do rotor e rendimento; agachado liga e desliga.', 'Built turbine controller: put it at the end of the rotor, in line with it; power leaves through the other side. The feed decides the type: steam chamber with blades is a steam turbine, with pistons a steam engine; a water intake makes a hydraulic turbine; a combustion chamber, a gas turbine (put canisters in the controller). Click to see type, stages, kW, rotor speed and efficiency; sneak to switch on and off.', host={(0, 0, 0): 'built_turbine[facing=south]'})
turb_ex('built_turbine', ('built_turbine',), 'Turbina a vapor de 3 estágios ligada a uma caldeira por cano.', 'A 3-stage steam turbine connected to a boiler by pipe.')
E('turbine_rotor', 3, 'Rotor de turbina: uma fila reta. Cada bloco com pás ou pistões é um estágio de expansão; mais estágios, mais rendimento.', 'Turbine rotor: a straight row. Each block with blades or pistons is an expansion stage; more stages, more efficiency.', host={(0, 0, 0): 'turbine_rotor[facing=east]'}, spin=True)
E('turbine_blades', 3, 'Conjunto de pás: do lado do rotor, até 4 por bloco. Cada um engole 0,05 kg/s de vapor, 0,05 m³/s de água ou dá 12 kW na turbina a gás.', 'Blade set: beside the rotor, up to 4 per block. Each one takes 0.05 kg/s of steam, 0.05 m³/s of water or gives 12 kW in a gas turbine.', host={(0, 0, 0): 'turbine_blades[facing=up]'})
turb_ex('turbine_blades', ('turbine_blades',), 'Pás em cima e embaixo de cada bloco de rotor: 6 conjuntos, 3 estágios.', 'Blades above and below each rotor block: 6 sets, 3 stages.')
E('turbine_casing', 3, 'Carcaça de turbina: uma a cada 4 conjuntos de pás, tocando as pás. Também tira um pouco do calor da turbina a gás.', 'Turbine casing: one for every 4 blade sets, touching the blades. It also removes a little heat from the gas turbine.', host={(0, 0, 0): 'turbine_casing[facing=up]'})
E('turbine_steam_inlet', 3, 'Câmara de alimentação de vapor: ligue canos das caldeiras nela. Várias caldeiras dividem o trabalho. O condensador vai num cano ligado a uma carcaça (ou a um distribuidor, na máquina de pistões).', 'Steam feed chamber: connect boiler pipes to it. Several boilers share the work. The condenser goes on a pipe connected to a casing (or a distributor, on the piston engine).', host={(0, 0, 0): 'turbine_steam_inlet[facing=up]'})
turb_ex('turbine_steam_inlet', ('turbine_steam_inlet', 'steam_pipe', 'boiler'), 'Câmara de vapor ligada à caldeira por um cano.', 'Steam chamber connected to the boiler by a pipe.')
E('turbine_regulator', 3, 'Regulador de pressão: obrigatório nas máquinas a vapor. Fecha o vapor quando o eixo passa de 260 RPM; acima de 420 RPM a máquina desarma.', 'Pressure regulator: required on steam machines. It closes the steam when the shaft passes 260 RPM; above 420 RPM the machine trips.', host={(0, 0, 0): 'turbine_regulator[facing=up]'}, spin=True)
E('turbine_piston', 3, 'Conjunto de pistões a vapor: do lado do rotor, até 2 por bloco. Com câmara de vapor vira a máquina a vapor clássica: gira devagar e rende 55%.', 'Steam piston set: beside the rotor, up to 2 per block. With a steam chamber it makes the classic steam engine: slow-turning, 55% efficient.', host={(0, 0, 0): 'turbine_piston[facing=up]'}, spin=True)
turb_ex('turbine_piston', ('turbine_piston',), 'Máquina a vapor de 6 pistões.', 'A 6-piston steam engine.', 'engine')
E('turbine_distributor', 3, 'Distribuidor de vapor: leva vapor aos pistões, um a cada 4, tocando os pistões.', 'Steam distributor: carries steam to the pistons, one for every 4, touching them.', host={(0, 0, 0): 'turbine_distributor[facing=up]'}, spin=True)
E('turbine_expansion_chamber', 3, 'Câmara de expansão: o vapor que sai dos pistões se expande de novo. Cada uma soma 10% de rendimento, até 2.', 'Expansion chamber: steam leaving the pistons expands again. Each adds 10% efficiency, up to 2.', host={(0, 0, 0): 'turbine_expansion_chamber[facing=up]'})
turb_ex('turbine_expansion_chamber', ('turbine_distributor', 'turbine_expansion_chamber'), 'Distribuidores e câmara de expansão em cima dos pistões.', 'Distributors and expansion chamber above the pistons.', 'engine')
E('turbine_water_intake', 3, 'Tomada d\'água: a coluna de água em cima dela (até 32 blocos) é a queda. Potência = 1000 × 9,81 × altura × vazão × rendimento.', 'Water intake: the water column above it (up to 32 blocks) is the head. Power = 1000 × 9.81 × height × flow × efficiency.', host={(0, 0, 0): 'turbine_water_intake[facing=up]'})
turb_ex('turbine_water_intake', ('turbine_water_intake',), 'Turbina hidráulica: ponha água em cima da tomada.', 'Hydraulic turbine: put water above the intake.', 'water')
E('turbine_combustor', 3, 'Câmara de combustão: queima os galões guardados no controlador (gasolina, diesel ou biocombustível). Turbina a gás gira rápido e rende de 26% a 40%.', 'Combustion chamber: burns the canisters kept in the controller (gasoline, diesel or biofuel). A gas turbine spins fast and is 26% to 40% efficient.', host={(0, 0, 0): 'turbine_combustor[facing=up]'})
turb_ex('turbine_combustor', ('turbine_combustor',), 'Turbina a gás de 3 estágios.', 'A 3-stage gas turbine.', 'gas')
E('turbine_cooling', 3, 'Refrigeração de turbina: tira 15 kW de calor da turbina a gás. Sem o bastante, a turbina só libera parte da potência; o controlador diz quantas faltam.', 'Turbine cooling: removes 15 kW of heat from the gas turbine. Without enough, the turbine releases only part of its power; the controller says how many are missing.', host={(0, 0, 0): 'turbine_cooling[facing=up]'}, spin=True)
turb_ex('turbine_cooling', ('turbine_cooling',), 'Três refrigerações atrás do rotor seguram a turbina a gás.', 'Three coolers behind the rotor keep the gas turbine cool.', 'gas')

# ===================================================== motor naval e nucleos energeticos
E('marine_engine', 7, 'Motor naval: 1500 kW, 1100 kg, 1024 carvões. Grande, lento e econômico; o trocador de calor com a água do mar o esfria sem radiador. Liga na hélice de barco do mesmo jeito que os outros motores.', 'Marine engine: 1500 kW, 1100 kg, 1024 coal. Large, slow and economical; the seawater heat exchanger cools it without a radiator. It drives the boat screw just like the other engines.', host={(0, 0, 0): 'marine_engine[facing=north]'})
def energy_core(kind='flux', electric=False):
    core = {'hydrogen': 'core_hydrogen_core', 'flux': 'core_flux_core', 'aether': 'core_aether_core'}[kind]
    s = {(0, 0, 0): 'energy_core[facing=south]', (0, 0, -1): 'shaft[axis=z]'}
    for x in range(1, 3):
        s[(x, 0, 0)] = core + '[facing=up]'
        s[(x, 1, 0)] = 'core_chamber[facing=up]'
        s[(x, 0, 1)] = 'core_cooling[facing=south]'
    s[(1, -1, 0)] = 'core_converter[facing=down]'
    s[(2, -1, 0)] = 'core_converter[facing=down]'
    if kind == 'hydrogen':
        s[(3, 0, 0)] = 'core_feed[facing=east]'
    else:
        s[(3, 0, 0)] = 'core_safety[facing=east]'
        s[(1, 0, -1)] = 'core_stabilizer[facing=north]'
        s[(2, 0, -1)] = 'core_stabilizer[facing=north]'
        s[(1, 2, 0)] = 'core_monitor[facing=up]'
    if kind == 'aether':
        for x in range(1, 3):
            s[(x, 1, 1)] = 'core_cooling[facing=up]'
            s[(x, -1, 1)] = 'core_cooling[facing=down]'
    if electric:
        s[(0, 1, 0)] = 'core_transmitter[facing=up]'
        del s[(0, 0, -1)]
    return s
CORES = {k: energy_core(k) for k in ('hydrogen', 'flux', 'aether')}
CORES['wire'] = energy_core('flux', electric=True)
def core_ex(page, mark, pt, en, kind='flux'):
    scene = CORES[kind]
    ex(page, scene, pt, en, mark=[p for p, b in scene.items() if b.split('[')[0] in mark], turn=spin(list(scene)), yaw=215)

E('energy_core', 3, 'Controlador de núcleo energético: os blocos do núcleo encostam nele. O bloco de núcleo decide o tipo: hidrogênio, fluxo experimental ou éter (fictício). A força sai num eixo atrás do controlador, ou nos cabos com um transmissor. Ponha o combustível nele; um painel de controle escolhe o nível de 10% a 100%.', 'Energy core controller: the core blocks attach to it. The core block decides the type: hydrogen, experimental flux or aether (fictional). Power leaves on a shaft behind the controller, or on the cables with a transmitter. Put fuel in it; a control panel picks the level from 10% to 100%.', host={(0, 0, 0): 'energy_core[facing=south]'})
core_ex('energy_core', ('energy_core',), 'Núcleo de fluxo com 2 núcleos: 160 kW no eixo.', 'A flux core with 2 cores: 160 kW on the shaft.')
E('core_hydrogen_core', 3, 'Núcleo de conversão a hidrogênio: 20 kW de saída cada, rendimento 55%, sem chama. Gasta cilindros de hidrogênio (60 MJ cada) e precisa do módulo de alimentação.', 'Hydrogen conversion core: 20 kW of output each, 55% efficient, no flame. Burns hydrogen cylinders (60 MJ each) and needs the feed module.', host={(0, 0, 0): 'core_hydrogen_core[facing=up]'})
core_ex('core_hydrogen_core', ('core_hydrogen_core', 'core_feed'), 'Célula de hidrogênio: núcleos, câmaras e o módulo de alimentação.', 'Hydrogen cell: cores, chambers and the feed module.', 'hydrogen')
E('core_flux_core', 3, 'Núcleo de potência experimental: 80 kW cada, rendimento 80%. Gasta células de fluxo (200 MJ). É instável: pede um estabilizador por núcleo e o controle de segurança.', 'Experimental power core: 80 kW each, 80% efficient. Burns flux cells (200 MJ). It is unstable: needs one stabilizer per core and the safety control.', host={(0, 0, 0): 'core_flux_core[facing=up]'}, spin=True)
E('core_aether_core', 3, 'Núcleo de éter: uma fonte inteiramente fictícia do jogo. 300 kW de calor cada, 105 kW de saída (35%). Uma barra de éter dura quase 3 horas a plena carga. Pede meio estabilizador por núcleo, controle de segurança e muita refrigeração.', 'Aether core: a fully fictional energy source of the game. 300 kW of heat each, 105 kW of output (35%). One aether rod lasts almost 3 hours at full load. Needs half a stabilizer per core, safety control and plenty of cooling.', host={(0, 0, 0): 'core_aether_core[facing=up]'}, spin=True)
core_ex('core_aether_core', ('core_aether_core', 'core_cooling'), 'Núcleo de éter: 6 refrigerações para 2 núcleos.', 'Aether core: 6 coolers for 2 cores.', 'aether')
E('core_chamber', 3, 'Câmara do núcleo (de conversão, experimental ou de contenção): cada bloco de núcleo precisa encostar numa.', 'Core chamber (conversion, experimental or containment): every core block must touch one.', host={(0, 0, 0): 'core_chamber[facing=up]'})
core_ex('core_chamber', ('core_chamber',), 'Uma câmara em cima de cada núcleo.', 'One chamber on top of each core.')
E('core_stabilizer', 3, 'Estabilizador: segura a instabilidade. Faltando, ela sobe 4% por segundo para cada um que falta; em 100% o controle de segurança desliga o núcleo por 30 s. Nada explode.', 'Stabilizer: holds instability down. When some are missing it rises 4% per second for each one; at 100% the safety control shuts the core down for 30 s. Nothing explodes.', host={(0, 0, 0): 'core_stabilizer[facing=up]'}, spin=True)
core_ex('core_stabilizer', ('core_stabilizer', 'core_safety'), 'Dois estabilizadores para dois núcleos de fluxo, e o controle de segurança na ponta.', 'Two stabilizers for two flux cores, and the safety control at the end.')
E('core_cooling', 3, 'Refrigeração avançada: tira 60 kW de calor. Sem o bastante, o núcleo só libera parte da potência.', 'Advanced cooling: removes 60 kW of heat. Without enough, the core releases only part of its power.', host={(0, 0, 0): 'core_cooling[facing=up]'}, spin=True)
E('core_converter', 3, 'Conversor energético: passa até 100 kW para a saída. Ponha quantos a potência pedir.', 'Energy converter: passes up to 100 kW to the output. Add as many as the power needs.', host={(0, 0, 0): 'core_converter[facing=up]'}, spin=True)
core_ex('core_converter', ('core_converter',), 'Dois conversores embaixo dos núcleos.', 'Two converters under the cores.')
E('core_transmitter', 3, 'Transmissor de potência: com ele a saída vai para os cabos ligados no controlador, em vez do eixo. Uma fonte de 126 V que cai uns 10% na potência nominal.', 'Power transmitter: with it the output goes to the cables connected to the controller instead of the shaft. A 126 V source that sags about 10% at rated power.', host={(0, 0, 0): 'core_transmitter[facing=up]'})
core_ex('core_transmitter', ('core_transmitter',), 'Com o transmissor em cima do controlador, a saída vai para os cabos.', 'With the transmitter on the controller, the output goes to the cables.', 'wire')
E('core_monitor', 3, 'Monitoramento do núcleo: o controlador passa a mostrar instabilidade, combustível guardado e quanto dura o item aberto.', 'Core monitor: the controller also shows instability, stored fuel and how long the open item lasts.', host={(0, 0, 0): 'core_monitor[facing=up]'})
E('core_safety', 3, 'Controle de segurança: obrigatório nos núcleos instáveis (fluxo e éter). Desliga o núcleo antes de passar do limite.', 'Safety control: required on unstable cores (flux and aether). It shuts the core down before it goes over the limit.', host={(0, 0, 0): 'core_safety[facing=up]'})
E('core_feed', 3, 'Módulo de alimentação: leva o hidrogênio até a célula. Obrigatório no núcleo de hidrogênio.', 'Feed module: carries hydrogen to the cell. Required on the hydrogen core.', host={(0, 0, 0): 'core_feed[facing=up]'})
E('flux_cell', 3, 'Célula de fluxo: 200 MJ para o núcleo de potência experimental. Sai do misturador.', 'Flux cell: 200 MJ for the experimental power core. Made in the mixer.', host={(0, 0, 0): 'energy_core[facing=south]'})
E('aether_rod', 3, 'Barra de éter (fictícia): 3 GJ para o núcleo de éter. Sai do misturador, com ametista, pérola do fim e ouro.', 'Aether rod (fictional): 3 GJ for the aether core. Made in the mixer, from amethyst, ender pearl and gold.', host={(0, 0, 0): 'energy_core[facing=south]'})

# ===================================================== painel industrial
E('industrial_panel', 3, 'Painel industrial: encoste num controlador de motor montado (combustão, elétrico, turbina ou núcleo) e clique. Mostra RPM, torque, potência, consumo, temperatura, eficiência, carga, desgaste, componentes, o que falta e alertas. Liga, desliga, inicializa, regula potência, RPM e prioridade, liga a proteção automática e faz a manutenção (gasta uma barra de ferro).', 'Industrial panel: place it against a built engine controller (combustion, electric, turbine or core) and click. It shows RPM, torque, power, consumption, temperature, efficiency, load, wear, components, what is missing and alerts. It switches on and off, starts, sets power, RPM and priority, toggles automatic protection and services the engine (uses one iron ingot).', host={(0, 0, 0): 'industrial_panel[facing=south]'})
ex('industrial_panel', {(0, 0, 0): 'built_motor[facing=south]', (0, 1, 0): 'industrial_panel[facing=south]', (-1, 0, 0): 'shaft[axis=x]', **{(x, 0, 0): 'motor_rotor[facing=east]' for x in range(1, 3)}, **{(x, 1, 0): 'motor_stator[facing=up]' for x in range(1, 3)}, **{(x, 2, 0): 'motor_coil[facing=up]' for x in range(1, 3)}, (1, 1, -1): 'motor_casing[facing=north]', (1, -1, 0): 'motor_bearing[facing=down]'}, 'Painel em cima do controlador do motor elétrico.', 'Panel on top of the electric motor controller.', mark=[(0, 1, 0)], yaw=215)

# ===================================================== exoarmadura
E('exo_helmet', 2, 'Capacete da exoarmadura MK-I: aço com viseira, 3 de armadura e 4 kg. Protege mesmo com a estrutura destruída (25%). Os sensores e o visor eletrônico chegam com a energia.', 'Exo-armor helmet MK-I: steel with a visor, 3 armor, 4 kg. Still protects with the structure wrecked (25%). Sensors and the electronic visor come with power.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_chestplate', 2, 'Peitoral da exoarmadura MK-I: o centro da armadura, 7 de armadura e 14 kg. Leva as braçadeiras montadas; agachado com ele na mão, solta elas. Com calças e botas juntas, a estrutura passa 30% do peso para o chão. Leva uma bateria básica ou avançada nas costas: vestido, clique no ar com ela; agachado com ele na mão, tira (primeiro a bateria, depois as braçadeiras). A bateria alimenta o processador (12 W), o visor (6 W), o sensor térmico (3 W), a identificação (10 W) e a visão noturna (8 W). Tecla vírgula troca o perfil, ponto liga a visão noturna.', 'Exo-armor chestplate MK-I: the core of the armor, 7 armor, 14 kg. Carries the mounted arm braces; sneak with it in hand to remove them. With leggings and boots, the frame sends 30% of the weight to the ground. Carries a basic or advanced battery on the back: wearing it, click the air with the battery; sneak with it in hand to remove (battery first, then the arm braces). The battery powers the processor (12 W), visor (6 W), thermal sensor (3 W), identification (10 W) and night vision (8 W). Comma cycles the profile, period toggles night vision.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_arms', 2, 'Braçadeiras da exoarmadura MK-I: atuadores dos ombros e proteção dos antebraços. O jogo não tem espaço para braços, então elas vão montadas no peitoral vestido: clique com elas na mão.', 'Exo-armor arm braces MK-I: shoulder actuators and forearm guards. The game has no arm slot, so they mount on the worn chestplate: click with them in hand.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_leggings', 2, 'Calças da exoarmadura MK-I: pistões nos joelhos que amortecem 900 J por queda sem energia, como uma mola. O amortecedor gasta com o uso, e andar gasta as juntas devagar.', 'Exo-armor leggings MK-I: knee pistons that absorb 900 J per fall with no power, like a spring. The damper wears with use, and walking slowly wears the joints.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_boots', 2, 'Botas da exoarmadura MK-I: amortecedor no calcanhar (600 J por queda) e solas de borracha. Junto com as calças, uma queda de 10 blocos vira uma de uns 8,6.', 'Exo-armor boots MK-I: heel damper (600 J per fall) and rubber soles. With the leggings, a 10-block fall becomes about 8.6.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_charger', 2, 'Carregador mecânico da exoarmadura: ligue um eixo por baixo ou pelo lado e suba nele com o peitoral vestido. A rotação do eixo carrega o volante das costas (60 kJ, até 2 kW): o eixo sente o torque P/ω, como qualquer máquina. O volante move os atuadores sem bateria e perde 0,2% por segundo parado.', 'Exo-armor mechanical charger: connect a shaft from below or the side and step on it wearing the chestplate. The shaft rotation charges the flywheel on the back (60 kJ, up to 2 kW): the shaft feels the torque P/ω like any machine. The flywheel drives the actuators without a battery and loses 0.2% per second idle.', host={(0, 0, 0): 'exo_charger', (0, 0, 1): 'shaft[axis=z]'})
E('exo_module_aux_battery', 2, 'Módulo: bateria auxiliar. +300 kJ. Segura a bateria principal acima de 90% (até 400 W) e recarrega dela quando está cheia. 6 kg.', 'Module: Auxiliary Battery. +300 kJ. Keeps the main battery above 90% (up to 400 W) and recharges from it when full. 6 kg.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_mech_amplifier', 2, 'Módulo: amplificador mecânico. Redutor 1:1,5 nas articulações da peça: 50% a mais de torque, com 5% de perda. 3 kg.', 'Module: Mechanical Amplifier. 1:1.5 reducer on the piece joints: 50% more torque, 5% loss. 3 kg.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_thruster', 2, 'Módulo: propulsor. Ventoinha elétrica com capacitor de 15 kJ (recarrega a 1 kW): salto mais alto, impulso para a frente (tecla R), planar segurando o pulo e freio de queda. Gasta a energia do movimento (m·g·h, ½·m·v²) / 30%; o resto esquenta e trava a 150 °C. Agachado, não dispara.', 'Module: Thruster. Electric fan with a 15 kJ capacitor (recharges at 1 kW): higher jumps, forward dash (R key), hovering while holding jump and a fall brake. Spends the motion energy (m·g·h, ½·m·v²) / 30%; the rest heats and locks at 150 °C. Not while sneaking.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_cooler', 2, 'Módulo: refrigerador. Radiador com ventoinha: tira 4 W/K a mais dos motores (metade sem energia). 15 W.', 'Module: Cooler. Radiator with a fan: removes 4 W/K more from the motors (half without power). 15 W.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_adv_sensor', 2, 'Módulo: sensor avançado. Identificação até 64 blocos, armadura do alvo e aviso de hostis num raio de 16 blocos. 8 W.', 'Module: Advanced Sensor. Identification up to 64 blocks, target armor and a warning of hostiles within 16 blocks. 8 W.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_magnet', 2, 'Módulo: magnetizador. Puxa os itens do chão até 6 blocos, se couberem no inventário. Os que você jogou ficam. ~30 W por item.', 'Module: Magnetizer. Pulls ground items within 6 blocks if they fit in the inventory. Ones you threw stay. ~30 W per item.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_plating', 2, 'Módulo: blindagem adicional. Placa de aço por cima da peça: +2 de armadura e estrutura um terço maior. Até 2 por peça. 5 kg.', 'Module: Extra Plating. Steel plate over the piece: +2 armor and a third more structure. Up to 2 per piece. 5 kg.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_storage', 2, 'Módulo: armazenamento. 9 espaços dentro da peça. Abra com a tecla da exoarmadura (padrão: ponto e vírgula). Tirar o módulo derruba o que tiver dentro.', 'Module: Storage. 9 slots inside the piece. Open with the exo-armor key (default: semicolon). Removing the module drops what is inside.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_auto_repair', 2, 'Módulo: reparador automático. Conserta a peça mais amassada: 0,5% por segundo, gastando chapas de aço do inventário (10% cada) e 150 W.', 'Module: Auto Repair. Repairs the most dented piece: 0.5% per second, using steel plates from the inventory (10% each) and 150 W.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_module_stabilizer', 2, 'Módulo: estabilizador. Giroscópio: 15% de resistência a empurrão e amortecedor da peça 25% maior. 2 kg.', 'Module: Stabilizer. Gyroscope: 15% knockback resistance and a 25% bigger damper on the piece. 2 kg.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_visor', 2, 'Componente: visor de microLED. O visor gasta 3 W em vez de 6.', 'Part: MicroLED Visor. The visor uses 3 W instead of 6.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_sensors', 2, 'Componente: sensores de longo alcance. Identificação 16 blocos mais longe.', 'Part: Long-Range Sensors. Identification 16 blocks farther.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_processor', 2, 'Componente: processador eficiente. O processador gasta 7 W em vez de 12.', 'Part: Efficient Processor. The processor uses 7 W instead of 12.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_core', 2, 'Componente: núcleo de recuperação. Pousos devolvem 40% em vez de 30%, descidas 14% em vez de 10%.', 'Part: Recovery Core. Landings return 40% instead of 30%, descents 14% instead of 10%.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_compartment', 2, 'Componente: suporte reforçado da bateria. A estrutura carrega metade do peso da bateria.', 'Part: Reinforced Battery Mount. The frame carries half the battery weight.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_distributor', 2, 'Componente: distribuidor de energia. Os motores podem usar 20% a mais da bateria que o perfil deixa.', 'Part: Power Distributor. The motors can take 20% more of the battery than the profile allows.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_actuators', 2, 'Componente: atuadores reforçados. Ombro, cotovelo e punho com 40% a mais de torque.', 'Part: Reinforced Actuators. Shoulder, elbow and wrist with 40% more torque.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_tools', 2, 'Componente: ferramentas integradas. Mineração até 45% mais rápida em vez de 30%.', 'Part: Integrated Tools. Mining up to 45% faster instead of 30%.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_arm_stabilizers', 2, 'Componente: estabilizadores de braço. Os braços gastam 30% menos.', 'Part: Arm Stabilizers. The arms wear 30% less.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_pistons', 2, 'Componente: pistões hidráulicos. Quadril e joelho com 40% a mais de torque.', 'Part: Hydraulic Pistons. Hip and knee with 40% more torque.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_dampers', 2, 'Componente: amortecedores grandes. O amortecedor das calças segura 55% a mais.', 'Part: Large Dampers. The leggings damper holds 55% more.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_controllers', 2, 'Componente: controladores de motor. Motores das pernas com 86% de rendimento em vez de 80%.', 'Part: Motor Controllers. Leg motors at 86% efficiency instead of 80%.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_soles', 2, 'Componente: solas reforçadas. Calças e botas gastam 40% menos.', 'Part: Reinforced Soles. Leggings and boots wear 40% less.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_contact_sensors', 2, 'Componente: sensores de contato. Sabem quando o pé vai tocar o chão: amortecedor das botas 50% maior.', 'Part: Contact Sensors. Know when the foot will touch down: boots damper 50% bigger.', host={(0, 0, 0): 'assembler[facing=east]'})
E('exo_part_aux_thrusters', 2, 'Componente: propulsores auxiliares. Meio propulsor a mais nos pés.', 'Part: Auxiliary Thrusters. Half a thruster more at the feet.', host={(0, 0, 0): 'assembler[facing=east]'})

# ===================================================== decoracao (gerado por tools/art/deco.py)
DECO = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'deco_entries.json')))
for d in DECO:
    E(d['id'], 9, d['pt'], d['en'], host={(0, 0, 0): d['host']})
for fam in dict.fromkeys(d['family'] for d in DECO):
    kinds = {d['kind']: d['id'] for d in DECO if d['family'] == fam}
    if not ({'stairs', 'slab', 'wall'} & set(kinds)):
        continue
    scene = {(0, 0, 0): fam, (0, 1, 0): fam}
    if 'stairs' in kinds: scene[(1, 0, 0)] = f"{kinds['stairs']}[facing=west,half=bottom,shape=straight]"
    if 'slab' in kinds: scene[(-1, 0, 0)] = f"{kinds['slab']}[type=bottom]"
    if 'wall' in kinds: scene.update({(0, 0, 1): f"{kinds['wall']}[up=true,north=low]", (0, 0, 2): f"{kinds['wall']}[up=true,south=low]"})
    ex(fam, scene, 'O bloco cheio com as variantes da família.', 'The full block with the family variants.', yaw=215)

ex('ship_screw', {(0, 0, 0): 'ship_screw[facing=north]', (0, 0, 1): 'stern_tube[axis=z]'}, 'Ela só empurra tudo com água em volta do disco inteiro: deixe uns quatro blocos livres do eixo para cada lado, abaixo do fundo do casco. Um eixo vedado atravessa o casco até ela.', 'It only pushes fully with water around the whole disc: leave about four clear blocks from the shaft on each side, below the bottom of the hull. A sealed stern tube takes the shaft through the hull.', yaw=200)
