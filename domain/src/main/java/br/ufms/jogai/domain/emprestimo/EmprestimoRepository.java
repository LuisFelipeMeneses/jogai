package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Repository;
import br.ufms.jogai.domain.shared.Page;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface EmprestimoRepository extends Repository<Emprestimo, UUID> {

    CompletableFuture<Optional<Emprestimo>> buscarPorStatus(StatusEmprestimo status);

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorStatus(StatusEmprestimo status) {
        return listarPorStatus(status, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorStatus(StatusEmprestimo status, int pageSize) {
        return listarPorStatus(status, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarPorStatus(StatusEmprestimo status, int pageSize, UUID afterId);

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorTomador(UUID tomadorId) {
        return listarPorTomador(tomadorId, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorTomador(UUID tomadorId, int pageSize) {
        return listarPorTomador(tomadorId, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarPorTomador(UUID tomadorId, int pageSize, UUID afterId);

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietario(UUID proprietarioId) {
        return listarPorProprietario(proprietarioId, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize) {
        return listarPorProprietario(proprietarioId, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize, UUID afterId);

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate dataReferencia) {
        return listarAtrasados(dataReferencia, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate dataReferencia, int pageSize) {
        return listarAtrasados(dataReferencia, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate dataReferencia, int pageSize, UUID afterId);
}
