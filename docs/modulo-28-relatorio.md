# Relatório — Módulo 28 (Corpos rígidos e transformações)

## Entregue
- `physics.body`: `MassProperties`, `BodyState`, `BodyStateNbt`, `RigidBody`.
- `structures.body`: `BlockMass`, `StructureBody`.
- `structures.minecraft`: `MaterialBlockMass`, a tabela de massas que faltava desde o Módulo 26.

Modelo: `docs/modulo-28-corpo-rigido.md`. Dependências: Módulos 04, 07, 11, 26 e 27.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge.
- 375 testes com shim mínimo de JUnit: 375/375 (18 novos): blocos contra a caixa analítica; produtos de inércia; somar e retirar partes; parábola exata; força dentro e fora do centro; impulso; volta completa; giro livre instável por 60 s com momento conservado e energia dentro de 0,2 %; convergência de 2ª ordem; pontos e velocidades; troca de massa; limites; persistência; encaixe e giro da grade iguais ao giro do corpo nos quatro sentidos.
- **Erro achado por teste e corrigido**: `setMass` sobrescrevia a velocidade no meio do cálculo.
- Medição informal: massa de 32 768 blocos em ≈ 4 ms; ≈ 0,3 µs por passo de um corpo.
- `BodyStateNbt` e `MaterialBlockMass`: só sintaxe e tipos, contra stubs escritos de memória.

## Sobre a JOML
A biblioteca não estava disponível nesta sessão. Para rodar os testes foi escrito um **substituto mínimo** com os mesmos nomes e assinaturas, que fica fora do projeto. Com ele, os 24 testes dos Módulos 11 e 12 parados desde o Módulo 22 voltaram a rodar e passaram. Isso valida a lógica, mas **não** substitui um teste com a JOML real: o `gradlew build` faz essa verificação.

## NÃO verificado
- Compilação e testes com a JOML real e com o NeoForge.
- Comportamento no jogo.

## Limitações
- Blocos contam como cubos inteiros na inércia, mesmo lajes e escadas (a massa considera o volume).
- Conteúdo de baús e tanques não entra na massa automaticamente; usar `plus`.
- Sem colisão, atrito com o solo ou repouso: Módulo 29.
- Sem entidade no mundo nem visual: Módulo 30.
