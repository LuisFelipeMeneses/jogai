package br.ufms.jogai.domain.usuario;

/** Indica conflito de identificador ou de um campo único no cadastro de usuário. */
public class UsuarioDuplicadoException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String campo;

    public UsuarioDuplicadoException(String campo) {
        super("Já existe um usuário utilizando o valor informado para: " + campo);
        this.campo = java.util.Objects.requireNonNull(campo, "Campo em conflito obrigatório");
    }

    public String getCampo() {
        return campo;
    }
}
