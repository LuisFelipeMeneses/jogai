package br.ufms.jogai.domain.jogo;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ExemplarRepository extends Repository<Exemplar, UUID> {
    CompletableFuture<Optional<Exemplar>> buscarPorCodigo(String codigo);

    default CompletableFuture<Optional<Exemplar>> buscarPorNome(String codigo) { return buscarPorCodigo(codigo); }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorCodigo(String codigo) {
        return listarPorCodigo(codigo, DEFAULT_PAGE_SIZE);
    }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorCodigo(String codigo, int pageSize) {
        return listarPorCodigo(codigo, pageSize, null);
    }
    CompletableFuture<Page<Exemplar, UUID>> listarPorCodigo(String codigo, int pageSize, UUID afterId);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String codigo) { return listarPorCodigo(codigo); }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String codigo, int pageSize) { return listarPorCodigo(codigo, pageSize); }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String codigo, int pageSize, UUID afterId) { return listarPorCodigo(codigo, pageSize, afterId); }

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId) {
        return listarPorProprietario(proprietarioId, DEFAULT_PAGE_SIZE);
    }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize) {
        return listarPorProprietario(proprietarioId, pageSize, null);
    }
    CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize, UUID afterId);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId) {
        return listarPorJogo(jogoId, DEFAULT_PAGE_SIZE);
    }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize) {
        return listarPorJogo(jogoId, pageSize, null);
    }
    CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize, UUID afterId);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(EstadoConservacao estado) {
        return listarPorEstadoConservacao(estado, DEFAULT_PAGE_SIZE);
    }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(EstadoConservacao estado, int pageSize) {
        return listarPorEstadoConservacao(estado, pageSize, null);
    }
    CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(EstadoConservacao estado, int pageSize, UUID afterId);

    default CompletableFuture<Page<Exemplar, UUID>> listarPorStatus(StatusExemplar status) {
        return listarPorStatus(status, DEFAULT_PAGE_SIZE);
    }
    default CompletableFuture<Page<Exemplar, UUID>> listarPorStatus(StatusExemplar status, int pageSize) {
        return listarPorStatus(status, pageSize, null);
    }
    CompletableFuture<Page<Exemplar, UUID>> listarPorStatus(StatusExemplar status, int pageSize, UUID afterId);
}
