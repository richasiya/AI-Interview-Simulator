import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import Button from "../components/Button.jsx";
import { getCsrfToken } from "../auth/csrf.js";

export default function Login() {
  const location = useLocation();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState(
    location.state?.registrationMessage || "",
  );
  const [csrfToken, setCsrfToken] = useState("");
  const [csrfHeaderName, setCsrfHeaderName] = useState("");

  useEffect(() => {
    let cancelled = false;

    getCsrfToken()
      .then((csrf) => {
        if (!cancelled) {
          setCsrfToken(csrf.token);
          setCsrfHeaderName(csrf.headerName);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setMessage("Could not connect to the authentication service.");
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();

    if (!csrfToken || !csrfHeaderName) {
      setMessage("The security token is not ready. Please try again.");
      return;
    }

    setMessage("");

    try {
      const response = await fetch("http://localhost:8080/api/auth/login", {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
          [csrfHeaderName]: csrfToken,
        },
        body: JSON.stringify({ email, password }),
      });
      const result = await response.json();

      if (!response.ok) {
        setMessage(result.message || "Sign-in failed.");
        return;
      }

      setMessage(`Signed in as ${result.email}.`);
    } catch {
      setMessage("Could not connect to the authentication service.");
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card" aria-labelledby="login-title">
        <Link className="brand auth-card__brand" to="/dashboard">
          <span className="brand__mark" aria-hidden="true">
            I
          </span>
          <span>Interviewly</span>
        </Link>
        <p className="auth-card__eyebrow">WELCOME BACK</p>
        <h1 id="login-title">Sign in to your account</h1>
        <p className="auth-card__description">
          Pick up where you left off and keep building your confidence.
        </p>

        <form className="auth-form" onSubmit={handleSubmit}>
          <label className="form-field">
            <span>Email address</span>
            <input
              autoComplete="email"
              type="email"
              name="email"
              placeholder="you@example.com"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              required
            />
          </label>
          <label className="form-field">
            <span>Password</span>
            <input
              autoComplete="current-password"
              type="password"
              name="password"
              placeholder="Enter your password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
          </label>
          <Button type="submit" className="button--full">
            Sign in
          </Button>
        </form>

        {message && (
          <p className="form-message" role="status">
            {message}
          </p>
        )}
        <p className="auth-card__footer">
          New to Interviewly? <Link to="/register">Create an account</Link>
        </p>
      </section>
    </main>
  );
}
