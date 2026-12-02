import { useEffect, useState } from "react";
import { getCsrfToken } from "../auth/csrf.js";
import Button from "./Button.jsx";
import Card from "./Card.jsx";

const difficulties = [
  { value: "EASY", label: "Easy" },
  { value: "MEDIUM", label: "Medium" },
  { value: "HARD", label: "Hard" },
];

export default function InterviewSessions({ onSessionsChange }) {
  const [topic, setTopic] = useState("");
  const [difficulty, setDifficulty] = useState("MEDIUM");
  const [sessions, setSessions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [formMessage, setFormMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    onSessionsChange(sessions.length);
  }, [onSessionsChange, sessions.length]);

  useEffect(() => {
    let cancelled = false;

    async function fetchSessions() {
      try {
        const response = await fetch("http://localhost:8080/api/interview-sessions", {
          credentials: "include",
        });

        if (response.status === 401) {
          if (!cancelled) {
            setLoadError("Please sign in to view your interview sessions.");
          }
          return;
        }

        if (!response.ok) {
          throw new Error(`Session request failed with status ${response.status}`);
        }

        const result = await response.json();
        if (!cancelled) {
          setSessions(result);
        }
      } catch {
        if (!cancelled) {
          setLoadError("Could not load your interview sessions.");
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    fetchSessions();

    return () => {
      cancelled = true;
    };
  }, [onSessionsChange]);

  async function handleSubmit(event) {
    event.preventDefault();
    setFormMessage("");
    setSubmitting(true);

    try {
      const csrf = await getCsrfToken();
      const response = await fetch("http://localhost:8080/api/interview-sessions", {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ topic: topic.trim(), difficulty }),
      });
      const result = await response.json();

      if (!response.ok) {
        setFormMessage(result.message || "Could not create the interview session.");
        return;
      }

      setSessions((currentSessions) => [result, ...currentSessions]);
      setTopic("");
      setDifficulty("MEDIUM");
      setFormMessage("Interview session created.");
    } catch {
      setFormMessage("Could not connect to the interview session service.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Card
      eyebrow="PRACTICE"
      title="Interview sessions"
      className="welcome-card"
      id="sessions"
    >
      <form className="auth-form interview-session-form" onSubmit={handleSubmit}>
        <label className="form-field">
          <span>Topic</span>
          <input
            type="text"
            name="topic"
            value={topic}
            onChange={(event) => setTopic(event.target.value)}
            maxLength={200}
            required
          />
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
          disabled={submitting || loading}
        >
          {submitting ? "Creating..." : "Create session"}
        </Button>
      </form>

      {formMessage && (
        <p className="form-message" role="status">
          {formMessage}
        </p>
      )}

      <div className="interview-session-list" aria-live="polite">
        <h3 className="interview-session-list__heading">Your sessions</h3>
        {loading ? (
          <p>Loading sessions...</p>
        ) : loadError ? (
          <p>{loadError}</p>
        ) : sessions.length === 0 ? (
          <p>No sessions yet. Create one to get started.</p>
        ) : (
          <ul className="interview-session-list__items">
            {sessions.map((session) => (
              <li className="interview-session-list__item" key={session.id}>
                <p className="interview-session-list__topic">{session.topic}</p>
                <p className="interview-session-list__details">
                  {session.difficulty.toLowerCase()} ·{" "}
                  <time dateTime={session.createdAt}>
                    {new Date(session.createdAt).toLocaleString()}
                  </time>
                </p>
              </li>
            ))}
          </ul>
        )}
      </div>
    </Card>
  );
}
