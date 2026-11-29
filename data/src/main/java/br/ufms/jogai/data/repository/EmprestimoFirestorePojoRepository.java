package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.EmprestimoDocument;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.repository.ItemEmprestimoFirestorePojoRepository;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.EmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.Timestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class EmprestimoFirestorePojoRepository extends FirestorePojoRepository<Emprestimo, UUID, EmprestimoDocument>
        implements EmprestimoRepository {

    public static final String COLLECTION_PATH = "emprestimos";

    public EmprestimoFirestorePojoRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public EmprestimoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), COLLECTION_PATH,
                EmprestimoDocument.class, Set.of(),
                emprestimo -> new EmprestimoDocument(requireFirestore(firestore), emprestimo),
                document -> new ItemEmprestimoFirestorePojoRepository(firestore)
                        .getAllByReferences(document.itens())
                        .thenApply(itens -> {
                            var lista = itens.stream().toList();
                            return document.toEntity(requireFirestore(firestore), lista);
                        }));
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
        Timestamp limite = EntityDocument.toTimestamp(dataReferencia);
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
