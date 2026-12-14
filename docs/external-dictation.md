# External dictation IPC

The explicit-bound Messenger service is a local ASR interface. Protocol version is
`1`; the canonical implementation is `DictationControlService.kt`. This document
defines the client contract, not authority to submit text in a companion app.

## Trust and binding

- Package: `com.ludo.voicedictation`
- Service: `com.ludo.voicedictation.integration.DictationControlService`
- Permission: `com.ludo.voicedictation.permission.CONTROL_DICTATION`
- Intended client: `com.hermes.assistant`, signed with the same certificate.

The client declares the signature permission and binds explicitly from a visible
activity. Use `BIND_AUTO_CREATE`; add `BIND_INCLUDE_CAPABILITIES` on Android 11+
when starting microphone capture. Live START requires microphone permission in both
apps. Accessibility and overlay permissions are not required. File and remote-PCM
commands do not open the phone microphone.

The provider authenticates every command using `Message.sendingUid`, verifies that
the only package for that UID is Hermes, checks matching signatures and the
signature permission. Bundle identity is untrusted. Commands need a live `replyTo`
Messenger. The client must authenticate event `sendingUid` as the provider and
filter events by session ID and protocol version.

## Message envelope and commands

Every command includes `replyTo` and a `data` Bundle containing:

| Key | Type | Value |
| --- | --- | --- |
| `session_id` | String | New canonical UUID per session; reuse exactly for its commands |
| `protocol_version` | Int | `1` |

| `Message.what` | Command | Required additional data |
| ---: | --- | --- |
| `1` | START | None; opens live microphone capture |
| `2` | STOP | None; stops a live microphone session |
| `3` | CANCEL | None; discards the owned session |
| `4` | CMD_TRANSCRIBE_FILE | `audio_fd`, `sample_rate=16000`, `channels=1`, `encoding="pcm_s16le"` |
| `5` | START_REMOTE_PCM | Same audio metadata as command 4, with a readable pipe FD |
| `6` | FINISH_REMOTE_PCM | `byte_count` Long and `sha256` String for command 5 |

START and command 4/5 reject busy sessions; they do not preempt another owner.
STOP, CANCEL and FINISH must match the initiating UID, session ID and callback
Binder. Use a new UUID for every session. STOP is not synchronous: wait for a
terminal event. STOP on command 4 is unnecessary; command 5 must end with FINISH,
not STOP.

### Completed PCM file (command 4)

Pass a readable regular-file descriptor containing raw signed mono PCM16LE at
16 kHz—no WAV header. Size must be nonzero, even, and at most 9,600,000 bytes
(300 seconds) in this provider source. Providers predating this limit still enforce
3,840,000 bytes (120 seconds). Pipes, sockets, devices and paths/URIs are rejected.
The provider reads from offset zero, validates the file, closes its descriptor on every
path and does not open the microphone.

```kotlin
val id = UUID.randomUUID().toString()
ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
    service.send(Message.obtain(null, 4).apply {
        replyTo = callback
        data = Bundle().apply {
            putString("session_id", id)
            putInt("protocol_version", 1)
            putParcelable("audio_fd", fd)
            putInt("sample_rate", 16000)
            putInt("channels", 1)
            putString("encoding", "pcm_s16le")
        }
    })
}
```

The sender must finish writing before sending and must not modify the file during
processing. Its descriptor can close after `send`; the provider owns its transferred
copy. A valid file proceeds to final recognition and emits RESULT or ERROR.

### Remote streaming PCM (commands 5 and 6)

Command 5 accepts an ordered raw PCM pipe, capped at 9,600,000 bytes (five minutes).
The selected Nemotron or Fluid model is required; ML Kit is unsupported. Command 6
must carry the same session envelope, an even `byte_count` from 2 through 9,600,000,
and a 64-character lowercase SHA-256 of all raw PCM bytes.

After the user explicitly stops, the client completes its own stream validation,
closes the pipe writer and sends FINISH. Provider EOF and valid FINISH are both
required before finalization. Missing EOF/FINISH, count or digest mismatch, malformed
or duplicate FINISH and cancellation cannot produce a result. While input is active,
the provider may emit PARTIAL hypotheses; they are replaceable, unvalidated previews
and must never be submitted or persisted by the client.

## Events and lifecycle

Every event is sent to the supplied Messenger with `session_id` and
`protocol_version=1`.

| `Message.what` | Name | Additional data | Meaning |
| ---: | --- | --- | --- |
| `101` | STATE | `state` String | `starting`, `recording`, `recording_limit`, `loading` or `processing` |
| `102` | PARTIAL | `text` String | Replaceable preview for remote PCM command 5 only |
| `103` | RESULT | `text` String | Authoritative final transcript |
| `104` | ERROR | `error` String | Failure or rejection |

Live flow: START → `starting` → `recording` → STOP → `loading`/`processing` →
RESULT or ERROR. At the ten-minute microphone cap, the provider emits
`recording_limit`, stops/releases the microphone and waits for explicit STOP/CANCEL;
it does not auto-finalize. File flow is command 4 → `loading`/`processing` → terminal
event. Remote PCM flow ends with FINISH and EOF → `processing` → terminal event.
States may repeat.

The total session timeout is 15 minutes. A new live session is limited to ten
minutes; completed files to 300 seconds in this provider source (older providers
retain 120 seconds); remote PCM to five minutes. These limits are independent. Do not
start a new request while an old session is still draining.

Only RESULT is authoritative. Cancellation, callback death/failure, unbind, service
teardown or timeout suppresses output. Native inference already executing may not be
interruptible; engine ownership remains reserved until it and cleanup complete.
Cancellation has no acknowledgement. External results do not enter the overlay or
clipboard path; successful transcripts may be stored in local History.

Client-side review, lock/account checks and any prompt submission are the client's
responsibility. A received RESULT is not authorization to send or submit it.
Validate protocol changes against the current provider source and test with both
signed applications on Android.
