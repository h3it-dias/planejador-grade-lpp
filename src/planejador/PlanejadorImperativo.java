package planejador;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Versao IMPERATIVA da ordenacao topologica, apenas para comparacao didatica
 * com Planejador.ordenacaoTopologica. Faz exatamente a mesma coisa, mas com
 * lacos e colecoes mutaveis que vao sendo alteradas passo a passo.
 */
public final class PlanejadorImperativo {

    private PlanejadorImperativo() {
    }

    public static List<Disciplina> ordenacaoTopologica(Grade grade) {
        List<Disciplina> pendentes = new ArrayList<>(grade.stream().toList());
        Set<String> concluidas = new HashSet<>();
        List<Disciplina> resultado = new ArrayList<>();

        boolean avancou = true;
        while (!pendentes.isEmpty() && avancou) {
            List<Disciplina> prontas = new ArrayList<>();
            for (Disciplina d : pendentes) {
                boolean liberada = true;
                for (String pre : d.preRequisitos()) {
                    if (!concluidas.contains(pre)) {
                        liberada = false;
                        break;
                    }
                }
                if (liberada) {
                    prontas.add(d);
                }
            }
            avancou = !prontas.isEmpty();
            for (Disciplina d : prontas) {
                resultado.add(d);
                concluidas.add(d.codigo());
                pendentes.remove(d);
            }
        }
        return resultado;
    }
}
