package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.AvaliacaoProprietarioDocument;
import br.ufms.jogai.domain.emprestimo.AvaliacaoProprietario;
import br.ufms.jogai.domain.emprestimo.AvaliacaoProprietarioRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO das avaliações publicadas pelos proprietários. */
public class AvaliacaoProprietarioFirestorePojoRepository extends FirestorePojoRepository<AvaliacaoProprietario, UUID, AvaliacaoProprietarioDocument>
        implements AvaliacaoProprietarioRepository {
    public static final String COLLECTION_PATH = AvaliacaoProprietarioFirestoreMapRepository.COLLECTION_PATH;
    public AvaliacaoProprietarioFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public AvaliacaoProprietarioFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), AvaliacaoProprietarioDocument.class,
                AvaliacaoProprietarioDocument::new);
    }
    @Override public CompletableFuture<Optional<AvaliacaoProprietario>> buscarPorEmprestimo(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("emprestimoId", ref));
    }
}
