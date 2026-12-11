package planejador;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * BORDA do programa: unico lugar (junto com Main) que tem efeito colateral
 * de leitura de arquivo. A conversao de texto para Disciplina continua sendo
 * funcao pura e e montada por composicao (Function.andThen).
 */
public final class LeitorArquivos {

    private LeitorArquivos() {
    }

    private static final Predicate<String> EM_BRANCO = String::isBlank;
    private static final Predicate<String> COMENTARIO = linha -> linha.strip().startsWith("#");
    /** Linha util = nao esta em branco E nao e comentario (Predicate.negate / and). */
    private static final Predicate<String> LINHA_UTIL = EM_BRANCO.negate().and(COMENTARIO.negate());

    private static final Function<String, String[]> SEPARAR_CAMPOS = linha -> linha.split(";", -1);
    private static final Function<String[], Disciplina> CAMPOS_PARA_DISCIPLINA = LeitorArquivos::montar;

    /** Texto -> campos -> Disciplina: duas funcoes pequenas compostas em uma. */
    public static final Function<String, Disciplina> LINHA_PARA_DISCIPLINA =
            SEPARAR_CAMPOS.andThen(CAMPOS_PARA_DISCIPLINA);

    private static Disciplina montar(String[] campos) {
        if (campos.length < 3) {
            throw new IllegalArgumentException(
                    "Linha invalida (esperado codigo;nome;carga;pre-requisitos): " + String.join(";", campos));
        }
        List<String> pre = campos.length < 4
                ? List.of()
                : Arrays.stream(campos[3].split(","))
                        .map(String::strip)
                        .filter(EM_BRANCO.negate())
                        .toList();
        return new Disciplina(campos[0].strip(), campos[1].strip(), Integer.parseInt(campos[2].strip()), pre);
    }

    /** Funcao pura: linhas de texto -> lista de disciplinas. */
    public static List<Disciplina> interpretarGrade(List<String> linhas) {
        return linhas.stream().filter(LINHA_UTIL).map(LINHA_PARA_DISCIPLINA).toList();
    }

    /** Funcao pura: linhas de texto -> conjunto de codigos cursados. */
    public static Set<String> interpretarHistorico(List<String> linhas) {
        return linhas.stream().filter(LINHA_UTIL).map(String::strip).collect(Collectors.toUnmodifiableSet());
    }

    // ----- efeitos colaterais (leitura de disco) -----

    public static List<Disciplina> lerGrade(Path arquivo) {
        return interpretarGrade(lerLinhas(arquivo));
    }

    public static Set<String> lerHistorico(Path arquivo) {
        return interpretarHistorico(lerLinhas(arquivo));
    }

    private static List<String> lerLinhas(Path arquivo) {
        try {
            return Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Nao foi possivel ler o arquivo " + arquivo, e);
        }
    }
}
