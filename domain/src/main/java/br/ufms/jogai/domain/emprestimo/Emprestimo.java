package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;

public class Emprestimo extends Entidade<UUID> {

    public static final int LIMITE_ITENS = 3;

    private final UsuarioInfo proprietario;
    private final UsuarioInfo tomador;
    private final LocalDateTime dataEmprestimo;
    private LocalDateTime dataDevolucao;
    private LocalDate dataPrevistaDevolucao;
    private final Collection<ItemEmprestimo> itens;
    private StatusEmprestimo status;

    protected Emprestimo(UUID id) {
        super(Validar.uuid(id));
        this.proprietario = null;
        this.tomador = null;
        this.dataEmprestimo = null;
        this.dataDevolucao = null;
        this.dataPrevistaDevolucao = null;
        this.itens = new ArrayList<>();
        this.status = null;
    }

    private Emprestimo(
            UUID id,
            UsuarioInfo proprietario,
            UsuarioInfo tomador,
            LocalDateTime dataEmprestimo,
            LocalDateTime dataDevolucao,
            LocalDate dataPrevistaDevolucao,
            Collection<ItemEmprestimo> itens,
            StatusEmprestimo status
    ) {
        super(Validar.uuid(id));
        this.proprietario = Objects.requireNonNull(proprietario, "O proprietário não pode ser nulo");
        this.tomador = Objects.requireNonNull(tomador, "O tomador não pode ser nulo");
        this.dataEmprestimo = Objects.requireNonNull(dataEmprestimo, "A data do empréstimo não pode ser nula");
        this.dataDevolucao = dataDevolucao;
        this.dataPrevistaDevolucao = Objects.requireNonNull(
                dataPrevistaDevolucao, "A data prevista de devolução não pode ser nula");
        this.itens = new ArrayList<>(Objects.requireNonNull(itens, "Os itens não podem ser nulos"));
        this.status = Objects.requireNonNull(status, "O status não pode ser nulo");
        validarEstado();
    }

    public static Emprestimo create(
            UsuarioInfo proprietario,
            UsuarioInfo tomador,
            LocalDate dataPrevistaDevolucao
    ) {
        return new Emprestimo(
                UUID.randomUUID(),
                proprietario,
                tomador,
                LocalDateTime.now(),
                null,
                dataPrevistaDevolucao,
                new ArrayList<>(),
                StatusEmprestimo.ATIVO
        );
    }

    public static Emprestimo reconstitute(
            UUID id,
            UsuarioInfo proprietario,
            UsuarioInfo tomador,
            LocalDateTime dataEmprestimo,
            LocalDateTime dataDevolucao,
            LocalDate dataPrevistaDevolucao,
            Collection<ItemEmprestimo> itens,
            StatusEmprestimo status
    ) {
        return new Emprestimo(
                id,
                proprietario,
                tomador,
                dataEmprestimo,
                dataDevolucao,
                dataPrevistaDevolucao,
                itens,
                status
        );
    }

    public UsuarioInfo getProprietario() {
        return proprietario;
    }

    public UsuarioInfo getTomador() {
        return tomador;
    }

    public LocalDateTime getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDateTime getDataDevolucao() {
        return dataDevolucao;
    }

    public LocalDate getDataPrevistaDevolucao() {
        return dataPrevistaDevolucao;
    }

    public Collection<ItemEmprestimo> getItens() {
        return Collections.unmodifiableCollection(itens);
    }

    public StatusEmprestimo getStatus() {
        return status;
    }

    public void adicionarItem(Exemplar exemplar, String componentesEntregues) {
        if (status != StatusEmprestimo.ATIVO && status != StatusEmprestimo.AGUARDANDO_ENTREGA) {
            throw new IllegalStateException("Não é possível adicionar itens para este status");
        }
        Objects.requireNonNull(exemplar, "O exemplar não pode ser nulo");
        if (itens.size() >= LIMITE_ITENS) {
            throw new IllegalStateException("Limite de itens por empréstimo excedido");
        }
        boolean duplicado = itens.stream().anyMatch(item ->
                item.getExemplar().getId().equals(exemplar.getId()));
        if (duplicado) {
            throw new IllegalStateException("O exemplar já foi adicionado ao empréstimo");
        }
        itens.add(ItemEmprestimo.create(getId(), exemplar, componentesEntregues));
    }

    public void registrarDevolucaoItem(
            UUID itemId,
            Instant dataDevolucaoItem,
            EstadoConservacao estadoConservacao,
            String observacao
    ) {
        Objects.requireNonNull(itemId, "O item não pode ser nulo");
        var item = itens.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item não pertence ao empréstimo"));
        item.devolver(dataDevolucaoItem, estadoConservacao, observacao);
        atualizarStatus();
    }

    public void atualizarAtraso(LocalDate hoje) {
        Objects.requireNonNull(hoje, "A data não pode ser nula");
        if (status == StatusEmprestimo.FINALIZADO || status == StatusEmprestimo.CANCELADO) {
            return;
        }
        boolean possuiPendente = itens.stream().anyMatch(ItemEmprestimo::isPendente);
        if (possuiPendente && hoje.isAfter(dataPrevistaDevolucao)) {
            status = StatusEmprestimo.ATRASADO;
            return;
        }
        if (status == StatusEmprestimo.ATRASADO && possuiPendente) {
            status = StatusEmprestimo.ATIVO;
        }
    }

    public void cancelar() {
        if (status == StatusEmprestimo.FINALIZADO) {
            throw new IllegalStateException("Não é possível cancelar empréstimo finalizado");
        }
        this.status = StatusEmprestimo.CANCELADO;
    }

    private void atualizarStatus() {
        boolean todosDevolvidos = !itens.isEmpty() && itens.stream().allMatch(ItemEmprestimo::isDevolvido);
        if (todosDevolvidos) {
            this.status = StatusEmprestimo.FINALIZADO;
            this.dataDevolucao = LocalDateTime.now();
        }
    }

    private void validarEstado() {
        if (proprietario.id().equals(tomador.id())) {
            throw new IllegalArgumentException("Proprietário e tomador devem ser diferentes");
        }
        if (dataPrevistaDevolucao.isBefore(dataEmprestimo.toLocalDate())) {
            throw new IllegalArgumentException("A data prevista não pode ser anterior à criação");
        }
        if (itens.size() > LIMITE_ITENS) {
            throw new IllegalArgumentException("Limite de itens por empréstimo excedido");
        }
        long unicos = itens.stream().map(item -> item.getExemplar().getId()).distinct().count();
        if (unicos != itens.size()) {
            throw new IllegalArgumentException("Não é permitido exemplar repetido no empréstimo");
        }
        if (status == StatusEmprestimo.FINALIZADO && dataDevolucao == null) {
            throw new IllegalArgumentException("Empréstimo finalizado deve possuir data de devolução");
        }
        if (status != StatusEmprestimo.FINALIZADO && dataDevolucao != null) {
            throw new IllegalArgumentException("A data de devolução só pode existir quando finalizado");
        }
    }
}
