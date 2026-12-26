# Relatório de testes — 0.11.0-beta.1

| Verificação | Resultado |
|---|---|
| Testes de cálculo e integração | **815 de 815** |
| Texturas, modelos, textos, receitas | completos: nada faltando |
| Faces sobrepostas nos modelos (piscam no jogo) | havia 196; restaram **0** |
| Compilação com o NeoForge real | **passou** (21.1.265, Java 21) |
| Testes dentro do jogo (61) | **61 de 61** |
| Servidor dedicado novo, com o JAR: ligar, comandar, salvar e desligar, duas vezes | **passou**, sem erros do mod |
| Cliente do jogo: montar as cenas e fotografar | feito, em computador do GitHub, sem placa de vídeo |
| Aparência e movimento dos blocos | vistos em fotos seguidas |
| Carro de armação, com duas engrenagens, e carro de blocos comuns colados, com engrenagem reduzida e dois motores | dirigidos pelo teste automático: aceleram, viram e freiam; o reduzido parou nos 53 km/h, para um limite calculado de 54 |
| Carro com caixa de marchas, embreagem e correia | dirigido pelo teste automático: o automático foi da 1ª à 4ª, a embreagem solta deixou o carro rolar sem força, e a tecla de reduzir passou para o manual |
| Carro de rodas grandes e motor grande | dirigido pelo teste automático: com mola macia, subiu e desceu um degrau de 1 bloco e uma escada de 2 sem virar; fez a curva antes das lombadas, que não foram vistas no jogo. Nos testes de cálculo, o percurso inteiro, com lombadas, passa com as três suspensões, inclinando menos de 25° |
| Manual | os 98 passos das 26 lições fotografados, em português. No jogo de verdade: canos e cabos como o jogo os liga, motores girando o que a cena mostra, e carro, helicóptero e avião montados sem aviso |
| Entregas | nos testes dentro do jogo, com jogador simulado: pedido aceito, itens encaixotados longe, caixote posto no chão, quebrado e entregue ao aldeão; pedido de aldeão com dois cliques; blocos de jazida entregues no quadro. A tela foi fotografada com pedidos de exemplo |
| Quadro num mundo normal | achou duas vilas, a 488 e 923 blocos, e a jazida mais próxima; a primeira busca parou o servidor por 1 a 2 segundos |
| Jazidas num mundo normal | as três nasceram, com 79, 77 e 64 blocos de minério |
| Carro com três caixotes de 300 kg | dirigido pelo teste automático: após 1,5 s, 12 km/h; o mesmo carro vazio, 24 km/h |
| Bateria guarda a carga | nos testes dentro do jogo, com jogador simulado: carregou por um cabo, foi quebrada, voltou ao lugar e passou por um veículo montado com a mesma energia; a nunca usada volta igual a uma nova |
| Cabos | nos testes dentro do jogo: plugue nos aparelhos, liso entre cabos, nada num lado sem contato, e a corrente mostrada vai do gerador à lâmpada e some quando ela sai. Em fotos seguidas: pulsos, cabo ligando e soltando, e todas as formas |
| Cardã | nos testes dentro do jogo: duas barras seguidas, na diagonal pelas três direções e virando para outro lado, com a mesma rotação e o sentido certo; recusa dois que não se olham e um bloco no caminho; quebrado, devolve a barra e a outra ponta para. Em fotos: as três barras girando. Um carro com motor na frente e tração atrás por cardã andou e fez curva no teste automático, a 18 m/s; a barra dele quase não aparece nas fotos, atrás da armação |
| Aço | nos testes dentro do jogo, só com cliques: 8 ferros e 1 pó de carvão viram 8 lingotes de aço; 8 lingotes viram um bloco de motor |
| Motor montado por peças | nos testes dentro do jogo: recusa peça fora da ordem, devolve a última, guarda as peças ao ser quebrado, não liga sem carvão, gira os eixos dos dois lados, para, e move um veículo que sempre começa desligado. Em fotos: as seis etapas, os pistões se mexendo, uma lâmpada acesa pelo gerador e um carro andando com ele. Não testado: as peças feitas nas máquinas uma a uma, só as receitas conferidas por cálculo |
| Motores maiores, calor e desgaste | nos testes de cálculo: com os radiadores certos, 15 minutos no máximo sem esquentar demais; sem eles, o motor se protege e se gasta. Nos testes dentro do jogo: montagem com várias peças por vez, radiadores em fila esfriando, revisão, desgaste que vai com o item e aparece no painel. Em fotos: as etapas dos dois motores, os dois ligados e um carro com o motor em V. Não testado: um motor esquentando de verdade em uso no jogo; os carros de teste são leves demais para isso |
| Motor elétrico montado por peças | nos testes de cálculo: limite dos cabos nas duas tensões, consumo e arranque dos dois rotores. Nos testes dentro do jogo: ordem das peças, troca de rotor, peças guardadas no item, gira um eixo com a energia de um gerador e para com redstone. Em fotos: as etapas das duas carcaças e dois motores ligados no mesmo cabo. Não testado no jogo: o industrial na força máxima, com alta tensão |
| Veículos elétricos | nos testes dentro do jogo: bateria encostada sem cabo não liga e avisa; com cabo, liga, gasta o previsto e acende a luz; o carro elétrico do manual monta sem aviso. Pelo teste automático, com teclas: um carro com motor industrial de ímãs e duas baterias industriais chegou a 59 km/h, fez curva, deu ré, e a carga subiu ao frear. Não testados: hélices com motor elétrico, híbridos, e o som novo, que ninguém ouviu |
| Lataria, faróis, buzina e porta-malas | nos testes dentro do jogo: pintar gasta um corante e a cor cai com o bloco; a tecla acende o farol e ele continua aceso ao desmontar; duas pessoas no mesmo porta-malas montado veem as mesmas coisas, nada se perde nem se repete, e a tela fecha para quem se afasta ou quando o veículo é desmontado. Em fotos: três veículos dirigidos com teclas, de dia (carrinho a 36 km/h, carro de passeio a 70, caminhonete a 78, todos fazendo curva e freando sem virar), e o carro de passeio de noite com o chão iluminado à frente. Não testados: o som da buzina por alguém ouvindo, e o clique no porta-malas com o mouse em movimento |
| Caminhões | nos testes de cálculo: um de 64 blocos, 6 eixos e 30 toneladas anda, faz curva e para sem virar. Medido à parte: 1,3 ms de física por tick com 395 blocos e 1,7 ms com 2015. Nos testes dentro do jogo: o peso da carga em cinco depósitos, o gerador carregando uma bateria e movendo um carro sem bateria, e os caminhões do manual montados sem aviso. Pelo teste automático: um de três eixos com 20 toneladas (59 km/h), um de mina com 45 (114 km/h, motor a 77 °C) e o mesmo sem radiadores, que em 35 segundos chegou a 128 °C, avisou e caiu de 1140 para 510 kW. Não testados: subidas longas com carga, um caminhão de 64 blocos visto no jogo, e vários caminhões grandes juntos no servidor |
| Partida e consumo dos veículos | nos testes dentro do jogo: sem carvão não pega e avisa; abastecido montado, pega e gasta o previsto. Pelo teste automático, com tecla e mouse: partida sem carvão, aviso ao acelerar desligado, carvão posto do assento, partida e 46 km/h. Os outros nove veículos deram partida e andaram ou voaram. Não testados: recusa por dono ou distância ao abastecer, e o som, que ninguém ouviu |
| Manivela e roda de água | nos testes dentro do jogo: a manivela acende uma lâmpada pelo gerador nos dois sentidos, para sozinha ao soltar e move um separador; a roda pequena gira com uma queda de água, trava com um bloco no caminho e para sem água. Em fotos: as duas rodas e a manivela girando, com a lâmpada acesa, no sentido certo |
| Terminais da bateria | nos testes dentro do jogo: encostada no gerador, ou com cabo num lado sem terminais, não carrega; com cabo nos terminais, carrega. Colocada em 72 ângulos, apontou sempre para onde um pistão apontaria |
| Luzes da bateria | carregando, com a barra pulsando, e a barra de carga na mochila: vistas em fotos. Também entregando (laranja) e gasta (vermelha), com os terminais nas seis direções |
| Desligar o motor | nos testes dentro do jogo: a linha para em até 4 s, um eixo colocado depois não gira, religar funciona, e retirar o motor também para tudo. Motor elétrico e gerador alimentando um ao outro param sozinhos |
| Mão nos corpos soltos | pelo teste automático, com o mouse: ergueu uma caixa de 130 kg, arrastou uma pedra de 210 kg por quase 4 m e empurrou um carro sem carvão por 19 m |
| Sons | o jogo tocou os sons contínuos das máquinas, da eletricidade e dos veículos, e o áudio foi gravado num arquivo. Os níveis foram medidos: a fábrica não estoura mais. **Ninguém ouviu ainda** para dizer se são agradáveis |
| Fumaça, faíscas, lascas, vapor da turbina, fusível queimando por excesso de carga | vistos em fotos seguidas |
| Helicóptero, avião e dirigível | com as hélices ligadas ao motor por eixo, juntas e engrenagens, e as superfícies do avião ligadas ao painel por barras; pilotados pelo teste automático, com as teclas; pouso do avião não visto |
| Núcleo de física: colar, soltar, cair de uma escada, sair do mundo, voltar e prender com um clique | visto em fotos, com um conjunto de 36 blocos |
| Mancal giratório: moinho de 45 blocos, porta com um quarto de volta e ponte levadiça com contrapeso | vistos em fotos seguidas; moinho e ponte continuaram presos depois de sair do mundo e voltar |
| Pistão de rosca: elevador com uma vaca, que sobe e desce, e portão de correr, os dois com redstone | vistos em fotos seguidas |
| Pistão: teto no caminho, virar blocos com a haste esticada, prender de novo, baú cheio, pistão quebrado | **passou** nos testes dentro do jogo |
| Mancal: bloco no caminho, volta ao lugar com baú cheio, mancal quebrado | **passou** nos testes dentro do jogo |
| Pessoa jogando | **não executado** |
| Dois jogos de verdade num servidor dedicado, com teclas simuladas | carona, desconexão do piloto em movimento e volta, pessoa em pé num carro andando, dois erguendo uma viga de 280 kg, permissão só da dona. O movimento do carro variou no máximo 1,5 cm por tick, também com 40 ms de atraso, mais ou menos 15, em cada sentido |
| 10, 25, 50 e 100 carros andando, com pilotos simulados | ver `jogar-junto.md` |
| Com Create, JEI, Jade, Sodium, Lithium, ModernFix, FerriteCore e Open Parties and Claims juntos | os mesmos testes passaram; o JAR também ligou num servidor limpo com eles, menos o Sodium |
| Duas pessoas jogando | **não executado** |

## Ainda não visto no jogo
Cola aplicada por uma pessoa com o mouse, alguém em cima de algo que gira no mancal, uma pessoa no elevador, porta do mancal fechando com redstone, uma entrega do começo ao fim feita por uma pessoa, entrega no sino, carga em avião ou dirigível, desvirar um veículo com a tecla G, permissões com um segundo jogador, metal derretido só com calor elétrico, cabo derretido no mundo, alívio da caldeira e do condensador, motor de veículo sem carvão, legendas dos sons, a tecla H e a dica do manual no inventário, o livro aberto na mão, sombras do Iris, um terreno protegido de verdade por outro mod e controle por redstone das peças elétricas.

## Para completar
Execução de 24/12/2026: github.com/lucassrslucasrs-afk/Mechanica-/actions/runs/51619971844. O `build.yml` repete tudo a cada envio.

Falta abrir o jogo e jogar seguindo os roteiros dos módulos 55 e 56.
