package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.jogo.*;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ExemplarFirestoreMapRepository extends FirestoreMapRepository<Exemplar, UUID> implements ExemplarRepository {
    public static final String COLLECTION_PATH = "exemplares";
    public ExemplarFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public ExemplarFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("codigo"));
    }

    @Override protected Map<String, Object> entityToMap(Exemplar entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("codigo", entity.getCodigo());
        data.put("jogoId", db.collection(JogoFirestoreMapRepository.COLLECTION_PATH).document(entity.getJogoId().toString()));
        data.put("proprietarioId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getProprietarioId().toString()));
        data.put("dataCadastro", toTimestamp(entity.getDataCadastro()));
        data.put("estadoConservacao", entity.getEstadoConservacao().name());
        data.put("status", entity.getStatus().name());
        data.put("observacoes", entity.getObservacao());
        return data;
    }

    @Override protected CompletableFuture<Exemplar> documentToEntity(DocumentSnapshot doc) {
        var jogoFuture = new JogoFirestoreMapRepository(db).get(requiredReference(doc, "jogoId"));
        var ownerFuture = new UsuarioFirestoreMapRepository(db).get(requiredReference(doc, "proprietarioId"));
        return jogoFuture.thenCombine(ownerFuture, (jogo, owner) -> Exemplar.reconstitute(
                requiredUUID(doc), requiredString(doc, "codigo"),
                new JogoInfo(jogo.orElseThrow(() -> new IllegalStateException("Jogo não encontrado"))),
                new UsuarioInfo(owner.orElseThrow(() -> new IllegalStateException("Proprietário não encontrado"))),
                EstadoConservacao.valueOf(requiredString(doc, "estadoConservacao")),
                StatusExemplar.valueOf(requiredString(doc, "status")),
                optionalString(doc, "observacoes"), requiredInstant(doc, "dataCadastro")));
    }

    @Override public CompletableFuture<Optional<Exemplar>> buscarPorCodigo(String codigo) {
        Objects.requireNonNull(codigo); return queryOne(collection.whereEqualTo("codigo", codigo.strip().toUpperCase(Locale.ROOT)));
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorCodigo(String codigo, int pageSize, UUID afterId) {
        Objects.requireNonNull(codigo);
        String prefix = codigo.strip().toUpperCase(Locale.ROOT);
        return queryPage(collection.whereGreaterThanOrEqualTo("codigo", prefix)
                .whereLessThanOrEqualTo("codigo", prefix + "\uf8ff").orderBy("codigo"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize, UUID afterId) {
        Objects.requireNonNull(proprietarioId);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(proprietarioId.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).orderBy("proprietarioId"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize, UUID afterId) {
        Objects.requireNonNull(jogoId);
        DocumentReference ref = db.collection(JogoFirestoreMapRepository.COLLECTION_PATH).document(jogoId.toString());
        return queryPage(collection.whereEqualTo("jogoId", ref).orderBy("jogoId"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(EstadoConservacao estado, int pageSize, UUID afterId) {
        Objects.requireNonNull(estado);
        return queryPage(collection.whereEqualTo("estadoConservacao", estado.name()), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorStatus(StatusExemplar status, int pageSize, UUID afterId) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()), pageSize, afterId);
    }
}
