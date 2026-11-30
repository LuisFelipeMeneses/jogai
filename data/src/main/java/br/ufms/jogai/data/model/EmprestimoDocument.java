package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.model.shared.Unique;
import br.ufms.jogai.domain.emprestimo.Emprestimo;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusEmprestimo;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.List;
import java.util.UUID;

/** Documento persistido de um acordo de empréstimo aceito. */
public record EmprestimoDocument(
        @DocumentId String id,
        DocumentReference proprietarioId,
        DocumentReference tomadorId,
        DocumentReference solicitacaoId,
        @Unique String solicitacaoKey,
        Timestamp dataAceite,
        Timestamp dataEmprestimo,
        Timestamp dataPrevistaDevolucao,
        List<DocumentReference> itens,
        String status,
        String observacoes
) implements EntityDocument<Emprestimo> {

    public EmprestimoDocument(Emprestimo emprestimo) { this(FirebaseConfig.getFirestore(), emprestimo); }

    public EmprestimoDocument(Firestore db, Emprestimo emprestimo) {
        this(emprestimo.getId().toString(),
                db.collection("usuarios").document(emprestimo.getProprietarioId().toString()),
                db.collection("usuarios").document(emprestimo.getTomadorId().toString()),
                db.collection("solicitacoes_emprestimo").document(emprestimo.getSolicitacaoId().toString()),
                emprestimo.getSolicitacaoId().toString(),
                EntityDocument.toTimestamp(emprestimo.getDataAceite()),
                timestampOf(emprestimo.getDataEmprestimo()),
                timestampOf(emprestimo.getDataPrevistaDevolucao()),
                emprestimo.getItens().stream().map(item -> db.collection("itens_emprestimo")
                        .document(item.getId().toString())).toList(),
                emprestimo.getStatus().name(), emprestimo.getObservacoes());
    }

    /** Construtor legado para documentos antigos sem solicitação/data de aceite. */
    public EmprestimoDocument(String id, DocumentReference proprietarioId, DocumentReference tomadorId,
                              Timestamp dataEmprestimo, Timestamp dataDevolucao,
                              Timestamp dataPrevistaDevolucao, List<DocumentReference> itens, String status) {
        this(id, proprietarioId, tomadorId, null, null,
                dataEmprestimo == null ? Timestamp.now() : dataEmprestimo,
                dataEmprestimo, dataPrevistaDevolucao, itens, status, null);
    }

    @Override
    public Emprestimo toEntity() {
        throw new IllegalStateException("Resolva usuários e itens antes de reconstruir o empréstimo");
    }

    public Emprestimo toEntity(UsuarioInfo proprietario, UsuarioInfo tomador, List<ItemEmprestimo> itensEntity) {
        UUID solicitationId = solicitacaoId == null ? UUID.nameUUIDFromBytes((id + "-solicitacao-legada").getBytes())
                : UUID.fromString(solicitacaoId.getId());
        return Emprestimo.reconstitute(UUID.fromString(id), UUID.fromString(proprietarioId.getId()),
                UUID.fromString(tomadorId.getId()), solicitationId, proprietario, tomador,
                dataAceite == null ? EntityDocument.toInstant(dataEmprestimo) : EntityDocument.toInstant(dataAceite),
                instantOf(dataEmprestimo), instantOf(dataPrevistaDevolucao), itensEntity,
                StatusEmprestimo.valueOf(status), observacoes);
    }

    public UUID getSolicitacaoUUID() {
        return solicitacaoId == null ? null : UUID.fromString(solicitacaoId.getId());
    }

    private static Timestamp timestampOf(java.time.Instant instant) {
        return instant == null ? null : EntityDocument.toTimestamp(instant);
    }
    private static java.time.Instant instantOf(Timestamp timestamp) {
        return timestamp == null ? null : EntityDocument.toInstant(timestamp);
    }
}
