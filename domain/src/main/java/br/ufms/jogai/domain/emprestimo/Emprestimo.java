package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

/** Acordo efetivado entre um proprietário e um tomador, iniciado na confirmação da entrega. */
public class Emprestimo extends Entidade<UUID> {
    public static final int LIMITE_ITENS = 3;
    public static final long PRAZO_PADRAO_DIAS = 7;

    private final UUID proprietarioId;
    private final UUID tomadorId;
    private final UUID solicitacaoId;
    private final UsuarioInfo proprietario;
    private final UsuarioInfo tomador;
    private final Instant dataAceite;
    private Instant dataEmprestimo;
    private Instant dataPrevistaDevolucao;
    private final List<ItemEmprestimo> itens;
    private StatusEmprestimo status;
    private final String observacoes;

    private Emprestimo(UUID id, UUID proprietarioId, UUID tomadorId, UUID solicitacaoId,
                       UsuarioInfo proprietario, UsuarioInfo tomador, Instant dataAceite,
                       Instant dataEmprestimo, Instant dataPrevistaDevolucao,
                       Collection<ItemEmprestimo> itens, StatusEmprestimo status, String observacoes) {
        super(Validar.uuid(id));
        this.proprietarioId = Validar.uuid(proprietarioId);
        this.tomadorId = Validar.uuid(tomadorId);
        this.solicitacaoId = Validar.uuid(solicitacaoId);
        this.proprietario = Objects.requireNonNull(proprietario, "Proprietário obrigatório");
        this.tomador = Objects.requireNonNull(tomador, "Tomador obrigatório");
        this.dataAceite = Objects.requireNonNull(dataAceite, "Data do aceite obrigatória");
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevistaDevolucao = dataPrevistaDevolucao;
        this.itens = new ArrayList<>(Objects.requireNonNull(itens, "Itens obrigatórios"));
        this.status = Objects.requireNonNull(status, "Status obrigatório");
        this.observacoes = normalizar(observacoes);
        validarEstado();
    }

    /**
     * Cria o acordo a partir de uma solicitação efetivamente aceita.
     * A data de aceite é copiada do pedido, sem gerar um novo instante artificial.
     */
    public static Emprestimo create(SolicitacaoEmprestimo solicitacao, UsuarioInfo proprietario,
                                    UsuarioInfo tomador, Collection<Exemplar> exemplares,
                                    String observacoes) {
        Objects.requireNonNull(solicitacao, "Solicitação obrigatória");
        if (solicitacao.getStatus() != StatusSolicitacaoEmprestimo.ACEITA)
            throw new IllegalStateException("Somente uma solicitação aceita pode originar um empréstimo");
        Objects.requireNonNull(proprietario, "Proprietário obrigatório");
        Objects.requireNonNull(tomador, "Tomador obrigatório");
        if (!solicitacao.getProprietarioId().equals(proprietario.id())
                || !solicitacao.getTomadorId().equals(tomador.id()))
            throw new IllegalArgumentException("Participantes não correspondem à solicitação");
        Instant dataAceite = solicitacao.getDataResposta()
                .orElseThrow(() -> new IllegalArgumentException("Solicitação aceita deve possuir data de resposta"));
        return criarComExemplares(UUID.randomUUID(), solicitacao.getId(), proprietario, tomador,
                dataAceite, exemplares, observacoes, solicitacao.getExemplarIds());
    }

    /**
     * Variante para registrar componentes e observações conferidos em cada item antes da entrega.
     * Os itens já devem apontar para o identificador do empréstimo informado.
     */
    public static Emprestimo create(UUID id, SolicitacaoEmprestimo solicitacao,
                                    UsuarioInfo proprietario, UsuarioInfo tomador,
                                    Collection<ItemEmprestimo> itens, String observacoes) {
        Objects.requireNonNull(solicitacao, "Solicitação obrigatória");
        if (solicitacao.getStatus() != StatusSolicitacaoEmprestimo.ACEITA)
            throw new IllegalStateException("Somente uma solicitação aceita pode originar um empréstimo");
        if (!solicitacao.getProprietarioId().equals(proprietario.id())
                || !solicitacao.getTomadorId().equals(tomador.id()))
            throw new IllegalArgumentException("Participantes não correspondem à solicitação");
        Set<UUID> idsItens = new LinkedHashSet<>();
        for (ItemEmprestimo item : Objects.requireNonNull(itens, "Itens obrigatórios")) {
            if (!Validar.uuid(id).equals(item.getEmprestimoId().orElseThrow()))
                throw new IllegalArgumentException("Cada item deve referenciar o empréstimo criado");
            idsItens.add(item.getExemplarId());
        }
        if (!idsItens.equals(new LinkedHashSet<>(solicitacao.getExemplarIds())))
            throw new IllegalArgumentException("Os itens devem corresponder aos exemplares da solicitação");
        Instant aceite = solicitacao.getDataResposta()
                .orElseThrow(() -> new IllegalArgumentException("Solicitação aceita deve possuir data de resposta"));
        return new Emprestimo(id, proprietario.id(), tomador.id(), solicitacao.getId(),
                proprietario, tomador, aceite, null, null, itens,
                StatusEmprestimo.AGUARDANDO_ENTREGA, observacoes);
    }

