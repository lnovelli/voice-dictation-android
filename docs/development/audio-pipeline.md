# Audio pipeline

`SpeechEngine` owns microphone capture, recognition sessions and native-resource
lifecycle. Preserve the original bounded 16 kHz mono PCM for final processing and
History. Capture must not wait on inference or silently discard samples; native
recognition and cleanup remain serialized under the engine lock.

## Recognition paths

- **Nemotron:** one online recognizer consumes ordered audio blocks during capture.
  Stop drains input and flushes that stream. Live previews are replaceable display
  hypotheses, never the final result.
- **Fluid Speech Pro CPU/NPU:** offline TDT recognition runs after Stop. VAD chooses
  boundaries; every captured sample is assigned to one chunk. The selected model's
  fixed window is a hard limit, not a promise of boundary-free recognition.
  Experimental SM8750 models require their matching QNN context and do not silently
  fall back to CPU. See the [NPU conversion guide](fluid-qnn/README.md).
- **ML Kit GenAI Speech Recognition Advanced:** one-shot processing after capture;
  its explicit speech locale is not language auto-detection.

The optional Fluid high-pass filter applies to a separate final-decode waveform;
saved audio and other models are unaffected. Treat its accuracy impact as unverified.

## Session safety

Snapshot model and text settings for a session. Stop may wait for queued or in-flight
native work; Cancel suppresses output but cannot interrupt an executing JNI call.
Keep ownership and native resources reserved until that call and cleanup finish.
Preview, VAD and filtering must never become substitutes for authoritative original
audio or a successful final decode.

Live microphone, completed-file IPC and remote PCM have different limits and
ownership rules. Follow the [IPC specification](../external-dictation.md); do not
assume one path opens the microphone or shares another path's timeout.

For final text ordering, polishing and History behavior, see
[Text and History](text-history.md). A successful build or host inference does not
verify device audio, recognition quality, latency, memory use or cancellation.
