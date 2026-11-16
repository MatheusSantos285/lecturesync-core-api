package br.com.lecturesync.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NovaTranscricaoRequest(
        @NotBlank(message = "O título da aula é obrigatório.")
        @Size(min = 3, max = 255, message = "O título da aula deve ter entre 3 e 255 caracteres.")
        String tituloAula,

        @NotBlank(message = "A disciplina é obrigatória.")
        @Size(min = 2, max = 255, message = "A disciplina deve ter entre 2 e 255 caracteres.")
        String disciplina,

        @Size(max = 10)
        String idioma,

        @NotBlank(message = "O conteúdo bruto da transcrição é obrigatório.")
        @Size(min = 100, message = "A transcrição deve conter pelo menos 100 caracteres para processamento na IA.")
        String conteudoBruto,

        @Valid
        ConfiguracaoIaRequest configuracaoIa
) {
    public NovaTranscricaoRequest {
        if (idioma == null || idioma.isBlank()) {
            idioma = "pt-BR";
        }
    }

    public record ConfiguracaoIaRequest(
            Boolean gerarFlashcards,
            @Min(1) @Max(20) Integer quantidadeQuestoesQuiz,
            String nivelDetalhamentoResumo
    ) {
        public ConfiguracaoIaRequest {
            if (gerarFlashcards == null) gerarFlashcards = true;
            if (quantidadeQuestoesQuiz == null) quantidadeQuestoesQuiz = 5;
            if (nivelDetalhamentoResumo == null || nivelDetalhamentoResumo.isBlank()) {
                nivelDetalhamentoResumo = "APROFUNDADO";
            }
        }
    }
}