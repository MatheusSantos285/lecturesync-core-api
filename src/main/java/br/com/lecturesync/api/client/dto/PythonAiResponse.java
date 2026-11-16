package br.com.lecturesync.api.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record PythonAiResponse(
        @JsonProperty("lecture_id") UUID lectureId,
        @JsonProperty("status") String status,
        @JsonProperty("data") ConsolidatedLectureDataDto data,
        @JsonProperty("telemetry") ProcessingTelemetryDto telemetry
) {
    public record ConsolidatedLectureDataDto(
            @JsonProperty("executive_summary") String executiveSummary,
            @JsonProperty("topics") List<TopicExtractionDto> topics,
            @JsonProperty("study_questions") List<StudyQuestionDto> studyQuestions,
            @JsonProperty("action_items") List<String> actionItems
    ) {}

    public record TopicExtractionDto(
            @JsonProperty("title") String title,
            @JsonProperty("summary") String summary,
            @JsonProperty("key_concepts") List<String> keyConcepts,
            @JsonProperty("code_or_formulas") List<String> codeOrFormulas
    ) {}

    public record StudyQuestionDto(
            @JsonProperty("question") String question,
            @JsonProperty("answer") String answer,
            @JsonProperty("difficulty") String difficulty
    ) {}

    public record ProcessingTelemetryDto(
            @JsonProperty("total_chunks_processed") int totalChunksProcessed,
            @JsonProperty("total_input_tokens") int totalInputTokens,
            @JsonProperty("total_output_tokens") int totalOutputTokens,
            @JsonProperty("processing_time_ms") double processingTimeMs,
            @JsonProperty("model_used") String modelUsed
    ) {}
}