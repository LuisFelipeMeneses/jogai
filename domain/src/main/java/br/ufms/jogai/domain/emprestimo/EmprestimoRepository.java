package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Repository;
import br.ufms.jogai.domain.shared.Page;

import java.time.Instant;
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

    default CompletableFuture<Page<Emprestimo, UUID>> listarEmAndamento() {
        return listarEmAndamento(DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarEmAndamento(int pageSize) {
        return listarEmAndamento(pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarEmAndamento(int pageSize, UUID afterId);

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtivos() {
        return listarEmAndamento();
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtivos(int pageSize) {
        return listarEmAndamento(pageSize);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtivos(int pageSize, UUID afterId) {
        return listarEmAndamento(pageSize, afterId);
    }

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

    /**
     * Lista empréstimos cuja entrega ocorreu no intervalo [inicio, fim).
     */
    default CompletableFuture<Page<Emprestimo, UUID>> listarPorPeriodo(Instant inicio, Instant fim) {
        return listarPorPeriodo(inicio, fim, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorPeriodo(
            Instant inicio, Instant fim, int pageSize) {
        return listarPorPeriodo(inicio, fim, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarPorPeriodo(
            Instant inicio, Instant fim, int pageSize, UUID afterId);

    /**
     * Lista empréstimos do tomador cuja entrega ocorreu no intervalo [inicio, fim).
     */
    default CompletableFuture<Page<Emprestimo, UUID>> listarPorTomadorEPeriodo(
            UUID tomadorId, Instant inicio, Instant fim) {
        return listarPorTomadorEPeriodo(tomadorId, inicio, fim, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorTomadorEPeriodo(
            UUID tomadorId, Instant inicio, Instant fim, int pageSize) {
        return listarPorTomadorEPeriodo(tomadorId, inicio, fim, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarPorTomadorEPeriodo(
            UUID tomadorId, Instant inicio, Instant fim, int pageSize, UUID afterId);

    /**
     * Lista empréstimos do proprietário cuja entrega ocorreu no intervalo [inicio, fim).
     */
    default CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietarioEPeriodo(
            UUID proprietarioId, Instant inicio, Instant fim) {
        return listarPorProprietarioEPeriodo(proprietarioId, inicio, fim, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietarioEPeriodo(
            UUID proprietarioId, Instant inicio, Instant fim, int pageSize) {
        return listarPorProprietarioEPeriodo(proprietarioId, inicio, fim, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietarioEPeriodo(
            UUID proprietarioId, Instant inicio, Instant fim, int pageSize, UUID afterId);

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate dataReferencia) {
        return listarAtrasados(dataReferencia, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate dataReferencia, int pageSize) {
        return listarAtrasados(dataReferencia, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate dataReferencia, int pageSize, UUID afterId);

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(Instant instanteReferencia) {
        return listarAtrasados(instanteReferencia, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(
            Instant instanteReferencia, int pageSize) {
        return listarAtrasados(instanteReferencia, pageSize, null);
    }

    CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(
            Instant instanteReferencia, int pageSize, UUID afterId);
}
