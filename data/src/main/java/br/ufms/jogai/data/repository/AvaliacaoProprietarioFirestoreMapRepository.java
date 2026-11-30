package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.emprestimo.AvaliacaoProprietario;
import br.ufms.jogai.domain.emprestimo.AvaliacaoProprietarioRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.Set;

/** Persistência Map das avaliações publicadas pelos proprietários. */
public class AvaliacaoProprietarioFirestoreMapRepository extends FirestoreMapRepository<AvaliacaoProprietario, UUID>
        implements AvaliacaoProprietarioRepository {
    public static final String COLLECTION_PATH = "avaliacoes_proprietario";
    public AvaliacaoProprietarioFirestoreMapRepository() { this(FirebaseConfig.getFirestore()); }
    public AvaliacaoProprietarioFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH), Set.of("chaveEmprestimo"));
    }
    @Override protected Map<String, Object> entityToMap(AvaliacaoProprietario entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("emprestimoId", db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(entity.getEmprestimoId().toString()));
        data.put("chaveEmprestimo", entity.getEmprestimoId().toString());
        data.put("avaliadorId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getAvaliadorId().toString()));
        data.put("avaliadoId", db.collection(UsuarioFirestoreMapRepository.COLLECTION_PATH).document(entity.getAvaliadoId().toString()));
        data.put("nota", entity.getNota());
        data.put("comentario", entity.getComentario().orElse(null));
        data.put("dataAvaliacao", toTimestamp(entity.getDataAvaliacao()));
        return data;
    }
    @Override protected CompletableFuture<AvaliacaoProprietario> documentToEntity(DocumentSnapshot doc) {
        return CompletableFuture.completedFuture(AvaliacaoProprietario.reconstitute(requiredUUID(doc),
                UUID.fromString(requiredReference(doc, "emprestimoId").getId()),
                UUID.fromString(requiredReference(doc, "avaliadorId").getId()),
                UUID.fromString(requiredReference(doc, "avaliadoId").getId()), requiredInt(doc, "nota"),
                optionalString(doc, "comentario"), requiredInstant(doc, "dataAvaliacao")));
    }
    @Override public CompletableFuture<Optional<AvaliacaoProprietario>> buscarPorEmprestimo(UUID id) {
        Objects.requireNonNull(id);
        DocumentReference ref = db.collection(EmprestimoFirestoreMapRepository.COLLECTION_PATH).document(id.toString());
        return queryOne(collection.whereEqualTo("emprestimoId", ref));
    }
}
