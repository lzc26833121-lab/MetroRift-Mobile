# MetroRift-Mobile — Multi-AI Collaboration Handoff

> Read this file before editing. This document distinguishes files actually present in GitHub from changes described in chat or supplied in external archives. Never assume a described file exists until you verify it in the checked-out branch.

## 1. Verified GitHub repository state

- Repository: `lzc26833121-lab/MetroRift-Mobile`
- Branch checked: `main`
- Unity target stated by the archive: Unity 2022.3.62f1 / Android. That version string is in `MetroRift_Unity_Android/ProjectSettings/ProjectVersion.txt`. It has not been confirmed by opening the project in Unity Editor.
- Before 2026-12-24, `main` contained only `MetroRift_Unity_Android_Prototype.zip` (14,369 bytes), `README.md`, and this document. There was no expanded Unity tree.
- After the 2026-12-24 Grok commit, `main` contains both:
  - `MetroRift_Unity_Android_Prototype.zip` — original 14,369-byte snapshot, kept unchanged.
  - `MetroRift_Unity_Android/` — that same snapshot unpacked, then edited in source. This is the tree to open in Unity.
  - `README.md`, `.gitignore`, `docs/AI_HANDOFF.md`
- `MetroRift_Unity_Android/Assets/Scripts/VehicleController.cs` is the small prototype script after this commit. It is **not** the external V3 controller.
- These paths are still **not** in the repository: `OpenWorldExtras.cs`, `CityVisuals.cs`, `Sky.mat`, `Glow.mat`, `Assets/Resources/Base.mat`.
- No `fix/playability` branch was present when the remote was checked. Grok's edit is the commit described in the change log below, not that missing branch.

## 2. Separate change description supplied in chat — NOT verified in main

The project owner supplied a change note describing a separate V3 / `fix/playability` work set. It reported:

### Reported fixes
- Add `imgui` and `jsonserialize` module entries to `manifest.json`.
- Rewrite `VehicleController` for code-controlled acceleration, braking, reverse, and grip with a low-friction body.
- Track individual touch fingers to allow throttle + steering; make sprint hold-to-use.
- Remove duplicate camera-drag handling in `OnGUI`.
- Add `Resources/Base.mat` for shared color materials.
- Add kinematic rigidbodies to traffic vehicles.
- Remove colliders from mission markers.
- Flatten sidewalks and remove sidewalk colliders so curbs do not block vehicles.
- Use static batching, remove decorative colliders, and keep pedestrians on sidewalks.

### Reported gameplay additions
- `OpenWorldExtras.cs`: 24 collectible coins that award money.
- Repeatable timed delivery activity after the opening mission.
- Vehicle RESET button.
- Persist money and coin progress.

### Reported visual additions
- `CityVisuals.cs`: procedural sky, soft shadows, anti-aliasing, glossy materials, building windows with night lighting, roof details, simple human models, and vehicle details.
- Explicit Android checks requested for `Sky.mat` / `Glow.mat` and frame rate.

**Status:** These are owner-supplied change notes only. They are not evidence that these files or changes exist in the current GitHub `main` branch. Do not claim they are integrated until the actual source archive/branch is obtained and inspected.

## 3. GPT follow-up work previously reported in chat — NOT in verified repository baseline

A prior assistant message claimed to have produced a `MetroRift_v3_improved.zip` with vehicle collider cleanup, center-of-mass and steering/braking adjustments, removal of decorative city colliders, and a grounded-state grace period.

That archive was generated in the chat workflow; it was **not shown to be committed to this GitHub repository**. Its contents have not been independently verified against `main`. Do not assume those changes are in the repository.

## 4. Immediate integration workflow

1. Obtain the actual V3 source archive or the branch containing the V3 changes.
2. Inspect its complete file tree and compare it with the 14 KB prototype archive currently on `main`.
3. Identify the real Unity project root (look for `Assets/`, `Packages/manifest.json`, and `ProjectSettings/`).
4. Only then document exact source files and merge or upload the intended version.
5. Keep `MetroRift_Unity_Android_Prototype.zip` until the owner approves deleting it. The unpacked folder does not replace that archive.
6. Do not claim compilation, Android packaging, or device testing without logs/evidence.

