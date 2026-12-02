export async function getCsrfToken() {
  const response = await fetch("http://localhost:8080/api/auth/csrf", {
    credentials: "include",
  });

  if (!response.ok) {
    throw new Error(`CSRF request failed with status ${response.status}`);
  }

  return response.json();
}
