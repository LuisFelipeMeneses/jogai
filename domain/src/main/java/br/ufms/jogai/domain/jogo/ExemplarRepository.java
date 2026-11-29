package br.ufms.jogai.domain.jogo;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ExemplarRepository extends Repository<Exemplar, UUID> {

    CompletableFuture<Optional<Exemplar>> buscarPorNome(String nome);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String nome) {
        return listarPorNome(nome, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String nome, int pageSize) {
        return listarPorNome(nome, pageSize, null);
    }

    CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String nome, int pageSize, UUID afterTag);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(String proprietarioId) {
        return listarPorProprietario(proprietarioId, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId) {
        return listarPorProprietario(proprietarioId, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(String proprietarioId, int pageSize) {
        return listarPorProprietario(proprietarioId, pageSize, null);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize) {
        return listarPorProprietario(proprietarioId, pageSize, null);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(
            UUID proprietarioId, int pageSize, UUID afterId) {
        return listarPorProprietario(proprietarioId.toString(), pageSize, afterId);
    }

    CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(
            String proprietarioId, int pageSize, UUID afterId);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId) {
        return listarPorJogo(jogoId, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize) {
        return listarPorJogo(jogoId, pageSize, null);
    }

    CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize, UUID afterId);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(
            EstadoConservacao estadoConservacao) {
        return listarPorEstadoConservacao(estadoConservacao, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(
            EstadoConservacao estadoConservacao, int pageSize) {
        return listarPorEstadoConservacao(estadoConservacao, pageSize, null);
    }

    CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(
            EstadoConservacao estadoConservacao, int pageSize, UUID afterId);
}
