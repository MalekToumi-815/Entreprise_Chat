import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { ApiError, requestJson } from './api'
import { useAuthSession } from './authSession'
import './App.css'

const chatPreviews = [
  { title: 'The Foundry', detail: 'Group · 5 members', initials: 'F', active: true, unread: '2' },
  { title: 'Matchday notes', detail: 'Group · 8 members', initials: 'M' },
  { title: 'Alex Morgan', detail: 'Private chat', initials: 'AM' },
  { title: 'Weekend plans', detail: 'Group · 3 members', initials: 'W' },
]

const memberPreviews = [
  { name: 'Riley Morgan', role: 'Admin', initials: 'RM', color: 'gold' },
  { name: 'Jordan Lee', role: 'Member', initials: 'JL', color: 'blue' },
  { name: 'Sam Rivera', role: 'Member', initials: 'SR', color: 'rose' },
  { name: 'Taylor Quinn', role: 'Member', initials: 'TQ', color: 'green' },
  { name: 'You', role: 'Member', initials: 'YO', color: 'violet' },
]

const EMPTY_ACCOUNT_DATA = { status: 'idle', user: null, chats: [], error: '' }

function App() {
  const [showPreview, setShowPreview] = useState(false)
  const [accountData, setAccountData] = useState(EMPTY_ACCOUNT_DATA)
  const accountLoadRef = useRef(null)
  const accountLoadVersionRef = useRef(0)
  const {
    session: authSession,
    isRestoring,
    notice,
    establishSession,
    clearSession,
    authenticatedRequest,
  } = useAuthSession()

  const loadAccountData = useCallback((userId) => {
    const activeLoad = accountLoadRef.current
    if (activeLoad?.userId === userId) {
      return activeLoad.promise
    }

    const promise = Promise.all([
      authenticatedRequest(`/api/users/${encodeURIComponent(userId)}`),
      authenticatedRequest(`/api/chats/my?userId=${encodeURIComponent(userId)}`),
    ]).then(([user, chats]) => {
      if (
        !user
        || typeof user.id !== 'string'
        || user.id !== userId
        || typeof user.nickname !== 'string'
        || typeof user.mail !== 'string'
      ) {
        throw new ApiError('The user service returned an invalid profile.')
      }

      if (
        !Array.isArray(chats)
        || chats.some((chat) => (
          !chat
          || typeof chat.id !== 'string'
          || !['GROUP', 'PRIVATE'].includes(chat.type)
          || typeof chat.adminId !== 'string'
          || typeof chat.title !== 'string'
        ))
      ) {
        throw new ApiError('The chat service returned an invalid chat list.')
      }

      return { user, chats }
    })

    const load = { userId, promise }
    accountLoadRef.current = load
    promise.then(
      () => {
        if (accountLoadRef.current === load) {
          accountLoadRef.current = null
        }
      },
      () => {
        if (accountLoadRef.current === load) {
          accountLoadRef.current = null
        }
      },
    )
    return promise
  }, [authenticatedRequest])

  const sessionUserId = authSession?.userId
  useEffect(() => {
    if (!sessionUserId) {
      return undefined
    }

    let cancelled = false
    loadAccountData(sessionUserId).then((data) => {
      if (!cancelled) {
        setAccountData({ status: 'ready', userId: sessionUserId, ...data, error: '' })
      }
    }).catch((error) => {
      if (!cancelled) {
        const message = error instanceof Error ? error.message : 'Account data could not be loaded.'
        setAccountData({ status: 'error', userId: sessionUserId, user: null, chats: [], error: message })
      }
    })
    return () => {
      cancelled = true
    }
  }, [sessionUserId, loadAccountData])

  function retryAccountData() {
    if (authSession) {
      const { userId } = authSession
      const requestVersion = accountLoadVersionRef.current
      setAccountData({
        status: 'loading',
        userId,
        user: null,
        chats: [],
        error: '',
      })
      loadAccountData(userId).then((data) => {
        if (accountLoadVersionRef.current === requestVersion) {
          setAccountData({ status: 'ready', userId, ...data, error: '' })
        }
      }).catch((error) => {
        if (accountLoadVersionRef.current === requestVersion) {
          const message = error instanceof Error ? error.message : 'Account data could not be loaded.'
          setAccountData({ status: 'error', userId, user: null, chats: [], error: message })
        }
      })
    }
  }

  function handleAuthenticated(response) {
    accountLoadVersionRef.current += 1
    setAccountData(EMPTY_ACCOUNT_DATA)
    establishSession(response)
  }

  function handleSignOut() {
    accountLoadVersionRef.current += 1
    clearSession()
  }

  const handleChatCreated = useCallback((chat) => {
    setAccountData((current) => {
      if (current.status !== 'ready') {
        return current
      }

      return {
        ...current,
        chats: [chat, ...current.chats.filter((existingChat) => existingChat.id !== chat.id)],
      }
    })
  }, [])

  const workspaceAccountData = authSession
    ? accountData.userId === authSession.userId
      ? accountData
      : { status: 'loading', user: null, chats: [], error: '' }
    : EMPTY_ACCOUNT_DATA

  if (isRestoring) {
    return <SessionRestoring />
  }

  if (authSession) {
    return (
      <ChatPreview
        session={authSession}
        accountData={workspaceAccountData}
        onRetry={retryAccountData}
        onBack={handleSignOut}
        authenticatedRequest={authenticatedRequest}
        onChatCreated={handleChatCreated}
      />
    )
  }

  if (showPreview) {
    return <ChatPreview onBack={() => setShowPreview(false)} />
  }

  return (
    <AuthPreview
      onPreview={() => setShowPreview(true)}
      initialNotice={notice}
      onAuthenticated={handleAuthenticated}
    />
  )
}

function SessionRestoring() {
  return (
    <div className="screen auth-screen">
      <header className="app-bar auth-bar"><Brand /></header>
      <main className="session-loading" role="status" aria-live="polite">
        Restoring your session...
      </main>
    </div>
  )
}

function Brand() {
  return (
    <div className="brand-lockup">
      <span className="brand-mark" aria-hidden="true">EC</span>
      <span className="brand-name">ENTREPRISE<span>CHAT</span></span>
    </div>
  )
}

