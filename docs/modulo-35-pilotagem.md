# Pilotagem e controle de veículos (Módulo 35)

## Um núcleo só
`structures.vehicle.Vehicle` serve para avião, dirigível, helicóptero e carro. O que muda são as peças (`VehicleParts`): motores, asas, superfícies móveis, envelopes e rodas. O tipo (`VehicleKind`) sai das peças; ninguém escolhe.

| Classe | Papel |
|---|---|
| `Cabin`, `Seat` | assentos; o do piloto é o mais perto de um painel (até 2 blocos) e define a frente |
| `PilotKeys` | teclas, iguais para todo veículo |
| `Engine` | motor com hélice, comandado por fração do empuxo |
| `ThrustAllocator` | divide empuxo e giro entre os motores; serve para rotor de cauda, rotores opostos e hélices lado a lado |
| `Wheel` | suspensão, tração, freio e volante |
| `Instruments`, `VehicleState` | painel, estados e avisos |
| `physics.body.ImplicitLoad` | aplica asas e rodas sem instabilidade em veículos leves |
| `TestKits` | peças invisíveis para testar |

## Teclas
| | Frente / trás | Lados | Pular / correr |
|---|---|---|---|
| Avião | abaixa / levanta o nariz | inclina | mais / menos aceleração |
| Dirigível | anda / ré | vira | sobe / desce |
| Helicóptero | inclina e anda | vira | sobe / desce |
| Carro | acelera / ré | volante | freio (pular) |

`R` liga o motor. Agachar levanta do assento. Soltando tudo: helicóptero e dirigível param e mantêm a altitude; avião segue reto; carro rola solto. Sem piloto, o carro freia.

## No jogo, por enquanto
- **Assento**: qualquer escada (tag `mechanica:structure/seat`). **Painel**: atril (tag `structure/controller`).
- Motores, asas e rodas ainda não existem como blocos. `/mechanica structure kit airplane|airship|helicopter|ground` põe peças invisíveis do tamanho certo na estrutura mais próxima. Não gastam energia e **não são salvas**: ao recarregar o mundo, o veículo cai.

### Roteiro de teste
1. Montar uma plataforma pequena com escada, atril na frente e um bloco de slime no chassi.
2. `/mechanica structure assemble`, olhando para o slime.
3. `/mechanica structure kit helicopter`.
4. Clicar com o botão direito na escada. O painel aparece no canto superior esquerdo.
5. `R`, esperar "Pronto" e segurar pular.
6. Repetir com os outros tipos. Avião precisa de ~150 m de pista plana.

## Segurança em rede
O cliente só envia "quero sentar" e as teclas. O servidor confere alcance, assento livre e se quem comanda é o piloto. Sem notícias por 2 s, os comandos voltam ao neutro.
