package br.ufms.jogai.data.model;

import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.repository.ExemplarFirestoreMapRepository;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.UUID;

public record ItemEmprestimoDocument(
        @DocumentId String id,
        String itemId,
        DocumentReference exemplarId,
        DocumentReference emprestimoId,
        String componentesEntregues,
        Timestamp dataDevolucao,
        String estadoConservacaoDevolucao,
        String observacaoDevolucao
) implements EntityDocument<ItemEmprestimo> {

    public ItemEmprestimoDocument(
            String id,
            DocumentReference exemplarId,
            String componentesEntregues,
            Timestamp dataDevolucao,
            String estadoConservacaoDevolucao,
            String observacaoDevolucao
    ) {
        this(id, id, exemplarId, null, componentesEntregues, dataDevolucao,
                estadoConservacaoDevolucao, observacaoDevolucao);
    }

    public ItemEmprestimoDocument(Firestore db, ItemEmprestimo item) {
        this(
                item.getId().toString(),
                item.getId().toString(),
                db.collection("exemplares").document(item.getExemplar().getId().toString()),
                item.getEmprestimoId()
                        .map(id -> db.collection("emprestimos").document(id.toString()))
                        .orElse(null),
                item.getComponentesEntregues().orElse(null),
                item.getDataDevolucao().map(EntityDocument::toTimestamp).orElse(null),
                item.getEstadoConservacaoDevolucao().map(Enum::name).orElse(null),
                item.getObservacaoDevolucao().orElse(null)
        );
    }

    public ItemEmprestimo toEntity(Firestore db) {
        var exemplar = new ExemplarFirestoreMapRepository(db)
                .get(exemplarId)
                .join()
                .orElseThrow(() -> new IllegalStateException("Exemplar não encontrado"));
        UUID emprestimo = emprestimoId == null ? null : UUID.fromString(emprestimoId.getId());
        UUID itemUuid = UUID.fromString(id != null ? id : itemId);
        if (emprestimo == null) {
            return ItemEmprestimo.reconstitute(
                    itemUuid,
                    exemplar,
                    componentesEntregues,
                    dataDevolucao == null ? null : EntityDocument.toInstant(dataDevolucao),
                    estadoConservacaoDevolucao == null ? null : EstadoConservacao.valueOf(estadoConservacaoDevolucao),
                    observacaoDevolucao
            );
        }
        return ItemEmprestimo.reconstitute(
                itemUuid,
                emprestimo,
                exemplar,
                componentesEntregues,
                dataDevolucao == null ? null : EntityDocument.toInstant(dataDevolucao),
                estadoConservacaoDevolucao == null ? null : EstadoConservacao.valueOf(estadoConservacaoDevolucao),
                observacaoDevolucao
        );
    }

    @Override
    public ItemEmprestimo toEntity() {
        throw new UnsupportedOperationException("Use toEntity(Firestore db)");
    }
}
