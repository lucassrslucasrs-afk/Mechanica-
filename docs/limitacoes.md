# Limitações conhecidas

## Antes de tudo
**O mod não está completo.** Ele compila com o NeoForge 21.1.265 e o servidor liga sem erros, e o cliente já abriu num teste automático que fotografa os blocos e as máquinas trabalhando. Ainda foi pouco jogado por pessoas.

## Anunciado no plano e ainda não disponível ao jogador
- Eletricidade não dá choque nem curto na água, e não conversa com a energia (FE) de outros mods.
- Canos não acompanham a temperatura do fluido, não guardam nada e não levam gases; canos de vapor não perdem pressão nem calor.
- A bomba puxa água ou lava do mundo sem gastar o bloco.
- A caldeira não explode: o fogo se regula, falta de água o apaga e uma válvula solta o excesso.
- Num veículo montado, as máquinas não trabalham e os baús comuns não abrem: use o porta-malas. Funis não o alcançam enquanto montado, e o que ele leva não pesa.
- Toda pilha cheia pesa 64 kg, seja de lã ou de ferro. A carga não muda de peso com o veículo montado.
- Barcos: não há ondas nem correnteza, e a água do mundo não se mexe com eles. A água no casco some se o mundo for salvo e aberto de novo.
- Escadas, lajes e portas não vedam um casco. Quebrar blocos de um barco montado não é possível, então ele não fura.
- Aviões: os motores não falham um de cada vez, e bater no chão não quebra nada. O pouso com ajuda não procura a pista nem desvia de morros. Se o mundo for aberto de novo com ele no ar, o trem volta baixado e o motor, desligado.
- Submarino: não há profundidade máxima, a pressão não amassa o casco, e o ar de dentro não acaba. A água dos tanques não fica salva: ao abrir o mundo de novo, ele sobe.
- Jatos: vão melhor com terreno já gerado. Em mundo novo, o veículo pode parar no ar por instantes enquanto o mundo aparece. O sopro não empurra nem queima nada, e o turbofan só colide no bloco do meio.
- Naves: não há espaço nem outros planetas; elas voam nos mundos do jogo. Bater não quebra nada, e a chama não queima ninguém. O propulsor grande só colide no bloco do meio.
- Piloto automático: vê o terreno uns 5 segundos à frente. Não desvia de outras naves, e no Nether ele não funciona direito, porque o teto conta como chão. Fechar o mundo o desliga.
- Reator no chão: dá até 60 kW numa rede comum. Funis não o abastecem.
- Navio: tem 64 blocos de comprimento no máximo, e a carga posta com ele já montado não entra no peso.
- As molas são calculadas roda por roda: braços e eixos não batem uns nos outros, e o eixo rígido não é um corpo à parte. O desenho do amortecedor é o mesmo para os cinco tipos.
- Trocar pneu, mola ou amortecedor e endireitar chassi pedem o veículo desmontado. A chuva não faz lama, e um pneu gasto não fura nem estoura.
- O chassi torto muda de desenho, mas o veículo não verga na tela. O peso é calculado ao longo do veículo, e não de lado.
- Não há reboque.
- A luz dos faróis só é desenhada: não impede monstros de nascer. Ela não gasta energia, e a de veículos a mais de 64 blocos não aparece.
- A lataria inclinada não tem peça de canto, e o para-brisa é aberto dos lados.
- A relação das engrenagens não muda o empuxo das hélices. O rotor do helicóptero e as hélices laterais do dirigível obedecem ao painel sem barra.
- Duas rodas do mesmo eixo podem girar em velocidades diferentes na curva, sem diferencial. As marchas não mudam o empuxo das hélices, e o motor não segura o carro ao tirar o pé.
- O dirigível empina ao andar, porque as hélices ficam bem abaixo do balão, e o jogo alivia a força para ele não virar.
- As pás das hélices atravessam blocos e não machucam ninguém.
- A roda pequena sobe só meia laje; as de 2 e 3 blocos sobem 1 bloco por vez.
- Só carvão e carvão vegetal servem no motor de veículo e no montado por peças; funis não os abastecem, e redstone não liga o motor montado.
- O motor elétrico não esquenta nem se gasta. Num veículo, quem gera é um motor elétrico girado por um a carvão; o bloco gerador não funciona montado.
- Baterias muito frias ou quentes demais param, também no veículo.
- O motor elétrico industrial só chega a 120 kW com muita energia: um gerador dá uns 17 kW, e um transformador passa 30 kW.
- O vento da estrada não ajuda a esfriar o motor, e os radiadores não pedem água. O calor do motor não esquenta os blocos em volta.
- As peças giram na tela cinco vezes mais devagar que na simulação: na velocidade real pareceriam paradas ou ao contrário. As esteiras andam na velocidade certa.
- A correia atravessa blocos no caminho, e a engrenagem grande só tem colisão no miolo.