## 5. Review checklist after source is available

- Vehicle collider hierarchy and friction materials; acceleration, braking, reverse, steering, slopes, collision, and reset.
- Multi-touch throttle + steering, finger cancellation, pause/resume, and varied screen aspect ratios.
- Camera drag versus UI touch ownership.
- Android shader/material behavior for sky, glow/emission, and night windows.
- CPU/GPU frame time and frame pacing on a representative Android device.
- Save/load compatibility for money and collectibles.
- Delivery mission unlock, timeout, reward, pause, and restart behavior.
- Unity compilation using the exact editor version recorded in the project.

## 6. Collaboration rules

- Read this file and inspect the actual checked-out branch before editing.
- Distinguish **present in repository**, **provided externally**, **described but not inspected**, and **implemented by this contributor**.
- Never invent paths, files, build results, or test results.
- Make focused changes and inspect diffs before overwriting another contributor's work.
- Preserve Unity version and project architecture unless a migration is agreed.
- Keep package manifest and lock file consistent.
- Never commit signing keys, passwords, tokens, or private data.
- Use feature branches and pull requests for substantial changes.
- Update this document with exact files, commit/branch, validation evidence, and remaining risks.

## 7. Change log

### 2026-12-23 — GPT correction
- Corrected the previous handoff, which incorrectly described chat-provided V3 change notes as if they were code already present in GitHub.
- Recorded the verified `main` root: 14,369-byte prototype ZIP, `README.md`, and this document.
- Marked the V3 feature list and previously reported GPT follow-up archive as external/unverified, not integrated into `main`.
- No Unity compile, Android build, or device test is claimed.

### 2026-12-24 — Grok, prototype playability pass

- **Contributor / branch / commit:** Grok / `main` / commit message `Add edited prototype tree without removing the original zip`
- **Goal:** Edit the prototype that is actually inside the 14 KB zip. Do not treat the external V3 notes as repository code. Leave the zip in place.
- **Files changed (exact repository paths):**
  - Added `MetroRift_Unity_Android/` (scene, `Packages/manifest.json`, `ProjectSettings`, and scripts unpacked from the zip, then edited)
  - Added `.gitignore`
  - Updated `README.md`
  - Updated `docs/AI_HANDOFF.md`
  - Not deleted: `MetroRift_Unity_Android_Prototype.zip`
  - New script: `MetroRift_Unity_Android/Assets/Scripts/CoinPickup.cs`
  - Edited scripts: `MetroRiftBootstrap.cs`, `VehicleController.cs`, `ThirdPersonController.cs`, `CameraRig.cs`, `TrafficVehicleAI.cs`, `PedestrianAI.cs`, `MissionDirector.cs`, `LocalSaveSystem.cs`
  - `DayNightCycle.cs` was unpacked and not logically changed
- **Implementation details:** Status **implemented / source-reviewed**.
  - Player car keeps one root `BoxCollider`. Body, roof, and wheel colliders are removed. Center of mass is lowered. Continuous collision detection is on.
  - Brake while forward speed is above 0.8 m/s; reverse force only below that. Steering fades in from 0.6 m/s and drops between 8 and 22 m/s. Reverse yaw is flipped. Planar speed cap is 22 m/s.
  - Lane marks, crosswalks, sidewalks, window bands, trees, lamps, and the mission marker no longer collide. Buildings and roads still do.
  - Traffic uses a kinematic rigidbody and `MovePosition`. Pedestrians have no collider and stay on one sidewalk axis.
  - On-foot grounded state expires 0.12 s after the last ground contact, so a landing no longer enables infinite jumps.
  - Editor keyboard no longer overwrites a live touch stick with a zero axis. Mouse look is skipped while `Input.touchCount > 0`. Sprint is hold. Pause clears throttle and move. `E` enters/exits, `R` or the RESET button resets the car onto the road and clears velocity.
  - Exit tries four offsets. Eight coins at $25 are saved with `money`, a `coinsCollected` bitmask, and `driving` on the existing PlayerPrefs key `metrorift_local_save_v2`.
