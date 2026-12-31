"""As licoes: blocos de cada passo, o que se mexe e o texto em portugues e ingles. Posicoes (x, y, z) como no jogo: +z = sul."""
FAST = 20.0  # eixo; a tela mostra cinco vezes mais devagar, como no jogo

def row(a, b, state):
    """Todos os blocos entre dois cantos."""
    return {(x, y, z): state for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1) for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1) for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1)}
def turning(cells, rate, *also): return {p: (rate, rate) for p in (*cells, *also)}

# ---------- 1 energia ----------
E, S1, S2, P = (0, 0, 0), (1, 0, 0), (2, 0, 0), (3, 0, 0)
power = dict(id='power', icon='fuel_engine', items=['fuel_engine', 'shaft', 'press'], title=('Motor, eixo e máquina', 'Engine, shaft and machine'), steps=[
    dict(add={E: 'fuel_engine[facing=west,lit=false]'}, mark=[E], text=('Tudo começa num motor a combustível. O eixo dele sai por trás, do lado oposto ao da fornalha.', 'Everything starts with a fuel engine. Its shaft comes out of the back, opposite the firebox.')),
    dict(add={S1: 'shaft[axis=x]', S2: 'shaft[axis=x]'}, mark=[S1, S2], text=('Eixos levam a rotação em linha reta. Sem encostar ponta com ponta, nada gira.', 'Shafts carry rotation in a straight line. Nothing turns unless their ends touch.')),
    dict(add={P: 'press[facing=east]'}, mark=[P], text=('A máquina também recebe o eixo por trás. Ponha a prensa de costas para o motor.', 'The machine also takes the shaft from behind. Place the press with its back to the engine.')),
    dict(add={E: 'fuel_engine[facing=west,lit=true]'}, turn=turning((E, S1, S2, P), FAST), text=('Clique no motor com carvão e na prensa com um lingote. Com a mão vazia, você pega o que ficou pronto e lê o estado da máquina.', 'Click the engine with coal and the press with an ingot. With an empty hand you collect the result and read the machine\'s status.')),
])

# ---------- sem combustivel ----------
WH, GW, LW, HC = (0, 1, 0), (0, 1, -1), (0, 1, -2), (3, 1, 0)
fall = {(2, 3, 0): 'minecraft:water', (2, 2, 0): 'minecraft:stone_bricks', (3, 3, 0): 'minecraft:stone_bricks', (1, 3, 0): 'minecraft:water[level=1]', **{(1, y, 0): 'minecraft:water[level=8]' for y in (2, 1, 0)}, (1, -1, 0): 'minecraft:stone_bricks', (3, 1, -1): 'generator[facing=north]', (3, 1, -2): 'electric_lamp[level=15]'}
free = dict(id='free', icon='water_wheel', items=['hand_crank', 'water_wheel', 'large_water_wheel'], title=('Manivela e roda de água', 'Hand crank and water wheel'), steps=[
    dict(add={HC: 'hand_crank[facing=south]', (3, 1, -1): 'generator[facing=north]', (3, 1, -2): 'electric_lamp[level=15]'}, mark=[HC], turn=turning((HC, (3, 1, -1)), FAST),
         text=('Sem motor? Segure o clique na manivela, com a mão vazia. Ela move um gerador e uma lâmpada, ou uma máquina leve. Agachado, gira ao contrário. Dá um pouco de fome.', 'No engine yet? Hold right click on the hand crank with an empty hand. It drives a generator and a lamp, or a light machine. Sneak to turn the other way. It makes you a little hungry.')),
    dict(add={WH: 'water_wheel[axis=z]', GW: 'generator[facing=north]', LW: 'electric_lamp[level=15]', **fall}, mark=[WH], turn=turning((WH, GW), FAST),
         text=('A roda de água gira de graça. Faça a água cair num dos lados dela: uma queda de um bloco de largura já dá força total. Traga-a por um canal; solta no ar, ela se espalha e empurra dos dois lados.', 'The water wheel turns for free. Let water fall on one side of it: a waterfall one block wide already gives full power. Bring it in a channel; loose in the air, it spreads and pushes on both sides.')),
    dict(mark=[WH], turn=turning((WH, GW), FAST),
         text=('A pequena ocupa 3 blocos de altura e dá até 3 kW; a grande, 5 blocos e 9 kW. Deixe livre todo o espaço em volta: um bloco no caminho a trava.', 'The small one is 3 blocks tall and gives up to 3 kW; the large one is 5 blocks and 9 kW. Keep all the space around it clear: a block in the way stops it.')),
])

# ---------- 2 engrenagens ----------
C1, C2, BIG, PA, PB = (1, 0, 0), (1, 0, 1), (1, 1, 2), (2, 1, 2), (2, 1, 5)
gears = dict(id='gears', yaw=-40, icon='cogwheel', items=['cogwheel', 'large_cogwheel', 'reverser', 'pulley', 'drive_belt', 'clutch', 'speed_controller'], title=('Engrenagens e correias', 'Gears and belts'), steps=[
    dict(add={(0, 0, 0): 'fuel_engine[facing=west,lit=true]', C1: 'cogwheel[axis=x]', C2: 'cogwheel[axis=x]'}, mark=[C1, C2], turn={**turning(((0, 0, 0), C1), FAST), C2: -FAST},
         text=('Duas engrenagens lado a lado giram ao contrário uma da outra, na mesma velocidade.', 'Two gears side by side turn opposite ways at the same speed.')),
    dict(add={BIG: 'large_cogwheel[axis=x]'}, mark=[BIG], turn={**turning(((0, 0, 0), C1), FAST), C2: -FAST, BIG: FAST / 2},
         text=('A grande encaixa na pequena em diagonal. Ela gira na metade da velocidade, com o dobro da força. Ao contrário, ganha velocidade e perde força.', 'The large gear meshes with a small one diagonally. It turns at half the speed with twice the torque. The other way round you gain speed and lose torque.')),
    dict(add={PA: 'pulley[axis=x]', PB: 'pulley[axis=x]', (3, 1, 5): 'shaft[axis=x]'}, mark=[PA, PB], belts=[(PA, PB)], turn={**turning(((0, 0, 0), C1), FAST), C2: -FAST, **{p: FAST / 2 for p in (BIG, PA, PB, (3, 1, 5))}},
         text=('Para levar a rotação longe, clique em duas polias com uma correia ou corrente. O sentido e a velocidade continuam iguais.', 'To carry rotation further, click two pulleys with a belt or chain. Direction and speed stay the same.')),
    dict(add={(2, 0, 0): 'cardan[facing=west,turn=up]', (2, 1, 0): 'shaft[axis=y]', (2, 2, 0): 'shaft[axis=y]'}, mark=[(2, 0, 0)], belts=[(PA, PB)],
         turn={**turning(((0, 0, 0), C1, (2, 0, 0), (2, 1, 0), (2, 2, 0)), FAST), C2: -FAST, **{p: FAST / 2 for p in (BIG, PA, PB, (3, 1, 5))}},
         text=('O eixo de curva vira a rotação para o lado, para cima ou para baixo. O inversor troca o sentido, a embreagem desliga com redstone e o variador muda a velocidade.', 'The corner shaft bends rotation sideways, up or down. The reverser flips direction, the clutch disconnects with redstone and the speed controller changes speed.')),
])

# ---------- carda ----------
KE, KA, KB, KC = (-2, 0, -1), (-1, 0, -1), (2, 1, 1), (2, 0, 2)
cardan = dict(id='cardan', icon='drive_joint', items=['drive_joint', 'driveshaft', 'reinforced_driveshaft', 'heavy_driveshaft', 'cardan'], title=('Cardã e curvas', 'Cardan joints and corners'), steps=[
    dict(add={KE: 'fuel_engine[facing=west,lit=true]', KA: 'drive_joint[facing=east]', KB: 'drive_joint[facing=west]', (3, 1, 1): 'shaft[axis=x]'}, mark=[KA, KB], belts=[(KA, KB)], turn=turning((KE, KA, KB, (3, 1, 1)), FAST),
         text=('O cardã leva a rotação na diagonal. Prenda um em cada ponta de eixo, apontando um para o outro, e clique nos dois com uma barra. Agachado, com a mão vazia, você a tira.', 'The cardan joint carries rotation diagonally. Put one on each shaft end, pointing at each other, and click both with a driveshaft. Sneak with an empty hand to take it back.')),
    dict(remove=[KB, (3, 1, 1)], add={KC: 'drive_joint[facing=north]', (2, 0, 3): 'shaft[axis=z]'}, mark=[KC], belts=[(KA, KC)], turn=turning((KE, KA, KC, (2, 0, 3)), FAST),
         text=('Ele também muda de direção: cada cardã dobra até 60 graus. A barra comum alcança 5 blocos; a reforçada, 10; a pesada, 15.', 'It can change direction too: each joint bends up to 60 degrees. The plain driveshaft reaches 5 blocks, the reinforced one 10 and the heavy one 15.')),
])

# ---------- 3 linha de producao ----------
belt = row((0, 0, 1), (3, 0, 1), 'conveyor[facing=west]'); L1 = (0, 0, 0); tools = {(0, 0, 2): 'crusher[facing=south]', (1, 0, 2): 'grinder[facing=south]', (2, 0, 2): 'press[facing=south]', (3, 0, 2): 'mixer[facing=south]'}
line = dict(id='line', icon='conveyor', items=['conveyor', 'item_elevator', 'item_chute', 'sorter', 'splitter', 'crusher', 'shredder', 'grinder', 'mixer', 'separator', 'compactor', 'item_loader', 'dispatcher', 'container', 'storage_bin'], title=('Linha de produção', 'Production line'), steps=[
    dict(add={L1: 'fuel_engine[facing=north,lit=true]', **belt}, mark=list(belt), turn={L1: FAST, **{p: (0, 1.2) for p in belt}}, text=('A esteira leva itens e também passa a rotação para os quatro lados. Um motor só move a fila inteira.', 'Conveyors move items and also pass rotation to all four sides. One engine drives the whole row.')),
    dict(add=tools, mark=list(tools), turn={L1: FAST, **{p: (0, 1.2) for p in belt}}, text=('Encoste as máquinas de costas para a esteira. Cada uma pede força: se o motor for fraco para todas, elas ficam lentas.', 'Put machines with their backs against the belt. Each one needs power: if the engine is too weak for all of them, they slow down.')),
    dict(turn={L1: FAST, **{p: (0, 1.2) for p in belt}, **turning(tools, FAST)}, text=('O britador e o moedor transformam minério em mais metal do que a fornalha. Ponha os itens com um clique, ou com o carregador tirando de um baú.', 'The crusher and grinder get more metal from ore than a furnace does. Insert items by clicking, or let a loader take them from a chest.')),
])

# ---------- 4 metal ----------
F, T, H, W = (0, 0, 0), (0, 0, 1), (3, 0, 0), (4, 0, 0)
metal = dict(id='metal', icon='foundry', items=['foundry', 'casting_table', 'heat_treater', 'ingot_mold', 'plate_mold', 'gear_mold', 'steel_ingot'], title=('Aço e moldes', 'Steel and molds'), steps=[
    dict(add={F: 'foundry[facing=south,lit=true]'}, mark=[F], text=('A fundição derrete metal com carvão. Ela esquenta aos poucos: leia a temperatura com a mão vazia.', 'The foundry melts metal with coal. It heats up slowly: read its temperature with an empty hand.')),
    dict(add={T: 'casting_table[facing=south]'}, mark=[T], text=('A mesa de moldagem fica encostada na frente da fundição. Ponha um molde nela: lingote, chapa ou engrenagem. O molde não se gasta.', 'The casting table goes right in front of the foundry. Put a mold on it: ingot, plate or gear. Molds do not wear out.')),
    dict(mark=[F], text=('Ferro com um pouco de pó de carvão, só 2% do peso, vira aço acima de 1538 °C. Para cada 8 ferros, 1 pó. Sem ele, sai ferro mesmo.', 'Iron with a little coal dust, just 2% by weight, becomes steel above 1538 °C. Use 1 dust for every 8 iron. Without it you just get iron.')),
    dict(add={H: 'heat_treater[facing=south,lit=true]', W: 'minecraft:water'}, mark=[H, W], text=('O forno de tratamento endurece o aço. Para temperar, precisa de água encostada nele.', 'The heat treater hardens steel. To quench it, water must touch the furnace.')),
])

# ---------- 5 usinagem ----------
belt5 = row((0, 0, 1), (4, 0, 1), 'conveyor[facing=west]'); shop = {(i, 0, 2): f'{n}[facing=south]' for i, n in enumerate(('saw', 'lathe', 'drill', 'mill'))}; ASM = (4, 0, 2)
machining = dict(id='machining', icon='lathe', items=['saw', 'lathe', 'drill', 'mill', 'assembler', 'steel_tool_bit', 'hardened_tool_bit', 'diamond_tool_bit', 'machine_frame'], title=('Fazer peças', 'Making parts'), steps=[
    dict(add={L1: 'fuel_engine[facing=north,lit=true]', **belt5, **shop}, mark=list(shop), turn={L1: FAST, **{p: (0, 1.2) for p in belt5}}, text=('Serra, torno, furadeira e fresadora cortam metal. Clique nelas com uma ponta de corte: sem ponta, não trabalham, e ela se gasta.', 'Saw, lathe, drill and mill cut metal. Click them with a tool bit: they do not work without one, and it wears out.')),
    dict(turn={L1: FAST, **{p: (0, 1.2) for p in belt5}, **turning(shop, FAST)}, text=('Agachado e com a mão vazia, clique para escolher a peça. Clicar com a peça pronta também escolhe. Ponta gasta trabalha mais devagar.', 'Sneak and click with an empty hand to choose the part. Clicking with a finished part also selects it. A worn bit works more slowly.')),
    dict(add={ASM: 'assembler[facing=south]'}, mark=[ASM], turn={L1: FAST, **{p: (0, 1.2) for p in belt5}, **turning(shop, FAST), ASM: (FAST, FAST)}, text=('A montadora junta as peças: rolamentos, válvulas, motores. O comando /mechanica recipe diz onde cada item é feito.', 'The assembler joins parts: bearings, valves, engines. The /mechanica recipe command tells where each item is made.')),
])

# ---------- motor por pecas ----------
EN = (0, 1, 0); BED = {(x, 0, 0): 'minecraft:smooth_stone' for x in (0, 1, 2)}; eng = lambda n, lit='false': f'engine_block[facing=east,lit={lit},parts={n}]'
engine = dict(id='engine', yaw=20, icon='engine_block', items=['engine_block', 'engine_mold', 'crankshaft', 'engine_piston', 'fuel_feeder', 'igniter'], title=('Motor por peças', 'Building an engine'), steps=[
    dict(add={**BED, EN: eng(0)}, mark=[EN], text=('O bloco do motor é fundido: ponha o molde dele na mesa e 8 lingotes de aço na fundição. Água encostada na mesa esfria mais depressa.', 'The engine block is cast: put its mold on the table and 8 steel ingots in the foundry. Water touching the table cools it faster.')),
    dict(add={EN: eng(1)}, mark=[EN], text=('Clique nele com o virabrequim, feito no torno. O giro dele sai pelos dois lados do bloco.', 'Click it with the crankshaft, made on the lathe. Its rotation comes out of both sides of the block.')),
    dict(add={EN: eng(3)}, mark=[EN], text=('Agora os dois pistões, também do torno. Se errar a ordem, o motor diz qual peça vem antes.', 'Now the two pistons, also from the lathe. If you get the order wrong, the engine tells you which part comes first.')),
    dict(add={EN: eng(5)}, mark=[EN], text=('Por fim, o alimentador de carvão e o magneto, da montadora. Agachado, com a mão vazia, você tira a última peça. Quebrado, ele guarda o que já tem.', 'Finally the coal feeder and the magneto, from the assembler. Sneak with an empty hand to take the last part out. Broken, it keeps what it has.')),
    dict(add={EN: eng(5, 'true'), (1, 1, 0): 'shaft[axis=x]', (2, 1, 0): 'generator[facing=east]'}, turn=turning((EN, (1, 1, 0), (2, 1, 0)), FAST), text=('Ponha carvão e clique com a mão vazia para ligar. Parado no chão, ele dá até 40 kW; num veículo, 120 kW, e aí quem liga é o R.', 'Add coal and click with an empty hand to start it. On the ground it gives up to 40 kW; in a vehicle, 120 kW, started with R.')),
])

