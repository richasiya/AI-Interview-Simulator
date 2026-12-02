package com.interviewly.simulator.interview.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Convert;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Entity
@Table(
        name = "evaluations",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_evaluations_answer_id",
                columnNames = "answer_id"
        )
)
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "answer_id", nullable = false, unique = true)
    private InterviewAnswer answer;

    @Column(precision = 3, scale = 1)
    private BigDecimal score;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<String> strengths = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<String> weaknesses = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<String> suggestions = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_ai_response", columnDefinition = "json")
    private JsonNode rawAiResponse;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @Convert(converter = WorkflowStatusConverter.class)
    @Column(nullable = false, length = 20)
    private WorkflowStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Evaluation() {
    }

    public Evaluation(InterviewAnswer answer, String modelName) {
        this.answer = answer;
        this.modelName = modelName;
        this.status = WorkflowStatus.PENDING;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void complete(
            BigDecimal score,
            List<String> strengths,
            List<String> weaknesses,
            List<String> suggestions,
            String modelName,
            JsonNode rawAiResponse
    ) {
        this.score = score;
        this.strengths = List.copyOf(strengths);
        this.weaknesses = List.copyOf(weaknesses);
        this.suggestions = List.copyOf(suggestions);
        this.modelName = modelName;
        this.rawAiResponse = rawAiResponse.deepCopy();
        this.status = WorkflowStatus.COMPLETED;
    }

    public void fail(JsonNode rawAiResponse) {
        this.rawAiResponse = rawAiResponse == null ? null : rawAiResponse.deepCopy();
        this.status = WorkflowStatus.FAILED;
    }

    public Long getId() {
        return id;
    }

    public InterviewAnswer getAnswer() {
        return answer;
    }

    public BigDecimal getScore() {
        return score;
    }

    public List<String> getStrengths() {
        return strengths;
    }

    public List<String> getWeaknesses() {
        return weaknesses;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }

    public JsonNode getRawAiResponse() {
        return rawAiResponse;
    }

    public String getModelName() {
        return modelName;
    }

    public WorkflowStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