    /** @deprecated O fluxo atual exige a própria solicitação, para validar seu aceite. */
    @Deprecated
    public static Emprestimo createComExemplares(UUID solicitacaoId, UsuarioInfo proprietario, UsuarioInfo tomador,
                                                  Collection<Exemplar> exemplares, String observacoes) {
        throw new IllegalArgumentException("Use create(SolicitacaoEmprestimo, UsuarioInfo, UsuarioInfo, Collection<Exemplar>, String)");
    }

    private static Emprestimo criarComExemplares(UUID id, UUID solicitacaoId, UsuarioInfo proprietario,
                                                  UsuarioInfo tomador, Instant dataAceite,
                                                  Collection<Exemplar> exemplares, String observacoes,
                                                  Collection<UUID> exemplaresEsperados) {
        Objects.requireNonNull(exemplares, "Exemplares obrigatórios");
        if (exemplares.isEmpty()) throw new IllegalArgumentException("Empréstimo deve possuir ao menos um exemplar");
        if (exemplares.size() > LIMITE_ITENS) throw new IllegalArgumentException("Empréstimo excede três exemplares");
        List<Exemplar> copia = List.copyOf(exemplares);
        if (exemplaresEsperados != null) {
            Set<UUID> informados = new LinkedHashSet<>(copia.stream().map(Exemplar::getId).toList());
            if (!informados.equals(new LinkedHashSet<>(exemplaresEsperados)))
                throw new IllegalArgumentException("Os exemplares do empréstimo devem corresponder à solicitação aceita");
        }
        List<ItemEmprestimo> itens = copia.stream()
                .map(exemplar -> ItemEmprestimo.create(id, exemplar, exemplar.getEstadoConservacao(), List.of(), null))
                .toList();
        return new Emprestimo(id, proprietario.id(), tomador.id(), solicitacaoId,
                proprietario, tomador, dataAceite, null, null, itens,
                StatusEmprestimo.AGUARDANDO_ENTREGA, observacoes);
    }

    /** @deprecated Informe o objeto da solicitação para validar o aceite e a origem dos itens. */
    @Deprecated
    public static Emprestimo create(UUID solicitacaoId, UsuarioInfo proprietario, UsuarioInfo tomador,
                                    Collection<ItemEmprestimo> itens, String observacoes) {
        throw new IllegalArgumentException("Use create(SolicitacaoEmprestimo, UsuarioInfo, UsuarioInfo, Collection<Exemplar>, String)");
    }

    /** @deprecated O identificador isolado não permite validar que a solicitação foi aceita. */
    @Deprecated
    public static Emprestimo create(UUID id, UUID solicitacaoId, UsuarioInfo proprietario, UsuarioInfo tomador,
                                    Collection<ItemEmprestimo> itens, String observacoes) {
        throw new IllegalArgumentException("Use create(UUID, SolicitacaoEmprestimo, UsuarioInfo, UsuarioInfo, Collection<ItemEmprestimo>, String)");
    }

    public static Emprestimo reconstitute(UUID id, UUID proprietarioId, UUID tomadorId, UUID solicitacaoId,
                                          UsuarioInfo proprietario, UsuarioInfo tomador, Instant dataAceite,
                                          Instant dataEmprestimo, Instant dataPrevistaDevolucao,
                                          Collection<ItemEmprestimo> itens, StatusEmprestimo status,
                                          String observacoes) {
        return new Emprestimo(id, proprietarioId, tomadorId, solicitacaoId, proprietario, tomador,
                dataAceite, dataEmprestimo, dataPrevistaDevolucao, itens, status, observacoes);
    }

