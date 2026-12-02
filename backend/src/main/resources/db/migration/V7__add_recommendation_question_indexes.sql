CREATE INDEX idx_generated_questions_recommendation_lookup
    ON generated_questions (user_id, topic, difficulty, generation_id);

CREATE INDEX idx_interview_answers_generated_question_id
    ON interview_answers (generated_question_id);
