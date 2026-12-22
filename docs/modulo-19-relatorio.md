# Relatório — Módulo 19 (Baterias e armazenamento)

## Entregue
`BatterySpec`, `BatteryTier`, `BatteryState`, `Battery`, `BatteryStep`, `BatteryLimit`, `TemperatureWindow`, `PortMode`, `BatteryStorageNode`, `BatteryStateNbt` em `com.mechanica.electrical.storage`. Modelo: `docs/modulo-19-baterias.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 212 testes (Módulos 01–19) com shim mínimo de JUnit: 212/212. Novos (20): níveis válidos e ordenados; tensão em circuito aberto; carga e descarga com as eficiências; eficiência de ida e volta = η_c·η_d (76,5 %); limites e motivos (potência, vazia, cheia, só 100 J, só cabem 100 J); modo de porta; janela de temperatura e proteção; modelo térmico contra a forma exponencial fechada; aquecimento e resfriamento; autodescarga exponencial; envelhecimento (100 ciclos → perda de saúde prevista pela fórmula, e a quente a perda por joule movimentado é > 5× maior); bateria no fim de vida para de funcionar e reporta a condição; bancos (4s2p); contrato do Módulo 05 (simular não muda o estado, limites por tick, eficiências no armazenamento, nunca cria energia em 20 000 chamadas); acoplamento com a rede do Módulo 17: a bateria alimenta uma carga de potência constante por 300 s com a energia retirada do armazenamento fechando com carga + perdas, a tensão cai com o estado de carga e a bateria aquece; um carregador de tensão maior carrega a bateria pela rede (corrente negativa); validação de dados persistidos; parâmetros inválidos.
- Erros meus corrigidos: (1) `-0,0` retornado como potência aceita ao carregar uma bateria cheia (agora `0,0`), o mesmo vício do Módulo 12; (2) o primeiro teste de envelhecimento era confuso, reescrevi com ciclos completos e verificação da fórmula; (3) o teste de envelhecimento a quente comparava a perda de saúde bruta, mas o derating térmico reduz a potência a quente; passei a comparar por energia movimentada.

## NÃO verificado
- `BatteryStateNbt` (usa CompoundTag) não foi compilado; nenhum bloco de bateria existe.
- O acoplamento completo bateria ↔ rede é feito pelo chamador (como no teste); não há controlador pronto que alterne carga e descarga automaticamente.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Todos os valores dos níveis são de gameplay.
- Tensão em circuito aberto linear; sem curva real, sem efeito Peukert e sem recuperação.
- Sem proteção contra sobrecarga de corrente além do limite de potência (fusíveis e disjuntores no Módulo 20).
- Envelhecimento só por energia movimentada e temperatura (sem calendário nem profundidade de descarga).
- Cada bateria usa passo explícito; passos muito longos (> τ térmico) perdem detalhe do pico de temperatura (a relaxação é exata, o aquecimento é constante no passo).
