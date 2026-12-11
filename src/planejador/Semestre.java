package planejador;

import java.util.List;

/** Um semestre do plano sugerido: numero e disciplinas escolhidas (imutavel). */
public record Semestre(int numero, List<Disciplina> disciplinas) {

    public Semestre {
        disciplinas = List.copyOf(disciplinas);
    }

    /** Soma das cargas horarias com map + reduce (sem variavel acumuladora). */
    public int cargaTotal() {
        return disciplinas.stream()
                .map(Disciplina::cargaHoraria)
                .reduce(0, Integer::sum);
    }
}
