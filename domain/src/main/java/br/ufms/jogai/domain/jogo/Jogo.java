package br.ufms.jogai.domain.jogo;

import br.ufms.jogai.domain.shared.Entidade;
import br.ufms.jogai.domain.util.Validar;

import java.time.Duration;
import java.time.Instant;
import java.time.Year;
import java.util.*;

/** Produto/conceito do jogo; as cópias físicas são representadas por Exemplar. */
public class Jogo extends Entidade<UUID> {
    private String nome;
    private String editora;
    private Year anoLancamento;
    private NumeroJogadores numeroJogadores;
    private FaixaEtaria faixaEtaria;
    private DuracaoPartida duracaoPartida;
    private final Set<CategoriaJogo> categorias;
    private String descricao;
    private final Instant dataCadastro;
    private boolean ativo;

    private Jogo(UUID id, String nome, String editora, Year anoLancamento,
                 NumeroJogadores numeroJogadores, FaixaEtaria faixaEtaria,
                 DuracaoPartida duracaoPartida, Set<CategoriaJogo> categorias,
                 String descricao, Instant dataCadastro, boolean ativo) {
        super(Validar.uuid(id));
        setNome(nome);
        setEditora(editora);
        setAnoLancamento(anoLancamento);
        this.numeroJogadores = Objects.requireNonNull(numeroJogadores, "Número de jogadores é obrigatório");
        this.faixaEtaria = Objects.requireNonNull(faixaEtaria, "Faixa etária é obrigatória");
        this.duracaoPartida = Objects.requireNonNull(duracaoPartida, "Duração é obrigatória");
        if (numeroJogadores.maximo() == null) throw new IllegalArgumentException("Número máximo de jogadores é obrigatório");
        if (faixaEtaria.idadeMinima() == null) throw new IllegalArgumentException("Idade mínima é obrigatória");
        if (duracaoPartida.minima() == null || duracaoPartida.maxima() == null)
            throw new IllegalArgumentException("Duração mínima e máxima são obrigatórias");
        this.categorias = new LinkedHashSet<>(Validar.categoriasJogo(categorias));
        setDescricao(descricao);
        this.dataCadastro = Validar.dataCadastro(dataCadastro);
        this.ativo = ativo;
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = Validar.nomeJogo(nome); }
    public String getEditora() { return editora; }
    public void setEditora(String editora) {
        this.editora = editora == null || editora.isBlank() ? null : Validar.nomeEditora(editora);
    }
    public Year getAnoLancamento() { return anoLancamento; }
    public void setAnoLancamento(Year anoLancamento) { this.anoLancamento = Validar.anoLancamentoJogo(anoLancamento); }
    public NumeroJogadores getNumeroJogadores() { return numeroJogadores; }
    public int getMinimoJogadores() { return numeroJogadores.minimo(); }
    public Integer getMaximoJogadores() { return numeroJogadores.maximo(); }
    public FaixaEtaria getFaixaEtaria() { return faixaEtaria; }
    public Integer getIdadeMinimaRecomendada() { return faixaEtaria.idadeMinima(); }
    public Integer getIdadeMaximaRecomendada() { return faixaEtaria.idadeMaxima(); }
    public void setFaixaEtaria(FaixaEtaria faixaEtaria) { this.faixaEtaria = Objects.requireNonNull(faixaEtaria); }
    public DuracaoPartida getDuracaoPartida() { return duracaoPartida; }
    public Duration getTempoMinimoEstimado() { return duracaoPartida.minima(); }
    public Duration getTempoMaximoEstimado() { return duracaoPartida.maxima(); }
    public Duration getTempoEstimado() { return duracaoPartida.estimativa(); }
    public void adicionarCategoria(CategoriaJogo categoria) {
        categorias.add(Objects.requireNonNull(categoria, "Categoria não pode ser nula"));
    }
    public void adicionarCategorias(CategoriaJogo... categorias) {
        if (categorias == null || Arrays.stream(categorias).anyMatch(Objects::isNull))
            throw new IllegalArgumentException("Categorias não podem ser nulas");
        Collections.addAll(this.categorias, categorias);
    }
    public void removerCategoria(CategoriaJogo categoria) {
        if (!categorias.contains(categoria)) return;
        if (categorias.size() == 1) throw new IllegalStateException("O jogo deve possuir pelo menos uma categoria");
        categorias.remove(categoria);
    }
    public void removerCategorias(CategoriaJogo... categorias) {
        if (categorias == null || Arrays.stream(categorias).anyMatch(Objects::isNull))
            throw new IllegalArgumentException("Categorias não podem ser nulas");
        Set<CategoriaJogo> removidas = new HashSet<>(Arrays.asList(categorias));
        removidas.retainAll(this.categorias);
        if (this.categorias.size() - removidas.size() < 1)
            throw new IllegalStateException("O jogo deve possuir pelo menos uma categoria");
        this.categorias.removeAll(removidas);
    }
    public Set<CategoriaJogo> getCategorias() { return Collections.unmodifiableSet(categorias); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) {
        if (descricao == null || descricao.isBlank()) throw new IllegalArgumentException("Descrição é obrigatória");
        String valor = descricao.strip();
        if (valor.length() > 2000) throw new IllegalArgumentException("Descrição deve possuir no máximo 2000 caracteres");
        this.descricao = valor;
    }
    public Instant getDataCadastro() { return dataCadastro; }
    public boolean isAtivo() { return ativo; }
    public void ativar() { ativo = true; }
    public void inativar() { ativo = false; }

