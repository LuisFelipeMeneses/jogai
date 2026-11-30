package br.ufms.jogai.domain.usuario;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;
import java.util.UUID;

/** Representa uma pessoa cadastrada no sistema. */
public class Usuario extends Entidade<UUID> {

    private String nome;
    // Mantidos para compatibilidade com dados/perfis já existentes; não são obrigatórios no domínio.
    private String usuario;
    private String email;
    private String telefone;
    private LocalDate dataNascimento;
    private final AvaliacaoMediaUsuario avaliacao;
    private StatusUsuario status;
    private final Instant dataCadastro;

    private Usuario(UUID id, String nome, String usuario, String email, String telefone,
                    LocalDate dataNascimento, AvaliacaoMediaUsuario avaliacao,
                    StatusUsuario status, Instant dataCadastro) {
        super(Validar.uuid(id));
        setNome(nome);
        setUsuario(usuario);
        setEmail(email);
        setTelefone(telefone);
        setDataNascimento(dataNascimento);
        this.avaliacao = Objects.requireNonNull(avaliacao, "A avaliação do usuário não pode ser nula");
        this.status = Objects.requireNonNull(status, "O status do usuário não pode ser nulo");
        this.dataCadastro = Validar.dataCadastro(dataCadastro);
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = Validar.nomePessoa(nome, true); }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario == null || usuario.isBlank() ? null : Validar.usuario(usuario); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = Validar.email(Objects.requireNonNull(email, "O email não pode ser nulo")); }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = Validar.telefone(telefone, false); }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public void setDataNascimento(LocalDate dataNascimento) { this.dataNascimento = Validar.dataNascimento(dataNascimento, false); }
    public Instant getDataCadastro() { return dataCadastro; }
    public StatusUsuario getStatus() { return status; }
    public boolean isAtivo() { return status == StatusUsuario.ATIVO; }
    public boolean podeRealizarEmprestimo() { return isAtivo(); }

    public static int idade(LocalDate dataNascimento) {
        Objects.requireNonNull(dataNascimento, "A data de nascimento não pode ser nula");
        return Period.between(dataNascimento, LocalDate.now()).getYears();
    }
    public static boolean idadeIgualOuMaiorQue(LocalDate dataNascimento, int idade) {
        return idade(dataNascimento) >= idade;
    }
    public int getIdade() {
        if (dataNascimento == null) throw new IllegalStateException("Data de nascimento não informada");
        return idade(dataNascimento);
    }
    public boolean isMaiorIdade() { return dataNascimento != null && idadeIgualOuMaiorQue(dataNascimento, 18); }

    public void avaliarComoComodante(int nota) { avaliacao.avaliarComoComodante(nota); }
    public long getQuantidadeAvaliacoesComodante() { return avaliacao.getQuantidadeAvaliacoesComodante(); }
    public double getNotaAvaliacaoComodante() { return avaliacao.getMediaAvaliacaoComodante(); }
    public void avaliarComoComodatario(int nota) { avaliacao.avaliarComoComodatario(nota); }
    public long getQuantidadeAvaliacoesComodatario() { return avaliacao.getQuantidadeAvaliacoesComodatario(); }
    public double getNotaAvaliacaoComodatario() { return avaliacao.getMediaAvaliacaoComodatario(); }

    public void ativar() { status = StatusUsuario.ATIVO; }
    public void inativar() { status = StatusUsuario.INATIVO; }
    public void bloquear() { status = StatusUsuario.BLOQUEADO; }

    /** Criação alinhada ao cadastro definido no README. */
    public static Usuario create(String nome, String email, String telefone) {
        return new Usuario(UUID.randomUUID(), nome, null, email, telefone, null,
                AvaliacaoMediaUsuario.create(), StatusUsuario.ATIVO, Instant.now());
    }

    /** Sobrecarga legada preservada para perfis que ainda informam usuário e nascimento. */
    public static Usuario create(String nome, String usuario, String email, String telefone, LocalDate dataNascimento) {
        return new Usuario(UUID.randomUUID(), nome, usuario, email, telefone, dataNascimento,
                AvaliacaoMediaUsuario.create(), StatusUsuario.ATIVO, Instant.now());
    }

    public static Usuario reconstitute(UUID id, String nome, String email, String telefone,
                                       StatusUsuario status, Instant dataCadastro) {
        return new Usuario(id, nome, null, email, telefone, null,
                AvaliacaoMediaUsuario.create(), status, dataCadastro);
    }

    public static Usuario reconstitute(UUID id, String nome, String usuario, String email, String telefone,
                                       LocalDate dataNascimento, AvaliacaoMediaUsuario avaliacao,
                                       StatusUsuario status, Instant dataCadastro) {
        return new Usuario(id, nome, usuario, email, telefone, dataNascimento, avaliacao, status, dataCadastro);
    }
}
