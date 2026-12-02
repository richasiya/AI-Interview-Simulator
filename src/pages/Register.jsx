import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Button from "../components/Button.jsx";
import { getCsrfToken } from "../auth/csrf.js";

export default function Register() {
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    setMessage("");

    try {
      const csrf = await getCsrfToken();
      const response = await fetch("http://localhost:8080/api/auth/register", {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ name, email, password }),
      });
      const result = await response.json();

      if (!response.ok) {
        setMessage(result.message || "Registration failed.");
        return;
      }

      navigate("/login", {
        replace: true,
        state: { registrationMessage: "Account created. Please sign in." },
      });
    } catch {
      setMessage("Could not connect to the authentication service.");
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card" aria-labelledby="register-title">
        <Link className="brand auth-card__brand" to="/dashboard">
          <span className="brand__mark" aria-hidden="true">
            I
          </span>
          <span>Interviewly</span>
        </Link>
        <p className="auth-card__eyebrow">GET STARTED</p>
        <h1 id="register-title">Create your account</h1>
        <p className="auth-card__description">
          Set up your space and make your next interview count.
        </p>

        <form className="auth-form" onSubmit={handleSubmit}>
          <label className="form-field">
            <span>Full name</span>
            <input
              autoComplete="name"
              type="text"
              name="name"
              placeholder="Alex Morgan"
              value={name}
              onChange={(event) => setName(event.target.value)}
              required
            />
          </label>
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
              autoComplete="new-password"
              type="password"
              name="password"
              placeholder="Create a password"
              minLength={12}
              maxLength={72}
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
            <small>Use 12 to 72 characters.</small>
          </label>
          <Button type="submit" className="button--full">
            Create account
          </Button>
        </form>

        {message && (
          <p className="form-message" role="status">
            {message}
          </p>
        )}
        <p className="auth-card__footer">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </section>
    </main>
  );
}
