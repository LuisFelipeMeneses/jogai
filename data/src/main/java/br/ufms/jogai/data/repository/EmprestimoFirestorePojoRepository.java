package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.EmprestimoDocument;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.EmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.domain.shared.Page;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO de empréstimos. As associações são resolvidas sem bloquear threads. */
public class EmprestimoFirestorePojoRepository extends FirestorePojoRepository<Emprestimo, UUID, EmprestimoDocument>
        implements EmprestimoRepository {
    public static final String COLLECTION_PATH = EmprestimoFirestoreMapRepository.COLLECTION_PATH;

    public EmprestimoFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public EmprestimoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), COLLECTION_PATH, EmprestimoDocument.class,
                Set.of(), emprestimo -> new EmprestimoDocument(requireFirestore(firestore), emprestimo),
                document -> {
                    var ownerFuture = new UsuarioFirestorePojoRepository(firestore).get(document.proprietarioId());
                    var borrowerFuture = new UsuarioFirestorePojoRepository(firestore).get(document.tomadorId());
                    var itemsFuture = new ItemEmprestimoFirestorePojoRepository(firestore).getAllByReferences(document.itens());
                    return ownerFuture.thenCombine(borrowerFuture, (owner, borrower) -> new Object[]{owner, borrower})
                            .thenCombine(itemsFuture, (users, items) -> {
                                var owner = (br.ufms.jogai.domain.usuario.Usuario) ((Optional<?>) users[0])
                                        .orElseThrow(() -> new IllegalStateException("Proprietário não encontrado"));
                                var borrower = (br.ufms.jogai.domain.usuario.Usuario) ((Optional<?>) users[1])
                                        .orElseThrow(() -> new IllegalStateException("Tomador não encontrado"));
                                return document.toEntity(new UsuarioInfo(owner), new UsuarioInfo(borrower), new ArrayList<>(items.stream().toList()));
                            });
                });
    }

    @Override public CompletableFuture<Optional<Emprestimo>> buscarPorStatus(StatusEmprestimo status) {
        Objects.requireNonNull(status);
        return queryOne(collection.whereEqualTo("status", status.name()));
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorStatus(StatusEmprestimo status, int size, UUID after) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataAceite"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarEmAndamento(int size, UUID after) {
        return queryPage(collection.whereIn("status", List.of(StatusEmprestimo.AGUARDANDO_ENTREGA.name(),
                StatusEmprestimo.ATIVO.name(), StatusEmprestimo.ATRASADO.name(),
                StatusEmprestimo.AGUARDANDO_RESOLUCAO.name())).orderBy("dataAceite"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorTomador(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("tomadorId", ref).orderBy("dataAceite"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietario(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).orderBy("dataAceite"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorPeriodo(Instant inicio, Instant fim, int size, UUID after) {
        validarPeriodo(inicio, fim);
        return queryPage(collection.whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThan("dataEmprestimo", toTimestamp(fim)).orderBy("dataEmprestimo"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorTomadorEPeriodo(UUID id, Instant inicio, Instant fim, int size, UUID after) {
        validarPeriodo(inicio, fim);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(Objects.requireNonNull(id).toString());
        return queryPage(collection.whereEqualTo("tomadorId", ref).whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThan("dataEmprestimo", toTimestamp(fim)).orderBy("dataEmprestimo"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarPorProprietarioEPeriodo(UUID id, Instant inicio, Instant fim, int size, UUID after) {
        validarPeriodo(inicio, fim);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(Objects.requireNonNull(id).toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).whereGreaterThanOrEqualTo("dataEmprestimo", toTimestamp(inicio))
                .whereLessThan("dataEmprestimo", toTimestamp(fim)).orderBy("dataEmprestimo"), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(LocalDate data, int size, UUID after) {
        Objects.requireNonNull(data);
        return listarAtrasados(data.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(), size, after);
    }
    @Override public CompletableFuture<Page<Emprestimo, UUID>> listarAtrasados(Instant instante, int size, UUID after) {
        Objects.requireNonNull(instante);
        return queryPage(collection.whereEqualTo("status", StatusEmprestimo.ATRASADO.name())
                .whereLessThan("dataPrevistaDevolucao", toTimestamp(instante)).orderBy("dataPrevistaDevolucao"), size, after);
    }
    private static void validarPeriodo(Instant inicio, Instant fim) {
        Objects.requireNonNull(inicio); Objects.requireNonNull(fim);
        if (!inicio.isBefore(fim)) throw new IllegalArgumentException("O início do período deve anteceder o fim");
    }
}
