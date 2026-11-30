package br.ufms.jogai.data.model;

import br.ufms.jogai.data.model.shared.EntityDocument;
import br.ufms.jogai.domain.jogo.CategoriaJogo;
import br.ufms.jogai.domain.jogo.Jogo;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.annotation.DocumentId;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Representação Firestore dos dados de catálogo do jogo. */
public record JogoDocument(
        @DocumentId String id,
        String nome,
        String editora,
        Integer anoLancamento,
        int minimoJogadores,
        Integer maximoJogadores,
        Integer idadeMinima,
        Integer idadeMaxima,
        Long duracaoMinima,
        Long duracaoMaxima,
        List<String> categorias,
        String descricao,
        Timestamp dataCadastro,
        boolean ativo
) implements EntityDocument<Jogo> {

    public JogoDocument(Jogo jogo) {
        this(jogo.getId().toString(), jogo.getNome(), jogo.getEditora(),
                jogo.getAnoLancamento() == null ? null : jogo.getAnoLancamento().getValue(),
                jogo.getMinimoJogadores(), jogo.getMaximoJogadores(),
                jogo.getIdadeMinimaRecomendada(), jogo.getIdadeMaximaRecomendada(),
                jogo.getTempoMinimoEstimado().toMinutes(), jogo.getTempoMaximoEstimado().toMinutes(),
                jogo.getCategorias().stream().map(CategoriaJogo::getTag).toList(),
                jogo.getDescricao(), EntityDocument.toTimestamp(jogo.getDataCadastro()), jogo.isAtivo());
    }

    /** Construtor preservado para leitura de código que ainda cria documentos sem dataCadastro. */
    public JogoDocument(String id, String nome, String editora, Integer anoLancamento,
                        int minimoJogadores, Integer maximoJogadores, Integer idadeMinima,
                        Integer idadeMaxima, Long duracaoMinima, Long duracaoMaxima,
                        List<String> categorias, String descricao, boolean ativo) {
        this(id, nome, editora, anoLancamento, minimoJogadores, maximoJogadores,
                idadeMinima, idadeMaxima, duracaoMinima, duracaoMaxima, categorias,
                descricao, EntityDocument.toTimestamp(java.time.Instant.now()), ativo);
    }

    public Jogo toEntity(Set<CategoriaJogo> categoriasResolvidas) {
        return Jogo.reconstitute(UUID.fromString(id), EntityDocument.toInstant(dataCadastro), ativo)
                .nomeEditoraLancamento(nome, editora, anoLancamento)
                .numeroJogadores(minimoJogadores, maximoJogadores)
                .faixaEtaria(idadeMinima, idadeMaxima)
                .duracaoPartida(Math.toIntExact(duracaoMinima), Math.toIntExact(duracaoMaxima))
                .categorias(categoriasResolvidas)
                .descricao(descricao)
                .build();
    }

    @Override
    public Jogo toEntity() {
        throw new IllegalStateException("Resolva as referências de categoria antes de reconstruir o jogo");
    }
}
