package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface SolicitacaoEmprestimoRepository extends Repository<SolicitacaoEmprestimo, UUID> {
    CompletableFuture<Optional<SolicitacaoEmprestimo>> buscarPorEmprestimo(UUID emprestimoId);
    CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorTomador(UUID tomadorId, int pageSize, UUID afterId);
    CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize, UUID afterId);
    CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorStatus(StatusSolicitacaoEmprestimo status, int pageSize, UUID afterId);
}