    /** @deprecated O novo fluxo exige uma solicitação aceita e ao menos um exemplar concreto. */
    @Deprecated
    public static Emprestimo create(UsuarioInfo proprietario, UsuarioInfo tomador, LocalDate dataPrevistaDevolucao) {
        throw new UnsupportedOperationException("Crie uma solicitação aceita e informe os exemplares do empréstimo");
    }

    /** Compatibilidade com documentos anteriores. Novos documentos devem usar os instantes completos. */
    public static Emprestimo reconstitute(UUID id, UsuarioInfo proprietario, UsuarioInfo tomador,
                                          java.time.LocalDateTime dataEmprestimo,
                                          java.time.LocalDateTime dataDevolucao,
                                          LocalDate dataPrevistaDevolucao,
                                          Collection<ItemEmprestimo> itens, StatusEmprestimo status) {
        Instant delivery = dataEmprestimo == null ? null : dataEmprestimo.toInstant(ZoneOffset.UTC);
        Instant due = dataPrevistaDevolucao == null ? null : dataPrevistaDevolucao.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant accepted = delivery == null ? Instant.now() : delivery;
        UUID solicitud = UUID.randomUUID();
        StatusEmprestimo normalized = status == StatusEmprestimo.ATIVO && delivery == null
                ? StatusEmprestimo.AGUARDANDO_ENTREGA : status;
        return new Emprestimo(id, proprietario.id(), tomador.id(), solicitud, proprietario, tomador,
                accepted, delivery, due, itens, normalized, null);
    }

    public UUID getProprietarioId() { return proprietarioId; }
    public UUID getTomadorId() { return tomadorId; }
    public UUID getSolicitacaoId() { return solicitacaoId; }
    public UsuarioInfo getProprietario() { return proprietario; }
    public UsuarioInfo getTomador() { return tomador; }
    public Instant getDataAceite() { return dataAceite; }
    public Instant getDataEmprestimo() { return dataEmprestimo; }
    public Instant getDataPrevistaDevolucao() { return dataPrevistaDevolucao; }
    public List<ItemEmprestimo> getItens() { return Collections.unmodifiableList(itens); }
    public StatusEmprestimo getStatus() { return status; }
    public String getObservacoes() { return observacoes; }
    public boolean estaAguardandoEntrega() { return status == StatusEmprestimo.AGUARDANDO_ENTREGA; }
    public boolean possuiItensPendentes() { return itens.stream().anyMatch(ItemEmprestimo::isPendente); }
    public long quantidadeItensPendentes() { return itens.stream().filter(ItemEmprestimo::isPendente).count(); }
    public boolean estaAtrasado(Instant referencia) {
        return dataPrevistaDevolucao != null && referencia.isAfter(dataPrevistaDevolucao) && possuiItensPendentes();
    }

    public void confirmarEntrega(Instant dataEntrega) {
        if (status != StatusEmprestimo.AGUARDANDO_ENTREGA)
            throw new IllegalStateException("Somente empréstimo aguardando entrega pode ser iniciado");
        if (itens.isEmpty()) throw new IllegalStateException("Empréstimo deve possuir ao menos um exemplar");
        Instant instante = Objects.requireNonNull(dataEntrega, "Data de entrega obrigatória");
        if (instante.isBefore(dataAceite)) throw new IllegalArgumentException("A entrega não pode anteceder o aceite");
        // Valida todos antes de alterar qualquer exemplar, evitando estado parcial no agregado.
        if (itens.stream().anyMatch(item -> !item.getExemplar().isDisponivel()))
            throw new IllegalStateException("Todos os exemplares devem estar disponíveis na entrega");
        for (ItemEmprestimo item : itens) {
            item.confirmarEntrega(item.getExemplar().getEstadoConservacao(),
                    item.getListaComponentesEntregues(), item.getObservacaoEntrega().orElse(null));
        }
        itens.forEach(item -> item.getExemplar().emprestar());
        this.dataEmprestimo = instante;
        this.dataPrevistaDevolucao = instante.plusSeconds(PRAZO_PADRAO_DIAS * 24 * 60 * 60);
        this.status = StatusEmprestimo.ATIVO;
    }
    public void confirmarEntrega() { confirmarEntrega(Instant.now()); }

