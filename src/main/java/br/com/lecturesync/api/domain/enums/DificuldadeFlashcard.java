package br.com.lecturesync.api.domain.enums;

/**
 * Representa o nível de dificuldade do cartão de estudo ativo (Active Recall).
 * Corresponde estritamente ao ENUM 'flashcard_difficulty' do PostgreSQL.
 */
public enum DificuldadeFlashcard {
    EASY,
    MEDIUM,
    HARD
}