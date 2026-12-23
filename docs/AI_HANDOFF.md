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


### 2026-12-24 — GPT direction-sign correction (feature branch; awaiting review)

- **Branch:** `fix/direction-coordinate-signs`
- **Base:** `main` at `1b68b77c2176bb28ebc49dd9e910c083bd87f89c`
- **Scope correction:** The owner clarified that the reported real-device reversal originated in the separate native OpenGL port `MetroRift-v0.1.apk`, not in the Unity implementation. The current repository tree contains the Unity project only; it contains neither the native OpenGL source tree nor `MetroRift-v0.1.apk`. Therefore this branch does **not** claim to repair or rebuild the native APK.
- **Files changed:**
  - `MetroRift_Unity_Android/Assets/Scripts/ThirdPersonController.cs`: restored Unity's camera-relative horizontal movement to `forward * z + right * x`. Positive horizontal input now maps to the camera-relative right vector; forward/back remains on `forward * z`.
  - `MetroRift_Unity_Android/Assets/Scripts/CameraRig.cs`: restored `yaw += game.lookX`; editor Mouse X now uses the same positive-right yaw convention. Editor Mouse Y now subtracts positive upward mouse movement from pitch, matching the upward-look convention.
  - `MetroRift_Unity_Android/Assets/Scripts/MetroRiftBootstrap.cs`: documented the distinct coordinate origins. Touch Y grows upward, while IMGUI mouse Y grows downward, so the existing `lookY -= Event.current.delta.y` is intentionally retained. The IMGUI camera-drag handler is restricted to the left mouse button so it does not double-process the right-button Editor Mouse X/Y path.
  - `MetroRift_Unity_Android/Assets/Scripts/VehicleController.cs`: steering behavior was **not sign-flipped**. Added a comment documenting the existing convention: positive steer produces positive yaw (forward +Z rotates toward +X); when reversing, yaw is negated so reverse steering behaves oppositely. This is a source-level reasoning check, not a driving test.
- **Direction mapping review (static only):**
  - Walk: `moveX > 0` → `+right` → camera-relative right; `moveX < 0` → left.
  - Vehicle: `steer > 0` → positive yaw; with the Unity vehicle's forward +Z, positive yaw turns toward +X. When longitudinal velocity is reverse, yaw is negated.
  - Touch camera: finger right → positive `lookX` → positive yaw; finger left → negative yaw.
  - Touch vertical: finger up → positive `lookY` → lower orbit pitch → camera looks higher; finger down does the inverse.
  - IMGUI vertical: GUI Y is top-origin, so upward mouse movement has negative `delta.y`; the retained negation produces positive `lookY`, matching touch.
  - Editor right-mouse: positive Mouse X adds yaw; positive Mouse Y subtracts pitch, matching the same look convention. Left-button IMGUI drag and right-button Editor look are kept separate.
- **Validation:** Source expressions and sign paths were inspected after edits. No Unity Editor executable/build environment is available in this workflow, so Unity compilation, Android APK packaging, and installation were not performed. No device was available for physical-control tests.
- **Required owner/device retest (not performed):** walk left/right; drive left/right in forward and reverse; camera drag left/right; camera drag up/down; Editor left-button IMGUI drag and right-button Mouse X/Y. All are marked **UNTESTED ON DEVICE**.
- **Native OpenGL port:** The owner supplied the target relation `forward = (sin yaw, cos yaw)` and screen-right `(-cos yaw, sin yaw)`. The native source is not present in this repository, so the native walk, vehicle, and camera coordinate transforms remain unmodified and unresolved. The native source project (or its repository/branch) and the current APK are required to implement that port-side correction and produce a version-incremented installable APK.
- **Status:** Unity source sign correction submitted for review on this feature branch only. Native OpenGL fix, Unity build, APK, and all runtime/device acceptance tests remain outstanding. Do not mark the整改单 as passed until owner retest succeeds.


### 2026-12-24 — Native OpenGL direction correction v0.2 (feature branch)