    public static Builder builder() { return new Builder(); }
    public static Builder create() { return new Builder(UUID.randomUUID(), Instant.now(), true); }
    public static Builder reconstitute(UUID id, boolean ativo) { return new Builder(id, Instant.now(), ativo); }
    public static Builder reconstitute(UUID id, Instant dataCadastro, boolean ativo) {
        return new Builder(id, dataCadastro, ativo);
    }

    public static class Builder {
        private UUID id;
        private Instant dataCadastro;
        private String nome;
        private String editora;
        private Year anoLancamento;
        private NumeroJogadores numeroJogadores;
        private FaixaEtaria faixaEtaria;
        private DuracaoPartida duracaoPartida;
        private Set<CategoriaJogo> categorias;
        private String descricao;
        private boolean ativo = true;

        public Builder() { this(UUID.randomUUID(), Instant.now(), true); }
        public Builder(UUID id, Instant dataCadastro, boolean ativo) {
            this.id = id; this.dataCadastro = dataCadastro; this.ativo = ativo;
        }
        public Builder nomeEditora(String nome, String editora) { return nomeEditoraLancamento(nome, editora, null); }
        public Builder nomeEditoraLancamento(String nome, String editora, Integer ano) {
            this.nome = nome; this.editora = editora;
            this.anoLancamento = Validar.anoLancamentoJogo(ano);
            return this;
        }
        public Builder numeroJogadores(int minimo, Integer maximo) { numeroJogadores = new NumeroJogadores(minimo, maximo); return this; }
        public Builder faixaEtaria(Integer minima, Integer maxima) { faixaEtaria = new FaixaEtaria(minima, maxima); return this; }
        public Builder duracaoPartida(Integer minima, Integer maxima) { duracaoPartida = new DuracaoPartida(minima, maxima); return this; }
        public Builder categorias(Set<CategoriaJogo> categorias) {
            this.categorias = categorias == null ? null : new LinkedHashSet<>(categorias); return this;
        }
        public Builder categorias(CategoriaJogo... categorias) {
            if (categorias == null) throw new IllegalArgumentException("Categorias não podem ser nulas");
            return categorias(new LinkedHashSet<>(Arrays.asList(categorias)));
        }
        public Builder descricao(String descricao) { this.descricao = descricao; return this; }
        public Builder dataCadastro(Instant dataCadastro) { this.dataCadastro = dataCadastro; return this; }
        public Builder ativo(boolean ativo) { this.ativo = ativo; return this; }
        public Jogo create() { id = UUID.randomUUID(); dataCadastro = Instant.now(); ativo = true; return build(); }
        public Jogo reconstitute(UUID id, boolean ativo) { this.id = id; this.ativo = ativo; return build(); }
        public Jogo build() {
            return new Jogo(id, nome, editora, anoLancamento, numeroJogadores, faixaEtaria,
                    duracaoPartida, categorias, descricao, dataCadastro, ativo);
        }
    }
}
