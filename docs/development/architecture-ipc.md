# Architecture and IPC

`SpeechEngine` owns capture, recognizers and session cleanup. The accessibility
service and overlay handle local controls and focused-editor insertion.
`DictationControlService` is the signature-protected Messenger entry point for
external clients. Model management, text transforms and History remain separate
concerns.

Local and external sessions have distinct owners. Only the owner may Stop or Cancel
its session; an overlay action must never control an external session. Keep session
transitions ordered and session-guarded, and retain engine/native ownership until
in-flight work and cleanup finish.

Authenticate every external command using Android's `Message.sendingUid`, the
verified caller package/signature and the signature permission. Never trust a Bundle
package claim, public broadcast or unprotected intent. Match Stop/Cancel/Finish to
the initiating UID, session ID and callback Binder. Callback failure, death, unbind,
timeout or cancellation suppresses output.

The [external dictation specification](../external-dictation.md) is the canonical
wire contract. Completed-file input is raw mono PCM16LE at 16 kHz and is bounded to
300 seconds (9,600,000 bytes); conversion can additionally retain a 19.2 MB float
representation before model-specific state is considered. Before changing the
contract, reconcile `AndroidManifest.xml`, `DictationControlService.kt` and
`SpeechEngine.kt`, then coordinate the change with the actual client. Device-level
Binder identity and permission propagation require Android verification.
