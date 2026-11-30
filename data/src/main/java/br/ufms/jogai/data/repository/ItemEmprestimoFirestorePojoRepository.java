package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.ItemEmprestimoDocument;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.StatusItemEmprestimo;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO de itens individuais dos empréstimos. */
public class ItemEmprestimoFirestorePojoRepository
        extends FirestorePojoRepository<ItemEmprestimo, UUID, ItemEmprestimoDocument>
        implements ItemEmprestimoRepository {
    public static final String COLLECTION_PATH = ItemEmprestimoFirestoreMapRepository.COLLECTION_PATH;

    public ItemEmprestimoFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public ItemEmprestimoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), COLLECTION_PATH,
                ItemEmprestimoDocument.class, Set.of(),
                item -> new ItemEmprestimoDocument(requireFirestore(firestore), item),
                document -> new ExemplarFirestorePojoRepository(firestore).get(document.exemplarId())
                        .thenApply(exemplar -> document.toEntity(exemplar.orElseThrow(
                                () -> new IllegalStateException("Exemplar não encontrado")))));
    }

    @Override public CompletableFuture<Optional<ItemEmprestimo>> buscarPorExemplar(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ExemplarFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("exemplarId", ref));
    }
    @Override public CompletableFuture<Page<ItemEmprestimo, UUID>> listarPorEmprestimo(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("emprestimoId", ref).orderBy("emprestimoId"), size, after);
    }
    @Override public CompletableFuture<Optional<ItemEmprestimo>> buscarPendentePorExemplar(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ExemplarFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("exemplarId", ref).whereEqualTo("status", StatusItemEmprestimo.PENDENTE.name()));
    }
    @Override public CompletableFuture<Page<ItemEmprestimo, UUID>> listarHistoricoPorExemplar(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ExemplarFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("exemplarId", ref).orderBy("dataEfetivaDevolucao"), size, after);
    }
}