big = lambda n, i, lit='false': f'{n}_engine_block[facing=south,lit={lit},parts={i}]'
VP, IP = (0, 1, 0), (4, 1, 0); FLOOR = {(x, 0, 0): 'minecraft:smooth_stone' for x in range(6)}; RADS = {(1, 1, 0): 'engine_radiator[facing=south]', (1, 2, 0): 'engine_radiator[facing=south]'}
engines = dict(id='engines', yaw=20, icon='v_engine_block', items=['v_engine_block', 'industrial_engine_block', 'v_engine_mold', 'industrial_engine_mold', 'heavy_crankshaft', 'reinforced_piston', 'engine_water_pump', 'turbocharger', 'engine_radiator', 'industrial_radiator'], title=('Motores maiores', 'Bigger engines'), steps=[
    dict(add={**FLOOR, VP: big('v', 6)}, mark=[VP], text=('O motor em V tem 4 cilindros e 400 kW. O bloco leva 14 lingotes de aço, e as peças grandes entram de duas em duas: junte a quantidade na mão antes de clicar.', 'The V engine has 4 cylinders and 400 kW. The block takes 14 steel ingots, and large parts go in two at a time: hold the full amount before clicking.')),
    dict(add={IP: big('industrial', 7)}, mark=[IP], text=('O industrial tem 8 cilindros e 1200 kW. Pede peças de aço temperado, duas bombas de água e um turbocompressor. O bloco leva 17 lingotes.', 'The industrial engine has 8 cylinders and 1200 kW. It needs hardened steel parts, two water pumps and a turbocharger. The block takes 17 ingots.')),
    dict(add={**RADS, (5, 1, 0): 'industrial_radiator[facing=south]', (5, 2, 0): 'industrial_radiator[facing=south]'}, mark=[*RADS, (5, 1, 0), (5, 2, 0)], text=('Eles esquentam. Encoste radiadores no motor, ou um no outro: dois comuns para o motor em V e dois industriais para o industrial.', 'They run hot. Put radiators against the engine, or against each other: two plain ones for the V engine and two industrial ones for the industrial engine.')),
    dict(add={VP: big('v', 6, 'true'), IP: big('industrial', 7, 'true')}, turn=turning((VP, IP), FAST), text=('Acima de 110 °C o motor solta vapor, perde força e gasta os pistões. Quando o motor avisar, clique nele, desligado, com pistões novos.', 'Above 110 °C the engine steams, loses power and wears its pistons. When it tells you, click it, switched off, with new pistons.')),
])

# ---------- 6 eletricidade ----------
G, GE = (0, 0, 0), (0, 0, -1); wire = {(0, 1, 0): 'electric_cable', (1, 1, 0): 'electric_cable'}; far = {(3, 1, 0): 'electric_cable', (4, 1, 0): 'electric_cable'}
electricity = dict(id='electricity', icon='electric_lamp', items=['generator', 'electric_cable', 'electric_motor', 'electric_lamp', 'circuit_breaker', 'fuse_box', 'transformer', 'basic_battery', 'advanced_battery', 'industrial_battery', 'electric_heater', 'heat_conductor'], title=('Eletricidade', 'Electricity'), steps=[
    dict(add={G: 'generator[facing=south]', GE: 'fuel_engine[facing=north,lit=true]'}, mark=[G], turn=turning((G, GE), FAST), text=('O gerador recebe um eixo por trás e faz eletricidade.', 'The generator takes a shaft from behind and makes electricity.')),
    dict(add={**wire, (2, 1, 0): 'circuit_breaker[enabled=true,facing=east]', **far}, mark=[(2, 1, 0)], turn=turning((G, GE), FAST), text=('Cabos se ligam sozinhos. O disjuntor desarma quando passa corrente demais; o fusível queima e pede um fio de cobre novo. Sem eles, quem queima é o cabo.', 'Cables join by themselves. The breaker trips when too much current flows; the fuse blows and needs a new copper wire. Without them, the cable burns.')),
    dict(add={(4, 2, 0): 'electric_lamp[level=15]', (3, 0, 0): 'electric_motor[facing=south]', (3, 0, -1): 'shaft[axis=z]'}, mark=[(4, 2, 0), (3, 0, 0)], turn=turning((G, GE, (3, 0, 0), (3, 0, -1)), FAST), text=('Lâmpada, motor elétrico e aquecedor usam a energia. O eixo do motor elétrico também sai por trás.', 'Lamps, electric motors and heaters use the energy. The electric motor\'s shaft also comes out of the back.')),
    dict(add={(4, 0, 0): 'basic_battery[charge=3]'}, mark=[(4, 0, 0)], turn=turning((G, GE, (3, 0, 0), (3, 0, -1)), FAST), text=('A bateria guarda o que sobra, só por um cabo preso nos terminais de cobre dela. Para longe, um transformador sobe a tensão e perde menos no caminho.', 'The battery stores the surplus, only through a cable on its copper terminals. For long distances, a transformer raises the voltage and loses less on the way.')),
])

MH = (0, 1, 0); MI = (4, 1, 0); mot = lambda p, r='none', n='motor_housing': f'{n}[facing=south,parts={p},rotor={r}]'
emotors = dict(id='emotors', yaw=20, icon='motor_housing', items=['motor_housing', 'industrial_motor_housing', 'stator', 'copper_rotor', 'magnet_rotor', 'magnet', 'motor_controller'], title=('Motor elétrico por peças', 'Building an electric motor'), steps=[
    dict(add={**{(x, 0, z): 'minecraft:smooth_stone' for x in range(6) for z in (0, -1)}, MH: mot(0)}, mark=[MH], text=('Ponha a carcaça e clique nela com 2 rolamentos. A industrial leva o dobro de tudo.', 'Place the housing and click it with 2 bearings. The industrial one takes twice as much of everything.')),
    dict(add={MH: mot(2)}, mark=[MH], text=('Depois o estator, que são as bobinas de cobre em volta. Agachado, com a mão vazia, você tira a última peça.', 'Then the stator, the copper coils around the inside. Sneak with an empty hand to take the last part out.')),
    dict(add={MH: mot(4, 'copper'), MI: mot(4, 'magnet', 'industrial_motor_housing')}, mark=[MH, MI], text=('Escolha o rotor. O de cobre é barato e aproveita 88% da energia; o de ímãs aproveita 95% e arranca com o dobro da força. Por fim, o controlador.', 'Choose the rotor. Copper is cheap and 88% efficient; magnets are 95% efficient and start with twice the torque. Finally, the controller.')),
    dict(add={(1, 1, 0): 'electric_cable', (2, 1, 0): 'electric_cable', (3, 1, 0): 'electric_cable', (0, 1, -1): 'shaft[axis=z]', (4, 1, -1): 'shaft[axis=z]'}, turn=turning((MH, MI, (0, 1, -1), (4, 1, -1)), FAST), text=('Ligue um cabo e clique com a mão vazia. São 30 kW, ou 120 kW no industrial. Um cabo comum só passa uns 16 kW: use mais cabos ou alta tensão, com um transformador.', 'Connect a cable and click with an empty hand. It gives 30 kW, or 120 kW for the industrial one. One plain cable only carries about 16 kW: use more cables, or high voltage from a transformer.')),
])

# ---------- 7 vapor ----------
B, TU, CO = (0, 0, 0), (2, 1, 0), (2, 0, 0); pipes = {p: 'steam_pipe' for p in ((0, 1, 0), (0, 2, 0), (1, 2, 0), (2, 2, 0))}
steam = dict(id='steam', icon='steam_turbine', items=['boiler', 'steam_pipe', 'steam_turbine', 'condenser', 'fluid_pump', 'fluid_pipe', 'fluid_valve', 'storage_tank'], title=('Vapor', 'Steam'), steps=[
    dict(add={B: 'boiler[facing=south,lit=true]'}, mark=[B], text=('Encha a caldeira com baldes de água enquanto está fria e ponha carvão. Sem água ela para sozinha; com pressão demais, solta vapor.', 'Fill the boiler with water buckets while it is cold, then add coal. Without water it stops by itself; with too much pressure it vents steam.')),
    dict(add={**pipes, TU: 'steam_turbine[facing=south]', (2, 1, -1): 'shaft[axis=z]'}, mark=[TU], turn=turning((TU, (2, 1, -1)), FAST), text=('O vapor sai por cima da caldeira e entra por cima da turbina. Ela dá bem mais força que um motor comum.', 'Steam leaves the top of the boiler and enters the top of the turbine, which gives far more power than a plain engine.')),
    dict(add={CO: 'condenser', (2, -1, 0): 'minecraft:water', (3, -1, 0): 'minecraft:water'}, mark=[CO], turn=turning((TU, (2, 1, -1)), FAST), text=('Com um condensador embaixo, encostado em água, a turbina rende mais e devolve a água. Sem ele, o vapor se perde no ar.', 'With a condenser below, touching water, the turbine yields more and gives the water back. Without it, the steam is lost.')),
    dict(add={(-4, 0, 0): 'storage_tank[facing=south,fill=8]', (-3, 0, 0): 'fluid_pump[facing=east]', (-3, 0, -1): 'fuel_engine[facing=north,lit=true]', (-2, 0, 0): 'fluid_valve[axis=x,open=true]', (-1, 0, 0): 'fluid_pipe'}, mark=[(-3, 0, 0)],
         turn=turning((TU, (2, 1, -1), (-3, 0, 0), (-3, 0, -1)), FAST), text=('Uma bomba movida a eixo leva água do reservatório à caldeira, mesmo com pressão. A válvula fecha com redstone.', 'A shaft-driven pump takes water from the tank to the boiler, even under pressure. The valve closes with redstone.')),
])

# ---------- 8 corpos soltos ----------
crate = {**row((0, 0, 0), (2, 1, 2), 'minecraft:oak_planks'), **row((0, 0, 1), (2, 0, 1), 'minecraft:copper_block')}; K = (1, 2, 1)
core = dict(id='core', icon='physics_core', items=['physics_core', 'strong_glue'], title=('Corpos soltos', 'Loose bodies'), steps=[
    dict(add={**crate, K: 'physics_core[active=false]'}, mark=[K], text=('O núcleo de física solta no mundo o que estiver colado nele. Ponha-o encostado na sua construção.', 'The physics core turns whatever is glued to it into a loose body. Place it against your build.')),
    dict(mark=[(0, 0, 0), (2, 2, 2)], text=('Com a cola forte, clique em dois cantos: tudo que se encosta dentro da caixa fica colado. Linhas verdes mostram a cola.', 'With strong glue, click two corners: everything touching inside the box is glued. Green lines show the glue.')),
    dict(add={K: 'physics_core[active=true]'}, motion=dict(kind='swing', axis='z', at=[0, 0, 1.5], reach=-0.35, seconds=3, blocks='all'), text=('Clique no núcleo com a mão vazia, ou use redstone. Agora é um corpo só: cai, tomba e rola com o peso dos blocos.', 'Click the core with an empty hand, or use redstone. Now it is a single body: it falls, tips and rolls with the weight of its blocks.')),
    dict(motion=dict(kind='slide', axis='x', at=[0, 0, 0], reach=2.0, seconds=4, blocks='all'), text=('Com a mão vazia, segure o botão direito no corpo para puxar, erguer ou virar, e use o esquerdo para empurrar. Até uns 200 kg sobem; mais que isso, só arrasta ou rola.', 'With an empty hand, hold right click on the body to pull, lift or turn it, and left click to shove it. Up to about 200 kg can be lifted; heavier things only drag or roll.')),
    dict(add={K: 'physics_core[active=false]'}, mark=[K], text=('Clique no núcleo de novo para virar blocos outra vez. Se ele tombou, o primeiro clique o põe de pé.', 'Click the core again to turn it back into blocks. If it tipped over, the first click stands it up.')),
])

# ---------- 9 mancal ----------
door = {**row((0, 2, 0), (2, 4, 0), 'minecraft:spruce_planks'), **row((0, 3, 0), (2, 3, 0), 'minecraft:cut_copper')}; under = {(-1, 0, 0): 'fuel_engine[facing=west,lit=true]', (0, 0, 0): 'cardan[facing=west,turn=up]', (0, 1, 0): 'swivel_bearing[facing=up]'}
bearing = dict(id='bearing', icon='swivel_bearing', items=['swivel_bearing'], title=('Mancal: coisas que giram', 'Bearing: things that turn'), steps=[
    dict(add=under, mark=[(0, 1, 0)], turn=turning(under, FAST), text=('O mancal giratório recebe um eixo por trás. O que estiver na frente dele gira junto.', 'The swivel bearing takes a shaft from behind. Whatever is in front of it turns.')),
    dict(add=door, mark=[(0, 2, 0), (2, 4, 0)], turn=turning(under, FAST), text=('Monte uma porta, uma ponte ou as pás de um moinho na frente dele e cole as peças entre si com a cola forte.', 'Build a door, a bridge or windmill sails in front of it and glue the pieces together with strong glue.')),
    dict(turn=turning(under, FAST), motion=dict(kind='swing', axis='y', at=[0.5, 0, 0.5], reach=1.571, seconds=4, blocks=list(door)), text=('Clique no mancal com a mão vazia para prender e soltar. Agachado, você escolhe: gira sem parar, um quarto ou meia volta. Redstone inverte o sentido.', 'Click the bearing with an empty hand to attach and release. Sneak-click to choose: endless, quarter turn or half turn. Redstone reverses it.')),
])

# ---------- 10 pistao ----------
deck = {**row((-1, 2, -1), (1, 2, 1), 'minecraft:oak_planks'), **row((-1, 2, -1), (1, 2, -1), 'minecraft:cut_copper')}; under10 = {**under, (0, 1, 0): 'screw_piston[extension=0,facing=up]'}
piston = dict(id='piston', icon='screw_piston', items=['screw_piston'], title=('Pistão: elevador e portão', 'Piston: lifts and gates'), steps=[
    dict(add=under10, mark=[(0, 1, 0)], turn=turning(under10, FAST), text=('O pistão de rosca transforma rotação em avanço, até 8 blocos. O eixo entra por trás.', 'The screw piston turns rotation into travel, up to 8 blocks. The shaft enters from behind.')),
    dict(add=deck, mark=[(-1, 2, -1), (1, 2, 1)], turn=turning(under10, FAST), text=('Ponha uma plataforma ou um portão na frente e cole tudo.', 'Put a platform or a gate in front and glue it together.')),
    dict(turn=turning(under10, FAST), motion=dict(kind='slide', axis='y', at=[0, 0, 0], reach=3.0, seconds=6, blocks=list(deck)), text=('Clique nele com a mão vazia para prender. Redstone inverte: sobe e desce. Quanto mais pesado, mais força o motor precisa ter.', 'Click it with an empty hand to attach. Redstone reverses it: up and down. The heavier the load, the stronger the engine must be.')),
])

# ---------- 11 carro (o mesmo da vitrine) ----------
def at(back, left, up): return (left, up, -back)
seat = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', at(1, 0, 1): 'vehicle_frame', at(2, 0, 1): 'vehicle_frame', at(3, -1, 1): 'vehicle_frame', **{at(b, l, 1): 'vehicle_frame' for b in (0, 2) for l in (-1, 1)}}
drive = {at(3, 0, 0): 'cogwheel[axis=x]', at(3, 0, 1): 'cogwheel[axis=x]', at(3, 1, 1): 'vehicle_engine[facing=east]'}
back = {at(3, l, 0): f"vehicle_wheel[facing={'west' if l < 0 else 'east'},spring=0,tire=0]" for l in (-1, 1)}; front = {at(0, l, 0): f"vehicle_wheel[facing={'west' if l < 0 else 'east'},spring=0,tire=0]" for l in (-1, 1)}
rods = {at(0, 0, 0): 'steering_rod', at(0, 0, 1): 'steering_rod'}
rolling = {**{p: FAST for p in (at(3, 0, 1), at(3, 1, 1))}, **{p: -FAST for p in (at(3, 0, 0), *back, *front)}}
car = dict(id='car', icon='cockpit', items=['cockpit', 'vehicle_seat', 'vehicle_frame', 'vehicle_engine', 'steering_rod'], title=('Um carro', 'A car'), steps=[
    dict(add=seat, mark=[at(0, 0, 2), at(1, 0, 2)], text=('Painel de comando na frente, assento atrás dele e chassi leve para segurar tudo. Blocos comuns também servem, se forem colados.', 'Cockpit in front, seat behind it and light chassis to hold everything. Ordinary blocks also work if you glue them.')),
    dict(yaw=215, add={**drive, **back}, mark=list(drive), text=('O motor não toca as rodas sozinho: ligue-os com eixos ou engrenagens, encostando ponta com ponta. Ponha carvão no motor.', 'The engine does not drive the wheels by itself: link them with shafts or gears, end to end. Put coal in the engine.')),
    dict(add={**front, **rods}, mark=list(rods), text=('Para virar, a barra de direção precisa ligar o painel às rodas da frente. Roda sem barra não vira.', 'To steer, steering rods must link the cockpit to the front wheels. A wheel without a rod does not turn.')),
    dict(turn=rolling, text=('Clique no painel para montar e sentar. R dá a partida, W e S aceleram e dão ré, A e D viram, espaço freia. G desmonta o carro onde ele está.', 'Click the cockpit to assemble and sit. R turns the starter, W and S drive and reverse, A and D steer, space brakes. G takes the car apart where it stands.')),
    dict(turn=rolling, text=('Acabou o carvão? O motor morre. Clique nele com carvão, até sentado, e aperte R de novo. Ou desça e empurre com a mão vazia, segurando o botão direito.', 'Out of coal? The engine dies. Click it with coal, even from the seat, and press R again. Or get out and push with an empty hand, holding right click.')),
])

# ---------- carro eletrico ----------
EM = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', **{at(b, l, 1): 'vehicle_frame' for b, l in ((0, -1), (0, 1), (1, 0), (2, -1), (2, 0), (2, 1), (5, -1))},
      **{at(5, l, 0): f"vehicle_wheel[facing={'west' if l < 0 else 'east'},spring=0,tire=0]" for l in (-1, 1)}, **front, **rods, at(5, 0, 0): 'cogwheel[axis=x]', at(5, 0, 1): 'cogwheel[axis=x]', at(5, 1, 1): 'industrial_motor_housing[facing=east,parts=4,rotor=magnet]'}
