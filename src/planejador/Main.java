package planejador;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * BORDA do programa: le os argumentos, chama o nucleo funcional e imprime.
 * As funcoes "relatorio..." sao puras (devolvem texto); so o main imprime.
 */
public final class Main {

    private Main() {
    }

    private static final String USO = String.join(System.lineSeparator(),
            "Planejador Funcional de Grade Curricular",
            "",
            "Uso: java -cp out planejador.Main <grade.csv> <historico.txt> <comando> [argumento]",
            "",
            "Comandos:",
            "  validar            verifica a grade (pre-requisitos inexistentes, ciclos, duplicados)",
            "  disponiveis        lista as disciplinas que o estudante ja pode cursar",
            "  cadeia <CODIGO>    mostra a cadeia completa de pre-requisitos da disciplina",
            "  plano <LIMITE_CH>  sugere um plano semestre a semestre (limite de carga horaria)",
            "  ordem              compara a ordenacao topologica funcional com a imperativa");

    /** Disciplina -> linha de texto. */
    private static final Function<Disciplina, String> FORMATAR =
            d -> String.format("  %-7s %-42s %3dh", d.codigo(), d.nome(), d.cargaHoraria());

    public static void main(String[] args) {
        try {
            System.out.println(executar(List.of(args)));
        } catch (IllegalArgumentException | UncheckedIOException e) {
            System.out.println("Erro: " + e.getMessage());
            System.exit(1);
        }
    }

    /** Argumentos -> texto de saida. */
    static String executar(List<String> args) {
        if (args.size() < 3) {
            return USO;
        }
        List<Disciplina> disciplinas = LeitorArquivos.lerGrade(Path.of(args.get(0)));
        Set<String> cursadas = LeitorArquivos.lerHistorico(Path.of(args.get(1)));
        String comando = args.get(2);
        List<String> erros = Validador.validar(disciplinas);

        if (comando.equals("validar")) {
            return relatorioValidacao(disciplinas, erros);
        }
        if (!erros.isEmpty()) {
            return "A grade tem problemas; corrija antes de planejar." + System.lineSeparator()
                    + relatorioValidacao(disciplinas, erros);
        }
        Grade grade = Grade.de(disciplinas);
        String avisos = linhas(Validador.historicoDesconhecido(grade, cursadas).stream()
                .map(a -> "Aviso: " + a).toList());

        String corpo = switch (comando) {
            case "disponiveis" -> relatorioDisponiveis(grade, cursadas);
            case "cadeia" -> args.size() > 3 ? relatorioCadeia(grade, args.get(3)) : USO;
            case "plano" -> args.size() > 3 ? relatorioPlano(grade, cursadas, Integer.parseInt(args.get(3))) : USO;
            case "ordem" -> relatorioOrdem(grade);
            default -> USO;
        };
        return avisos.isEmpty() ? corpo : avisos + System.lineSeparator() + corpo;
    }

    static String relatorioValidacao(List<Disciplina> disciplinas, List<String> erros) {
        return erros.isEmpty()
                ? "Grade valida: " + disciplinas.size() + " disciplinas, nenhum problema encontrado."
                : "Grade INVALIDA: " + erros.size() + " problema(s)." + System.lineSeparator()
                        + linhas(erros.stream().map(e -> "  - " + e).toList());
    }

    static String relatorioDisponiveis(Grade grade, Set<String> cursadas) {
        List<Disciplina> disponiveis = Planejador.disponiveis(grade, cursadas);
        return "Disciplinas cursadas: " + cursadas.size() + " | Disponiveis agora: " + disponiveis.size()
                + System.lineSeparator() + linhas(disponiveis.stream().map(FORMATAR).toList());
    }

    static String relatorioCadeia(Grade grade, String codigo) {
        return grade.buscar(codigo)
                .map(d -> {
                    List<Disciplina> cadeia = Planejador.cadeiaOrdenada(grade, codigo);
                    return cadeia.isEmpty()
                            ? d.codigo() + " - " + d.nome() + " nao tem pre-requisitos."
                            : "Cadeia de pre-requisitos de " + d.codigo() + " - " + d.nome()
                                    + " (na ordem em que devem ser cursados):" + System.lineSeparator()
                                    + linhas(cadeia.stream().map(FORMATAR).toList());
                })
                .orElse("Disciplina nao encontrada: " + codigo);
    }

    static String relatorioPlano(Grade grade, Set<String> cursadas, int limite) {
        return Planejador.planejar(grade, cursadas, limite)
                .map(plano -> plano.isEmpty()
                        ? "Nada a planejar: todas as disciplinas ja foram cursadas."
                        : "Plano sugerido (limite de " + limite + "h por semestre): " + plano.size()
                                + " semestre(s)" + System.lineSeparator()
                                + plano.stream().map(Main::formatarSemestre)
                                        .collect(Collectors.joining(System.lineSeparator())))
                .orElse("Nao existe plano com limite de " + limite
                        + "h: alguma disciplina pendente nao cabe em um semestre.");
    }

    private static String formatarSemestre(Semestre s) {
        return "Semestre " + s.numero() + " (" + s.cargaTotal() + "h)" + System.lineSeparator()
                + linhas(s.disciplinas().stream().map(FORMATAR).toList());
    }

    static String relatorioOrdem(Grade grade) {
        List<String> funcional = Planejador.ordenacaoTopologica(grade).stream().map(Disciplina::codigo).toList();
        List<String> imperativa =
                PlanejadorImperativo.ordenacaoTopologica(grade).stream().map(Disciplina::codigo).toList();
        return String.join(System.lineSeparator(),
                "Ordenacao topologica (funcional):  " + String.join(" ", funcional),
                "Ordenacao topologica (imperativa): " + String.join(" ", imperativa),
                "As duas versoes produzem o mesmo resultado? " + (funcional.equals(imperativa) ? "SIM" : "NAO"));
    }

    private static String linhas(List<String> textos) {
        return String.join(System.lineSeparator(), textos);
    }
}
