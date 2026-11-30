package br.ufms.jogai.domain.reserva;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Interesse em um jogo indisponível; não representa empréstimo nem reserva uma cópia permanentemente. */
public class Reserva extends Entidade<UUID> {
    public static final Duration PRAZO_OFERTA = Duration.ofHours(48);
    private final UUID usuarioId;
    private final UUID jogoId;
    private UUID exemplarOfertadoId;
    private UUID solicitacaoId;
    private UUID emprestimoId;
    private final Instant dataReserva;
    private StatusReserva status;
    private Instant dataOferta;
    private Instant dataExpiracaoOferta;
    private Instant dataAtendimento;
    private Instant dataCancelamento;
    private final String observacoes;

    private Reserva(UUID id, UUID usuarioId, UUID jogoId, UUID exemplarOfertadoId,
                    UUID solicitacaoId, UUID emprestimoId, Instant dataReserva,
                    StatusReserva status, Instant dataOferta, Instant dataExpiracaoOferta,
                    Instant dataAtendimento, Instant dataCancelamento, String observacoes) {
        super(Validar.uuid(id));
        this.usuarioId = Validar.uuid(usuarioId);
        this.jogoId = Validar.uuid(jogoId);
        this.exemplarOfertadoId = exemplarOfertadoId;
        this.solicitacaoId = solicitacaoId;
        this.emprestimoId = emprestimoId;
        this.dataReserva = Objects.requireNonNull(dataReserva);
        this.status = Objects.requireNonNull(status);
        this.dataOferta = dataOferta;
        this.dataExpiracaoOferta = dataExpiracaoOferta;
        this.dataAtendimento = dataAtendimento;
        this.dataCancelamento = dataCancelamento;
        this.observacoes = observacoes == null || observacoes.isBlank() ? null : observacoes.strip();
        validarEstado();
    }
    public static Reserva create(UUID usuarioId, UUID jogoId, String observacoes) {
        return create(usuarioId, jogoId, Instant.now(), observacoes);
    }
    public static Reserva create(UUID usuarioId, UUID jogoId, Instant dataReserva, String observacoes) {
        return new Reserva(UUID.randomUUID(), usuarioId, jogoId, null, null, null, dataReserva,
                StatusReserva.ATIVA, null, null, null, null, observacoes);
    }
    public static Reserva create(UUID usuarioId, UUID jogoId) { return create(usuarioId, jogoId, null); }
    public static Reserva reconstitute(UUID id, UUID usuarioId, UUID jogoId, UUID exemplarOfertadoId,
                                       UUID solicitacaoId, UUID emprestimoId, Instant dataReserva,
                                       StatusReserva status, Instant dataOferta, Instant dataExpiracaoOferta,
                                       Instant dataAtendimento, Instant dataCancelamento, String observacoes) {
        return new Reserva(id, usuarioId, jogoId, exemplarOfertadoId, solicitacaoId, emprestimoId,
                dataReserva, status, dataOferta, dataExpiracaoOferta, dataAtendimento, dataCancelamento, observacoes);
    }
    public UUID getUsuarioId() { return usuarioId; }
    public UUID getJogoId() { return jogoId; }
    public Optional<UUID> getExemplarOfertadoId() { return Optional.ofNullable(exemplarOfertadoId); }
    public Optional<UUID> getSolicitacaoId() { return Optional.ofNullable(solicitacaoId); }
    public Optional<UUID> getEmprestimoId() { return Optional.ofNullable(emprestimoId); }
    public Instant getDataReserva() { return dataReserva; }
    public StatusReserva getStatus() { return status; }
    public Optional<Instant> getDataOferta() { return Optional.ofNullable(dataOferta); }
    public Optional<Instant> getDataExpiracaoOferta() { return Optional.ofNullable(dataExpiracaoOferta); }
    public Optional<Instant> getDataAtendimento() { return Optional.ofNullable(dataAtendimento); }
    public Optional<Instant> getDataCancelamento() { return Optional.ofNullable(dataCancelamento); }
    public Optional<String> getObservacoes() { return Optional.ofNullable(observacoes); }
    public boolean isAtiva() { return status == StatusReserva.ATIVA; }

