# Módulo 45 — Painéis e monitoramento

O **Painel de monitoramento** é uma placa presa ao bloco que ele mostra. Mão vazia abre a tela; agachado, mão vazia, apaga o registro de problemas. Para prender numa máquina, agache.

Luz verde: há o que mostrar. Luz vermelha: problema agora.

## A tela
| Área | Conteúdo |
|---|---|
| Topo | nome do bloco, estado e motivo da parada |
| Esquerda | leituras ao vivo; clicar numa mostra o gráfico dela |
| Direita | gráfico dos últimos 2 minutos |
| Embaixo, à esquerda | carga em relação à nominal, energia recebida, eficiência, produção total e por minuto |
| Embaixo, à direita | alarmes do controlador e últimos 6 problemas, com há quanto tempo e quantas vezes |

Só aparece o que existe naquele bloco. Funciona em máquinas, eixos, embreagens, controladores e em qualquer bloco com inventário ou tanque. Leituras de pressão aparecem sozinhas quando houver blocos com pressão.

- **Energia**: a que a máquina recebeu, do eixo ou do combustível, desde que foi colocada.
- **Eficiência**: a parte que virou trabalho (ou rotação, nos motores). Fundição e forno de tratamento não informam.
- **Produção**: lotes terminados; na fundição, peças vazadas.

Aparência: moldura de aço com o chanfro das janelas do jogo, visor escuro e detalhes em latão, desenhada por código.

## Arquitetura
- `api.machine.MachineTotals` e `IMachine.totals()`: contadores somados dentro de `Machine` e `FuelEngine`, salvos com a máquina. Mundos antigos começam do zero.
- `automation.monitor` (Java puro): `History`, `RateMeter`, `EventLog`, `ChartScale`.
- `automation.minecraft`: `MonitorBlock(Entity)`, `MonitorView` (o que a tela mostra), `MonitorNetwork`.
- `client.automation.MonitorScreen`: só no cliente; o servidor nunca a carrega.
- Com a tela aberta, o cliente pede uma atualização a cada meio segundo. O servidor confere a distância (8 blocos) e responde. Ninguém recebe nada com a tela fechada.
