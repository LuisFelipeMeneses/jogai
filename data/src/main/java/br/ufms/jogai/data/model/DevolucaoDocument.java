package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.domain.emprestimo.Devolucao;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.List;
import java.util.UUID;

/** Documento de um evento de recebimento, que pode conter vários itens. */
public record DevolucaoDocument(
        @DocumentId String id,
        DocumentReference emprestimoId,
        DocumentReference recebidoPorId,
        Timestamp dataHora,
        List<DocumentReference> itemIds,
        String observacoes
) implements EntityDocument<Devolucao> {

    public DevolucaoDocument(Devolucao devolucao) { this(FirebaseConfig.getFirestore(), devolucao); }

    public DevolucaoDocument(Firestore db, Devolucao devolucao) {
        this(devolucao.getId().toString(),
                db.collection("emprestimos").document(devolucao.getEmprestimoId().toString()),
                db.collection("usuarios").document(devolucao.getRecebidoPorId().toString()),
                EntityDocument.toTimestamp(devolucao.getDataHora()),
                devolucao.getItemIds().stream().map(itemId -> db.collection("itens_emprestimo").document(itemId.toString())).toList(),
                devolucao.getObservacoes().orElse(null));
    }

    @Override
    public Devolucao toEntity() {
        return Devolucao.reconstitute(UUID.fromString(id), UUID.fromString(emprestimoId.getId()),
                UUID.fromString(recebidoPorId.getId()), EntityDocument.toInstant(dataHora),
                itemIds.stream().map(ref -> UUID.fromString(ref.getId())).toList(), observacoes);
    }
}
