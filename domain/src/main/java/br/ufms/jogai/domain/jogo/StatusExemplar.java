package br.ufms.jogai.domain.jogo;

/** Situação operacional de uma cópia física, independente de sua conservação. */
public enum StatusExemplar {
    DISPONIVEL,
    EMPRESTADO,
    RESERVADO,
    MANUTENCAO,
    INDISPONIVEL
}
