# Relatório — Módulo 25 (Vapor) — fecha a Etapa 05

## Entregue
Pacote `com.mechanica.thermal.steam`: `SteamMath`, `VesselSpec`, `VesselState`, `VesselStateNbt`, `VesselStatus`, `SteamVessel`, `SteamFlow`, `PressureRegulator`, `TurbineSpec`, `TurbineStep`, `SteamTurbine`. Modelo: `docs/modulo-25-vapor.md`.

Em código anterior: `HeatTransferMath.twoBodyExchange`, extraída de `FluidHeatExchange`, que passou a usá-la (mesma fórmula).

Dependências: Módulos 04, 12, 13, 22, 23 e 24; no teste da usina, também 14, 15 e 18.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge e sem JOML.
- 307 testes com shim mínimo de JUnit: 307/307 (20 novos): saturação contra a IAPWS-IF97; propriedades contra tabelas; fervura; secagem e superaquecimento; alimentação; alívio; ruptura; falta de água; regulador; turbina no ponto nominal e em várias rotações; sobrevelocidade; ganho do vácuo; condensação e retorno; 60 operações aleatórias com massa e energia fechadas; **usina completa por 4000 s simulados** (carvão, chama, metal, vapor, turbina, eixo, gerador, condensador e retorno), com balanço de energia fechado em 10⁻⁶ e rendimento abaixo do limite de Carnot; persistência; entradas inválidas.
- **Erro achado por teste e corrigido**: o retorno de água perdia energia quando o condensador tinha mais pressão que a caldeira.
- Medição informal: caldeira, turbina e condensador juntos ≈ 0,02 ms por tick.
- `VesselStateNbt`: só sintaxe e tipos, contra stubs escritos de memória.

## NÃO verificado
- Build real com NeoForge, pendente desde o Módulo 01.
- 24 testes anteriores que usam JOML não rodaram nesta sessão (código não alterado).
- Nenhum bloco de caldeira, turbina ou condensador existe.

## Limitações
- Água de densidade constante e sem congelamento; modelo válido até 15 MPa.
- Sem ar no vaso, sem espuma nem arraste de água pelo vapor.
- Superaquecimento só depois que toda a água evapora; não há superaquecedor separado.
- O vapor vai direto do vaso à turbina; tubulação de vapor longa, com perda de calor, não é modelada.
- Ruptura só esvazia e inutiliza o vaso; dano ao mundo é decisão do bloco.

## Estado da Etapa 05
Código dos Módulos 21 a 25 completo. Critérios de build e execução no jogo pendentes, junto com as Etapas 01 a 04.