    public void adicionarItem(Exemplar exemplar, String componentesEntregues) {
        if (status != StatusEmprestimo.AGUARDANDO_ENTREGA)
            throw new IllegalStateException("Itens só podem ser adicionados antes da entrega");
        Objects.requireNonNull(exemplar, "Exemplar obrigatório");
        if (!exemplar.getProprietarioId().equals(proprietarioId))
            throw new IllegalArgumentException("Todos os exemplares devem pertencer ao mesmo proprietário");
        if (!exemplar.isDisponivel()) throw new IllegalStateException("Exemplar não está disponível");
        if (itens.size() >= LIMITE_ITENS) throw new IllegalStateException("Limite de três exemplares por empréstimo excedido");
        if (itens.stream().anyMatch(item -> item.getExemplarId().equals(exemplar.getId())))
            throw new IllegalStateException("Exemplar já adicionado");
        itens.add(ItemEmprestimo.create(getId(), exemplar, componentesEntregues));
    }

    public void registrarDevolucaoItem(UUID itemId, Instant dataDevolucao,
                                       br.ufms.jogai.domain.jogo.EstadoConservacao estado,
                                       Collection<String> componentesRecebidos, String observacao) {
        exigirEmAndamento();
        if (dataEmprestimo == null || dataDevolucao.isBefore(dataEmprestimo))
            throw new IllegalArgumentException("A devolução não pode anteceder a entrega");
        ItemEmprestimo item = buscarItem(itemId);
        item.devolver(dataDevolucao, estado, componentesRecebidos, observacao);
    }
    public void registrarDevolucaoItem(UUID itemId, Instant dataDevolucao,
                                       br.ufms.jogai.domain.jogo.EstadoConservacao estado, String observacao) {
        registrarDevolucaoItem(itemId, dataDevolucao, estado, null, observacao);
    }
    public void registrarResolucaoExtravio(UUID itemId, String resolucao) {
        exigirEmAndamento();
        buscarItem(itemId).registrarResolucaoExtravio(resolucao);
    }
    public void marcarExtraviado(UUID itemId, String motivo) {
        exigirEmAndamento();
        buscarItem(itemId).marcarExtraviado(motivo);
    }

    public void atualizarAtraso(Instant referencia) {
        if (status == StatusEmprestimo.FINALIZADO || status == StatusEmprestimo.CANCELADO
                || status == StatusEmprestimo.AGUARDANDO_ENTREGA) return;
        if (estaAtrasado(referencia)) status = StatusEmprestimo.ATRASADO;
        else if (status == StatusEmprestimo.ATRASADO) status = StatusEmprestimo.ATIVO;
    }
    public void atualizarAtraso(LocalDate hoje) {
        atualizarAtraso(Objects.requireNonNull(hoje).atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(1));
    }

    public void cancelar() {
        if (status != StatusEmprestimo.AGUARDANDO_ENTREGA)
            throw new IllegalStateException("Empréstimo só pode ser cancelado antes da entrega");
        status = StatusEmprestimo.CANCELADO;
    }

    public boolean podeFinalizar(Collection<ProblemaDevolucao> problemas) {
        Objects.requireNonNull(problemas, "Carregue as ocorrências antes de finalizar o empréstimo");
        boolean todosConcluidos = !itens.isEmpty() && itens.stream().allMatch(ItemEmprestimo::isConcluido);
        boolean semProblemasAbertos = problemas.stream().allMatch(ProblemaDevolucao::isResolvido);
        return todosConcluidos && semProblemasAbertos
                && status != StatusEmprestimo.CANCELADO && status != StatusEmprestimo.FINALIZADO
                && status != StatusEmprestimo.AGUARDANDO_ENTREGA;
    }
    public void finalizar(Collection<ProblemaDevolucao> problemas) {
        if (!podeFinalizar(problemas))
            throw new IllegalStateException("Empréstimo possui itens ou ocorrências pendentes");
        status = StatusEmprestimo.FINALIZADO;
    }
    public void atualizarStatus(Collection<ProblemaDevolucao> problemas, Instant referencia) {
        if (status == StatusEmprestimo.CANCELADO || status == StatusEmprestimo.FINALIZADO
                || status == StatusEmprestimo.AGUARDANDO_ENTREGA) return;
        if (estaAtrasado(referencia)) { status = StatusEmprestimo.ATRASADO; return; }
        boolean possuiItemSemResolucao = itens.stream().anyMatch(item -> !item.isConcluido());
        boolean possuiProblemaAberto = problemas != null && problemas.stream().anyMatch(p -> !p.isResolvido());
        if (!possuiItensPendentes() && (possuiItemSemResolucao || possuiProblemaAberto)) {
            status = StatusEmprestimo.AGUARDANDO_RESOLUCAO; return;
        }
        if (status == StatusEmprestimo.ATRASADO || status == StatusEmprestimo.AGUARDANDO_RESOLUCAO)
            status = StatusEmprestimo.ATIVO;
    }

