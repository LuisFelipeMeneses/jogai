package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.util.*;

/** Registro histórico da participação de um exemplar em um empréstimo. */
public class ItemEmprestimo extends Entidade<UUID> {
    private final UUID emprestimoId;
    private final Exemplar exemplar;
    private EstadoConservacao estadoNaEntrega;
    private EstadoConservacao estadoNaDevolucao;
    private List<String> componentesEntregues;
    private List<String> componentesRecebidos;
    private Instant dataEfetivaDevolucao;
    private StatusItemEmprestimo status;
    private String observacaoEntrega;
    private String observacaoDevolucao;
    private String resolucao;

    private ItemEmprestimo(UUID id, UUID emprestimoId, Exemplar exemplar,
                           EstadoConservacao estadoNaEntrega, EstadoConservacao estadoNaDevolucao,
                           Collection<String> componentesEntregues, Collection<String> componentesRecebidos,
                           Instant dataEfetivaDevolucao, StatusItemEmprestimo status,
                           String observacaoEntrega, String observacaoDevolucao, String resolucao) {
        super(Validar.uuid(id));
        this.emprestimoId = Validar.uuid(emprestimoId);
        this.exemplar = Objects.requireNonNull(exemplar, "O exemplar não pode ser nulo");
        this.estadoNaEntrega = Objects.requireNonNull(estadoNaEntrega, "Estado na entrega é obrigatório");
        this.estadoNaDevolucao = estadoNaDevolucao;
        this.componentesEntregues = normalizarLista(componentesEntregues);
        this.componentesRecebidos = componentesRecebidos == null ? null : normalizarLista(componentesRecebidos);
        this.dataEfetivaDevolucao = dataEfetivaDevolucao;
        this.status = Objects.requireNonNull(status, "Status do item é obrigatório");
        this.observacaoEntrega = normalizar(observacaoEntrega);
        this.observacaoDevolucao = normalizar(observacaoDevolucao);
        this.resolucao = normalizar(resolucao);
        validarEstado();
    }

    public static ItemEmprestimo create(UUID emprestimoId, Exemplar exemplar,
                                        EstadoConservacao estadoNaEntrega,
                                        Collection<String> componentesEntregues, String observacaoEntrega) {
        return new ItemEmprestimo(UUID.randomUUID(), emprestimoId, exemplar, estadoNaEntrega,
                null, componentesEntregues, null, null, StatusItemEmprestimo.PENDENTE,
                observacaoEntrega, null, null);
    }

    public static ItemEmprestimo create(UUID emprestimoId, Exemplar exemplar, String componentesEntregues) {
        return create(emprestimoId, exemplar, exemplar.getEstadoConservacao(),
                dividirComponentes(componentesEntregues), null);
    }

    /** @deprecated Todo item pertence obrigatoriamente a um empréstimo. */
    @Deprecated
    public static ItemEmprestimo create(Exemplar exemplar, String componentesEntregues) {
        throw new IllegalArgumentException("Informe o identificador do empréstimo ao criar o item");
    }

    public static ItemEmprestimo reconstitute(UUID id, UUID emprestimoId, Exemplar exemplar,
                                               EstadoConservacao estadoNaEntrega,
                                               EstadoConservacao estadoNaDevolucao,
                                               Collection<String> componentesEntregues,
                                               Collection<String> componentesRecebidos,
                                               Instant dataEfetivaDevolucao,
                                               StatusItemEmprestimo status,
                                               String observacaoEntrega, String observacaoDevolucao,
                                               String resolucao) {
        return new ItemEmprestimo(id, emprestimoId, exemplar, estadoNaEntrega, estadoNaDevolucao,
                componentesEntregues, componentesRecebidos, dataEfetivaDevolucao, status,
                observacaoEntrega, observacaoDevolucao, resolucao);
    }

    /** @deprecated Documentos sem o identificador do empréstimo não atendem ao modelo atual. */
    @Deprecated
    public static ItemEmprestimo reconstitute(UUID id, Exemplar exemplar, String componentesEntregues,
                                               Instant dataDevolucao, EstadoConservacao estadoDevolucao,
                                               String observacaoDevolucao) {
        throw new IllegalArgumentException("Documento de item sem emprestimoId não pode ser reconstituído");
    }

    /** Compatibilidade de assinatura; exige o identificador do empréstimo. */
    public static ItemEmprestimo reconstitute(UUID id, UUID emprestimoId, Exemplar exemplar,
                                               String componentesEntregues, Instant dataDevolucao,
                                               EstadoConservacao estadoDevolucao, String observacaoDevolucao) {
        return reconstitute(id, emprestimoId, exemplar, exemplar.getEstadoConservacao(), estadoDevolucao,
                dividirComponentes(componentesEntregues), dataDevolucao == null ? null : dividirComponentes(componentesEntregues),
                dataDevolucao, dataDevolucao == null ? StatusItemEmprestimo.PENDENTE : StatusItemEmprestimo.DEVOLVIDO,
                null, observacaoDevolucao, null);
    }

