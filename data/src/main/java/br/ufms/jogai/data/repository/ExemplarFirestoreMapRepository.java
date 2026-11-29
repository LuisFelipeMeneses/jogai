package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.jogo.ExemplarRepository;
import br.ufms.jogai.domain.jogo.JogoInfo;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ExemplarFirestoreMapRepository extends FirestoreMapRepository<Exemplar, UUID> implements ExemplarRepository {
    public static final String COLLECTION_PATH = "exemplares";

    public ExemplarFirestoreMapRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public ExemplarFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }

    @Override
    protected Map<String, Object> entityToMap(Exemplar entity) {
        return Map.of(
                "id", entity.getId(),
                "jogoId", db.collection(JogoFirestoreMapRepository.COLLECTION_PATH).document(entity.getJogoInfo().id().toString()),
                "usuarioId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getProprietarioInfo().id().toString()),
                "estadoConservacao", entity.getEstadoConservacao().name(),
                "observacao", entity.getObservacao(),
                "dataCadastro", toTimestamp(entity.getDataCadastro())
        );
    }

    @Override
    protected CompletableFuture<Exemplar> documentToEntity(DocumentSnapshot doc) {
        var jogoRepository = new JogoFirestoreMapRepository(db);
        var usuarioRepository = new UsuarioFirestoreMapRepository(db);

        var jogoFuture = jogoRepository.get(reference(doc, "jogoId", "jogo"));
        var proprietarioFuture = usuarioRepository.get(reference(doc, "usuarioId", "proprietario"));

        CompletableFuture.allOf(jogoFuture, proprietarioFuture).join();

        var jogo = jogoFuture.join()
                .orElseThrow(() -> new RuntimeException("Jogo não encontrado"));

        var proprietario = proprietarioFuture.join()
                .orElseThrow(() -> new RuntimeException("Proprietário não encontrado"));

        return CompletableFuture.completedFuture(
                Exemplar.reconstitute(
                        requiredUUID(doc),
                        new JogoInfo(jogo),
                        new UsuarioInfo(proprietario),
                        EstadoConservacao.valueOf(string(doc, "estadoConservacao", "estadoConvervacao")),
                        requiredString(doc, "observacao"),
                        requiredInstant(doc, "dataCadastro")
                )
        );
    }

    private DocumentReference reference(DocumentSnapshot doc, String primary, String legacy) {
        Object value = doc.get(primary);
        if (value == null) value = doc.get(legacy);
        if (value instanceof DocumentReference reference) return reference;
        throw new IllegalStateException("Field is not a DocumentReference: " + primary);
    }

    private String string(DocumentSnapshot doc, String primary, String legacy) {
        String value = doc.getString(primary);
        return value != null ? value : requiredString(doc, legacy);
    }

    @Override
    public CompletableFuture<Optional<Exemplar>> buscarPorNome(String nome) {
        Objects.requireNonNull(nome);
        return queryOne(collection.whereEqualTo("nome", nome));
    }

    @Override
    public CompletableFuture<Page<Exemplar, UUID>> listarPorNome(String nome, int pageSize, UUID afterTag) {
        Objects.requireNonNull(nome);

        return queryPage(collection
                .whereGreaterThanOrEqualTo("nome", nome)
                .whereLessThanOrEqualTo("nome", nome + "\uf8ff")
                .orderBy("nome"), pageSize, afterTag);
    }

    @Override
    public CompletableFuture<Page<Exemplar, UUID>> listarPorProprietario(String proprietarioId, int pageSize, UUID afterTag) {
        Objects.requireNonNull(proprietarioId);

        DocumentReference ref =
                db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                        .document(proprietarioId);

        return queryPage(
                collection.whereEqualTo("usuarioId", ref)
                        .orderBy("usuarioId"),
                pageSize,
                afterTag
        );
    }

    @Override
    public CompletableFuture<Page<Exemplar, UUID>> listarPorJogo(UUID jogoId, int pageSize, UUID afterId) {
        Objects.requireNonNull(jogoId, "ID do jogo não pode ser nulo");
        DocumentReference ref =
                db.collection(JogoFirestoreMapRepository.COLLECTION_PATH)
                        .document(jogoId.toString());
        return queryPage(
                collection.whereEqualTo("jogoId", ref)
                        .orderBy("jogoId"),
                pageSize,
                afterId
        );
    }

    @Override
    public CompletableFuture<Page<Exemplar, UUID>> listarPorEstadoConservacao(EstadoConservacao estadoConservacao, int pageSize, UUID afterId) {
        Objects.requireNonNull(estadoConservacao, "Estado de conservação não pode ser nulo");
        return queryPage(
                collection.whereEqualTo("estadoConservacao", estadoConservacao.name())
                        .orderBy("estadoConservacao"),
                pageSize,
                afterId
        );
    }
}