PACK = {at(3, -1, 1): 'industrial_battery[terminals=east,charge=4,light=giving]', at(3, 1, 1): 'industrial_battery[terminals=west,charge=4,light=giving]', at(4, -1, 1): 'vehicle_frame'}
LINE = [at(3, 0, 1), at(4, 0, 1), at(4, 1, 1)]
eroll = {**{at(5, 0, 1): FAST, at(5, 1, 1): FAST}, **{p: -FAST for p in (at(5, 0, 0), at(5, -1, 0), at(5, 1, 0), *front)}}
ecar = dict(id='ecar', yaw=215, icon='industrial_battery', items=[], title=('Um carro elétrico', 'An electric car'), steps=[
    dict(add=EM, mark=[at(5, 1, 1)], text=('Use um motor elétrico montado por peças. O eixo dele sai só por trás: vire essa ponta para as engrenagens ou eixos das rodas.', 'Use an electric motor built from parts. Its shaft only comes out of the back: point that end at the gears or shafts of the wheels.')),
    dict(add=PACK, mark=[p for p in PACK if 'battery' in PACK[p]], text=('Ponha baterias carregadas entre os eixos: elas pesam, e atrás das rodas o carro empina. Cada industrial dá até 25 kW: duas movem bem um carro.', 'Put charged batteries between the axles: they are heavy, and behind the wheels they tip the car. Each industrial one gives up to 25 kW: two move a car well.')),
    dict(add={p: 'electric_cable' for p in LINE}, mark=LINE, text=('Ligue os terminais das baterias ao motor com um cabo. Sem cabo, a energia não passa. Um disjuntor no caminho serve de chave geral.', 'Wire the battery terminals to the motor with a cable. Without it no energy flows. A circuit breaker on the way works as a master switch.')),
    dict(turn=eroll, text=('R liga na hora, sem partida. O painel mostra a carga e quanto ela dura. Frear devolve parte da energia. Para carregar, desmonte com G e ligue um gerador ao cabo.', 'R switches it on at once, no starter. The panel shows the charge and how long it lasts. Braking returns part of the energy. To charge, take it apart with G and wire a generator to the cable.')),
])

# ---------- carro de passeio e caminhonete (os mesmos da vitrine) ----------
def tire(b, l): return f"vehicle_wheel[facing={'west' if l < 0 else 'east'},spring=0,tire=0]"
def skin(kind, color, side='south'): return f'{kind}[color={color},facing={side}]'
ROWS, SIDES = (-1, 0, 1), (-2, 2)
base = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', **{at(3, l, 2): 'vehicle_seat[facing=south]' for l in ROWS}, **{at(b, l, 1): 'vehicle_frame' for b in (1, 2, 3, 4) for l in ROWS},
        **{at(b, l, 1): 'vehicle_frame' for b, l in ((-1, -1), (0, -1), (0, 1), (5, -1))}, **{at(-1, l, 0): 'steering_rod' for l in ROWS}, at(-1, 0, 1): 'steering_rod', at(0, 0, 1): 'steering_rod', **{at(b, l, 0): tire(b, l) for b in (-1, 5) for l in SIDES}}
power12 = {at(5, 2, 1): 'engine_block[facing=east,parts=6]', at(5, 1, 1): 'speed_controller[facing=east]', at(5, 0, 1): 'cogwheel[axis=x]', at(5, 0, 0): 'cogwheel[axis=x]', at(5, -1, 0): 'shaft[axis=x]', at(5, 1, 0): 'shaft[axis=x]'}
shell = {**{at(-2, l, 1): skin('car_slope', 'red') for l in ROWS}, at(5, -2, 1): skin('car_body', 'red'), **{at(-1, l, 2): skin('windshield', 'red') for l in range(-2, 3)}, **{at(6, l, 1): skin('car_slope', 'red', 'north') for l in range(-2, 3)},
         **{at(b, l, 1): skin('car_body', 'red') for b in range(-1, 5) for l in SIDES}, **{at(b, l, 2): skin('car_body', 'red') for b in range(0, 6) for l in SIDES}}
extras = {**{at(-2, l, 1): 'headlight[facing=south,lit=true]' for l in SIDES}, at(-1, 1, 1): 'car_horn[facing=south]', **{at(5, l, 2): 'car_trunk[facing=north]' for l in ROWS}}
roll12 = {**{p: FAST for p in (at(5, 2, 1), at(5, 1, 1), at(5, 0, 1))}, **{p: -FAST for p in (at(5, 0, 0), at(5, -1, 0), at(5, 1, 0), *[at(b, l, 0) for b in (-1, 5) for l in SIDES])}}
roadster = dict(id='roadster', yaw=215, icon='car_body', items=['car_body', 'car_slope', 'windshield', 'headlight', 'car_horn', 'car_trunk'], title=('Um carro de passeio', 'A passenger car'), steps=[
    dict(add=base, mark=[at(0, 0, 2), *[at(3, l, 2) for l in ROWS]], text=('Chassi, rodas, direção e assentos. As barras vão do painel às duas rodas da frente. Quem clica num assento livre vira passageiro.', 'Chassis, wheels, steering and seats. The rods run from the cockpit to both front wheels. Whoever clicks a free seat becomes a passenger.')),
    dict(add=power12, mark=[at(5, 1, 1)], turn=roll12, text=('Motor, caixa de marchas e engrenagens até o eixo de trás. Z e V trocam a marcha. O motor fica à mostra para abastecer.', 'Engine, gearbox and gears down to the rear axle. Z and V shift gears. The engine stays exposed so you can refuel it.')),
    dict(add=shell, mark=[at(-1, l, 2) for l in range(-2, 3)], text=('Feche com lataria, partes inclinadas e para-brisa. Eles seguram o carro sem cola. Clique com um corante para pintar cada peça.', 'Close it with body panels, sloped parts and a windshield. They hold the car together without glue. Click with a dye to paint each piece.')),
    dict(add=extras, mark=list(extras), turn=roll12, text=('J acende os faróis e N buzina. O porta-malas guarda 27 pilhas e abre com um clique, até com o carro montado.', 'J switches the headlights and N honks. The trunk holds 27 stacks and opens with a click, even while the car is assembled.')),
])

under12 = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', **{at(b, -1, 1): 'vehicle_frame' for b in range(0, 9)}, at(0, 1, 1): 'vehicle_frame', at(1, 1, 1): 'vehicle_frame', at(1, 0, 1): 'vehicle_frame', **{at(0, l, 0): 'steering_rod' for l in ROWS}, at(0, 0, 1): 'steering_rod',
           at(2, 0, 1): 'v_engine_block[facing=north,parts=6]', at(2, 1, 1): 'engine_radiator[facing=east]', **{at(b, l, 0): tire(b, l) for b in (0, 8) for l in SIDES}}
JA, JB = at(3, 0, 1), at(6, 1, 0); long12 = {JA: 'drive_joint[facing=north]', JB: 'drive_joint[facing=south]', at(7, 1, 0): 'cardan[facing=south,turn=side]', at(7, 0, 0): 'cogwheel[axis=x]', at(8, 0, 0): 'cogwheel[axis=x]', at(8, -1, 0): 'shaft[axis=x]', at(8, 1, 0): 'shaft[axis=x]'}
WIDE = range(-2, 3); blue = skin('car_body', 'blue')
bed = {**{at(-1, l, 1): blue for l in ROWS}, **{at(-1, l, 1): 'headlight[facing=south,lit=false]' for l in SIDES}, **{at(-1, l, 2): skin('windshield', 'blue') for l in WIDE}, **{at(2, l, u): blue for l in WIDE for u in (2, 3)}, **{at(b, l, u): blue for b in (0, 1) for l in SIDES for u in (1, 2)},
       **{at(b, l, 2): skin('car_body', 'gray') for b in range(3, 10) for l in WIDE}, **{at(b, l, 3): blue for b in range(3, 10) for l in SIDES}, **{at(9, l, 3): blue for l in ROWS}, **{at(3, l, 3): 'car_trunk[facing=north]' for l in ROWS}}
pickup = dict(id='pickup', yaw=215, icon='car_trunk', items=[], title=('Uma caminhonete', 'A pickup truck'), steps=[
    dict(add=under12, mark=[at(2, 0, 1), at(2, 1, 1)], text=('Motor em V na frente, com um radiador encostado. O peso dele segura as rodas da direção no chão.', 'V engine at the front with a radiator against it. Its weight keeps the steering wheels on the ground.')),
    dict(add=long12, mark=list(long12), belts=[(JA, JB)], text=('Um cardã leva a força por baixo até o eixo de trás. Prenda a barra nas duas juntas e deixe o caminho dela livre.', 'A driveshaft carries the power underneath to the rear axle. Attach the bar to both joints and keep its path clear.')),
    dict(add=bed, mark=[at(3, l, 3) for l in ROWS], belts=[(JA, JB)], text=('Cabine e caçamba de lataria. Ponha a carga entre os eixos: atrás das rodas ela levanta a frente e o carro não vira.', 'A cab and a bed of body panels. Keep the load between the axles: behind the wheels it lifts the front and the car stops steering.')),
])

# ---------- caminhao e carro com gerador (os mesmos da vitrine) ----------
def big(b, l, size): return f"vehicle_wheel[facing={'west' if l < 0 else 'east'},spring=0,tire={size}]"
cab11 = {at(0, 0, 3): 'cockpit[facing=north]', at(1, 0, 3): 'vehicle_seat[facing=south]', at(0, 0, 2): 'steering_rod', **{at(0, l, 1): 'steering_rod' for l in ROWS}, at(1, 0, 2): 'vehicle_frame', **{at(b, l, 2): 'vehicle_frame' for b in (0, 1) for l in (-1, 1)},
         **{at(b, -1, 2): 'vehicle_frame' for b in range(3, 15)}, **{at(b, l, 1): big(b, l, 1) for b in (0, 11, 13) for l in SIDES}}
TA, TB, HG = at(4, 0, 2), at(9, 1, 1), at(3, 0, 2)
line11 = {at(2, 0, 2): 'v_engine_block[facing=north,parts=6]', **{at(2, l, 2): 'engine_radiator[facing=east]' for l in (-1, 1)}, HG: 'heavy_gearbox[facing=north]', TA: 'drive_joint[facing=north]', TB: 'drive_joint[facing=south]', at(10, 1, 1): 'cardan[facing=south,turn=side]',
          **{at(b, 0, 1): 'cogwheel[axis=x]' for b in range(10, 14)}, **{at(b, l, 1): 'shaft[axis=x]' for b in (11, 13) for l in (-1, 1)}}
orange = skin('car_body', 'orange')
load11 = {**{at(b, l, 3): skin('car_body', 'gray') for b in range(3, 15) for l in WIDE}, **{at(b, l, 4): f"container[facing={'west' if l < 0 else 'east'},fill=8]" for b in (6, 7, 8) for l in (-1, 1)}}
shell11 = {**{at(-1, l, 2): orange for l in ROWS}, **{at(-1, l, 2): 'headlight[facing=south,lit=true]' for l in SIDES}, **{at(-1, l, 3): skin('windshield', 'orange') for l in WIDE}, **{at(2, l, u): orange for l in WIDE for u in (3, 4)}, **{at(b, l, u): orange for b in (0, 1) for l in SIDES for u in (2, 3)}, at(1, 1, 3): 'car_horn[facing=south]'}
truck = dict(id='truck', yaw=215, icon='heavy_gearbox', items=['heavy_gearbox'], title=('Um caminhão', 'A truck'), steps=[
    dict(add=cab11, mark=[at(b, l, 1) for b in (0, 11, 13) for l in SIDES], text=('Três eixos com rodas de 2 blocos. Um veículo pode ter até 64 blocos de comprimento. Ligue por barras também os eixos do meio: cada um vira só o que precisa.', 'Three axles with 2-block wheels. A vehicle can be up to 64 blocks long. Link middle axles with rods too: each one steers only as much as it needs.')),
    dict(add=line11, mark=[HG], belts=[(TA, TB)], text=('A caixa pesada tem 7 marchas, e a primeira puxa quase o dobro da comum. Quatro engrenagens em fila levam a força aos dois eixos de trás no mesmo sentido.', 'The heavy gearbox has 7 gears, and the first pulls almost twice as hard. Four cogwheels in a row drive both rear axles the same way.')),
    dict(add=load11, mark=[at(b, l, 4) for b in (6, 7, 8) for l in (-1, 1)], belts=[(TA, TB)], text=('Contêiner, caixa a granel, reservatório e baú pesam o que levam: 64 kg por pilha cheia. Encha antes de montar e ponha a carga entre os eixos.', 'Containers, bins, tanks and chests weigh what they carry: 64 kg per full stack. Fill them before assembling and keep the load between the axles.')),
    dict(add=shell11, belts=[(TA, TB)], text=('Feche a cabine. Subida longa com carga esquenta o motor: olhe a temperatura no painel e acrescente radiadores se ele passar de 110 °C.', 'Close the cab. A long climb with a load heats the engine: watch the temperature on the panel and add radiators if it passes 110 °C.')),
])

GEN, DRV = at(3, 0, 1), at(6, 1, 1)
body12 = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', **{at(b, l, 1): 'vehicle_frame' for b, l in ((0, -1), (0, 1), (1, 0), (1, -1), (2, 0), (2, 1), (4, -1), (5, -1), (6, -1))}, **rods, **front, **{at(6, l, 0): tire(6, l) for l in (-1, 1)}}
genset = {at(3, -1, 1): 'v_engine_block[facing=east,parts=6]', at(2, -1, 1): 'engine_radiator[facing=north]', GEN: 'industrial_motor_housing[facing=east,parts=4,rotor=magnet]'}
wheelset = {DRV: 'industrial_motor_housing[facing=east,parts=4,rotor=magnet]', at(6, 0, 0): 'cogwheel[axis=x]', at(6, 0, 1): 'cogwheel[axis=x]'}; wires = {at(*p): 'electric_cable' for p in ((3, 1, 1), (4, 0, 1), (4, 1, 1), (5, 1, 1), (5, 1, 2), (6, 1, 2))}
hybrid = dict(id='hybrid', yaw=215, icon='generator', items=[], title=('Gerador a bordo', 'Generator on board'), steps=[
    dict(add={**body12, **genset}, mark=list(genset), turn={at(3, -1, 1): FAST, GEN: FAST}, text=('Num veículo, um motor a carvão que só gira um motor elétrico, longe das rodas, faz dele um gerador.', 'In a vehicle, a coal engine that only turns an electric motor, away from the wheels, makes it a generator.')),
    dict(add={**wheelset, **wires}, mark=[DRV, *wires], turn={at(3, -1, 1): FAST, GEN: FAST, DRV: FAST, at(6, 0, 1): FAST, at(6, 0, 0): -FAST}, text=('Leve a energia por cabos a outro motor elétrico, nas rodas: não precisa de eixo nem de caixa de marchas. Cada cabo passa uns 65 kW, então use mais de um.', 'Wire the power to another electric motor at the wheels: no driveshaft or gearbox needed. Each cable carries about 65 kW, so use more than one.')),
    dict(turn={at(3, -1, 1): FAST, GEN: FAST, DRV: FAST, at(6, 0, 1): FAST, at(6, 0, 0): -FAST}, text=('Anda até sem bateria. Com uma no mesmo cabo, ela se carrega com o motor ligado, mesmo parado, e recebe a energia das freadas.', 'It runs even without a battery. With one on the same cable, it charges while the engine runs, even at rest, and takes the energy from braking.')),
])

# ---------- lancha (a mesma da vitrine) ----------
hullred, hullwhite, bowred, bowwhite = (skin(k, c) for k in ('boat_hull', 'boat_bow') for c in ('red', 'white'))
shell13 = {**{at(-2, l, 2): bowred for l in WIDE}, **{at(-3, l, 3): bowwhite for l in WIDE}, **{at(b, l, 2): hullred for b in range(-1, 7) for l in WIDE}, **{at(6, l, 3): hullwhite for l in WIDE if l}, **{at(b, l, 3): hullwhite for b in range(-2, 6) for l in SIDES}}
cab13 = {at(0, 0, 3): 'cockpit[facing=north]', **{at(b, l, 3): 'vehicle_seat[facing=south]' for b in (1, 2) for l in (0, 1)}}
SCREW, HELM, TUBE = at(8, 0, 1), at(9, 0, 1), at(6, 0, 3)
line13 = {at(3, 0, 3): 'engine_block[facing=north,parts=6]', at(4, 0, 3): 'shaft[axis=z]', at(5, 0, 3): 'shaft[axis=z]', TUBE: 'stern_tube[axis=z]', at(7, 0, 3): 'cardan[facing=south,turn=down]', at(7, 0, 2): 'shaft[axis=y]', at(7, 0, 1): 'cardan[facing=north,turn=up]', SCREW: 'boat_screw[facing=north,size=0]'}
helm13 = {HELM: 'boat_rudder[facing=south]', **{at(*p): 'steering_rod' for p in ((0, -1, 3), (1, -1, 3), (2, -1, 3), (3, -1, 3), (4, -1, 3), (5, -1, 3), (5, -1, 4), (6, -1, 4), (7, -1, 4), (8, -1, 4), (9, -1, 4), (9, 0, 4), (9, 0, 3), (9, 0, 2))}}
boat = dict(id='boat', yaw=215, icon='boat_screw', items=['boat_hull', 'boat_bow', 'stern_tube', 'boat_screw', 'boat_rudder'], title=('Um barco', 'A boat'), steps=[
    dict(yaw=35, add={**shell13, **cab13}, mark=[at(-2, l, 2) for l in WIDE], text=('Faça um casco sem furos, com fundo e bordas. O vazio de dentro é o que o faz boiar. A proa inclinada corta a água e o deixa bem mais rápido.', 'Build a hull with no holes, with a bottom and sides. The empty space inside is what makes it float. The sloped bow cuts the water and makes it much faster.')),
    dict(add=line13, mark=[TUBE, SCREW], text=('O eixo vedado atravessa o casco sem deixar a água entrar. Desça a força até a hélice: ela só empurra dentro da água, então fica abaixo do fundo.', 'The stern tube takes the shaft through the hull without letting water in. Bring the power down to the screw: it only pushes underwater, so keep it below the bottom.')),
    dict(add=helm13, mark=[HELM], text=('O leme vai logo atrás da hélice, ligado ao painel por barras de direção. Sem barra, o barco não vira.', 'The rudder goes right behind the screw, linked to the cockpit by steering rods. Without a rod the boat does not turn.')),
    dict(text=('Monte o barco já em cima da água. W e S andam, A e D viram, espaço freia com a hélice. Se a água passar da borda, ele enche e afunda: alivie a carga.', 'Assemble it on the water. W and S move, A and D steer, space brakes with the screw. If water comes over the side, it floods and sinks: lighten the load.')),
])

