package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.StatusItemEmprestimo;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência Map de itens individuais dos empréstimos. */
public class ItemEmprestimoFirestoreMapRepository extends FirestoreMapRepository<ItemEmprestimo, UUID>
        implements ItemEmprestimoRepository {
    public static final String COLLECTION_PATH = "itens_emprestimo";
    public ItemEmprestimoFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public ItemEmprestimoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("chaveExemplarPendente"));
    }

    @Override protected Map<String, Object> entityToMap(ItemEmprestimo item) {
        Map<String, Object> data = new HashMap<>();
        data.put("chaveExemplarPendente", item.isPendente() ? item.getExemplarId().toString() : null);
        data.put("emprestimoId", db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(item.getEmprestimoId().orElseThrow().toString()));
        data.put("exemplarId", db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH).document(item.getExemplarId().toString()));
        data.put("estadoNaEntrega", item.getEstadoNaEntrega().name());
        data.put("estadoNaDevolucao", item.getEstadoNaDevolucao().map(Enum::name).orElse(null));
        data.put("componentesEntregues", item.getListaComponentesEntregues());
        data.put("componentesRecebidos", item.getComponentesRecebidos().orElse(null));
        data.put("dataEfetivaDevolucao", item.getDataEfetivaDevolucao().map(instant -> toTimestamp(instant)).orElse(null));
        data.put("status", item.getStatus().name());
        data.put("observacaoEntrega", item.getObservacaoEntrega().orElse(null));
        data.put("observacaoDevolucao", item.getObservacaoDevolucao().orElse(null));
        data.put("resolucao", item.getResolucao().orElse(null));
        return data;
    }

    @Override protected CompletableFuture<ItemEmprestimo> documentToEntity(DocumentSnapshot doc) {
        DocumentReference exemplarRef = requiredReference(doc, "exemplarId");
        return new ExemplarFirestoreMapRepository(db).get(exemplarRef).thenApply(exemplar ->
                reconstruct(doc, exemplar.orElseThrow(() -> new IllegalStateException("Exemplar não encontrado"))));
    }

    private ItemEmprestimo reconstruct(DocumentSnapshot doc, Exemplar exemplar) {
        DocumentReference emprestimoRef = requiredReference(doc, "emprestimoId");
        String estadoDevolucao = optionalString(doc, "estadoNaDevolucao");
        return ItemEmprestimo.reconstitute(requiredUUID(doc), uuidOf(emprestimoRef), exemplar,
                br.ufms.jogai.domain.jogo.EstadoConservacao.valueOf(requiredString(doc, "estadoNaEntrega")),
                estadoDevolucao == null ? null : br.ufms.jogai.domain.jogo.EstadoConservacao.valueOf(estadoDevolucao),
                optionalArray(doc, "componentesEntregues").stream().map(String.class::cast).toList(),
                optionalStringList(doc, "componentesRecebidos"),
                optionalInstant(doc, "dataEfetivaDevolucao"), StatusItemEmprestimo.valueOf(requiredString(doc, "status")),
                optionalString(doc, "observacaoEntrega"), optionalString(doc, "observacaoDevolucao"), optionalString(doc, "resolucao"));
    }

    @Override public CompletableFuture<Optional<ItemEmprestimo>> buscarPorExemplar(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("exemplarId", ref));
    }
    @Override public CompletableFuture<Page<ItemEmprestimo, UUID>> listarPorEmprestimo(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("emprestimoId", ref).orderBy("emprestimoId"), size, after);
    }
    @Override public CompletableFuture<Optional<ItemEmprestimo>> buscarPendentePorExemplar(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("exemplarId", ref).whereEqualTo("status", StatusItemEmprestimo.PENDENTE.name()));
    }
    @Override public CompletableFuture<Page<ItemEmprestimo, UUID>> listarHistoricoPorExemplar(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(ExemplarFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("exemplarId", ref).orderBy("dataEfetivaDevolucao"), size, after);
    }
    private static UUID uuidOf(DocumentReference ref) { return ref == null ? null : UUID.fromString(ref.getId()); }
    private static List<String> optionalStringList(DocumentSnapshot doc, String field) {
        Object value = doc.get(field);
        if (value == null) return null;
        if (!(value instanceof List<?> list)) throw new IllegalArgumentException("Campo " + field + " não é uma lista");
        return list.stream().map(item -> {
            if (!(item instanceof String string)) throw new IllegalArgumentException("Item inválido em " + field);
            return string;
        }).toList();
    }
}
