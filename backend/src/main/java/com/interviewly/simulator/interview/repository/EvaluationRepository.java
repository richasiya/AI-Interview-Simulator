package com.interviewly.simulator.interview.repository;

import com.interviewly.simulator.interview.entity.Evaluation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    @EntityGraph(attributePaths = "answer")
    Optional<Evaluation> findByAnswer_Id(Long answerId);

    @EntityGraph(attributePaths = "answer")
    List<Evaluation> findAllByAnswer_IdIn(Collection<Long> answerIds);
}
