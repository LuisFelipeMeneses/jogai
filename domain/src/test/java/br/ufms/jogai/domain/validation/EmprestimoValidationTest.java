package br.ufms.jogai.domain.validation;

import br.ufms.jogai.domain.emprestimo.*;
import br.ufms.jogai.domain.jogo.*;
import br.ufms.jogai.domain.reserva.Reserva;
import br.ufms.jogai.domain.usuario.Usuario;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmprestimoValidationTest {

    private record Contexto(Usuario proprietario, Usuario tomador, Exemplar exemplar,
                            SolicitacaoEmprestimo solicitacao) { }

    private Contexto contexto() {
        Usuario proprietario = Usuario.create("Maria Silva", "maria@example.com", "67999991234");
        Usuario tomador = Usuario.create("Joao Souza", "joao@example.com", "67999991235");
        CategoriaJogo categoria = CategoriaJogo.create("Estrategia", null);
        Jogo jogo = Jogo.create().nomeEditora("Catan", "Devir")
                .numeroJogadores(2, 4).faixaEtaria(10, 18).duracaoPartida(60, 120)
                .categorias(categoria).descricao("Jogo de estratégia").build();
        Exemplar exemplar = Exemplar.create("CAT-001", new JogoInfo(jogo),
                new UsuarioInfo(proprietario), EstadoConservacao.BOM, null);
        SolicitacaoEmprestimo solicitacao = SolicitacaoEmprestimo.create(
                tomador.getId(), proprietario.getId(), List.of(exemplar.getId()));
        return new Contexto(proprietario, tomador, exemplar, solicitacao);
    }

    @Test
    void somenteSolicitacaoAceitaPodeOriginarEmprestimo() {
        Contexto c = contexto();
        assertThrows(IllegalStateException.class, () -> Emprestimo.create(c.solicitacao(),
                new UsuarioInfo(c.proprietario()), new UsuarioInfo(c.tomador()), List.of(c.exemplar()), null));

        c.solicitacao().aceitar(c.proprietario().getId(), Instant.now());
        Emprestimo emprestimo = Emprestimo.create(c.solicitacao(), new UsuarioInfo(c.proprietario()),
                new UsuarioInfo(c.tomador()), List.of(c.exemplar()), null);
        assertEquals(StatusEmprestimo.AGUARDANDO_ENTREGA, emprestimo.getStatus());
        assertNull(emprestimo.getDataEmprestimo());
        assertNull(emprestimo.getDataPrevistaDevolucao());
        assertTrue(c.exemplar().isDisponivel());
    }

    @Test
    void prazoComecaNaConfirmacaoDaEntregaEExemplarPassaAEmUso() {
        Contexto c = contexto();
        Instant aceite = Instant.now();
        c.solicitacao().aceitar(c.proprietario().getId(), aceite);
        Emprestimo emprestimo = Emprestimo.create(c.solicitacao(), new UsuarioInfo(c.proprietario()),
                new UsuarioInfo(c.tomador()), List.of(c.exemplar()), null);

        Instant entrega = aceite.plusSeconds(30);
        emprestimo.confirmarEntrega(entrega);

        assertEquals(StatusEmprestimo.ATIVO, emprestimo.getStatus());
        assertEquals(entrega, emprestimo.getDataEmprestimo());
        assertEquals(entrega.plusSeconds(7 * 24 * 60 * 60), emprestimo.getDataPrevistaDevolucao());
        assertEquals(StatusExemplar.EMPRESTADO, c.exemplar().getStatus());
    }

    @Test
    void devolucaoParcialNaoFinalizaEmprestimoERegistraCondicaoAtual() {
        Contexto c = contexto();
        c.solicitacao().aceitar(c.proprietario().getId(), Instant.now());
        Emprestimo emprestimo = Emprestimo.create(c.solicitacao(), new UsuarioInfo(c.proprietario()),
                new UsuarioInfo(c.tomador()), List.of(c.exemplar()), null);
        Instant entrega = Instant.now().plusSeconds(1);
        emprestimo.confirmarEntrega(entrega);
        ItemEmprestimo item = emprestimo.getItens().getFirst();

        emprestimo.registrarDevolucaoItem(item.getId(), entrega.plusSeconds(60),
                EstadoConservacao.DANIFICADO, List.of(), "Duas peças ausentes");

        assertTrue(item.isDevolvido());
        assertEquals(EstadoConservacao.BOM, item.getEstadoNaEntrega());
        assertEquals(EstadoConservacao.DANIFICADO, item.getEstadoNaDevolucao().orElseThrow());
        assertEquals(StatusExemplar.MANUTENCAO, c.exemplar().getStatus());
        assertNotEquals(StatusEmprestimo.FINALIZADO, emprestimo.getStatus());
    }

    @Test
    void ocorrenciaPrecisaSerResolvidaAntesDaFinalizacaoEPermiteAvaliacaoDepois() {
        Contexto c = contexto();
        c.solicitacao().aceitar(c.proprietario().getId(), Instant.now());
        Emprestimo emprestimo = Emprestimo.create(c.solicitacao(), new UsuarioInfo(c.proprietario()),
                new UsuarioInfo(c.tomador()), List.of(c.exemplar()), null);
        Instant entrega = Instant.now().plusSeconds(1);
        emprestimo.confirmarEntrega(entrega);
        ItemEmprestimo item = emprestimo.getItens().getFirst();
        Instant recebimento = entrega.plusSeconds(60);
        emprestimo.registrarDevolucaoItem(item.getId(), recebimento,
                EstadoConservacao.DANIFICADO, List.of(), "Dano constatado");
        Devolucao devolucao = Devolucao.create(emprestimo.getId(), c.proprietario().getId(), List.of(item.getId()));
        ProblemaDevolucao problema = ProblemaDevolucao.create(item.getId(), devolucao.getId(),
                c.proprietario().getId(), TipoProblemaDevolucao.PECA_FALTANTE,
                item.calcularComponentesFaltantes(), "Peça ausente");

        assertThrows(IllegalStateException.class, () -> emprestimo.finalizar(List.of(problema)));
        problema.responder(c.tomador().getId(), c.tomador().getId(), "Vou providenciar a reposição");
        problema.resolver("Reposição compatível entregue", recebimento.plusSeconds(3600));
        emprestimo.finalizar(List.of(problema));

        assertEquals(StatusEmprestimo.FINALIZADO, emprestimo.getStatus());
        assertEquals(emprestimo.getId(), AvaliacaoProprietario.create(emprestimo, 5, null).getEmprestimoId());
        assertEquals(emprestimo.getId(), AvaliacaoTomador.create(emprestimo, 5, "Tudo resolvido").getEmprestimoId());
    }

    @Test
    void reservaExpiraOfertaAoCompletarQuarentaEOitoHoras() {
        Reserva reserva = Reserva.create(java.util.UUID.randomUUID(), java.util.UUID.randomUUID());
        Instant oferta = reserva.getDataReserva().plusSeconds(1);
        reserva.oferecerExemplar(java.util.UUID.randomUUID(), oferta);
        assertEquals(oferta.plus(Reserva.PRAZO_OFERTA), reserva.getDataExpiracaoOferta().orElseThrow());
        assertThrows(IllegalStateException.class,
                () -> reserva.aceitarOferta(java.util.UUID.randomUUID(), oferta.plus(Reserva.PRAZO_OFERTA)));
        reserva.expirarOferta(oferta.plus(Reserva.PRAZO_OFERTA));
        assertEquals(StatusReserva.EXPIRADA, reserva.getStatus());
    }
}
