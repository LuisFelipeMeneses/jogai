package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.model.shared.Unique;
import br.ufms.jogai.domain.emprestimo.AvaliacaoTomador;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.UUID;

/** Avaliação escrita pelo tomador sobre o proprietário. */
public record AvaliacaoTomadorDocument(
        @DocumentId String id,
        DocumentReference emprestimoId,
        @Unique String chaveEmprestimo,
        DocumentReference avaliadorId,
        DocumentReference avaliadoId,
        int nota,
        String comentario,
        Timestamp dataAvaliacao
) implements EntityDocument<AvaliacaoTomador> {

    public AvaliacaoTomadorDocument(AvaliacaoTomador avaliacao) { this(FirebaseConfig.getFirestore(), avaliacao); }

    public AvaliacaoTomadorDocument(Firestore db, AvaliacaoTomador avaliacao) {
        this(avaliacao.getId().toString(),
                db.collection("emprestimos").document(avaliacao.getEmprestimoId().toString()),
                avaliacao.getEmprestimoId().toString(),
                db.collection("usuarios").document(avaliacao.getAvaliadorId().toString()),
                db.collection("usuarios").document(avaliacao.getAvaliadoId().toString()),
                avaliacao.getNota(), avaliacao.getComentario().orElse(null),
                EntityDocument.toTimestamp(avaliacao.getDataAvaliacao()));
    }

    @Override
    public AvaliacaoTomador toEntity() {
        return AvaliacaoTomador.reconstitute(UUID.fromString(id), UUID.fromString(emprestimoId.getId()),
                UUID.fromString(avaliadorId.getId()), UUID.fromString(avaliadoId.getId()), nota, comentario,
                EntityDocument.toInstant(dataAvaliacao));
    }
}
