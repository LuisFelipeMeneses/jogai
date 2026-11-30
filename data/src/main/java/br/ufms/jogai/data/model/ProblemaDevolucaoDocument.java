package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.domain.emprestimo.ProblemaDevolucao;
import br.ufms.jogai.domain.emprestimo.StatusProblemaDevolucao;
import br.ufms.jogai.domain.emprestimo.TipoProblemaDevolucao;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.List;
import java.util.UUID;

/** Ocorrência de peça faltante, dano ou outro problema registrado no recebimento. */
public record ProblemaDevolucaoDocument(
        @DocumentId String id,
        DocumentReference itemEmprestimoId,
        DocumentReference devolucaoId,
        DocumentReference relatadoPorId,
        String tipo,
        List<String> componentesFaltantes,
        String descricao,
        Timestamp dataRegistro,
        String respostaTomador,
        String status,
        String resolucao,
        Timestamp resolvidoEm
) implements EntityDocument<ProblemaDevolucao> {

    public ProblemaDevolucaoDocument(ProblemaDevolucao problema) { this(FirebaseConfig.getFirestore(), problema); }

    public ProblemaDevolucaoDocument(Firestore db, ProblemaDevolucao problema) {
        this(problema.getId().toString(),
                db.collection("itens_emprestimo").document(problema.getItemEmprestimoId().toString()),
                db.collection("devolucoes").document(problema.getDevolucaoId().toString()),
                db.collection("usuarios").document(problema.getRelatadoPorId().toString()),
                problema.getTipo().name(), problema.getComponentesFaltantes(), problema.getDescricao(),
                EntityDocument.toTimestamp(problema.getDataRegistro()), problema.getRespostaTomador().orElse(null),
                problema.getStatus().name(), problema.getResolucao().orElse(null),
                problema.getResolvidoEm().map(EntityDocument::toTimestamp).orElse(null));
    }

    @Override
    public ProblemaDevolucao toEntity() {
        return ProblemaDevolucao.reconstitute(UUID.fromString(id), UUID.fromString(itemEmprestimoId.getId()),
                UUID.fromString(devolucaoId.getId()), UUID.fromString(relatadoPorId.getId()),
                TipoProblemaDevolucao.valueOf(tipo), componentesFaltantes, descricao,
                EntityDocument.toInstant(dataRegistro), respostaTomador, StatusProblemaDevolucao.valueOf(status),
                resolucao, resolvidoEm == null ? null : EntityDocument.toInstant(resolvidoEm));
    }
}
