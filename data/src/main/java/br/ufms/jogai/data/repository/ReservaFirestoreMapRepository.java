package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.reserva.Reserva;
import br.ufms.jogai.domain.reserva.ReservaRepository;
import br.ufms.jogai.domain.reserva.StatusReserva;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência Map de reservas de jogos. */
public class ReservaFirestoreMapRepository extends FirestoreMapRepository<Reserva, UUID> implements ReservaRepository {
    public static final String COLLECTION_PATH = "reservas";
    public ReservaFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public ReservaFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("chaveReservaAtiva"));
    }
    @Override protected Map<String, Object> entityToMap(Reserva entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("chaveReservaAtiva", entity.getStatus() == StatusReserva.ATIVA || entity.getStatus() == StatusReserva.OFERTA_PENDENTE
                ? entity.getUsuarioId() + "|" + entity.getJogoId() : null);
        data.put("usuarioId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getUsuarioId().toString()));
        data.put("jogoId", db.collection(JogoFirestoreMapRepository.COLLECTION_PATH).document(entity.getJogoId().toString()));
        data.put("exemplarOfertadoId", ref("exemplares", entity.getExemplarOfertadoId().orElse(null)));
        data.put("solicitacaoId", ref(SolicitacaoEmprestimoFirestoreMapRepository.COLLECTION_PATH, entity.getSolicitacaoId().orElse(null)));
        data.put("emprestimoId", ref(EmprestimoFirestoreMapRepository.COLLECTION_PATH, entity.getEmprestimoId().orElse(null)));
        data.put("dataReserva", toTimestamp(entity.getDataReserva()));
        data.put("status", entity.getStatus().name());
        data.put("dataOferta", entity.getDataOferta().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("dataExpiracaoOferta", entity.getDataExpiracaoOferta().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("dataAtendimento", entity.getDataAtendimento().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("dataCancelamento", entity.getDataCancelamento().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("observacoes", entity.getObservacoes().orElse(null));
        return data;
    }
    @Override protected CompletableFuture<Reserva> documentToEntity(DocumentSnapshot doc) {
        return CompletableFuture.completedFuture(Reserva.reconstitute(requiredUUID(doc),
                UUID.fromString(requiredReference(doc, "usuarioId").getId()), UUID.fromString(requiredReference(doc, "jogoId").getId()),
                uuidOf(optionalReference(doc, "exemplarOfertadoId")),
                uuidOf(optionalReference(doc, "solicitacaoId")), uuidOf(optionalReference(doc, "emprestimoId")),
                requiredInstant(doc, "dataReserva"), StatusReserva.valueOf(requiredString(doc, "status")),
                optionalInstant(doc, "dataOferta"), optionalInstant(doc, "dataExpiracaoOferta"),
                optionalInstant(doc, "dataAtendimento"), optionalInstant(doc, "dataCancelamento"), optionalString(doc, "observacoes")));
    }
    @Override public CompletableFuture<Optional<Reserva>> buscarAtivaPorUsuarioEJogo(UUID usuarioId, UUID jogoId) {
        Objects.requireNonNull(usuarioId); Objects.requireNonNull(jogoId);
        return queryOne(collection.whereEqualTo("chaveReservaAtiva", usuarioId + "|" + jogoId));
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarPorUsuario(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("usuarioId", ref).orderBy("dataReserva"), size, after);
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarPorJogo(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(JogoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("jogoId", ref).orderBy("dataReserva"), size, after);
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarFilaAtiva(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(JogoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("jogoId", ref).whereEqualTo("status", StatusReserva.ATIVA.name())
                .orderBy("dataReserva"), size, after);
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarPorStatus(StatusReserva status, int size, UUID after) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataReserva"), size, after);
    }
    private DocumentReference ref(String collection, UUID id) { return id == null ? null : db.collection(collection).document(id.toString()); }
    private static UUID uuidOf(DocumentReference reference) { return reference == null ? null : UUID.fromString(reference.getId()); }
}
