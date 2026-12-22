# Relatório — Módulo 07 (Propriedades físicas)

## Entregue
- `MaterialProperty`: as 8 propriedades (densidade, dureza, resistência à tração, condutividades térmica e elétrica, calor específico, temperatura máxima operacional, resistência ao desgaste), cada uma com chave, unidade, faixa válida e marca de "escala de gameplay".
- `PhysicalProperties`: conjunto completo e validado, com derivadas (difusividade térmica, capacidade térmica volumétrica).
- Validação integrada ao carregamento: `MaterialDefinition.validate()` (e portanto o codec do datapack) rejeita valor fora da faixa, não finito ou conjunto parcial.
- Os 8 materiais do Módulo 06 agora trazem suas propriedades. Documentação das escalas e valores: `docs/propriedades-materiais.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` na parte sem Minecraft: sem avisos.
- 44 testes (Módulos 01–07) com shim mínimo de JUnit: 44/44. Novos: faixas e chaves, conjunto completo/parcial/fora de faixa, difusividade do ferro (~2,26e-5 m²/s), e leitura REAL dos 8 JSON embutidos (propriedades completas e dentro das faixas, fontes bem formadas e sem repetição entre materiais, coerências como cobre > ferro em condutividade elétrica).

## NÃO verificado
- Compilação/carregamento do que depende de NeoForge/DFU (Módulos 01–06 pendentes continuam pendentes).
- **Os valores numéricos foram escritos de memória**, sem conferência contra fonte citável. Revisar a tabela antes de usá-los como referência. Valores de gameplay (dureza, temperatura operacional, desgaste, redstone) são escolhas de design a rebalancear no Módulo 54.

## Limitações
- Valores iguais por material: não há variação por qualidade/pureza nem por liga (ligas virão com a metalurgia, Etapa 08).
- Resistência à tração é um único número; compressão, cisalhamento e fadiga serão tratados no Módulo 09.
- Temperatura de fusão não está modelada (só o limite operacional).
- Nenhum sistema consome ainda essas propriedades (termodinâmica, estrutura e desgaste usam-nas nos Módulos 09, 10, 21 e 22).
