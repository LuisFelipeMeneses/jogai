package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.util.*;

/** Pedido de exemplares concretos enviado pelo tomador ao proprietário, antes de existir empréstimo. */
public class SolicitacaoEmprestimo extends Entidade<UUID> {
    public static final int LIMITE_ITENS = 3;
    private final UUID tomadorId;
    private final UUID proprietarioId;
    private final List<UUID> exemplarIds;
    private final UUID reservaId;
    private final Instant dataSolicitacao;
    private final Instant dataLimiteResposta;
    private Instant dataResposta;
    private StatusSolicitacaoEmprestimo status;
    private String motivoRecusa;
    private UUID emprestimoId;
    private final String observacoes;

    private SolicitacaoEmprestimo(UUID id, UUID tomadorId, UUID proprietarioId,
                                  Collection<UUID> exemplarIds, UUID reservaId,
                                  Instant dataSolicitacao, Instant dataLimiteResposta,
                                  Instant dataResposta, StatusSolicitacaoEmprestimo status,
                                  String motivoRecusa, UUID emprestimoId, String observacoes) {
        super(Validar.uuid(id));
        this.tomadorId = Validar.uuid(tomadorId);
        this.proprietarioId = Validar.uuid(proprietarioId);
        if (this.tomadorId.equals(this.proprietarioId))
            throw new IllegalArgumentException("Tomador e proprietário devem ser pessoas diferentes");
        Objects.requireNonNull(exemplarIds, "Exemplares são obrigatórios");
        LinkedHashSet<UUID> ids = new LinkedHashSet<>();
        for (UUID value : exemplarIds) {
            UUID exemplarId = Validar.uuid(value);
            if (!ids.add(exemplarId)) throw new IllegalArgumentException("A solicitação não pode repetir exemplares");
        }
        if (ids.isEmpty()) throw new IllegalArgumentException("A solicitação deve conter ao menos um exemplar");
        if (ids.size() > LIMITE_ITENS) throw new IllegalArgumentException("A solicitação não pode exceder três exemplares");
        this.exemplarIds = List.copyOf(ids);
        this.reservaId = reservaId == null ? null : Validar.uuid(reservaId);
        this.dataSolicitacao = Objects.requireNonNull(dataSolicitacao, "Data da solicitação obrigatória");
        this.dataLimiteResposta = dataLimiteResposta;
        this.dataResposta = dataResposta;
        this.status = Objects.requireNonNull(status, "Status obrigatório");
        this.motivoRecusa = normalizar(motivoRecusa);
        this.emprestimoId = emprestimoId;
        this.observacoes = normalizar(observacoes);
        validarEstado();
    }

    public static SolicitacaoEmprestimo create(UUID tomadorId, UUID proprietarioId,
                                                Collection<UUID> exemplarIds, UUID reservaId,
                                                Instant dataLimiteResposta, String observacoes) {
        return create(tomadorId, proprietarioId, exemplarIds, reservaId, Instant.now(), dataLimiteResposta, observacoes);
    }
    public static SolicitacaoEmprestimo create(UUID tomadorId, UUID proprietarioId,
                                                Collection<UUID> exemplarIds, UUID reservaId,
                                                Instant dataSolicitacao, Instant dataLimiteResposta,
                                                String observacoes) {
        return new SolicitacaoEmprestimo(UUID.randomUUID(), tomadorId, proprietarioId, exemplarIds,
                reservaId, dataSolicitacao, dataLimiteResposta, null,
                StatusSolicitacaoEmprestimo.PENDENTE, null, null, observacoes);
    }
    public static SolicitacaoEmprestimo create(UUID tomadorId, UUID proprietarioId,
                                                Collection<UUID> exemplarIds) {
        return create(tomadorId, proprietarioId, exemplarIds, null, null, null);
    }
    public static SolicitacaoEmprestimo reconstitute(UUID id, UUID tomadorId, UUID proprietarioId,
                                                      Collection<UUID> exemplarIds, UUID reservaId,
                                                      Instant dataSolicitacao, Instant dataLimiteResposta,
                                                      Instant dataResposta, StatusSolicitacaoEmprestimo status,
                                                      String motivoRecusa, UUID emprestimoId, String observacoes) {
        return new SolicitacaoEmprestimo(id, tomadorId, proprietarioId, exemplarIds, reservaId,
                dataSolicitacao, dataLimiteResposta, dataResposta, status, motivoRecusa, emprestimoId, observacoes);
    }

