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

    default CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(String proprietarioId, int pageSize) {
        return listarPorProprietario(proprietarioId, pageSize, null);
    }
    CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(String proprietarioId, int pageSize, UUID afterTag);
}
