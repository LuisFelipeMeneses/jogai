package br.ufms.jogai.data;

import br.ufms.jogai.data.repository.CategoriaFirestoreMapRepository;
import br.ufms.jogai.data.repository.CategoriaFirestorePojoRepository;
import br.ufms.jogai.data.repository.EmprestimoFirestoreMapRepository;
import br.ufms.jogai.data.repository.SolicitacaoEmprestimoFirestoreMapRepository;
import br.ufms.jogai.data.repository.SolicitacaoEmprestimoFirestorePojoRepository;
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
import br.ufms.jogai.domain.emprestimo.SolicitacaoEmprestimo;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.jogo.Jogo;
import br.ufms.jogai.domain.jogo.JogoInfo;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.Usuario;
import br.ufms.jogai.domain.usuario.UsuarioInfo;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public class Main {

    public static void main(String[] args) throws Exception {
        criarDados();
        buscarDados();
    }

    public static void criarDados() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);

        var categoria = CategoriaJogo.create("Teste " + sufixo, "Categoria de teste");
        imprimir("Categoria criada (Map)", new CategoriaFirestoreMapRepository().create(categoria).get());
        imprimir("Categoria criada (POJO)", new CategoriaFirestorePojoRepository().save(categoria).get());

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
        imprimir("Proprietário criado (Map)", new UsuarioFirestoreMapRepository().create(proprietario).get());
        imprimir("Proprietário salvo (POJO)", new UsuarioFirestorePojoRepository().save(proprietario).get());
        imprimir("Tomador criado (POJO)", new UsuarioFirestorePojoRepository().create(tomador).get());
        imprimir("Tomador salvo (Map)", new UsuarioFirestoreMapRepository().save(tomador).get());

        var jogo = Jogo.create()
                .nomeEditoraLancamento("Jogo " + sufixo, "Editora " + sufixo, 2020)
                .numeroJogadores(2, 4)
                .faixaEtaria(10, 18)
                .duracaoPartida(30, 90)
                .categorias(categoria)
                .descricao("Jogo usado no smoke test")
                .build();
        imprimir("Jogo criado (Map)", new JogoFirestoreMapRepository().create(jogo).get());
        imprimir("Jogo salvo (POJO)", new JogoFirestorePojoRepository().save(jogo).get());

        var exemplar = Exemplar.create(
                new JogoInfo(jogo),
                new UsuarioInfo(proprietario),
                EstadoConservacao.BOM,
                "Exemplar do smoke test"
        );
        imprimir("Exemplar criado (Map)", new ExemplarFirestoreMapRepository().create(exemplar).get());
        imprimir("Exemplar salvo (POJO)", new ExemplarFirestorePojoRepository().save(exemplar).get());

        var solicitacao = SolicitacaoEmprestimo.create(
                tomador.getId(), proprietario.getId(), java.util.List.of(exemplar.getId()));
        var solicitacaoMap = new SolicitacaoEmprestimoFirestoreMapRepository();
        var solicitacaoPojo = new SolicitacaoEmprestimoFirestorePojoRepository();
        imprimir("Solicitação criada (Map)", solicitacaoMap.create(solicitacao).get());
        imprimir("Solicitação salva (POJO)", solicitacaoPojo.save(solicitacao).get());

        solicitacao.aceitar(proprietario.getId(), Instant.now());
        var emprestimo = Emprestimo.create(solicitacao,
                new UsuarioInfo(proprietario), new UsuarioInfo(tomador),
                java.util.List.of(exemplar), "Jogo completo");
        solicitacao.vincularEmprestimo(emprestimo.getId());
        imprimir("Solicitação atualizada (Map)", solicitacaoMap.save(solicitacao).get());
        imprimir("Solicitação atualizada (POJO)", solicitacaoPojo.save(solicitacao).get());
        emprestimo.confirmarEntrega(Instant.now());
        new ExemplarFirestoreMapRepository().save(exemplar).get();
        ItemEmprestimo item = emprestimo.getItens().iterator().next();
        imprimir("Item criado (Map)", new ItemEmprestimoFirestoreMapRepository().create(item).get());
        imprimir("Item salvo (POJO)", new ItemEmprestimoFirestorePojoRepository().save(item).get());
        imprimir("Empréstimo criado (Map)", new EmprestimoFirestoreMapRepository().create(emprestimo).get());
        imprimir("Empréstimo salvo (POJO)", new EmprestimoFirestorePojoRepository().save(emprestimo).get());
    }

    public static void buscarDados() throws Exception {
        var categoriaMap = new CategoriaFirestoreMapRepository();
        var categoriaPojo = new CategoriaFirestorePojoRepository();
        var usuarioMap = new UsuarioFirestoreMapRepository();
        var usuarioPojo = new UsuarioFirestorePojoRepository();
        var jogoMap = new JogoFirestoreMapRepository();
        var jogoPojo = new JogoFirestorePojoRepository();
        var exemplarMap = new ExemplarFirestoreMapRepository();
        var exemplarPojo = new ExemplarFirestorePojoRepository();
        var emprestimoMap = new EmprestimoFirestoreMapRepository();
        var emprestimoPojo = new EmprestimoFirestorePojoRepository();
        var itemMap = new ItemEmprestimoFirestoreMapRepository();
        var itemPojo = new ItemEmprestimoFirestorePojoRepository();

        Collection<CategoriaJogo> categorias = categoriaMap.getAll().get();
        Collection<Usuario> usuarios = usuarioMap.getAll().get();
        Collection<Jogo> jogos = jogoMap.getAll().get();
        Collection<Exemplar> exemplares = exemplarMap.getAll().get();
        Collection<Emprestimo> emprestimos = emprestimoMap.getAll().get();
        Collection<ItemEmprestimo> itens = itemMap.getAll().get();
        imprimir("Todas as categorias (Map)", categorias);
        imprimir("Todos os usuários (Map)", usuarios);
        imprimir("Todos os jogos (Map)", jogos);
        imprimir("Todos os exemplares (Map)", exemplares);
        imprimir("Todos os empréstimos (Map)", emprestimos);
        imprimir("Todos os itens (Map)", itens);
        var categoria = categorias.iterator().next();
        var usuario = usuarios.iterator().next();
        var jogo = jogos.iterator().next();
        var exemplar = exemplares.iterator().next();
        var emprestimo = emprestimos.iterator().next();
        var item = itens.iterator().next();

        imprimir("Categoria por ID (Map)", categoriaMap.get(categoria.getId()).get());
        imprimir("Categoria por ID (POJO)", categoriaPojo.get(categoria.getId()).get());
        imprimir("Categoria por nome (Map)", categoriaMap.buscarPorNome(categoria.getNome()).get());
        imprimir("Categoria por nome (POJO)", categoriaPojo.buscarPorNome(categoria.getNome()).get());
        imprimir("Categorias por nome (Map)", categoriaMap.listarPorNome(categoria.getNome()).get());
        imprimir("Categorias por nome (POJO)", categoriaPojo.listarPorNome(categoria.getNome()).get());

        imprimir("Usuário por ID (Map)", usuarioMap.get(usuario.getId()).get());
        imprimir("Usuário por ID (POJO)", usuarioPojo.get(usuario.getId()).get());
        imprimir("Usuário por nome de usuário (Map)", usuarioMap.buscarPorUsuario(usuario.getUsuario()).get());
        imprimir("Usuário por nome de usuário (POJO)", usuarioPojo.buscarPorUsuario(usuario.getUsuario()).get());
        imprimir("Usuário por email (Map)", usuarioMap.buscarPorEmail(usuario.getEmail()).get());
        imprimir("Usuário por email (POJO)", usuarioPojo.buscarPorEmail(usuario.getEmail()).get());
        imprimir("Usuário por telefone (Map)", usuarioMap.buscarPorTelefone(usuario.getTelefone()).get());
        imprimir("Usuário por telefone (POJO)", usuarioPojo.buscarPorTelefone(usuario.getTelefone()).get());
        imprimir("Usuários por nome (Map)", usuarioMap.listarPorNome(usuario.getNome()).get());
        imprimir("Usuários por nome (POJO)", usuarioPojo.listarPorNome(usuario.getNome()).get());
        imprimir("Usuários por status (Map)", usuarioMap.listarPorStatus(usuario.getStatus()).get());
        imprimir("Usuários por status (POJO)", usuarioPojo.listarPorStatus(usuario.getStatus()).get());

        imprimir("Jogo por ID (Map)", jogoMap.get(jogo.getId()).get());
        imprimir("Jogo por ID (POJO)", jogoPojo.get(jogo.getId()).get());
        imprimir("Jogo por nome (Map)", jogoMap.buscarPorNome(jogo.getNome()).get());
        imprimir("Jogo por nome (POJO)", jogoPojo.buscarPorNome(jogo.getNome()).get());
        imprimir("Jogos por nome (Map)", jogoMap.listarPorNome(jogo.getNome()).get());
        imprimir("Jogos por nome (POJO)", jogoPojo.listarPorNome(jogo.getNome()).get());
        imprimir("Jogos por categoria (Map)", jogoMap.listarPorCategoria(categoria.getId()).get());
        imprimir("Jogos por categoria (POJO)", jogoPojo.listarPorCategoria(categoria.getId()).get());
        imprimir("Jogos por ativo (Map)", jogoMap.listarPorAtivo(jogo.isAtivo()).get());
        imprimir("Jogos por ativo (POJO)", jogoPojo.listarPorAtivo(jogo.isAtivo()).get());

        imprimir("Exemplar por ID (Map)", exemplarMap.get(exemplar.getId()).get());
        imprimir("Exemplar por ID (POJO)", exemplarPojo.get(exemplar.getId()).get());
        imprimir("Exemplar por nome (Map)", exemplarMap.buscarPorCodigo(exemplar.getCodigo()).get());
        imprimir("Exemplar por nome (POJO)", exemplarPojo.buscarPorCodigo(exemplar.getCodigo()).get());
        imprimir("Exemplares por nome (Map)", exemplarMap.listarPorCodigo(exemplar.getCodigo()).get());
        imprimir("Exemplares por nome (POJO)", exemplarPojo.listarPorCodigo(exemplar.getCodigo()).get());
        imprimir("Exemplares por proprietário (Map)",
                exemplarMap.listarPorProprietario(exemplar.getProprietarioInfo().id()).get());
        imprimir("Exemplares por proprietário (POJO)",
                exemplarPojo.listarPorProprietario(exemplar.getProprietarioInfo().id()).get());
        imprimir("Exemplares por jogo (Map)", exemplarMap.listarPorJogo(exemplar.getJogoInfo().id()).get());
        imprimir("Exemplares por jogo (POJO)", exemplarPojo.listarPorJogo(exemplar.getJogoInfo().id()).get());
        imprimir("Exemplares por conservação (Map)",
                exemplarMap.listarPorEstadoConservacao(exemplar.getEstadoConservacao()).get());
        imprimir("Exemplares por conservação (POJO)",
                exemplarPojo.listarPorEstadoConservacao(exemplar.getEstadoConservacao()).get());

        imprimir("Empréstimo por ID (Map)", emprestimoMap.get(emprestimo.getId()).get());
        imprimir("Empréstimo por ID (POJO)", emprestimoPojo.get(emprestimo.getId()).get());
        imprimir("Empréstimo por status (Map)", emprestimoMap.buscarPorStatus(emprestimo.getStatus()).get());
        imprimir("Empréstimo por status (POJO)", emprestimoPojo.buscarPorStatus(emprestimo.getStatus()).get());
        imprimir("Empréstimos por status (Map)", emprestimoMap.listarPorStatus(emprestimo.getStatus()).get());
        imprimir("Empréstimos por status (POJO)", emprestimoPojo.listarPorStatus(emprestimo.getStatus()).get());
        imprimir("Empréstimos em andamento (Map)", emprestimoMap.listarEmAndamento().get());
        imprimir("Empréstimos em andamento (POJO)", emprestimoPojo.listarEmAndamento().get());
        imprimir("Empréstimos ativos (Map)", emprestimoMap.listarAtivos().get());
        imprimir("Empréstimos ativos (POJO)", emprestimoPojo.listarAtivos().get());
        imprimir("Empréstimos por tomador (Map)",
                emprestimoMap.listarPorTomador(emprestimo.getTomador().id()).get());
        imprimir("Empréstimos por tomador (POJO)",
                emprestimoPojo.listarPorTomador(emprestimo.getTomador().id()).get());
        imprimir("Empréstimos por proprietário (Map)",
                emprestimoMap.listarPorProprietario(emprestimo.getProprietario().id()).get());
        imprimir("Empréstimos por proprietário (POJO)",
                emprestimoPojo.listarPorProprietario(emprestimo.getProprietario().id()).get());

        Instant inicio = emprestimo.getDataEmprestimo().minusSeconds(1);
        Instant fim = Instant.now().plusSeconds(1);
        imprimir("Empréstimos no período (Map)", emprestimoMap.listarPorPeriodo(inicio, fim).get());
        imprimir("Empréstimos no período (POJO)", emprestimoPojo.listarPorPeriodo(inicio, fim).get());
        imprimir("Empréstimos do tomador no período (Map)",
                emprestimoMap.listarPorTomadorEPeriodo(
                        emprestimo.getTomador().id(), inicio, fim).get());
        imprimir("Empréstimos do tomador no período (POJO)",
                emprestimoPojo.listarPorTomadorEPeriodo(
                        emprestimo.getTomador().id(), inicio, fim).get());
        imprimir("Empréstimos do proprietário no período (Map)",
                emprestimoMap.listarPorProprietarioEPeriodo(
                        emprestimo.getProprietario().id(), inicio, fim).get());
        imprimir("Empréstimos do proprietário no período (POJO)",
                emprestimoPojo.listarPorProprietarioEPeriodo(
                        emprestimo.getProprietario().id(), inicio, fim).get());
        imprimir("Empréstimos atrasados por data (Map)", emprestimoMap.listarAtrasados(LocalDate.now()).get());
        imprimir("Empréstimos atrasados por data (POJO)", emprestimoPojo.listarAtrasados(LocalDate.now()).get());
        imprimir("Empréstimos atrasados por instante (Map)", emprestimoMap.listarAtrasados(Instant.now()).get());
        imprimir("Empréstimos atrasados por instante (POJO)", emprestimoPojo.listarAtrasados(Instant.now()).get());

        imprimir("Item por ID (Map)", itemMap.get(item.getId()).get());
        imprimir("Item por ID (POJO)", itemPojo.get(item.getId()).get());
        imprimir("Item por exemplar (Map)", itemMap.buscarPorExemplar(item.getExemplar().getId()).get());
        imprimir("Item por exemplar (POJO)", itemPojo.buscarPorExemplar(item.getExemplar().getId()).get());
        imprimir("Item pendente por exemplar (Map)",
                itemMap.buscarPendentePorExemplar(item.getExemplar().getId()).get());
        imprimir("Item pendente por exemplar (POJO)",
                itemPojo.buscarPendentePorExemplar(item.getExemplar().getId()).get());
        imprimir("Histórico por exemplar (Map)",
                itemMap.listarHistoricoPorExemplar(item.getExemplar().getId()).get());
        imprimir("Histórico por exemplar (POJO)",
                itemPojo.listarHistoricoPorExemplar(item.getExemplar().getId()).get());
        if (item.getEmprestimoId().isPresent()) {
            var emprestimoId = item.getEmprestimoId().orElseThrow();
            imprimir("Itens por empréstimo (Map)", itemMap.listarPorEmprestimo(emprestimoId).get());
            imprimir("Itens por empréstimo (POJO)", itemPojo.listarPorEmprestimo(emprestimoId).get());
        }
    }

    private static void imprimir(String titulo, Object resultado) {
        System.out.println(titulo + ": " + formatar(resultado));
    }

    private static String formatar(Object valor) {
        if (valor == null) return "null";
        if (valor instanceof Optional<?> optional) {
            return optional.map(Main::formatar).orElse("vazio");
        }
        if (valor instanceof Collection<?> collection) {
            return collection.stream().map(Main::formatar).toList().toString();
        }
        if (valor instanceof Page<?, ?> page) {
            return "Page{items=" + formatar(page.items())
                    + ", nextCursor=" + page.nextCursor() + "}";
        }
        if (valor instanceof CategoriaJogo categoria) {
            return "Categoria{id=" + categoria.getId() + ", nome='" + categoria.getNome()
                    + "', descricao='" + categoria.getDescricao() + "'}";
        }
        if (valor instanceof Usuario usuario) {
            return "Usuario{id=" + usuario.getId() + ", nome='" + usuario.getNome()
                    + "', usuario='" + usuario.getUsuario() + "', email='" + usuario.getEmail()
                    + "', telefone='" + usuario.getTelefone() + "', status=" + usuario.getStatus() + "}";
        }
        if (valor instanceof Jogo jogo) {
            return "Jogo{id=" + jogo.getId() + ", nome='" + jogo.getNome()
                    + "', editora='" + jogo.getEditora() + "', ano=" + jogo.getAnoLancamento()
                    + ", ativo=" + jogo.isAtivo() + "}";
        }
        if (valor instanceof Exemplar exemplar) {
            return "Exemplar{id=" + exemplar.getId() + ", jogo='" + exemplar.getJogoInfo().nome()
                    + "', proprietario='" + exemplar.getProprietarioInfo().nome()
                    + "', conservacao=" + exemplar.getEstadoConservacao()
                    + ", observacao='" + exemplar.getObservacao() + "'}";
        }
        if (valor instanceof Emprestimo emprestimo) {
            return "Emprestimo{id=" + emprestimo.getId()
                    + ", proprietario='" + emprestimo.getProprietario().nome()
                    + "', tomador='" + emprestimo.getTomador().nome()
                    + "', data=" + emprestimo.getDataEmprestimo()
                    + ", vencimento=" + emprestimo.getDataPrevistaDevolucao()
                    + ", status=" + emprestimo.getStatus()
                    + ", itens=" + emprestimo.getItens().stream().map(Main::formatar).toList() + "}";
        }
        if (valor instanceof ItemEmprestimo item) {
            return "ItemEmprestimo{id=" + item.getId()
                    + ", emprestimoId=" + item.getEmprestimoId()
                    + ", exemplarId=" + item.getExemplar().getId()
                    + ", componentesEntregues=" + item.getComponentesEntregues()
                    + ", pendente=" + item.isPendente() + "}";
        }
        return valor.toString();
    }
}
