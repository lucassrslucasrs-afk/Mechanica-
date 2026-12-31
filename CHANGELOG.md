# Mudanças

## Em desenvolvimento

- Motores montados nos veículos: o motor a combustão, o elétrico, as turbinas a vapor e a gás e os núcleos montados bloco a bloco agora funcionam como motor de carro, barco ou avião. A montagem lê a potência, o peso, o rendimento e o calor que as próprias peças calculam; o eixo sai pelo mesmo lado que no chão e liga na transmissão como os outros motores. As peças pesam o que valem e giram junto com o controlador enquanto o veículo anda. A turbina hidráulica não serve em veículo (não há queda d'água andando).
- Modelos 3D e animações dos motores montados: 49 blocos com modelo 3D próprio (combustão, elétrico, turbinas, núcleos, motor naval e painel) e 5 itens em 3D (galões, célula de fluxo, barra de éter). O controlador desenha as peças que se mexem de todo o motor pelo giro real do eixo: virabrequim, pistões em fase (bancadas em V e contrapostos), balancins na metade do giro, ventoinhas, rotor e anéis coletores, mancais, pás da turbina em volta do rotor, pistões e válvula da máquina a vapor, regulador de bolas que sobe com o giro, cristais e anéis dos núcleos que andam com a potência. Luzes indicadoras e telas acesas. As peças também andam no catálogo.
- Motores industriais, módulo 5 (painel e manutenção): painel industrial com tela para os quatro controladores montados (combustão, elétrico, turbina e núcleo): RPM, torque, potência, disponível, consumo, temperatura, eficiência, carga, desgaste, componentes, faltas e alertas; botões de ligar, desligar, inicializar, potência/carga, RPM (motor com inversor), prioridade na rede (motor elétrico), proteção automática e manutenção. Desgaste por peça nos motores elétricos, turbinas e núcleos: tempo ligado, carga e calor gastam; acima de metade perde até 20% da força, em 100% a peça quebra e o motor para até trocar aquele bloco ou fazer a manutenção.
- Motores industriais, módulo 4 (naval, hidrogênio, experimental e fictício): motor naval de 1500 kW para barcos, esfriado pela água do mar. Controlador de núcleo energético com três tipos de núcleo: célula de hidrogênio (gasta cilindros de hidrogênio), núcleo experimental de fluxo (célula de fluxo) e núcleo de éter, uma fonte inteiramente fictícia (barra de éter). Câmara, estabilizador, refrigeração avançada, conversor, transmissor (saída nos cabos), monitoramento, controle de segurança e módulo de alimentação. Instabilidade desliga o núcleo por 30 s; nada explode.
- Motores industriais, módulo 3 (vapor e turbinas): controlador de turbina montada com rotor, conjunto de pás, carcaça, conjunto de pistões a vapor, distribuidor de vapor, câmara de expansão, regulador de pressão, refrigeração, câmara de vapor, tomada d'água e câmara de combustão. A alimentação decide o tipo: turbina a vapor, máquina a vapor de pistões, turbina hidráulica ou turbina a gás. Usa as caldeiras e condensadores que já existiam (pelos canos de vapor), a coluna de água em cima da tomada e os galões do módulo 1. Mais estágios dão mais rendimento.
- Motores industriais, módulo 2 (motor elétrico montado): controlador, rotor, estator, bobinado, carcaça magnética, mancal, inversor, excitatriz, partida suave, ventilador e saída extra. Motor de indução ou síncrono (com excitatriz), potência pelas bobinas até o que o rotor aguenta, giro escolhido com inversor (25% a 100%), aquecimento e desarme por calor, sobrecarga ou perda de sincronismo. A força se divide entre o controlador e até 2 saídas extras; dois motores no mesmo eixo somam a força.
- Motores industriais, módulo 1 (motor montado): motor a combustão montado bloco a bloco com controlador, virabrequim, cilindros, cabeçotes (vela ou injetor), coletores de admissão e escape, arrefecedor, tanque, motor de partida e base. O jogo reconhece o formato (em linha, invertido, horizontal, em V, contraposto, radial), conta cilindros e calcula potência, giro, torque, consumo, calor e vibração; classe M1 a M5. Gasolina, diesel e biocombustível em galões feitos no misturador. Os motores antigos continuam iguais.
- Aeronaves, módulo 5 (painel): o jogador escolhe o que aparece no painel do veículo (velocidade, rumo e bússola, altura, inclinação, acelerador e potência, combustível e consumo, motor, estrutura, juntas e avisos) e se o painel completo fica sempre aberto. Fica em Esc → Mods → Mechanica → Configurar.
- Aeronaves, módulo 4 (danos e pouso): passar de 1,5 vezes o limite rasga a faixa de asa que mais sustenta (lona rasgada, menos sustentação, estol antes, mais arrasto) e batida forte rasga a mais baixa; o estrago fica salvo nos blocos e só a troca na oficina conserta. Pouso duro (mais de 3,5 m/s) gasta molas, amortecedores e pneus. Avisos novos: ASA RASGADA e POUSO DURO.
- Aeronaves, módulo 3 (carga e estrutura): a asa principal define o peso máximo de decolagem (200 kg por m²) e a ficha da oficina mostra peso máximo e carga útil. Peso demais avisa ao montar. Em voo, o painel mostra o esforço na asa e avisa ao passar do fator de carga limite (3,8 g). Na oficina dá para trocar hélice por cubo de rotor, asa por superfície de controle e encaixar pás no cubo.
- Aeronaves, módulo 2 (helicóptero de verdade): cubo de rotor com pás avulsas (madeira, aço e composta, de 2 a 6), que define o tamanho do disco e a potência que aguenta. Um rotor só torce o helicóptero: precisa de rotor de cauda (um cubo de lado, ligado ao motor) ou de um segundo rotor girando ao contrário, e o jogo avisa ao montar. A hélice antiga continua igual. Lição nova: "Rotor de verdade".
- Aeronaves, módulo 1 (asas e cauda): asa e superfície de controle inclinam 22,5° e 45° para cada lado (diedro, anedro, cauda em V). Asa enflechada sustenta menos por grau e estola mais tarde; asas empilhadas perto uma da outra se atrapalham. A ajuda de voo agora depende da estabilidade do desenho: peso atrás da asa ou sem deriva, o avião diverge. A ficha da oficina mostra as medidas das asas e a estabilidade nos três eixos. Lição nova no manual: "O formato da asa".

- Painel dos veículos novo e pequeno: velocidade, marcha, combustível ou bateria e giro, com ícones e barras; o resto só aparece quando dá problema. Segurando Tab mostra tudo, em cartões. Bússola pequena que gira, juntas num cartão à parte e avisos em cartões vermelhos embaixo. Entra deslizando e os números mudam suaves.

## 0.13.1-beta.1

- Catálogo de peças: um guia novo com uma página por item (296), na ordem de evolução, com busca, a peça em 3D e exemplos montados com explicação em português e inglês. Abre com Shift+H ou pelo botão Catálogo do manual.

## 0.13.0-beta.1
- **Quinze pneus** para encaixar nas rodas: industriais, automotivos, agrícolas e de mineração. Cada um tem peso, limite de carga, velocidade, duração e aderência próprios, e o maior tem 4 blocos.
- **O chão importa:** estrada, pedra, terra, lama e areia seguram e agarram de jeitos diferentes.
- **Desgaste dos pneus,** com aviso no painel. Borracha na bigorna conserta.
- **Chassis:** médio, pesado, reforçado, industrial e modular, que se liga aos vizinhos e aceita chapas. A armação agora se chama **chassi leve** e continua igual.
- **O peso dobra o veículo:** o painel mostra quanto do limite está em uso. Acima dele, o chassi entorta; uma haste de aço o endireita.
- **Suspensão por peças:** oito tipos de roda (rígida, independente, dianteira, traseira, feixe de molas, barra de torção, a ar e articulada), sete molas e cinco amortecedores, encaixados com um clique. Cada peça tem peso, limite e desgaste próprios.
- **Suspensão a ar:** com um compressor a bordo, `Y` levanta e abaixa o veículo.
- **Quatro transmissões:** manual, automática, de múltiplas marchas (12) e industrial. Mais caixa redutora, caixa multiplicadora e acoplamento elástico.
- **Diferenciais:** aberto, bloqueável (`I`) e industrial. A força de cada roda agora depende do que ela agarra.
- **Tração nas quatro:** caixa de transferência com reduzida e distribuidor de torque, que aceita rodas de tamanhos diferentes na frente e atrás.
- **Direção:** caixa, eixo e terminal de direção.
- **Freios por peças:** mecânico, a disco, a tambor, hidráulico e industrial, com calor e desgaste, e freio de estacionamento (`M`).
- **Esteiras:** rodas motriz e guia, tensor, três roletes, estrutura e nove esteiras, com elos que correm de verdade. Viram porque um lado anda mais que o outro, e giram no lugar com o diferencial para esteiras ou um motor para cada lado.
- **Veículos que se dobram:** a articulação de chassi dobra o veículo no meio com o volante, e a junta de braço e a base giratória fazem guindastes, com as setas, Page Up, Page Down, Home e End.
- **Hidráulica:** bomba, reservatório, mangueira, distribuidor, válvula, filtro e óleo que se suja. Com ele os braços erguem o triplo, um cilindro empurra 22 t em linha reta, motores giram as rodas sem eixo, e há direção e suspensão hidráulicas.
- **Caçamba de escavação:** na ponta de um braço, quebra e guarda os blocos para onde vai, até pedra e minério. `X` a despeja.
- **Mudou:** o freio que vem na roda agora tem limite de força e esquenta. Veículos leves param igual; os muito pesados precisam de um freio melhor, e o jogo avisa ao montar.
- **Oficina Mecânica:** um bloco que lê o veículo desmontado mais perto e mostra a ficha dele (massa, potência disponível e necessária, rotação, torque, velocidade, carga que cabe, tração, aderência, esforço no chassi e desgaste) com o que está errado, antes de montar. Clique numa peça do desenho em 3D para encaixar, trocar ou tirar peças do inventário.
- **Projetos:** a oficina salva o veículo com um nome e o constrói de novo na frente dela, gastando exatamente os blocos que ele vale, do inventário e dos baús encostados.
- **Seis chassis prontos** para começar: automóvel, caminhão, trator, compacto, industrial e de mineração. Vêm sem motor e sem carroceria, para você terminar do seu jeito.
- **Acabamentos:** para-choque, para-lama, capô, grade, porta de cabine (abre), escada lateral (dá para subir), barra de proteção, bagageiro, suporte de lataria e painel interno, cada um pintável e em tinta, aço ou madeira.
- **Lanterna traseira** que acende com os faróis e brilha forte ao frear, e **escapamento**: a fumaça do motor sai por ele.
- **Esteiras a óleo viram:** com um motor hidráulico em cada roda motriz e o distribuidor ligado ao painel, as esteiras giram em sentidos contrários e a máquina vira no lugar. Antes, seguiam presas uma na outra e não viravam.
- **Lição de uma máquina completa:** a escavadeira de esteiras, com esteiras giradas por motores hidráulicos, torre giratória, braço e caçambas.
- **A lista do manual agora rola**, porque passou de 33 lições. Dez lições novas.
- **Borracha:** algas secas e pó de carvão no misturador.
- **Nove tecnologias novas:** chassis, pneus, suspensão, transmissão e freios, esteiras, articulações, hidráulica, oficina e acabamentos.

## 0.12.0-beta.1
- **Progressão até as naves:** nove tecnologias novas na tela de progressos: motores por peças, tração elétrica, veículos pesados, navegação, submarinos, aviação, jatos, plasma e propulsão avançada.
- **Veículos mais leves para o servidor:** com 50 carros andando, o servidor de teste gasta 43% menos tempo por tick. Um avião ou nave no ar não pesa mais nos outros veículos, e veículo parado e desligado quase não custa.
- **Naves:** propulsores de plasma, elétricos, em dois tamanhos (1 e 3 blocos). Com alguns empurrando para cima, o veículo vira uma nave: sobe reto, para no ar sozinha e pousa devagar. Vale de naves pequenas a cargueiras de 100 toneladas.
- **Giroscópio:** vira a nave e a mantém nivelada, mesmo com a carga fora do meio.
- **Reator de plasma:** pó ou vara de blaze vira eletricidade, sem eixo. Num veículo alimenta os propulsores e carrega as baterias; no chão, acende a rede.
- **Bateria de cristal:** guarda 400 MJ, vinte vezes a industrial.
- **Computador de navegação e piloto automático:** clique nele com uma bússola ligada a uma magnetita. Com `O`, a nave sobe, passa por cima dos morros, vai até lá e pousa.
- **Propulsor em outros veículos:** num carro, virado para a frente, ele empurra como um foguete.
- **Lição nova no manual:** uma nave.
- **Motores a jato:** motor a jato (1 bloco) e turbofan (3 blocos de largura), montados peça por peça. Empurram sozinhos, sem eixo nem hélice, e valem em qualquer veículo.
- **Peças novas:** ventoinha, compressor, câmara de combustão e turbina de jato, feitas na montadora.
- **Tanque de combustível:** guarda 2304 carvões e serve a todos os motores do veículo.
- **Aviões grandes voam:** as superfícies de controle estreitas viram por inteiro, e a cauda não puxa mais o nariz para baixo.
- **Reversor:** com jatos, `Ctrl` na pista também inverte o empuxo para frear.
- **Voar depressa ficou seguro:** o mundo à frente é carregado antes, e o veículo espera no ar se ele atrasar. O seu veículo não some mais da tela onde o terreno ainda não apareceu.
- **Pouso mais liso:** o avião não balança mais perto do chão.
- **Aviso novo ao montar:** jato virado para trás.
- **Corrigido:** num veículo alto, quem montava pelo painel às vezes ficava no chão em vez de sentar.
- **Lição nova no manual:** um jato.
- **Trem de pouso:** roda numa perna de um bloco que se recolhe com `K`. Recolhido, o avião corre mais. No chão ele não se recolhe, e o painel avisa se você descer com ele recolhido.
- **Flapes:** `U` baixa as superfícies da asa, metade e tudo, e o avião voa mais devagar sem cair.
- **Pousar ficou possível:** com o acelerador no zero o avião desce devagar, na velocidade segura, arredonda perto do chão e toca a pista sozinho. Sem carvão, ele abaixa o nariz e plana.
- **Voo reto segura a altura** em que você soltou o manche, e a curva não inclina além do que a asa aguenta.
- **Painel de avião:** velocidade em que ele estola, altura do chão, flapes e trem.
- **Nariz inclinado corta o vento:** lataria inclinada, proa e para-brisa seguram menos o ar, em qualquer veículo.
- **Aviso novo ao montar:** avião com o peso fora do apoio das rodas.
- **Lição nova no manual:** um bimotor.
- **Submarinos:** um casco fechado com tanques de lastro desce, segura a profundidade em que você soltou a tecla e volta à superfície. Desligado ou sem bateria, ele sobe sozinho.
- **Peças novas:** tanque de lastro; janela de casco; barra vedada, que leva a direção através da parede; e escotilha, que leva você para dentro ou para fora com um clique, até debaixo da água.
- **Motor a carvão precisa de ar:** com o veículo todo debaixo da água ele apaga. Motor elétrico não.
- **Painel:** profundidade e quanto do lastro está cheio. Avisos de falta de ar e de leve demais para mergulhar.
- **Pelas janelas** de um submarino mergulhado o mar aparece azul, com a vista limpa por dentro. Os faróis agora também iluminam a água.
- **Lição nova no manual:** um submarino.
- **Navios:** um veículo agora pode ter até 4096 blocos, o dobro de antes.
- **Porão seco de verdade:** dentro de um casco abaixo da linha da água dá para andar e respirar, e a tela não fica azul. Se o porão encher até a metade, a água volta a valer e a aparecer lá dentro.
- **Lemes empilhados** viram juntos. Um navio grande precisa de vários.
- **Aviso novo:** borda quase na água.
- **Lição nova no manual:** um navio.
- **Corrigido:** pôr ou tirar qualquer peça elétrica apagava por um instante todas as lâmpadas e motores elétricos do mundo.
- **Barcos:** um casco sem furos boia pelo que desloca de água. Pesado demais, a água passa da borda, ele enche e afunda.
- **Peças novas:** casco e proa de barco, que se pintam com corante; eixo vedado, que atravessa o casco; hélice de barco em dois tamanhos; e leme, ligado ao painel por barras.
- **Tudo que é montado agora sente a água:** madeira boia, pedra afunda.
- A água não aparece dentro do casco. Ao montar, ela volta na hora para onde o barco estava; ao desmontar na água, o porão fica seco.
- **Avisos novos:** barco sem leme, casco que não aguenta o peso, hélice fora da água e água no casco.
- **Lição nova no manual:** um barco.
- **Caixa de marchas pesada:** 7 marchas; a primeira puxa quase o dobro da caixa comum.
- **A carga pesa:** baú, contêiner, caixa a granel e reservatório contam o que levam ao montar o veículo.
- **Gerador a bordo:** um motor a carvão que só gira um motor elétrico gera energia, carrega as baterias e alimenta outro motor nas rodas, até sem bateria.
- **Caminhões de vários eixos viram direito:** cada eixo ligado ao painel vira só o que precisa.
- **Cola forte:** a caixa agora chega a 64 blocos de comprimento.
- **Corrigido:** cabos no meio do veículo, sem encostar em nenhuma peça dele, ficavam para trás ao montar e cortavam a energia.
- **Duas lições novas no manual:** um caminhão e o gerador a bordo.
- **Lataria:** inteira, inclinada e para-brisa. Segura o veículo sem cola, é leve, e um corante pinta cada peça.
- **Faróis:** a tecla `J` acende todos, e eles iluminam o caminho com o veículo andando.
- **Buzina:** tecla `N`.
- **Porta-malas:** 27 pilhas; abre com um clique também com o veículo montado, pelo piloto, passageiros ou quem estiver do lado.
- **Duas lições novas no manual:** um carro de passeio de quatro lugares e uma caminhonete.
- **Veículos elétricos:** os motores elétricos montados por peças movem carros, hélices e tudo que um motor de veículo move, com a energia das baterias a bordo. A bateria precisa de um cabo dos terminais até o motor.
- **Num veículo eles dão o dobro:** 60 kW na carcaça comum e 240 kW na industrial, se as baterias aguentarem. Ligam na hora, sem partida, e não soltam fumaça.
- **Frear devolve energia** para as baterias.
- **Híbridos:** motor a carvão e elétrico no mesmo veículo repartem o trabalho.
- **Painel:** carga da bateria, quanto ela dura e aviso de falta de energia. As barras e a luz da bateria agora mudam também com o veículo montado.
- **Massa própria** para baterias e cabos em estruturas: 40, 110 e 280 kg, e 4 kg por cabo.
- **Lição nova no manual:** um carro elétrico.
- **Motor elétrico montado por peças:** carcaça comum (30 kW) e industrial (120 kW), com rolamentos, estator, rotor e controlador. Dá para ver o rotor girando entre as bobinas. Quebrado, guarda o que já tem.
- **Dois rotores:** o de cobre é barato e aproveita 88% da energia; o de ímãs aproveita 95% e arranca com o dobro da força.
- **Aceita rede comum e alta tensão**, usa mais de um cabo e nunca pede mais do que os cabos aguentam.
- **Lição nova no manual:** motor elétrico por peças.
- **Motores maiores, também montados por peças:** em V, com 4 cilindros e 400 kW; e industrial, com 8 cilindros e 1200 kW. Pedem virabrequim e pistões reforçados, bomba de água e turbocompressor. Parados no chão dão até 130 e 400 kW.
- **Refrigeração:** os motores montados por peças esquentam. Radiador de motor e radiador industrial, encostados no motor ou um no outro, levam o calor. Acima de 110 °C o motor solta vapor e perde força. Os motores prontos não esquentam.
- **Desgaste:** os pistões se gastam com o trabalho, e muito mais com o motor quente. Pistões novos o deixam como novo. O desgaste vai com o bloco quebrado.
- **Painel:** temperatura do motor e avisos de motor quente e de pistões gastos.
- **Lição nova no manual:** motores maiores.
- **Motor montado por peças:** um bloco fundido de aço que recebe virabrequim, dois pistões, alimentador de carvão e magneto, um clique por peça. Dá para ver as peças trabalhando dentro dele. Quebrado, guarda o que já tem.
- Pronto, ele dá **120 kW num veículo** e aproveita 22% do carvão, o melhor dos motores de carvão de veículo. **Também funciona parado no chão**, até 40 kW, girando eixos pelos dois lados.
- **Aço mais rápido:** a mesa de moldagem esfria a peça umas três vezes mais depressa. Antes, um lingote levava cerca de um minuto e meio sem água.
- **Corrigido:** com a conta exata de lingotes para uma peça grande, a fundição ficava parada sem vazar.
- **Lição nova no manual:** motor por peças.
- **Partida do motor:** `R` gira o motor de arranque, com som, até o motor pegar; motor maior demora mais. `R` de novo desliga.
- **Sem carvão o motor não pega, e o painel diz por quê.** Antes ele mostrava "Pronto" e o carro não saía do lugar. Se o carvão acaba andando, o motor morre.
- **Abastecer sem desmontar:** clique com carvão no motor do veículo montado, do chão ou do assento.
- **Consumo maior:** cerca do dobro, e cada motor aproveita diferente: compacto 18%, comum 15%, pesado 13%. Parado e ligado também gasta mais.
- **Painel novo:** minutos de carvão que restam e giro do motor. Acelerar com o motor desligado avisa qual tecla apertar.
- Montar com o motor das máquinas no lugar do motor de veículo agora avisa o engano.
- **Baterias guardam a carga** ao serem quebradas e colocadas de novo, cada uma com a sua energia e o seu desgaste. Na mochila, mostram uma barra e a carga em MJ. As nunca usadas continuam se empilhando.
- **Terminais da bateria:** ela só carrega e entrega por um cabo preso no encaixe de cobre, e é colocada como um pistão, em seis direções. Baterias de mundos antigos ficam com os terminais para cima; as que eram ligadas por outro lado precisam ser recolocadas.
- **Cardã:** leva a rotação na diagonal, em qualquer direção, até outro cardã. Três barras: 5, 10 e 15 blocos. Também muda o eixo de direção e funciona em veículos.
- A antiga junta cardan agora se chama **Eixo de Curva** e continua igual.
- **Manivela:** segure o clique e gire uma máquina leve ou um gerador com o braço. Gasta um pouco de fome.
- **Roda de água pequena e grande:** 3 kW e 9 kW de graça com uma queda de água, metade com um riacho.
- **Corrigido:** água corrente arrancava eixos, engrenagens, cabos e lâmpadas.
- **Gerador mais claro:** o clique mostra a força no eixo, a potência que ele toma e quanto rende.
- **Lição nova no manual:** manivela e roda de água.
- **Cabos novos:** modelo 3D com capa de borracha, filete de cobre, caixa nas curvas e plugue de latão que entra em cada aparelho, sem vão.
- **Energia à vista:** pulsos de luz correm pelos cabos no sentido real da corrente. Ficam mais rápidos e claros com mais corrente, e vermelhos quando o cabo está perto de derreter.
- **Ligar e soltar um cabo** tem animação, faíscas e som.
- **Luz na bateria:** verde carregando, laranja entregando, vermelha parada por defeito. A barra que está enchendo ou esvaziando pulsa.
- **Corrigido:** a quarta barra ficava escondida atrás da moldura, e cheia parecia igual a 75%.
- **Corrigido:** bateria gasta ou fora da temperatura dizia estar "em espera".

## 0.11.0-beta.1
- **Núcleo de física** e **cola forte**: tudo que for colado no núcleo vira um corpo só, que cai, bate e rola. Ativa com um clique ou com redstone; outro clique devolve os blocos.
- **Mancal giratório:** gira o que estiver colado na frente dele, movido por um eixo: portas, moinhos, pontes levadiças. Gira sem parar, um quarto ou meia volta; segura firme com o eixo parado. Redstone inverte o sentido.
- **Pistão de rosca:** empurra e puxa o que estiver colado, até 8 blocos: elevadores, portões de correr. Redstone inverte o sentido.
- **Carros ligados de verdade:** a força vai do motor às rodas por eixos, engrenagens, cardan, inversor ou polias, e a direção vai do painel às rodas pela **barra de direção**, bloco novo. Roda sem ligação gira solta. A relação das engrenagens troca força por velocidade.
- **Hélices ligadas ao motor:** em avião, helicóptero e dirigível, a hélice só gira se um eixo, junta ou engrenagem a ligar a um motor. Pouse antes de atualizar: aeronaves antigas ficam sem força até ganhar os eixos.
- **Asas móveis e leme ligados ao painel:** a superfície de controle só se mexe se uma barra de direção a ligar ao painel. As rodas de aeronaves seguem a mesma regra.
- O jogo avisa quando há hélice ou asa móvel solta e quando o peso está longe do rotor.
- A junta cardan se vira sozinha para motores, rodas e hélices.
- Num veículo, eixos, engrenagens, volante e rodas viradas aparecem se mexendo.
- Carros antigos precisam ganhar essas ligações para voltar a andar.
- **Rodas de 1, 2 e 3 blocos:** as maiores sobem um bloco inteiro.
- **Suspensão normal, macia ou dura,** com a mola aparecendo e trabalhando. O pneu sobe degraus aos poucos, e o carro fica nivelado mesmo com o peso de um lado.
- **Motor compacto e motor pesado,** além do comum.
- Carros altos não empinam ao arrancar nem capotam ao virar.
- **Marchas:** um variador entre o motor e as rodas vira uma caixa de 5 marchas, automática ou nas teclas `V` e `Z`.
- **Embreagem em veículos:** a tecla `B` separa o motor das rodas ou da hélice.
- A correia aparece girando nos veículos, e o que está só na outra ponta dela vai junto ao montar.
- Correia de polia continua ligada quando a estrutura é desmontada virada para outro lado.
- O painel de comando também leva o que estiver colado no veículo.
- **Manual do engenheiro:** 16 lições com cenas em 3D que se mexem. Vem de presente ao entrar no mundo; a tecla `H` abre a lição do bloco na mira ou do item sob o mouse.
- **Corpos soltos na mão:** segure para erguer, puxar e virar; bata para empurrar. O peso conta, e dá para empurrar um carro sem carvão.
- O clique no núcleo de um corpo solto não atravessa mais os blocos na frente dele.
- **30 sons próprios:** motores, hélices, rodas, máquinas, engrenagens, vapor, eletricidade. Mudam com o ritmo de cada peça, e o que está parado fica em silêncio.
- **Fumaça, vapor, faíscas, lascas e terra levantada,** conforme o trabalho de verdade.
- **Entregas:** quadro de contratos e aldeões pedem carga para vilas distantes. Os itens viram caixotes de 300 a 2600 kg, que contam no peso do veículo. Os pedidos crescem conforme você entrega.
- **Jazidas:** rochedos raros de carvão, cobre e ferro, em blocos de 500 kg que rendem muito no britador. Nascem só em terreno novo.
- Carga pesada na mão deixa a pessoa lenta e impede montar.
- **Corrigido:** motor desligado, sem carvão ou retirado parava só pelo atrito, e os eixos e máquinas ligados nele giravam por até um minuto e meio. Agora tudo para em cerca de 2 segundos.
- **Jogar junto:** quem fica em pé num veículo anda com ele, sem cair nem tremer para os outros. O movimento continua liso com a rede ruim.
- **Duas pessoas** erguem juntas o dobro do peso.
- As permissões por dono ou equipe valem também para pilotar, segurar e desmontar.
- Montar e desmontar respeitam mods de terreno protegido.
- **JEI:** receitas de todas as máquinas.
- Muitos veículos à vista pesam cerca de metade no desenho, e o servidor move mais deles ao mesmo tempo. `tickBudgetMillis` passou de 10 para 20.
- Configurações novas: volume das máquinas, e ligar ou desligar fumaça e faíscas.
- Tecnologia nova: Corpos soltos.
- **Removidos:** guindaste, escavadeira e marcador de guindaste. Num mundo da 0.10.0-beta.1, eles somem; tire o que estiver dentro antes de atualizar.

## 0.10.0-beta.1
Todos os blocos da lista agora existem no jogo: 80. Falta jogar.

- Modelos revisados: faces sobrepostas que piscavam foram separadas.
- Guindaste e escavadeira quebrados durante o trabalho devolvem o que carregavam.
- Máquinas grandes: escavadeira, com três tamanhos de cava, e guindaste, que leva blocos com o conteúdo. Item novo: marcador de guindaste. Tecnologia nova: Máquinas grandes.
- Veículos de blocos: painel de comando, assento, armação, motor, hélice, asa, superfície de controle, roda e envelope. Montam com um clique, sem comando de administrador, e são salvos. Tecnologia nova: Veículos.
- Veículos: hélices, rodas e superfícies se mexem de verdade; painel mostra o combustível; limites contra capotar e dar cambalhota.
- Eletricidade: gerador, cabo, motor elétrico, três baterias, transformador, disjuntor, caixa de fusível e lâmpada. Tecnologia nova: Eletricidade.
- Calor: aquecedor elétrico e condutor de calor. Caldeira, fundição e forno de tratamento aceitam calor de fora.
- Fluidos: cano, válvula e bomba, com pressão, altura e vazão calculadas.
- Vapor: caldeira, cano de vapor, turbina e condensador. Tecnologia nova: Vapor.
- Transmissões: engrenagem de eixo pequena e grande, polia, correia (ou corrente), junta cardan e inversor de rotação.
- Os 45 blocos ganharam textura e modelo próprios, no estilo do jogo.
- Peças que se movem de acordo com a simulação: eixos, volantes, pistões, rolos, lâminas, mó, prensa, serra, torno, broca, fresa, braços, esteiras, turbinas e engrenagens. Máquina parada não se mexe.
- Mesa de moldagem mostra o molde, o metal subindo e esfriando, e a peça pronta.
- Desenhos gerados por `tools/art`; vitrine que abre o jogo e tira fotos.

## 0.9.0-beta.1
Primeira versão reunindo os 60 módulos do plano. Compila e passa nos testes automáticos; falta jogar.

- Energia mecânica, processamento, metalurgia, usinagem, máquinas modulares.
- Sensores, atuadores, lógica, controladores e painéis.
- Transporte, armazenamento, logística e gestão da produção.
- Árvore de 18 tecnologias, baús, aldeões.
- Permissões, proteção de dados, otimização.
- Unidade de temperatura, dicas detalhadas e opacidade do painel de voo passaram a funcionar.
- Nome de todas as opções na tela de configuração.
