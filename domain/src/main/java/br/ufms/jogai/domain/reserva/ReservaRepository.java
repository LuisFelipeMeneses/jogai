package br.ufms.jogai.domain.reserva;

import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.shared.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ReservaRepository extends Repository<Reserva, UUID> {
    CompletableFuture<Optional<Reserva>> buscarAtivaPorUsuarioEJogo(UUID usuarioId, UUID jogoId);
    CompletableFuture<Page<Reserva, UUID>> listarPorUsuario(UUID usuarioId, int pageSize, UUID afterId);
    CompletableFuture<Page<Reserva, UUID>> listarPorJogo(UUID jogoId, int pageSize, UUID afterId);
    CompletableFuture<Page<Reserva, UUID>> listarFilaAtiva(UUID jogoId, int pageSize, UUID afterId);
    CompletableFuture<Page<Reserva, UUID>> listarPorStatus(StatusReserva status, int pageSize, UUID afterId);
}
