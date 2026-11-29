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
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("nome"));
    }

    @Override
    protected Map<String, Object> entityToMap(Jogo entity) {
        return Map.ofEntries(
                Map.entry("nome", entity.getNome()),
                Map.entry("editora", entity.getEditora()),
                Map.entry("anoLancamento", entity.getAnoLancamento().getValue()),
                Map.entry("minimoJogadores", entity.getMinimoJogadores()),
                Map.entry("maximoJogadores", entity.getMaximoJogadores()),
                Map.entry("idadeMinima", entity.getIdadeMinimaRecomendada()),
                Map.entry("idadeMaxima", entity.getIdadeMaximaRecomendada()),
                Map.entry("duracaoMinima", entity.getTempoMinimoEstimado().toMinutes()),
                Map.entry("duracaoMaxima", entity.getTempoMaximoEstimado().toMinutes()),
                Map.entry("categorias", entity.getCategorias().stream()
                        .map(c -> db.collection(CategoriaFirestoreMapRepository.COLLECTION_PATH).document(c.getTag()))
                        .toList()),
                Map.entry("descricao", entity.getDescricao()),
                Map.entry("ativo", entity.isAtivo())
        );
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
                            .nomeEditoraLancamento(requiredString(doc, "nome"),
                                    optionalString(doc, "editora"),
                                    requiredInt(doc, "anoLancamento"))
                            .numeroJogadores(requiredInt(doc, "minimoJogadores"),
                                    requiredInt(doc, "maximoJogadores"))
                            .faixaEtaria(requiredInt(doc, "idadeMinima"),
                                    requiredInt(doc, "idadeMaxima"))
                            .duracaoPartida(requiredInt(doc, "duracaoMinima"),
                                    requiredInt(doc, "duracaoMaxima"))
                            .categorias(categorias)
                            .descricao(optionalString(doc, "descricao"))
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
        return queryPage(collection.whereEqualTo("nome", nome), pageSize, afterTag);
    }

    @Override
    public CompletableFuture<Page<Jogo, UUID>> listarPorCategoria(String categoriaId, int pageSize, UUID afterId) {
        Objects.requireNonNull(categoriaId, "ID da categoria não pode ser nulo");
        DocumentReference reference = db.collection(CategoriaFirestoreMapRepository.COLLECTION_PATH)
                .document(categoriaId);
        return queryPage(collection.whereEqualTo("categorias", reference), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Jogo, UUID>> listarPorAtivo(boolean ativo, int pageSize, UUID afterId) {
        return queryPage(collection.whereEqualTo("ativo", ativo), pageSize, afterId);
    }
}
