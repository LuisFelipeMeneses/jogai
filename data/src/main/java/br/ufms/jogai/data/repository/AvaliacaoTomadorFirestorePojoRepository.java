package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.AvaliacaoTomadorDocument;
import br.ufms.jogai.domain.emprestimo.AvaliacaoTomador;
import br.ufms.jogai.domain.emprestimo.AvaliacaoTomadorRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO das avaliações publicadas pelos tomadores. */
public class AvaliacaoTomadorFirestorePojoRepository extends FirestorePojoRepository<AvaliacaoTomador, UUID, AvaliacaoTomadorDocument>
        implements AvaliacaoTomadorRepository {
    public static final String COLLECTION_PATH = AvaliacaoTomadorFirestoreMapRepository.COLLECTION_PATH;
    public AvaliacaoTomadorFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public AvaliacaoTomadorFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), AvaliacaoTomadorDocument.class,
                AvaliacaoTomadorDocument::new);
    }
    @Override public CompletableFuture<Optional<AvaliacaoTomador>> buscarPorEmprestimo(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("emprestimoId", ref));
    }
}
