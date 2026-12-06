# Frontend Plan

## Goal

Build a small React frontend with two screens:

1. An authentication screen with a flip card for login and signup.
2. An authenticated chat screen with a chat list, message area, and members panel.

Keep the implementation focused: React, Vite, plain CSS, browser `fetch`, and local component state/React context. Avoid Redux, a component library, and unnecessary routing or abstraction.

## Working Rules

- Implement one phase per prompt. Complete its acceptance checks, update the tracker, and stop before starting the next phase unless asked to continue. A phase may be skipped when explicitly requested; mark it `Undone` and prepare the next phase without treating the skipped phase as complete.
- Do not implement the whole frontend in one pass.
- Do not Dockerize the frontend: no frontend Dockerfile, Compose service, or frontend container. Run it locally with Vite and proxy API/WebSocket traffic to the existing gateway.
- After each phase, record what changed, validation results, and any blocker in the tracker below.

## Visual Direction

- Use a dark, premium look: near-black page background, charcoal panels, warm metallic gold accents, subtle gradients, and readable high-contrast text.
- Take broad inspiration from black-and-gold football collectible cards, but use original branding, shapes, and layout. Do not use FIFA marks, logos, or card assets.
- Keep the chat workspace practical first: restrained gold for selected chats, key buttons, and small highlights rather than gold text everywhere.
- Use plain CSS and a small set of CSS variables; ensure focus, hover, disabled, and reduced-motion states are visible.

## Backend Notes and Decisions

- The backend chat types are `GROUP` and `PRIVATE`. A group is invite-only; there is no public-chat directory or join-public-chat endpoint. For the first version, the dialog should call this option **Group** (rather than Public). Supporting truly public rooms requires backend changes for discovery and joining.
- The gateway exempts `/api/auth/refresh` from access-token validation, so it remains usable after the access token expires. The auth service validates the refresh token itself.
- Signup returns `201` with no response body. After signup succeeds, log in with the submitted email and password to establish the session.
- Auth DTO JSON uses snake case (for example `access_token`, `user_id`); chat and user DTOs use camel case (for example `adminId`, `targetUserId`). Handle these API shapes explicitly.

## Minimal API Map

All HTTP calls go through the gateway at `/api`.

| Purpose | Endpoint | Notes |
| --- | --- | --- |
| Signup | `POST /api/auth/signup` | `{ nickname, mail, password }`; no response body |
| Login | `POST /api/auth/login` | `{ email, password }`; returns tokens, expiry seconds, and `user_id` |
| Refresh | `POST /api/auth/refresh` | `{ refresh_token }`; returns a rotated access/refresh token pair |
| Load current user | `GET /api/users/{id}` | Use `user_id` returned by login |
| Search users | `GET /api/users?nickname={query}&page=0&size=10` | Paginated; exclude the current user from invite choices |
| Load chats | `GET /api/chats/my?userId={id}` | Returns the current user's chats |
| Create group | `POST /api/chats/groups` | `{ creatorId, title }` |
| Create private chat | `POST /api/chats/private` | `{ creatorId, targetUserId, title }` |
| Load members | `GET /api/chats/{chatId}/members?requesterId={id}` | Returns member IDs and nicknames |
| Invite to group | `POST /api/chats/{chatId}/members` | `{ adminId, userIds }`; only the group admin may invite |
| Load messages | `GET /api/chats/{chatId}/messages?requesterId={id}&page=0&size=20` | Returns a paginated response |
| Send message | `POST /api/chats/{chatId}/messages` | `{ authorId, content }`; the server broadcasts the committed message |

Messages are also broadcast over STOMP at `/ws`. Subscribe to `/topic/chats/{chatId}` to receive new messages. The gateway expects the WebSocket subprotocols `chat`, `Bearer`, and the access token, in that order. The server does not allow clients to publish messages over STOMP; send through the REST endpoint.

## Phases

Each phase is a separate implementation prompt. Do not begin the next phase until the current phase is validated and marked `Done`, or explicitly marked `Undone` when skipped.

### Phase 0 — Backend readiness and product naming

- Confirm the gateway refresh exemption and existing auth refresh contract.
- Keep the initial chat option named **Group**, not **Public**: the API supports invite-only groups, not public discovery or joining.
- If truly public rooms are required, pause frontend work on that option and plan the necessary backend endpoints/authorization separately.

**Acceptance:** refresh requests can reach auth without an access token; the UI terminology matches the current backend.

