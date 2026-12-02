import { useEffect, useState } from "react";
import { useOutletContext } from "react-router-dom";
import api from "../api/client.js";
import Button from "../components/Button.jsx";
import Card from "../components/Card.jsx";
import Navbar from "../components/Navbar.jsx";
import Sidebar from "../components/Sidebar.jsx";

function getInitials(name = "") {
  return name
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join("") || "U";
}

function formatJoinedDate(createdAt) {
  if (!createdAt) {
    return "Not available";
  }

  const date = new Date(createdAt);
  return Number.isNaN(date.getTime())
    ? "Not available"
    : date.toLocaleDateString(undefined, { year: "numeric", month: "long", day: "numeric" });
}

export default function Profile() {
  const user = useOutletContext();
  const [analytics, setAnalytics] = useState(null);
  const [analyticsLoading, setAnalyticsLoading] = useState(true);
  const [analyticsError, setAnalyticsError] = useState("");
  const [analyticsRetry, setAnalyticsRetry] = useState(0);

  useEffect(() => {
    if (user?.role !== "STUDENT") {
      setAnalyticsLoading(false);
      return undefined;
    }

    let cancelled = false;

    async function fetchAnalytics() {
      setAnalyticsLoading(true);
      setAnalyticsError("");

      try {
        const { data } = await api.get("/api/analytics/dashboard");
        if (!cancelled) {
          setAnalytics(data);
        }
      } catch (requestError) {
        if (!cancelled) {
          const status = requestError.response?.status;
          const message = requestError.response?.data?.message;
          setAnalyticsError(
            status === 401
              ? "Your session has expired. Please sign in again."
              : message || "Could not load your interview statistics.",
          );
        }
      } finally {
        if (!cancelled) {
          setAnalyticsLoading(false);
        }
      }
    }

    fetchAnalytics();
    return () => {
      cancelled = true;
    };
  }, [analyticsRetry, user?.role]);

  const role = user?.role === "ADMIN" ? "Admin" : "Student";
  const averageScore = analytics?.averageScore == null
    ? "—"
    : `${Number(analytics.averageScore).toFixed(1)} / 10`;

  return (
    <div className="app-shell">
      <Navbar name={user?.name || "there"} />
      <div className="dashboard-layout">
        <Sidebar />
        <main className="dashboard-main profile-main">
          <div className="dashboard-heading">
            <div>
              <p className="eyebrow">YOUR ACCOUNT</p>
              <h1>Profile</h1>
              <p className="dashboard-heading__copy">
                Your account details and interview progress.
              </p>
            </div>
          </div>

          <div className="profile-grid">
            <Card eyebrow="PERSONAL DETAILS" title="Your profile" className="profile-card">
              <div className="profile-identity">
                <div className="profile-avatar" aria-label={`${user?.name || "User"} initials`}>
                  {getInitials(user?.name)}
                </div>
                <div>
                  <h3 className="profile-name">{user?.name || "Name unavailable"}</h3>
                  <p className="profile-email">{user?.email || "Email unavailable"}</p>
                </div>
              </div>
              <dl className="profile-details">
                <div>
                  <dt>Role</dt>
                  <dd>{role}</dd>
                </div>
                <div>
                  <dt>Joined</dt>
                  <dd>
                    <time dateTime={user?.createdAt || undefined}>
                      {formatJoinedDate(user?.createdAt)}
                    </time>
                  </dd>
                </div>
              </dl>
            </Card>

            <Card eyebrow="YOUR PROGRESS" title="Interview statistics" className="profile-card">
              {analyticsLoading ? (
                <p className="generate-status" role="status">
                  <span className="generate-status__spinner" aria-hidden="true" />
                  Loading your interview statistics...
                </p>
              ) : analyticsError ? (
                <div>
                  <p className="generate-error" role="alert">{analyticsError}</p>
                  <Button
                    variant="outline"
                    type="button"
                    onClick={() => setAnalyticsRetry((value) => value + 1)}
                  >
                    Try again
                  </Button>
                </div>
              ) : user?.role !== "STUDENT" ? (
                <p className="profile-empty" role="status">
                  Interview statistics are not available for Admin accounts.
                </p>
              ) : !analytics ? (
                <p className="profile-empty" role="status">
                  Interview statistics are not available yet.
                </p>
              ) : (
                <>
                  <div className="profile-stats">
                    <div className="profile-stat">
                      <span>Total interviews</span>
                      <strong>{analytics.totalInterviews}</strong>
                    </div>
                    <div className="profile-stat">
                      <span>Average score</span>
                      <strong>{averageScore}</strong>
                    </div>
                  </div>
                  {analytics.totalInterviews === 0 && (
                    <p className="profile-empty">
                      No interviews yet. Start a practice session to see your progress here.
                    </p>
                  )}
                </>
              )}
            </Card>
          </div>
        </main>
      </div>
    </div>
  );
}
