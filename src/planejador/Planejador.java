package planejador;

import static planejador.Listas.concatenar;
import static planejador.Listas.unir;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Nucleo funcional da aplicacao. Todas as funcoes daqui sao PURAS:
 * recebem dados imutaveis, devolvem dados novos e nao leem arquivo, nao
 * imprimem nada e nao alteram nenhuma variavel. Nao ha lacos (for/while):
 * a repeticao e feita com Streams e com recursao.
 */
public final class Planejador {

    private Planejador() {
    }

    // ---------------------------------------------------------------
    // Regras como funcoes de alta ordem (funcoes que devolvem funcoes)
    // ---------------------------------------------------------------

    /** Regra: a disciplina ainda nao foi cursada. */
    public static Predicate<Disciplina> naoCursada(Set<String> cursadas) {
        return d -> !cursadas.contains(d.codigo());
    }

    /** Regra: todos os pre-requisitos da disciplina ja foram cursados. */
    public static Predicate<Disciplina> preRequisitosAtendidos(Set<String> cursadas) {
        return d -> cursadas.containsAll(d.preRequisitos());
    }

    /** Composicao das duas regras com Predicate.and. */
    public static Predicate<Disciplina> liberada(Set<String> cursadas) {
        return naoCursada(cursadas).and(preRequisitosAtendidos(cursadas));
    }

    // ---------------------------------------------------------------
    // Consulta 1: o que o estudante ja pode cursar
    // ---------------------------------------------------------------

    public static List<Disciplina> disponiveis(Grade grade, Set<String> cursadas) {
        return grade.stream()
                .filter(liberada(cursadas))
                .toList();
    }

    // ---------------------------------------------------------------
    // Consulta 2: cadeia completa de pre-requisitos (busca em grafo)
    // ---------------------------------------------------------------

    /**
     * Todos os pre-requisitos diretos e indiretos de uma disciplina.
     * Busca em profundidade recursiva: a cadeia de X sao os pre-requisitos
     * de X mais a cadeia de cada um deles. Supoe grade sem ciclos (validada).
     */
    public static Set<String> cadeiaDePreRequisitos(Grade grade, String codigo) {
        return grade.buscar(codigo).stream()
                .flatMap(d -> d.preRequisitos().stream())
                .flatMap(p -> Stream.concat(Stream.of(p), cadeiaDePreRequisitos(grade, p).stream()))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** A mesma cadeia, mas como lista de disciplinas na ordem em que devem ser cursadas. */
    public static List<Disciplina> cadeiaOrdenada(Grade grade, String codigo) {
        Set<String> cadeia = cadeiaDePreRequisitos(grade, codigo);
        return ordenacaoTopologica(grade).stream()
                .filter(d -> cadeia.contains(d.codigo()))
                .toList();
    }

    /** Quantas disciplinas dependem (direta ou indiretamente) desta. */
    public static long desbloqueios(Grade grade, String codigo) {
        return grade.stream()
                .filter(d -> cadeiaDePreRequisitos(grade, d.codigo()).contains(codigo))
                .count();
    }

    // ---------------------------------------------------------------
    // Ordenacao topologica (versao funcional, recursiva)
    // ---------------------------------------------------------------

    /**
     * Devolve as disciplinas numa ordem em que todo pre-requisito aparece
     * antes de quem depende dele.
     */
    public static List<Disciplina> ordenacaoTopologica(Grade grade) {
        return ordenar(grade.stream().toList(), Set.of());
    }

    /**
     * Passo recursivo: separa as pendentes que ja estao liberadas, coloca-as
     * na frente e repete para o restante, agora considerando-as concluidas.
     * Caso base: nada pendente (ou nada liberado, o que so ocorre com ciclo).
     */
    private static List<Disciplina> ordenar(List<Disciplina> pendentes, Set<String> concluidas) {
        List<Disciplina> prontas = pendentes.stream().filter(liberada(concluidas)).toList();
        if (prontas.isEmpty()) {
            return List.of();
        }
        List<Disciplina> restantes = pendentes.stream().filter(d -> !prontas.contains(d)).toList();
        return concatenar(prontas, ordenar(restantes, unir(concluidas, codigosDe(prontas))));
    }

    // ---------------------------------------------------------------
    // Consulta 3: plano semestre a semestre
    // ---------------------------------------------------------------

    /**
     * Sugere um plano ate o fim do curso respeitando o limite de carga
     * horaria por semestre. Devolve Optional.empty() quando nao existe plano
     * (por exemplo, uma disciplina sozinha ja ultrapassa o limite).
     */
    public static Optional<List<Semestre>> planejar(Grade grade, Set<String> cursadas, int limitePorSemestre) {
        List<Disciplina> pendentes = grade.stream().filter(naoCursada(cursadas)).toList();
        return planejarSemestre(grade, pendentes, cursadas, limitePorSemestre, 1);
    }

    private static Optional<List<Semestre>> planejarSemestre(
            Grade grade, List<Disciplina> pendentes, Set<String> concluidas, int limite, int numero) {
        if (pendentes.isEmpty()) {
            return Optional.of(List.of());
        }
        List<Disciplina> candidatas = pendentes.stream()
                .filter(liberada(concluidas))
                .sorted(prioridade(grade))
                .toList();
        List<Disciplina> escolhidas = encaixar(candidatas, limite);
        if (escolhidas.isEmpty()) {
            return Optional.empty();
        }
        List<Disciplina> restantes = pendentes.stream().filter(d -> !escolhidas.contains(d)).toList();
        return planejarSemestre(grade, restantes, unir(concluidas, codigosDe(escolhidas)), limite, numero + 1)
                .map(resto -> concatenar(List.of(new Semestre(numero, escolhidas)), resto));
    }

    /**
     * Criterio de prioridade montado por composicao de comparadores:
     * primeiro quem destrava mais disciplinas; em caso de empate, o codigo.
     */
    public static Comparator<Disciplina> prioridade(Grade grade) {
        return Comparator
                .comparingLong((Disciplina d) -> desbloqueios(grade, d.codigo()))
                .reversed()
                .thenComparing(Disciplina::codigo);
    }

    /**
     * Escolhe, na ordem dada, as disciplinas que cabem na carga disponivel.
     * Recursao sobre a lista: olha a primeira; se couber, fica com ela e
     * continua com a carga que sobrou; senao, pula para a proxima.
     */
    public static List<Disciplina> encaixar(List<Disciplina> candidatas, int cargaDisponivel) {
        if (candidatas.isEmpty()) {
            return List.of();
        }
        Disciplina primeira = candidatas.get(0);
        List<Disciplina> resto = candidatas.subList(1, candidatas.size());
        return primeira.cargaHoraria() <= cargaDisponivel
                ? concatenar(List.of(primeira), encaixar(resto, cargaDisponivel - primeira.cargaHoraria()))
                : encaixar(resto, cargaDisponivel);
    }

    private static Set<String> codigosDe(List<Disciplina> disciplinas) {
        return disciplinas.stream().map(Disciplina::codigo).collect(Collectors.toUnmodifiableSet());
    }
}
