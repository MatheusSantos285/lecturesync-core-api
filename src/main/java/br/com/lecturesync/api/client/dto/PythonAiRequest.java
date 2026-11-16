package br.com.lecturesync.api.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record PythonAiRequest(
        @JsonProperty("lecture_id") UUID lectureId,
        @JsonProperty("course_name") String courseName,
        @JsonProperty("language") String language,
        @JsonProperty("raw_transcription") String rawTranscription,
        @JsonProperty("gemini_model") String geminiModel,
        @JsonProperty("chunking_config") ChunkingConfigDto chunkingConfig
) {
    public record ChunkingConfigDto(
            @JsonProperty("target_chunk_size_chars") int targetChunkSizeChars,
            @JsonProperty("overlap_chars") int overlapChars,
            @JsonProperty("max_concurrency") int maxConcurrency
    ) {
        public static ChunkingConfigDto padrao() {
            return new ChunkingConfigDto(15000, 1000, 5);
        }
    }
}