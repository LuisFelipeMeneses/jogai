package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.SolicitacaoEmprestimo;
import br.ufms.jogai.domain.emprestimo.SolicitacaoEmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.StatusSolicitacaoEmprestimo;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência Map de solicitações de empréstimo. */
public class SolicitacaoEmprestimoFirestoreMapRepository
        extends FirestoreMapRepository<SolicitacaoEmprestimo, UUID>
        implements SolicitacaoEmprestimoRepository {

    public static final String COLLECTION_PATH = "solicitacoes_emprestimo";

    public SolicitacaoEmprestimoFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public SolicitacaoEmprestimoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }

    @Override
    protected Map<String, Object> entityToMap(SolicitacaoEmprestimo entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("tomadorId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getTomadorId().toString()));
        data.put("proprietarioId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getProprietarioId().toString()));
        data.put("exemplarIds", entity.getExemplarIds().stream()
                .map(id -> db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH).document(id.toString())).toList());
        data.put("reservaId", entity.getReservaId().map(id -> db.collection(ReservaFirestoreMapRepository.COLLECTION_PATH).document(id.toString())).orElse(null));
        data.put("dataSolicitacao", toTimestamp(entity.getDataSolicitacao()));
        data.put("dataLimiteResposta", entity.getDataLimiteResposta().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("dataResposta", entity.getDataResposta().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("status", entity.getStatus().name());
        data.put("motivoRecusa", entity.getMotivoRecusa().orElse(null));
        data.put("emprestimoId", entity.getEmprestimoId().map(id -> db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(id.toString())).orElse(null));
        data.put("observacoes", entity.getObservacoes().orElse(null));
        return data;
    }

    @Override
    protected CompletableFuture<SolicitacaoEmprestimo> documentToEntity(DocumentSnapshot doc) {
        DocumentReference reserva = optionalReference(doc, "reservaId");
        DocumentReference emprestimo = optionalReference(doc, "emprestimoId");
        return CompletableFuture.completedFuture(SolicitacaoEmprestimo.reconstitute(
                requiredUUID(doc), UUID.fromString(requiredReference(doc, "tomadorId").getId()),
                UUID.fromString(requiredReference(doc, "proprietarioId").getId()),
                requiredDocumentRefs(doc, "exemplarIds").stream().map(ref -> UUID.fromString(ref.getId())).toList(),
                uuidOf(reserva), requiredInstant(doc, "dataSolicitacao"), optionalInstant(doc, "dataLimiteResposta"),
                optionalInstant(doc, "dataResposta"), StatusSolicitacaoEmprestimo.valueOf(requiredString(doc, "status")),
                optionalString(doc, "motivoRecusa"), uuidOf(emprestimo), optionalString(doc, "observacoes")));
    }

    @Override
    public CompletableFuture<Optional<SolicitacaoEmprestimo>> buscarPorEmprestimo(UUID emprestimoId) {
        Objects.requireNonNull(emprestimoId);
        DocumentReference ref = db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(emprestimoId.toString());
        return queryOne(collection.whereEqualTo("emprestimoId", ref));
    }

    @Override
    public CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorTomador(UUID id, int pageSize, UUID afterId) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("tomadorId", ref).orderBy("dataSolicitacao"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorProprietario(UUID id, int pageSize, UUID afterId) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).orderBy("dataSolicitacao"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorStatus(StatusSolicitacaoEmprestimo status, int pageSize, UUID afterId) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataSolicitacao"), pageSize, afterId);
    }

    private static UUID uuidOf(DocumentReference ref) { return ref == null ? null : UUID.fromString(ref.getId()); }
}
