
package br.ufms.jogai.domain;

import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.Jogo;
import br.ufms.jogai.domain.usuario.StatusUsuario;
import br.ufms.jogai.domain.usuario.Usuario;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {
        testarCategoria();
        testarJogo();
        testarUsuario();

        System.out.println("\nTodos os testes foram executados.");
    }

    private static void testarCategoria() {
        System.out.println("\n========== CATEGORIA ==========");

        var categoria = CategoriaJogo.create(
                "Estratégia",
                "Jogos que exigem planejamento e tomada de decisões."
        );

        imprimir("Criada", categoria);

        var reconstituida = CategoriaJogo.reconstitute(
                categoria.getTag(),
                categoria.getNome(),
                categoria.getDescricao()
        );

        imprimir("Reconstituída", reconstituida);
    }

    private static void testarJogo() {
        System.out.println("\n========== JOGO ==========");

        var estrategia = CategoriaJogo.create(
                "Estratégia",
                "Jogos que exigem planejamento."
        );

        var tabuleiro = CategoriaJogo.create(
                "Tabuleiro",
                "Jogos que utilizam tabuleiro."
        );

        // Criação usando create() e build()
        var jogo = Jogo.create()
                .nomeEditoraLancamento("Banco Imobiliário", "Estrella", 1990)
                .numeroJogadores(2, 6)
                .faixaEtaria(8, null)
                .duracaoPartida(60, 120)
                .categorias(estrategia, tabuleiro)
                .descricao("Jogo de negociação e administração de propriedades.")
                .build();

        imprimir("Criado com build()", jogo);

        // Criação usando create() do Builder
        var outroJogo = Jogo.builder()
                .nomeEditoraLancamento("Catan", "Kosmos", 1995)
                .numeroJogadores(3, 4)
                .faixaEtaria(10, null)
                .duracaoPartida(60, 90)
                .categorias(estrategia)
                .descricao("Jogo de estratégia e desenvolvimento de territórios.")
                .create();

        imprimir("Criado com Builder.create()", outroJogo);

        // Reconstituição usando os dados existentes
        var reconstituido = Jogo.reconstitute(
                        jogo.getId(),
                        jogo.getDataCadastro(),
                        jogo.isAtivo()
                )
                .nomeEditoraLancamento(jogo.getNome(), jogo.getEditora(), jogo.getAnoLancamento().getValue())
                .numeroJogadores(jogo.getMinimoJogadores(), jogo.getMaximoJogadores())
                .faixaEtaria(
                        jogo.getIdadeMinimaRecomendada(),
                        jogo.getIdadeMaximaRecomendada()
                )
                .duracaoPartida(
                        (int) jogo.getTempoMinimoEstimado().toMinutes(),
                        (int) jogo.getTempoMaximoEstimado().toMinutes()
                )
                .categorias(jogo.getCategorias())
                .descricao(jogo.getDescricao())
                .build();

        imprimir("Reconstituído", reconstituido);

        // Operações da entidade
        jogo.inativar();
        imprimir("Após inativar", jogo);

        jogo.ativar();
        jogo.adicionarCategoria(
                CategoriaJogo.create("Familiar", "Jogos para toda a família.")
        );
        imprimir("Após ativar e adicionar categoria", jogo);

        jogo.removerCategoria(tabuleiro);
        imprimir("Após remover categoria", jogo);
    }

    private static void testarUsuario() {
        System.out.println("\n========== USUÁRIO ==========");

        // Criação com os dados básicos
        var usuario = Usuario.create(
                "João da Silva",
                "joao@example.com",
                "67999999999"
        );

        imprimir("Criado", usuario);

        // Criação usando a sobrecarga legada
        var usuarioLegado = Usuario.create(
                "Maria da Silva",
                "mariasilva",
                "maria@example.com",
                "67988888888",
                LocalDate.of(1995, 5, 10)
        );

        imprimir("Criado com dados adicionais", usuarioLegado);

        // Reconstituição
        var reconstituido = Usuario.reconstitute(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getStatus(),
                usuario.getDataCadastro()
        );

        imprimir("Reconstituído", reconstituido);

        // Operações da entidade
        usuario.inativar();
        imprimir("Após inativar", usuario);

        usuario.ativar();
        imprimir("Após ativar", usuario);

        usuario.bloquear();
        imprimir("Após bloquear", usuario);

        System.out.println("Pode realizar empréstimo: "
                + usuario.podeRealizarEmprestimo());
    }

    private static void imprimir(String titulo, Object objeto) {
        System.out.println(titulo + ": " + objeto);
    }
}