### Phase 1 — React/Vite foundation

- Create a Vite React app in `frontend/`.
- Add only essential dependencies; add the STOMP client when implementing realtime in Phase 9.
- Load `SERVICES_HOST` from the repository-root `.env` and proxy `/api` and `/ws` to that host on gateway port `8080`; enable WebSocket proxying. Fall back to `localhost` when unset.
- Bind the Vite dev server to all interfaces so the frontend can be opened from another device using this PC's IP.
- Add `npm run dev` and build instructions. Do not add Docker files or Compose configuration for the frontend.

**Acceptance:** the app runs locally and can reach the gateway through the development proxy.

### Phase 2 — Theme and static app shell

- Define a few CSS variables for near-black, charcoal, gold, text, borders, and spacing.
- Build only the two-screen shell and responsive three-column chat layout with placeholder content.
- Establish the black-and-gold football-card-inspired visual style without copying FIFA branding or assets.

**Acceptance:** both screens and the chat columns render at desktop and narrow widths; no API integration yet.

### Phase 3 — Flip-card authentication UI

- Build login and signup forms inside one accessible, CSS-animated flip card.
- Add form switching, basic client-side validation, pending/error display placeholders, keyboard focus, and reduced-motion behavior.
- Keep the forms disconnected from the API in this phase.

**Acceptance:** both forms are usable and switch cleanly; no auth/session code yet.

### Phase 4 — Signup and login API

- Add a small `fetch` helper for JSON requests and API errors.
- Connect signup (`mail`) and login (`email`) using the backend's actual request shapes.
- After signup returns `201`, automatically log in with the entered credentials.
- Keep the returned login response in a minimal auth state; do not add refresh behavior in this phase.

**Acceptance:** signup leads to a successful login state; invalid credentials and server errors are shown clearly.

### Phase 5 — Session restore, refresh, and automatic user loading

- Keep the access token in memory and the refresh token in `sessionStorage` for same-tab reload restoration.
- On app startup, refresh when a stored refresh token exists; rotate and replace both tokens.
- Proactively refresh shortly before `access_token_expires_in`; on a `401`, use one shared refresh operation and retry the request once.
- On successful login or restoration, automatically load `/api/users/{user_id}` and `/api/chats/my?userId={user_id}`.
- Clear the session and return to auth if refresh fails. Never send the refresh token to regular API routes.

**Acceptance:** login and reload both load the user/chats; expired access tokens refresh without repeated refresh loops.

### Phase 6 — Chat list and selection

- Replace sidebar placeholders with the user's chats.
- Show loading, empty, and retryable error states.
- Selecting a chat updates the center header and selected-chat state; leave messages/members as placeholders for now.

**Acceptance:** chat list selection works and the empty state still offers the `+` action.

### Phase 7 — New-chat dialog

- Make `+` open one small dialog with Group and Private choices.
- Group: collect title and call `POST /api/chats/groups`.
- Private: search users through the paginated user endpoint, choose one recipient, collect a title if desired, and call `POST /api/chats/private`.
- Add the created chat to the list and select it. Preserve dialog values when an API call fails.

**Acceptance:** both supported chat types can be created; private chat selection excludes the current user.

### Phase 8 — Message history and sending

- Load the selected chat's paginated messages and display them in chronological order.
- Add a simple older-messages action when more pages exist.
- Send non-empty messages through `POST /api/chats/{chatId}/messages`; show pending and error states.

**Acceptance:** selecting a chat loads history and sending creates a message without allowing blank content.

### Phase 9 — Realtime messages

- Add the STOMP client and connect to `/ws` through the Vite proxy.
- Supply WebSocket subprotocols in the expected order: `chat`, `Bearer`, access token.
- Subscribe to `/topic/chats/{chatId}` for the selected chat; unsubscribe on chat switch and disconnect on logout.
- Append incoming messages and de-duplicate by message ID. Continue sending messages through REST because STOMP publishing is disabled.

**Acceptance:** a new message from another connected client appears live; switching chats does not leave duplicate subscriptions.

### Phase 10 — Members and invitations

- Load and display members for the selected chat.
- Show Invite only for a `GROUP` where the current user matches `adminId`.
- Search/select users and submit invitations to `POST /api/chats/{chatId}/members`; refresh members after success.

**Acceptance:** admins can invite members; non-admins do not see an enabled invite action.

### Phase 11 — Final polish and verification

