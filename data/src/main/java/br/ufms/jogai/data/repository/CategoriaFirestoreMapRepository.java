package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.CategoriaRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.DocumentSnapshot;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class CategoriaFirestoreMapRepository extends FirestoreMapRepository<CategoriaJogo, String>
        implements CategoriaRepository {

    public static final String COLLECTION_PATH = "categoriasJogo";

    public CategoriaFirestoreMapRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public CategoriaFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("nome"));
    }

    @Override
    protected Map<String, Object> entityToMap(CategoriaJogo entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("nome", entity.getNome());
        data.put("descricao", entity.getDescricao());
        return data;
    }

    @Override
    protected CompletableFuture<CategoriaJogo> documentToEntity(DocumentSnapshot document) {
        return CompletableFuture.completedFuture(CategoriaJogo.reconstitute(
                document.getId(),
                document.getString("nome"),
                document.getString("descricao")
        ));
    }

    @Override
    public CompletableFuture<Optional<CategoriaJogo>> buscarPorNome(String nome) {
        return queryOne(collection.whereEqualTo("nome", nome));
    }

    @Override
    public CompletableFuture<Page<CategoriaJogo, String>> listarPorNome(String nome, int pageSize, String afterTag) {
        Objects.requireNonNull(nome);
        return queryPage(collection.whereGreaterThanOrEqualTo("nome", nome)
                .whereLessThanOrEqualTo("nome", nome + "\uf8ff").orderBy("nome"), pageSize, afterTag);
    }
}
