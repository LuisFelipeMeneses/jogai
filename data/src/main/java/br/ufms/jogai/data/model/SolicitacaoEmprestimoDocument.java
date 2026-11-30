package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.domain.emprestimo.SolicitacaoEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusSolicitacaoEmprestimo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.List;
import java.util.UUID;

/** Documento Firestore de um pedido enviado antes da criação do empréstimo. */
public record SolicitacaoEmprestimoDocument(
        @DocumentId String id,
        DocumentReference tomadorId,
        DocumentReference proprietarioId,
        List<DocumentReference> exemplarIds,
        DocumentReference reservaId,
        Timestamp dataSolicitacao,
        Timestamp dataLimiteResposta,
        Timestamp dataResposta,
        String status,
        String motivoRecusa,
        DocumentReference emprestimoId,
        String observacoes
) implements EntityDocument<SolicitacaoEmprestimo> {

    public SolicitacaoEmprestimoDocument(SolicitacaoEmprestimo entity) {
        this(FirebaseConfig.getFirestore(), entity);
    }

    public SolicitacaoEmprestimoDocument(Firestore db, SolicitacaoEmprestimo entity) {
        this(entity.getId().toString(),
                db.collection("usuarios").document(entity.getTomadorId().toString()),
                db.collection("usuarios").document(entity.getProprietarioId().toString()),
                entity.getExemplarIds().stream().map(id -> db.collection("exemplares").document(id.toString())).toList(),
                entity.getReservaId().map(id -> db.collection("reservas").document(id.toString())).orElse(null),
                EntityDocument.toTimestamp(entity.getDataSolicitacao()),
                entity.getDataLimiteResposta().map(EntityDocument::toTimestamp).orElse(null),
                entity.getDataResposta().map(EntityDocument::toTimestamp).orElse(null),
                entity.getStatus().name(),
                entity.getMotivoRecusa().orElse(null),
                entity.getEmprestimoId().map(id -> db.collection("emprestimos").document(id.toString())).orElse(null),
                entity.getObservacoes().orElse(null));
    }

    @Override
    public SolicitacaoEmprestimo toEntity() {
        return SolicitacaoEmprestimo.reconstitute(
                UUID.fromString(id), UUID.fromString(tomadorId.getId()), UUID.fromString(proprietarioId.getId()),
                exemplarIds.stream().map(ref -> UUID.fromString(ref.getId())).toList(),
                idOf(reservaId), EntityDocument.toInstant(dataSolicitacao), instantOf(dataLimiteResposta),
                instantOf(dataResposta), StatusSolicitacaoEmprestimo.valueOf(status), motivoRecusa,
                idOf(emprestimoId), observacoes);
    }

    private static UUID idOf(DocumentReference ref) { return ref == null ? null : UUID.fromString(ref.getId()); }
    private static java.time.Instant instantOf(Timestamp timestamp) {
        return timestamp == null ? null : EntityDocument.toInstant(timestamp);
    }
}
