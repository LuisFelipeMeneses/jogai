package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.EmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência Map de empréstimos, com referências explícitas aos participantes, solicitação e itens. */
public class EmprestimoFirestoreMapRepository extends FirestoreMapRepository<Emprestimo, UUID>
        implements EmprestimoRepository {
    public static final String COLLECTION_PATH = "emprestimos";

    public EmprestimoFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public EmprestimoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("solicitacaoKey"));
    }

    @Override
    protected Map<String, Object> entityToMap(Emprestimo entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("proprietarioId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getProprietarioId().toString()));
        data.put("tomadorId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getTomadorId().toString()));
        data.put("solicitacaoId", db.collection(SolicitacaoEmprestimoFirestoreMapRepository.COLLECTION_PATH).document(entity.getSolicitacaoId().toString()));
        data.put("solicitacaoKey", entity.getSolicitacaoId().toString());
        data.put("dataAceite", toTimestamp(entity.getDataAceite()));
        data.put("dataEmprestimo", timestampOf(entity.getDataEmprestimo()));
        data.put("dataPrevistaDevolucao", timestampOf(entity.getDataPrevistaDevolucao()));
        data.put("itens", entity.getItens().stream().map(item -> db.collection(ItemEmprestimoFirestoreMapRepository.COLLECTION_PATH)
                .document(item.getId().toString())).toList());
        data.put("status", entity.getStatus().name());
        data.put("observacoes", entity.getObservacoes());
        return data;
    }

    @Override
    protected CompletableFuture<Emprestimo> documentToEntity(DocumentSnapshot doc) {
        DocumentReference ownerRef = requiredReference(doc, "proprietarioId");
        DocumentReference borrowerRef = requiredReference(doc, "tomadorId");
        var ownerFuture = new UsuarioFirestoreMapRepository(db).get(ownerRef);
        var borrowerFuture = new UsuarioFirestoreMapRepository(db).get(borrowerRef);
        List<DocumentReference> itemRefs = requiredDocumentRefs(doc, "itens");
        var itemsFuture = new ItemEmprestimoFirestoreMapRepository(db).getAllByReferences(itemRefs);
        return ownerFuture.thenCombine(borrowerFuture, (owner, borrower) -> new Object[]{owner, borrower})
                .thenCombine(itemsFuture, (users, items) -> {
                    var owner = (br.ufms.jogai.domain.usuario.Usuario) ((Optional<?>) users[0])
                            .orElseThrow(() -> new IllegalStateException("Proprietário não encontrado"));
                    var borrower = (br.ufms.jogai.domain.usuario.Usuario) ((Optional<?>) users[1])
                            .orElseThrow(() -> new IllegalStateException("Tomador não encontrado"));
                    return Emprestimo.reconstitute(requiredUUID(doc), UUID.fromString(ownerRef.getId()),
                            UUID.fromString(borrowerRef.getId()),
                            UUID.fromString(requiredReference(doc, "solicitacaoId").getId()),
                            new UsuarioInfo(owner), new UsuarioInfo(borrower), requiredInstant(doc, "dataAceite"),
                            optionalInstant(doc, "dataEmprestimo"), optionalInstant(doc, "dataPrevistaDevolucao"),
                            new ArrayList<>(items), StatusEmprestimo.valueOf(requiredString(doc, "status")),
                            optionalString(doc, "observacoes"));
                });
    }

    @Override public CompletableFuture<Optional<Emprestimo>> buscarPorStatus(StatusEmprestimo status) {
        Objects.requireNonNull(status);
        return queryOne(collection.whereEqualTo("status", status.name()));
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorStatus(StatusEmprestimo status, int pageSize, UUID afterId) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataAceite"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarEmAndamento(int pageSize, UUID afterId) {
        return queryPage(collection.whereIn("status", List.of(StatusEmprestimo.AGUARDANDO_ENTREGA.name(),
                StatusEmprestimo.ATIVO.name(), StatusEmprestimo.ATRASADO.name(),
                StatusEmprestimo.AGUARDANDO_RESOLUCAO.name())).orderBy("dataAceite"), pageSize, afterId);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorTomador(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("tomadorId", ref).orderBy("dataAceite"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietario(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).orderBy("dataAceite"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorPeriodo(Instant inicio, Instant fim, int size, UUID after) {
        validarPeriodo(inicio, fim);
        return queryPage(collection.whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThan("dataEmprestimo", toTimestamp(fim)).orderBy("dataEmprestimo"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorTomadorEPeriodo(UUID id, Instant inicio, Instant fim, int size, UUID after) {
        validarPeriodo(inicio, fim);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(Objects.requireNonNull(id).toString());
        return queryPage(collection.whereEqualTo("tomadorId", ref).whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThan("dataEmprestimo", toTimestamp(fim)).orderBy("dataEmprestimo"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietarioEPeriodo(UUID id, Instant inicio, Instant fim, int size, UUID after) {
        validarPeriodo(inicio, fim);
        DocumentReference ref = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(Objects.requireNonNull(id).toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThan("dataEmprestimo", toTimestamp(fim)).orderBy("dataEmprestimo"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate data, int size, UUID after) {
        Objects.requireNonNull(data);
        return listarAtrasados(data.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant(), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(Instant instante, int size, UUID after) {
        Objects.requireNonNull(instante);
        return queryPage(collection.whereEqualTo("status", StatusEmprestimo.ATRASADO.name())
                .whereLessThan("dataPrevistaDevolucao", toTimestamp(instante)).orderBy("dataPrevistaDevolucao"), size, after);
    }

    private static Timestamp timestampOf(Instant instant) { return instant == null ? null : br.ufms.jogai.data.model.shared.EntityDocument.toTimestamp(instant); }
    private static void validarPeriodo(Instant inicio, Instant fim) {
        Objects.requireNonNull(inicio); Objects.requireNonNull(fim);
        if (!inicio.isBefore(fim)) throw new IllegalArgumentException("O início do período deve anteceder o fim");
    }
}
