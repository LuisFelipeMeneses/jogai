package br.ufms.jogai.domain.jogo;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;
import br.ufms.jogai.domain.usuario.Usuario;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface JogoRepository extends Repository<Jogo, UUID> {

    CompletableFuture<Optional<Jogo>> buscarPorNome(String nome);

    default CompletableFuture<Page<Jogo, UUID>> listarPorNome(String nome) {
        return listarPorNome(nome, DEFAULT_PAGE_SIZE);
    }

    default CompletableFuture<Page<Jogo, UUID>> listarPorNome(String nome, int pageSize) {
        return listarPorNome(nome, pageSize, null);
    }

    CompletableFuture<Page<Jogo, UUID>> listarPorNome(String nome, int pageSize, UUID afterTag);

}
