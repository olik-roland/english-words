// Small helper for talking to the Spring Boot REST API (everything under /api).
// The browser sends the session cookie automatically, so the server knows whose game it is.

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || `Something went wrong (error ${status}). Please try again.`)
    this.status = status
    this.body = body
  }
}

async function request(method, url, body) {
  let response
  try {
    response = await fetch('/api' + url, {
      method,
      headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch {
    throw new ApiError(0, { message: 'Could not reach the server. Is the app running?' })
  }
  const text = await response.text()
  let data = null
  try {
    data = text ? JSON.parse(text) : null
  } catch {
    data = null
  }
  if (!response.ok) {
    throw new ApiError(response.status, data)
  }
  return data
}

export const api = {
  get: url => request('GET', url),
  post: (url, body = {}) => request('POST', url, body),
  del: url => request('DELETE', url)
}

/** The page address of a game, e.g. "/games/quiz". */
export const gameUrl = game => `/games/${game.key}`
