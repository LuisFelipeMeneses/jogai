package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.ReservaDocument;
import br.ufms.jogai.domain.reserva.Reserva;
import br.ufms.jogai.domain.reserva.ReservaRepository;
import br.ufms.jogai.domain.reserva.StatusReserva;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO de reservas de jogos. */
public class ReservaFirestorePojoRepository extends FirestorePojoRepository<Reserva, UUID, ReservaDocument> implements ReservaRepository {
    public static final String COLLECTION_PATH = ReservaFirestoreMapRepository.COLLECTION_PATH;
    public ReservaFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public ReservaFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), ReservaDocument.class, ReservaDocument::new);
    }
    @Override public CompletableFuture<Optional<Reserva>> buscarAtivaPorUsuarioEJogo(UUID usuarioId, UUID jogoId) {
        Objects.requireNonNull(usuarioId); Objects.requireNonNull(jogoId);
        return queryOne(collection.whereEqualTo("chaveReservaAtiva", usuarioId + "|" + jogoId));
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarPorUsuario(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("usuarioId", ref).orderBy("dataReserva"), size, after);
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarPorJogo(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(JogoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("jogoId", ref).orderBy("dataReserva"), size, after);
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarFilaAtiva(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(JogoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("jogoId", ref).whereEqualTo("status", StatusReserva.ATIVA.name())
                .orderBy("dataReserva"), size, after);
    }
    @Override public CompletableFuture<Page<Reserva, UUID>> listarPorStatus(StatusReserva status, int size, UUID after) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataReserva"), size, after);
    }
}
