package br.com.lecturesync.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "key_topics",
        indexes = {
                @Index(name = "idx_key_topics_guide_order", columnList = "study_guide_id, topic_order ASC")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class KeyTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_guide_id", nullable = false, foreignKey = @ForeignKey(name = "fk_key_topics_study_guide"))
    private GuiaEstudo guiaEstudo;

    @Builder.Default
    @Column(name = "topic_order", columnDefinition = "SMALLINT", nullable = false)
    private Short topicOrder = 1;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "explanation", columnDefinition = "TEXT", nullable = false)
    private String explanation;

    @Column(name = "reference_timestamp")
    private Integer referenceTimestamp;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}