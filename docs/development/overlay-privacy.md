# Overlay and privacy

## Focus and insertion

Accessibility signals determine whether the floating control may be shown; they do
not authorize insertion. Never read field text, hints, selection or cursor contents
to decide visibility. Revalidate the focused, enabled editor and its active window
before showing the control and again before insertion. A session or cached node alone
is not proof of editor focus.

At local capture start, retain only the eligible focused target. Before inserting,
verify it is still the same focused node in the same window. Paste only the transcript
at the current selection. If that target is unavailable or paste fails, use the
clipboard fallback with feedback while unlocked; never redirect text to a newly
focused field. External IPC and History output must bypass overlay insertion and
clipboard delivery.

## Ownership and lifecycle

Use a non-focusable overlay and keep permission checks, screen lock and service
lifecycle behavior explicit. Lock, local Cancel and local service teardown suppress
local output. Focus changes and notification shade events must not take ownership of
or cancel an external IPC session. Do not equate opening a shade with backgrounding.

Keep touch actions distinct: tap controls the local session, hold-and-drag moves the
button, and swipe actions have separate targets and feedback. Recheck session
ownership when dispatching a gesture; cancellation must never become an accidental
restart. Persist positions after drag completion, not on every move.

## Diagnostics and routing

Diagnostics are opt-in, bounded, process-local and observational. Record state,
decision reasons and sanitized errors only; never retain transcripts, audio, field
contents, hints or credentials. Treat package names and provider-supplied metadata as
potentially sensitive; sharing requires explicit user action.

A requested microphone route is not proof of the active route. Report a route only
after capture confirms it, and do not start a recording merely to discover the
system default.
