import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { getCsrfToken } from "../auth/csrf.js";
import Button from "./Button.jsx";

export default function Navbar({ name = "there" }) {
  const navigate = useNavigate();
  const [logoutError, setLogoutError] = useState("");

  async function handleLogout() {
    setLogoutError("");

    try {
      const csrf = await getCsrfToken();
      const response = await fetch("http://localhost:8080/api/auth/logout", {
        method: "POST",
        credentials: "include",
        headers: {
          [csrf.headerName]: csrf.token,
        },
      });

      if (!response.ok) {
        throw new Error(`Logout request failed with status ${response.status}`);
      }

      navigate("/login");
    } catch {
      setLogoutError("Could not sign out. Please try again.");
    }
  }

  return (
    <header className="navbar">
      <Link className="brand" to="/dashboard" aria-label="Interviewly home">
        <span className="brand__mark" aria-hidden="true">
          I
        </span>
        <span>Interviewly</span>
      </Link>

      <div className="navbar__right">
        <span className="navbar__greeting">Welcome back, {name}</span>
        <NavLink
          to="/profile"
          className={({ isActive }) => (
            `button button--outline navbar__profile-link${isActive ? " navbar__profile-link--active" : ""}`
          )}
        >
          Profile
        </NavLink>
        <Button variant="outline" type="button" onClick={handleLogout}>
          Sign out
        </Button>
      </div>
      {logoutError && <p role="alert">{logoutError}</p>}
    </header>
  );
}
