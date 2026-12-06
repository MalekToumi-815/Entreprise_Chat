import { useState } from 'react'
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
  const [showWorkspace, setShowWorkspace] = useState(false)

  if (showWorkspace) {
    return <ChatPreview onBack={() => setShowWorkspace(false)} />
  }

  return <AuthPreview onPreview={() => setShowWorkspace(true)} />
}

function Brand() {
  return (
    <div className="brand-lockup">
      <span className="brand-mark" aria-hidden="true">EC</span>
      <span className="brand-name">ENTREPRISE<span>CHAT</span></span>
    </div>
  )
}

function AuthPreview({ onPreview }) {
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

        <section className="access-card" aria-labelledby="access-title">
          <div className="card-topline">
            <span>MEMBER ACCESS</span>
            <span>EC / 001</span>
          </div>
          <div className="card-emblem" aria-hidden="true">
            <span>EC</span>
          </div>
          <p className="eyebrow card-eyebrow">THE CONVERSATION STARTS HERE</p>
          <h2 id="access-title">Welcome to<br />your circle.</h2>
          <p className="card-copy">
            Sign in or create an account to find your people.
          </p>
          <button className="button-gold" type="button" onClick={onPreview}>
            Preview the chat space
            <span aria-hidden="true">-&gt;</span>
          </button>
          <div className="card-footer">
            <span>LOGIN + SIGN UP</span>
            <span>COMING NEXT</span>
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

function ChatPreview({ onBack }) {
  return (
    <div className="screen chat-screen">
      <header className="app-bar chat-bar">
        <Brand />
        <div className="preview-status"><span /> STATIC WORKSPACE PREVIEW</div>
        <button className="text-button" type="button" onClick={onBack}>
          Back to sign-in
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
