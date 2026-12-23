# Relatório — Módulo 34 (Dirigíveis e sustentação por gases)

Feito a pedido do usuário antes da aprovação da Etapa 06 no jogo.

## Entregue
`Atmosphere`, `EnvelopeSpec`, `Compartment`, `EnvelopeFinder`, `GasCell`, `Aerostat`, `BuoyancyAnalysis`; fluidos hidrogênio e hélio (JSON e traduções).

Dependências: Módulos 24, 26, 28, 32 e 33 (`FlightAxes`).

## Verificado (executado)
- 457 testes com shim mínimo de JUnit e substituto da JOML: 457/457 (17 novos): volume, furos em cima, embaixo e de lado, divisórias, formato arredondado; empuxo de Arquimedes; expansão e válvula; balão de ar quente aquecendo e esfriando; derramamento; distribuição contínua do gás; divisórias estabilizando; voo neutro; subida até o teto calculado; inclinação e período contra a simulação; recuperação de 57° de inclinação; furo; salvar e carregar; entradas inválidas.
- Busca do envelope: 12 a 19 ms nas estruturas da tabela, uma vez por montagem ou dano.

## Erro encontrado e corrigido
O peso era aplicado antes de o gás entrar na massa do corpo, o que dava um tranco no primeiro tick. `Aerostat.update` passou a aplicar os dois.

## NÃO verificado
- Build e execução com o NeoForge real, inclusive o carregamento dos dois JSON novos.
- Não existem blocos de envelope nem queimador, e o `StructureManager` ainda não usa `Aerostat`. Quando usar, deve salvar por `stateToSave`.

## Limitações
- O ar externo que o casco arrasta ao acelerar (massa adicional) não é simulado: dirigíveis reagem mais rápido que os reais.
- Hidrogênio ainda não pega fogo.
- Gás não atravessa a pele com o tempo.
- Um compartimento guarda um gás só.
