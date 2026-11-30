package br.ufms.jogai.domain.emprestimo;

import java.time.Instant;
import java.util.UUID;

public final class AvaliacaoProprietario extends Avaliacao {
    private AvaliacaoProprietario(UUID id, UUID emprestimoId, UUID avaliadorId, UUID avaliadoId,
                                 int nota, String comentario, Instant dataAvaliacao) {
        super(id, emprestimoId, avaliadorId, avaliadoId, nota, comentario, dataAvaliacao);
    }
    /** @deprecated Use a criação a partir do empréstimo finalizado para validar as partes. */
    @Deprecated
    public static AvaliacaoProprietario create(UUID emprestimoId, UUID proprietarioId,
                                               UUID tomadorId, int nota, String comentario) {
        throw new IllegalArgumentException("Informe o empréstimo finalizado ao criar a avaliação");
    }
    /** Cria uma avaliação validando que o empréstimo foi finalizado e os participantes são corretos. */
    public static AvaliacaoProprietario create(Emprestimo emprestimo, int nota, String comentario) {
        java.util.Objects.requireNonNull(emprestimo, "Empréstimo obrigatório");
        if (emprestimo.getStatus() != StatusEmprestimo.FINALIZADO)
            throw new IllegalStateException("Avaliações só podem ser publicadas após a finalização do empréstimo");
        return new AvaliacaoProprietario(UUID.randomUUID(), emprestimo.getId(),
                emprestimo.getProprietarioId(), emprestimo.getTomadorId(), nota, comentario, Instant.now());
    }

    public static AvaliacaoProprietario reconstitute(UUID id, UUID emprestimoId, UUID proprietarioId,
                                                     UUID tomadorId, int nota, String comentario,
                                                     Instant dataAvaliacao) {
        return new AvaliacaoProprietario(id, emprestimoId, proprietarioId, tomadorId, nota, comentario, dataAvaliacao);
    }
}
