package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.util.*;

/** Ocorrência documentada durante a conferência de uma devolução. */
public class ProblemaDevolucao extends Entidade<UUID> {
    private final UUID itemEmprestimoId;
    private final UUID devolucaoId;
    private final UUID relatadoPorId;
    private final TipoProblemaDevolucao tipo;
    private final List<String> componentesFaltantes;
    private final String descricao;
    private final Instant dataRegistro;
    private String respostaTomador;
    private StatusProblemaDevolucao status;
    private String resolucao;
    private Instant resolvidoEm;

    private ProblemaDevolucao(UUID id, UUID itemEmprestimoId, UUID devolucaoId, UUID relatadoPorId,
                              TipoProblemaDevolucao tipo, Collection<String> componentesFaltantes,
                              String descricao, Instant dataRegistro, String respostaTomador,
                              StatusProblemaDevolucao status, String resolucao, Instant resolvidoEm) {
        super(Validar.uuid(id));
        this.itemEmprestimoId = Validar.uuid(itemEmprestimoId);
        this.devolucaoId = Validar.uuid(devolucaoId);
        this.relatadoPorId = Validar.uuid(relatadoPorId);
        this.tipo = Objects.requireNonNull(tipo, "Tipo do problema obrigatório");
        this.componentesFaltantes = normalizarLista(componentesFaltantes);
        this.descricao = textoObrigatorio(descricao, "Descrição do problema obrigatória");
        this.dataRegistro = Objects.requireNonNull(dataRegistro, "Data do registro obrigatória");
        this.respostaTomador = normalizar(respostaTomador);
        this.status = Objects.requireNonNull(status, "Status obrigatório");
        this.resolucao = normalizar(resolucao);
        this.resolvidoEm = resolvidoEm;
        validarEstado();
    }
    public static ProblemaDevolucao create(UUID itemEmprestimoId, UUID devolucaoId, UUID relatadoPorId,
                                           TipoProblemaDevolucao tipo, Collection<String> componentesFaltantes,
                                           String descricao) {
        return create(itemEmprestimoId, devolucaoId, relatadoPorId, tipo,
                componentesFaltantes, descricao, Instant.now());
    }
    public static ProblemaDevolucao create(UUID itemEmprestimoId, UUID devolucaoId, UUID relatadoPorId,
                                           TipoProblemaDevolucao tipo, Collection<String> componentesFaltantes,
                                           String descricao, Instant dataRegistro) {
        return new ProblemaDevolucao(UUID.randomUUID(), itemEmprestimoId, devolucaoId, relatadoPorId,
                tipo, componentesFaltantes, descricao, dataRegistro, null,
                StatusProblemaDevolucao.ABERTO, null, null);
    }
    public static ProblemaDevolucao reconstitute(UUID id, UUID itemEmprestimoId, UUID devolucaoId,
                                                 UUID relatadoPorId, TipoProblemaDevolucao tipo,
                                                 Collection<String> componentesFaltantes, String descricao,
                                                 Instant dataRegistro, String respostaTomador,
                                                 StatusProblemaDevolucao status, String resolucao,
                                                 Instant resolvidoEm) {
        return new ProblemaDevolucao(id, itemEmprestimoId, devolucaoId, relatadoPorId, tipo,
                componentesFaltantes, descricao, dataRegistro, respostaTomador, status, resolucao, resolvidoEm);
    }
    public UUID getItemEmprestimoId() { return itemEmprestimoId; }
    public UUID getDevolucaoId() { return devolucaoId; }
    public UUID getRelatadoPorId() { return relatadoPorId; }
    public TipoProblemaDevolucao getTipo() { return tipo; }
    public List<String> getComponentesFaltantes() { return componentesFaltantes; }
    public String getDescricao() { return descricao; }
    public Instant getDataRegistro() { return dataRegistro; }
    public Optional<String> getRespostaTomador() { return Optional.ofNullable(respostaTomador); }
    public StatusProblemaDevolucao getStatus() { return status; }
    public Optional<String> getResolucao() { return Optional.ofNullable(resolucao); }
    public Optional<Instant> getResolvidoEm() { return Optional.ofNullable(resolvidoEm); }
    public boolean isResolvido() { return status == StatusProblemaDevolucao.RESOLVIDO; }

    public void responder(UUID tomadorId, UUID tomadorEsperado, String resposta) {
        if (!Validar.uuid(tomadorId).equals(Validar.uuid(tomadorEsperado)))
            throw new IllegalArgumentException("Somente o tomador do empréstimo pode responder");
        if (isResolvido()) throw new IllegalStateException("Problema já foi resolvido");
        respostaTomador = textoObrigatorio(resposta, "Resposta obrigatória");
    }
    public void contestar(UUID tomadorId, UUID tomadorEsperado, String resposta) {
        responder(tomadorId, tomadorEsperado, resposta);
        status = StatusProblemaDevolucao.CONTESTADO;
    }
    public void resolver(String resolucao, Instant quando) {
        if (isResolvido()) throw new IllegalStateException("Problema já foi resolvido");
        this.resolucao = textoObrigatorio(resolucao, "A resolução deve ser registrada");
        this.resolvidoEm = Objects.requireNonNull(quando);
        this.status = StatusProblemaDevolucao.RESOLVIDO;
    }
    public void resolver(String resolucao) { resolver(resolucao, Instant.now()); }

    private void validarEstado() {
        if (status == StatusProblemaDevolucao.CONTESTADO && respostaTomador == null)
            throw new IllegalArgumentException("Problema contestado deve possuir resposta do tomador");
        if (status == StatusProblemaDevolucao.RESOLVIDO && (resolucao == null || resolvidoEm == null))
            throw new IllegalArgumentException("Problema resolvido deve possuir resolução e data");
        if (status != StatusProblemaDevolucao.RESOLVIDO && (resolucao != null || resolvidoEm != null))
            throw new IllegalArgumentException("Problema não resolvido não pode possuir dados de resolução");
    }
    private static String normalizar(String value) { return value == null || value.isBlank() ? null : value.strip(); }
    private static String textoObrigatorio(String value, String message) {
        String result = normalizar(value); if (result == null) throw new IllegalArgumentException(message); return result;
    }
    private static List<String> normalizarLista(Collection<String> values) {
        if (values == null) return List.of();
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String value : values) {
            String item = normalizar(value);
            if (item != null) normalized.add(item);
        }
        return List.copyOf(normalized);
    }
}
