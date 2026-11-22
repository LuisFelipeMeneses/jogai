package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.repository.JogoFirestoreMapRepository;
import br.ufms.jogai.data.repository.UsuarioFirestoreMapRepository;
import br.ufms.jogai.domain.jogo.EstadoConservacao;
import br.ufms.jogai.domain.jogo.Exemplar;
import br.ufms.jogai.domain.jogo.JogoInfo;
import br.ufms.jogai.domain.usuario.UsuarioInfo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.time.Instant;
import java.util.UUID;

public record ExemplarDocument(
        @DocumentId String id,
        DocumentReference jogoId,
        DocumentReference usuarioId,
        String estadoConservacao,
        String status,
        String observacao,
        Timestamp dataCadastro
) implements EntityDocument<Exemplar> {

    public ExemplarDocument(Exemplar exemplar) {
        this(FirebaseConfig.getFirestore(), exemplar);
    }

    public ExemplarDocument(Firestore firestore, Exemplar exemplar) {
        this(
                exemplar.getId().toString(),
                firestore.collection("jogos")
                        .document(exemplar.getJogoInfo().id().toString()),
                firestore.collection("usuarios")
                        .document(exemplar.getProprietarioInfo().id().toString()),
                exemplar.getEstadoConservacao().name(),
                exemplar.getEstadoConservacao().name(),
                exemplar.getObservacao(),
                EntityDocument.toTimestamp(exemplar.getDataCadastro())
        );
    }

    @Override
    public Exemplar toEntity() {
        return toEntity(FirebaseConfig.getFirestore());
    }

    public Exemplar toEntity(Firestore db) {
        var jogoFuture = new JogoFirestoreMapRepository(db)
                .get(jogoId);

        var usuarioFuture = new UsuarioFirestoreMapRepository(db)
                .get(usuarioId);

        var jogo = jogoFuture.join()
                .orElseThrow(() -> new IllegalStateException("Jogo não encontrado"));
        var usuario = usuarioFuture.join()
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));

        return Exemplar.reconstitute(
                UUID.fromString(id),
                new JogoInfo(jogo),
                new UsuarioInfo(usuario),
                EstadoConservacao.valueOf(estadoConservacao),
                observacao,
                EntityDocument.toInstant(dataCadastro)
        );
    }
}
