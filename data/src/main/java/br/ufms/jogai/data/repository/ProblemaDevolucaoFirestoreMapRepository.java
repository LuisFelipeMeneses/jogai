package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.*;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência Map das ocorrências registradas durante devoluções. */
public class ProblemaDevolucaoFirestoreMapRepository
        extends FirestoreMapRepository<ProblemaDevolucao, UUID>
        implements ProblemaDevolucaoRepository {
    public static final String COLLECTION_PATH = "problemas_devolucao";
    public ProblemaDevolucaoFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public ProblemaDevolucaoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }
    @Override protected Map<String, Object> entityToMap(ProblemaDevolucao entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("itemEmprestimoId", db.collection(ItemEmprestimoFirestoreMapRepository.COLLECTION_PATH).document(entity.getItemEmprestimoId().toString()));
        data.put("devolucaoId", db.collection(DevolucaoFirestoreMapRepository.COLLECTION_PATH).document(entity.getDevolucaoId().toString()));
        data.put("relatadoPorId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getRelatadoPorId().toString()));
        data.put("tipo", entity.getTipo().name());
        data.put("componentesFaltantes", entity.getComponentesFaltantes());
        data.put("descricao", entity.getDescricao());
        data.put("dataRegistro", toTimestamp(entity.getDataRegistro()));
        data.put("respostaTomador", entity.getRespostaTomador().orElse(null));
        data.put("status", entity.getStatus().name());
        data.put("resolucao", entity.getResolucao().orElse(null));
        data.put("resolvidoEm", entity.getResolvidoEm().map(instant -> toTimestamp(instant)).orElse(null));
        return data;
    }
    @Override protected CompletableFuture<ProblemaDevolucao> documentToEntity(com.google.cloud.firestore.DocumentSnapshot doc) {
        return CompletableFuture.completedFuture(ProblemaDevolucao.reconstitute(requiredUUID(doc),
                UUID.fromString(requiredReference(doc, "itemEmprestimoId").getId()),
                UUID.fromString(requiredReference(doc, "devolucaoId").getId()),
                UUID.fromString(requiredReference(doc, "relatadoPorId").getId()),
                TipoProblemaDevolucao.valueOf(requiredString(doc, "tipo")),
                optionalArray(doc, "componentesFaltantes").stream().map(String.class::cast).toList(),
                requiredString(doc, "descricao"), requiredInstant(doc, "dataRegistro"),
                optionalString(doc, "respostaTomador"), StatusProblemaDevolucao.valueOf(requiredString(doc, "status")),
                optionalString(doc, "resolucao"), optionalInstant(doc, "resolvidoEm")));
    }
    @Override public CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorItem(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ItemEmprestimoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("itemEmprestimoId", ref).orderBy("dataRegistro"), size, after);
    }
    @Override public CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorDevolucao(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(DevolucaoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("devolucaoId", ref).orderBy("dataRegistro"), size, after);
    }
    @Override public CompletableFuture<Page<ProblemaDevolucao, UUID>> listarPorStatus(StatusProblemaDevolucao status, int size, UUID after) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataRegistro"), size, after);
    }
}
