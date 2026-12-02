package com.interviewly.simulator.interview.entity;

import com.interviewly.simulator.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "interview_answers",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_interview_answers_submission_question",
                columnNames = {"submission_id", "generated_question_id"}
        )
)
public class InterviewAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "submission_id", nullable = false)
    private UUID submissionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "submission_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private InterviewSubmission submission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generated_question_id", nullable = false)
    private GeneratedQuestion generatedQuestion;

    @Column(name = "answer_text", nullable = false, length = 10000)
    private String answerText;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    protected InterviewAnswer() {
    }

    public InterviewAnswer(
            InterviewSubmission submission,
            User user,
            GeneratedQuestion generatedQuestion,
            String answerText
    ) {
        this.submission = submission;
        this.submissionId = submission.getId();
        this.user = user;
        this.generatedQuestion = generatedQuestion;
        this.answerText = answerText;
    }

    @PrePersist
    void setSubmittedAt() {
        if (submittedAt == null) {
            submittedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getSubmissionId() {
        return submission.getId();
    }

    public User getUser() {
        return user;
    }

    public GeneratedQuestion getGeneratedQuestion() {
        return generatedQuestion;
    }

    public String getAnswerText() {
        return answerText;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
