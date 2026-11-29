package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimoRepository;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.Set;

public class ItemEmprestimoFirestoreMapRepository extends FirestoreMapRepository<ItemEmprestimo, UUID>
        implements ItemEmprestimoRepository {

    public static final String COLLECTION_PATH = "itens_emprestimo";

    public ItemEmprestimoFirestoreMapRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public ItemEmprestimoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }

    @Override
    protected Map<String, Object> entityToMap(ItemEmprestimo entity) {
        Map<String, Object> map = new HashMap<>();
        map.put("exemplarId",
                db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH)
                        .document(entity.getExemplar().getId().toString()));
        entity.getEmprestimoId().ifPresent(emprestimoId ->
                map.put("emprestimoId",
                        db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH)
                                .document(emprestimoId.toString())));
        map.put("componentesEntregues", entity.getComponentesEntregues().orElse(null));
        map.put("dataDevolucao",
                entity.getDataDevolucao().map(instant -> toTimestamp(instant)).orElse(null));
        map.put("estadoConservacaoDevolucao",
                entity.getEstadoConservacaoDevolucao().map(Enum::name).orElse(null));
        map.put("observacaoDevolucao", entity.getObservacaoDevolucao().orElse(null));
        return map;
    }

    @Override
    protected CompletableFuture<ItemEmprestimo> documentToEntity(DocumentSnapshot doc) {
        return new ExemplarFirestoreMapRepository(db)
                .get(requiredReference(doc, "exemplarId"))
                .thenApply(exemplar -> {
                    var exemplarEntity = exemplar.orElseThrow(
                            () -> new IllegalStateException("Exemplar não encontrado"));
                    DocumentReference emprestimoRef = optionalReference(doc, "emprestimoId");
                    UUID emprestimoId = emprestimoRef == null
                            ? null
                            : UUID.fromString(emprestimoRef.getId());
                    String estado = optionalString(doc, "estadoConservacaoDevolucao");
                    if (emprestimoId == null) {
                        return ItemEmprestimo.reconstitute(
                                requiredUUID(doc),
                                exemplarEntity,
                                optionalString(doc, "componentesEntregues"),
                                optionalInstant(doc, "dataDevolucao"),
                                estado == null || estado.isBlank() ? null : EstadoConservacao.valueOf(estado),
                                optionalString(doc, "observacaoDevolucao")
                        );
                    }
                    return ItemEmprestimo.reconstitute(
                            requiredUUID(doc),
                            emprestimoId,
                            exemplarEntity,
                            optionalString(doc, "componentesEntregues"),
                            optionalInstant(doc, "dataDevolucao"),
                            estado == null || estado.isBlank() ? null : EstadoConservacao.valueOf(estado),
                            optionalString(doc, "observacaoDevolucao")
                    );
                });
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
