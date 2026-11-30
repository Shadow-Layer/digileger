# Deployment and Demonstration

**Status:** Intended process; live deployment Not Verified

## Intended Firebase setup

1. Create/select a Firebase project.
2. Register Android application ID `com.digileger.app`.
3. Enable Email/Password authentication.
4. Add `app/google-services.json` locally; do not commit it.
5. Configure App Check debug/provider support.
6. Enforce App Check for Firestore and other used products.
7. Provision member and provider-grant documents by trusted administration.
8. Deploy `firebase/firestore.rules`.

## Build and install

```shell
./gradlew :app:assembleDebug
./gradlew installDebug
./gradlew :app:assembleRelease
```

No signed release, Play Store pipeline, or distribution evidence exists.

## Compatible environment

The app declares `minSdk 26`, `targetSdk 35`, and `compileSdk 35`.

## Demo preparation

Use a fictional workspace and fictional Microsoft 365/Outlook disruption.
Prepare approved continuity procedure/record state; do not imply a live outage
or Microsoft integration.

Representative flow:

1. Create/select a workspace.
2. Create guided ledger entries for service, provider, asset, process,
   dependency, and readiness.
3. Confirm records only after review.
4. Create assessment, finding, evidence, and recommendation.
5. Approve, reject, or defer the recommendation.
6. Generate text; only approved recommendations should appear.
7. Activate continuity and verify approved Room-backed content.
8. Record an update offline and restart.
9. Reconnect and verify acknowledgement or preserved conflict.

## Failure scenarios

- Missing Firebase configuration: local-only mode.
- Missing Firebase account: sign-in required.
- No validated network: synchronization defers.
- On-device model unavailable: strict request fails without fallback.
- Cloud model unavailable: strict request fails.
- Missing evidence: missing/unknown state remains visible.
- Conflict: local/remote payload remains available for explicit choice.

## Verification checklist

- [ ] Debug build assembled
- [ ] APK installed on compatible device
- [ ] Local workspace/ledger workflow completed
- [ ] Assessment and approval workflow completed
- [ ] Offline continuity activation demonstrated
- [ ] Restart recovery demonstrated
- [ ] Firebase Auth live
- [ ] App Check enforcement live
- [ ] Firestore live synchronization
- [ ] Conflict reconciliation live
- [ ] Strict on-device inference live
- [ ] Strict cloud inference live

Items without evidence remain Not Verified.
