import api from "./client.js";

export async function getDashboardAnalytics() {
  const { data } = await api.get("/api/analytics/dashboard");
  return data;
}
