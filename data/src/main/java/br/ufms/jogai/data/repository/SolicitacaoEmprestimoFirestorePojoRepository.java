package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestorePojoRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.SolicitacaoEmprestimoDocument;
import br.ufms.jogai.domain.emprestimo.SolicitacaoEmprestimo;
import br.ufms.jogai.domain.emprestimo.SolicitacaoEmprestimoRepository;
import br.ufms.jogai.domain.emprestimo.StatusSolicitacaoEmprestimo;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Persistência POJO de solicitações de empréstimo. */
public class SolicitacaoEmprestimoFirestorePojoRepository
        extends FirestorePojoRepository<SolicitacaoEmprestimo, UUID, SolicitacaoEmprestimoDocument>
        implements SolicitacaoEmprestimoRepository {
    public static final String COLLECTION_PATH = SolicitacaoEmprestimoFirestoreMapRepository.COLLECTION_PATH;

    public SolicitacaoEmprestimoFirestorePojoRepository() { this(FirebaseConfig.getFirestore()); }
    public SolicitacaoEmprestimoFirestorePojoRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), SolicitacaoEmprestimoDocument.class,
                SolicitacaoEmprestimoDocument::new);
    }

    @Override public CompletableFuture<Optional<SolicitacaoEmprestimo>> buscarPorEmprestimo(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("emprestimoId", ref));
    }
    @Override public CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorTomador(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("tomadorId", ref).orderBy("dataSolicitacao"), size, after);
    }
    @Override public CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorProprietario(UUID id, int size, UUID after) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(UsuarioFirestorePojoRepository.COLLECTION_PATH).document(id.toString());
        return queryPage(collection.whereEqualTo("proprietarioId", ref).orderBy("dataSolicitacao"), size, after);
    }
    @Override public CompletableFuture<Page<SolicitacaoEmprestimo, UUID>> listarPorStatus(StatusSolicitacaoEmprestimo status, int size, UUID after) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()).orderBy("dataSolicitacao"), size, after);
    }
}
