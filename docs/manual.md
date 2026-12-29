# Manual do engenheiro

Livro com 32 lições. Cada passo mostra uma cena em 3D com os blocos do mod se mexendo, e um texto curto.

## Como abrir
- **Livro:** todo jogador ganha um ao entrar no mundo pela primeira vez. Receita: um livro em cima de um lingote de ferro.
- **Tecla `H`, sem o livro:** abre a lição do bloco na mira ou do item na mão. No inventário, com o mouse em cima de um item do mod, abre a lição dele.

Setas do teclado ou os botões passam as páginas. Arrastar a cena com o mouse a gira.

## Lições
Motor, eixo e máquina · Manivela e roda de água · Engrenagens e correias · Cardã e curvas · Linha de produção · Aço e moldes · Fazer peças · Motor por peças · Motores maiores · Eletricidade · Motor elétrico por peças · Vapor · Corpos soltos · Mancal · Pistão · Um carro · Um carro elétrico · Um carro de passeio · Uma caminhonete · Um caminhão · Gerador a bordo · Um barco · Um navio · Um submarino · Rodas, molas e marchas · Um helicóptero · Um avião · Um bimotor · Um jato · Uma nave · Entregas e jazidas · Quando não funciona

## Catálogo de peças

Um segundo guia, item por item: Shift+H mirando um bloco, segurando um item ou com o mouse sobre ele no inventário, ou o botão **Catálogo** no manual.

- À esquerda, todos os itens do mod na ordem de evolução, em 8 etapas, com busca (sem acento também vale).
- À direita, a peça em 3D (arraste para girar) e exemplos montados, com o texto de pra que serve e como usar. Setas ou Anterior/Próximo mudam o exemplo; **Lição** abre a lição do manual que usa a peça.
- Os exemplos vêm de três lugares: o próprio item, cenas feitas para ele e os passos das lições em que ele aparece em destaque.

Para mexer: os textos e cenas ficam em `tools/manual/catalog_data.py`; `python3 tools/manual/catalog.py` gera `assets/mechanica/catalog/*.json` e as traduções, e confere se os estados de bloco existem. O teste `everyItemHasACatalogPage` falha se algum item ficar sem página.

## Para quem mexe no código
As lições estão em `tools/manual/lessons.py`; `python3 tools/manual/build.py` gera `assets/mechanica/manual` e os textos nos dois idiomas. Testes dentro do jogo conferem que os canos e cabos desenhados são como o jogo os ligaria, que os motores das cenas giram o que o manual mostra girando, e que os dois carros, o helicóptero e o avião montam sem aviso.
