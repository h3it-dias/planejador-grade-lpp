package planejador;

import static planejador.Listas.acrescentar;
import static planejador.Listas.concatenar;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Validacao da grade com funcoes puras. Em vez de lancar excecao ou imprimir,
 * cada verificacao devolve uma lista de mensagens (lista vazia = sem problemas).
 */
public final class Validador {

    private Validador() {
    }

    /** Junta o resultado de todas as verificacoes. */
    public static List<String> validar(List<Disciplina> disciplinas) {
        return Stream.<Function<List<Disciplina>, List<String>>>of(
                        Validador::codigosDuplicados,
                        Validador::cargasInvalidas,
                        Validador::preRequisitosInexistentes,
                        Validador::dependenciasCirculares)
                .flatMap(verificacao -> verificacao.apply(disciplinas).stream())
                .toList();
    }

    /** Agrupa por codigo (groupingBy) e conta; mais de uma ocorrencia e erro. */
    public static List<String> codigosDuplicados(List<Disciplina> disciplinas) {
        Map<String, Long> ocorrencias = disciplinas.stream()
                .collect(Collectors.groupingBy(Disciplina::codigo, Collectors.counting()));
        return ocorrencias.entrySet().stream()
                .filter(e -> e.getValue() > 1)
                .map(Map.Entry::getKey)
                .sorted()
                .map(codigo -> "Codigo duplicado: " + codigo)
                .toList();
    }

    public static List<String> cargasInvalidas(List<Disciplina> disciplinas) {
        return disciplinas.stream()
                .filter(d -> d.cargaHoraria() <= 0)
                .map(d -> "Carga horaria invalida em " + d.codigo() + ": " + d.cargaHoraria())
                .toList();
    }

    public static List<String> preRequisitosInexistentes(List<Disciplina> disciplinas) {
        Set<String> codigos = disciplinas.stream().map(Disciplina::codigo).collect(Collectors.toUnmodifiableSet());
        return disciplinas.stream()
                .sorted(Comparator.comparing(Disciplina::codigo))
                .flatMap(d -> d.preRequisitos().stream()
                        .filter(p -> !codigos.contains(p))
                        .map(p -> "Pre-requisito inexistente: " + d.codigo() + " exige " + p))
                .toList();
    }

    public static List<String> dependenciasCirculares(List<Disciplina> disciplinas) {
        return ciclos(Grade.de(disciplinas)).stream()
                .map(ciclo -> "Dependencia circular: " + String.join(" -> ", ciclo))
                .toList();
    }

    /** Todos os ciclos distintos da grade, cada um como uma lista A, B, ..., A. */
    public static List<List<String>> ciclos(Grade grade) {
        return grade.stream()
                .map(d -> cicloAPartirDe(grade, d.codigo(), List.of()))
                .flatMap(Optional::stream)
                .map(Validador::normalizar)
                .distinct()
                .toList();
    }

    /**
     * Busca em profundidade recursiva que carrega o caminho percorrido como
     * parametro (em vez de marcar nos visitados numa variavel mutavel).
     * Se o codigo atual ja esta no caminho, fechamos um ciclo.
     */
    private static Optional<List<String>> cicloAPartirDe(Grade grade, String codigo, List<String> caminho) {
        if (caminho.contains(codigo)) {
            return Optional.of(acrescentar(caminho.subList(caminho.indexOf(codigo), caminho.size()), codigo));
        }
        return grade.buscar(codigo).stream()
                .flatMap(d -> d.preRequisitos().stream())
                .map(p -> cicloAPartirDe(grade, p, acrescentar(caminho, codigo)))
                .flatMap(Optional::stream)
                .findFirst();
    }

    /** Gira o ciclo para comecar pelo menor codigo, para que A->B->A e B->A->B sejam iguais. */
    private static List<String> normalizar(List<String> ciclo) {
        List<String> semRepeticao = ciclo.subList(0, ciclo.size() - 1);
        String menor = semRepeticao.stream().min(Comparator.naturalOrder()).orElseThrow();
        int inicio = semRepeticao.indexOf(menor);
        List<String> girado = concatenar(
                semRepeticao.subList(inicio, semRepeticao.size()),
                semRepeticao.subList(0, inicio));
        return acrescentar(girado, menor);
    }

    /** Codigos do historico que nao existem na grade. */
    public static List<String> historicoDesconhecido(Grade grade, Set<String> cursadas) {
        return cursadas.stream()
                .filter(c -> grade.buscar(c).isEmpty())
                .sorted()
                .map(c -> "Disciplina do historico nao existe na grade: " + c)
                .toList();
    }
}
