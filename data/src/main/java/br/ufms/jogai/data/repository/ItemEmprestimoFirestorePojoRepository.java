package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.ItemEmprestimoDocument;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimoRepository;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.Set;

public class ItemEmprestimoFirestorePojoRepository extends FirestorePojoRepository<ItemEmprestimo, UUID, ItemEmprestimoDocument>
        implements ItemEmprestimoRepository {

    public static final String COLLECTION_PATH = "itens_emprestimo";

    public ItemEmprestimoFirestorePojoRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public ItemEmprestimoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), COLLECTION_PATH,
                ItemEmprestimoDocument.class, Set.of(),
                item -> new ItemEmprestimoDocument(requireFirestore(firestore), item),
                document -> CompletableFuture.completedFuture(document.toEntity(requireFirestore(firestore))));
    }

    @Override
    public CompletableFuture<Optional<ItemEmprestimo>> buscarPorExemplar(UUID exemplarId) {
        Objects.requireNonNull(exemplarId, "Exemplar não pode ser nulo");
        DocumentReference reference = db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH)
                .document(exemplarId.toString());
        return queryOne(collection.whereEqualTo("exemplarId", reference));
    }

    @Override
    public CompletableFuture<Page<ItemEmprestimo, UUID>> listarPorEmprestimo(
            UUID emprestimoId, int pageSize, UUID afterId
    ) {
        Objects.requireNonNull(emprestimoId, "Empréstimo não pode ser nulo");
        DocumentReference reference = db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH)
                .document(emprestimoId.toString());
        return queryPage(collection.whereEqualTo("emprestimoId", reference).orderBy("emprestimoId"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Optional<ItemEmprestimo>> buscarPendentePorExemplar(UUID exemplarId) {
        Objects.requireNonNull(exemplarId, "Exemplar não pode ser nulo");
        DocumentReference reference = db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH)
                .document(exemplarId.toString());
        return queryOne(collection.whereEqualTo("exemplarId", reference).whereEqualTo("dataDevolucao", null));
    }

    @Override
    public CompletableFuture<Page<ItemEmprestimo, UUID>> listarHistoricoPorExemplar(UUID exemplarId, int pageSize, UUID afterId) {
        Objects.requireNonNull(exemplarId, "Exemplar não pode ser nulo");
        DocumentReference reference = db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH)
                .document(exemplarId.toString());
        return queryPage(collection.whereEqualTo("exemplarId", reference).orderBy("dataDevolucao"), pageSize, afterId);
    }
}
