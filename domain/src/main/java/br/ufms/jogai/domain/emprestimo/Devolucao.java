package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.util.*;

/** Evento de recebimento físico de um ou mais itens de um empréstimo. */
public class Devolucao extends Entidade<UUID> {
    private final UUID emprestimoId;
    private final UUID recebidoPorId;
    private final Instant dataHora;
    private final List<UUID> itemIds;
    private final String observacoes;

    private Devolucao(UUID id, UUID emprestimoId, UUID recebidoPorId, Instant dataHora,
                      Collection<UUID> itemIds, String observacoes) {
        super(Validar.uuid(id));
        this.emprestimoId = Validar.uuid(emprestimoId);
        this.recebidoPorId = Validar.uuid(recebidoPorId);
        this.dataHora = Objects.requireNonNull(dataHora, "Data do recebimento obrigatória");
        Objects.requireNonNull(itemIds, "Itens recebidos obrigatórios");
        LinkedHashSet<UUID> ids = new LinkedHashSet<>();
        for (UUID item : itemIds) {
            if (!ids.add(Validar.uuid(item)))
                throw new IllegalArgumentException("A devolução não pode repetir itens");
        }
        if (ids.isEmpty()) throw new IllegalArgumentException("A devolução deve receber ao menos um item");
        this.itemIds = List.copyOf(ids);
        this.observacoes = observacoes == null || observacoes.isBlank() ? null : observacoes.strip();
    }
    public static Devolucao create(UUID emprestimoId, UUID recebidoPorId,
                                   Collection<UUID> itemIds, String observacoes) {
        return create(emprestimoId, recebidoPorId, Instant.now(), itemIds, observacoes);
    }
    public static Devolucao create(UUID emprestimoId, UUID recebidoPorId, Instant dataHora,
                                   Collection<UUID> itemIds, String observacoes) {
        return new Devolucao(UUID.randomUUID(), emprestimoId, recebidoPorId, dataHora, itemIds, observacoes);
    }
    public static Devolucao create(UUID emprestimoId, UUID recebidoPorId, Collection<UUID> itemIds) {
        return create(emprestimoId, recebidoPorId, itemIds, null);
    }
    public static Devolucao reconstitute(UUID id, UUID emprestimoId, UUID recebidoPorId,
                                         Instant dataHora, Collection<UUID> itemIds, String observacoes) {
        return new Devolucao(id, emprestimoId, recebidoPorId, dataHora, itemIds, observacoes);
    }
    public UUID getEmprestimoId() { return emprestimoId; }
    public UUID getRecebidoPorId() { return recebidoPorId; }
    public Instant getDataHora() { return dataHora; }
    public List<UUID> getItemIds() { return itemIds; }
    public Optional<String> getObservacoes() { return Optional.ofNullable(observacoes); }
}
