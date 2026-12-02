import { useEffect, useState } from "react";
import { Navigate, Outlet, Route, Routes, useLocation } from "react-router-dom";
import api from "./api/client.js";
import Button from "./components/Button.jsx";
import Dashboard from "./pages/Dashboard.jsx";
import GenerateInterview from "./pages/GenerateInterview.jsx";
import InterviewFeedback from "./pages/InterviewFeedback.jsx";
import Login from "./pages/Login.jsx";
import Profile from "./pages/Profile.jsx";
import Register from "./pages/Register.jsx";

function ProtectedRoute() {
  const location = useLocation();
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [unauthenticated, setUnauthenticated] = useState(false);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function verifySession() {
      setLoading(true);
      setError("");

      try {
        const { data } = await api.get("/api/users/me");
        if (!cancelled) {
          setUser(data);
          setUnauthenticated(false);
        }
      } catch (requestError) {
        if (!cancelled) {
          setUser(null);
          if (requestError.response?.status === 401) {
            setUnauthenticated(true);
          } else {
            setError("Could not verify your session. Please try again.");
          }
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    verifySession();
    return () => {
      cancelled = true;
    };
  }, [retry]);

  if (loading) {
    return <main className="profile-route-state" role="status">Checking your session...</main>;
  }

  if (unauthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  if (error) {
    return (
      <main className="profile-route-state">
        <p role="alert">{error}</p>
        <Button type="button" variant="outline" onClick={() => setRetry((value) => value + 1)}>
          Try again
        </Button>
      </main>
    );
  }

  return <Outlet context={user} />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/profile" element={<Profile />} />
      </Route>
      <Route path="/generate-interview" element={<GenerateInterview />} />
      <Route path="/interviews/:interviewId/feedback" element={<InterviewFeedback />} />
      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