- **Source baseline:** PR #3 branch `add/native-port-source`; working branch `fix/native-direction-v02`. PR #3 is the source branch for this work; this change set is based on it.
- **Files changed:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java`: corrected native walking and vehicle lateral basis to screen-right `(-cos(yaw), sin(yaw))`; inverted forward steering yaw sign to match that basis while preserving reverse steering inversion; changed rightward camera drag to decrease camera yaw. Forward/back and vertical camera drag mappings are unchanged. HUD label updated to v0.2.
  - `MetroRift_Native_Android/build.sh`: default versionName 0.2 and versionCode 2.
  - `MetroRift_Native_Android/README.md`: documents the v0.2 coordinate correction and different-key installation behavior.
  - `docs/NATIVE_DIRECTION_V02_HANDOFF.md`: detailed source-level direction matrix and build/device-test status.
- **Static validation:** reviewed the XZ basis and sign chain. For `F=(sin(yaw), cos(yaw))`, `R=(-cos(yaw), sin(yaw))`; walking and car lateral projection/reconstruction now use R. Positive steering applies negative yaw; the existing reverse inversion remains. Rightward drag subtracts camera yaw. `joyY`, forward/back acceleration, and vertical drag signs were not changed.
- **Build environment:** JDK 21 and `javac` are present, but Android SDK is absent: no `ANDROID_SDK_ROOT`, platform `android.jar`, `aapt2`, or `d8`. Outbound network access from the build container is unavailable. No APK was generated; APK size and SHA256 are unavailable.
- **Signing:** original v0.1 keystore is not present in the repository. A new signing key would require uninstalling v0.1 before installing v0.2; uninstalling may remove local app data.
- **Direction tests:** source-level mapping reviewed; all physical device tests remain **NOT TESTED**. See `docs/NATIVE_DIRECTION_V02_HANDOFF.md` for the itemized matrix.
- **Status:** source correction only; build, install, and real-device acceptance remain outstanding. Do not describe v0.2 as a tested APK.
### 2026-12-24 — Grok, Unity V3 delivery and 24 coins

- **Contributor / branch / commit:** Grok / `feat/v3-delivery-coins` / commit message `Add repeatable timed delivery and 16 more coins`
- **Goal:** First Unity V3 gameplay slice on top of `main` after PR #2. Intro mission unchanged. After it completes, a repeatable timed delivery unlocks. Coins grow from 8 to 24 without moving ids 0-7.
- **Files changed (exact repository paths):**
  - `MetroRift_Unity_Android/Assets/Scripts/MissionDirector.cs`
  - `MetroRift_Unity_Android/Assets/Scripts/LocalSaveSystem.cs`
  - `MetroRift_Unity_Android/Assets/Scripts/MetroRiftBootstrap.cs` (coin table and minimap marker only)
  - `docs/AI_HANDOFF.md`
- **Not changed:** `MetroRift_Native_Android/` (not in this repo), vehicle physics, traffic, pedestrians, camera, and input/direction signs. `CoinPickup.cs` still uses the existing bitmask and $25.
- **Implementation details:** Status **implemented / source-reviewed**.
  - `MissionState` keeps `ReachVehicle=0`, `DriveToCheckpoint=1`, `Complete=2`. Appended `DeliveryActive=3` and `DeliveryFailed=4`. `RestoreState` clamps to 0..4. Old saves of 0..2 still mean the intro.
  - Save key stays `metrorift_local_save_v2`. New fields are appended: `deliveryTimeLeft`, `deliveryDestIndex`, `deliveryOfferDistance`. JsonUtility leaves missing fields at 0, so an old save does not throw.
  - Delivery flow: intro complete or a failed order shows `ACCEPT`. Accept picks a road/sidewalk drop at least 28 m away when possible. Limit is `clamp(distance/8 + 22, 28, 100)` seconds. Success requires driving and the car within 6.5 m of the beacon. Payout is `round(50 + distance*2 + timeLeft*5)`. Timeout sets `DeliveryFailed` and the order can be accepted again. `Update` returns while `Time.timeScale <= 0`, so pause stops the clock. HUD uses the existing `mission.Objective` line. Minimap uses `D` for an active beacon and `X` for the intro checkpoint.
  - Coin ids 0-7 keep their previous positions. Ids 8-23 are new, still $25, still `coinsCollected` bits. 24 bits fit in the existing `int`.
- **Validation performed:** Read against `main` at `84a9ef5`. No Unity Editor. Not Unity-compiled, not Android-built, not device-tested.
- **Not tested:** Play Mode intro then delivery, pause freezing the timer, payout numbers, reload mid-delivery, old save upgrade, coin ids 8-23 actually spawning outside buildings.
- **Known risks / follow-up:** Beacon uses `Shader.Find("Standard")`, which can be null on Android. The accept button is IMGUI at (18, 52) and may overlap a long objective line. Delivery drops are a fixed list, not a navmesh. Do not merge until the lead reviews.

### 2026-12-24 — Native v0.2 device acceptance (lead)

- Lead built `MetroRift-v0.2.apk` from `fix/native-direction-v02` with the original v0.1 signing key (29,075 bytes, SHA256 f4761d552593dfea16b7d0f01f99a95626b45343ddc36e54d6a57a82b04cdaa8, same certificate, in-place upgrade).
- Owner device-tested on OPPO Find X8 Ultra and reported v0.2 OK (walking/driving/camera directions). PR #3 and PR #4 merged on that basis.
- Launcher icon is still the Android default in the repo drop; original icon not yet committed.


### 2026-12-24 — ChatGPT, native OpenGL visual pass v0.3 (feature branch; awaiting owner review)

- **Contributor / branch / base:** ChatGPT / `feat/native-v03-visuals` / `main` at `86ee940365799e56d53ac4488cc1a7e5f1c70249`.
- **Scope:** Native renderer visual pass only. No direction transforms, touch/joystick input, vehicle dynamics, mission, coin, SharedPreferences or save/load logic was intentionally changed.
- **Files changed:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java`: shader material IDs and uniform palette groups; fullscreen gradient sky face; 180-second smoothstep day/dusk/night palette blend; fog range/color transitions; building material palette and directional face shading; deterministic facade windows; roof antennas at the adjusted 22m threshold; additive crossed lamp cones and ground glow pools.
  - `MetroRift_Native_Android/build.sh`: default versionName 0.3 / versionCode 3.
  - `MetroRift_Native_Android/README.md`: v0.3 visual pass and validation notes.
  - `MetroRift_Native_Android/V03_VISUAL_HANDOFF.md`: shader encoding, palette values, geometry specs, design choices and test limitations.
