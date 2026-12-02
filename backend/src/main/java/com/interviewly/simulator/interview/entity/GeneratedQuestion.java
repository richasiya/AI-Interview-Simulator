package com.interviewly.simulator.interview.entity;

import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "generated_questions")
public class GeneratedQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "generation_id", nullable = false)
    private UUID generationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 200)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterviewDifficulty difficulty;

    @Column(name = "question_text", nullable = false, length = 2000)
    private String questionText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected GeneratedQuestion() {
    }

    public GeneratedQuestion(
            UUID generationId,
            User user,
            String topic,
            InterviewDifficulty difficulty,
            String questionText
    ) {
        this.generationId = generationId;
        this.user = user;
        this.topic = topic;
        this.difficulty = difficulty;
        this.questionText = questionText;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getGenerationId() {
        return generationId;
    }

    public String getTopic() {
        return topic;
    }

    public InterviewDifficulty getDifficulty() {
        return difficulty;
    }

    public String getQuestionText() {
        return questionText;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