## Jogando
- A oficina não guarda num projeto cola, barras de cardã, correias, combustível, carga e as peças de dentro de um motor montado: refaça-os à mão.
- A oficina só trabalha com veículo desmontado, e com um de cada vez: o mais perto dela.
- Mancal e pistão ficam presos no mundo: não movem peças de um veículo nem um ao outro. A haste do pistão é só desenho.
- Em pé, o que está no mancal só volta a ser blocos na posição em que foi montado.
- Jazidas só nascem em terreno ainda não visitado, e não crescem de volta.
- Entregas não pagam nada: só fazem os próximos pedidos crescerem.
- Sinal de redstone solta o corpo, mas não o prende de volta.
- O JEI não mostra o que vai ao cadinho nem as ligas; use `/mechanica recipe`. O EMI não foi testado.
- No modo Pacífico não há varas de blaze, então não há motor grande nem plasma.
- A montadora tem mais de 100 opções trocadas uma a uma; clicar com a peça pronta escolhe direto.
- Areia no moedor pequeno é lenta.
- As mensagens dos blocos usam sempre Celsius.

- O limite de torque das caixas só vale em veículos: numa fábrica elas nunca patinam, e um diferencial gira os dois lados iguais.
- Numa fábrica, a transmissão automática troca por redstone ou clique, como as outras.
- O diferencial bloqueado com um lado escorregando empurra só de um lado, e o veículo gira: solte o acelerador ou vire contra.
- Num carro leve em chão bom, bloquear o diferencial não muda a arrancada: quem a limita é a proteção contra empinar.
- Uma esteira fica sempre reta e no nível dos blocos: não há esteira inclinada na frente, nem triangular.
- Os eixos entre o diferencial e as motrizes giram na velocidade do veículo: girando no lugar, só as esteiras aparecem rodando.
- As partes de um veículo articulado só se mexem com um piloto sentado e o veículo montado. Não há engate para reboque.
- Hélices, asas, motores a jato e o casco de um barco contam como se estivessem retos: ponha-os na parte das rodas, e não num braço.
- Uma parte do veículo atravessa um pouco a outra perto da articulação, para as quinas poderem girar.
- Um veículo com envelope de gás não se dobra.
- O braço empurra corpos e criaturas e cava com uma caçamba, mas não agarra.
- O óleo só trabalha em veículos montados: ainda não move máquinas da fábrica.
- As mangueiras não esticam nem balançam: num braço, o óleo passa por dentro das juntas.
- Um cilindro só empurra em linha reta. Ele não dobra uma junta de braço, que tem o próprio pistão.
- Os motores hidráulicos de um circuito giram todos juntos: não servem para virar esteiras.
- A caçamba quebra um bloco por vez e tira blocos inteiros; o buraco fica com a forma do jogo.
- Esteiras não estragam o chão nem deixam marca.
- O peso do freio encaixado não entra no peso do veículo.

## Multijogador
- Funis e carregadores de outra pessoa ignoram as permissões.
- Por padrão, qualquer um pode pilotar um veículo montado: ver `machineAccess` em `jogar-junto.md`.
- Mancais, pistões e núcleos ligados por redstone não perguntam aos mods de terreno protegido.
- Só dois jogadores foram testados ao mesmo tempo.

## Dados e desempenho
- Remover o mod apaga os blocos dele, e também os blocos do jogo que estiverem em estruturas montadas.
- Queda do servidor entre salvar dois chunks vizinhos pode perder ou repetir um item em trânsito, como com funis.
- Cem veículos à vista ainda pesam no desenho, e com uns 100 andando ao mesmo tempo eles já entram um pouco em câmera lenta.
- As sombras do Iris não foram testadas.

As limitações de cada sistema estão nos relatórios `docs/modulo-NN-relatorio.md`.
