package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Repository;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface AvaliacaoTomadorRepository extends Repository<AvaliacaoTomador, UUID> {
    CompletableFuture<Optional<AvaliacaoTomador>> buscarPorEmprestimo(UUID emprestimoId);
}
