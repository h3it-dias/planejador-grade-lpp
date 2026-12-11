package planejador;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Pequenas funcoes puras para "alterar" colecoes criando colecoes novas. */
public final class Listas {

    private Listas() {
    }

    /** Nova lista com os elementos de a seguidos dos de b. */
    public static <T> List<T> concatenar(List<T> a, List<T> b) {
        return Stream.concat(a.stream(), b.stream()).toList();
    }

    /** Nova lista com um elemento a mais no final. */
    public static <T> List<T> acrescentar(List<T> lista, T elemento) {
        return concatenar(lista, List.of(elemento));
    }

    /** Novo conjunto com a uniao de a e b. */
    public static <T> Set<T> unir(Set<T> a, Set<T> b) {
        return Stream.concat(a.stream(), b.stream()).collect(Collectors.toUnmodifiableSet());
    }
}
