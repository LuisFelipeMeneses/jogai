package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.Devolucao;
import br.ufms.jogai.domain.emprestimo.DevolucaoRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência Map dos eventos de recebimento/devolução. */
public class DevolucaoFirestoreMapRepository extends FirestoreMapRepository<Devolucao, UUID> implements DevolucaoRepository {
    public static final String COLLECTION_PATH = "devolucoes";
    public DevolucaoFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public DevolucaoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }
    @Override protected Map<String, Object> entityToMap(Devolucao entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("emprestimoId", db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(entity.getEmprestimoId().toString()));
        data.put("recebidoPorId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getRecebidoPorId().toString()));
        data.put("dataHora", toTimestamp(entity.getDataHora()));
        data.put("itemIds", entity.getItemIds().stream().map(id -> db.collection(ItemEmprestimoFirestoreMapRepository.COLLECTION_PATH).document(id.toString())).toList());
        data.put("observacoes", entity.getObservacoes().orElse(null));
        return data;
    }
    @Override protected CompletableFuture<Devolucao> documentToEntity(DocumentSnapshot doc) {
        return CompletableFuture.completedFuture(Devolucao.reconstitute(requiredUUID(doc),
                UUID.fromString(requiredReference(doc, "emprestimoId").getId()),
                UUID.fromString(requiredReference(doc, "recebidoPorId").getId()), requiredInstant(doc, "dataHora"),
                requiredDocumentRefs(doc, "itemIds").stream().map(ref -> UUID.fromString(ref.getId())).toList(),
                optionalString(doc, "observacoes")));
    }
    @Override public CompletableFuture<Page<Devolucao, UUID>> listarPorEmprestimo(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("emprestimoId", ref).orderBy("dataHora"), size, after);
    }
    @Override public CompletableFuture<Page<Devolucao, UUID>> listarPorRecebedor(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("recebidoPorId", ref).orderBy("dataHora"), size, after);
    }
}
