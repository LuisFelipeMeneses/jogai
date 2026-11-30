package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.ProblemaDevolucaoDocument;
import br.ufms.jogai.domain.emprestimo.*;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO das ocorrências registradas durante devoluções. */
public class ProblemaDevolucaoFirestorePojoRepository
        extends FirestorePojoRepository<ProblemaDevolucao, UUID, ProblemaDevolucaoDocument>
        implements ProblemaDevolucaoRepository {
    public static final String COLLECTION_PATH = ProblemaDevolucaoFirestoreMapRepository.COLLECTION_PATH;
    public ProblemaDevolucaoFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public ProblemaDevolucaoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), ProblemaDevolucaoDocument.class,
                ProblemaDevolucaoDocument::new);
    }
    @Override public CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorItem(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ItemEmprestimoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("itemEmprestimoId", ref).orderBy("dataRegistro"), size, after);
    }
    @Override public CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorDevolucao(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(DevolucaoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("devolucaoId", ref).orderBy("dataRegistro"), size, after);
    }
    @Override public CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorStatus(StatusProblemaDevolucao status, int size, UUID after) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataRegistro"), size, after);
    }
}
