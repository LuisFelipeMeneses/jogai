package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.CategoriaJogoDocument;
import br.ufms.jogai.data.model.ExemplarDocument;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.jogo.ExemplarRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ExemplarFirestorePojoRepository extends FirestorePojoRepository<Exemplar, UUID, ExemplarDocument> implements ExemplarRepository {
    public static final String COLLECTION_PATH = "exemplares";

    public ExemplarFirestorePojoRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public ExemplarFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH),
                ExemplarDocument.class, ExemplarDocument::new);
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

        DocumentReference proprietarioRef =
                db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                        .document(proprietarioId);

        return queryPage(
                collection.whereEqualTo("usuarioId", proprietarioRef)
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
