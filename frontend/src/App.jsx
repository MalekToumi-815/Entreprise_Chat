import { useEffect, useRef, useState } from 'react'
import { ApiError, requestJson } from './api'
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

function App() {
  const [showPreview, setShowPreview] = useState(false)
  const [authSession, setAuthSession] = useState(null)

  if (authSession) {
    return <ChatPreview session={authSession} onBack={() => setAuthSession(null)} />
  }

  if (showPreview) {
    return <ChatPreview onBack={() => setShowPreview(false)} />
  }

  return (
    <AuthPreview
      onPreview={() => setShowPreview(true)}
      onAuthenticated={setAuthSession}
    />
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

function isLoginResponse(value) {
  return value !== null
    && typeof value === 'object'
    && typeof value.access_token === 'string'
    && typeof value.refresh_token === 'string'
    && typeof value.token_type === 'string'
    && Number.isFinite(value.access_token_expires_in)
    && Number.isFinite(value.refresh_token_expires_in)
    && typeof value.user_id === 'string'
}

function AuthPreview({ onPreview, onAuthenticated }) {
  const [activeForm, setActiveForm] = useState('login')
  const [feedback, setFeedback] = useState(null)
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

      if (!isLoginResponse(session)) {
        throw new ApiError('The login response was missing required session details.')
      }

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

function ChatPreview({ onBack, session = null }) {
  return (
    <div className="screen chat-screen">
      <header className="app-bar chat-bar">
        <Brand />
        <div className="preview-status">
          <span /> {session ? 'SIGNED IN · CHAT DATA NOT LOADED' : 'STATIC WORKSPACE PREVIEW'}
        </div>
        <button className="text-button" type="button" onClick={onBack}>
          {session ? 'Sign out' : 'Back to sign-in'}
        </button>
      </header>

      <main className="workspace">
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
      </main>
    </div>
  )
}

export default App