function AuthPreview({ onPreview, onAuthenticated, initialNotice }) {
  const [activeForm, setActiveForm] = useState('login')
  const [feedback, setFeedback] = useState(() => (
    initialNotice ? { kind: 'error', message: initialNotice } : null
  ))
  const isPending = feedback?.kind === 'pending'
  const loginEmailRef = useRef(null)
  const signupNicknameRef = useRef(null)
  const hasMountedRef = useRef(false)

  useEffect(() => {
    if (hasMountedRef.current) {
      const input = activeForm === 'login' ? loginEmailRef.current : signupNicknameRef.current
      input?.focus({ preventScroll: true })
    }

    hasMountedRef.current = true
  }, [activeForm])

  function switchForm(form) {
    setFeedback(null)
    setActiveForm(form)
  }

  async function handleSubmit(event) {
    event.preventDefault()

    const form = event.currentTarget
    const nickname = form.elements.namedItem('nickname')
    if (nickname) {
      const trimmedNickname = nickname.value.trim()
      nickname.setCustomValidity(
        trimmedNickname.length >= 3 ? '' : 'Nickname must contain at least 3 characters.',
      )
    }

    if (!form.reportValidity()) {
      setFeedback({
        kind: 'error',
        message: 'Please check the highlighted fields.',
      })
      return
    }

    const formData = new FormData(form)
    const email = String(formData.get('email') ?? '').trim()
    const password = String(formData.get('password') ?? '')
    let accountCreated = false

    setFeedback({
      kind: 'pending',
      message: activeForm === 'signup' ? 'Creating your account...' : 'Signing you in...',
    })

    try {
      if (activeForm === 'signup') {
        await requestJson('/api/auth/signup', {
          method: 'POST',
          body: {
            nickname: String(formData.get('nickname') ?? '').trim(),
            mail: email,
            password,
          },
        })
        accountCreated = true
      }

      const session = await requestJson('/api/auth/login', {
        method: 'POST',
        body: { email, password },
      })

      onAuthenticated(session)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'An unexpected error occurred.'
      const signupNote = accountCreated
        ? 'Account created, but automatic sign-in failed. Switch to sign in and try again. '
        : ''
      setFeedback({ kind: 'error', message: `${signupNote}${message}` })
    }
  }

  return (
    <div className="screen auth-screen">
      <header className="app-bar auth-bar">
        <Brand />
        <span className="bar-caption">A PRIVATE SPACE FOR YOUR PEOPLE</span>
      </header>

      <main className="auth-layout">
        <section className="auth-intro" aria-labelledby="welcome-title">
          <p className="eyebrow">YOUR CIRCLE. YOUR CONVERSATION.</p>
          <h1 id="welcome-title">Good conversations.<br /><span>Great company.</span></h1>
          <p className="intro-copy">
            A quieter corner for the people you want to keep close.
            Pick up where the group left off.
          </p>
          <div className="edition-mark">
            <span className="edition-line" />
            <span>EST. FOR THE INNER CIRCLE</span>
          </div>
        </section>

        <section className="auth-card-scene" aria-label="Account access">
          <div className={`auth-card-flipper${activeForm === 'signup' ? ' is-signup' : ''}`}>
            <div
              className="auth-card-face access-card"
              id="login-face"
              aria-hidden={activeForm !== 'login'}
              inert={activeForm !== 'login'}
            >
              <div className="card-topline">
                <span>MEMBER ACCESS</span>
                <span>EC / 001</span>
              </div>
              <p className="eyebrow card-eyebrow">THE CONVERSATION STARTS HERE</p>
              <h2 id="login-card-title">Welcome back.</h2>
              <p className="card-copy">Sign in to find your people.</p>

              <form className="auth-form" aria-labelledby="login-card-title" noValidate onSubmit={handleSubmit}>
                <fieldset className="auth-fields" disabled={isPending}>
                  <label className="auth-field" htmlFor="login-email">
                    Email
                    <input
                      ref={loginEmailRef}
                      id="login-email"
                      name="email"
                      type="email"
                      autoComplete="email"
                      placeholder="you@example.com"
                      required
                      maxLength={254}
                      onInput={() => setFeedback(null)}
                    />
                  </label>
                  <label className="auth-field" htmlFor="login-password">
                    Password
                    <input
                      id="login-password"
                      name="password"
                      type="password"
                      autoComplete="current-password"
                      placeholder="Your password"
                      required
                      minLength={8}
                      maxLength={100}
                      onInput={() => setFeedback(null)}
                    />
                  </label>
                </fieldset>
                <div className="auth-feedback-slot" aria-live="polite" aria-atomic="true">
                  {activeForm === 'login' && feedback && (
                    <p className={`auth-feedback auth-feedback--${feedback.kind}`}
                      role={feedback.kind === 'error' ? 'alert' : 'status'}>
                      {feedback.message}
                    </p>
                  )}
                </div>
                <button className="button-gold auth-submit" type="submit" disabled={isPending} aria-busy={isPending}>
                  {isPending ? 'Signing in...' : 'Sign in'}
                  <span aria-hidden="true">-&gt;</span>
                </button>
              </form>

              <p className="auth-switch">
                New to the circle?{' '}
                <button type="button" disabled={isPending} onClick={() => switchForm('signup')} aria-controls="signup-face">
                  Create an account
                </button>
              </p>
              <button className="preview-link" type="button" disabled={isPending} onClick={onPreview}>
                Preview the chat space
              </button>
            </div>

            <div
              className="auth-card-face auth-card-face--signup access-card"
              id="signup-face"
              aria-hidden={activeForm !== 'signup'}
              inert={activeForm !== 'signup'}
            >
              <div className="card-topline">
                <span>NEW MEMBER</span>
                <span>EC / 002</span>
              </div>
              <p className="eyebrow card-eyebrow">YOUR CIRCLE STARTS HERE</p>
              <h2 id="signup-card-title">Join your circle.</h2>
              <p className="card-copy">Create an account to find your people.</p>

              <form className="auth-form" aria-labelledby="signup-card-title" noValidate onSubmit={handleSubmit}>
                <fieldset className="auth-fields" disabled={isPending}>
                  <label className="auth-field" htmlFor="signup-nickname">
                    Nickname
                    <input
                      ref={signupNicknameRef}
                      id="signup-nickname"
                      name="nickname"
                      type="text"
                      autoComplete="nickname"
                      placeholder="How should we call you?"
                      required
                      minLength={3}
                      maxLength={50}
                      onInput={(event) => {
                        event.currentTarget.setCustomValidity('')
                        setFeedback(null)
                      }}
                    />
                  </label>
                  <label className="auth-field" htmlFor="signup-email">
                    Email
                    <input
                      id="signup-email"
                      name="email"
                      type="email"
                      autoComplete="email"
                      placeholder="you@example.com"
                      required
                      maxLength={254}
                      onInput={() => setFeedback(null)}
                    />
                  </label>
                  <label className="auth-field" htmlFor="signup-password">
                    Password
                    <input
                      id="signup-password"
                      name="password"
                      type="password"
                      autoComplete="new-password"
                      placeholder="Create a password"
                      required
                      minLength={8}
                      maxLength={100}
                      onInput={() => setFeedback(null)}
                    />
                  </label>
                </fieldset>
                <div className="auth-feedback-slot" aria-live="polite" aria-atomic="true">
                  {activeForm === 'signup' && feedback && (
                    <p className={`auth-feedback auth-feedback--${feedback.kind}`}
                      role={feedback.kind === 'error' ? 'alert' : 'status'}>
                      {feedback.message}
                    </p>
                  )}
                </div>
                <button className="button-gold auth-submit" type="submit" disabled={isPending} aria-busy={isPending}>
                  {isPending ? 'Creating account...' : 'Create account'}
                  <span aria-hidden="true">-&gt;</span>
                </button>
              </form>

              <p className="auth-switch">
                Already a member?{' '}
                <button type="button" disabled={isPending} onClick={() => switchForm('login')} aria-controls="login-face">
                  Sign in
                </button>
              </p>
              <button className="preview-link" type="button" disabled={isPending} onClick={onPreview}>
                Preview the chat space
              </button>
            </div>
          </div>
        </section>
      </main>

      <footer className="auth-footer">
        <span>ENTREPRISE CHAT</span>
        <span>MADE FOR THE MOMENTS BETWEEN.</span>
      </footer>
    </div>
  )
}

