import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError, requestJson } from './api'

const SESSION_STORAGE_KEY = 'entreprise-chat-session'
const REFRESH_EARLY_MS = 60_000

function createSession(response, userId) {
  if (
    !response
    || typeof response.access_token !== 'string'
    || !response.access_token
    || typeof response.refresh_token !== 'string'
    || !response.refresh_token
    || typeof response.token_type !== 'string'
    || !response.token_type
    || !Number.isFinite(response.access_token_expires_in)
    || response.access_token_expires_in <= 0
    || !Number.isFinite(response.refresh_token_expires_in)
    || response.refresh_token_expires_in <= 0
    || typeof userId !== 'string'
    || !userId
  ) {
    throw new ApiError('The auth service returned incomplete session details.')
  }

  return {
    accessToken: response.access_token,
    refreshToken: response.refresh_token,
    tokenType: response.token_type,
    accessTokenExpiresIn: response.access_token_expires_in,
    refreshTokenExpiresIn: response.refresh_token_expires_in,
    accessTokenExpiresAt: Date.now() + response.access_token_expires_in * 1000,
    userId,
  }
}

function persistRefreshSession(session) {
  try {
    sessionStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify({
      refresh_token: session.refreshToken,
      user_id: session.userId,
    }))
  } catch {
    throw new ApiError('This browser could not save the refresh token for this tab.')
  }
}

function removePersistedSession() {
  try {
    sessionStorage.removeItem(SESSION_STORAGE_KEY)
  } catch {
    throw new ApiError('This browser could not clear the saved session.')
  }
}

async function exchangeRefreshToken(refreshToken, userId) {
  const response = await requestJson('/api/auth/refresh', {
    method: 'POST',
    body: { refresh_token: refreshToken },
  })

  return createSession(response, userId)
}

export function useAuthSession() {
  const [session, setSession] = useState(null)
  const [isRestoring, setIsRestoring] = useState(true)
  const [notice, setNotice] = useState('')
  const sessionRef = useRef(null)
  const refreshPromiseRef = useRef(null)
  const restoreStartedRef = useRef(false)

  const clearSession = useCallback((message = '') => {
    sessionRef.current = null
    refreshPromiseRef.current = null
    setSession(null)
    setNotice(message)

    try {
      removePersistedSession()
    } catch (error) {
      const detail = error instanceof Error ? error.message : 'Saved session cleanup failed.'
      setNotice(message ? `${message} ${detail}` : detail)
    }
  }, [])

  const establishSession = useCallback((response) => {
    const nextSession = createSession(response, response?.user_id)
    persistRefreshSession(nextSession)
    sessionRef.current = nextSession
    refreshPromiseRef.current = null
    setSession(nextSession)
    setNotice('')
  }, [])

  useEffect(() => {
    if (restoreStartedRef.current) {
      return
    }
    restoreStartedRef.current = true

    async function restoreSession() {
      try {
        const stored = sessionStorage.getItem(SESSION_STORAGE_KEY)
        if (!stored) {
          return
        }

        const savedSession = JSON.parse(stored)
        if (
          typeof savedSession.refresh_token !== 'string'
          || !savedSession.refresh_token
          || typeof savedSession.user_id !== 'string'
          || !savedSession.user_id
        ) {
          throw new ApiError('The saved session is incomplete.')
        }

        const restoredSession = await exchangeRefreshToken(
          savedSession.refresh_token,
          savedSession.user_id,
        )
        persistRefreshSession(restoredSession)
        sessionRef.current = restoredSession
        setSession(restoredSession)
      } catch (error) {
        let detail = error instanceof Error ? error.message : 'An unexpected session error occurred.'
        try {
          removePersistedSession()
        } catch (cleanupError) {
          const cleanupDetail = cleanupError instanceof Error
            ? cleanupError.message
            : 'Saved session cleanup failed.'
          detail = `${detail} ${cleanupDetail}`
        }
        setNotice(`Could not restore the saved session. Please sign in again. ${detail}`)
      } finally {
        setIsRestoring(false)
      }
    }

    restoreSession()
  }, [])

  const refreshSession = useCallback(() => {
    if (refreshPromiseRef.current) {
      return refreshPromiseRef.current
    }

    const currentSession = sessionRef.current
    if (!currentSession) {
      return Promise.reject(new ApiError('There is no active session to refresh.'))
    }

    const refreshPromise = exchangeRefreshToken(
      currentSession.refreshToken,
      currentSession.userId,
    )
      .then((refreshedSession) => {
        if (sessionRef.current !== currentSession) {
          throw new ApiError('The session changed while its token was refreshing.')
        }
        persistRefreshSession(refreshedSession)
        sessionRef.current = refreshedSession
        setSession(refreshedSession)
        setNotice('')
        return refreshedSession
      })
      .catch((error) => {
        if (sessionRef.current === currentSession) {
          clearSession('Your session could not be refreshed. Please sign in again.')
        }
        throw error
      })

    refreshPromiseRef.current = refreshPromise
    refreshPromise.then(
      () => {
        if (refreshPromiseRef.current === refreshPromise) {
          refreshPromiseRef.current = null
        }
      },
      () => {
        if (refreshPromiseRef.current === refreshPromise) {
          refreshPromiseRef.current = null
        }
      },
    )

    return refreshPromise
  }, [clearSession])

  useEffect(() => {
    if (!session) {
      return undefined
    }

    const scheduledSession = session
    const delay = Math.max(
      0,
      scheduledSession.accessTokenExpiresAt - Date.now() - REFRESH_EARLY_MS,
    )
    const timeoutId = window.setTimeout(() => {
      refreshSession().catch((error) => {
        if (sessionRef.current !== scheduledSession) {
          return
        }
        const detail = error instanceof Error ? error.message : 'An unexpected refresh error occurred.'
        setNotice(`Automatic refresh failed. Please sign in again. ${detail}`)
      })
    }, delay)

    return () => window.clearTimeout(timeoutId)
  }, [session, refreshSession])

  const authenticatedRequest = useCallback(async (path, options = {}) => {
    const initialSession = sessionRef.current
    if (!initialSession) {
      throw new ApiError('You must sign in to load this data.')
    }

    function sendWithSession(currentSession) {
      return requestJson(path, {
        ...options,
        headers: {
          ...options.headers,
          Authorization: `${currentSession.tokenType} ${currentSession.accessToken}`,
        },
      })
    }

    try {
      return await sendWithSession(initialSession)
    } catch (error) {
      if (!(error instanceof ApiError) || error.status !== 401) {
        throw error
      }

      const latestSession = sessionRef.current
      if (!latestSession) {
        throw error
      }

      const refreshedSession = latestSession.accessToken !== initialSession.accessToken
        ? latestSession
        : await refreshSession()

      try {
        return await sendWithSession(refreshedSession)
      } catch (retryError) {
        if (
          retryError instanceof ApiError
          && retryError.status === 401
          && sessionRef.current === refreshedSession
        ) {
          clearSession('Your session expired. Please sign in again.')
        }
        throw retryError
      }
    }
  }, [clearSession, refreshSession])

  return {
    session,
    isRestoring,
    notice,
    establishSession,
    clearSession,
    authenticatedRequest,
  }
}
