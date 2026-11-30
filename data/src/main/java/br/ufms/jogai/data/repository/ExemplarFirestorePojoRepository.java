package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.ExemplarDocument;
import br.ufms.jogai.domain.jogo.*;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.Set;

public class ExemplarFirestorePojoRepository extends FirestorePojoRepository<Exemplar, UUID, ExemplarDocument> implements ExemplarRepository {
    public static final String COLLECTION_PATH = ExemplarFirestoreMapRepository.COLLECTION_PATH;
    public ExemplarFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public ExemplarFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), COLLECTION_PATH,
                ExemplarDocument.class, Set.of(),
                exemplar -> new ExemplarDocument(requireFirestore(firestore), exemplar),
                document -> {
                    var jogo = new JogoFirestorePojoRepository(firestore).get(document.jogoId());
                    var owner = new UsuarioFirestorePojoRepository(firestore).get(document.proprietarioId());
                    return jogo.thenCombine(owner, (j, u) -> document.toEntity(
                            new JogoInfo(j.orElseThrow(() -> new IllegalStateException("Jogo não encontrado"))),
                            new UsuarioInfo(u.orElseThrow(() -> new IllegalStateException("Proprietário não encontrado")))));
                });
    }
    @Override public CompletableFuture<Optional<Exemplar>> buscarPorCodigo(String codigo) {
        Objects.requireNonNull(codigo); return queryOne(collection.whereEqualTo("codigo", codigo.strip().toUpperCase(Locale.ROOT)));
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorCodigo(String codigo, int pageSize, UUID afterId) {
        Objects.requireNonNull(codigo); String prefix = codigo.strip().toUpperCase(Locale.ROOT);
        return queryPage(collection.whereGreaterThanOrEqualTo("codigo", prefix)
                .whereLessThanOrEqualTo("codigo", prefix + "\uf8ff").orderBy("codigo"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(UUID proprietarioId, int pageSize, UUID afterId) {
        Objects.requireNonNull(proprietarioId);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(proprietarioId.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).orderBy("proprietarioId"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize, UUID afterId) {
        Objects.requireNonNull(jogoId);
        DocumentReference ref = db.collection(JogoFirestorePojoRepository.COLLECTION_PATH).document(jogoId.toString());
        return queryPage(collection.whereEqualTo("jogoId", ref).orderBy("jogoId"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(EstadoConservacao estado, int pageSize, UUID afterId) {
        Objects.requireNonNull(estado); return queryPage(collection.whereEqualTo("estadoConservacao", estado.name()), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Exemplar, UUID>> listarPorStatus(StatusExemplar status, int pageSize, UUID afterId) {
        Objects.requireNonNull(status); return queryPage(collection.whereEqualTo("status", status.name()), pageSize, afterId);
    }
}