function ChatPreview({
  onBack,
  session = null,
  accountData = EMPTY_ACCOUNT_DATA,
  onRetry,
  authenticatedRequest,
  onChatCreated,
}) {
  const accountStatus = !session
    ? 'STATIC WORKSPACE PREVIEW'
    : accountData.status === 'ready'
      ? `SIGNED IN · ${accountData.chats.length} ${accountData.chats.length === 1 ? 'CHAT' : 'CHATS'}`
      : accountData.status === 'error'
        ? 'ACCOUNT DATA UNAVAILABLE'
        : 'LOADING PROFILE AND CHATS'

  return (
    <div className="screen chat-screen">
      <header className="app-bar chat-bar">
        <Brand />
        <div className="preview-status"><span /> {accountStatus}</div>
        <button className="text-button" type="button" onClick={onBack}>
          {session ? 'Sign out' : 'Back to sign-in'}
        </button>
      </header>

      <main className="workspace">
        {session ? (
          <AuthenticatedWorkspace
            session={session}
            accountData={accountData}
            onRetry={onRetry}
            authenticatedRequest={authenticatedRequest}
            onChatCreated={onChatCreated}
          />
        ) : (
          <StaticWorkspace />
        )}
      </main>
    </div>
  )
}

function StaticWorkspace() {
  return (
    <>
        <aside className="panel chat-sidebar" aria-label="Chats preview">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">YOUR SPACE</p>
              <h2>Conversations</h2>
            </div>
            <button className="add-button" type="button" disabled aria-label="New chat, coming later">
              +
            </button>
          </div>
          <div className="search-placeholder">Search conversations</div>
          <div className="chat-list">
            {chatPreviews.map((chat) => (
              <div
                className={`chat-row${chat.active ? ' is-active' : ''}`}
                key={chat.title}
                aria-current={chat.active ? 'true' : undefined}
              >
                <span className={`avatar chat-avatar${chat.active ? ' avatar-gold' : ''}`}>
                  {chat.initials}
                </span>
                <span className="chat-row-copy">
                  <span className="chat-row-title">{chat.title}</span>
                  <span className="chat-row-detail">{chat.detail}</span>
                </span>
                {chat.unread && <span className="unread-count">{chat.unread}</span>}
              </div>
            ))}
          </div>
          <div className="sidebar-note">
            <span className="note-kicker">A NOTE</span>
            <p>Your conversations stay with your circle.</p>
          </div>
        </aside>

        <section className="panel conversation-panel" aria-label="Conversation preview">
          <div className="conversation-header">
            <div className="conversation-title">
              <span className="avatar avatar-gold">F</span>
              <span>
                <span className="conversation-name">The Foundry</span>
                <span className="conversation-meta">Group conversation · 5 members</span>
              </span>
            </div>
            <span className="secure-label"><span /> PRIVATE GROUP</span>
          </div>

          <div className="message-stream">
            <div className="day-divider"><span /> TODAY <span /></div>
            <div className="system-note">The Foundry was created. Make it yours.</div>

            <div className="message-line">
              <span className="avatar avatar-blue">RM</span>
              <div className="message-content">
                <div className="message-meta"><strong>Riley Morgan</strong><span>10:42</span></div>
                <p>Good to have everyone in one place again.</p>
              </div>
            </div>

            <div className="message-line">
              <span className="avatar avatar-rose">SR</span>
              <div className="message-content">
                <div className="message-meta"><strong>Sam Rivera</strong><span>10:44</span></div>
                <p>Agreed. This is already a better start to the week.</p>
              </div>
            </div>

            <div className="message-line message-self">
              <span className="avatar avatar-violet">YO</span>
              <div className="message-content">
                <div className="message-meta"><strong>You</strong><span>10:46</span></div>
                <p>Let's keep the good energy going.</p>
              </div>
            </div>

            <div className="typing-indicator"><span /><span /><span /> Riley is around</div>
          </div>

          <div className="composer-preview">
            <div className="composer-placeholder">Message composer arrives in a later phase</div>
            <button className="send-button" type="button" disabled>Send</button>
          </div>
        </section>

        <aside className="panel members-panel" aria-label="Members preview">
          <div className="members-heading">
            <p className="eyebrow">THE CIRCLE</p>
            <h2>Members <span>05</span></h2>
            <p className="members-subtitle">Together in The Foundry</p>
          </div>
          <button className="invite-button" type="button" disabled>
            <span aria-hidden="true">+</span> Invite member
          </button>
          <div className="member-list">
            {memberPreviews.map((member) => (
              <div className="member-row" key={member.name}>
                <span className={`avatar avatar-${member.color}`}>{member.initials}</span>
                <span className="member-copy">
                  <strong>{member.name}</strong>
                  <span>{member.role}</span>
                </span>
                {member.role === 'Admin' && <span className="admin-dot" aria-label="Admin" />}
              </div>
            ))}
          </div>
          <div className="group-card">
            <span className="group-card-mark">EC</span>
            <span className="group-card-label">A CIRCLE OF ITS OWN</span>
            <strong>The Foundry</strong>
            <span>Private group</span>
          </div>
        </aside>
    </>
  )
}

