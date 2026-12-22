# Propulsão (Módulo 31)

Pacote `physics.propulsion`; o jato fica em `thermal.steam.SteamNozzle`.

## Hélice (`Propeller`)
- Empuxo T = C_T·ρ·n²·D⁴, com C_T caindo em linha reta até zero quando o avanço alcança 1,1 × o passo.
- Potência P = T·(V + v_i) + P_perfil, com T = 2ρA·(V + v_i)·v_i (disco atuador). O rendimento nunca passa do ideal de Froude.
- Girando ao contrário, empurra para trás com 70 %. Em mergulho vira catavento: freia e gira o motor.
- C_T parado = 1,2 × solidez × passo/diâmetro (limitado a 1): aproximação de gameplay.

Exemplo: hélice de 3 m, 3 pás, passo 2 m. Rendimento máximo de 72 % a 29 m/s (1200 RPM); com 50 kW, 3,1 kN de empuxo parado.

`RotorMount` aplica ao corpo o empuxo no ponto certo, a reação do motor (o corpo gira ao contrário do rotor) e o efeito giroscópico. Dois rotores em sentidos opostos cancelam a reação.

## Outros
- **Motores**: qualquer `TorqueSource` (elétrico, turbina), pela rede mecânica. `Propeller.load` dá a carga da hélice a cada tick.
- **`SteamNozzle`**: empuxo = vazão × velocidade do vapor.
- **`WheelTraction`**: tração limitada pela aderência, patinação e resistência ao rolamento.
- **`Governor`**: mantém a rotação abrindo ou fechando a alimentação.

## Potência necessária para pairar (kW no eixo)
| Massa | Rotor | Ar real | Ar × 50 |
|---|---|---|---|
| 5 t | 9 m | 995 | 141 |
| 20 t | 9 m | 7 961 | 1 126 |
| 20 t | 15 m | 4 777 | 676 |
| 100 t | 15 m | 53 406 | 7 553 |

**Conflito de escala.** A usina a vapor de exemplo do Módulo 25 entrega 28 kW, e um bloco de madeira maciça pesa 700 kg. Com física real, nenhum veículo de blocos sai do chão com as máquinas atuais. Opções:
1. **Blocos de estrutura mais leves**, tratados como ocos (por exemplo, 10 % da massa).
2. **Ar mais denso** no jogo, por `AirState.still(altura, fator)`.
3. **Máquinas mais potentes** nas eras avançadas.

A decisão afeta os Módulos 32 a 35 e o 54. Nada foi mudado por conta própria: o padrão continua sendo o físico.

## Compilação no GitHub
`.github/workflows/build.yml` compila o mod e roda os testes a cada envio, sem precisar de um PC. O JAR fica em Actions > Artifacts.
