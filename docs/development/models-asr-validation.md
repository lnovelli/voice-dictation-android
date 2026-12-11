# Models and ASR validation

## Model lifecycle

Treat `ModelInfo`/`ModelManager` and the current catalog as authoritative for asset
names, sizes, digests and model limits. Download over HTTPS into unique app-private
staging directories; validate archive paths, regular-file types, exact contents and
hashes before installation. On cancellation or failure, preserve the prior model.
Do not silently remove user models during migrations.

Installed files only establish readiness. They do not prove native ABI compatibility,
NPU execution, successful inference, accuracy, latency or memory use. Keep CPU and
QNN assets, model IDs and installation directories distinct; QNN contexts are
hardware/runtime-specific and must not silently fall back to CPU.

To regenerate Fluid Speech Pro SM8750 context binaries, follow the
[QNN conversion recipe](fluid-qnn/README.md). It records pinned inputs, export and
calibration steps, QAIRT conversion commands, tensor contracts, packaging and
verification limits. Review model, dataset and SDK licenses before use.

## ASR validation

For a regression, compare the same source audio, model/runtime, language, decoding
settings and text-processing preferences. Use human-reference targets and negative
controls (including silence, quiet speech, pauses and continuous speech); identify
synthetic audio as such. Host runs are diagnostic only. Measure recognition quality,
latency, memory, power and cancellation on target Android devices before making
claims.

Nemotron acoustic hotword bias is experimental and can alter unrelated words or
hallucinate. Keep it opt-in and off by default; spelling hints are a separate
post-recognition transform and cannot restore unheard words. Do not promote bias
settings based on a single positive example.

For ML Kit, check the exact feature/model status and handle unavailable, downloadable,
downloading and available states explicitly. Model availability is not inference
success. Do not silently substitute another recognizer or language.