function AuthenticatedWorkspace({
  session,
  accountData,
  onRetry,
  authenticatedRequest,
  onChatCreated,
}) {
  const [selectedChatId, setSelectedChatId] = useState('')
  const [isDialogOpen, setIsDialogOpen] = useState(false)
  const [isInviteDialogOpen, setIsInviteDialogOpen] = useState(false)
  const [membersByChat, setMembersByChat] = useState({})
  const [membersReloadVersion, setMembersReloadVersion] = useState(0)
  const [inviteNotice, setInviteNotice] = useState('')
  const [messageHistoryByChat, setMessageHistoryByChat] = useState({})
  const [draftsByChat, setDraftsByChat] = useState({})
  const chats = accountData.chats
  const messageStreamRef = useRef(null)
  const olderScrollPositionRef = useRef(null)
  const messageLoadsRef = useRef(new Map())
  const memberLoadsRef = useRef(new Map())
  const activeChatId = chats.some((chat) => chat.id === selectedChatId)
    ? selectedChatId
    : (chats[0]?.id ?? '')
  const selectedChat = chats.find((chat) => chat.id === activeChatId) ?? null
  const selectedMembers = activeChatId
    ? membersByChat[activeChatId] ?? { status: 'loading', members: [], error: '' }
    : null
  const selectedChatTitle = selectedChat
    ? getConversationTitle(selectedChat, session.userId, membersByChat)
    : ''
  const selectedHistory = activeChatId
    ? messageHistoryByChat[activeChatId] ?? emptyMessageHistory()
    : null
  const selectedMessages = selectedHistory?.messages ?? []
  const selectedDraft = activeChatId ? draftsByChat[activeChatId] ?? '' : ''

  const updateMessageHistory = useCallback((chatId, update) => {
    setMessageHistoryByChat((current) => {
      const currentHistory = current[chatId] ?? emptyMessageHistory()
      return { ...current, [chatId]: update(currentHistory) }
    })
  }, [])

  const loadMessages = useCallback((chatId, pageNumber = 0, older = false) => {
    const requestKey = `${chatId}:${pageNumber}`
    const pendingRequest = messageLoadsRef.current.get(requestKey)
    if (pendingRequest) {
      return pendingRequest
    }

    const request = Promise.resolve().then(async () => {
      updateMessageHistory(chatId, (current) => ({
        ...current,
        status: older ? current.status : 'loading',
        error: '',
        olderLoading: older,
        olderError: '',
      }))

      try {
        const page = await authenticatedRequest(
          `/api/chats/${encodeURIComponent(chatId)}/messages?requesterId=${encodeURIComponent(session.userId)}&page=${pageNumber}&size=20`,
        )
        const messages = validateMessagePage(page, chatId, pageNumber)
        updateMessageHistory(chatId, (current) => ({
          ...current,
          status: 'ready',
          messages: older
            ? [
              ...messages.filter((message) => !current.messages.some(
                (existingMessage) => existingMessage.id === message.id,
              )),
              ...current.messages,
            ]
            : messages,
          page: pageNumber,
          totalPages: page.totalPages,
          error: '',
          olderLoading: false,
          olderError: '',
        }))
        return true
      } catch (error) {
        const message = error instanceof Error ? error.message : 'Message history could not be loaded.'
        updateMessageHistory(chatId, (current) => ({
          ...current,
          status: older && current.messages.length ? 'ready' : 'error',
          error: older ? current.error : message,
          olderLoading: false,
          olderError: older ? message : '',
        }))
        return false
      }
    }).finally(() => {
      if (messageLoadsRef.current.get(requestKey) === request) {
        messageLoadsRef.current.delete(requestKey)
      }
    })

    messageLoadsRef.current.set(requestKey, request)
    return request
  }, [authenticatedRequest, session.userId, updateMessageHistory])

  const loadMembers = useCallback((chatId) => {
    const pendingRequest = memberLoadsRef.current.get(chatId)
    if (pendingRequest) {
      return pendingRequest
    }

    const request = authenticatedRequest(
      `/api/chats/${encodeURIComponent(chatId)}/members?requesterId=${encodeURIComponent(session.userId)}`,
    ).then((members) => {
      if (
        !Array.isArray(members)
        || members.some((member) => (
          !member
          || typeof member.id !== 'string'
          || typeof member.nickname !== 'string'
        ))
      ) {
        throw new ApiError('The chat service returned an invalid member list.')
      }

      setMembersByChat((current) => ({
        ...current,
        [chatId]: { status: 'ready', members, error: '' },
      }))
      return members
    }).catch((error) => {
      const message = error instanceof Error ? error.message : 'Members could not be loaded.'
      setMembersByChat((current) => ({
        ...current,
        [chatId]: { status: 'error', members: [], error: message },
      }))
    }).finally(() => {
      if (memberLoadsRef.current.get(chatId) === request) {
        memberLoadsRef.current.delete(chatId)
      }
    })

    memberLoadsRef.current.set(chatId, request)
    return request
  }, [authenticatedRequest, session.userId])

  useEffect(() => {
    if (activeChatId) {
      loadMessages(activeChatId)
    }
  }, [activeChatId, loadMessages])

  useEffect(() => {
    if (activeChatId) {
      loadMembers(activeChatId)
    }
  }, [activeChatId, loadMembers, membersReloadVersion])

  useEffect(() => {
    chats.filter((chat) => chat.type === 'PRIVATE').forEach((chat) => {
      loadMembers(chat.id)
    })
  }, [chats, loadMembers])

  useLayoutEffect(() => {
    const stream = messageStreamRef.current
    if (!stream) {
      return
    }

    const previousPosition = olderScrollPositionRef.current
    if (previousPosition?.chatId === activeChatId) {
      stream.scrollTop = previousPosition.scrollTop + stream.scrollHeight - previousPosition.scrollHeight
      olderScrollPositionRef.current = null
      return
    }

    olderScrollPositionRef.current = null
    stream.scrollTop = stream.scrollHeight
  }, [activeChatId, selectedMessages.length])

  function updateDraft(value) {
    if (activeChatId) {
      setDraftsByChat((current) => ({ ...current, [activeChatId]: value }))
    }
  }

  async function loadOlderMessages() {
    if (!selectedChat || !selectedHistory || selectedHistory.olderLoading) {
      return
    }

    const stream = messageStreamRef.current
    if (stream) {
      olderScrollPositionRef.current = {
        chatId: selectedChat.id,
        scrollHeight: stream.scrollHeight,
        scrollTop: stream.scrollTop,
      }
    }

    const loaded = await loadMessages(selectedChat.id, selectedHistory.page + 1, true)
    if (!loaded) {
      olderScrollPositionRef.current = null
    }
  }

  async function handleSendMessage(event) {
    event.preventDefault()
    const content = selectedDraft.trim()
    if (!selectedChat || !content || selectedHistory?.sending) {
      return
    }

    const chatId = selectedChat.id
    updateMessageHistory(chatId, (current) => ({ ...current, sending: true, sendError: '' }))
    try {
      const message = await authenticatedRequest(
        `/api/chats/${encodeURIComponent(chatId)}/messages`,
        {
          method: 'POST',
          body: { authorId: session.userId, content },
        },
      )
      if (
        !message
        || typeof message.id !== 'string'
        || message.authorId !== session.userId
        || message.chatId !== chatId
        || message.content !== content
        || typeof message.authorNickname !== 'string'
        || typeof message.date !== 'string'
        || Number.isNaN(parseMessageDate(message.date).getTime())
      ) {
        throw new ApiError('The chat service returned an invalid message.')
      }

      updateMessageHistory(chatId, (current) => ({
        ...current,
        messages: sortMessagesChronologically([
          ...current.messages.filter((existingMessage) => existingMessage.id !== message.id),
          message,
        ]),
        sending: false,
        sendError: '',
      }))
      setDraftsByChat((current) => ({ ...current, [chatId]: '' }))
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Message could not be sent.'
      updateMessageHistory(chatId, (current) => ({
        ...current,
        sending: false,
        sendError: message,
      }))
    }
  }

  return (
    <>
      <aside className="panel chat-sidebar" aria-label="Conversations">
        <div className="sidebar-user">
          <span className="sidebar-user-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none">
              <circle cx="12" cy="8" r="3.25" />
              <path d="M5.5 19a6.5 6.5 0 0 1 13 0" />
            </svg>
          </span>
          <span className="sidebar-user-copy">
            <span>YOUR ACCOUNT</span>
            <strong>
              {accountData.status === 'ready'
                ? accountData.user.nickname
                : accountData.status === 'error'
                  ? 'Profile unavailable'
                  : 'Loading profile...'}
            </strong>
          </span>
        </div>
        <div className="panel-heading">
          <div>
            <p className="eyebrow">YOUR SPACE</p>
            <h2>Conversations</h2>
          </div>
          <button
            className="add-button"
            type="button"
            aria-label="Create a new chat"
            onClick={() => setIsDialogOpen(true)}
            disabled={accountData.status !== 'ready'}
          >
            +
          </button>
        </div>
        <div className="search-placeholder" aria-hidden="true">YOUR CONVERSATIONS</div>
        <div className="chat-list" aria-live="polite">
          {accountData.status === 'loading' && (
            <p className="workspace-message" role="status">Loading your conversations...</p>
          )}
          {accountData.status === 'error' && (
            <div className="workspace-message workspace-message--error" role="alert">
              <span>Conversations could not be loaded.</span>
              <button className="retry-data-button" type="button" onClick={onRetry}>Retry</button>
            </div>
          )}
          {accountData.status === 'ready' && chats.length === 0 && (
            <div className="workspace-message">
              <span>No conversations yet.</span>
              <button className="inline-action" type="button" onClick={() => setIsDialogOpen(true)}>
                Create your first chat
              </button>
            </div>
          )}
          {accountData.status === 'ready' && chats.map((chat) => {
            const active = chat.id === activeChatId
            const title = getConversationTitle(chat, session.userId, membersByChat)
            const initials = getChatInitials(title)
            return (
              <button
                className={`chat-row${active ? ' is-active' : ''}`}
                type="button"
                key={chat.id}
                aria-pressed={active}
                onClick={() => {
                  setSelectedChatId(chat.id)
                  setInviteNotice('')
                }}
              >
                <span className={`avatar chat-avatar${active ? ' avatar-gold' : ''}`}>
                  {initials}
                </span>
                <span className="chat-row-copy">
                  <span className="chat-row-title">{title}</span>
                  <span className="chat-row-detail">
                    {chat.type === 'GROUP' ? 'Group conversation' : 'Private conversation'}
                  </span>
                </span>
              </button>
            )
          })}
        </div>
        <div className="sidebar-note">
          <span className="note-kicker">A NOTE</span>
          <p>Select a conversation to open your circle.</p>
        </div>
      </aside>

      <section className="panel conversation-panel" aria-label="Selected conversation">
        <div className="conversation-header">
          {selectedChat ? (
            <div className="conversation-title">
              <span className="avatar avatar-gold">{getChatInitials(selectedChatTitle)}</span>
              <span>
                <span className="conversation-name">{selectedChatTitle}</span>
                <span className="conversation-meta">
                  {selectedChat.type === 'GROUP' ? 'Group conversation' : 'Private conversation'}
                </span>
              </span>
            </div>
          ) : (
            <div>
              <span className="conversation-name">No conversation selected</span>
              <span className="conversation-meta">Create a chat or choose one from your list.</span>
            </div>
          )}
          <span className="secure-label"><span /> {selectedChat?.type ?? 'YOUR SPACE'}</span>
        </div>
        <div className="message-stream" ref={messageStreamRef} aria-live="polite">
          {!selectedChat && (
            <p className="message-state">Create a chat or select one to see its messages.</p>
          )}
          {selectedChat && selectedHistory.status === 'loading' && selectedMessages.length === 0 && (
            <p className="message-state" role="status">Loading conversation history...</p>
          )}
          {selectedChat && selectedHistory.status === 'error' && selectedMessages.length === 0 && (
            <div className="message-state message-state--error" role="alert">
              <span>{selectedHistory.error}</span>
              <button
                className="inline-action"
                type="button"
                onClick={() => loadMessages(selectedChat.id)}
              >
                Retry loading messages
              </button>
            </div>
          )}
          {selectedChat && selectedHistory.status === 'error' && selectedMessages.length > 0 && (
            <div className="message-inline-error" role="alert">
              {selectedHistory.error}
              <button
                className="inline-action"
                type="button"
                onClick={() => loadMessages(selectedChat.id)}
              >
                Retry
              </button>
            </div>
          )}
          {selectedChat && selectedHistory.status === 'ready' && selectedMessages.length === 0 && (
            <p className="message-state">No messages yet. Send the first one.</p>
          )}
          {selectedChat && selectedHistory.olderError && (
            <div className="message-inline-error" role="alert">
              {selectedHistory.olderError}
              <button
                className="inline-action"
                type="button"
                onClick={loadOlderMessages}
              >
                Retry older messages
              </button>
            </div>
          )}
          {selectedChat && selectedHistory.status === 'ready'
            && !selectedHistory.olderError
            && selectedHistory.page + 1 < selectedHistory.totalPages && (
              <button
                className="older-messages-button"
                type="button"
                onClick={loadOlderMessages}
                disabled={selectedHistory.olderLoading}
              >
                {selectedHistory.olderLoading ? 'Loading older messages...' : 'Load older messages'}
              </button>
            )}
          {selectedMessages.map((message, index) => {
            const isOwnMessage = message.authorId === session.userId
            const currentDay = message.date.slice(0, 10)
            const previousDay = index > 0 ? selectedMessages[index - 1].date.slice(0, 10) : ''
            return (
              <div className="message-entry" key={message.id}>
                {currentDay !== previousDay && (
                  <div className="day-divider">
                    <span />
                    {formatMessageDay(message.date)}
                    <span />
                  </div>
                )}
                <div className={`message-line${isOwnMessage ? ' message-self' : ''}`}>
                  <span className={`avatar${isOwnMessage ? ' avatar-violet' : ''}`}>
                    {getChatInitials(message.authorNickname)}
                  </span>
                  <div className="message-content">
                    <div className="message-meta">
                      <strong>{isOwnMessage ? 'You' : message.authorNickname}</strong>
                      <time dateTime={message.date}>{formatMessageTime(message.date)}</time>
                    </div>
                    <p>{message.content}</p>
                  </div>
                </div>
              </div>
            )
          })}
        </div>
        <div className="composer-area">
          {selectedHistory?.sendError && (
            <p className="message-send-error" role="alert">{selectedHistory.sendError}</p>
          )}
          <form className="composer-preview composer-preview--active" onSubmit={handleSendMessage}>
            <textarea
              aria-label={selectedChat ? `Message ${selectedChatTitle}` : 'Message'}
              value={selectedDraft}
              onChange={(event) => updateDraft(event.target.value)}
              placeholder={selectedChat ? 'Write a message...' : 'Select a conversation first'}
              disabled={!selectedChat || selectedHistory.status !== 'ready' || selectedHistory.sending}
              rows={1}
            />
            <button
              className="send-button"
              type="submit"
              disabled={
                !selectedChat
                || selectedHistory.status !== 'ready'
                || selectedHistory.sending
                || !selectedDraft.trim()
              }
            >
              {selectedHistory?.sending ? 'Sending...' : 'Send'}
            </button>
          </form>
        </div>
      </section>

      <aside className="panel members-panel" aria-label="Conversation members">
        <div className="members-heading">
          <p className="eyebrow">THE CIRCLE</p>
          <h2>
            Members
            {selectedMembers?.status === 'ready' && <span>{String(selectedMembers.members.length).padStart(2, '0')}</span>}
          </h2>
          <p className="members-subtitle">
            {selectedChat ? selectedChatTitle : 'Select a conversation'}
          </p>
        </div>
        {selectedChat?.type === 'GROUP' && selectedChat.adminId === session.userId && (
          <button
            className="invite-button"
            type="button"
            onClick={() => setIsInviteDialogOpen(true)}
            disabled={selectedMembers?.status !== 'ready'}
          >
            <span aria-hidden="true">+</span> Invite members
          </button>
        )}
        {inviteNotice && <p className="invite-notice" role="status">{inviteNotice}</p>}
        {!selectedChat && <p className="members-empty">Choose a conversation to view its members.</p>}
        {selectedChat && selectedMembers?.status === 'loading' && (
          <p className="members-empty" role="status">Loading members...</p>
        )}
        {selectedChat && selectedMembers?.status === 'error' && (
          <div className="members-empty members-load-error" role="alert">
            <span>{selectedMembers.error}</span>
            <button
              className="inline-action"
              type="button"
              onClick={() => {
                setMembersByChat((current) => ({
                  ...current,
                  [activeChatId]: { status: 'loading', members: [], error: '' },
                }))
                setMembersReloadVersion((version) => version + 1)
              }}
            >
              Retry
            </button>
          </div>
        )}
        {selectedChat && selectedMembers?.status === 'ready' && (
          selectedMembers.members.length > 0
            ? (
              <div className="member-list">
                {selectedMembers.members.map((member) => {
                  const isAdmin = selectedChat.type === 'GROUP' && member.id === selectedChat.adminId
                  return (
                    <div className="member-row" key={member.id}>
                      <span className={`avatar${isAdmin ? ' avatar-gold' : ''}`}>
                        {getChatInitials(member.nickname)}
                      </span>
                      <span className="member-copy">
                        <strong>{member.id === session.userId ? `${member.nickname} (you)` : member.nickname}</strong>
                        <span>{isAdmin ? 'Admin' : 'Member'}</span>
                      </span>
                      {isAdmin && <span className="admin-dot" aria-label="Admin" />}
                    </div>
                  )
                })}
              </div>
            )
            : <p className="members-empty">No members found.</p>
        )}
      </aside>

      {isInviteDialogOpen && selectedChat && selectedMembers?.status === 'ready' && (
        <InviteMembersDialog
          chat={selectedChat}
          session={session}
          existingMembers={selectedMembers.members}
          authenticatedRequest={authenticatedRequest}
          onClose={() => setIsInviteDialogOpen(false)}
          onInvited={(count) => {
            setMembersByChat((current) => ({
              ...current,
              [selectedChat.id]: { status: 'loading', members: [], error: '' },
            }))
            setMembersReloadVersion((version) => version + 1)
            setInviteNotice(`${count} ${count === 1 ? 'member was' : 'members were'} invited.`)
            setIsInviteDialogOpen(false)
          }}
        />
      )}

      {isDialogOpen && (
        <NewChatDialog
          session={session}
          authenticatedRequest={authenticatedRequest}
          onClose={() => setIsDialogOpen(false)}
          onCreated={(chat) => {
            onChatCreated(chat)
            setSelectedChatId(chat.id)
            setInviteNotice('')
            setIsDialogOpen(false)
          }}
        />
      )}
    </>
  )
}