    public UUID getTomadorId() { return tomadorId; }
    public UUID getProprietarioId() { return proprietarioId; }
    public List<UUID> getExemplarIds() { return exemplarIds; }
    public Optional<UUID> getReservaId() { return Optional.ofNullable(reservaId); }
    public Instant getDataSolicitacao() { return dataSolicitacao; }
    public Optional<Instant> getDataLimiteResposta() { return Optional.ofNullable(dataLimiteResposta); }
    public Optional<Instant> getDataResposta() { return Optional.ofNullable(dataResposta); }
    public StatusSolicitacaoEmprestimo getStatus() { return status; }
    public Optional<String> getMotivoRecusa() { return Optional.ofNullable(motivoRecusa); }
    public Optional<UUID> getEmprestimoId() { return Optional.ofNullable(emprestimoId); }
    public Optional<String> getObservacoes() { return Optional.ofNullable(observacoes); }

    public void aceitar(UUID proprietarioQueAceitou, Instant quando) {
        validarPendente();
        if (!proprietarioId.equals(Validar.uuid(proprietarioQueAceitou)))
            throw new IllegalArgumentException("Somente o proprietário pode aceitar a solicitação");
        verificarPrazo(quando);
        status = StatusSolicitacaoEmprestimo.ACEITA;
        dataResposta = Objects.requireNonNull(quando);
    }
    public void recusar(UUID proprietarioQueRecusou, Instant quando, String motivo) {
        validarPendente();
        if (!proprietarioId.equals(Validar.uuid(proprietarioQueRecusou)))
            throw new IllegalArgumentException("Somente o proprietário pode recusar a solicitação");
        verificarPrazo(quando);
        status = StatusSolicitacaoEmprestimo.RECUSADA;
        dataResposta = Objects.requireNonNull(quando);
        motivoRecusa = normalizar(motivo);
    }
    public void cancelar(UUID solicitante, Instant quando) {
        if (!tomadorId.equals(Validar.uuid(solicitante)))
            throw new IllegalArgumentException("Somente o tomador pode cancelar a solicitação");
        if (status != StatusSolicitacaoEmprestimo.PENDENTE && status != StatusSolicitacaoEmprestimo.ACEITA)
            throw new IllegalStateException("Solicitação não pode ser cancelada neste estado");
        if (emprestimoId != null) throw new IllegalStateException("Empréstimo já criado; solicitação não pode ser cancelada");
        status = StatusSolicitacaoEmprestimo.CANCELADA;
        dataResposta = Objects.requireNonNull(quando);
    }
    public void expirar(Instant quando) {
        validarPendente();
        if (dataLimiteResposta == null || quando.isBefore(dataLimiteResposta))
            throw new IllegalStateException("Solicitação ainda não expirou");
        status = StatusSolicitacaoEmprestimo.EXPIRADA;
        dataResposta = quando;
    }
    public void vincularEmprestimo(UUID emprestimoId) {
        if (status != StatusSolicitacaoEmprestimo.ACEITA)
            throw new IllegalStateException("Somente solicitação aceita pode originar empréstimo");
        if (this.emprestimoId != null) throw new IllegalStateException("Solicitação já possui empréstimo");
        this.emprestimoId = Validar.uuid(emprestimoId);
    }
    private void validarPendente() {
        if (status != StatusSolicitacaoEmprestimo.PENDENTE)
            throw new IllegalStateException("Solicitação não está pendente");
    }
    private void verificarPrazo(Instant quando) {
        Objects.requireNonNull(quando, "Data da resposta obrigatória");
        if (quando.isBefore(dataSolicitacao)) throw new IllegalArgumentException("Resposta não pode anteceder a solicitação");
        if (dataLimiteResposta != null && !quando.isBefore(dataLimiteResposta))
            throw new IllegalStateException("Prazo de resposta expirado");
    }
    private void validarEstado() {
        if (dataLimiteResposta != null && !dataLimiteResposta.isAfter(dataSolicitacao))
            throw new IllegalArgumentException("Prazo de resposta deve ser posterior à solicitação");
        if (dataResposta != null && dataResposta.isBefore(dataSolicitacao))
            throw new IllegalArgumentException("Data da resposta não pode anteceder a solicitação");
        if (status == StatusSolicitacaoEmprestimo.PENDENTE && dataResposta != null)
            throw new IllegalArgumentException("Solicitação pendente não pode possuir data de resposta");
        if ((status == StatusSolicitacaoEmprestimo.ACEITA || status == StatusSolicitacaoEmprestimo.RECUSADA
                || status == StatusSolicitacaoEmprestimo.CANCELADA || status == StatusSolicitacaoEmprestimo.EXPIRADA)
                && dataResposta == null)
            throw new IllegalArgumentException("Solicitação encerrada deve possuir data de resposta");
        if (status == StatusSolicitacaoEmprestimo.EXPIRADA
                && (dataLimiteResposta == null || dataResposta.isBefore(dataLimiteResposta)))
            throw new IllegalArgumentException("Solicitação só pode expirar após o prazo de resposta");
        if (emprestimoId != null && status != StatusSolicitacaoEmprestimo.ACEITA)
            throw new IllegalArgumentException("Somente solicitação aceita pode estar vinculada a empréstimo");
    }
    private static String normalizar(String value) { return value == null || value.isBlank() ? null : value.strip(); }
}