- **Validation performed:** Diffed against the zip bytes on `main` at `6a57851`. No Unity Editor in this environment. Not Unity-compiled, not Android-built, not device-tested.
- **Not tested:** Play Mode, building collisions, device multi-touch, upgrading a real old save, coin triggers, `Shader.Find("Standard")` on Android, frame rate.
- **Known risks / follow-up:** Pitch and roll are frozen, so slopes are unknown. Sidewalks are visual only. The external V3 delivery loop, 24-coin layout, and `CityVisuals` are still absent. Do not paste an unseen zip over `MetroRift_Unity_Android/`.

### Required entry format for future contributors

- **Contributor / branch / commit:**
- **Goal:**
- **Files changed (exact repository paths):**
- **Implementation details:**
- **Validation performed:** exact Unity version, build target, device/API, logs, and result.
- **Not tested:**
- **Known risks / follow-up:**

SEE_FULL_HISTORY_IN_MAIN_PLUS_NEW_ENTRY_BELOW

### 2026-12-24 — Grok, Unity delivery difficulty/chain + impact reactions (feature branch; awaiting lead review)

- **Contributor / branch / commit:** Grok / `feat/unity-delivery-plus` / (this branch)
- **Goal:** Add delivery difficulty tiers and consecutive-chain payout bonus (tunable). Traffic vehicles brake and flash when hit by the player car; nearby pedestrians scare and flee. Only `MetroRift_Unity_Android/`. No NavMesh, no new packages, no direction/input symbols, mission state machine enum values, or save-field schema changes. Native tree untouched.
- **Files changed (exact repository paths):**
  - `MetroRift_Unity_Android/Assets/Scripts/MissionDirector.cs`
  - `MetroRift_Unity_Android/Assets/Scripts/TrafficVehicleAI.cs`
  - `MetroRift_Unity_Android/Assets/Scripts/PedestrianAI.cs`
  - `docs/AI_HANDOFF.md` (append only)
- **Not changed:** LocalSaveSystem fields, VehicleController, Bootstrap, CameraRig, ThirdPersonController, native Android, EditorBuildSettings, Packages.
- **Implementation details:** Status **implemented / source-reviewed only**.
  - **Delivery difficulty:** `DeliveryDifficulty` Easy/Normal/Hard. Tunables: `easyTimeScale=1.25`, `normalTimeScale=1.0`, `hardTimeScale=0.72`, `easyPayScale=0.85`, `normalPayScale=1.0`, `hardPayScale=1.35`. `cycleDifficulty=true` advances tier after each success. Beacon tint: green/orange/red by tier. HUD shows tier and streak.
  - **Chain streak:** runtime `chainStreak` (not persisted). Bonus `1 + min(maxChainBonus, streak * chainBonusPerStreak)` with defaults `chainBonusPerStreak=0.12`, `maxChainBonus=0.60`. Fail resets streak to 0.
  - **Traffic impact:** `OnCollisionEnter` vs player vehicle when `relativeVelocity >= impactMinRelativeSpeed` (default 3.5). Enters `startledDuration` (default 2.2s): speed 0, body color flashes red at `flashHz=6`. Calls `PedestrianAI.Scare` on peds within 14 m.
  - **Pedestrian scare:** public `Scare(duration)`; also auto-scares when player vehicle approaches fast (`fastApproachSpeed=8`). Extends `fleeTimer`, abandons destination toward sidewalk.
- **Validation performed:** Source review against `main` at `b6b02dc`. No Unity Editor. Not compiled, not Android-built, not device-tested.
- **Not tested:** Play Mode difficulty cycle, payout math, streak persistence across Accept, collision reaction on kinematic traffic, flash visibility, pedestrian Scare under real impacts, multi-car FindObjectsOfType cost.
- **Known risks / follow-up:** Kinematic traffic may not always generate Collision events depending on Rigidbody setup; if impacts never fire, consider a short overlap sphere check as a fallback. Chain streak is runtime-only (resets on reload). Do not merge until lead reviews.
