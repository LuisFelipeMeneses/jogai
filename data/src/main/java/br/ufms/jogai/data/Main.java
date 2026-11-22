package br.ufms.jogai.data;

import br.ufms.jogai.data.repository.CategoriaFirestoreMapRepository;
import br.ufms.jogai.data.repository.CategoriaFirestorePojoRepository;
import br.ufms.jogai.data.repository.EmprestimoFirestoreMapRepository;
import br.ufms.jogai.data.repository.EmprestimoFirestorePojoRepository;
import br.ufms.jogai.data.repository.ExemplarFirestoreMapRepository;
import br.ufms.jogai.data.repository.ExemplarFirestorePojoRepository;
import br.ufms.jogai.data.repository.ItemEmprestimoFirestoreMapRepository;
import br.ufms.jogai.data.repository.ItemEmprestimoFirestorePojoRepository;
import br.ufms.jogai.data.repository.JogoFirestoreMapRepository;
import br.ufms.jogai.data.repository.JogoFirestorePojoRepository;
import br.ufms.jogai.data.repository.UsuarioFirestoreMapRepository;
import br.ufms.jogai.data.repository.UsuarioFirestorePojoRepository;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.jogo.Jogo;
import br.ufms.jogai.domain.jogo.JogoInfo;
import br.ufms.jogai.domain.usuario.Usuario;
import br.ufms.jogai.domain.usuario.UsuarioInfo;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {
        executar("Smoke test dos repositories", Main::executarSmokeTest);
        System.out.println("\nTestes concluídos.");
    }

    private static void executarSmokeTest() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);

        var categoriaMap = new CategoriaFirestoreMapRepository();
        var categoriaPojo = new CategoriaFirestorePojoRepository();
        var categoria = CategoriaJogo.create("Teste " + sufixo, "Categoria de teste");
        categoriaMap.create(categoria).get();
        categoriaPojo.save(categoria).get();
        categoriaMap.buscarPorNome(categoria.getNome()).get();
        categoriaPojo.buscarPorNome(categoria.getNome()).get();
        categoriaMap.listarPorNome(categoria.getNome()).get();
        categoriaPojo.listarPorNome(categoria.getNome()).get();
        categoriaMap.get(categoria.getId()).get();
        categoriaPojo.get(categoria.getId()).get();

        var usuarioMap = new UsuarioFirestoreMapRepository();
        var usuarioPojo = new UsuarioFirestorePojoRepository();
        var proprietario = Usuario.create(
                "Proprietario Teste", "dono" + sufixo,
                sufixo + "@example.com", "67999999999",
                LocalDate.of(1988, 12, 8)
        );
        var tomador = Usuario.create(
                "Tomador Teste", "tomador" + sufixo,
                "t" + sufixo + "@example.com", "67999888776",
                LocalDate.of(1990, 5, 10)
        );
        usuarioMap.create(proprietario).get();
        usuarioPojo.save(proprietario).get();
        usuarioPojo.create(tomador).get();
        usuarioMap.save(tomador).get();
        usuarioMap.buscarPorUsuario(proprietario.getUsuario()).get();
        usuarioPojo.buscarPorUsuario(proprietario.getUsuario()).get();
        usuarioMap.buscarPorEmail(proprietario.getEmail()).get();
        usuarioPojo.buscarPorEmail(proprietario.getEmail()).get();
        usuarioMap.buscarPorTelefone(proprietario.getTelefone()).get();
        usuarioPojo.buscarPorTelefone(proprietario.getTelefone()).get();
        usuarioMap.listarPorNome("Proprietario").get();
        usuarioPojo.listarPorNome("Proprietario").get();
        usuarioMap.listarPorStatus(proprietario.getStatus()).get();
        usuarioPojo.listarPorStatus(proprietario.getStatus()).get();
        usuarioMap.get(proprietario.getId()).get();
        usuarioPojo.get(proprietario.getId()).get();

        var jogo = Jogo.create()
                .nomeEditoraLancamento("Jogo " + sufixo, "Editora " + sufixo, 2020)
                .numeroJogadores(2, 4)
                .faixaEtaria(10, 18)
                .duracaoPartida(30, 90)
                .categorias(categoria)
                .descricao("Jogo usado no smoke test")
                .build();
        var jogoMap = new JogoFirestoreMapRepository();
        var jogoPojo = new JogoFirestorePojoRepository();
        jogoMap.create(jogo).get();
        jogoPojo.save(jogo).get();
        jogoMap.buscarPorNome(jogo.getNome()).get();
        jogoPojo.buscarPorNome(jogo.getNome()).get();
        jogoMap.listarPorNome("Jogo").get();
        jogoPojo.listarPorNome("Jogo").get();
        jogoMap.get(jogo.getId()).get();
        jogoPojo.get(jogo.getId()).get();

        var exemplar = Exemplar.create(
                new JogoInfo(jogo),
                new UsuarioInfo(proprietario),
                EstadoConservacao.BOM,
                "Exemplar do smoke test"
        );
        var exemplarMap = new ExemplarFirestoreMapRepository();
        var exemplarPojo = new ExemplarFirestorePojoRepository();
        exemplarMap.create(exemplar).get();
        exemplarPojo.save(exemplar).get();
        exemplarMap.buscarPorNome(jogo.getNome()).get();
        exemplarPojo.buscarPorNome(jogo.getNome()).get();
        exemplarMap.listarPorProprietario(proprietario.getId().toString()).get();
        exemplarPojo.listarPorProprietario(proprietario.getId().toString()).get();
        exemplarMap.get(exemplar.getId()).get();
        exemplarPojo.get(exemplar.getId()).get();

        var emprestimo = Emprestimo.create(
                new UsuarioInfo(proprietario),
                new UsuarioInfo(tomador),
                LocalDate.now().plusDays(7)
        );
        emprestimo.adicionarItem(exemplar, "Jogo completo");
        ItemEmprestimo item = emprestimo.getItens().iterator().next();
        var itemMap = new ItemEmprestimoFirestoreMapRepository();
        var itemPojo = new ItemEmprestimoFirestorePojoRepository();
        itemMap.create(item).get();
        itemPojo.save(item).get();
        var emprestimoMap = new EmprestimoFirestoreMapRepository();
        var emprestimoPojo = new EmprestimoFirestorePojoRepository();
        emprestimoMap.create(emprestimo).get();
        emprestimoPojo.save(emprestimo).get();
        emprestimoMap.buscarPorStatus(StatusEmprestimo.ATIVO).get();
        emprestimoPojo.buscarPorStatus(StatusEmprestimo.ATIVO).get();
        emprestimoMap.listarPorStatus(StatusEmprestimo.ATIVO).get();
        emprestimoPojo.listarPorStatus(StatusEmprestimo.ATIVO).get();
        emprestimoMap.listarPorTomador(tomador.getId()).get();
        emprestimoPojo.listarPorTomador(tomador.getId()).get();
        emprestimoMap.listarPorProprietario(proprietario.getId()).get();
        emprestimoPojo.listarPorProprietario(proprietario.getId()).get();
        emprestimoMap.listarAtrasados(LocalDate.now()).get();
        emprestimoPojo.listarAtrasados(LocalDate.now()).get();
        emprestimoMap.get(emprestimo.getId()).get();
        emprestimoPojo.get(emprestimo.getId()).get();

        itemMap.buscarPorExemplar(exemplar.getId()).get();
        itemPojo.buscarPorExemplar(exemplar.getId()).get();
        itemMap.listarPorEmprestimo(emprestimo.getId()).get();
        itemPojo.listarPorEmprestimo(emprestimo.getId()).get();
        itemMap.get(item.getId()).get();
        itemPojo.get(item.getId()).get();

        System.out.println("Map e Pojo: documentos criados e persistidos no Firebase.");
    }

    private static void executar(String nome, Teste teste) {
        System.out.println("\n=== " + nome + " ===");
        try {
            teste.executar();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.err.println("Operação interrompida.");
        } catch (Exception exception) {
            Throwable causa = exception.getCause() == null ? exception : exception.getCause();
            System.err.println("Falha: " + causa.getMessage());
            causa.printStackTrace(System.err);
        }
    }

    @FunctionalInterface
    private interface Teste {
        void executar() throws Exception;
    }
}
