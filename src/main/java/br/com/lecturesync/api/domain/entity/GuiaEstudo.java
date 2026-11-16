package br.com.lecturesync.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "study_guides",
        indexes = {
                @Index(name = "idx_study_guides_transcription_id", columnList = "transcription_id"),
                @Index(name = "idx_study_guides_user_created", columnList = "user_id, created_at DESC")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class GuiaEstudo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transcription_id", nullable = false, foreignKey = @ForeignKey(name = "fk_study_guides_transcription"))
    private Transcricao transcricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_study_guides_user"))
    private Usuario usuario;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "executive_summary", columnDefinition = "TEXT", nullable = false)
    private String executiveSummary;

    /**
     * Mapeamento nativo de JSONB do PostgreSQL usando Hibernate 6.
     * Armazena telemetria e metadados da geração (modelo usado, tokens, tempo de processamento, action_items, etc.).
     */
    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_metadata", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> aiMetadata = new HashMap<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    // Relacionamento 1:N com KeyTopics (STUDY_GUIDES ||--|{ KEY_TOPICS)
    @Builder.Default
    @OneToMany(mappedBy = "guiaEstudo", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("topicOrder ASC")
    private List<KeyTopic> keyTopics = new ArrayList<>();

    // Relacionamento 1:N com Flashcards (STUDY_GUIDES ||--|{ FLASHCARDS)
    @Builder.Default
    @OneToMany(mappedBy = "guiaEstudo", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Flashcard> flashcards = new ArrayList<>();

    // Métodos utilitários para sincronização bidirecional em memória
    public void adicionarKeyTopic(KeyTopic topic) {
        keyTopics.add(topic);
        topic.setGuiaEstudo(this);
    }

    public void adicionarFlashcard(Flashcard flashcard) {
        flashcards.add(flashcard);
        flashcard.setGuiaEstudo(this);
    }
}