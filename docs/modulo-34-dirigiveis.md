# Dirigíveis e sustentação por gases (Módulo 34)

Pacote `physics.buoyancy`.

## Envelopes (`EnvelopeFinder`, `Compartment`)
Qualquer formato de blocos de envelope serve. O gás leve só escapa para cima e para os lados, então:
- **Fechado**: segura qualquer gás.
- **Aberto embaixo**: também segura (balão de ar quente). Um furo de lado segura só o que está acima dele.
- **Furo em cima**: não segura nada.
- **Divisórias** de envelope criam compartimentos separados. Blocos comuns lá dentro só ocupam espaço.

## Gás (`GasCell`)
- Sustentação = ar deslocado − peso do gás. Usa os fluidos do Módulo 24; entraram `mechanica:hydrogen` e `mechanica:helium`.
- Subindo, o gás se expande. Com folga a sustentação não muda; cheio, o excesso sai pela válvula e não volta.
- Aquecer usa a perda de calor pela pele. O balão aberto puxa ar frio ao esfriar e derrama se inclinar mais de 60°.

## Corpo (`Aerostat`)
- `update` aplica peso **e** empuxo: usar no lugar de `applyGravity`.
- Gás e ar presos entram na massa do corpo, porque precisam ser acelerados.
- O gás vai para a parte mais alta. Num envelope meio cheio e sem divisórias, isso desequilibra o veículo.
- `rebuild` trata furos e reparos: só se perde o gás do compartimento atingido.
- `stateToSave` guarda o estado em relação à massa seca.

## Painel (`BuoyancyAnalysis`)
Carga que ainda cabe, inclinação de repouso, rigidez, período do balanço e teto de voo.

## Tamanhos de referência
Caixas com pele de 0,5 kg por bloco, ao nível do mar. Carga útil = tudo que não é envelope.

| Interior | Blocos de envelope | Hidrogênio | Hélio | Ar a 100 °C |
|---|---|---|---|---|
| 6×6×12 | 464 | 260 kg | 224 kg | não voa |
| 10×10×20 | 1168 | 1.696 kg | 1.527 kg | não voa |
| 12×12×30 | 1952 | 3.948 kg | 3.585 kg | 229 kg (734 kW) |
| 17×17×17 | 1946 | 4.627 kg | 4.214 kg | 398 kg (737 kW) |

O limite padrão é de 2048 blocos por estrutura (configurável até 32768): dirigíveis grandes precisam de um limite maior.
