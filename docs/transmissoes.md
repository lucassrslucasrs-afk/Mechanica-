# Transmissões

| Bloco | O que faz | Perda |
|---|---|---|
| Engrenagem de eixo | encosta em outra igual, lado a lado: gira ao contrário, na mesma velocidade | 2% |
| Engrenagem de eixo grande | encosta numa pequena, na diagonal | 2% |
| Polia | gira igual a outra polia ligada por correia (até 8 blocos) ou corrente (até 4) | 5% ou 2% |
| Junta cardan | leva o eixo para um ângulo reto | 1% |
| Inversor de rotação | a saída gira ao contrário | 3% |

- **Redutor:** motor na pequena, máquina na grande: metade da velocidade, quase o dobro do torque.
- **Multiplicador:** o contrário: o dobro da velocidade, metade do torque.
- Duas grandes não se encaixam. Um conjunto que peça dois sentidos para o mesmo eixo trava; clicar no eixo mostra isso.
- **Correia:** clique numa polia e depois na outra, no mesmo plano. Com correntes, gasta uma por bloco de distância. Agachado e com a mão vazia, você a recolhe.
- **Cardan:** agachado e com a mão vazia, clique para escolher outra saída.
- As receitas da polia e da correia aparecem com o processamento; as outras, com a logística, porque usam engrenagem de ferro fundida.

No código: `ShaftGrid` liga dentes (`Cog`) e correias (`BeltKind`); `Corner` dá o sentido da junta; `Transmission` aceita razão negativa.