function getChatInitials(title) {
  return title
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word[0])
    .join('')
    .toUpperCase() || 'C'
}

function getConversationTitle(chat, userId, membersByChat) {
  if (chat.type !== 'PRIVATE') {
    return chat.title
  }

  const memberData = membersByChat[chat.id]
  if (memberData?.status === 'ready') {
    return memberData.members.find((member) => member.id !== userId)?.nickname ?? 'Private chat'
  }
  return memberData?.status === 'error' ? 'Contact unavailable' : 'Loading private chat...'
}

function emptyMessageHistory() {
  return {
    status: 'loading',
    messages: [],
    page: 0,
    totalPages: 0,
    error: '',
    olderLoading: false,
    olderError: '',
    sending: false,
    sendError: '',
  }
}

function parseMessageDate(value) {
  return new Date(value.replace(/(\.\d{3})\d+$/, '$1'))
}

function validateMessagePage(response, chatId, requestedPage) {
  if (
    !response
    || !Array.isArray(response.content)
    || !Number.isInteger(response.number)
    || response.number !== requestedPage
    || !Number.isInteger(response.totalPages)
    || response.totalPages < 0
    || response.content.some((message) => (
      !message
      || typeof message.id !== 'string'
      || typeof message.authorId !== 'string'
      || typeof message.authorNickname !== 'string'
      || message.chatId !== chatId
      || typeof message.content !== 'string'
      || typeof message.date !== 'string'
      || Number.isNaN(parseMessageDate(message.date).getTime())
    ))
  ) {
    throw new ApiError('The chat service returned an invalid message page.')
  }

  return [...response.content].reverse()
}