    public void oferecerExemplar(UUID exemplarId, Instant quando) {
        if (status != StatusReserva.ATIVA) throw new IllegalStateException("Somente reserva ativa pode receber oferta");
        this.exemplarOfertadoId = Validar.uuid(exemplarId);
        this.dataOferta = Objects.requireNonNull(quando);
        this.dataExpiracaoOferta = quando.plus(PRAZO_OFERTA);
        this.status = StatusReserva.OFERTA_PENDENTE;
    }
    public void aceitarOferta(UUID solicitacaoId, Instant quando) {
        if (status != StatusReserva.OFERTA_PENDENTE) throw new IllegalStateException("Não existe oferta pendente");
        verificarOfertaVigente(quando);
        this.solicitacaoId = Validar.uuid(solicitacaoId);
    }
    public void vincularEmprestimo(UUID emprestimoId) {
        if (status != StatusReserva.OFERTA_PENDENTE || solicitacaoId == null)
            throw new IllegalStateException("Reserva ainda não originou uma solicitação aceita");
        this.emprestimoId = Validar.uuid(emprestimoId);
    }
    public void atender(Instant quando) {
        if (status != StatusReserva.OFERTA_PENDENTE || emprestimoId == null)
            throw new IllegalStateException("Reserva só é atendida após a entrega do empréstimo");
        this.dataAtendimento = Objects.requireNonNull(quando);
        this.status = StatusReserva.ATENDIDA;
    }
    public void expirarOferta(Instant quando) {
        if (status != StatusReserva.OFERTA_PENDENTE) throw new IllegalStateException("Não existe oferta pendente");
        if (solicitacaoId != null)
            throw new IllegalStateException("A oferta já foi aceita e originou uma solicitação");
        verificarOfertaVencida(quando);
        status = StatusReserva.EXPIRADA;
    }
    public void cancelar(UUID solicitanteId, Instant quando) {
        if (!usuarioId.equals(Validar.uuid(solicitanteId))) throw new IllegalArgumentException("Somente o usuário pode cancelar sua reserva");
        if (status != StatusReserva.ATIVA && status != StatusReserva.OFERTA_PENDENTE)
            throw new IllegalStateException("Reserva não pode ser cancelada neste estado");
        if (solicitacaoId != null || emprestimoId != null) throw new IllegalStateException("Oferta já aceita não pode ser cancelada como reserva");
        status = StatusReserva.CANCELADA;
        dataCancelamento = Objects.requireNonNull(quando);
    }
    private void verificarOfertaVigente(Instant quando) {
        if (dataExpiracaoOferta != null && !quando.isBefore(dataExpiracaoOferta))
            throw new IllegalStateException("Oferta expirou");
    }
    private void verificarOfertaVencida(Instant quando) {
        if (dataExpiracaoOferta == null || quando.isBefore(dataExpiracaoOferta))
            throw new IllegalStateException("Oferta ainda não expirou");
    }
    private void validarEstado() {
        if (status == StatusReserva.ATIVA && (dataOferta != null || dataExpiracaoOferta != null || exemplarOfertadoId != null))
            throw new IllegalArgumentException("Reserva ativa não deve possuir oferta aberta");
        if (dataOferta != null && dataOferta.isBefore(dataReserva))
            throw new IllegalArgumentException("Oferta não pode anteceder a reserva");
        if (status == StatusReserva.OFERTA_PENDENTE) {
            if (dataOferta == null || dataExpiracaoOferta == null || exemplarOfertadoId == null)
                throw new IllegalArgumentException("Oferta pendente deve identificar exemplar e prazo");
            if (!dataExpiracaoOferta.equals(dataOferta.plus(PRAZO_OFERTA)))
                throw new IllegalArgumentException("Oferta deve expirar após 48 horas");
        }
        if (status == StatusReserva.EXPIRADA && (dataExpiracaoOferta == null || solicitacaoId != null))
            throw new IllegalArgumentException("Somente oferta não aceita pode expirar após o prazo");
        if (emprestimoId != null && solicitacaoId == null)
            throw new IllegalArgumentException("Empréstimo de reserva exige solicitação vinculada");
        if (dataAtendimento != null && (dataOferta == null || dataAtendimento.isBefore(dataOferta)))
            throw new IllegalArgumentException("Atendimento não pode anteceder a oferta");
        if (status == StatusReserva.ATENDIDA && (dataAtendimento == null || emprestimoId == null || solicitacaoId == null))
            throw new IllegalArgumentException("Reserva atendida deve possuir solicitação, empréstimo e data de atendimento");
        if (status == StatusReserva.CANCELADA && dataCancelamento == null)
            throw new IllegalArgumentException("Reserva cancelada deve possuir data de cancelamento");
        if (status == StatusReserva.CANCELADA && dataCancelamento.isBefore(dataReserva))
            throw new IllegalArgumentException("Cancelamento não pode anteceder a reserva");
    }
}
