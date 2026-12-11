package planejador;

import java.util.List;

/**
 * Uma disciplina da grade. E um record: todos os campos sao finais (imutaveis).
 * O construtor compacto faz uma copia imutavel da lista de pre-requisitos,
 * de modo que ninguem de fora consegue alterar a disciplina depois de criada.
 */
public record Disciplina(String codigo, String nome, int cargaHoraria, List<String> preRequisitos) {

    public Disciplina {
        preRequisitos = List.copyOf(preRequisitos);
    }
}
