package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.dto.InterviewAnswerSubmissionResponse;
import com.interviewly.simulator.interview.dto.SubmitInterviewRequest;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import com.interviewly.simulator.interview.entity.InterviewAnswer;
import com.interviewly.simulator.interview.entity.InterviewSubmission;
import com.interviewly.simulator.interview.exception.InterviewAnswerSubmissionException;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.interview.repository.InterviewAnswerRepository;
import com.interviewly.simulator.interview.repository.InterviewSubmissionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InterviewAnswerService {

    private static final int QUESTIONS_PER_INTERVIEW = 5;

    private final InterviewAnswerRepository answerRepository;
    private final GeneratedQuestionRepository questionRepository;
    private final InterviewSubmissionRepository submissionRepository;
    private final UserRepository userRepository;

    public InterviewAnswerService(
            InterviewAnswerRepository answerRepository,
            GeneratedQuestionRepository questionRepository,
            InterviewSubmissionRepository submissionRepository,
            UserRepository userRepository
    ) {
        this.answerRepository = answerRepository;
        this.questionRepository = questionRepository;
        this.submissionRepository = submissionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public InterviewAnswerSubmissionResponse submit(
            String email,
            SubmitInterviewRequest request
    ) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<GeneratedQuestion> generatedQuestions =
                questionRepository.findAllByGenerationIdAndUser_Id(
                        request.generationId(),
                        user.getId()
                );

        if (generatedQuestions.isEmpty()) {
            throw new InterviewAnswerSubmissionException(
                    HttpStatus.NOT_FOUND,
                    "Interview question set was not found"
            );
        }

        Map<Long, GeneratedQuestion> questionsById = generatedQuestions.stream()
                .collect(Collectors.toMap(GeneratedQuestion::getId, Function.identity()));
        List<Long> requestedQuestionIds = request.answers().stream()
                .map(SubmitInterviewRequest.AnswerItem::questionId)
                .toList();
        Set<Long> uniqueRequestedQuestionIds = new HashSet<>(requestedQuestionIds);

        if (generatedQuestions.size() != QUESTIONS_PER_INTERVIEW
                || uniqueRequestedQuestionIds.size() != QUESTIONS_PER_INTERVIEW
                || !questionsById.keySet().equals(uniqueRequestedQuestionIds)) {
            throw new InterviewAnswerSubmissionException(
                    HttpStatus.BAD_REQUEST,
                    "Submit one answer for each of the five questions in this interview"
            );
        }

        UUID submissionId = UUID.randomUUID();
        InterviewSubmission submission = submissionRepository.save(
                new InterviewSubmission(submissionId, user, request.generationId())
        );
        List<InterviewAnswer> answers = request.answers().stream()
                .map(answer -> new InterviewAnswer(
                        submission,
                        user,
                        questionsById.get(answer.questionId()),
                        answer.answerText().strip()
                ))
                .toList();

        answerRepository.saveAll(answers);
        return new InterviewAnswerSubmissionResponse(
                submissionId,
                request.generationId(),
                answers.size(),
                answers.get(0).getSubmittedAt()
        );
    }
}
