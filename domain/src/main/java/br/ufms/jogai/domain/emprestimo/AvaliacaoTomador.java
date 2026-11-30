package br.ufms.jogai.domain.emprestimo;

import java.time.Instant;
import java.util.UUID;

/** Avaliação escrita pelo tomador sobre o proprietário. */
public final class AvaliacaoTomador extends Avaliacao {
    private AvaliacaoTomador(UUID id, UUID emprestimoId, UUID avaliadorId, UUID avaliadoId,
                             int nota, String comentario, Instant dataAvaliacao) {
        super(id, emprestimoId, avaliadorId, avaliadoId, nota, comentario, dataAvaliacao);
    }
    /** @deprecated Use a criação a partir do empréstimo finalizado para validar as partes. */
    @Deprecated
    public static AvaliacaoTomador create(UUID emprestimoId, UUID tomadorId,
                                          UUID proprietarioId, int nota, String comentario) {
        throw new IllegalArgumentException("Informe o empréstimo finalizado ao criar a avaliação");
    }
    /** Cria uma avaliação validando que o empréstimo foi finalizado e os participantes são corretos. */
    public static AvaliacaoTomador create(Emprestimo emprestimo, int nota, String comentario) {
        java.util.Objects.requireNonNull(emprestimo, "Empréstimo obrigatório");
        if (emprestimo.getStatus() != StatusEmprestimo.FINALIZADO)
            throw new IllegalStateException("Avaliações só podem ser publicadas após a finalização do empréstimo");
        return new AvaliacaoTomador(UUID.randomUUID(), emprestimo.getId(),
                emprestimo.getTomadorId(), emprestimo.getProprietarioId(), nota, comentario, Instant.now());
    }

    public static AvaliacaoTomador reconstitute(UUID id, UUID emprestimoId, UUID tomadorId,
                                                UUID proprietarioId, int nota, String comentario,
                                                Instant dataAvaliacao) {
        return new AvaliacaoTomador(id, emprestimoId, tomadorId, proprietarioId, nota, comentario, dataAvaliacao);
    }
}
