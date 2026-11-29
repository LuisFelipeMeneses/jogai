package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.JogoDocument;
import br.ufms.jogai.domain.jogo.Jogo;
import br.ufms.jogai.domain.jogo.JogoRepository;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.Usuario;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.Set;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class JogoFirestorePojoRepository extends FirestorePojoRepository<Jogo, UUID, JogoDocument> implements JogoRepository {
    public static final String COLLECTION_PATH = "jogos";

    public JogoFirestorePojoRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public JogoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH),
                COLLECTION_PATH, JogoDocument.class, Set.of(), JogoDocument::new,
                document -> new CategoriaFirestorePojoRepository(firestore)
                        .getAllByReferences(document.categorias().stream()
                                .map(id -> firestore.collection(CategoriaFirestorePojoRepository.COLLECTION_PATH)
                                        .document(id))
                                .toList())
                        .thenApply(categorias -> document.toEntity(Set.copyOf(categorias))));
    }

    @Override
    public CompletableFuture<Optional<Jogo>> buscarPorNome(String nome) {
        Objects.requireNonNull(nome);
        return queryOne(collection.whereEqualTo("nome", nome));
    }

    @Override
    public CompletableFuture<Page<Jogo, UUID>> listarPorNome(String nome, int pageSize, UUID afterId) {
        Objects.requireNonNull(nome);
        return queryPage(collection
                .whereGreaterThanOrEqualTo("nome", nome)
                .whereLessThanOrEqualTo("nome", nome + "\uf8ff")
                .orderBy("nome"), pageSize, afterId);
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
