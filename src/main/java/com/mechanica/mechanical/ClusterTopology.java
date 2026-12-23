package com.mechanica.mechanical;

/**
 * Forma de um agrupamento: uma arvore de nos com a razao de velocidade de cada um. So muda quando algo se liga ou se solta, entao
 * e reaproveitada enquanto mudam apenas cargas e potencias.
 *
 * <p>Nos ligados sem perdas formam uma peca rigida: os torques deles se somam direto. Numa fabrica quase tudo e rigido, e a conta
 * por peca em vez de por no da exatamente a mesma fisica com muito menos trabalho.
 */
final class ClusterTopology {
    final int[] ids;
    /** Velocidade de cada no em relacao ao primeiro. */
    final double[] rho;
    /** Peca rigida de cada no; a peca de um no nunca vem antes da do pai dele. */
    final int[] piece;
    /** Por peca: a peca de onde ela pende (-1 na primeira), a eficiencia dessa ligacao e o no que a recebe. */
    final int[] parentPiece;
    final double[] efficiency;
    final int[] head;
    /** Caminhos diferentes exigem velocidades diferentes: nada gira. */
    final boolean conflict;

    /**
     * @param parent indice do pai de cada no, sempre menor que o dele; -1 no primeiro
     * @param eta eficiencia da ligacao com o pai
     */
    ClusterTopology(int[] ids, double[] rho, int[] parent, double[] eta, boolean conflict) {
        this.ids = ids;
        this.rho = rho;
        this.conflict = conflict;
        this.piece = new int[ids.length];
        int count = 1;
        for (int i = 1; i < ids.length; i++) {
            piece[i] = eta[i] == 1.0 ? piece[parent[i]] : count++;
        }
        this.parentPiece = new int[count];
        this.efficiency = new double[count];
        this.head = new int[count];
        parentPiece[0] = -1;
        efficiency[0] = 1.0;
        for (int i = 1; i < ids.length; i++) {
            if (eta[i] != 1.0) {
                parentPiece[piece[i]] = piece[parent[i]];
                efficiency[piece[i]] = eta[i];
                head[piece[i]] = i;
            }
        }
    }

    int size() {
        return ids.length;
    }

    int pieces() {
        return head.length;
    }
}
