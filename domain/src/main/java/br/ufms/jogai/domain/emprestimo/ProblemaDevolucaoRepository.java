package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ProblemaDevolucaoRepository extends Repository<ProblemaDevolucao, UUID> {
    CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorItem(UUID itemEmprestimoId, int pageSize, UUID afterId);
    CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorDevolucao(UUID devolucaoId, int pageSize, UUID afterId);
    CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorStatus(StatusProblemaDevolucao status, int pageSize, UUID afterId);
}
