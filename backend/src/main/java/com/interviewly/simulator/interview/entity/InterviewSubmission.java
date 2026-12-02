package com.interviewly.simulator.interview.entity;

import com.interviewly.simulator.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Convert;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_submissions")
public class InterviewSubmission {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "generation_id", nullable = false, updatable = false)
    private UUID generationId;

    @Convert(converter = WorkflowStatusConverter.class)
    @Column(nullable = false, length = 20)
    private WorkflowStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected InterviewSubmission() {
    }

    public InterviewSubmission(UUID id, User user, UUID generationId) {
        this.id = id;
        this.user = user;
        this.generationId = generationId;
        this.status = WorkflowStatus.PENDING;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void markCompleted() {
        status = WorkflowStatus.COMPLETED;
        completedAt = Instant.now();
    }

    public void markFailed() {
        status = WorkflowStatus.FAILED;
        completedAt = Instant.now();
    }

    public void markPending() {
        status = WorkflowStatus.PENDING;
        completedAt = null;
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public UUID getGenerationId() {
        return generationId;
    }

    public WorkflowStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
