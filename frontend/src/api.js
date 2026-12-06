export class ApiError extends Error {
  constructor(message, status = null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

function getErrorMessage(payload) {
  if (typeof payload === 'string' && payload.trim()) {
    return payload.trim()
  }

  if (payload && typeof payload === 'object') {
    for (const key of ['detail', 'message', 'error', 'title']) {
      if (typeof payload[key] === 'string' && payload[key].trim()) {
        return payload[key].trim()
      }
    }
  }

  return null
}

export async function requestJson(path, { method = 'GET', body, headers = {} } = {}) {
  let response

  try {
    response = await fetch(path, {
      method,
      headers: {
        Accept: 'application/json',
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...headers,
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    })
  } catch (error) {
    if (error instanceof TypeError) {
      throw new ApiError('Unable to reach the service. Check the connection and try again.')
    }
    throw error
  }

  const responseText = await response.text()
  const contentType = response.headers.get('content-type')?.toLowerCase() ?? ''
  let payload = null

  if (responseText && contentType.includes('json')) {
    try {
      payload = JSON.parse(responseText)
    } catch {
      if (response.ok) {
        throw new ApiError('The service returned invalid JSON.', response.status)
      }
    }
  } else if (responseText && contentType.startsWith('text/plain')) {
    payload = responseText
  }

  if (!response.ok) {
    throw new ApiError(
      getErrorMessage(payload) ?? `The request failed with status ${response.status}.`,
      response.status,
    )
  }

  return payload
}
