package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.model.shared.Unique;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.jogo.JogoInfo;
import br.ufms.jogai.domain.jogo.StatusExemplar;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.UUID;

public record ExemplarDocument(
        @DocumentId String id,
        @Unique String codigo,
        DocumentReference jogoId,
        DocumentReference proprietarioId,
        Timestamp dataCadastro,
        String estadoConservacao,
        String status,
        String observacoes
) implements EntityDocument<Exemplar> {

    public ExemplarDocument(Exemplar exemplar) { this(FirebaseConfig.getFirestore(), exemplar); }

    public ExemplarDocument(Firestore db, Exemplar exemplar) {
        this(exemplar.getId().toString(), exemplar.getCodigo(),
                db.collection("jogos").document(exemplar.getJogoId().toString()),
                db.collection("usuarios").document(exemplar.getProprietarioId().toString()),
                EntityDocument.toTimestamp(exemplar.getDataCadastro()),
                exemplar.getEstadoConservacao().name(), exemplar.getStatus().name(), exemplar.getObservacao());
    }

    @Override public Exemplar toEntity() {
        throw new IllegalStateException("Resolva as referências de jogo e proprietário antes de reconstruir o exemplar");
    }

    public Exemplar toEntity(JogoInfo jogo, UsuarioInfo proprietario) {
        return Exemplar.reconstitute(UUID.fromString(id), codigo, jogo, proprietario,
                EstadoConservacao.valueOf(estadoConservacao), StatusExemplar.valueOf(status),
                observacoes, EntityDocument.toInstant(dataCadastro));
    }
}
