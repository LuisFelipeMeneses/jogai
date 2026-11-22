package br.ufms.jogai.domain.emprestimo;

import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class ItemEmprestimo extends Entidade<UUID> {

    private final Exemplar exemplar;
    private final UUID emprestimoId;
    private final String componentesEntregues;
    private Instant dataDevolucao;
    private EstadoConservacao estadoConservacaoDevolucao;
    private String observacaoDevolucao;

    private ItemEmprestimo(
            UUID id,
            Exemplar exemplar,
            UUID emprestimoId,
            String componentesEntregues,
            Instant dataDevolucao,
            EstadoConservacao estadoConservacaoDevolucao,
            String observacaoDevolucao
    ) {
        super(Validar.uuid(id));
        this.exemplar = Objects.requireNonNull(exemplar, "O exemplar não pode ser nulo");
        this.emprestimoId = emprestimoId == null ? null : Validar.uuid(emprestimoId);
        this.componentesEntregues = normalizar(componentesEntregues);
        this.dataDevolucao = dataDevolucao;
        this.estadoConservacaoDevolucao = estadoConservacaoDevolucao;
        this.observacaoDevolucao = normalizar(observacaoDevolucao);

        if (this.dataDevolucao != null && this.estadoConservacaoDevolucao == null) {
            throw new IllegalArgumentException("Estado de conservação na devolução é obrigatório");
        }
    }

    public static ItemEmprestimo create(Exemplar exemplar, String componentesEntregues) {
        return create(null, exemplar, componentesEntregues);
    }

    public static ItemEmprestimo create(UUID emprestimoId, Exemplar exemplar, String componentesEntregues) {
        return new ItemEmprestimo(
                UUID.randomUUID(),
                exemplar,
                emprestimoId,
                componentesEntregues,
                null,
                null,
                null
        );
    }

    public static ItemEmprestimo reconstitute(
            UUID id,
            Exemplar exemplar,
            String componentesEntregues,
            Instant dataDevolucao,
            EstadoConservacao estadoConservacaoDevolucao,
            String observacaoDevolucao
    ) {
        return new ItemEmprestimo(
                id,
                exemplar,
                null,
                componentesEntregues,
                dataDevolucao,
                estadoConservacaoDevolucao,
                observacaoDevolucao
        );
    }

    public static ItemEmprestimo reconstitute(
            UUID id,
            UUID emprestimoId,
            Exemplar exemplar,
            String componentesEntregues,
            Instant dataDevolucao,
            EstadoConservacao estadoConservacaoDevolucao,
            String observacaoDevolucao
    ) {
        return new ItemEmprestimo(
                id,
                exemplar,
                emprestimoId,
                componentesEntregues,
                dataDevolucao,
                estadoConservacaoDevolucao,
                observacaoDevolucao
        );
    }

    public Optional<UUID> getEmprestimoId() {
        return Optional.ofNullable(emprestimoId);
    }

    public Exemplar getExemplar() {
        return exemplar;
    }

    public Optional<String> getComponentesEntregues() {
        return Optional.ofNullable(componentesEntregues);
    }

    public Optional<Instant> getDataDevolucao() {
        return Optional.ofNullable(dataDevolucao);
    }

    public Optional<EstadoConservacao> getEstadoConservacaoDevolucao() {
        return Optional.ofNullable(estadoConservacaoDevolucao);
    }

    public Optional<String> getObservacaoDevolucao() {
        return Optional.ofNullable(observacaoDevolucao);
    }

    public boolean isPendente() {
        return dataDevolucao == null;
    }

    public boolean isDevolvido() {
        return !isPendente();
    }

    public void devolver(Instant dataDevolucao, EstadoConservacao estadoConservacaoDevolucao, String observacao) {
        if (isDevolvido()) {
            throw new IllegalStateException("O item já foi devolvido");
        }
        this.dataDevolucao = Objects.requireNonNull(dataDevolucao, "A data de devolução não pode ser nula");
        this.estadoConservacaoDevolucao = Objects.requireNonNull(
                estadoConservacaoDevolucao, "O estado de conservação na devolução não pode ser nulo");
        this.observacaoDevolucao = normalizar(observacao);
        exemplar.setEstadoConservacao(estadoConservacaoDevolucao);
    }

    public void relatarDano(EstadoConservacao novoEstado, String texto) {
        exemplar.setEstadoConservacao(Objects.requireNonNull(
                novoEstado, "O novo estado de conservação não pode ser nulo"));
        this.observacaoDevolucao = normalizar(texto);
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return null;
        }
        var valor = texto.trim();
        return valor.isEmpty() ? null : valor;
    }
}