    public UUID getEmprestimoIdOrNull() { return emprestimoId; }
    /** Mantido como Optional para compatibilidade com a API previamente usada pelo projeto. */
    public Optional<UUID> getEmprestimoId() { return Optional.of(emprestimoId); }
    public Exemplar getExemplar() { return exemplar; }
    public UUID getExemplarId() { return exemplar.getId(); }
    public EstadoConservacao getEstadoNaEntrega() { return estadoNaEntrega; }
    public Optional<EstadoConservacao> getEstadoNaDevolucao() { return Optional.ofNullable(estadoNaDevolucao); }
    public Optional<EstadoConservacao> getEstadoConservacaoDevolucao() { return getEstadoNaDevolucao(); }
    public List<String> getListaComponentesEntregues() { return componentesEntregues; }
    public Optional<String> getComponentesEntregues() {
        return componentesEntregues.isEmpty() ? Optional.empty() : Optional.of(String.join(", ", componentesEntregues));
    }
    public Optional<List<String>> getComponentesRecebidos() { return Optional.ofNullable(componentesRecebidos); }
    public Optional<Instant> getDataEfetivaDevolucao() { return Optional.ofNullable(dataEfetivaDevolucao); }
    public Optional<Instant> getDataDevolucao() { return getDataEfetivaDevolucao(); }
    public StatusItemEmprestimo getStatus() { return status; }
    public Optional<String> getObservacaoEntrega() { return Optional.ofNullable(observacaoEntrega); }
    public Optional<String> getObservacaoDevolucao() { return Optional.ofNullable(observacaoDevolucao); }
    public Optional<String> getResolucao() { return Optional.ofNullable(resolucao); }
    public boolean isPendente() { return status == StatusItemEmprestimo.PENDENTE; }
    public boolean isDevolvido() { return status == StatusItemEmprestimo.DEVOLVIDO; }
    public boolean isExtraviado() { return status == StatusItemEmprestimo.EXTRAVIADO; }
    public boolean isConcluido() { return isDevolvido() || (isExtraviado() && resolucao != null); }

    /** Atualiza o registro com o que foi efetivamente conferido na entrega física. */
    void confirmarEntrega(EstadoConservacao estado, Collection<String> componentes, String observacao) {
        if (!isPendente() || exemplar.getStatus() != br.ufms.jogai.domain.jogo.StatusExemplar.DISPONIVEL)
            throw new IllegalStateException("O item não está apto para confirmação de entrega");
        estadoNaEntrega = Objects.requireNonNull(estado, "Estado na entrega obrigatório");
        componentesEntregues = normalizarLista(componentes);
        observacaoEntrega = normalizar(observacao);
    }

    public List<String> calcularComponentesFaltantes() {
        if (componentesRecebidos == null) return List.of();
        List<String> faltantes = new ArrayList<>(componentesEntregues);
        for (String recebido : componentesRecebidos) faltantes.remove(recebido);
        return List.copyOf(faltantes);
    }

    public void devolver(Instant dataDevolucao, EstadoConservacao estadoDevolucao,
                         Collection<String> componentesRecebidos, String observacao) {
        if (!isPendente()) throw new IllegalStateException("O item não está pendente");
        this.dataEfetivaDevolucao = Objects.requireNonNull(dataDevolucao, "Data de devolução é obrigatória");
        this.estadoNaDevolucao = Objects.requireNonNull(estadoDevolucao, "Estado na devolução é obrigatório");
        this.componentesRecebidos = componentesRecebidos == null ? null : normalizarLista(componentesRecebidos);
        this.observacaoDevolucao = normalizar(observacao);
        this.status = StatusItemEmprestimo.DEVOLVIDO;
        exemplar.registrarDevolucao(estadoDevolucao);
    }

    public void devolver(Instant dataDevolucao, EstadoConservacao estadoDevolucao, String observacao) {
        devolver(dataDevolucao, estadoDevolucao, componentesEntregues, observacao);
    }

    public void marcarExtraviado(String motivo) {
        if (!isPendente()) throw new IllegalStateException("Somente item pendente pode ser marcado como extraviado");
        this.observacaoDevolucao = textoObrigatorio(motivo, "O motivo do extravio é obrigatório");
        this.status = StatusItemEmprestimo.EXTRAVIADO;
        exemplar.registrarExtravio();
    }

    public void registrarResolucaoExtravio(String resolucao) {
        if (!isExtraviado()) throw new IllegalStateException("Item não está marcado como extraviado");
        this.resolucao = textoObrigatorio(resolucao, "A resolução do extravio é obrigatória");
    }

    public void relatarDano(EstadoConservacao novoEstado, String texto) {
        if (!isDevolvido()) throw new IllegalStateException("O dano deve ser registrado após o recebimento do item");
        String descricao = textoObrigatorio(texto, "Descrição do dano é obrigatória");
        exemplar.registrarDano(Objects.requireNonNull(novoEstado), descricao);
        this.observacaoDevolucao = descricao;
    }

    private void validarEstado() {
        if (status == StatusItemEmprestimo.PENDENTE && (dataEfetivaDevolucao != null || estadoNaDevolucao != null))
            throw new IllegalArgumentException("Item pendente não pode possuir dados de devolução");
        if (status == StatusItemEmprestimo.DEVOLVIDO && (dataEfetivaDevolucao == null || estadoNaDevolucao == null))
            throw new IllegalArgumentException("Item devolvido deve possuir data e estado da devolução");
        if (status == StatusItemEmprestimo.EXTRAVIADO && dataEfetivaDevolucao != null)
            throw new IllegalArgumentException("Item extraviado não possui recebimento físico");
        if (status == StatusItemEmprestimo.EXTRAVIADO && observacaoDevolucao == null)
            throw new IllegalArgumentException("Item extraviado deve possuir registro do motivo");
    }

    private static String normalizar(String value) { return value == null || value.isBlank() ? null : value.strip(); }
    private static String textoObrigatorio(String value, String message) {
        String result = normalizar(value);
        if (result == null) throw new IllegalArgumentException(message);
        return result;
    }
    private static List<String> normalizarLista(Collection<String> values) {
        if (values == null) return List.of();
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String value : values) {
            String normalized = normalizar(value);
            if (normalized == null) throw new IllegalArgumentException("Componentes não podem ser vazios");
            result.add(normalized);
        }
        return List.copyOf(result);
    }
    private static List<String> dividirComponentes(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split("[,;\\n]")).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }
}
