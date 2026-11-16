package br.com.lecturesync.api.domain.enums;

/**
 * Representa os estados do ciclo de vida de processamento da transcrição.
 * Os nomes das constantes correspondem estritamente ao ENUM 'transcription_status' do PostgreSQL.
 */
public enum StatusProcessamento {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED
}