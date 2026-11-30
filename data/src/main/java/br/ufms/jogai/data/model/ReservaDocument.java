package br.ufms.jogai.data.model;

import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.data.model.shared.Unique;
import br.ufms.jogai.domain.reserva.Reserva;
import br.ufms.jogai.domain.reserva.StatusReserva;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.UUID;

/** Documento de reserva de um jogo (não de um exemplar específico). */
public record ReservaDocument(
        @DocumentId String id,
        @Unique String chaveReservaAtiva,
        DocumentReference usuarioId,
        DocumentReference jogoId,
        DocumentReference exemplarOfertadoId,
        DocumentReference solicitacaoId,
        DocumentReference emprestimoId,
        Timestamp dataReserva,
        String status,
        Timestamp dataOferta,
        Timestamp dataExpiracaoOferta,
        Timestamp dataAtendimento,
        Timestamp dataCancelamento,
        String observacoes
) implements EntityDocument<Reserva> {

    public ReservaDocument(Reserva reserva) { this(FirebaseConfig.getFirestore(), reserva); }

    public ReservaDocument(Firestore db, Reserva reserva) {
        this(reserva.getId().toString(),
                reserva.getStatus() == StatusReserva.ATIVA || reserva.getStatus() == StatusReserva.OFERTA_PENDENTE
                        ? reserva.getUsuarioId() + "|" + reserva.getJogoId() : null,
                db.collection("usuarios").document(reserva.getUsuarioId().toString()),
                db.collection("jogos").document(reserva.getJogoId().toString()),
                ref(db, "exemplares", reserva.getExemplarOfertadoId().orElse(null)),
                ref(db, "solicitacoes_emprestimo", reserva.getSolicitacaoId().orElse(null)),
                ref(db, "emprestimos", reserva.getEmprestimoId().orElse(null)),
                EntityDocument.toTimestamp(reserva.getDataReserva()), reserva.getStatus().name(),
                reserva.getDataOferta().map(EntityDocument::toTimestamp).orElse(null),
                reserva.getDataExpiracaoOferta().map(EntityDocument::toTimestamp).orElse(null),
                reserva.getDataAtendimento().map(EntityDocument::toTimestamp).orElse(null),
                reserva.getDataCancelamento().map(EntityDocument::toTimestamp).orElse(null),
                reserva.getObservacoes().orElse(null));
    }

    @Override
    public Reserva toEntity() {
        return Reserva.reconstitute(UUID.fromString(id), UUID.fromString(usuarioId.getId()),
                UUID.fromString(jogoId.getId()), idOf(exemplarOfertadoId), idOf(solicitacaoId), idOf(emprestimoId),
                EntityDocument.toInstant(dataReserva), StatusReserva.valueOf(status), instantOf(dataOferta),
                instantOf(dataExpiracaoOferta), instantOf(dataAtendimento), instantOf(dataCancelamento), observacoes);
    }

    private static DocumentReference ref(Firestore db, String collection, UUID id) {
        return id == null ? null : db.collection(collection).document(id.toString());
    }
    private static UUID idOf(DocumentReference ref) { return ref == null ? null : UUID.fromString(ref.getId()); }
    private static java.time.Instant instantOf(Timestamp timestamp) {
        return timestamp == null ? null : EntityDocument.toInstant(timestamp);
    }
}
