package br.ufms.jogai.domain.jogo;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;
import br.ufms.jogai.domain.usuario.UsuarioInfo;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Cópia física específica de um Jogo. */
public class Exemplar extends Entidade<UUID> {
    private final String codigo;
    private final JogoInfo jogo;
    private final UsuarioInfo proprietario;
    private EstadoConservacao estadoConservacao;
    private StatusExemplar status;
    private String observacao;
    private final Instant dataCadastro;

    private Exemplar(UUID id, String codigo, JogoInfo jogoInfo, UsuarioInfo proprietarioInfo,
                     EstadoConservacao estadoConservacao, StatusExemplar status,
                     String observacao, Instant dataCadastro) {
        super(Validar.uuid(id));
        this.codigo = validarCodigo(codigo);
        this.jogo = Objects.requireNonNull(jogoInfo, "As informações do jogo não podem ser nulas");
        this.proprietario = Objects.requireNonNull(proprietarioInfo, "O proprietário não pode ser nulo");
        Validar.uuid(jogoInfo.id());
        Validar.uuid(proprietarioInfo.id());
        this.dataCadastro = Validar.dataCadastro(dataCadastro);
        this.estadoConservacao = Objects.requireNonNull(estadoConservacao, "Estado de conservação obrigatório");
        this.status = Objects.requireNonNull(status, "O status operacional não pode ser nulo");
        this.observacao = observacao == null || observacao.isBlank() ? null : observacao.strip();
    }

    private static String validarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) throw new IllegalArgumentException("Código do exemplar é obrigatório");
        String value = codigo.strip();
        if (value.length() > 40) throw new IllegalArgumentException("Código deve possuir no máximo 40 caracteres");
        return value.toUpperCase(Locale.ROOT);
    }

    public Exemplar(JogoInfo jogoInfo, UsuarioInfo proprietarioInfo,
                    EstadoConservacao estadoConservacao, String observacao) {
        this(UUID.randomUUID(), "EX-" + UUID.randomUUID().toString().substring(0, 8), jogoInfo,
                proprietarioInfo, estadoConservacao, StatusExemplar.DISPONIVEL, observacao, Instant.now());
    }

    public String getCodigo() { return codigo; }
    public JogoInfo getJogoInfo() { return jogo; }
    public UUID getJogoId() { return jogo.id(); }
    public UsuarioInfo getProprietarioInfo() { return proprietario; }
    public UUID getProprietarioId() { return proprietario.id(); }
    public EstadoConservacao getEstadoConservacao() { return estadoConservacao; }
    public StatusExemplar getStatus() { return status; }
    public boolean isDisponivel() { return status == StatusExemplar.DISPONIVEL; }
    public boolean isJogavel() { return estadoConservacao != EstadoConservacao.DANIFICADO && status != StatusExemplar.MANUTENCAO && status != StatusExemplar.INDISPONIVEL; }
    public boolean isDanificado() { return estadoConservacao == EstadoConservacao.DANIFICADO; }
    public void setEstadoConservacao(EstadoConservacao estado) { estadoConservacao = Objects.requireNonNull(estado, "Estado de conservação obrigatório"); }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao == null || observacao.isBlank() ? null : observacao.strip(); }
    public Instant getDataCadastro() { return dataCadastro; }

    public void emprestar() { exigirStatus(StatusExemplar.DISPONIVEL); status = StatusExemplar.EMPRESTADO; }
    public void reservar() { exigirStatus(StatusExemplar.DISPONIVEL); status = StatusExemplar.RESERVADO; }
    /** Libera o exemplar após o recebimento físico de um empréstimo. */
    public void registrarDevolucao(EstadoConservacao estado) {
        exigirStatus(StatusExemplar.EMPRESTADO);
        setEstadoConservacao(estado);
        status = estado == EstadoConservacao.DANIFICADO
                ? StatusExemplar.MANUTENCAO : StatusExemplar.DISPONIVEL;
    }
    /** Marca a cópia como indisponível quando o extravio é confirmado. */
    public void registrarExtravio() {
        exigirStatus(StatusExemplar.EMPRESTADO);
        status = StatusExemplar.INDISPONIVEL;
    }
    public void disponibilizar() {
        if (status == StatusExemplar.MANUTENCAO || status == StatusExemplar.INDISPONIVEL)
            throw new IllegalStateException("Exemplar não pode ser disponibilizado neste estado");
        status = StatusExemplar.DISPONIVEL;
    }
    /** Registra um dano constatado após o recebimento sem apagar o estado histórico da entrega. */
    public void registrarDano(EstadoConservacao estado, String observacao) {
        Objects.requireNonNull(estado, "Estado de conservação obrigatório");
        if (status == StatusExemplar.EMPRESTADO)
            throw new IllegalStateException("O dano deve ser registrado após o recebimento do exemplar");
        setEstadoConservacao(estado);
        setObservacao(observacao);
        if (estado == EstadoConservacao.DANIFICADO) status = StatusExemplar.MANUTENCAO;
    }

    public void colocarEmManutencao() {
        if (status == StatusExemplar.EMPRESTADO) throw new IllegalStateException("Exemplar emprestado não pode entrar em manutenção");
        status = StatusExemplar.MANUTENCAO;
    }
    public void retirarDaManutencao() { exigirStatus(StatusExemplar.MANUTENCAO); status = StatusExemplar.DISPONIVEL; }
    public void marcarIndisponivel() {
        if (status == StatusExemplar.EMPRESTADO) throw new IllegalStateException("Exemplar emprestado não pode ser inativado");
        status = StatusExemplar.INDISPONIVEL;
    }
    private void exigirStatus(StatusExemplar esperado) {
        if (status != esperado) throw new IllegalStateException("Transição inválida: status atual " + status);
    }

    public static Exemplar create(String codigo, JogoInfo jogoInfo, UsuarioInfo proprietarioInfo,
                                  EstadoConservacao estadoConservacao, String observacao) {
        return new Exemplar(UUID.randomUUID(), codigo, jogoInfo, proprietarioInfo,
                estadoConservacao, StatusExemplar.DISPONIVEL, observacao, Instant.now());
    }
    public static Exemplar create(JogoInfo jogoInfo, UsuarioInfo proprietarioInfo,
                                  EstadoConservacao estadoConservacao, String observacao) {
        return new Exemplar(jogoInfo, proprietarioInfo, estadoConservacao, observacao);
    }
    public static Exemplar reconstitute(UUID id, String codigo, JogoInfo jogoInfo, UsuarioInfo proprietarioInfo,
                                        EstadoConservacao estado, StatusExemplar status,
                                        String observacao, Instant dataCadastro) {
        return new Exemplar(id, codigo, jogoInfo, proprietarioInfo, estado, status, observacao, dataCadastro);
    }
    /** Sobrecarga legada para documentos anteriores sem código/status operacional. */
    public static Exemplar reconstitute(UUID id, JogoInfo jogoInfo, UsuarioInfo proprietarioInfo,
                                        EstadoConservacao estado, String observacao, Instant dataCadastro) {
        return new Exemplar(id, "EX-" + id.toString().substring(0, 8), jogoInfo, proprietarioInfo,
                estado, StatusExemplar.DISPONIVEL, observacao, dataCadastro);
    }
}
