package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.repository.UsuarioFirestoreMapRepository;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.data.repository.ItemEmprestimoFirestorePojoRepository;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.ArrayList;
import java.util.List;
import java.time.ZoneOffset;
import java.util.UUID;

public record EmprestimoDocument(
        @DocumentId String id,
        DocumentReference proprietarioId,
        DocumentReference tomadorId,
        Timestamp dataEmprestimo,
        Timestamp dataDevolucao,
        Timestamp dataPrevistaDevolucao,
        List<DocumentReference> itens,
        String status
) implements EntityDocument<Emprestimo> {

    public EmprestimoDocument(Emprestimo emprestimo) {
        this(FirebaseConfig.getFirestore(), emprestimo);
    }

    public EmprestimoDocument(Firestore db, Emprestimo emprestimo) {
        this(
                emprestimo.getId().toString(),
                db.collection("usuarios").document(emprestimo.getProprietario().id().toString()),
                db.collection("usuarios").document(emprestimo.getTomador().id().toString()),
                EntityDocument.toTimestamp(emprestimo.getDataEmprestimo().toInstant(ZoneOffset.UTC)),
                emprestimo.getDataDevolucao() == null
                        ? null
                        : EntityDocument.toTimestamp(emprestimo.getDataDevolucao().toInstant(ZoneOffset.UTC)),
                EntityDocument.toTimestamp(emprestimo.getDataPrevistaDevolucao()),
                emprestimo.getItens().stream()
                        .map(item -> db.collection(ItemEmprestimoFirestorePojoRepository.COLLECTION_PATH)
                                .document(item.getId().toString()))
                        .toList(),
                emprestimo.getStatus().name()
        );
    }

    @Override
    public Emprestimo toEntity() {
        return toEntity(FirebaseConfig.getFirestore());
    }

    public Emprestimo toEntity(Firestore db) {
        throw new IllegalStateException("Resolve item references through EmprestimoFirestoreRepository before mapping to Emprestimo");
    }

    public Emprestimo toEntity(Firestore db, List<ItemEmprestimo> itensEntity) {
        var proprietario = new UsuarioFirestoreMapRepository(db)
                .get(proprietarioId)
                .join()
                .orElseThrow(() -> new IllegalStateException("Proprietário não encontrado"));
        var tomador = new UsuarioFirestoreMapRepository(db)
                .get(tomadorId)
                .join()
                .orElseThrow(() -> new IllegalStateException("Tomador não encontrado"));
        return Emprestimo.reconstitute(
                UUID.fromString(id),
                new UsuarioInfo(proprietario),
                new UsuarioInfo(tomador),
                EntityDocument.toLocalDateTime(dataEmprestimo),
                dataDevolucao == null ? null : EntityDocument.toLocalDateTime(dataDevolucao),
                EntityDocument.toLocalDateTime(dataPrevistaDevolucao).toLocalDate(),
                itensEntity,
                StatusEmprestimo.valueOf(status)
        );
    }
}
