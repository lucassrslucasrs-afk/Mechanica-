# Módulo 60 — Empacotamento e versão de lançamento

| Pedido no plano | Onde está |
|---|---|
| JAR funcional | gerado em Actions > última execução > Artifacts |
| Código-fonte completo | este projeto |
| Relatório de testes | `docs/relatorio-de-testes.md` |
| Lista de funcionalidades | `docs/funcionalidades.md` |
| Instruções de instalação | `docs/instalacao.md` |
| Documentação técnica | `docs/documentacao-tecnica.md` |
| Limitações conhecidas | `docs/limitacoes.md` |

## Preparado
- Versão `0.9.0-beta.1`, descrição, logotipo e licença nos metadados e no JAR.
- Três opções que não faziam nada agora funcionam: unidade de temperatura (no painel), dicas detalhadas e opacidade do painel de voo.
- Todas as opções têm nome na tela de configuração, nas duas línguas.
- `ReleaseTest` impede lançar com textura, modelo, texto ou nome de opção faltando.

## Para virar 1.0
1. Abrir o cliente e conferir telas, desenho e teclas.
2. Jogar do zero até o motor grande.
3. Decidir o que fazer com o que só existe como cálculo: criar os blocos ou tirar do anúncio.
