package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.model.shared.Unique;
import br.ufms.jogai.domain.emprestimo.ItemEmprestimo;
import br.ufms.jogai.domain.emprestimo.StatusItemEmprestimo;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.List;
import java.util.UUID;

/** Documento histórico de um exemplar dentro de um empréstimo. */
public record ItemEmprestimoDocument(
        @DocumentId String id,
        @Unique String chaveExemplarPendente,
        DocumentReference emprestimoId,
        DocumentReference exemplarId,
        String estadoNaEntrega,
        String estadoNaDevolucao,
        List<String> componentesEntregues,
        List<String> componentesRecebidos,
        Timestamp dataEfetivaDevolucao,
        String status,
        String observacaoEntrega,
        String observacaoDevolucao,
        String resolucao
) implements EntityDocument<ItemEmprestimo> {

    public ItemEmprestimoDocument(ItemEmprestimo item) { this(FirebaseConfig.getFirestore(), item); }

    public ItemEmprestimoDocument(Firestore db, ItemEmprestimo item) {
        this(item.getId().toString(),
                item.isPendente() ? item.getExemplarId().toString() : null,
                db.collection("emprestimos").document(item.getEmprestimoId().orElseThrow().toString()),
                db.collection("exemplares").document(item.getExemplarId().toString()),
                item.getEstadoNaEntrega().name(), item.getEstadoNaDevolucao().map(Enum::name).orElse(null),
                item.getListaComponentesEntregues(), item.getComponentesRecebidos().orElse(null),
                item.getDataEfetivaDevolucao().map(EntityDocument::toTimestamp).orElse(null),
                item.getStatus().name(), item.getObservacaoEntrega().orElse(null),
                item.getObservacaoDevolucao().orElse(null), item.getResolucao().orElse(null));
    }

    @Override
    public ItemEmprestimo toEntity() {
        throw new IllegalStateException("Resolva a referência do exemplar antes de reconstruir o item");
    }

    public ItemEmprestimo toEntity(Exemplar exemplar) {
        return ItemEmprestimo.reconstitute(UUID.fromString(id), idOf(emprestimoId), exemplar,
                EstadoConservacao.valueOf(estadoNaEntrega),
                estadoNaDevolucao == null ? null : EstadoConservacao.valueOf(estadoNaDevolucao),
                componentesEntregues, componentesRecebidos, instantOf(dataEfetivaDevolucao),
                StatusItemEmprestimo.valueOf(status), observacaoEntrega, observacaoDevolucao, resolucao);
    }

    private static UUID idOf(DocumentReference reference) {
        if (reference == null) throw new IllegalArgumentException("Item deve possuir referência ao empréstimo");
        return UUID.fromString(reference.getId());
    }
    private static java.time.Instant instantOf(Timestamp timestamp) {
        return timestamp == null ? null : EntityDocument.toInstant(timestamp);
    }
}
