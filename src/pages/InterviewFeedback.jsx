import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import Card from "../components/Card.jsx";
import Navbar from "../components/Navbar.jsx";
import Sidebar from "../components/Sidebar.jsx";

function FeedbackList({ title, items }) {
  return (
    <section className="feedback-list">
      <h3>{title}</h3>
      {items?.length ? (
        <ul>
          {items.map((item, index) => (
            <li key={`${title}-${index}`}>{item}</li>
          ))}
        </ul>
      ) : (
        <p>No items returned.</p>
      )}
    </section>
  );
}

export default function InterviewFeedback() {
  const { interviewId } = useParams();
  const [feedback, setFeedback] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function loadFeedback() {
      try {
        const response = await fetch(
          `http://localhost:8080/api/interviews/${encodeURIComponent(interviewId)}/feedback`,
          { credentials: "include" },
        );
        const result = await response.json().catch(() => null);

        if (!response.ok) {
          throw new Error(result?.message || "Could not load interview feedback.");
        }

        if (!Array.isArray(result?.answers)) {
          throw new Error("The service returned invalid interview feedback.");
        }

        if (!cancelled) {
          setFeedback(result);
        }
      } catch (requestError) {
        if (!cancelled) {
          setError(
            requestError instanceof Error
              ? requestError.message
              : "Could not connect to the feedback service.",
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadFeedback();
    return () => {
      cancelled = true;
    };
  }, [interviewId]);

  const averageScore = feedback?.overallAverageScore == null
    ? "—"
    : `${Number(feedback.overallAverageScore).toFixed(1)} / 10`;

  return (
    <div className="app-shell">
      <Navbar />
      <div className="dashboard-layout">
        <Sidebar />
        <main className="dashboard-main">
          <div className="dashboard-heading">
            <div>
              <p className="eyebrow">AI PRACTICE</p>
              <h1>Interview feedback</h1>
              <p className="dashboard-heading__copy">
                Review your answer scores and specific suggestions for improvement.
              </p>
            </div>
          </div>

          {loading && (
            <Card eyebrow="EVALUATION" title="Loading your feedback">
              <p className="generate-status" role="status" aria-live="polite">
                <span className="generate-status__spinner" aria-hidden="true" />
                Retrieving your interview results...
              </p>
            </Card>
          )}

          {error && (
            <Card eyebrow="EVALUATION" title="Feedback could not be loaded">
              <p className="generate-error" role="alert">{error}</p>
            </Card>
          )}

          {!loading && !error && feedback && (
            <>
              <Card
                eyebrow={`INTERVIEW ${feedback.status.toUpperCase()}`}
                title="Your overall result"
                className="feedback-summary-card"
              >
                <p className="feedback-average">{averageScore}</p>
                <p className="dashboard-heading__copy">
                  Average score across completed answer evaluations.
                </p>
              </Card>

              {feedback.answers.map((answer, index) => (
                <Card
                  key={answer.answerId}
                  eyebrow={`QUESTION ${index + 1}`}
                  title={answer.question}
                  className="feedback-answer-card"
                >
                  <div className="feedback-student-answer">
                    <h3>Your answer</h3>
                    <p>{answer.answerText}</p>
                  </div>

                  {answer.evaluation?.status === "completed" ? (
                    <>
                      <p className="feedback-score">
                        Score: <strong>{Number(answer.evaluation.score).toFixed(1)} / 10</strong>
                      </p>
                      <div className="feedback-details">
                        <FeedbackList title="Strengths" items={answer.evaluation.strengths} />
                        <FeedbackList title="Areas to improve" items={answer.evaluation.weaknesses} />
                        <FeedbackList title="Suggestions" items={answer.evaluation.suggestions} />
                      </div>
                    </>
                  ) : (
                    <p className="generate-error" role="status">
                      {answer.evaluation?.status === "failed"
                        || (!answer.evaluation && feedback.status === "failed")
                        ? "This answer could not be evaluated. You can review the rest of your feedback."
                        : answer.evaluation?.status === "pending"
                          ? "Evaluation is still pending for this answer."
                          : "No evaluation is available for this answer yet."}
                    </p>
                  )}
                </Card>
              ))}
            </>
          )}
        </main>
      </div>
    </div>
  );
}
