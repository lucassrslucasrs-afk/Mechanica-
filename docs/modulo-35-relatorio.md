# Relatório — Módulo 35 (Pilotagem e controle de veículos)

Fecha a Etapa 07 no plano. Feito a pedido do usuário antes da aprovação da Etapa 06 no jogo.

## Entregue
Pacote `structures.vehicle`, `physics.body.ImplicitLoad`; `RotorMount` ganhou pás espelhadas. No lado do Minecraft: assentos em `StructureEntity`, três pacotes de rede, `VehicleBlocks`, integração no `StructureManager`, `VehicleInput`, `VehicleHud`, comando `kit`, sete instrumentos no registro, tags e traduções.

## Verificado (executado)
- 474 testes com shim mínimo de JUnit e substituto da JOML: 474/474 (17 novos). Os veículos são simulados com a colisão do Módulo 29 sobre chão plano: helicóptero decola, mantém altitude, vira e para; avião decola, faz curva e voa reto; dirigível cruza, sobe e vira; carro anda, vira, freia e dá ré; rotor de cauda anula o rotor principal; falta de potência e excesso de peso; mira nos assentos; painel pela rede.
- Sintaxe e tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## Erros encontrados e corrigidos
- Asas grandes em corpo leve explodiam numericamente: passo implícito (`ImplicitLoad`).
- O dirigível media a altitude no centro de massa, que muda com o gás.
- Hélice em ré empurra 30 % menos, e o rotor de cauda não compensava.

## NÃO verificado
- Build e execução com o NeoForge real. **Este é o módulo com mais código de Minecraft não testado**: sentar, posição do passageiro, teclas, painel e pacotes.
- `ModInstruments` e `MechanicaClient` não foram compilados nem com stubs.
- Jogabilidade: se os comandos são gostosos de usar, só jogando.

## Limitações
- As peças vêm só do kit até existirem os blocos (Módulo 36 em diante), e não há consumo de energia.
- A mira do assento ignora blocos da própria estrutura que estejam na frente.
- Carro parado em ladeira escorrega devagar.
- O corpo do passageiro não inclina junto com o veículo.
