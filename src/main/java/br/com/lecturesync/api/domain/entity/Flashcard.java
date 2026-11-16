package br.com.lecturesync.api.domain.entity;

import br.com.lecturesync.api.domain.enums.DificuldadeFlashcard;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "flashcards",
        indexes = {
                @Index(name = "idx_flashcards_study_guide_id", columnList = "study_guide_id"),
                @Index(name = "idx_flashcards_guide_difficulty", columnList = "study_guide_id, difficulty")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Flashcard {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_guide_id", nullable = false, foreignKey = @ForeignKey(name = "fk_flashcards_study_guide"))
    private GuiaEstudo guiaEstudo;

    @Column(name = "front_question", columnDefinition = "TEXT", nullable = false)
    private String frontQuestion;

    @Column(name = "back_answer", columnDefinition = "TEXT", nullable = false)
    private String backAnswer;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "difficulty", columnDefinition = "flashcard_difficulty", nullable = false)
    private DificuldadeFlashcard difficulty = DificuldadeFlashcard.MEDIUM;

    @Column(name = "hint", columnDefinition = "TEXT")
    private String hint;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}