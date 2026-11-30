package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.DevolucaoDocument;
import br.ufms.jogai.domain.emprestimo.Devolucao;
import br.ufms.jogai.domain.emprestimo.DevolucaoRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO dos eventos de recebimento/devolução. */
public class DevolucaoFirestorePojoRepository extends FirestorePojoRepository<Devolucao, UUID, DevolucaoDocument> implements DevolucaoRepository {
    public static final String COLLECTION_PATH = DevolucaoFirestoreMapRepository.COLLECTION_PATH;
    public DevolucaoFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public DevolucaoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), DevolucaoDocument.class, DevolucaoDocument::new);
    }
    @Override public CompletableFuture<Page<Devolucao, UUID>> listarPorEmprestimo(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("emprestimoId", ref).orderBy("dataHora"), size, after);
    }
    @Override public CompletableFuture<Page<Devolucao, UUID>> listarPorRecebedor(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("recebidoPorId", ref).orderBy("dataHora"), size, after);
    }
}
