# Overlay and privacy

## Focus and insertion

Accessibility signals determine whether the floating control may be shown; they do
not authorize insertion. Never read field text, hints, selection or cursor contents
to decide visibility. Revalidate the focused, enabled editor and its active window
before showing the control and again before insertion. A session or cached node alone
is not proof of editor focus.

At local capture start, retain only the eligible focused target. Before inserting,
verify it is still the same focused node in the same window. For a positively
identified empty, non-password editor with its cursor at zero, use direct text
setting without the clipboard; successful direct insertion may optionally also copy
the transcript. Otherwise paste at the current selection to preserve existing text.
If that target is unavailable or insertion fails, use the clipboard fallback with
feedback while unlocked; never redirect text to a newly focused field. External IPC
and History output must bypass overlay insertion and clipboard delivery.

When local on-device polishing temporarily opens its visible activity, wait briefly
for the original app's captured editor to regain focus before delivery. Revalidate
again immediately before paste; if focus or identity cannot be proven, retain the
clipboard fallback rather than inserting into a different editor.

## Ownership and lifecycle

Use a non-focusable overlay and keep permission checks, screen lock and service
lifecycle behavior explicit. Lock, local Cancel and local service teardown suppress
local output. Focus changes and notification shade events must not take ownership of
or cancel an external IPC session. Do not equate opening a shade with backgrounding.

Keep touch actions distinct: tap controls the local session, hold-and-drag moves the
button, and swipe actions have separate targets and feedback. While idle, an inward
horizontal swipe opens the app's Settings tab; during local capture it discards.
Recheck session
ownership when dispatching a gesture; cancellation must never become an accidental
restart. Persist positions after drag completion, not on every move.

## Diagnostics and routing

Diagnostics are opt-in, bounded, process-local and observational. Record state,
decision reasons and sanitized errors only; never retain transcripts, audio, field
contents, hints or credentials. Treat package names and provider-supplied metadata as
potentially sensitive; sharing requires explicit user action.

A requested microphone route is not proof of the active route. Automatic selection
requests a uniquely identified Bluetooth LE input first, then the built-in input;
Android controls the actual route. Stable hashed identities are stored instead of a
transient port. A specific route can be locked: a missing, different or unverifiable
route fails the session. An unlocked missing selection falls back to automatic;
unlocked mismatches or unknown routes warn rather than claiming the preference was
honored. Discard buffers known to be mismatched while routing settles, and display a
route as active only after a successful read confirms it. Never start recording merely
to discover the current route.
