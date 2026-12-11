package planejador;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Testes automatizados sem bibliotecas externas (nao precisa de JUnit).
 * Cada caso e um nome + uma funcao que devolve verdadeiro/falso.
 * Executar: java -cp out planejador.Testes
 */
public final class Testes {

    private Testes() {
    }

    private record Caso(String nome, Supplier<Boolean> verificacao) {
    }

    // Grade pequena usada nos testes:  A -> B -> D,  A -> C -> D,  E isolada
    private static final List<Disciplina> LISTA = List.of(
            new Disciplina("A", "Disc A", 64, List.of()),
            new Disciplina("B", "Disc B", 64, List.of("A")),
            new Disciplina("C", "Disc C", 32, List.of("A")),
            new Disciplina("D", "Disc D", 64, List.of("B", "C")),
            new Disciplina("E", "Disc E", 32, List.of()));
    private static final Grade GRADE = Grade.de(LISTA);

    private static List<String> codigos(List<Disciplina> ds) {
        return ds.stream().map(Disciplina::codigo).toList();
    }

    private static final List<Caso> CASOS = List.of(
            new Caso("grade valida nao gera erros",
                    () -> Validador.validar(LISTA).isEmpty()),
            new Caso("detecta pre-requisito inexistente",
                    () -> Validador.validar(List.of(new Disciplina("X", "X", 64, List.of("Z"))))
                            .equals(List.of("Pre-requisito inexistente: X exige Z"))),
            new Caso("detecta dependencia circular",
                    () -> Validador.validar(List.of(
                                    new Disciplina("X", "X", 64, List.of("Y")),
                                    new Disciplina("Y", "Y", 64, List.of("X"))))
                            .equals(List.of("Dependencia circular: X -> Y -> X"))),
            new Caso("detecta codigo duplicado",
                    () -> Validador.codigosDuplicados(List.of(
                                    new Disciplina("X", "X", 64, List.of()),
                                    new Disciplina("X", "X de novo", 64, List.of())))
                            .equals(List.of("Codigo duplicado: X"))),
            new Caso("sem historico, disponiveis sao as sem pre-requisito",
                    () -> codigos(Planejador.disponiveis(GRADE, Set.of())).equals(List.of("A", "E"))),
            new Caso("apos cursar A, libera B e C",
                    () -> codigos(Planejador.disponiveis(GRADE, Set.of("A"))).equals(List.of("B", "C", "E"))),
            new Caso("D so libera com B e C cursadas",
                    () -> !codigos(Planejador.disponiveis(GRADE, Set.of("A", "B"))).contains("D")
                            && codigos(Planejador.disponiveis(GRADE, Set.of("A", "B", "C"))).contains("D")),
            new Caso("cadeia de D inclui indiretos",
                    () -> Planejador.cadeiaDePreRequisitos(GRADE, "D").equals(Set.of("A", "B", "C"))),
            new Caso("cadeia de disciplina sem pre-requisito e vazia",
                    () -> Planejador.cadeiaDePreRequisitos(GRADE, "A").isEmpty()),
            new Caso("ordenacao topologica respeita pre-requisitos",
                    () -> codigos(Planejador.ordenacaoTopologica(GRADE)).equals(List.of("A", "E", "B", "C", "D"))),
            new Caso("versao funcional e imperativa coincidem",
                    () -> Planejador.ordenacaoTopologica(GRADE)
                            .equals(PlanejadorImperativo.ordenacaoTopologica(GRADE))),
            new Caso("plano respeita o limite de carga por semestre",
                    () -> Planejador.planejar(GRADE, Set.of(), 96)
                            .map(p -> p.stream().allMatch(s -> s.cargaTotal() <= 96))
                            .orElse(false)),
            new Caso("plano com limite 96h tem 3 semestres: [A,E] [B,C] [D]",
                    () -> Planejador.planejar(GRADE, Set.of(), 96)
                            .map(p -> p.stream().map(s -> codigos(s.disciplinas())).toList())
                            .equals(Optional.of(List.of(List.of("A", "E"), List.of("B", "C"), List.of("D"))))),
            new Caso("plano cobre exatamente as disciplinas pendentes",
                    () -> Planejador.planejar(GRADE, Set.of("A"), 128)
                            .map(p -> p.stream().flatMap(s -> s.disciplinas().stream())
                                    .map(Disciplina::codigo).sorted().toList())
                            .equals(Optional.of(List.of("B", "C", "D", "E")))),
            new Caso("limite menor que uma disciplina: nao ha plano (Optional vazio)",
                    () -> Planejador.planejar(GRADE, Set.of(), 40).isEmpty()),
            new Caso("tudo cursado: plano vazio",
                    () -> Planejador.planejar(GRADE, Set.of("A", "B", "C", "D", "E"), 64)
                            .equals(Optional.of(List.of()))),
            new Caso("leitura de linha por composicao de funcoes",
                    () -> LeitorArquivos.LINHA_PARA_DISCIPLINA.apply("D;Disc D;64;B, C").equals(LISTA.get(3))),
            new Caso("leitor ignora comentarios e linhas em branco",
                    () -> LeitorArquivos.interpretarGrade(List.of("# comentario", "", "A;Disc A;64;")).size() == 1),
            new Caso("registros sao imutaveis (lista de pre-requisitos nao aceita alteracao)",
                    () -> {
                        try {
                            LISTA.get(1).preRequisitos().add("Z");
                            return false;
                        } catch (UnsupportedOperationException e) {
                            return true;
                        }
                    }));

    public static void main(String[] args) {
        List<String> resultados = CASOS.stream()
                .map(c -> (c.verificacao().get() ? "[OK]    " : "[FALHA] ") + c.nome())
                .toList();
        long falhas = resultados.stream().filter(r -> r.startsWith("[FALHA]")).count();
        resultados.forEach(System.out::println);
        System.out.println();
        System.out.println(CASOS.size() + " testes, " + falhas + " falha(s).");
        if (falhas > 0) {
            System.exit(1);
        }
    }
}
