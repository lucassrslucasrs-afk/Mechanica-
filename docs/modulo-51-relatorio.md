# Relatório — Módulo 51 (Filosofia de progressão)

Primeiro módulo da Etapa 11.

## Entregue
17 tecnologias em 7 níveis, como progressos do jogo, com textos em português e inglês; as 55 receitas de bancada e fornalha distribuídas entre elas; 11 receitas ajustadas.

## Verificado (executado)
- 596 testes com shim mínimo de JUnit e substituto da JOML: 596/596 (4 novos). Eles leem **todas** as receitas do projeto (bancada, máquinas, usinagem, fundição, tratamento) e conferem que:
  - a árvore tem uma raiz só, sem ciclos nem exigência repetida;
  - cada receita pertence a uma tecnologia, e tudo pode ser obtido;
  - cada receita é impossível sem algum item de cada tecnologia anterior;
  - nenhuma tecnologia se completa pulando outra.
- Nenhuma receita da bancada repete o desenho de outra.

## Corrigido
- Antes deste módulo, nenhuma receita do mod aparecia no livro de receitas, porque faltava quem as liberasse.
- As 11 receitas ajustadas deixavam pular etapas. Uma delas (molde de lingote) só foi achada pelo teste.

## NÃO verificado
- Build e execução com o NeoForge real.
- Em jogo: a aba de progressos, os avisos na tela e a liberação das receitas.
- Se o ritmo é divertido: isso depende de jogar.

## Limitações
- Os testes contam os itens vanilla como sempre disponíveis. O caminho até eles é assunto do Módulo 55.
- Mundos que já usam o mod mantêm os itens, mas os progressos só contam a partir de agora, na ordem da árvore.
- Veículos e estruturas móveis ficam fora da árvore, porque são montados com blocos já existentes.
