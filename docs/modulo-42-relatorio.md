# Relatório — Módulo 42 (Atuadores)

## Entregue
Embreagem, Variador de velocidade e Acionador, com receitas, modelos, texturas, loot e traduções. Motores passaram a aceitar controle de ritmo.

## Verificado (executado)
- 537 testes com shim mínimo de JUnit e substituto da JOML: 537/537 (11 novos). Com motor real na rede de eixos: embreagem isola e engata; as 16 marchas mantêm relação e perdas; trocar de marcha nunca cria energia; o regulador segura 150 RPM com mudança de carga e economiza combustível. Também: válvula na rede de fluidos, chave na rede elétrica, gravação dos ajustes.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## Corrigido durante os testes
- O regulador mandava comandos sem parar em volta do alvo. Ganhou tolerância de 1%.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Os blocos em jogo: aparência, colocação, resposta ao redstone.

## Limitações
- Válvula, chave elétrica e bomba não têm bloco, porque canos e cabos ainda não existem.
- A embreagem engata de uma vez, sem patinar nem aquecer.
- Só motores têm ritmo ajustável; as outras máquinas só ligam e desligam.
- Variadores em paralelo com relações diferentes travam o eixo, como na vida real.