    private ItemEmprestimo buscarItem(UUID itemId) {
        Objects.requireNonNull(itemId, "Item obrigatório");
        return itens.stream().filter(item -> item.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item não pertence ao empréstimo"));
    }
    private void exigirEmAndamento() {
        if (status != StatusEmprestimo.ATIVO && status != StatusEmprestimo.ATRASADO
                && status != StatusEmprestimo.AGUARDANDO_RESOLUCAO)
            throw new IllegalStateException("A operação exige um empréstimo iniciado e não finalizado");
    }
    private void validarEstado() {
        if (proprietarioId.equals(tomadorId)) throw new IllegalArgumentException("Proprietário e tomador devem ser diferentes");
        if (itens.isEmpty()) throw new IllegalArgumentException("Empréstimo deve possuir ao menos um item");
        if (itens.size() > LIMITE_ITENS) throw new IllegalArgumentException("Empréstimo excede três exemplares");
        Set<UUID> exemplares = new HashSet<>();
        for (ItemEmprestimo item : itens) {
            if (!exemplares.add(item.getExemplarId())) throw new IllegalArgumentException("Exemplar duplicado no empréstimo");
            if (!proprietarioId.equals(item.getExemplar().getProprietarioId()))
                throw new IllegalArgumentException("Todos os exemplares devem pertencer ao proprietário do empréstimo");
            if ((status == StatusEmprestimo.AGUARDANDO_ENTREGA || status == StatusEmprestimo.CANCELADO)
                    && !item.getExemplar().isDisponivel())
                throw new IllegalArgumentException("Exemplares de empréstimo ainda não entregue devem estar disponíveis");
            if ((status == StatusEmprestimo.ATIVO || status == StatusEmprestimo.ATRASADO)
                    && item.isPendente() && item.getExemplar().getStatus() != br.ufms.jogai.domain.jogo.StatusExemplar.EMPRESTADO)
                throw new IllegalArgumentException("Item pendente deve possuir exemplar emprestado");
            if (item.isExtraviado() && item.getExemplar().getStatus() != br.ufms.jogai.domain.jogo.StatusExemplar.INDISPONIVEL)
                throw new IllegalArgumentException("Exemplar extraviado deve estar indisponível");
            if (!getId().equals(item.getEmprestimoId().orElseThrow()))
                throw new IllegalArgumentException("O item deve referenciar este empréstimo");
        }
        if (status == StatusEmprestimo.AGUARDANDO_ENTREGA || status == StatusEmprestimo.CANCELADO) {
            if (dataEmprestimo != null || dataPrevistaDevolucao != null)
                throw new IllegalArgumentException("Empréstimo não iniciado não possui datas de entrega/vencimento");
        } else if (dataEmprestimo == null || dataPrevistaDevolucao == null
                || dataEmprestimo.isBefore(dataAceite) || dataPrevistaDevolucao.isBefore(dataEmprestimo)) {
            throw new IllegalArgumentException("Empréstimo iniciado deve possuir entrega e vencimento válidos");
        }
        if (status == StatusEmprestimo.FINALIZADO && itens.stream().anyMatch(item -> !item.isConcluido()))
            throw new IllegalArgumentException("Empréstimo finalizado não pode possuir itens pendentes de conclusão");
        if (status == StatusEmprestimo.AGUARDANDO_RESOLUCAO && possuiItensPendentes())
            throw new IllegalArgumentException("Aguardando resolução exige que todos os itens tenham sido recebidos ou extraviados");
    }
    private static String normalizar(String value) { return value == null || value.isBlank() ? null : value.strip(); }
}
