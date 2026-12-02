import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { getCsrfToken } from "../auth/csrf.js";
import Button from "../components/Button.jsx";
import Card from "../components/Card.jsx";
import Navbar from "../components/Navbar.jsx";
import Sidebar from "../components/Sidebar.jsx";

const difficulties = [
  { value: "EASY", label: "Easy" },
  { value: "MEDIUM", label: "Medium" },
  { value: "HARD", label: "Hard" },
];

export default function GenerateInterview() {
  const navigate = useNavigate();
  const [topic, setTopic] = useState("");
  const [difficulty, setDifficulty] = useState("MEDIUM");
  const [questions, setQuestions] = useState([]);
  const [generationId, setGenerationId] = useState("");
  const [answers, setAnswers] = useState({});
  const [currentQuestionIndex, setCurrentQuestionIndex] = useState(0);
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [submissionStage, setSubmissionStage] = useState("saving");
  const [error, setError] = useState("");
  const [submissionError, setSubmissionError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setSubmissionError("");
    setQuestions([]);
    setGenerationId("");
    setAnswers({});
    setCurrentQuestionIndex(0);
    setLoading(true);

    try {
      const csrf = await getCsrfToken();
      const response = await fetch("http://localhost:8080/generateQuestions", {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ topic: topic.trim(), difficulty }),
      });
      const result = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(result?.message || "Could not generate interview questions.");
      }

      if (
        !result?.generationId
        || !Array.isArray(result.questions)
        || result.questions.length !== 5
        || result.questions.some((question) => !question.id || !question.question)
      ) {
        throw new Error("The service did not return five questions. Please try again.");
      }

      setGenerationId(result.generationId);
      setQuestions(result.questions);
      setAnswers(Object.fromEntries(result.questions.map((question) => [question.id, ""])));
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : "Could not connect to the question-generation service.",
      );
    } finally {
      setLoading(false);
    }
  }

  const currentQuestion = questions[currentQuestionIndex];
  const currentAnswer = currentQuestion ? answers[currentQuestion.id] || "" : "";
  const allAnswersEntered = questions.length === 5
    && questions.every((question) => (answers[question.id] || "").trim());

  async function handleSubmitInterview() {
    if (!allAnswersEntered || submitting) {
      return;
    }

    setSubmissionError("");
    setSubmitting(true);
    setSubmissionStage("saving");

    try {
      const saveCsrf = await getCsrfToken();
      const saveResponse = await fetch("http://localhost:8080/api/interview-answers", {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
          [saveCsrf.headerName]: saveCsrf.token,
        },
        body: JSON.stringify({
          generationId,
          answers: questions.map((question) => ({
            questionId: question.id,
            answerText: answers[question.id].trim(),
          })),
        }),
      });
      const savedInterview = await saveResponse.json().catch(() => null);

      if (!saveResponse.ok) {
        throw new Error(savedInterview?.message || "Could not save your interview answers.");
      }

      if (savedInterview?.savedAnswerCount !== 5 || !savedInterview?.submissionId) {
        throw new Error("The service did not confirm all five answers were saved.");
      }

      setSubmissionStage("evaluating");
      const evaluationCsrf = await getCsrfToken();
      const evaluationResponse = await fetch(
        `http://localhost:8080/api/interviews/${savedInterview.submissionId}/submit`,
        {
          method: "POST",
          credentials: "include",
          headers: {
            "Content-Type": "application/json",
            [evaluationCsrf.headerName]: evaluationCsrf.token,
          },
        },
      );
      const evaluationResult = await evaluationResponse.json().catch(() => null);

      if (!evaluationResponse.ok) {
        throw new Error(evaluationResult?.message || "Could not evaluate your interview answers.");
      }

      if (!Array.isArray(evaluationResult?.answers)) {
        throw new Error("The service did not return interview feedback.");
      }

      navigate(`/interviews/${encodeURIComponent(savedInterview.submissionId)}/feedback`);
    } catch (requestError) {
      setSubmissionError(
        requestError instanceof Error
          ? requestError.message
          : "Could not connect to the answer submission service.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="app-shell">
      <Navbar />
      <div className="dashboard-layout">
        <Sidebar />
        <main className="dashboard-main">
          <div className="dashboard-heading">
            <div>
              <p className="eyebrow">AI PRACTICE</p>
              <h1>Generate interview questions</h1>
              <p className="dashboard-heading__copy">
                Choose a topic and difficulty to build a focused practice set.
              </p>
            </div>
          </div>

          <Card
            eyebrow="QUESTION SETUP"
            title="What would you like to practice?"
            className="generate-interview-card"
          >
            <form className="auth-form generate-interview-form" onSubmit={handleSubmit}>
              <label className="form-field">
                <span>Interview topic</span>
                <input
                  type="text"
                  name="topic"
                  placeholder="For example, Java concurrency"
                  value={topic}
                  onChange={(event) => setTopic(event.target.value)}
                  maxLength={200}
                  required
                />
                <small>Be specific for questions tailored to your interview.</small>
              </label>

              <label className="form-field">
                <span>Difficulty</span>
                <select
                  name="difficulty"
                  value={difficulty}
                  onChange={(event) => setDifficulty(event.target.value)}
                >
                  {difficulties.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </select>
              </label>

              <Button
                type="submit"
                className="button--full"
                disabled={loading || !topic.trim()}
              >
                {loading ? "Generating questions..." : "Generate questions"}
              </Button>
            </form>

            {loading && (
              <p className="generate-status" role="status" aria-live="polite">
                <span className="generate-status__spinner" aria-hidden="true" />
                Creating five questions for your practice session...
              </p>
            )}

            {error && (
              <p className="generate-error" role="alert">
                {error}
              </p>
            )}
          </Card>

          {questions.length === 5 && currentQuestion && (
            <Card
              eyebrow={`QUESTION ${currentQuestionIndex + 1} OF ${questions.length}`}
              title={`${topic.trim()} · ${difficulty.toLowerCase()}`}
              className="generate-results-card"
            >
              <p className="generate-answer-question">{currentQuestion.question}</p>
              <label className="form-field generate-answer-field">
                <span>Your answer</span>
                <textarea
                  name={`answer-${currentQuestion.id}`}
                  rows={7}
                  maxLength={10000}
                  placeholder="Explain your approach and reasoning..."
                  value={currentAnswer}
                  onChange={(event) => {
                    setAnswers((currentAnswers) => ({
                      ...currentAnswers,
                      [currentQuestion.id]: event.target.value,
                    }));
                    setSubmissionError("");
                  }}
                  required
                />
              </label>

              <div className="generate-answer-actions">
                <Button
                  type="button"
                  variant="outline"
                  disabled={currentQuestionIndex === 0 || submitting}
                  onClick={() => setCurrentQuestionIndex((index) => index - 1)}
                >
                  Previous
                </Button>

                {currentQuestionIndex === questions.length - 1 ? (
                  <Button
                    type="button"
                    disabled={!allAnswersEntered || submitting}
                    onClick={handleSubmitInterview}
                  >
                    {submitting
                      ? submissionStage === "evaluating"
                        ? "Evaluating answers..."
                        : "Saving answers..."
                      : "Submit Interview"}
                  </Button>
                ) : (
                  <Button
                    type="button"
                    disabled={!currentAnswer.trim() || submitting}
                    onClick={() => setCurrentQuestionIndex((index) => index + 1)}
                  >
                    Next question
                  </Button>
                )}
              </div>

              {submitting && (
                <p className="generate-status" role="status" aria-live="polite">
                  {submissionStage === "evaluating"
                    ? "Evaluating your answers with AI..."
                    : "Saving your five answers..."}
                </p>
              )}
              {submissionError && (
                <p className="generate-error" role="alert">
                  {submissionError}
                </p>
              )}
            </Card>
          )}

        </main>
      </div>
    </div>
  );
}
