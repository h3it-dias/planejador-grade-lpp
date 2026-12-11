package planejador;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A grade curricular vista como um grafo: cada disciplina e um no e cada
 * pre-requisito e uma aresta. Internamente e um mapa imutavel codigo -> disciplina.
 */
public record Grade(Map<String, Disciplina> disciplinas) {

    public Grade {
        disciplinas = Map.copyOf(disciplinas);
    }

    /** Monta a grade a partir de uma lista (se houver codigo repetido, fica a primeira). */
    public static Grade de(List<Disciplina> lista) {
        return new Grade(lista.stream()
                .collect(Collectors.toUnmodifiableMap(Disciplina::codigo, Function.identity(), (a, b) -> a)));
    }

    /** Busca por codigo. Devolve Optional em vez de null. */
    public Optional<Disciplina> buscar(String codigo) {
        return Optional.ofNullable(disciplinas.get(codigo));
    }

    /** Todas as disciplinas, em ordem de codigo (ordem estavel para as saidas). */
    public Stream<Disciplina> stream() {
        return disciplinas.values().stream().sorted(Comparator.comparing(Disciplina::codigo));
    }

    public Set<String> codigos() {
        return disciplinas.keySet();
    }
}
