package br.ufms.jogai.data.repository;

import br.ufms.jogai.data.firebase.FirestoreMapRepository;
import br.ufms.jogai.data.firebase.config.FirebaseConfig;
import br.ufms.jogai.domain.usuario.*;
import br.ufms.jogai.domain.shared.Page;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.DocumentSnapshot;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class UsuarioFirestoreMapRepository extends FirestoreMapRepository<Usuario, UUID> implements UsuarioRepository {

    public static final String COLLECTION_PATH = "usuarios";

    @Override
    protected RuntimeException duplicateValueException(String field) {
        return new UsuarioDuplicadoException(field);
    }

    public UsuarioFirestoreMapRepository() {
        this(FirebaseConfig.getFirestore());
    }

    public UsuarioFirestoreMapRepository(Firestore firestore) {
        super(requireFirestore(firestore).collection(COLLECTION_PATH),
                Set.of("email", "telefone"));
    }

    /**
     * Cadastra todos os usuários atomicamente, incluindo suas reservas de email e telefone.
     */
    public CompletableFuture<Collection<Usuario>> cadastrarTodos(Collection<Usuario> usuarios) {
        Objects.requireNonNull(usuarios);
        return writeTransaction(writes -> usuarios.stream().map(usuario -> writes.create(this, usuario)).toList());
    }

    @Override
    protected Map<String, Object> entityToMap(Usuario entity) {
        Map<String, Object> data = new HashMap<>();
        data.put("nome", entity.getNome());
        data.put("usuario", entity.getUsuario());
        data.put("email", entity.getEmail());
        data.put("telefone", entity.getTelefone());
        data.put("nascimento", entity.getDataNascimento() == null ? null : toTimestamp(entity.getDataNascimento()));
        data.put("avaliacao", Map.of(
                "qtdAvaliacoesComodante", entity.getQuantidadeAvaliacoesComodante(),
                "mediaAvaliacaoComodante", entity.getNotaAvaliacaoComodante(),
                "qtdAvaliacoesComodatario", entity.getQuantidadeAvaliacoesComodatario(),
                "mediaAvaliacaoComodatario", entity.getNotaAvaliacaoComodatario()
        ));
        data.put("status", entity.getStatus().name());
        data.put("cadastradoEm", toTimestamp(entity.getDataCadastro()));
        return data;
    }

    @Override
    protected CompletableFuture<Usuario> documentToEntity(DocumentSnapshot doc) {
        AvaliacaoMediaUsuario avaliacao = AvaliacaoMediaUsuario.reconstitute(
                requiredLong(doc, "avaliacao.qtdAvaliacoesComodante"),
                requiredDouble(doc, "avaliacao.mediaAvaliacaoComodante"),
                requiredLong(doc, "avaliacao.qtdAvaliacoesComodatario"),
                requiredDouble(doc, "avaliacao.mediaAvaliacaoComodatario")
        );

        return CompletableFuture.completedFuture(Usuario.reconstitute(
                requiredUUID(doc),
                requiredString(doc, "nome"),
                optionalString(doc, "usuario"),
                requiredString(doc, "email"),
                optionalString(doc, "telefone"),
                optionalLocalDate(doc, "nascimento"),
                avaliacao,
                StatusUsuario.valueOf(requiredString(doc, "status")),
                requiredInstant(doc, "cadastradoEm")
        ));
    }

    @Override
    public CompletableFuture<Page<Usuario, UUID>> listarPorNome(String nome, int pageSize, UUID afterId) {
        Objects.requireNonNull(nome);

        return queryPage(collection
                .whereGreaterThanOrEqualTo("nome", nome)
                .whereLessThanOrEqualTo("nome", nome + "\uf8ff")
                .orderBy("nome"), pageSize, afterId);
    }

    @Override
    public CompletableFuture<Optional<Usuario>> buscarPorUsuario(String usuario) {
        Objects.requireNonNull(usuario);
        return queryOne(collection.whereEqualTo("usuario", usuario));
    }

    @Override
    public CompletableFuture<Optional<Usuario>> buscarPorEmail(String email) {
        Objects.requireNonNull(email);
        return queryOne(collection.whereEqualTo("email", br.ufms.jogai.domain.util.Validar.email(email)));
    }

    @Override
    public CompletableFuture<Optional<Usuario>> buscarPorTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) return CompletableFuture.completedFuture(Optional.empty());
        return queryOne(collection.whereEqualTo("telefone", br.ufms.jogai.domain.util.Validar.telefone(telefone, false)));
    }

    @Override
    public CompletableFuture<Page<Usuario, UUID>> listarPorStatus(StatusUsuario status, int pageSize, UUID afterId) {
        Objects.requireNonNull(status);
        return queryPage(collection.whereEqualTo("status", status.name()), pageSize, afterId);
    }
}
