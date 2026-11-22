package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Repository;
import br.ufms.jogai.domain.shared.Page;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ItemEmprestimoRepository extends Repository<ItemEmprestimo, UUID> {

    CompletableFuture<Optional<ItemEmprestimo>> buscarPorExemplar(UUID exemplarId);

    default CompletableFuture<Page<ItemEmprestimo, UUID>> listarPorEmprestimo(UUID emprestimoId) {
        return listarPorEmprestimo(emprestimoId, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<ItemEmprestimo, UUID>> listarPorEmprestimo(UUID emprestimoId, int pageSize) {
        return listarPorEmprestimo(emprestimoId, pageSize, null);
    }

    CompletableFuture<Page<ItemEmprestimo, UUID>> listarPorEmprestimo(UUID emprestimoId, int pageSize, UUID afterId);
}
