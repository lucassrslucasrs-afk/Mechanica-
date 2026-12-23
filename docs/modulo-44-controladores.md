# Módulo 44 — Controladores programáveis

O **Controlador programável** roda um programa curto, escrito pelo jogador num **livro e pena**. Clique no bloco com o livro para carregar; o livro não é gasto e serve para guardar, corrigir e copiar o programa.

## Uso
| Ação | Resultado |
|---|---|
| Clicar com livro e pena | carrega e liga; se houver erro, mostra a linha e mantém o programa anterior |
| Mão vazia | mostra estado, tempo, o que falta e alarmes |
| Agachado, mão vazia | reconhece os alarmes; sem alarme, liga/desliga |

Luz verde: rodando. Luz vermelha: alarme ou algo faltando. A seta em cima aponta o norte.

## Como escrever
Uma instrução por linha. Acentos e maiúsculas não importam, as palavras também existem em inglês, e `#` começa um comentário. Uma linha não pode passar de uma página para outra.

**Regras**: `se CONDIÇÃO entao AÇÃO`, ou só `AÇÃO`. Várias ações se separam com vírgula.

```programa
se norte entao leste = 15
```

**Lados**: `norte`, `sul`, `leste`, `oeste`, `cima`, `baixo`. Cada um pode ser:
- entrada de redstone: `norte` (0 a 15);
- leitura do bloco encostado, ou do sensor encostado: `norte.temperatura`;
- saída de redstone: `leste = 15`;
- comando para um atuador encostado (embreagem, variador, acionador): `leste.comando = 100`.

**Leituras**: `rotacao` (RPM), `torque` (N·m), `potencia` (kW), `energia` (kJ), `temperatura` (°C), `pressao` (bar), `tensao` (V), `corrente` (A), `vazao` (L/s), `nivel` (%), `itens`, `estado` (0 a 6), `posicao` (%).

**Comando**: em %, de 0 a 100. No acionador em modo regulador, em RPM.

**Condições**: `>` `>=` `<` `<=` `=` `!=`, com `e`, `ou`, `nao` e parênteses. Um valor sozinho vale como "maior que zero". `tempo` são os segundos no estado atual.

**Estados**: `estado NOME` começa um; o primeiro é o inicial; `ir NOME` troca. As regras em `sempre` (ou antes do primeiro estado) valem em todos e ganham das do estado.

**Alarmes**: `alarme NOME` dispara e fica ativo até alguém reconhecer. Numa condição, `alarme` é verdadeiro se houver algum.

**Saídas**: uma saída só fica ligada enquanto alguma regra mandar. Se duas mandam, vale a última.

## Exemplos
Partida de motor sem carga. Alavanca ao norte; a oeste, um sensor de rotação preso ao motor; em cima, um acionador (modo interruptor) preso ao motor; ao sul, um fio de redstone até a embreagem, que solta com sinal.

```programa
estado parado
se norte e nao alarme entao ir partida

estado partida
cima.comando = 100, sul = 15
se oeste.rotacao > 200 entao ir trabalho
se tempo > 30 entao alarme partida_lenta, ir parado

estado trabalho
cima.comando = 100

sempre
se nao norte entao ir parado
```

Proteção de temperatura: só volta depois de alguém reconhecer o alarme.

```programa
se norte entao cima.comando = 100
se oeste.temperatura > 450 entao alarme quente
se alarme entao cima.comando = 0, leste = 15
```

Encher e esvaziar: tanque ao norte, saídas a leste e oeste.

```programa
estado enchendo
leste = 15
se norte.nivel >= 90 entao ir esvaziando
estado esvaziando
oeste = 15
se norte.nivel <= 10 entao ir enchendo
```

## Segurança
- Não executa código: o texto passa por um analisador que só conhece as palavras acima. Sem laços, funções, arquivos ou comandos do jogo.
- Limites: 4096 caracteres, 64 regras, 16 níveis de parênteses. Cada regra é avaliada no máximo uma vez por tick.
- **Na dúvida, desliga**: se faltar uma leitura ou um atuador usado pelo programa, todas as saídas vão a zero até voltar. O mesmo ao desligar ou retirar o bloco. O controlador só alcança os seis lados dele.

## Arquitetura
- `automation.program` (Java puro): `ProgramParser` → `Program` → `ProgramRun` (uma varredura por tick, com as leituras congeladas).
- `automation.minecraft`: `ControllerBlock(Entity)`, `ControllerPorts`.
- O programa, o estado, o tempo e os alarmes são salvos.