- Refine responsive behavior, focus states, loading/empty/error UI, and visual consistency.
- Verify auth, automatic user loading, reload restoration, proactive/401 refresh, both chat creation paths, history, sending, live updates, and invites.
- Remove unused code and dependencies; document local frontend run/build commands.

**Acceptance:** the requested features work end-to-end through the gateway; frontend remains locally run and is not Dockerized.

## Progress Tracker

Update this table after every implementation prompt. Keep completed phases marked `Done`; note test/build results or blockers in the last column.

| Phase | Status | Notes |
| --- | --- | --- |
| 0 — Backend readiness and product naming | Done | Gateway refresh exemption is implemented. Current API supports invite-only groups, not public rooms. |
| 1 — React/Vite foundation | Done | Vite/React scaffold created; root `.env` `SERVICES_HOST` drives `/api` and `/ws` proxies. `npm run lint` and `npm run build` pass; dev page returned 200 and `/api` proxy routed a refresh request to the gateway. Frontend remains outside Docker. |
| 2 — Theme and static app shell | Done | Added static auth and chat previews with responsive black-and-gold styling. Verified three-column layout at desktop width, stacked panels without horizontal overflow on mobile, and auth shell fits a 1400×900 viewport. `npm run lint` and `npm run build` pass. |
| 3 — Flip-card authentication UI | Done | Added accessible animated login/signup forms with required/email/nickname validation, focus transfer on flip, and disconnected/pending feedback UI. Verified both faces, validation feedback, reduced-motion behavior, and mobile layout without horizontal overflow. `npm run lint` and `npm run build` pass; no API calls added. |
| 4 — Signup and login API | Done | Added JSON API helper with clear HTTP/network errors. Signup sends `{ nickname, mail, password }`, then logs in with `{ email, password }`; validated snake_case token response is held in memory only. Mocked 201→login success and 401 error flows; `npm run lint` and `npm run build` pass. No refresh or user loading added. |
| 5 — Session restore, refresh, and automatic user loading | Done | Access token stays in memory; session storage keeps only the refresh token and user ID. Added startup refresh/rotation, refresh 60 seconds before access-token expiry, shared 401 refresh with one retry, and parallel profile/chat loading with Bearer access tokens. Browser mocks verified concurrent 401s share one refresh, reload restores/rotates tokens, refresh failure clears storage, and profile/chats load. `npm run lint` and `npm run build` pass; no live backend run. |
| 6 — Chat list and selection | Done | Authenticated workspace now renders the user's chats, selects the first available chat, and updates the center header on selection. Added loading, empty-with-create-action, and retryable error states. Current user appears above “Your Space”; removed the welcome banner and constrained desktop/tablet chat layout to the viewport. Browser mocks verified empty state, list selection, and selecting a newly created chat. |
| 7 — New-chat dialog | Done | Added Group and Private creation. Private recipient search is debounced and paginated through `/api/users?nickname=...&page=...&size=10`, excludes the current user, and supports selection. Uses the existing group/private POST contracts; successful chats are inserted and selected, while failures keep dialog values. Browser mocks verified pagination, self-exclusion, and both request payloads. `npm run lint` and `npm run build` pass; no live backend run. |
| 8 — Message history and sending | Done | Selected chats load paginated history (`size=20`), reverse newest-first API pages into chronological order, and prepend older pages while preserving the scroll position. Added empty/loading/error/retry states and a per-chat composer; blank messages are disabled, sends show pending/errors, and successful responses append in order. Browser mocks verified page order, older-page loading, blank prevention, and the POST payload/result. `npm run lint` and `npm run build` pass; no live backend run. |
| 9 — Realtime messages | Undone | Skipped by request; not implemented and acceptance checks are incomplete. |
| 10 — Members and invitations | Done | Authenticated workspace loads and displays selected-chat members, identifies the group admin, and only enables invitations for that admin. Invite dialog supports paginated nickname search, excludes the current user and existing members, submits selected IDs, and reloads members after success. `npm run lint` and `npm run build` pass; no live backend run. |
| 11 — Final polish and verification | Not started | |

## Overall Completion Criteria

- The app has only the requested auth and chat screens.
- Successful login/signup automatically establishes the session and loads the user's profile and chats.
- A same-tab reload restores the session; access-token expiry is handled automatically.
- Users can create supported group/private chats, read and send messages, receive live updates, and invite members when permitted.
- The visual design is dark and gold-accented, responsive, accessible, and implemented with minimal React/CSS.
- The frontend runs outside Docker and no frontend container is added to Compose.
