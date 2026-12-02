package com.interviewly.simulator.interview.ai;

import com.interviewly.simulator.interview.InterviewDifficulty;

import java.util.List;

@FunctionalInterface
public interface InterviewQuestionGenerator {

    List<String> generateQuestions(String topic, InterviewDifficulty difficulty);
}
