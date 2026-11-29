package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.EmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.Set;

public class EmprestimoFirestoreMapRepository extends FirestoreMapRepository<Emprestimo, UUID>
        implements EmprestimoRepository {

    public static final String COLLECTION_PATH = "emprestimos";

    public EmprestimoFirestoreMapRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public EmprestimoFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of());
    }

    @Override
    protected Map<String, Object> entityToMap(Emprestimo entity) {
        List<DocumentReference> itens = new ArrayList<>();
        for (var item : entity.getItens()) {
            itens.add(db.collection(ItemEmprestimoFirestoreMapRepository.COLLECTION_PATH)
                    .document(item.getId().toString()));
        }
        Map<String, Object> map = new HashMap<>();
        map.put("proprietarioId",
                db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                        .document(entity.getProprietario().id().toString()));
        map.put("tomadorId",
                db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                        .document(entity.getTomador().id().toString()));
        map.put("dataEmprestimo",
                toTimestamp(entity.getDataEmprestimo().toInstant(ZoneOffset.UTC)));
        map.put("dataDevolucao",
                entity.getDataDevolucao() == null
                        ? null
                        : toTimestamp(entity.getDataDevolucao().toInstant(ZoneOffset.UTC)));
        map.put("dataPrevistaDevolucao", toTimestamp(entity.getDataPrevistaDevolucao()));
        map.put("itens", itens);
        map.put("status", entity.getStatus().name());
        return map;
    }

    @Override
    protected CompletableFuture<Emprestimo> documentToEntity(DocumentSnapshot doc) {
        var proprietarioFuture = new UsuarioFirestoreMapRepository(db)
                .get(requiredReference(doc, "proprietarioId"));
        var tomadorFuture = new UsuarioFirestoreMapRepository(db)
                .get(requiredReference(doc, "tomadorId"));

        var itemRepository = new ItemEmprestimoFirestoreMapRepository(db);
        CompletableFuture<Collection<ItemEmprestimo>> itensFuture =
                itemRepository.getAllByReferences(optionalDocumentRefs(doc, "itens"));

        return CompletableFuture.allOf(proprietarioFuture, tomadorFuture, itensFuture)
                .thenApply(ignored -> {
                    var proprietario = proprietarioFuture.join()
                            .orElseThrow(() -> new IllegalStateException("Proprietário não encontrado"));
                    var tomador = tomadorFuture.join()
                            .orElseThrow(() -> new IllegalStateException("Tomador não encontrado"));
                    List<ItemEmprestimo> itens = itensFuture.join().stream().toList();
                    return Emprestimo.reconstitute(
                            requiredUUID(doc),
                            new UsuarioInfo(proprietario),
                            new UsuarioInfo(tomador),
                            requiredLocalDateTime(doc, "dataEmprestimo"),
                            optionalLocalDateTime(doc, "dataDevolucao"),
                            requiredLocalDate(doc, "dataPrevistaDevolucao"),
                            itens,
                            StatusEmprestimo.valueOf(requiredString(doc, "status"))
                    );
                });
    }

    @Override
    public CompletableFuture<Optional<Emprestimo>> buscarPorStatus(StatusEmprestimo status) {
        Objects.requireNonNull(status, "Status não pode ser nulo");
        return queryOne(collection.whereEqualTo("status", status.name()));
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarPorStatus(
            StatusEmprestimo status, int pageSize, UUID afterId
    ) {
        Objects.requireNonNull(status, "Status não pode ser nulo");
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("status"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarEmAndamento(int pageSize, UUID afterId) {
        return queryPage(collection
                .whereIn("status", List.of(
                        StatusEmprestimo.ATIVO.name(),
                        StatusEmprestimo.ATRASADO.name(),
                        StatusEmprestimo.AGUARDANDO_RESOLUCAO.name()
                )), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarPorTomador(
            UUID tomadorId, int pageSize, UUID afterId
    ) {
        Objects.requireNonNull(tomadorId, "Tomador não pode ser nulo");
        DocumentReference reference = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                .document(tomadorId.toString());
        return queryPage(collection.whereEqualTo("tomadorId", reference).orderBy("tomadorId"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietario(
            UUID proprietarioId, int pageSize, UUID afterId
    ) {
        Objects.requireNonNull(proprietarioId, "Proprietário não pode ser nulo");
        DocumentReference reference = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                .document(proprietarioId.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", reference).orderBy("proprietarioId"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarPorPeriodo(Instant inicio, Instant fim, int pageSize, UUID afterId) {
        Objects.requireNonNull(inicio, "Instante de início não pode ser nulo");
        Objects.requireNonNull(fim, "Instante de fim não pode ser nulo");
        return queryPage(collection
                .whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThanOrEqualTo("dataEmprestimo", toTimestamp(fim))
                .orderBy("dataEmprestimo"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarPorTomadorEPeriodo(UUID tomadorId, Instant inicio, Instant fim, int pageSize, UUID afterId) {
        Objects.requireNonNull(tomadorId, "Tomador não pode ser nulo");
        Objects.requireNonNull(inicio, "Instante de início não pode ser nulo");
        Objects.requireNonNull(fim, "Instante de fim não pode ser nulo");
        DocumentReference reference = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                .document(tomadorId.toString());
        return queryPage(collection.whereEqualTo("tomadorId", reference)
                .whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThanOrEqualTo("dataEmprestimo", toTimestamp(fim))
                .orderBy("dataEmprestimo"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietarioEPeriodo(UUID proprietarioId, Instant inicio, Instant fim, int pageSize, UUID afterId) {
        Objects.requireNonNull(proprietarioId, "Proprietário não pode ser nulo");
        Objects.requireNonNull(inicio, "Instante de início não pode ser nulo");
        Objects.requireNonNull(fim, "Instante de fim não pode ser nulo");
        DocumentReference reference = db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH)
                .document(proprietarioId.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", reference)
                .whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThanOrEqualTo("dataEmprestimo", toTimestamp(fim))
                .orderBy("dataEmprestimo"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(
            LocalDate dataReferencia, int pageSize, UUID afterId
    ) {
        Objects.requireNonNull(dataReferencia, "Data de referência não pode ser nula");
        Timestamp limite = toTimestamp(dataReferencia);
        return queryPage(collection
                        .whereLessThan("dataPrevistaDevolucao", limite)
                        .orderBy("dataPrevistaDevolucao"),
                pageSize,
                afterId
        ).thenApply(page -> new Page<>(
                page.items().stream()
                        .filter(emprestimo -> emprestimo.getStatus() == StatusEmprestimo.ATRASADO)
                        .filter(emprestimo -> emprestimo.getDataPrevistaDevolucao().isBefore(dataReferencia))
                        .toList(),
                page.nextCursor()
        ));
    }

    @Override
    public CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(Instant instanteReferencia, int pageSize, UUID afterId) {
        Objects.requireNonNull(instanteReferencia, "Instante de referência não pode ser nulo");
        return queryPage(collection
                .whereLessThan("dataPrevistaDevolucao", toTimestamp(instanteReferencia))
                .orderBy("dataPrevistaDevolucao"),
                pageSize,
                afterId
        );
    }
}
