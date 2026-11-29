package br.ufms.jogai.domain.AI.reserva;

import br.ufms.jogai.domain.AI.jogo.JogoId;
import br.ufms.jogai.domain.AI.usuario.UsuarioId;
import br.ufms.jogai.domain.shared.Page;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A consulta da fila deve retornar reservas ativas em ordem de criação, da mais antiga para a mais nova.
 */
public interface ReservaRepository {

    Optional<Reserva> buscarPorId(ReservaId id);

    List<Reserva> listarPorUsuario(UsuarioId usuarioId);

    List<Reserva> listarPorJogo(JogoId jogoId);

    List<Reserva> listarPorStatus(StatusReserva status);

    List<Reserva> listarAtivasPorJogoEmOrdemDeCriacao(JogoId jogoId);

    boolean existeAtivaPorUsuarioEJogo(UsuarioId usuarioId, JogoId jogoId);

    Reserva salvar(Reserva reserva);

    default Optional<Reserva> buscarProximaAtivaNaFila(JogoId jogoId) {
        return listarAtivasPorJogoEmOrdemDeCriacao(jogoId).stream().findFirst();
    }

    default Optional<Integer> buscarPosicaoNaFila(ReservaId reservaId) {
        Optional<Reserva> reserva = buscarPorId(reservaId);
        if (reserva.isEmpty() || reserva.orElseThrow().status() != StatusReserva.ATIVA) {
            return Optional.empty();
        }

        List<Reserva> fila = listarAtivasPorJogoEmOrdemDeCriacao(reserva.orElseThrow().jogoId());
        for (int index = 0; index < fila.size(); index++) {
            if (fila.get(index).id().equals(reservaId)) {
                return Optional.of(index + 1);
            }
        }
        return Optional.empty();
    }

    default Page<Reserva, ReservaId> listarPorUsuario(UsuarioId usuarioId, int pageSize) {
        return listarPorUsuario(usuarioId, pageSize, null);
    }

    default Page<Reserva, ReservaId> listarPorUsuario(
            UsuarioId usuarioId, int pageSize, ReservaId afterId) {
        return paginar(listarPorUsuario(usuarioId), pageSize, afterId);
    }

    default Page<Reserva, ReservaId> listarPorJogo(JogoId jogoId, int pageSize) {
        return listarPorJogo(jogoId, pageSize, null);
    }

    default Page<Reserva, ReservaId> listarPorJogo(
            JogoId jogoId, int pageSize, ReservaId afterId) {
        return paginar(listarPorJogo(jogoId), pageSize, afterId);
    }

    default Page<Reserva, ReservaId> listarPorStatus(StatusReserva status, int pageSize) {
        return listarPorStatus(status, pageSize, null);
    }

    default Page<Reserva, ReservaId> listarPorStatus(
            StatusReserva status, int pageSize, ReservaId afterId) {
        return paginar(listarPorStatus(status), pageSize, afterId);
    }

    default Page<Reserva, ReservaId> listarAtivasPorJogoEmOrdemDeCriacao(
            JogoId jogoId, int pageSize) {
        return listarAtivasPorJogoEmOrdemDeCriacao(jogoId, pageSize, null);
    }

    default Page<Reserva, ReservaId> listarAtivasPorJogoEmOrdemDeCriacao(
            JogoId jogoId, int pageSize, ReservaId afterId) {
        return paginar(listarAtivasPorJogoEmOrdemDeCriacao(jogoId), pageSize, afterId);
    }

    private static Page<Reserva, ReservaId> paginar(
            List<Reserva> reservas, int pageSize, ReservaId afterId) {
        if (pageSize < 1 || pageSize > 200) {
            throw new IllegalArgumentException("pageSize deve estar entre 1 e 200");
        }

        List<Reserva> ordenadas = reservas.stream()
                .sorted(Comparator.comparing(Reserva::dataReserva)
                        .thenComparing(reserva -> reserva.id().valor()))
                .toList();
        int inicio = 0;
        if (afterId != null) {
            int cursor = -1;
            for (int index = 0; index < ordenadas.size(); index++) {
                if (ordenadas.get(index).id().equals(afterId)) {
                    cursor = index;
                    break;
                }
            }
            if (cursor < 0) {
                throw new IllegalArgumentException("afterId não pertence ao resultado da consulta");
            }
            inicio = cursor + 1;
        }

        int fim = Math.min(inicio + pageSize, ordenadas.size());
        List<Reserva> itens = ordenadas.subList(inicio, fim);
        Optional<ReservaId> proximoCursor = fim < ordenadas.size()
                ? Optional.of(itens.getLast().id())
                : Optional.empty();
        return new Page<>(itens, proximoCursor);
    }
}
