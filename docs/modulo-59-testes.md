# Módulo 59 — Testes completos

São quatro camadas. As duas primeiras rodam sem o jogo; as outras precisam do mod compilado.

| Camada | Comando | Situação |
|---|---|---|
| 1. Cálculos (638 testes) | `./gradlew test` | passam |
| 2. Fábricas inteiras (5 testes) | `./gradlew test` | passam |
| 3. Dentro do jogo (9 testes) | `./gradlew runGameTestServer` | **escritos, nunca executados** |
| 4. Instalação limpa num servidor de verdade | `.github/scripts/server-smoke.sh` | **ensaiado só com um servidor de mentira** |

Para rodar tudo basta enviar o projeto a um repositório do GitHub: `.github/workflows/build.yml` faz as quatro.

## Cobertura
| Item do plano | Testes |
|---|---|
| Física mecânica | rotação, redes, engrenagens, embreagem, inércia |
| Energia | conservação em cada rede, motores, fábricas inteiras |
| Eletricidade | redes, geradores, baterias, transformadores, proteção |
| Temperatura, pressão | trocas de calor, combustão, vapor, fluidos |
| Materiais | propriedades, resistência, desgaste |
| Máquinas | processamento, usinagem, metalurgia, modulares |
| Estruturas móveis | montagem, colisão, voo, veículos |
| Inventários | esteiras, armazéns, abastecimento |
| Salvamento | versões, dados corrompidos, reinício no meio do trabalho |
| Multiplayer | um servidor e três clientes simulados |

## Fábricas inteiras (`FactoryTest`)
Cada linha tem motor, seis esteiras e dois moedores, na mesma ordem de um tick do jogo.

- **Balanço:** todo minério que entra está na fila, na esteira, na máquina ou virou pó; o carvão gasto bate com a energia queimada.
- **Reinício:** fechar e abrir o mundo dez vezes não perde nada, só o tempo de acelerar de novo.
- **Sem carvão:** tudo para e depois continua do mesmo ponto.
- **Estresse:** 500 motores, 1000 máquinas e 3000 esteiras gastam **0,8 ms por tick** no cálculo (o jogo tem 50 ms).
- **Obra com a fábrica ligada:** 2000 blocos tirados e postos ao acaso, sem travar.

## Dentro do jogo
| Teste | Confere |
|---|---|
| Todo bloco | pode ser posto, salvo e lido sem mudar nada |
| Todo arquivo de dados | receitas, conquistas, materiais e processos carregam (o jogo ignora erros em silêncio) |
| Baús | os 15 baús do Módulo 55 existem e recebem peças |
| Aldeões | o ferramenteiro compra aço |
| Prensa | carvão, motor, eixo e lingote viram chapa |
| Esteira | leva pedra até um baú |
| Contêiner quebrado | guarda o conteúdo |
| Contêiner corrompido | não duplica itens (Módulo 57) |
| Estrutura | desmonta e volta ao lugar |

Ficam em `com.mechanica.gametest` e não entram no JAR.

## Servidor de verdade
O roteiro baixa um servidor NeoForge novo, põe só o mod, liga, manda um comando, salva, desliga, e repete no mesmo mundo. Falha se o servidor cair, demorar ou registrar erro do mod.

**Ele escreve `eula=true`, ou seja, aceita o contrato do Minecraft (aka.ms/MinecraftEULA) para esse servidor de teste.** Se não concordar, tire essa etapa do `build.yml`.

## O que nenhum teste automático cobre
Aparência, sons, telas, teclas, se é divertido, e o desempenho com placa de vídeo. Isso é jogando.
