# Text and History

## Final text

Keep all recognition paths on the shared final-result pipeline. Evaluate the AI
minimum-word gate after spelling hints, literal replacements and filler filtering,
but before number conversion. Final output applies number conversion and filler
filtering. Keep text-only transforms independent from decoder/model initialization.
Validate and bound user rules, preserve saved custom prompts, and avoid recursive
replacement or treating transcript text as instructions.

The minimum-word threshold is checked before number conversion. The optional
ambiguous-number exception can invoke AI polishing below the threshold for qualifying
numeric phrases or “one” (except “one another”); it still requires AI polishing to be
enabled. Static conversion is separate and must not infer sums or convert standalone
“one”.

## AI polishing

Polishing is optional. The shared user setting is applied to HTTP and Android GenAI,
including History retries: temperature ranges from 0.0 to 1.0 in 0.1 steps and
defaults to 0.0. Lower values reduce variation but do not guarantee identical
outputs. Valid prompt, endpoint and model edits save automatically; invalid edits
show errors and retain the last valid value. Availability checks must not silently
disable the user's saved polishing preference.

HTTP sends the rendered prompt and transcript text (plus optional vocabulary hints)
to the configured endpoint; it never sends audio. Require explicit consent before
History sends text remotely. Permit HTTPS except for loopback-only HTTP, bound
requests and responses, disable redirects, and never log prompts, transcripts,
vocabulary, credentials or endpoint details.

On-device polishing uses ML Kit Language Identification and Prompt API. Check model
status and `Feature.SYSTEM_PROMPT`; do not download automatically or fall back to
HTTP. Keep prompt and transcript on-device and do not log detected language.
Google documents that AICore may block Prompt API inference while the app UI is in
the background, even with a foreground service. Local floating dictation uses a
visible, cancellable polishing activity and waits for it to be focused before calling
the model. Return to the original app afterwards; never put transcript text in the
activity intent. Show a specific toast for background-blocked inference or failure to
open the screen, and a generic toast for other failed or rejected polishing outside
History; never report failure on cancellation. A length rejection produces a short,
specific toast for either provider and all paths, including History; suppress the
duplicate History completion toast in that case.

For both providers, substitute `{{RAW_TRANSCRIPT}}` after stripping `<` and `>` from
ASR input. Keep legacy prompts without the placeholder working by appending a tagged
transcript. Request cleaned plain text; reject blank or implausibly sized output
(outside 0.30–1.25 of input code-point length) and preserve the original on errors.
The lower bound allows substantial self-corrections; it cannot guarantee the model
preserved all intended meaning.
Treat model output as untrusted text, not structured data.

## History and settings

History keeps the original bounded WAV, row identity and timestamp while a retry
runs. Reprocessing uses the selected recognizer and a consented snapshot of polishing
provider/endpoint/model/prompt/vocabulary; later changes must not redirect that
request. Snapshot final text settings at session start for completed audio and at
Stop for live dictation. Update the row only after a nonblank success. Cancel or failure preserves
the old transcript/audio, and History output never auto-pastes or submits.
Report recognition (including setup, VAD and filtering), polishing and total elapsed
time using a monotonic clock. Distinguish skipped/off polishing from an attempted
polish that failed or was rejected and kept the original. Total also includes file
loading, final text transforms and cleanup.

Keep History retention bounded; reducing it requires confirmation before deleting
entries and matching audio. Settings import must validate everything before writing
and must not silently trim History. Settings backups are unencrypted and may contain
private vocabulary, endpoints and prompts. They exclude History/audio; Android backup
behavior depends on device transport, while app code excludes saved audio and models.