- **Shader encoding:** Vertex records expanded from 7 to 8 floats: position(3), RGBA(4), material ID(1). IDs 1–4 select building palette uniforms; 5 asphalt; 6 sidewalk; 7 ground; 8 windows; 9 additive glow; 0 preserves existing baked-color geometry. The main fragment shader applies uniform palette colors and per-fragment lower-storey attenuation. The sky uses a separate camera-facing fullscreen quad and dedicated gradient shader.
- **Palette details:** 180-second cycle with smoothstep day→dusk→night→day transitions. Night values: sky top (12,18,42), horizon (36,38,74), fog (32,34,68), asphalt (34,38,48), sidewalk (72,76,92). Day top (78,146,224), horizon/fog (176,212,240). Dusk horizon (238,128,78), fog (214,122,86). Fog ranges day 55–210m, dusk 45–185m, night 35–155m.
- **Building/window details:** Face multipliers top ×1.12, +Z ×1.00, +X ×0.86, -X ×0.82, -Z ×0.72; fragment shader applies ×0.88 below 3.6m. Windows: 3.2m floor spacing, 3.0m column spacing, 1.40×1.75m, 0.04m protrusion. Deterministic hash chooses 36% lit for buildings ≥22m and 28% otherwise; lit colors 50% amber / 30% warm yellow / 20% cyan-white; unlit night glass RGB (22,30,52). Generated heights are 7–25m, so antenna threshold was lowered from the unavailable ≥28m to ≥22m.
- **Lamp glow:** Crossed additive cones plus ground pools reuse existing lamp locations; glow is disabled in day and fades with `nightLightFactor = night + 0.38 × dusk`.
- **Static validation:** Source-level assertions passed for eight-float stride/offsets, material/shader groups, exact supplied palette values, 180-second smoothstep cycle, fog ranges, building factors, window dimensions/spacing/probabilities/hash stability, additive glow and unchanged direction/input/vehicle/save code paths.
- **Build / device status:** APK not built in this workflow. No GLES 2.0 shader compile/link on device, real-device appearance, frame rate, GPU overdraw, thermal or memory measurements are claimed. Owner/product acceptance is outstanding.
- **Status:** Source implementation submitted for owner review only. Do not merge or claim runtime acceptance until the owner reviews the PR and tests the APK.
