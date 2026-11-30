package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.util.UUID;

public abstract class Avaliacao extends Entidade<UUID> {
    private final UUID emprestimoId;
    private final UUID avaliadorId;
    private final UUID avaliadoId;
    private final int nota;
    private final String comentario;
    private final Instant dataAvaliacao;

    protected Avaliacao(UUID id, UUID emprestimoId, UUID avaliadorId, UUID avaliadoId,
                        int nota, String comentario, Instant dataAvaliacao) {
        super(Validar.uuid(id));
        this.emprestimoId = Validar.uuid(emprestimoId);
        this.avaliadorId = Validar.uuid(avaliadorId);
        this.avaliadoId = Validar.uuid(avaliadoId);
        if (this.avaliadorId.equals(this.avaliadoId)) throw new IllegalArgumentException("Participantes devem ser diferentes");
        if (nota < 1 || nota > 5) throw new IllegalArgumentException("A nota deve estar entre 1 e 5");
        this.nota = nota;
        this.comentario = comentario == null || comentario.isBlank() ? null : comentario.strip();
        if (this.comentario != null && this.comentario.length() > 1000)
            throw new IllegalArgumentException("Comentário deve possuir no máximo 1000 caracteres");
        this.dataAvaliacao = java.util.Objects.requireNonNull(dataAvaliacao, "Data da avaliação obrigatória");
    }
    public UUID getEmprestimoId() { return emprestimoId; }
    public UUID getAvaliadorId() { return avaliadorId; }
    public UUID getAvaliadoId() { return avaliadoId; }
    public int getNota() { return nota; }
    public java.util.Optional<String> getComentario() { return java.util.Optional.ofNullable(comentario); }
    public Instant getDataAvaliacao() { return dataAvaliacao; }
}