# ---------- navio pequeno: 7 por 24, com dois poroes ----------
def shiphull():
    out, deck = {}, {}
    for z in range(24):
        for u in range(5):
            start = 4 - u; half = min(3, 1 + z - start)
            if z < start: continue
            for l in range(-half, half + 1):
                wall = abs(l) == half or abs(l) == half - 1 and half < 3 or z in (start, 12, 23)  # na proa a parede e dupla, para as pecas se encostarem
                if u == 4 and abs(l) <= 1 and z in (7, 8, 14, 15) or not wall and u not in (0, 4): continue
                p = at(z - 14, l, 1 + u)
                if z == 23 and u == 1 and abs(l) == 2: out[p] = 'stern_tube[axis=z]'; continue
                bow = z == start or abs(l) == half and half < 3
                (deck if u == 4 else out)[p] = skin('boat_bow' if bow else 'boat_hull', 'red' if u < 2 else 'black' if wall else 'brown')
    return out, deck
under14, deck14 = shiphull()
cargo14 = {at(b, l, 2): 'storage_bin[facing=north,fill=8]' for b in (-7, -6, 1, 2) for l in (-1, 0, 1)}
wall14 = [at(-2, l, u) for l in (-2, -1, 0, 1, 2) for u in (2, 3, 4)]
line14 = {k: v for l in (-2, 2) for k, v in ((at(5, l, 2), 'v_engine_block[facing=north,parts=6]'), (at(5, l // 2, 2), 'engine_radiator[facing=east]'), (at(6, l, 2), 'shaft[axis=z]'), (at(7, l, 2), 'shaft[axis=z]'), (at(8, l, 2), 'shaft[axis=z]'), (at(10, l, 2), 'boat_screw[facing=north,size=1]'))}
helm14 = {at(0 + 3, 0, 6): 'cockpit[facing=north]', at(4, 0, 6): 'vehicle_seat[facing=south]', **{at(b, 1, 6): 'steering_rod' for b in range(3, 12)}, **{at(11, l, 6): 'steering_rod' for l in (-2, -1, 0, 2)}, **{at(11, l, 5): 'steering_rod' for l in (-2, 2)}, **{at(11, l, u): 'boat_rudder[facing=south]' for l in (-2, 2) for u in (1, 2, 3, 4)}}
ship = dict(id='ship', yaw=215, icon='boat_bow', items=[], title=('Um navio', 'A ship'), steps=[
    dict(add=under14, mark=wall14, text=('Um navio é um casco grande. Paredes até o convés separam os porões: se um encher de água, os outros seguram o navio.', 'A ship is a big hull. Walls up to the deck split the holds: if one floods, the others keep the ship up.')),
    dict(add={**cargo14, **line14}, mark=[at(5, l, 2) for l in (-2, 2)], text=('Um motor e uma hélice de cada lado. Clique agachado na hélice para o tamanho de 3 blocos. Espalhe a carga para ele não pender.', 'One engine and one screw on each side. Sneak-click the screw for the 3-block size. Spread the cargo so it does not lean.')),
    dict(add={**deck14, **helm14}, mark=[at(11, l, u) for l in (-2, 2) for u in (1, 2, 3, 4)], text=('Navio pesado pede mais leme: empilhe vários, e uma barra só vira todos. O convés deixa as escotilhas no alto, longe da água.', 'A heavy ship needs more rudder: stack several, and one rod turns them all. The deck keeps the hatches high above the water.')),
    dict(text=('Um casco aguenta 100 kg por bloco de espaço, contando o vazio. O painel avisa se a borda chegar perto da água. Dentro do porão seco você anda e respira.', 'A hull carries 100 kg per block of space, including the empty part. The panel warns if the rim gets close to the water. In the dry hold you can walk and breathe.')),
])

# ---------- submarino (o mesmo da vitrine): 5 por 5 por 14, fechado ----------
def subhull():
    out = {}
    for b in range(-2, 12):
        for l in range(-2, 3):
            for u in range(1, 6):
                rim = abs(l) == 2 or u in (1, 5)
                if not rim and b not in (-2, 11): continue
                color = 'yellow' if u > 2 else 'black'
                kind = 'hull_window' if b == -2 and not rim or abs(l) == 2 and u == 3 and b in (0, 1, 3) else 'boat_bow' if b == -2 else 'boat_hull'
                out[at(b, l, u)] = 'ballast_tank' if u == 1 and abs(l) < 2 and -2 < b < 11 else skin(kind, color)
    out[at(11, 0, 2)] = 'stern_tube[axis=z]'; out[at(11, -1, 4)] = 'sealed_rod'; out[at(3, 0, 5)] = 'hatch[axis=y]'
    return out
sub = subhull(); TANKS = [p for p, k in sub.items() if k == 'ballast_tank']; HATCH = at(3, 0, 5); ROD = at(11, -1, 4)
top = {p: k for p, k in sub.items() if p[1] >= 4 or p[1] == 3 and 'window' not in k and p[0] in (-2, 2)}
low = {p: k for p, k in sub.items() if p not in top}
SM, SS = at(8, 0, 2), at(12, 0, 2)
cells = {**{at(b, l, 2): f"industrial_battery[terminals={'west' if l > 0 else 'east'},charge=4,light=giving]" for b in (5, 6) for l in (-1, 1)}, **{at(7, l, 2): 'industrial_battery[terminals=south,charge=4,light=giving]' for l in (-1, 1)}}
power15 = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', SM: 'industrial_motor_housing[facing=south,parts=4,rotor=magnet]', at(9, 0, 2): 'shaft[axis=z]', at(10, 0, 2): 'shaft[axis=z]', SS: 'boat_screw[facing=north,size=1]', **cells,
           **{at(*p): 'electric_cable' for p in ((5, 0, 2), (6, 0, 2), (7, 0, 2), (7, 0, 3), (8, 0, 3), (8, -1, 2), (8, 1, 2))}}
helm15 = {**{at(*p): 'steering_rod' for p in ((0, -1, 2), (0, -1, 3), (12, -1, 4), (13, -1, 4), (13, 0, 4))}, **{at(b, -1, 4): 'steering_rod' for b in range(11)}, **{at(13, 0, u): 'boat_rudder[facing=south]' for u in (1, 2, 3)}}
submarine = dict(id='submarine', yaw=215, icon='ballast_tank', items=['ballast_tank', 'hatch', 'hull_window', 'sealed_rod'], title=('Um submarino', 'A submarine'), steps=[
    dict(add={**low, at(0, 0, 2): power15[at(0, 0, 2)], at(1, 0, 2): power15[at(1, 0, 2)]}, mark=TANKS, text=('Os tanques de lastro se enchem para descer. Ponha um para cada 10 blocos de volume do casco, espalhados pelo fundo: eles também servem de piso.', 'Ballast tanks fill up to dive. Place one for every 10 blocks of hull volume, spread along the bottom: they also work as the floor.')),
    dict(add=power15, mark=[SM, *cells], turn={SM: FAST, SS: FAST}, text=('Debaixo da água não há ar: motor a carvão apaga. Use um motor elétrico e baterias, com mais de um cabo.', 'There is no air underwater: coal engines go out. Use an electric motor and batteries, with more than one cable.')),
    dict(add={**top, **helm15}, mark=[HATCH, ROD], turn={SM: FAST, SS: FAST}, text=('Feche tudo. A escotilha leva você para dentro ou para fora com um clique, até no fundo. A barra vedada passa a direção pela parede.', 'Close every side. A click on the hatch takes you in or out, even at the bottom. The sealed rod carries the steering through the wall.')),
    dict(turn={SM: FAST, SS: FAST}, text=('Ctrl desce e espaço sobe; solte e ele segura a profundidade. W, S, A e D andam e viram. Desligado ou sem bateria, ele esvazia os tanques e volta à superfície.', 'Ctrl dives and space rises; let go and it holds its depth. W, S, A and D move and turn. Switched off or out of battery, it empties the tanks and comes back up.')),
])

# ---------- 12 rodas ----------
def wheel(size, spring): return f'vehicle_wheel[facing=south,spring={spring},tire={size}]'
sizes = {(0, 1, 0): wheel(0, 0), (3, 1, 0): wheel(1, 0), (7, 1, 0): wheel(2, 0)}; motors = {(1, 0, 4): 'compact_engine[facing=south]', (3, 0, 4): 'vehicle_engine[facing=south]', (5, 0, 4): 'heavy_engine[facing=south]'}
wheels = dict(id='wheels', icon='vehicle_wheel', items=['vehicle_wheel', 'compact_engine', 'heavy_engine'], title=('Rodas, molas e marchas', 'Wheels, springs and gears'), steps=[
    dict(add=sizes, mark=list(sizes), turn={p: FAST / (i + 1) for i, p in enumerate(sizes)}, text=('Agachado, clique na roda com a mão vazia para mudar o tamanho: 1, 2 ou 3 blocos. As maiores correm mais, sobem um bloco e empurram menos.', 'Sneak and click a wheel with an empty hand to change its size: 1, 2 or 3 blocks. Bigger wheels are faster and climb a full block, but push less.')),
    dict(add={(0, 1, 0): wheel(0, 1), (3, 1, 0): wheel(1, 1), (7, 1, 0): wheel(2, 2)}, turn={p: FAST / (i + 1) for i, p in enumerate(sizes)}, text=('Em pé, o clique troca a mola: dourada é normal, verde é macia, vermelha é dura. Rodas no mesmo eixo precisam ter o mesmo tamanho.', 'Standing, a click changes the spring: gold is normal, green is soft, red is firm. Wheels on the same shaft must be the same size.')),
    dict(add=motors, mark=list(motors), turn={**{p: FAST / (i + 1) for i, p in enumerate(sizes)}, **{p: FAST for p in motors}}, text=('Três motores: 100, 300 e 900 kW. Um variador entre o motor e as rodas vira caixa de marchas (V e Z), e uma embreagem solta o motor com B.', 'Three engines: 100, 300 and 900 kW. A speed controller between engine and wheels becomes a gearbox (V and Z), and a clutch frees the engine with B.')),
])

# ---------- chassis e pneus ----------
row = {(2 * i - 5, 0, 0): f'{n}[bent=false]' for i, n in enumerate(('vehicle_frame', 'medium_chassis', 'heavy_chassis', 'reinforced_chassis', 'industrial_chassis'))}
beam = {(5, 0, 0): 'modular_chassis[plates=0,bent=false,east=true]', (6, 0, 0): 'modular_chassis[plates=2,bent=false,west=true,up=true]', (6, 1, 0): 'modular_chassis[plates=1,bent=false,down=true]'}
def fitted(n, z=0): return f'vehicle_wheel[facing=north,spring={z},tire={n}]'
shoes = {(-6, 1, 0): fitted(7), (-4, 1, 0): fitted(8), (-1, 1, 0): fitted(10), (2, 1, 0): fitted(12), (6, 1, 0): fitted(15)}
soil = {(x, -1, z): ('minecraft:stone_bricks' if x < -2 else 'minecraft:grass_block' if x < 1 else 'minecraft:mud' if x < 4 else 'minecraft:stone') for x in range(-7, 9) for z in (0, 1)}
tires = dict(id='tires', icon='off_road_tire', items=['medium_chassis', 'heavy_chassis', 'reinforced_chassis', 'industrial_chassis', 'modular_chassis', 'rubber'], title=('Chassis e pneus', 'Chassis and tires'), steps=[
    dict(yaw=20, add={**row, **beam}, mark=list(row), text=('O chassi segura o peso entre as rodas. Do leve ao industrial, cada um aguenta mais e pesa mais. O modular se liga aos vizinhos, e um clique com chapa de ferro ou de aço o reforça.', 'The chassis holds the weight between the wheels. From light to industrial, each one holds more and weighs more. The modular one links to its neighbors, and a click with an iron or steel plate strengthens it.')),
    dict(yaw=20, add={(-5, 0, 0): 'vehicle_frame[bent=true]', (-3, 0, 0): 'medium_chassis[bent=true]'}, mark=[(-5, 0, 0), (-3, 0, 0)], text=('Se o painel passar de 100% da carga, ele entorta e segura bem menos. Endireite com uma haste de aço. Para aguentar mais: chassi mais forte, outra fileira em cima ou mais um eixo no meio.', 'If the panel goes over 100% of the load, it bends and holds much less. Straighten it with a steel rod. To hold more: a stronger chassis, another row on top, or another axle in the middle.')),
    dict(yaw=20, remove=[*row, *beam], add=shoes, mark=list(shoes), text=('Clique numa roda com um pneu para encaixá-lo; agachado e de mão vazia, ele sai. Cada um tem um limite de peso e de velocidade, escrito no item. Use o mesmo tamanho nas rodas do mesmo eixo.', 'Click a wheel with a tire to fit it; sneak with an empty hand to take it off. Each one has a weight and a speed limit, written on the item. Use the same size on wheels of the same shaft.')),
    dict(yaw=20, add=soil, turn={p: FAST / 3 for p in shoes}, text=('Esportivo na estrada, off-road na terra, agrícola na lama, largo na areia e industrial na pedra. Pneu gasto agarra menos: troque-o, ou conserte com borracha na bigorna. A roda simples não se gasta.', 'Sport on the road, off-road on dirt, farm tires on mud, wide ones on sand and industrial ones on rock. A worn tire grips less: replace it, or mend it with rubber on an anvil. The plain wheel never wears.')),
])

# ---------- suspensao ----------
def hub(kind, spring=0, damper='true', face='south', tire=0): return f'{kind}_suspension[facing={face},tire={tire},damper={damper}' + ('' if kind == 'air' else f',spring={spring}') + ']'
open_ = {(-5, 1, 0): hub('independent', 0, 'false'), (-2, 1, 0): hub('rigid', 0, 'false'), (1, 1, 0): hub('leaf', 0, 'false'), (4, 1, 0): hub('torsion', 0, 'false')}
suspension = dict(id='suspension', icon='reinforced_coil', items=[k + '_suspension' for k in ('rigid', 'independent', 'front', 'rear', 'leaf', 'torsion', 'air', 'articulated')] + ['air_compressor', 'light_coil', 'reinforced_coil', 'progressive_coil', 'high_strength_coil', 'industrial_coil', 'leaf_pack', 'torsion_bar'] + [d + '_damper' for d in ('conventional', 'reinforced', 'hydraulic', 'industrial', 'adjustable')], title=('Suspensão por peças', 'Suspension from parts'), steps=[
    dict(yaw=20, add=open_, mark=list(open_), text=('Estas rodas vêm sem mola. Independente agarra em chão irregular; rígida aguenta mais; a dianteira vira mais; a traseira não vira, mas leva mais peso.', 'These wheels come without a spring. Independent grips on uneven ground; rigid holds more; the front one steers more; the rear one does not steer but carries more.')),
    dict(yaw=20, add={(-5, 1, 0): hub('independent', 2), (-2, 1, 0): hub('rigid', 5), (1, 1, 0): hub('leaf', 1), (4, 1, 0): hub('torsion', 1)}, mark=list(open_), text=('Clique com uma mola e um amortecedor. Cada mola tem um limite de peso por roda: abaixo dele, sacode mais; acima, bate no fundo. Sem amortecedor, o veículo fica pulando.', 'Click with a spring and a damper. Each spring has a weight limit per wheel: below it, the ride is harsh; above it, it bottoms out. Without a damper the vehicle keeps bouncing.')),
    dict(yaw=20, remove=list(open_), add={(-4, 1, 0): hub('articulated', 4), (-1, 1, 0): hub('articulated', 4)}, mark=[(-4, 1, 0), (-1, 1, 0)], text=('A articulada trabalha aos pares, uma roda atrás da outra, a até 4 blocos. As duas repartem o peso e passam por pedras sem o veículo balançar tanto.', 'The articulated one works in pairs, one wheel behind the other, up to 4 blocks apart. Both share the weight and cross rocks with much less rocking.')),
    dict(yaw=20, remove=[(-4, 1, 0), (-1, 1, 0)], add={(-3, 1, 0): hub('air'), (1, 0, 0): 'air_compressor'}, mark=[(1, 0, 0)], turn={(1, 0, 0): FAST}, text=('A suspensão a ar fica sempre na mesma altura, com qualquer carga. Ponha um compressor no veículo e ligue o motor para encher. A tecla Y passa entre normal, alta e baixa.', 'Air suspension always sits at the same height, with any load. Put a compressor on the vehicle and run the engine to fill it. The Y key cycles normal, high and low.')),
])

# ---------- transmissao, direcao e freios ----------
def tyre(x, z, size=0): return {(x, 0, z): f"vehicle_wheel[facing={'west' if x < 0 else 'east'},spring=0,tire={size}]"}
L0, L1, L2, L3 = (0, 0, -3), (0, 0, -2), (0, 0, -1), (0, 0, 0); LINE = {L0: 'vehicle_engine[facing=south]', L1: 'manual_gearbox[facing=south]', L2: 'shaft[axis=z]', L3: 'open_differential[facing=north]'}
AXLE = {**tyre(-1, 0), **tyre(1, 0)}; G1 = .5 * FAST
four = {(0, 1, 0): 'vehicle_engine[facing=east]', (1, 1, 0): 'cardan[facing=west,turn=down]', (1, 0, 0): 'cardan[facing=west,turn=up]', (0, 0, 0): 'transfer_case[facing=north]', (0, 0, -1): 'shaft[axis=z]', (0, 0, 1): 'shaft[axis=z]', (0, 0, -2): 'open_differential[facing=north]', (0, 0, 2): 'open_differential[facing=north]', **tyre(-1, -2), **tyre(1, -2), **tyre(-1, 2), **tyre(1, 2)}
drivetrain = dict(id='drivetrain', yaw=215, icon='manual_gearbox', items=['manual_gearbox', 'automatic_gearbox', 'multi_gearbox', 'industrial_transmission', 'reduction_box', 'multiplier_box', 'shaft_coupling', 'open_differential', 'lockable_differential', 'industrial_differential', 'torque_distributor', 'transfer_case'], title=('Câmbio e diferencial', 'Gearbox and differential'), steps=[
    dict(add={L0: LINE[L0], L1: LINE[L1], L2: LINE[L2]}, mark=[L1], turn={L0: FAST, L1: (FAST, G1), L2: G1}, text=('A caixa vai entre o motor e as rodas, com a saída para longe do motor. V sobe e Z desce a marcha. A manual só troca na sua mão, e engata mais depressa com uma embreagem na linha. A automática troca sozinha.', 'The gearbox goes between the engine and the wheels, output away from the engine. V shifts up and Z down. The manual one only shifts by hand, and faster with a clutch in line. The automatic shifts by itself.')),
    dict(add={L3: LINE[L3], **AXLE}, mark=[L3], turn={L0: FAST, L1: (FAST, G1), L2: G1, L3: G1, **{p: .5 * G1 for p in AXLE}}, text=('O diferencial leva a força do eixo para as rodas dos dois lados e deixa o veículo virar mais. Cada peça tem um limite de torque escrito no item: motor forte demais faz a caixa patinar.', 'The differential takes the shaft to the wheels on both sides and lets the vehicle turn tighter. Each part has a torque limit written on the item: too strong an engine makes the box slip.')),
    dict(add={L3: 'lockable_differential[facing=north]'}, mark=[L3], turn={L0: FAST, L1: (FAST, G1), L2: G1, L3: G1, **{p: .5 * G1 for p in AXLE}}, text=('Se uma roda patina na lama, o aberto deixa a outra sem força. No bloqueável, a tecla I prende as duas: sai do atoleiro, mas vira menos e gasta pneu. O industrial faz isso sozinho, em parte.', 'If one wheel slips in the mud, the open one leaves the other without force. On the locking one, I ties both: it gets out of the mud, but turns less and wears tires. The industrial one does part of it by itself.')),
    dict(yaw=35, remove=[L0, L1, L2, L3, *AXLE], add=four, mark=[(0, 0, 0)], turn={(0, 1, 0): FAST, (1, 1, 0): FAST, (1, 0, 0): FAST, **{(0, 0, z): FAST for z in (-2, -1, 0, 1, 2)}, **{(x, 0, z): .5 * FAST for x in (-1, 1) for z in (-2, 2)}}, text=('Tração nas quatro: a caixa de transferência recebe o motor pelo lado ou por cima e manda para a frente e para trás. Agache e clique para a reduzida. Com rodas de tamanhos diferentes, use o distribuidor de torque no lugar dela.', 'Four-wheel drive: the transfer case takes the engine from the side or top and drives front and rear. Sneak-click for low range. With different wheel sizes, use the torque distributor instead.')),
])
WS = {(-2, 0, 0): "vehicle_wheel[facing=west,spring=0,tire=0]", (2, 0, 0): "vehicle_wheel[facing=east,spring=0,tire=0]"}
brakes = dict(id='brakes', icon='disc_brake', items=['steering_rod', 'steering_shaft', 'steering_box', 'tie_rod_end'] + [k + '_brake' for k in ('mechanical', 'disc', 'drum', 'hydraulic', 'industrial', 'parking')], title=('Direção e freios', 'Steering and brakes'), steps=[
    dict(add={(0, 2, 0): 'cockpit[facing=north]', (0, 1, 0): 'steering_shaft[axis=y]', (0, 0, 0): 'steering_box', **{(x, 0, 0): 'steering_rod' for x in (-1, 1)}, **WS}, mark=[(0, 1, 0), (0, 0, 0)], text=('O eixo de direção desce do painel e só liga pelas pontas. A caixa de direção, no caminho, faz as rodas virarem 35% mais. Depressa, o volante sempre vira menos, para não capotar.', 'The steering shaft comes down from the cockpit and only joins at its ends. A steering box in the path makes the wheels steer 35% more. At speed the wheel always turns less, to avoid rolling over.')),
    dict(add={(x, 0, 0): 'tie_rod_end' for x in (-1, 1)}, mark=[(-1, 0, 0), (1, 0, 0)], text=('Com um terminal de direção encostado na roda, a de dentro da curva vira mais que a de fora, como num carro de verdade: as duas rolam em vez de arrastar.', 'With a tie rod end touching the wheel, the inner one turns more than the outer one, like on a real car: both roll instead of dragging.')),
    dict(mark=list(WS), text=('Toda roda já freia um pouco. Para peso ou velocidade, clique nela com um freio. Cada um tem limite de peso e de calor: descer longe freando esquenta e enfraquece. O painel avisa. Agachado e de mão vazia, ele sai.', 'Every wheel already brakes a little. For weight or speed, click it with a brake. Each has a weight and a heat limit: long braking downhill heats and weakens it. The panel warns you. Sneak with an empty hand to take it off.')),
    dict(mark=list(WS), text=('O freio de estacionamento encaixa junto de outro. A tecla M prende as rodas: o veículo não anda nem acelerando, e fica parado na ladeira. O hidráulico precisa do motor ligado para fazer toda a força.', 'The parking brake fits beside another one. M holds the wheels: the vehicle does not move even with throttle, and stays put on a slope. The hydraulic one needs the engine running for full force.')),
])

# ---------- esteiras ----------
def track(z, role, belt=0, x=-1, lo=-2, hi=2):
    west = x < 0; south, north = z < hi, z > lo; left, right = (south, north) if west else (north, south)
    return f"{role}[facing={'west' if west else 'east'},belt={belt},left={str(bool(belt) and left).lower()},right={str(bool(belt) and right).lower()}]"
ROLES = {-2: 'track_sprocket', -1: 'track_roller', 0: 'sprung_track_roller', 1: 'track_roller', 2: 'track_tensioner'}
def side_row(x, belt): return {(x, 0, z): track(z, r, belt, x) for z, r in ROLES.items()}
CORE = {(0, 0, 0): 'vehicle_engine[facing=north]', (0, 0, -1): 'shaft[axis=z]', (0, 0, -2): 'track_differential[facing=south]'}
TURN = {(0, 0, 0): FAST, (0, 0, -1): FAST, (0, 0, -2): FAST}
tracks = dict(id='tracks', yaw=-60, icon='steel_track', items=['track_sprocket', 'track_idler', 'track_tensioner', 'track_roller', 'sprung_track_roller', 'track_carrier', 'track_frame', 'track_differential'] + [t + '_track' for t in ('light_rubber', 'reinforced_rubber', 'steel', 'heavy_steel', 'mining', 'wide', 'narrow', 'modular', 'high_grip')], title=('Esteiras', 'Tracks'), steps=[
    dict(add=side_row(-1, 0), mark=[(-1, 0, -2), (-1, 0, 2)], text=('Ponha as rodas em fila, viradas para fora. Em cada ponta vai uma roda motriz, uma guia ou um tensor; no meio, roletes. A motriz é a única que recebe a força do motor.', 'Place the wheels in a row, facing out. Each end takes a sprocket, an idler or a tensioner; rollers go between. The sprocket is the only one that takes engine power.')),
    dict(add=side_row(-1, 3), mark=[(-1, 0, 0)], text=('Clique na fila com uma esteira: ela dá a volta em todas. O tensor a mantém esticada; sem ele, pula nos dentes e gasta mais. Fila com mais de 4 rodas pede um rolete superior a cada 5.', 'Click the row with a track: it wraps around all of them. The tensioner keeps it tight; without one it skips and wears faster. A row longer than 4 wants one carrier roller per 5 wheels.')),
    dict(add={**CORE, **side_row(1, 3)}, mark=[(0, 0, -2)], turn={**TURN, **{(x, 0, z): .5 * FAST for x in (-1, 1) for z in ROLES}}, text=('Do outro lado vai outra fila, e entre as duas motrizes, um diferencial para esteiras ligado ao motor. Ligue o painel a ele com barras de direção, por cima ou por baixo.', 'The other side gets its own row, and a track differential linked to the engine goes between the two sprockets. Join the cockpit to it with steering rods, on its top or bottom.')),
    dict(add={}, mark=[(-1, 0, 0), (1, 0, 0)], turn={**TURN, **{(x, 0, z): .5 * FAST * x for x in (-1, 1) for z in ROLES}}, text=('Andando, A e D deixam uma esteira mais lenta e o veículo faz a curva. Parado, elas giram ao contrário e ele roda no lugar. Outra saída é um motor para cada lado.', 'While moving, A and D slow one track and the vehicle turns. Standing still they run opposite ways and it spins on the spot. Another way is one engine per side.')),
])

# ---------- articulacoes ----------
def halves(): return {**{(x, 0, z): f"vehicle_wheel[facing={'west' if x < 0 else 'east'},spring=0,tire=0]" for x in (-1, 1) for z in (-2, 2)}, (0, 0, -2): 'shaft[axis=x]', (0, 0, 2): 'vehicle_engine[facing=east]', (0, 0, -1): 'steering_rod', (0, 0, 1): 'medium_chassis', (0, 1, -2): 'cockpit[facing=north]', (0, 1, -1): 'vehicle_seat[facing=south]'}
ARM = {(0, 2, 0): 'arm_joint[facing=north,rolled=false,keys=0]', (0, 2, -1): 'vehicle_frame', (0, 2, -2): 'vehicle_frame'}
joints = dict(id='joints', yaw=-60, icon='arm_joint', items=['articulated_joint', 'arm_joint', 'turntable'], title=('Articulações e braços', 'Joints and arms'), steps=[
    dict(add={**halves(), (0, 0, 0): 'articulated_joint[facing=south]'}, mark=[(0, 0, 0)], text=('A articulação de chassi vai entre duas metades. Com uma barra de direção até ela, A e D dobram o veículo no meio. As metades só podem se tocar por ela: deixe um bloco livre dos lados.', 'The chassis joint goes between two halves. With a steering rod to it, A and D bend the vehicle in the middle. The halves may only touch through it: leave one block free at its sides.')),
    dict(remove=list(halves()), add={(0, 0, 0): 'medium_chassis', (0, 0, 1): 'vehicle_engine[facing=north]', (0, 1, 0): 'shaft[axis=y]', (0, 1, 1): 'steering_rod', (0, 2, 1): 'shaft[axis=z]', **ARM}, mark=[(0, 2, 0)], motion=dict(kind='swing', axis='x', at=[0, 2.5, 0.5], reach=0.6, seconds=4, blocks=[(0, 2, -1), (0, 2, -2)]), text=('A junta de braço move o que está na frente dela. Atrás dela chega um eixo do motor, e uma barra de direção encosta nela. Sentado, use ↑ e ↓. Agachado, clique nela para ir para os lados.', 'The arm joint moves what is in front of it. An engine shaft reaches its back, and a steering rod touches it. Seated, use ↑ and ↓. Sneak-click it to swing sideways instead.')),
    dict(add={(0, 2, -3): 'arm_joint[facing=north,rolled=false,keys=0]', (0, 2, -4): 'vehicle_frame'}, mark=[(0, 2, -3)], text=('Mais juntas no mesmo braço não precisam de eixo nem de barra. Cada uma ganha outras teclas; um clique de mão vazia as troca. Peso demais: ponha duas juntas lado a lado.', 'More joints on the same arm need no shaft or rod. Each gets its own keys; an empty-hand click changes them. Too heavy: put two joints side by side.')),
    dict(remove=[(0, 2, 0), (0, 2, 1), (0, 2, -1), (0, 2, -2), (0, 2, -3), (0, 2, -4)], add={(0, 2, 0): 'turntable[facing=up]', (0, 2, 1): 'steering_rod', (0, 3, 0): 'medium_chassis', (0, 3, -1): 'arm_joint[facing=north,rolled=false,keys=0]', (0, 3, -2): 'vehicle_frame', (0, 3, -3): 'vehicle_frame'}, mark=[(0, 2, 0)], text=('A base giratória gira sem parar o que está em cima, com → e ←. O eixo entra por baixo e segue para o braço. O que está em cima não pode encostar no resto do veículo.', 'The turntable turns what is on top of it, without end, with → and ←. The shaft enters from below and carries on to the arm. What is on top must not touch the rest of the vehicle.')),
])

# ---------- oleo ----------
def oil(part, side='north', opened=4): return f'hydraulic_{part}[facing={side},open={opened}]'
hydraulics = dict(id='hydraulics', yaw=-60, icon='hydraulic_pump', items=['hydraulic_pump', 'hydraulic_reservoir', 'hydraulic_hose', 'hydraulic_oil'], title=('Óleo sob pressão', 'Oil under pressure'), steps=[
    dict(add={(0, 0, 1): 'vehicle_engine[facing=north]', (0, 0, 0): oil('pump', 'south'), (0, 0, -1): oil('reservoir'), (0, 1, 0): 'hydraulic_hose', (0, 1, -1): 'hydraulic_hose'}, mark=[(0, 0, 0), (0, 0, -1)], text=('A ponta de eixo da bomba encosta no motor. As mangueiras juntam tudo. Clique no reservatório com óleo hidráulico: são 20 L para cada peça movida.', 'The shaft end of the pump touches the engine. Hoses join everything. Click the reservoir with hydraulic oil: 20 L for each moving part.')),
    dict(add={(0, 1, -2): 'hydraulic_hose', (0, 0, -2): oil('distributor'), (1, 0, -2): 'steering_rod', (1, 0, -1): 'steering_rod', (0, 1, -3): 'arm_joint[facing=north,rolled=false,keys=0]', (0, 1, -4): 'vehicle_frame', (0, 1, -5): 'digging_bucket[facing=north,filled=false]'}, mark=[(0, 0, -2), (0, 1, -3)], motion=dict(kind='swing', axis='x', at=[0, 1.5, -2.5], reach=0.5, seconds=4, blocks=[(0, 1, -4), (0, 1, -5)]), text=('O distribuidor leva o comando do painel, pelas mangueiras, a todos os braços. Com óleo eles erguem três vezes mais. A caçamba quebra e guarda os blocos para onde vai; X a esvazia.', 'The distributor takes the cockpit command along the hoses to every arm. With oil they lift three times more. The bucket breaks and keeps the blocks it moves into; X empties it.')),
    dict(remove=[(0, 1, -3), (0, 1, -4), (0, 1, -5)], add={(0, 1, -3): oil('valve', 'west', 2), (0, 1, -4): 'hydraulic_hose', (0, 2, -4): 'hydraulic_cylinder[facing=up,rolled=false,keys=0]', (0, 3, -4): 'medium_chassis'}, mark=[(0, 2, -4), (0, 1, -3)], text=('O cilindro empurra em linha reta, até 2 blocos, e só funciona com óleo. A válvula deixa passar menos: o que vem depois dela anda mais devagar. Várias peças de uma vez repartem a vazão; mais bombas dão mais.', 'The cylinder pushes in a straight line, up to 2 blocks, and only works with oil. The valve lets less through: what comes after it moves slower. Several parts at once share the flow; more pumps give more.')),
    dict(add={(0, 0, -4): 'hydraulic_hose', (-1, 0, -4): oil('motor', 'west'), (1, 0, -4): oil('motor', 'east'), (-2, 0, -4): 'vehicle_wheel[facing=west,spring=0,tire=0]', (2, 0, -4): 'vehicle_wheel[facing=east,spring=0,tire=0]', (0, 2, 0): oil('filter')}, mark=[(-1, 0, -4), (1, 0, -4), (0, 2, 0)], text=('Motores hidráulicos giram as rodas sem eixo até o motor. O óleo se suja e perde força: um filtro no circuito demora muito mais. Há também direção e suspensão hidráulicas.', 'Hydraulic motors turn the wheels with no shaft to the engine. Oil gets dirty and loses strength: a filter on the circuit makes it last far longer. There are hydraulic steering and suspension too.')),
])

# ---------- maquina completa: escavadeira de esteiras (a mesma da vitrine) ----------
XROLES = ['track_tensioner', 'sprung_track_roller', 'sprung_track_roller', 'track_carrier', 'sprung_track_roller', 'track_roller', 'track_sprocket']
xbase = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', **{at(b, l, 1): 'heavy_chassis' for b in range(7) for l in (-1, 1)}, **{at(b, l, 0): 'heavy_chassis' for b in range(6) for l in (-1, 1)},
         **{at(b, 0, 1): 'steering_rod' for b in range(4)}, at(4, 0, 1): oil('distributor'), at(5, 0, 1): 'hydraulic_hose', at(6, 0, 1): oil('filter'),
         at(4, 0, 0): 'vehicle_engine[facing=north]', at(5, 0, 0): oil('pump', 'south'), at(6, 0, 0): oil('reservoir'), **{at(6, l, 0): oil('motor', 'west' if l < 0 else 'east') for l in (-1, 1)},
         **{at(b, 2 * l, 0): track(-b, r, 3, l, -6, 0) for b, r in enumerate(XROLES) for l in (-1, 1)}}
xtower = {at(5, 0, 2): 'turntable[facing=up]', at(5, 0, 3): 'hydraulic_hose', at(5, 0, 4): 'hydraulic_hose', at(6, 0, 3): 'heavy_chassis', at(7, 0, 3): 'minecraft:iron_block',
          **{at(b, l, 3): skin('car_body', 'yellow') for b in (5, 6) for l in (-1, 1)}}
xarm = {at(4, 0, 4): 'arm_joint[facing=south,rolled=false,keys=0]', **{at(b, 0, 4): 'vehicle_frame' for b in (3, 2, 1, 0, -2, -3)}, at(-1, 0, 4): 'arm_joint[facing=south,rolled=false,keys=0]',
        **{at(-4, l, 4): 'digging_bucket[facing=south,filled=false]' for l in (-1, 0, 1)}}
excavator = dict(id='excavator', yaw=-60, icon='digging_bucket', items=[], title=('Uma escavadeira de esteiras', 'A tracked excavator'), steps=[
    dict(add=xbase, mark=[at(6, -1, 0), at(6, 1, 0), at(5, 0, 0)], text=('Tudo junto numa máquina só. A base tem duas filas de esteira de aço e, em vez de eixos, um motor hidráulico encostado em cada roda motriz. Com o distribuidor ligado ao painel, A e D giram as esteiras em sentidos contrários, até parada.', 'Everything together in one machine. The base has two rows of steel track and, instead of shafts, a hydraulic motor against each sprocket. With the distributor linked to the cockpit, A and D run the tracks opposite ways, even standing still.')),
    dict(add=xtower, mark=[at(5, 0, 2), at(7, 0, 3)], text=('Em cima, a base giratória carrega a torre. A mangueira atravessa a base e leva o óleo para cima. O bloco de ferro atrás equilibra o peso do braço.', 'On top, the turntable carries the upper body. The hose passes through the turntable and takes the oil up. The iron block at the back balances the arm.')),
    dict(add=xarm, mark=[at(4, 0, 4), at(-1, 0, 4)], text=('Duas juntas de braço e três caçambas na ponta. Sentado, ↑ e ↓ erguem o braço, ← e → giram a torre, e a outra junta usa Page Up e Page Down. X despeja a caçamba.', 'Two arm joints and three buckets at the end. Seated, ↑ and ↓ raise the arm, ← and → turn the upper body, and the other joint uses Page Up and Page Down. X dumps the bucket.')),
    dict(mark=[at(6, 0, 0)], text=('Encha o reservatório com óleo antes de montar. A oficina mostra a ficha: massa, potência e o que falta. Monte clicando no painel e ligue com R.', 'Fill the reservoir with oil before assembling. The workshop shows the specs: mass, power and anything missing. Assemble by clicking the cockpit and start with R.')),
])

# ---------- 13 helicoptero ----------
hull = {at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', **{at(b, 0, 1): 'vehicle_frame' for b in range(4)}, **{at(b, l, u): 'vehicle_frame' for b in (0, 3) for l in (-1, 1) for u in (0, 1)}}
mast = {at(3, 0, 2): 'vehicle_engine[facing=north]', at(2, 0, 2): 'cardan[facing=north,turn=up]', at(2, 0, 3): 'shaft[axis=y]'}; rotor = {at(2, 0, 4): 'propeller[facing=up,size=2]', at(2, 0, 5): 'propeller[facing=up,size=2]'}
helicopter = dict(id='helicopter', yaw=-50, icon='propeller', items=['propeller'], title=('Um helicóptero', 'A helicopter'), steps=[
    dict(add=hull, text=('Mesma cabine do carro, com pés no lugar das rodas. O peso precisa ficar bem embaixo do rotor.', 'The same cabin as the car, with skids instead of wheels. The weight must sit right under the rotor.')),
    dict(add=mast, mark=list(mast), text=('O motor gira a hélice por um eixo: aqui, um eixo de curva vira a força para cima.', 'The engine turns the propeller through a shaft: here a corner shaft bends the power upward.')),
    dict(add=rotor, mark=list(rotor), text=('Agachado, clique na hélice para mudar o tamanho. Viradas para cima, elas levantam; para a frente, empurram.', 'Sneak-click the propeller to change its size. Facing up they lift; facing forward they push.')),
    dict(turn=turning((*mast, *rotor), FAST), motion=dict(kind='slide', axis='y', at=[0, 0, 0], reach=2.0, seconds=6, blocks='all'), text=('R liga. Espaço sobe e Ctrl desce; solto, ele mantém a altura. W, S, A e D inclinam e viram. Pouse antes de levantar do assento.', 'R starts it. Space climbs and Ctrl descends; hands off, it holds its height. W, S, A and D tilt and turn. Land before leaving the seat.')),
])

# ---------- helicoptero de rotor ----------
hub_main = {at(2, 0, 4): 'rotor_hub[facing=up,blades=4,blade=1,reversed=false]'}
boom = {**{at(b, 0, 2): 'shaft[axis=z]' for b in range(4, 9)}, at(9, 0, 2): 'cardan[facing=south,turn=side]'}
hub_tail = {at(9, -1, 2): 'rotor_hub[facing=west,blades=2,blade=0,reversed=false]'}
rotorcraft = dict(id='rotorcraft', yaw=-60, icon='rotor_hub', items=['rotor_hub', 'rotor_blade_wood', 'rotor_blade_steel', 'rotor_blade_composite'], title=('Rotor de verdade', 'A real rotor'), steps=[
    dict(add={**hull, **mast, **hub_main}, mark=list(hub_main), text=('Cubo de rotor no alto do eixo. Clique nele com uma pá de cada vez: de 2 a 6, todas do mesmo tipo. Pás mais longas e em maior número levantam mais.', 'Rotor hub on top of the shaft. Click it with one blade at a time: 2 to 6, all of the same type. Longer and more blades lift more.')),
    dict(turn=turning((*mast, *hub_main), FAST), text=('Um rotor só gira para um lado, e o motor torce o helicóptero para o outro. Sem nada para segurar, ele roda no lugar e o jogo avisa ao montar.', 'A lone rotor turns one way and the engine twists the helicopter the other way. With nothing to hold it, it spins on the spot, and the game warns you when assembling.')),
    dict(add={**boom, **hub_tail}, mark=list(hub_tail), turn=turning((*mast, *hub_main, *boom, *hub_tail), FAST), text=('Rotor de cauda: um cubo virado para o lado, longe do rotor de cima, ligado ao mesmo motor. Ele empurra de lado e segura a torção; A e D mudam o quanto ele empurra, e o helicóptero vira.', 'Tail rotor: a hub facing sideways, far from the main rotor, linked to the same engine. It pushes sideways and holds the twist; A and D change how hard it pushes, and the helicopter turns.')),
    dict(mark=list(hub_main), text=('Outra saída: dois rotores, um girando ao contrário (clique com a mão vazia troca o sentido). Um anula a torção do outro, sem rotor de cauda. Agachado com a mão vazia tira uma pá.', 'Another way: two rotors, one turning the other way (an empty-hand click flips it). Each cancels the other\'s twist, with no tail rotor. Sneak with an empty hand to take a blade off.')),
])

# ---------- 14 aviao ----------
spine = {**{at(b, 0, 1): 'steering_rod' for b in range(8)}, at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]'}
wings = {at(b, s * i, 1): 'wing[facing=south,upright=false]' for b in (1, 2) for s in (-1, 1) for i in range(1, 6)}; gear = {at(1, -1, 0): 'vehicle_wheel[facing=west,spring=0,tire=0]', at(1, 1, 0): 'vehicle_wheel[facing=east,spring=0,tire=0]', at(6, 0, 0): 'vehicle_wheel[facing=east,spring=0,tire=0]'}
nose = {at(-1, 0, 1): 'vehicle_engine[facing=north]', at(-2, 0, 1): 'propeller[facing=south,size=1]'}
flaps = {**{at(3, s * i, 1): 'steering_rod' for s in (-1, 1) for i in (1, 2, 3)}, **{at(3, s * i, 1): 'control_surface[facing=south,upright=false]' for s in (-1, 1) for i in (4, 5)}, **{at(7, s * i, 1): 'control_surface[facing=south,upright=false]' for s in (-1, 1) for i in (1, 2)}, **{at(7, 0, u): 'control_surface[facing=south,upright=true]' for u in (2, 3)}}
airplane = dict(id='airplane', icon='wing', items=['wing', 'control_surface', 'envelope', 'hydrogen_cylinder'], title=('Um avião', 'An airplane'), steps=[
    dict(add={**spine, **wings, **gear}, mark=[at(1, -5, 1), at(1, 5, 1)], text=('Asas seguram o avião quando ele corre. O peso fica um pouco à frente delas, senão ele empina.', 'Wings hold the plane up once it is fast. Keep the weight slightly ahead of them or it will pitch up.')),
    dict(add=nose, mark=list(nose), text=('Motor e hélice no nariz, encostados um no outro. A hélice só gira se um eixo, junta ou engrenagem a ligar ao motor.', 'Engine and propeller at the nose, touching each other. The propeller only turns if a shaft, joint or gear links it to the engine.')),
    dict(yaw=215, add=flaps, mark=[p for p, s in flaps.items() if s.startswith('control')], text=('Superfícies de controle nas pontas das asas e na cauda, ligadas ao painel por barras de direção. A que fica em pé é o leme.', 'Control surfaces go on the wing tips and the tail, linked to the cockpit by steering rods. The upright one is the rudder.')),
    dict(turn={**{p: FAST for p in nose}, **{p: FAST for p in gear}}, text=('Espaço aumenta o motor e Ctrl diminui. Corra em linha reta e puxe com S para subir. Se aparecer "estol", abaixe o nariz com W.', 'Space raises the throttle and Ctrl lowers it. Run straight and pull with S to climb. If "stall" appears, lower the nose with W.')),
])

# ---------- bimotor de quatro lugares (o mesmo da vitrine) ----------
def cabin16():
    out = {}
    for b in range(13):
        for l in (-1, 0, 1):
            for u in range(2, 4 if b == 0 else 5 if b == 1 else 6):
                if l == 0 and u == 2: out[at(b, l, u)] = 'steering_rod'
                elif b == 0 and u == 3: out[at(b, l, u)] = skin('car_slope', 'white')
                elif b == 1 and u == 4: out[at(b, l, u)] = skin('windshield', 'white')
                elif l and u == 4 and b in (3, 5, 7): out[at(b, l, u)] = skin('hull_window', 'white')
                elif l or u == 5 or b == 12: out[at(b, l, u)] = skin('car_body', 'red' if u == 3 else 'white')
    out.update({at(1, 0, 3): 'cockpit[facing=north]', **{at(b, 0, 3): 'vehicle_seat[facing=south]' for b in (2, 4, 6, 8)}, **{at(8, l, 2): 'steering_rod' for l in (-1, 1)}, **{at(b, 0, 2): 'steering_rod' for b in (13, 14, 15)}})
    return out
def foil(kind, up): return f"{kind}[facing=south,upright={str(up).lower()}]"
wings16 = {**{at(b, s * i, 2): foil('wing', False) for b in (5, 6, 7) for s in (-1, 1) for i in range(2, 10)}, **{at(14, s * i, 2): foil('wing', False) for s in (-1, 1) for i in (1, 2, 3)}, **{at(14, 0, u): foil('wing', True) for u in (3, 4, 5)}}
flaps16 = {**{at(8, s * i, 2): foil('control_surface', False) for s in (-1, 1) for i in range(2, 10)}, **{at(15, s * i, 2): foil('control_surface', False) for s in (-1, 1) for i in (1, 2, 3)}, **{at(15, 0, u): foil('control_surface', True) for u in (3, 4, 5)}}
motors16 = {at(5, s * 5, 3): 'vehicle_engine[facing=north]' for s in (-1, 1)}; props16 = {at(4, s * 5, 3): 'propeller[facing=south,size=1]' for s in (-1, 1)}
gear16 = {at(1, 0, 1): 'landing_gear[facing=east,spring=0,tire=0]', at(7, -3, 1): 'landing_gear[facing=west,spring=0,tire=0]', at(7, 3, 1): 'landing_gear[facing=east,spring=0,tire=0]'}
twin = dict(id='twin', yaw=215, icon='landing_gear', items=['landing_gear'], title=('Um bimotor', 'A twin-engine plane'), steps=[
    dict(add={**cabin16(), **gear16}, mark=list(gear16), text=('O trem de pouso fica um bloco acima do chão: a perna desce dele. Ponha um na frente, ligado à barra de direção, e dois logo atrás do peso.', 'Landing gear goes one block above the ground: its leg reaches down. Put one at the front, touching a steering rod, and two just behind the weight.')),
    dict(add={**wings16, **motors16, **props16}, mark=[*motors16, *props16], turn={p: FAST for p in (*motors16, *props16)}, text=('Um motor em cima de cada asa, à mesma distância do meio, com a hélice encostada na frente. Cada motor leva o próprio carvão.', 'One engine on top of each wing, at the same distance from the middle, with a propeller touching its front. Each engine carries its own coal.')),
    dict(yaw=35, add=flaps16, mark=[p for p in flaps16 if p[2] == at(8, 0, 0)[2]], text=('Superfícies ao longo de toda a asa fazem duas coisas: viram o avião e, com U, baixam juntas como flapes, para voar mais devagar.', 'Surfaces along the whole wing do two jobs: they bank the plane and, with U, drop together as flaps so it can fly slower.')),
    dict(turn={p: FAST for p in (*motors16, *props16)}, text=('No ar, K recolhe o trem e o avião corre mais. Para pousar, baixe o trem, alinhe com a pista e segure Ctrl: ele desce devagar, arredonda e freia sozinho.', 'In the air, K folds the gear and the plane goes faster. To land, lower it, line up with the runway and hold Ctrl: it comes down gently, flares and brakes by itself.')),
])

# ---------- formato da asa ----------
def tilted(kind, tilt): return f"{kind}[facing=south,tilt={tilt},upright=false]"
body_ws = {**{at(b, 0, 1): 'steering_rod' for b in range(9)}, at(0, 0, 2): 'cockpit[facing=north]', at(1, 0, 2): 'vehicle_seat[facing=south]', at(-1, 0, 1): 'vehicle_engine[facing=north]', at(-2, 0, 1): 'propeller[facing=south,size=1]',
           at(1, -1, 0): 'vehicle_wheel[facing=west,spring=0,tire=0]', at(1, 1, 0): 'vehicle_wheel[facing=east,spring=0,tire=0]', at(8, 0, 0): 'vehicle_wheel[facing=east,spring=0,tire=0]'}
straight_ws = {at(b, s * i, 1): foil('wing', False) for b in (2, 3) for s in (-1, 1) for i in range(1, 6)}
dihedral_ws = {at(b, s * i, 1): tilted('wing', 1 if s > 0 else 3) for b in (2, 3) for s in (-1, 1) for i in range(1, 6)}
swept_ws = {at(b + (i - 1) // 2, s * i, 1): tilted('wing', 1 if s > 0 else 3) for b in (2, 3) for s in (-1, 1) for i in range(1, 6)}
tail_ws = {**{at(8, s * i, 1): foil('control_surface', False) for s in (-1, 1) for i in (1, 2)}, **{at(8, 0, u): foil('control_surface', True) for u in (2, 3)}}
vtail_ws = {at(8, s * i, 1): tilted('control_surface', 2 if s > 0 else 4) for s in (-1, 1) for i in (1, 2, 3)}
wingshape = dict(id='wingshape', yaw=200, icon='wing', items=['wing', 'control_surface'], title=('O formato da asa', 'Wing shape'), steps=[
    dict(add={**body_ws, **straight_ws, **tail_ws}, mark=list(straight_ws), text=('Asa reta: segura o avião, mas não o endireita sozinha. A ajuda do painel nivela por você.', 'A straight wing holds the plane up but does not level it by itself. The cockpit assist levels it for you.')),
    dict(remove=list(straight_ws), add=dihedral_ws, mark=list(dihedral_ws), text=('Agachado com a mão vazia, a asa inclina. Pontas para cima dos dois lados (diedro): numa derrapada, o avião se endireita sozinho.', 'Sneak-click with an empty hand to tilt the wing. Tips up on both sides (dihedral): in a sideslip the plane levels itself.')),
    dict(remove=list(tail_ws), add=vtail_ws, mark=list(vtail_ws), text=('Cauda em V: duas superfícies a 45 graus fazem de profundor e de leme ao mesmo tempo, sem deriva em pé.', 'V-tail: two surfaces at 45 degrees work as elevator and rudder at once, with no upright fin.')),
    dict(remove=list(dihedral_ws), add=swept_ws, mark=list(swept_ws), text=('Asa enflechada: pontas mais para trás. Sustenta menos por grau e estola mais tarde, e o centro de sustentação recua.', 'Swept wing: tips further back. It lifts less per degree and stalls later, and the centre of lift moves back.')),
    dict(mark=[at(1, 0, 2)], text=('O peso precisa ficar um pouco à frente da asa. Na oficina, a ficha mostra envergadura, diedro, margem estática, se o avião é estável e o peso máximo: cada metro quadrado de asa leva 200 kg. Peso atrás demais e ele empina sem controle.', 'The weight must sit a little ahead of the wing. In the workshop the sheet shows span, dihedral, static margin, stability and maximum weight: each square metre of wing carries 200 kg. Too much weight at the back and it pitches up out of control.')),
])

def cabinjet():
    out = {}
    for b in range(0, 13):
        for l in (-1, 0, 1):
            for u in range(2, 6):
                if u - 2 > b + 1 or b == 12 and u == 5: continue
                if l == 0 and u == 2: out[at(b, l, u)] = 'steering_rod'
                elif u == 3 + b and b < 3: out[at(b, l, u)] = skin('windshield' if b == 1 else 'car_slope', 'white')
                elif (b, u) in ((11, 5), (12, 4)): out[at(b, l, u)] = skin('car_slope', 'white').replace('south', 'north')
                elif l and u == 4 and b in (3, 5, 7): out[at(b, l, u)] = skin('hull_window', 'white')
                elif l or u == 5 or b == 12: out[at(b, l, u)] = skin('car_body', 'blue' if u == 3 else 'white')
    out.update({at(1, 0, 3): 'cockpit[facing=north]', **{at(b, 0, 3): 'vehicle_seat[facing=south]' for b in (2, 4, 6, 8)}, **{at(10, l, 2): 'steering_rod' for l in (-1, 1)}, **{at(b, 0, 2): 'steering_rod' for b in (13, 14, 15)}})
    return out
wingsj = {**{at(b, s * i, 2): foil('wing', False) for s in (-1, 1) for i in range(2, 10) for b in range(6 + i // 3, 10)}, **{at(10, s * i, 2): foil('control_surface', False) for s in (-1, 1) for i in range(2, 10)},
          **{at(14, s * i, 2): foil('wing', False) for s in (-1, 1) for i in range(1, 5)}, **{at(15, s * i, 2): foil('control_surface', False) for s in (-1, 1) for i in range(1, 5)},
          **{at(14, 0, u): foil('wing', True) for u in (3, 4, 5)}, **{at(15, 0, u): foil('control_surface', True) for u in (3, 4, 5)}}
gearj = {at(1, 0, 1): 'landing_gear[facing=east,spring=0,tire=0]', at(9, -3, 1): 'landing_gear[facing=west,spring=0,tire=0]', at(9, 3, 1): 'landing_gear[facing=east,spring=0,tire=0]'}
JETS = [at(11, s * 2, 4) for s in (-1, 1)]; tankj = {at(5, 0, 3): 'fuel_tank'}
jet = dict(id='jet', yaw=35, icon='jet_engine_block', items=['jet_engine_block', 'turbofan_engine_block', 'fuel_tank', 'jet_fan', 'jet_compressor', 'jet_combustor', 'jet_turbine'], title=('Um jato', 'A jet'), steps=[
    dict(add={**cabinjet(), **gearj, **wingsj}, text=('A fuselagem e o trem são como os do bimotor. A asa fica mais atrás, porque os motores também vão atrás. Bico e cauda inclinados deixam o ar escorregar.', 'The body and gear are like the twin. The wing sits further back, because the engines go at the back too. A sloped nose and tail let the air slip past.')),
    dict(add={p: 'jet_engine_block[facing=south,parts=0]' for p in JETS}, mark=JETS, text=('Ponha o motor a jato vazio olhando para a frente do avião: a entrada de ar fica para lá. Ele empurra sozinho: não leva eixo, engrenagem nem hélice.', 'Place the empty jet engine while facing the front of the plane: its intake goes that way. It pushes by itself: no shaft, gears or propeller.')),
    dict(yaw=215, add={p: 'jet_engine_block[facing=south,parts=3]' for p in JETS}, mark=JETS, text=('Clique com cada peça, na ordem: ventoinha, compressor, câmara de combustão, turbina, alimentador e ignição.', 'Click with each part, in order: fan, compressor, combustion chamber, turbine, fuel feeder and igniter.')),
    dict(yaw=35, add={**{p: 'jet_engine_block[facing=south,parts=6]' for p in JETS}, **tankj}, mark=[*JETS, *tankj], turn={p: FAST for p in JETS}, text=('Jatos gastam muito carvão. Abasteça cada motor e ponha um tanque de combustível: ele serve a todos os motores do veículo.', 'Jets burn a lot of coal. Fill each engine and add a fuel tank: it feeds every engine on the vehicle.')),
    dict(yaw=215, turn={p: FAST for p in JETS}, text=('Use uma pista comprida: espere passar de 120 km/h para subir. No pouso, Ctrl na pista também inverte o jato para frear. Para aviões enormes, use o turbofan, de 3 blocos.', 'Use a long runway: wait for more than 120 km/h before you climb. When landing, Ctrl on the runway also reverses the jets to brake. For huge planes, use the turbofan, 3 blocks wide.')),
])

# nave: casco de 3 x 4 x 9, saias dos lados e o chao cheio de cabos
def hullc():
    out = {}
    for b in range(9):
        for l in (-1, 0, 1):
            out[at(b, l, 2)] = skin('car_body', 'black')
            if b == 0: out[at(b, l, 3)] = skin('car_slope', 'white')
            elif b == 1: out[at(b, l, 4)] = skin('windshield', 'white')
            else: out[at(b, l, 5)] = skin('car_slope' if b in (2, 8) else 'car_body', 'white', 'north' if b == 8 else 'south')
            if b and (l or b == 8): out[at(b, l, 3)] = skin('car_body', 'light_blue')
            if b > 1 and (l or b == 8): out[at(b, l, 4)] = skin('hull_window' if l and b in (3, 5) else 'car_body', 'white')
    for l in (-2, 2): out.update({at(1, l, 2): skin('car_slope', 'white'), at(8, l, 2): skin('car_slope', 'white', 'north'), **{at(b, l, 2): skin('car_body', 'white') for b in (3, 4, 5, 6)}, at(6, l, 3): skin('car_slope', 'white')})
    out.update({at(2, 0, 3): 'cockpit[facing=north]', at(3, 0, 3): 'vehicle_seat[facing=south]', at(4, 0, 3): 'vehicle_seat[facing=south]'})
    return out
gearc = {at(b, l, 1): f"landing_gear[facing={'west' if l < 0 else 'east'},spring=0,tire=0]" for b in (1, 8) for l in (-1, 1)}
liftc = {at(b, l, 2): 'plasma_thruster[facing=up]' for b in (2, 7) for l in (-2, 2)}; pushc = {at(7, l, 3): 'plasma_thruster[facing=south]' for l in (-2, 2)}
wirec = [at(b, 0, 2) for b in range(2, 8)] + [at(b, l, 2) for b in (2, 7) for l in (-1, 1)] + [at(7, l, 3) for l in (-1, 1)]
powerc = {at(5, 0, 3): 'plasma_reactor[lit=true]', at(6, 0, 3): 'crystal_battery[terminals=down,charge=4,light=charging]'}; gyroc = {at(5, 0, 4): 'gyroscope'}; navc = {at(1, 0, 3): 'navigation_computer[facing=north]'}
FAN = 6.0; SLOWG = 3.0
craft = dict(id='craft', yaw=35, icon='plasma_thruster', items=['plasma_thruster', 'large_plasma_thruster', 'gyroscope', 'navigation_computer', 'plasma_reactor', 'crystal_battery', 'plasma_core'], title=('Uma nave', 'A spacecraft'), steps=[
    dict(add={**{p: s for p, s in hullc().items() if p[1] < 4}, **gearc, **liftc}, mark=list(liftc), text=('O propulsor de plasma empurra para onde você olha ao colocá-lo. Olhe para cima e ponha quatro, em volta do meio do peso. Eles precisam segurar a nave toda.', 'A plasma thruster pushes the way you look when placing it. Look up and place four around the middle of the weight. They must hold the whole craft.')),
    dict(add=pushc, mark=list(pushc), text=('Mais dois, olhando para a frente, para andar. Freios não precisa: ela se inclina para trás e para sozinha.', 'Two more, looking forward, to move. It needs no brakes: it leans back and stops by itself.')),
    dict(yaw=215, add={**powerc, **{p: 'electric_cable' for p in wirec}}, mark=[*powerc, *wirec], text=('Tudo é elétrico. O reator queima pó de blaze e carrega a bateria de cristal. Ligue os dois a todos os propulsores com cabos: no bocal eles não encostam.', 'Everything is electric. The reactor burns blaze powder and charges the crystal battery. Wire both to every thruster: cables do not join at the nozzle.')),
    dict(add={**gyroc, **navc}, mark=[*gyroc, *navc], turn={p: SLOWG for p in gyroc}, text=('O giroscópio vira a nave e a mantém nivelada. O computador de navegação guarda um destino: clique nele com uma bússola ligada a uma magnetita.', 'The gyroscope turns the craft and keeps it level. The navigation computer stores a destination: click it with a compass bound to a lodestone.')),
    dict(yaw=35, add={p: s for p, s in hullc().items() if p[1] >= 4}, turn={**{p: FAN for p in (*liftc, *pushc)}, **{p: SLOWG for p in gyroc}}, text=('R liga. Espaço sobe, Ctrl desce e pousa, W e S andam, A e D viram. Solte tudo e ela para no ar. A tecla O liga o piloto automático: ela sobe, passa por cima dos morros, vai e pousa lá.', 'R starts it. Space climbs, Ctrl descends and lands, W and S move, A and D turn. Let go and it stops in the air. O starts the autopilot: it climbs, clears the hills, goes there and lands.')),
])

# ---------- 15 entregas ----------
hauling = {**seat, **drive, **back, **front, **rods}; BOARD = (4, 0, 0); load = {at(2, 0, 2): 'freight_crate[load=0]', at(3, -1, 2): 'freight_crate[load=0]'}
deliveries = dict(id='deliveries', icon='contract_board', items=['contract_board', 'freight_crate', 'waybill', 'coal_lode', 'copper_lode', 'iron_lode'], title=('Entregas e jazidas', 'Deliveries and lodes'), steps=[
    dict(add={**hauling, BOARD: 'contract_board[facing=south]'}, mark=[BOARD], text=('O quadro de contratos mostra pedidos de vilas e de minério. Aldeões também pedem: agache e clique num deles com a mão vazia, duas vezes para aceitar.', 'The contract board shows orders from villages and for ore. Villagers ask too: sneak and click one with an empty hand, twice to accept.')),
    dict(add={(4, 0, -2): 'freight_crate[load=0]', (4, 0, -3): 'freight_crate[load=0]'}, mark=[(4, 0, -2), (4, 0, -3)], text=('Com os itens na mochila, use a guia: ela arruma um caixote pesado. Só vale a pelo menos 300 blocos do destino. Com ele nas mãos você anda devagar e não monta em nada.', 'With the items in your inventory, use the waybill: it packs a heavy crate. It must be at least 300 blocks from the destination. Holding one you walk slowly and cannot ride.')),
    dict(yaw=215, remove=[(4, 0, -2), (4, 0, -3)], add=load, mark=list(load), text=('Ponha os caixotes no veículo, encostados no chassi, antes de montar. O peso conta: distribua bem e use o motor certo.', 'Put the crates on the vehicle, touching the frame, before you assemble it. Weight matters: spread it out and use the right engine.')),
    dict(turn=rolling, text=('Na vila, desmonte o veículo, pegue o caixote e clique num aldeão ou no sino. A cada poucas entregas você sobe de nível, e os pedidos ficam maiores.', 'At the village, take the vehicle apart, pick up the crate and click a villager or the bell. Every few deliveries you level up and the orders grow.')),
    dict(remove=list(load), add={(4, 0, -4): 'iron_lode', (5, 0, -4): 'iron_lode', (4, 1, -4): 'iron_lode', (5, 0, -3): 'copper_lode', (4, 0, -3): 'coal_lode'}, mark=[(4, 1, -4)], text=('Jazidas são rochedos raros, longe uns dos outros. Cada bloco pesa 500 kg e rende muito minério no britador. O quadro diz onde fica a mais próxima.', 'Lodes are rare boulders, far apart. Each block weighs 500 kg and gives plenty of ore in the crusher. The board tells where the nearest one is.')),
])

# ---------- 16 quando nao funciona ----------
trouble = dict(id='trouble', icon='minecraft:iron_ingot', items=['machine_controller', 'sensor', 'logic_module', 'controller', 'monitor', 'production_desk'], title=('Quando não funciona', 'When it does not work'), steps=[
    dict(add={E: 'fuel_engine[facing=west,lit=true]', S1: 'shaft[axis=x]', P: 'press[facing=east]'}, mark=[S2], turn=turning((E, S1), FAST), text=('Falta um pedaço: as pontas precisam se encostar. Clique na máquina com a mão vazia, e ela diz por que parou.', 'A piece is missing: the ends must touch. Click the machine with an empty hand and it tells you why it stopped.')),
    dict(add={S2: 'shaft[axis=x]', P: 'press[facing=west]'}, mark=[P], turn=turning((E, S1, S2), FAST), text=('Aqui a prensa está de frente para o eixo. A entrada fica atrás: quebre e coloque virada para o outro lado.', 'Here the press faces the shaft. Its input is at the back: break it and place it facing the other way.')),
    dict(add={P: 'press[facing=east]', (3, 0, 1): 'minecraft:redstone_block'}, mark=[(3, 0, 1)], turn=turning((E, S1, S2), FAST), text=('Um sinal de redstone para algumas peças, e agachar e clicar desliga a máquina. Confira os dois.', 'A redstone signal stops some parts, and sneak-clicking switches the machine off. Check both.')),
    dict(remove=[(3, 0, 1)], turn=turning((E, S1, S2, P), FAST), mark=[P], text=('Máquinas se gastam. Clique com um lingote de ferro para consertar. Num veículo, o painel avisa peça solta, engrenagem travada e falta de força.', 'Machines wear out. Click with an iron ingot to repair. In a vehicle, the panel warns about loose parts, jammed gears and lack of power.')),
])

# ---------- oficina e acabamentos ----------
import json, os
def base(name, dz=0):
    """Um chassi pronto, como a oficina o constroi, com a frente ao norte."""
    b = json.load(open(os.path.join(os.path.dirname(__file__), '../../src/main/resources/data/mechanica/vehicle_chassis', name + '.json')))['blocks']
    return {(x, y, z + dz): v.replace('mechanica:', '') for k, v in b.items() for x, y, z in [map(int, k.split())]}
SHOP = {(0, 0, 6): 'vehicle_workshop[facing=north]', (1, 0, 6): 'minecraft:chest[facing=north]'}
BASE = base('car'); HOLE = (0, 1, 1)
workshop = dict(id='workshop', yaw=-35, icon='vehicle_workshop', items=['vehicle_workshop'], title=('Oficina Mecânica', 'Vehicle workshop'), steps=[
    dict(add={**SHOP, **BASE}, mark=[(0, 0, 6)], text=('Clique na oficina para ver o veículo desmontado mais perto, até 24 blocos. Sem nenhum, escolha em Projetos um dos seis chassis prontos: ela o constrói na frente dela.', 'Click the workshop to see the nearest vehicle that is not assembled, up to 24 blocks away. With none, pick one of the six ready chassis under Projects: it builds it in front of itself.')),
    dict(mark=[(1, 0, 6)], text=('Construir gasta os blocos do seu inventário e dos baús encostados nela. A lista mostra o que falta em vermelho.', 'Building uses blocks from your inventory and from chests against it. The list shows what is missing in red.')),
    dict(add={HOLE: 'vehicle_engine[facing=south]'}, mark=[HOLE], text=('O chassi pronto vem sem motor, com a vaga na ponta do eixo. A Ficha mostra massa, potência, velocidade, tração e o que está errado, antes de montar.', 'A ready chassis comes without an engine, with a gap at the end of the shaft. Specs show mass, power, speed, drive and what is wrong, before you assemble it.')),
    dict(add={(x, 0, z): f"vehicle_wheel[facing={'west' if x < 0 else 'east'},spring=0,tire=10]" for x in (-1, 1) for z in (0, 4)}, mark=[(-1, 0, 4)], text=('Clique numa peça do desenho: a aba Peças mostra o que você tem que encaixa ou substitui. A peça velha volta para o inventário.', 'Click a part in the drawing: the Parts tab shows what you hold that fits or replaces it. The old part returns to your inventory.')),
    dict(mark=list(BASE)[:1], text=('Dê um nome e salve o veículo inteiro como projeto, para refazê-lo quando quiser. Cola, barras de cardã, correias, combustível e peças de motor não são salvas.', 'Name the whole vehicle and save it as a project, to rebuild it whenever you like. Glue, driveshafts, belts, fuel and engine parts are not saved.')),
])
def trim(kind, side='north', color='blue', finish='paint', also=''): return f'{kind}[color={color},facing={side},finish={finish}{also}]'
SHELL = {**{(x, 1, -1): trim('bumper', finish='steel') for x in (-1, 0, 1)}, (0, 2, -1): trim('grille', finish='steel'), **{(x, 2, -1): 'headlight[facing=north,lit=true]' for x in (-1, 1)}, **{(x, 3, -1): skin('windshield', 'blue', 'north') for x in (-1, 0, 1)},
         **{(x, 2, 0): trim('dashboard', 'south', 'gray') for x in (-1, 1)}, **{(x, 4, z): skin('car_body', 'blue', 'north') for x in (-1, 0, 1) for z in (0, 1)}, **{(x, y, 2): skin('car_body', 'blue', 'north') for x in (-1, 0, 1) for y in (2, 3)}}
SIDE_SKIN = {**{(2 * s, 2, z): trim('cab_door', 'west' if s < 0 else 'east') for s in (-1, 1) for z in (0, 1)}}
STACKS = {(s, y, 3): 'exhaust_stack[facing=up]' for s in (-1, 1) for y in (2, 3, 4)}
bodywork = dict(id='bodywork', yaw=-35, icon='hood', items=['bumper', 'fender', 'hood', 'grille', 'cab_door', 'side_ladder', 'roll_bar', 'roof_rack', 'body_bracket', 'dashboard', 'tail_light', 'exhaust_stack'], title=('Acabamentos', 'Bodywork'), steps=[
    dict(add={**base('truck'), (0, 1, 2): 'vehicle_engine[facing=south]', **SHELL}, mark=[(x, 1, -1) for x in (-1, 0, 1)], text=('Acabamentos se prendem sozinhos ao chassi, como a lataria. Corante pinta; um clique de mão vazia troca o material entre tinta, aço e madeira.', 'Trim holds on to the chassis by itself, like body panels. Dye paints it; an empty-hand click changes the material between paint, steel and wood.')),
    dict(add=SIDE_SKIN, mark=list(SIDE_SKIN), text=('A porta abre com um clique, com o veículo desmontado; agachado, o clique troca o material dela. A escada lateral serve para subir.', 'The door opens with a click while the vehicle is not assembled; sneak-click to change its material. You can climb the side ladder.')),
    dict(yaw=145, add={**STACKS, **{(x, 1, 12): 'tail_light[facing=south,glow=2]' for x in (-1, 1)}, (0, 1, 12): trim('bumper', 'south', finish='steel')}, mark=[*[(x, 1, 12) for x in (-1, 1)], (-1, 4, 3), (1, 4, 3)], text=('A lanterna acende com os faróis e brilha forte ao frear. Com um escapamento em qualquer lugar, a fumaça dos motores sai pela ponta dele.', 'The tail light comes on with the headlights and glows bright while braking. With an exhaust stack anywhere, engine smoke comes out of its tip.')),
])

# ---------- motor montado bloco a bloco ----------
_ctrl = {(0, 0, 0): 'combustion_engine[facing=south,lit=false]', (-1, 0, 0): 'shaft[axis=x]'}
_crank = {(x, 0, 0): 'engine_crankshaft[facing=east]' for x in range(1, 5)}
_bank1 = {**{(x, 1, 0): 'engine_cylinder[facing=up]' for x in range(1, 5)}, **{(x, 2, 0): 'engine_diesel_head[facing=up]' for x in range(1, 5)}}
_bank2 = {**{(x, 0, -1): 'engine_cylinder[facing=north]' for x in range(1, 5)}, **{(x, 0, -2): 'engine_diesel_head[facing=north]' for x in range(1, 5)}}
_air = {(1, 3, 0): 'engine_intake[facing=up]', (2, 3, 0): 'engine_exhaust[facing=up]', (1, 0, -3): 'engine_intake[facing=north]', (2, 0, -3): 'engine_exhaust[facing=north]'}
_rest = {(0, -1, 0): 'engine_fuel_tank[facing=down]', (2, -1, 0): 'engine_starter[facing=down]', (3, -1, 0): 'engine_cooler[facing=down]', (4, -1, 0): 'engine_cooler[facing=down]', (1, -1, 0): 'engine_mount[facing=down]'}
builtengine = dict(id='builtengine', yaw=215, icon='combustion_engine', items=['combustion_engine', 'engine_crankshaft', 'engine_cylinder', 'engine_spark_head', 'engine_diesel_head', 'engine_intake', 'engine_exhaust', 'engine_cooler', 'engine_fuel_tank', 'engine_starter', 'engine_mount', 'gasoline_canister', 'diesel_canister', 'biofuel_canister'], title=('Motor montado', 'Built engine'), steps=[
    dict(add={**_ctrl, **_crank}, mark=list(_crank), text=('Comece pelo virabrequim: uma fila reta de blocos. Ponha o controlador na ponta, na mesma linha. A força sai pelo outro lado do controlador.', 'Start with the crankshaft: a straight row of blocks. Put the controller at the end, in the same line. Power leaves through the other side of the controller.')),
    dict(add=_bank1, mark=list(_bank1), text=('Encoste cilindros ao lado do virabrequim e feche cada um com um cabeçote: vela para gasolina, injetor para diesel. Todos para cima fazem um motor em linha.', 'Put cylinders beside the crankshaft and close each with a head: spark plug for gasoline, injector for diesel. All pointing up make an inline engine.')),
    dict(add=_bank2, mark=list(_bank2), text=('Uma segunda fileira de lado vira um V; do lado oposto, um contraposto. Cada bloco de virabrequim leva até 2 cilindros.', 'A second bank to the side makes a V; on the opposite side, an opposed engine. Each crankshaft block carries up to 2 cylinders.')),
    dict(add=_air, mark=list(_air), text=('Cada fileira de até 4 cilindros precisa de um coletor de admissão e um de escape tocando os cabeçotes.', 'Each bank of up to 4 cylinders needs an intake and an exhaust manifold touching the heads.')),
    dict(add=_rest, mark=list(_rest), text=('Por fim: tanque, motor de partida no virabrequim, arrefecedores para o calor e bases contra a vibração. Ponha galões no controlador e clique nele: ele mostra tipo, cilindros, classe, kW, RPM e torque, ou o que falta.', 'Finally: fuel tank, starter on the crankshaft, coolers for the heat and mounts against vibration. Put canisters in the controller and click it: it shows type, cylinders, class, kW, RPM and torque, or what is missing.')),
])

# ---------- motor eletrico montado ----------
_mc = {(0, 0, 0): 'built_motor[facing=south]', (-1, 0, 0): 'shaft[axis=x]'}
_mr = {(x, 0, 0): 'motor_rotor[facing=east]' for x in range(1, 4)}
_ms = {(x, 1, 0): 'motor_stator[facing=up]' for x in range(1, 4)}
_mw = {**{(x, 2, 0): 'motor_coil[facing=up]' for x in range(1, 4)}, **{(x, 1, 1): 'motor_coil[facing=south]' for x in range(1, 4)}}
_mx = {(1, 1, -1): 'motor_casing[facing=north]', (1, -1, 0): 'motor_bearing[facing=down]', (2, -1, 0): 'motor_starter[facing=down]'}
_mo = {(3, -1, 0): 'motor_inverter[facing=down]', (2, 3, 0): 'motor_fan[facing=up]', (4, 0, 0): 'motor_output', (5, 0, 0): 'shaft[axis=x]'}
builtmotor = dict(id='builtmotor', yaw=215, icon='built_motor', items=['built_motor', 'motor_rotor', 'motor_stator', 'motor_coil', 'motor_casing', 'motor_bearing', 'motor_inverter', 'motor_exciter', 'motor_starter', 'motor_fan', 'motor_output'], title=('Motor elétrico montado', 'Built electric motor'), steps=[
    dict(add={**_mc, **_mr}, mark=list(_mr), text=('O rotor é uma fila reta de blocos. Ponha o controlador na ponta, na mesma linha: a força sai pelo outro lado dele.', 'The rotor is a straight row of blocks. Put the controller at the end, in the same line: power leaves through its other side.')),
    dict(add=_ms, mark=list(_ms), text=('Encoste estatores do lado do rotor, até um em cada lado de cada bloco.', 'Put stators beside the rotor, up to one on each side of each block.')),
    dict(add=_mw, mark=list(_mw), text=('Cada estator segura até 2 bobinados de cobre. Cada bobinado soma 6 kW: aqui são 6, 36 kW.', 'Each stator holds up to 2 copper windings. Each winding adds 6 kW: here there are 6, 36 kW.')),
    dict(add=_mx, mark=list(_mx), text=('Uma carcaça magnética a cada 4 estatores, um mancal no rotor e, acima de 30 kW, a partida suave.', 'One magnetic casing for every 4 stators, a bearing on the rotor and, above 30 kW, the soft starter.')),
    dict(add=_mo, mark=list(_mo), text=('Opcionais: inversor para escolher o giro, ventilador contra o calor, excitatriz para virar síncrono e saída extra na outra ponta, que divide a força. Ligue cabos no controlador e clique nele.', 'Optional: inverter to choose the speed, fan against heat, exciter to make it synchronous and an extra output at the other end, which splits the power. Connect cables to the controller and click it.')),
])

# ---------- turbinas montadas ----------
_tc = {(0, 0, 0): 'built_turbine[facing=south]', (-1, 0, 0): 'shaft[axis=x]', **{(x, 0, 0): 'turbine_rotor[facing=east]' for x in range(1, 4)}}
_tb = {**{(x, 1, 0): 'turbine_blades[facing=up]' for x in range(1, 4)}, **{(x, -1, 0): 'turbine_blades[facing=down]' for x in range(1, 4)}, (1, 2, 0): 'turbine_casing[facing=up]', (3, 2, 0): 'turbine_casing[facing=up]'}
_tf = {(1, 0, 1): 'turbine_steam_inlet[facing=south]', (2, 0, 1): 'turbine_regulator[facing=south]', (1, 0, 2): 'steam_pipe', (1, 0, 3): 'boiler[facing=south,lit=true]'}
builtturbine = dict(id='builtturbine', yaw=215, icon='built_turbine', items=['built_turbine', 'turbine_rotor', 'turbine_blades', 'turbine_casing', 'turbine_steam_inlet', 'turbine_regulator', 'turbine_piston', 'turbine_distributor', 'turbine_expansion_chamber', 'turbine_water_intake', 'turbine_combustor', 'turbine_cooling'], title=('Turbinas montadas', 'Built turbines'), steps=[
    dict(add=_tc, mark=[p for p in _tc if p[0] > 0], turn=turning(((-1, 0, 0),), FAST), text=('O rotor é uma fila reta. O controlador encosta na ponta, na linha dele; a força sai pelo outro lado.', 'The rotor is a straight row. The controller touches its end, in line with it; power leaves through the other side.')),
    dict(add=_tb, mark=list(_tb), text=('Pás dos lados do rotor (até 4 por bloco) e uma carcaça a cada 4 pás. Cada bloco de rotor com pás é um estágio: mais estágios, mais rendimento.', 'Blades beside the rotor (up to 4 per block) and one casing for every 4 blades. Each rotor block with blades is a stage: more stages, more efficiency.')),
    dict(add=_tf, mark=list(_tf), text=('A alimentação decide o tipo. Câmara de vapor ligada à caldeira por cano, com regulador de pressão: turbina a vapor. Com pistões no lugar das pás: máquina a vapor.', 'The feed decides the type. A steam chamber piped to the boiler, with a pressure regulator: steam turbine. With pistons instead of blades: steam engine.')),
    dict(mark=[(1, 0, 1)], text=('Tomada d\'água com água em cima: turbina hidráulica, a força vem da altura da coluna. Câmara de combustão com galões no controlador: turbina a gás, que precisa de refrigeração.', 'A water intake with water above it: hydraulic turbine, power comes from the column height. A combustion chamber with canisters in the controller: gas turbine, which needs cooling.')),
])

# ---------- nucleos energeticos ----------
_ec = {(0, 0, 0): 'energy_core[facing=south]', (0, 0, -1): 'shaft[axis=z]'}
_en = {**{(x, 0, 0): 'core_flux_core[facing=up]' for x in (1, 2)}, **{(x, 1, 0): 'core_chamber[facing=up]' for x in (1, 2)}}
_ev = {(1, -1, 0): 'core_converter[facing=down]', (2, -1, 0): 'core_converter[facing=down]', (1, 0, 1): 'core_cooling[facing=south]', (2, 0, 1): 'core_cooling[facing=south]'}
_es = {(1, 0, -1): 'core_stabilizer[facing=north]', (2, 0, -1): 'core_stabilizer[facing=north]', (3, 0, 0): 'core_safety[facing=east]', (1, 2, 0): 'core_monitor[facing=up]'}
energycore = dict(id='energycore', yaw=215, icon='energy_core', items=['energy_core', 'core_hydrogen_core', 'core_flux_core', 'core_aether_core', 'core_chamber', 'core_stabilizer', 'core_cooling', 'core_converter', 'core_transmitter', 'core_monitor', 'core_safety', 'core_feed', 'flux_cell', 'aether_rod'], title=('Núcleos energéticos', 'Energy cores'), steps=[
    dict(add={**_ec, **_en}, mark=list(_en), text=('Encoste blocos de núcleo no controlador, cada um com uma câmara. O bloco decide o tipo: hidrogênio, fluxo experimental ou éter, uma fonte fictícia do jogo.', 'Attach core blocks to the controller, each with a chamber. The block decides the type: hydrogen, experimental flux or aether, a fictional source of the game.')),
    dict(add=_ev, mark=list(_ev), text=('Conversores levam a potência para a saída (100 kW cada) e a refrigeração tira o calor (60 kW cada). A força sai num eixo atrás do controlador; com um transmissor, vai para os cabos.', 'Converters carry power to the output (100 kW each) and cooling removes heat (60 kW each). Power leaves on a shaft behind the controller; with a transmitter, it goes to the cables.')),
    dict(add=_es, mark=list(_es), text=('Fluxo e éter são instáveis: estabilizadores seguram a instabilidade e o controle de segurança desliga o núcleo por 30 s se ela chegar a 100%. O monitoramento mostra tudo. Hidrogênio só pede o módulo de alimentação.', 'Flux and aether are unstable: stabilizers hold instability down and the safety control shuts the core down for 30 s if it reaches 100%. The monitor shows everything. Hydrogen only needs the feed module.')),
])

# ---------- painel industrial ----------
_pm = {(0, 0, 0): 'built_motor[facing=south]', (-1, 0, 0): 'shaft[axis=x]', **{(x, 0, 0): 'motor_rotor[facing=east]' for x in range(1, 3)}, **{(x, 1, 0): 'motor_stator[facing=up]' for x in range(1, 3)}, **{(x, 2, 0): 'motor_coil[facing=up]' for x in range(1, 3)}, (1, 1, -1): 'motor_casing[facing=north]', (1, -1, 0): 'motor_bearing[facing=down]'}
industrialpanel = dict(id='industrialpanel', yaw=215, icon='industrial_panel', items=['industrial_panel'], title=('Painel e manutenção', 'Panel and maintenance'), steps=[
    dict(add={**_pm, (0, 1, 0): 'industrial_panel[facing=south]'}, mark=[(0, 1, 0)], text=('Encoste o painel industrial em qualquer controlador montado e clique. Ele mostra giro, torque, potência, consumo, temperatura, eficiência, carga, desgaste, as peças, o que falta e os alertas, e tem os botões de ligar, regular e proteger.', 'Place the industrial panel against any built controller and click. It shows speed, torque, power, consumption, temperature, efficiency, load, wear, the parts, what is missing and alerts, and has buttons to switch on, adjust and protect.')),
    dict(mark=[(1, 2, 0), (2, 2, 0)], text=('As peças que mais trabalham se gastam com o tempo ligado, a carga e o calor. Passando da metade, o motor perde força; em 100% a peça quebra e o motor para. O painel diz qual bloco trocar; a manutenção (uma barra de ferro) zera tudo. A proteção automática para o motor antes de quebrar.', 'The parts that work hardest wear with running time, load and heat. Past half, the engine loses power; at 100% the part breaks and the engine stops. The panel says which block to replace; maintenance (one iron ingot) resets everything. Automatic protection stops the engine before it breaks.')),
])

LESSONS = [power, free, gears, cardan, line, metal, machining, engine, engines, builtengine, electricity, emotors, builtmotor, builtturbine, energycore, industrialpanel, steam, core, bearing, piston, car, ecar, roadster, pickup, truck, hybrid, boat, ship, submarine, wheels, tires, suspension, drivetrain, brakes, tracks, joints, hydraulics, excavator, workshop, bodywork, helicopter, rotorcraft, airplane, twin, wingshape, jet, craft, deliveries, trouble]
