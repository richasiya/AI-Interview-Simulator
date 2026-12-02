import { lazy, Suspense, useEffect, useState } from "react";
import { Link, useOutletContext } from "react-router-dom";
import { getDashboardAnalytics } from "../api/analytics.js";
import Button from "../components/Button.jsx";
import Card from "../components/Card.jsx";
import InterviewSessions from "../components/InterviewSessions.jsx";
import Navbar from "../components/Navbar.jsx";
import Sidebar from "../components/Sidebar.jsx";

const AnalyticsChart = lazy(() => import("../components/AnalyticsChart.jsx"));

export default function Dashboard() {
  const user = useOutletContext();
  const [sessionCount, setSessionCount] = useState(0);
  const [analytics, setAnalytics] = useState(null);
  const [analyticsLoading, setAnalyticsLoading] = useState(true);
  const [analyticsError, setAnalyticsError] = useState("");
  const [analyticsRefresh, setAnalyticsRefresh] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function fetchAnalytics() {
      setAnalyticsLoading(true);
      setAnalyticsError("");

      try {
        const result = await getDashboardAnalytics();
        if (
          !Array.isArray(result?.topicPerformance)
          || !Array.isArray(result?.improvementTrend)
        ) {
          throw new Error("The analytics service returned an unexpected response.");
        }

        if (!cancelled) {
          setAnalytics(result);
        }
      } catch (requestError) {
        if (!cancelled) {
          const status = requestError?.response?.status;
          const message = requestError?.response?.data?.message;
          setAnalyticsError(
            status === 401
              ? "Please sign in to view your analytics."
              : message || requestError.message || "Could not load your analytics.",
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
  }, [analyticsRefresh]);

  const averageScore = analytics?.averageScore == null
    ? "—"
    : `${Number(analytics.averageScore).toFixed(1)} / 10`;
  const stats = [
    {
      label: "Total interviews",
      value: analyticsLoading ? "…" : String(analytics?.totalInterviews ?? "—"),
      detail: "Submitted interview batches",
    },
    {
      label: "Average score",
      value: analyticsLoading ? "…" : averageScore,
      detail: "Across completed answer evaluations",
    },
    {
      label: "Evaluated answers",
      value: analyticsLoading ? "…" : String(analytics?.completedEvaluations ?? "—"),
      detail: "Successfully scored answers",
    },
    {
      label: "Practice sessions",
      value: String(sessionCount),
      detail: "Your practice sessions",
    },
  ];

  const topicChartData = {
    labels: analytics?.topicPerformance.map((topic) => topic.topic) || [],
    datasets: [
      {
        label: "Average score",
        data: analytics?.topicPerformance.map((topic) => topic.averageScore) || [],
        backgroundColor: "rgba(167, 139, 250, 0.68)",
        borderColor: "#a78bfa",
        borderWidth: 1,
        borderRadius: 7,
        barThickness: 24,
      },
    ],
  };
  const trendChartData = {
    labels: analytics?.improvementTrend.map((point) => (
      new Date(point.interviewDate).toLocaleDateString(undefined, {
        month: "short",
        day: "numeric",
      })
    )) || [],
    datasets: [
      {
        label: "Average score",
        data: analytics?.improvementTrend.map((point) => point.averageScore) || [],
        borderColor: "#a78bfa",
        backgroundColor: "rgba(167, 139, 250, 0.14)",
        pointBackgroundColor: "#c4b5fd",
        pointBorderColor: "#171321",
        pointRadius: 4,
        pointHoverRadius: 6,
        borderWidth: 3,
        tension: 0.32,
        fill: true,
      },
    ],
  };

  return (
    <div className="app-shell">
      <Navbar name={user?.name || "there"} />
      <div className="dashboard-layout">
        <Sidebar />
        <main className="dashboard-main">
          <div className="dashboard-heading">
            <div>
              <p className="eyebrow">YOUR OVERVIEW</p>
              <h1>Good morning, {user?.name || "there"} <span aria-hidden="true">✦</span></h1>
              <p className="dashboard-heading__copy">
                {user?.email || "Loading your profile..."}
              </p>
              <p className="dashboard-heading__copy">
                Ready to feel more confident in your next interview?
              </p>
            </div>
            <Link className="button" to="/generate-interview">
              Start a practice session <span aria-hidden="true">→</span>
            </Link>
          </div>

          <div className="stats-grid" id="progress">
            {stats.map((stat) => (
              <Card key={stat.label} className="stat-card">
                <p className="stat-card__label">{stat.label}</p>
                <p className="stat-card__value">{stat.value}</p>
                <p className="stat-card__detail">{stat.detail}</p>
              </Card>
            ))}
          </div>

          <section className="analytics-section" id="analytics" aria-labelledby="analytics-heading">
            <div className="analytics-section__heading">
              <div>
                <p className="eyebrow">YOUR PROGRESS</p>
                <h2 id="analytics-heading">Interview analytics</h2>
                <p className="dashboard-heading__copy">
                  See how your scores change across topics and practice sessions.
                </p>
              </div>
              {analyticsError && (
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setAnalyticsRefresh((current) => current + 1)}
                  disabled={analyticsLoading}
                >
                  {analyticsLoading ? "Loading..." : "Try again"}
                </Button>
              )}
            </div>

            {analyticsLoading && (
              <Card eyebrow="ANALYTICS" title="Loading your performance">
                <p className="generate-status" role="status" aria-live="polite">
                  <span className="generate-status__spinner" aria-hidden="true" />
                  Fetching your interview statistics...
                </p>
              </Card>
            )}

            {analyticsError && !analyticsLoading && (
              <Card eyebrow="ANALYTICS" title="Your analytics are unavailable">
                <p className="generate-error" role="alert">{analyticsError}</p>
              </Card>
            )}

            {!analyticsLoading && !analyticsError && analytics && (
              <Suspense
                fallback={(
                  <Card eyebrow="ANALYTICS" title="Preparing your charts">
                    <p className="generate-status" role="status" aria-live="polite">
                      Loading chart components...
                    </p>
                  </Card>
                )}
              >
                <div className="analytics-grid">
                  <AnalyticsChart
                    title="Topic-wise performance"
                    description="Average score for completed answers in each topic."
                    type="bar"
                    data={topicChartData}
                    height={Math.max(260, Math.min(480, topicChartData.labels.length * 42))}
                    emptyMessage="Complete and submit an interview to see topic performance."
                  />
                  <AnalyticsChart
                    title="Improvement trend"
                    description="Average score per interview, ordered from oldest to newest."
                    type="line"
                    data={trendChartData}
                    emptyMessage="Complete an evaluated interview to start your trend."
                  />
                </div>
              </Suspense>
            )}
          </section>

          <div className="dashboard-content-grid">
            <InterviewSessions onSessionsChange={setSessionCount} />

            <Card eyebrow="QUICK TIP" title="Make practice a habit" className="tip-card">
              <div className="tip-card__icon" aria-hidden="true">✧</div>
              <p>
                Short, regular practice sessions can help you organize your
                thoughts and speak with confidence.
              </p>
              <a href="#progress">Explore your progress <span aria-hidden="true">→</span></a>
            </Card>
          </div>
        </main>
      </div>
    </div>
  );
}
