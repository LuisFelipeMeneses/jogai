package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.Jogo;
import br.ufms.jogai.domain.jogo.JogoRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Map-based Firestore persistence for games. Category IDs are resolved asynchronously on reads.
 */
public class JogoFirestoreMapRepository extends FirestoreMapRepository<Jogo, UUID>
        implements JogoRepository {

    public static final String COLLECTION_PATH = "jogos";

    public JogoFirestoreMapRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public JogoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }

    @Override
    protected Map<String, Object> entityToMap(Jogo entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("nome", entity.getNome());
        data.put("editora", entity.getEditora());
        data.put("anoLancamento", entity.getAnoLancamento() == null ? null : entity.getAnoLancamento().getValue());
        data.put("minimoJogadores", entity.getMinimoJogadores());
        data.put("maximoJogadores", entity.getMaximoJogadores());
        data.put("idadeMinima", entity.getIdadeMinimaRecomendada());
        data.put("idadeMaxima", entity.getIdadeMaximaRecomendada());
        data.put("duracaoMinima", entity.getTempoMinimoEstimado().toMinutes());
        data.put("duracaoMaxima", entity.getTempoMaximoEstimado().toMinutes());
        data.put("categorias", entity.getCategorias().stream().map(CategoriaJogo::getTag).toList());
        data.put("descricao", entity.getDescricao());
        data.put("dataCadastro", toTimestamp(entity.getDataCadastro()));
        data.put("ativo", entity.isAtivo());
        return data;
    }

    @Override
    protected CompletableFuture<Jogo> documentToEntity(DocumentSnapshot doc) {
        var categoriaRepository = new CategoriaFirestoreMapRepository(db);

        return categoriaRepository.getAllByReferences(categoryReferences(doc))
                .thenApply(resultado -> {
                    Set<CategoriaJogo> categorias = new LinkedHashSet<>(resultado);
                    return Jogo.reconstitute(
                                    requiredUUID(doc),
                                    requiredBoolean(doc, "ativo")
                            )
                            .dataCadastro(requiredInstant(doc, "dataCadastro"))
                            .nomeEditoraLancamento(requiredString(doc, "nome"),
                                    optionalString(doc, "editora"),
                                    optionalInt(doc, "anoLancamento"))
                            .numeroJogadores(requiredInt(doc, "minimoJogadores"),
                                    requiredInt(doc, "maximoJogadores"))
                            .faixaEtaria(requiredInt(doc, "idadeMinima"),
                                    optionalInt(doc, "idadeMaxima"))
                            .duracaoPartida(requiredInt(doc, "duracaoMinima"),
                                    requiredInt(doc, "duracaoMaxima"))
                            .categorias(categorias)
                            .descricao(requiredString(doc, "descricao"))
                            .build();
                });
    }

    private List<DocumentReference> categoryReferences(DocumentSnapshot doc) {
        Object value = doc.get("categorias");
        if (!(value instanceof List<?> categories)) {
            return List.of();
        }

        return categories.stream()
                .map(category -> {
                    if (category instanceof DocumentReference reference) {
                        return reference;
                    }
                    if (category instanceof String id) {
                        return db.collection(CategoriaFirestoreMapRepository.COLLECTION_PATH).document(id);
                    }
                    throw new IllegalStateException("Categoria possui tipo inválido: "
                            + category.getClass().getName());
                })
                .toList();
    }

    @Override
    public CompletableFuture<Optional<Jogo>> buscarPorNome(String nome) {
        return queryOne(collection.whereEqualTo("nome", nome));
    }

    @Override
    public CompletableFuture<Page<Jogo, UUID>> listarPorNome(String nome, int pageSize, UUID afterTag) {
        return queryPage(collection.whereGreaterThanOrEqualTo("nome", nome)
                .whereLessThanOrEqualTo("nome", nome + "\uf8ff").orderBy("nome"), pageSize, afterTag);
    }

    @Override
    public CompletableFuture<Page<Jogo, UUID>> listarPorCategoria(String categoriaId, int pageSize, UUID afterId) {
        Objects.requireNonNull(categoriaId, "ID da categoria não pode ser nulo");
        return queryPage(collection.whereArrayContains("categorias", categoriaId), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Jogo, UUID>> listarPorAtivo(boolean ativo, int pageSize, UUID afterId) {
        return queryPage(collection.whereEqualTo("ativo", ativo), pageSize, afterId);
    }
}
