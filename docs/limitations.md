# Limitations and Outstanding Work

**Status:** Open risks and verification gaps
**Last reconciled:** 2026-12-01

## Known limitations

- The 2026-12-01 rerun environment exposes only OpenJDK 25.0.4.1. Gradle
  8.11.1/Kotlin 2.0.21 failed while parsing Java 25, so current unit tests and
  assemblies were not rerun successfully.
- JDK 21 and JDK 17 setup remains to be verified on the developer machine.

- IP-01 incident intake is implemented and unit-tested, but its Compose journey
  has not been demonstrated on an Android emulator or physical device.
- Incident synchronization, Copilot/Copilot SDK backend integration, provider
  status lookup, and external recovery automation are not implemented.
- IP-02 through IP-07 implement local deterministic workflows and persistence;
  live Copilot proposals, provider compatibility, provider monitoring and
  external task execution remain unimplemented.
- Readiness can be recorded locally, but external test evidence and live
  provider verification are not monitored or confirmed automatically.

- No live Firebase project configuration or `google-services.json` is present.
- Live Firebase Authentication is Not Verified.
- App Check provider code exists, but live token acquisition/enforcement is
  Not Verified.
- Live Firestore synchronization is Not Verified.
- Strict on-device/cloud inference is Not Verified on a live project/device.
- Gemini Nano/AICore availability remains a feasibility gate.
- No Android emulator or physical UI journey was available in recorded evidence.
- The fixed `local-human` approval actor is not bound to a Firebase UID.
- No full remote ledger mirror or bidirectional merge is implemented.
- Resolution operation live delivery/application needs verification.
- No local database encryption implementation is documented.
- Remote Config is not implemented.
- Signed release/deployment packaging is not verified.

## Unresolved decisions

1. Whether approval remains local-only or binds to an authenticated Firebase user.
2. Which process provisions production workspace roles and provider grants.
3. Which device/model/SDK combination qualifies for strict on-device inference.
4. Which model/project qualifies for strict cloud inference.
5. How resolution operations apply local or remote payload to ledger state.
6. Whether future cloud storage mirrors full records or remains operation-only.

## Hardware/environment constraints

- Android device or emulator is required for Compose/device verification.
- AICore/Gemini Nano support varies by device and model pack.
- Debug App Check and Play Integrity require suitable project/build/device setup.
- `domain` uses JVM toolchain 21; app Android source and bytecode use Java 17.

## Required follow-up work

- Provision Firebase and deploy/test rules.
- Perform physical/emulator UI verification.
- Verify strict AI on supported and unsupported devices.
- Test live WorkManager/Firestore delivery and restart behavior.
- Review security and bind human approval identity.
- Verify conflict application and database migration.
- Add implementation issues for any discrepancy requiring code changes.
