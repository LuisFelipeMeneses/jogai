package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface DevolucaoRepository extends Repository<Devolucao, UUID> {
    CompletableFuture<Page<Devolucao, UUID>> listarPorEmprestimo(UUID emprestimoId, int pageSize, UUID afterId);
    CompletableFuture<Page<Devolucao, UUID>> listarPorRecebedor(UUID recebidoPorId, int pageSize, UUID afterId);
}
