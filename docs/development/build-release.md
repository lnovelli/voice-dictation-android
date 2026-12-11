# Build and release

Check the worktree, `app/build.gradle.kts` and `AndroidManifest.xml`; preserve
unrelated changes and use current source for version/package/ABI details.

Focused debug build:

```sh
./gradlew :app:assembleDebug --console=plain
```

Use focused compilation/static checks by default. A build or host probe does not
verify Android microphone, UI, Binder, recognition or performance behavior. Run
device tests only when requested and state what remains unverified.

For an authorized install, identify the exact device and package, verify the built
APK signer against the installed app, use `adb install -r` to preserve data, then
read back the installed version and APK hash. Do not uninstall as an update shortcut.

For publication, inspect the intended branch, tag, release assets and version first.
Keep signing/release inputs outside the repository; never expose or commit secrets.
Verify final APK metadata, signer and SHA-256, then read back the published assets.
Report build, install, device validation and publication as separate outcomes.
