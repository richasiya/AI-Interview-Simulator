package com.interviewly.simulator.interview.repository;

import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GeneratedQuestionRepository extends JpaRepository<GeneratedQuestion, Long> {

    List<GeneratedQuestion> findAllByGenerationIdAndUser_Id(UUID generationId, Long userId);

    List<GeneratedQuestion> findAllByGenerationIdAndUser_IdOrderById(
            UUID generationId,
            Long userId
    );

    @Query("""
            select question.generationId
            from GeneratedQuestion question
            where question.user.id = :userId
              and question.topic = :topic
              and question.difficulty = :difficulty
              and not exists (
                  select answer.id
                  from InterviewAnswer answer
                  where answer.generatedQuestion.id = question.id
              )
            group by question.generationId
            having count(question.id) = :questionCount
            order by max(question.createdAt) desc
            """)
    List<UUID> findAvailableGenerationIds(
            @Param("userId") Long userId,
            @Param("topic") String topic,
            @Param("difficulty") InterviewDifficulty difficulty,
            @Param("questionCount") long questionCount,
            Pageable pageable
    );
}