function sortMessagesChronologically(messages) {
  return [...messages].sort((first, second) => (
    first.date.localeCompare(second.date) || first.id.localeCompare(second.id)
  ))
}

function formatMessageTime(value) {
  return new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' })
    .format(parseMessageDate(value))
}

function formatMessageDay(value) {
  return new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric', year: 'numeric' })
    .format(parseMessageDate(value))
}

function InviteMembersDialog({ chat, session, existingMembers, authenticatedRequest, onClose, onInvited }) {
  const [nicknameQuery, setNicknameQuery] = useState('')
  const [userPage, setUserPage] = useState(0)
  const [searchAttempt, setSearchAttempt] = useState(0)
  const [userSearch, setUserSearch] = useState({ status: 'idle', users: [], totalPages: 0, error: '' })
  const [selectedUserIds, setSelectedUserIds] = useState([])
  const [inviteError, setInviteError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const existingMemberIds = useMemo(
    () => new Set(existingMembers.map((member) => member.id)),
    [existingMembers],
  )

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !isSubmitting) {
        onClose()
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [isSubmitting, onClose])

  useEffect(() => {
    const query = nicknameQuery.trim()
    if (!query) {
      return undefined
    }

    let active = true
    const timeoutId = window.setTimeout(async () => {
      setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
      try {
        const page = await authenticatedRequest(
          `/api/users?nickname=${encodeURIComponent(query)}&page=${userPage}&size=10`,
        )
        if (
          !page
          || !Array.isArray(page.content)
          || !Number.isInteger(page.totalPages)
          || page.totalPages < 0
          || page.content.some((user) => (
            !user
            || typeof user.id !== 'string'
            || typeof user.nickname !== 'string'
            || typeof user.mail !== 'string'
          ))
        ) {
          throw new ApiError('The user service returned an invalid search result.')
        }

        if (active) {
          setUserSearch({
            status: 'ready',
            users: page.content.filter((user) => (
              user.id !== session.userId && !existingMemberIds.has(user.id)
            )),
            totalPages: page.totalPages,
            error: '',
          })
        }
      } catch (error) {
        if (active) {
          const message = error instanceof Error ? error.message : 'User search failed.'
          setUserSearch({ status: 'error', users: [], totalPages: 0, error: message })
        }
      }
    }, 250)

    return () => {
      active = false
      window.clearTimeout(timeoutId)
    }
  }, [
    authenticatedRequest,
    existingMemberIds,
    existingMembers,
    nicknameQuery,
    searchAttempt,
    session.userId,
    userPage,
  ])

  function toggleUser(userId) {
    setSelectedUserIds((current) => (
      current.includes(userId)
        ? current.filter((id) => id !== userId)
        : [...current, userId]
    ))
    setInviteError('')
  }

  async function handleInvite(event) {
    event.preventDefault()
    if (selectedUserIds.length === 0 || isSubmitting) {
      return
    }

    setIsSubmitting(true)
    setInviteError('')
    try {
      const response = await authenticatedRequest(
        `/api/chats/${encodeURIComponent(chat.id)}/members`,
        {
          method: 'POST',
          body: { adminId: session.userId, userIds: selectedUserIds },
        },
      )
      if (!response || response.id !== chat.id || response.type !== 'GROUP') {
        throw new ApiError('The chat service returned an invalid invitation response.')
      }
      onInvited(selectedUserIds.length)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Invitations could not be sent.'
      setInviteError(message)
    } finally {
      setIsSubmitting(false)
    }
  }

  function changeNicknameQuery(event) {
    setNicknameQuery(event.target.value)
    setUserPage(0)
    setUserSearch(event.target.value.trim()
      ? { status: 'loading', users: [], totalPages: 0, error: '' }
      : { status: 'idle', users: [], totalPages: 0, error: '' })
  }

  function changeUserPage(nextPage) {
    setUserPage(nextPage)
    setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
  }

  return (
    <div className="dialog-backdrop">
      <section
        className="new-chat-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="invite-members-title"
      >
        <div className="dialog-heading">
          <div>
            <p className="eyebrow">GROW THE CIRCLE</p>
            <h2 id="invite-members-title">Invite members</h2>
          </div>
          <button
            className="dialog-close"
            type="button"
            aria-label="Close dialog"
            onClick={onClose}
            disabled={isSubmitting}
          >
            ×
          </button>
        </div>

        <form className="dialog-form" onSubmit={handleInvite}>
          <label className="dialog-field">
            <span>Search by nickname</span>
            <input
              autoFocus
              type="search"
              value={nicknameQuery}
              onChange={changeNicknameQuery}
              placeholder="Start typing a nickname"
            />
          </label>
          <div className="user-search-results" aria-live="polite">
            {!nicknameQuery.trim() && (
              <p className="search-guidance">Search for people to invite to {chat.title}.</p>
            )}
            {userSearch.status === 'loading' && (
              <p className="search-guidance" role="status">Searching people...</p>
            )}
            {userSearch.status === 'error' && (
              <div className="search-error" role="alert">
                <span>{userSearch.error}</span>
                <button
                  className="inline-action"
                  type="button"
                  onClick={() => {
                    setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
                    setSearchAttempt((attempt) => attempt + 1)
                  }}
                >
                  Retry search
                </button>
              </div>
            )}
            {userSearch.status === 'ready' && userSearch.users.length === 0 && (
              <p className="search-guidance">No eligible people found for that nickname.</p>
            )}
            {userSearch.status === 'ready' && userSearch.users.map((user) => {
              const selected = selectedUserIds.includes(user.id)
              return (
                <button
                  className={`user-result${selected ? ' is-selected' : ''}`}
                  type="button"
                  key={user.id}
                  aria-pressed={selected}
                  onClick={() => toggleUser(user.id)}
                >
                  <span className="avatar avatar-gold">{getChatInitials(user.nickname)}</span>
                  <span>{user.nickname}</span>
                  {selected && <span className="user-selected-mark" aria-hidden="true">✓</span>}
                </button>
              )
            })}
          </div>
          {userSearch.status === 'ready' && userSearch.totalPages > 1 && (
            <div className="user-search-pagination">
              <button
                className="inline-action"
                type="button"
                disabled={userPage === 0}
                onClick={() => changeUserPage(userPage - 1)}
              >
                Previous
              </button>
              <span>Page {userPage + 1} of {userSearch.totalPages}</span>
              <button
                className="inline-action"
                type="button"
                disabled={userPage + 1 >= userSearch.totalPages}
                onClick={() => changeUserPage(userPage + 1)}
              >
                Next
              </button>
            </div>
          )}
          {selectedUserIds.length > 0 && (
            <p className="selected-user-note">
              {selectedUserIds.length} {selectedUserIds.length === 1 ? 'person' : 'people'} selected
            </p>
          )}
          {inviteError && <p className="dialog-error" role="alert">{inviteError}</p>}
          <div className="dialog-actions">
            <button
              className="dialog-cancel"
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
            >
              Cancel
            </button>
            <button
              className="button-gold dialog-submit"
              type="submit"
              disabled={isSubmitting || selectedUserIds.length === 0}
            >
              <span>{isSubmitting ? 'Inviting...' : `Invite${selectedUserIds.length ? ` (${selectedUserIds.length})` : ''}`}</span>
              {!isSubmitting && <span aria-hidden="true">→</span>}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}

function NewChatDialog({ session, authenticatedRequest, onClose, onCreated }) {
  const [chatType, setChatType] = useState('GROUP')
  const [title, setTitle] = useState('')
  const [nicknameQuery, setNicknameQuery] = useState('')
  const [userPage, setUserPage] = useState(0)
  const [searchAttempt, setSearchAttempt] = useState(0)
  const [userSearch, setUserSearch] = useState({ status: 'idle', users: [], totalPages: 0, error: '' })
  const [selectedUser, setSelectedUser] = useState(null)
  const [createError, setCreateError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !isSubmitting) {
        onClose()
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [isSubmitting, onClose])

  useEffect(() => {
    const query = nicknameQuery.trim()
    if (chatType !== 'PRIVATE' || !query) {
      return undefined
    }

    let active = true
    const timeoutId = window.setTimeout(async () => {
      setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
      try {
        const page = await authenticatedRequest(
          `/api/users?nickname=${encodeURIComponent(query)}&page=${userPage}&size=10`,
        )
        if (
          !page
          || !Array.isArray(page.content)
          || !Number.isInteger(page.totalPages)
          || page.totalPages < 0
          || page.content.some((user) => (
            !user
            || typeof user.id !== 'string'
            || typeof user.nickname !== 'string'
            || typeof user.mail !== 'string'
          ))
        ) {
          throw new ApiError('The user service returned an invalid search result.')
        }

        if (active) {
          setUserSearch({
            status: 'ready',
            users: page.content.filter((user) => user.id !== session.userId),
            totalPages: page.totalPages,
            error: '',
          })
        }
      } catch (error) {
        if (active) {
          const message = error instanceof Error ? error.message : 'User search failed.'
          setUserSearch({ status: 'error', users: [], totalPages: 0, error: message })
        }
      }
    }, 250)

    return () => {
      active = false
      window.clearTimeout(timeoutId)
    }
  }, [authenticatedRequest, chatType, nicknameQuery, searchAttempt, session.userId, userPage])

  async function handleCreateChat(event) {
    event.preventDefault()
    const trimmedTitle = title.trim()
    if (chatType === 'GROUP' && !trimmedTitle) {
      setCreateError('Enter a name for the group.')
      return
    }
    if (chatType === 'PRIVATE' && !selectedUser) {
      setCreateError('Choose someone to start a private chat.')
      return
    }

    setIsSubmitting(true)
    setCreateError('')
    try {
      const request = chatType === 'GROUP'
        ? {
          path: '/api/chats/groups',
          body: { creatorId: session.userId, title: trimmedTitle },
        }
        : {
          path: '/api/chats/private',
          body: {
            creatorId: session.userId,
            targetUserId: selectedUser.id,
            ...(trimmedTitle ? { title: trimmedTitle } : {}),
          },
        }
      const chat = await authenticatedRequest(request.path, { method: 'POST', body: request.body })
      if (
        !chat
        || typeof chat.id !== 'string'
        || typeof chat.adminId !== 'string'
        || chat.type !== chatType
        || typeof chat.title !== 'string'
      ) {
        throw new ApiError('The chat service returned an invalid chat.')
      }

      onCreated(chat)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Chat creation failed.'
      setCreateError(message)
    } finally {
      setIsSubmitting(false)
    }
  }

  function changeChatType(nextType) {
    setChatType(nextType)
    if (nextType === 'PRIVATE' && nicknameQuery.trim()) {
      setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
    }
    setCreateError('')
  }

  function changeNicknameQuery(event) {
    const query = event.target.value
    setNicknameQuery(query)
    setUserPage(0)
    setSelectedUser(null)
    setUserSearch(query.trim()
      ? { status: 'loading', users: [], totalPages: 0, error: '' }
      : { status: 'idle', users: [], totalPages: 0, error: '' })
  }

  function changeUserPage(nextPage) {
    setUserPage(nextPage)
    setSelectedUser(null)
    setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
  }

  return (
    <div className="dialog-backdrop">
      <section
        className="new-chat-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="new-chat-title"
      >
        <div className="dialog-heading">
          <div>
            <p className="eyebrow">START A CONVERSATION</p>
            <h2 id="new-chat-title">Create a new chat</h2>
          </div>
          <button
            className="dialog-close"
            type="button"
            aria-label="Close dialog"
            onClick={onClose}
            disabled={isSubmitting}
          >
            ×
          </button>
        </div>

        <div className="chat-type-options" role="group" aria-label="Chat type">
          <button
            className={`chat-type-option${chatType === 'GROUP' ? ' is-selected' : ''}`}
            type="button"
            aria-pressed={chatType === 'GROUP'}
            onClick={() => changeChatType('GROUP')}
            disabled={isSubmitting}
          >
            Group
          </button>
          <button
            className={`chat-type-option${chatType === 'PRIVATE' ? ' is-selected' : ''}`}
            type="button"
            aria-pressed={chatType === 'PRIVATE'}
            onClick={() => changeChatType('PRIVATE')}
            disabled={isSubmitting}
          >
            Private
          </button>
        </div>

        <form className="dialog-form" onSubmit={handleCreateChat}>
          <label className="dialog-field">
            <span>Chat name {chatType === 'PRIVATE' && <span className="optional-label">OPTIONAL</span>}</span>
            <input
              autoFocus
              maxLength={100}
              required={chatType === 'GROUP'}
              value={title}
              onChange={(event) => {
                setTitle(event.target.value)
                setCreateError('')
              }}
              placeholder={chatType === 'GROUP' ? 'e.g. Weekend plans' : 'e.g. Project catch-up'}
            />
          </label>

          {chatType === 'PRIVATE' && (
            <div className="user-search-section">
              <label className="dialog-field">
                <span>Choose a person by nickname</span>
                <input
                  type="search"
                  value={nicknameQuery}
                  onChange={changeNicknameQuery}
                  placeholder="Start typing a nickname"
                />
              </label>
              <div className="user-search-results" aria-live="polite">
                {!nicknameQuery.trim() && (
                  <p className="search-guidance">Enter a nickname to find people.</p>
                )}
                {userSearch.status === 'loading' && (
                  <p className="search-guidance" role="status">Searching people...</p>
                )}
                {userSearch.status === 'error' && (
                  <div className="search-error" role="alert">
                    <span>{userSearch.error}</span>
                    <button
                      className="inline-action"
                      type="button"
                      onClick={() => {
                        setUserSearch({ status: 'loading', users: [], totalPages: 0, error: '' })
                        setSearchAttempt((attempt) => attempt + 1)
                      }}
                    >
                      Retry search
                    </button>
                  </div>
                )}
                {userSearch.status === 'ready' && userSearch.users.length === 0 && (
                  <p className="search-guidance">No other people found for that nickname.</p>
                )}
                {userSearch.status === 'ready' && userSearch.users.map((user) => {
                  const selected = selectedUser?.id === user.id
                  return (
                    <button
                      className={`user-result${selected ? ' is-selected' : ''}`}
                      type="button"
                      key={user.id}
                      aria-pressed={selected}
                      onClick={() => {
                        setSelectedUser(user)
                        setCreateError('')
                      }}
                    >
                      <span className="avatar avatar-gold">{getChatInitials(user.nickname)}</span>
                      <span>{user.nickname}</span>
                      {selected && <span className="user-selected-mark" aria-hidden="true">✓</span>}
                    </button>
                  )
                })}
              </div>
              {userSearch.status === 'ready' && userSearch.totalPages > 1 && (
                <div className="user-search-pagination">
                  <button
                    className="inline-action"
                    type="button"
                    disabled={userPage === 0}
                    onClick={() => changeUserPage(userPage - 1)}
                  >
                    Previous
                  </button>
                  <span>Page {userPage + 1} of {userSearch.totalPages}</span>
                  <button
                    className="inline-action"
                    type="button"
                    disabled={userPage + 1 >= userSearch.totalPages}
                    onClick={() => changeUserPage(userPage + 1)}
                  >
                    Next
                  </button>
                </div>
              )}
              {selectedUser && (
                <p className="selected-user-note">Selected: {selectedUser.nickname}</p>
              )}
            </div>
          )}

          {createError && <p className="dialog-error" role="alert">{createError}</p>}
          <div className="dialog-actions">
            <button
              className="dialog-cancel"
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
            >
              Cancel
            </button>
            <button
              className="button-gold dialog-submit"
              type="submit"
              disabled={isSubmitting || (chatType === 'PRIVATE' && !selectedUser)}
            >
              <span>{isSubmitting ? 'Creating...' : 'Create chat'}</span>
              {!isSubmitting && <span aria-hidden="true">→</span>}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}

export default App
