# Relatório — Módulo 59 (Testes completos)

## Entregue
- 5 testes de integração com fábricas inteiras, inclusive uma grande instalação.
- 9 testes que rodam dentro do jogo.
- Roteiro de instalação limpa, inicialização, execução e encerramento.
- As quatro camadas ligadas no `build.yml`.

## Verificado (executado)
- 643 testes com shim mínimo de JUnit e substituto da JOML: 643/643 (5 novos).
- Roteiro do servidor ensaiado com um servidor de mentira: aprova quando tudo vai bem e reprova quando o servidor cai ou registra erro do mod.
- Tipos dos testes de dentro do jogo contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## Verificado depois, no GitHub (23/12/2026)
- Compilação com o NeoForge 21.1.265 e Java 21: passou.
- Testes dentro do jogo: 9 de 9.
- Servidor novo só com o JAR do mod: ligou, respondeu e desligou duas vezes no mesmo mundo, sem erros do mod.

## NÃO verificado
- O cliente do jogo e dois jogadores de verdade.

## Situação do módulo
As quatro camadas passam: **aprovado** pela regra do projeto.
