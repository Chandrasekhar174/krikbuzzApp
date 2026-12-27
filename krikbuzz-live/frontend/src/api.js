export const backendUrl = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '')

export async function api(path, body, token) {
  const res = await fetch(`${backendUrl}/api${path}`, {
    method: body ? 'POST' : 'GET',
    headers: {
      ...(body && { 'Content-Type': 'application/json' }),
      ...(token && { Authorization: `Bearer ${token}` })
    },
    body: body && JSON.stringify(body)
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) {
    const fallback = { 401: 'Please log in again', 409: 'Not allowed: locked or already done',
      422: 'Message blocked by moderation', 429: 'Slow down and try again' }
    throw Object.assign(new Error(fallback[res.status] || 'Something went wrong'), { status: res.status })
  }
  return data
}
