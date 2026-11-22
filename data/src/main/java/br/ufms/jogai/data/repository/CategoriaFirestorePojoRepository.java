package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.CategoriaJogoDocument;
import br.ufms.jogai.data.model.UsuarioDocument;
import br.ufms.jogai.data.model.shared.EntityDocumentMapper;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.CategoriaRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Firestore;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class CategoriaFirestorePojoRepository extends FirestorePojoRepository<CategoriaJogo, String, CategoriaJogoDocument> implements CategoriaRepository {
    public static final String COLLECTION_PATH = "categoriasJogo";

    public CategoriaFirestorePojoRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public CategoriaFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH),
                CategoriaJogoDocument.class, CategoriaJogoDocument::new);
    }

    @Override
    public CompletableFuture<Optional<CategoriaJogo>> buscarPorNome(String nome) {
        Objects.requireNonNull(nome);
        return queryOne(collection.whereEqualTo("nome", nome));
    }

    @Override
    public CompletableFuture<Page<CategoriaJogo, String>> listarPorNome(String nome, int pageSize, String afterTag) {
        Objects.requireNonNull(nome);
        return queryPage(collection
                .whereGreaterThanOrEqualTo("nome", nome)
                .whereLessThanOrEqualTo("nome", nome + "\uf8ff")
                .orderBy("nome"), pageSize, afterTag);
    }
}
