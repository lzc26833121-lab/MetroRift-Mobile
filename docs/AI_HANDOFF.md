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

### 2026-12-24 — Grok, Unity compile-readiness (feature branch; awaiting lead review)

- **Contributor / branch / commit:** Grok / `fix/unity-build-readiness` / (this branch)
- **Goal:** Make the Unity 2022.3.62f1 project closer to Editor-open / compile / Android-package ready. No gameplay, direction, vehicle, or mission behavior changes.
- **Files changed (exact repository paths):**
  - `MetroRift_Unity_Android/Packages/manifest.json` — added `com.unity.modules.imgui` and `com.unity.modules.jsonserialize` (both 1.0.0); removed unused `com.unity.modules.ai` and `com.unity.modules.xr`; kept `physics` and `ui`.
  - `MetroRift_Unity_Android/ProjectSettings/ProjectSettings.asset` — scaffolded Android-oriented PlayerSettings (package identity, min API 24, IL2CPP backend, ARM64 architecture bit, landscape-friendly defaults). **Source scaffold only; Editor will re-serialize on first open.**
  - `MetroRift_Unity_Android/ProjectSettings/GraphicsSettings.asset` — Always Included Shaders list includes built-in Standard (fileID 46) among common defaults to reduce strip risk for runtime `Shader.Find("Standard")`.
  - `MetroRift_Unity_Android/Assets/Scripts/MissionDirector.cs` — `Shader.Find("Standard")` replaced with `ResolveLitShader()` that falls back to Mobile/Diffuse → Legacy Diffuse → Unlit/Color if Standard is missing.
  - `docs/AI_HANDOFF.md` — this entry.
- **Not changed:** gameplay logic, mission flow, coin layout, vehicle physics, input/direction signs, native Android tree.
- **Static review notes (source-reviewed only):**
  - **Fixed:** missing imgui / jsonserialize modules required by OnGUI + JsonUtility; MissionDirector Standard strip risk mitigated by fallback + GraphicsSettings entry.
  - **Still open / cannot confirm without Editor:**
    - `MetroRiftBootstrap.cs` still has `using UnityEngine.EventSystems;` (no EventSystem types used). Harmless while `com.unity.modules.ui` is present; safe to delete the using in a follow-up.
    - `MetroRiftBootstrap.MakeCube` still uses raw `Shader.Find("Standard")` (same strip risk as MissionDirector had). Same `ResolveLitShader` pattern should be applied there; left for Editor verification to avoid large rewrite in this pass.
    - `FindObjectOfType` is valid in 2022.3 (obsolete only in later versions).
    - Full ProjectSettings set (QualitySettings, TagManager, InputManager, AudioManager, etc.) remains incomplete; Unity regenerates defaults on first open. Android package name string (`applicationIdentifier`) may still need an explicit `com.metrorift.mobile` set inside the Editor Player Settings UI.
    - No `packages-lock.json`; Package Manager will resolve on open.
    - Scene `MetroRift.unity` is minimal; bootstrap creates world at runtime.
- **Validation performed:** Static source review against scripts and 2022.3 module list. No Unity Editor, no compile, no Android build, no device test.
- **Not tested:** Opening project in 2022.3.62f1, Play Mode, IL2CPP Android APK, Always Included Shaders effectiveness, fallback shader appearance.
- **Known risks / follow-up:** Do not merge until lead accepts. After first Editor open, commit the re-serialized ProjectSettings and any missing modules lock. Apply the same shader helper to Bootstrap.MakeCube. Confirm package name / orientation / ARM64 in Player Settings UI.
### 2026-12-24 — Grok, Unity traffic + pedestrian upgrade (feature branch; awaiting lead review)

- **Contributor / branch / commit:** Grok / `feat/unity-traffic-peds` / (this branch)
- **Goal:** Clear build-readiness leftovers (shared shader helper, drop unused EventSystems using). Upgrade kinematic traffic and pedestrians: intersection slowdown, follow gap, stop when player blocks; crosswalk crossings, vehicle flee, stay off road center. No NavMesh, no new packages, no direction/input/mission/save changes. Native tree untouched.
- **Files changed (exact repository paths):**
  - `MetroRift_Unity_Android/Assets/Scripts/MetroRiftShaders.cs` (new shared helper)
  - `MetroRift_Unity_Android/Assets/Scripts/MetroRiftBootstrap.cs` (MakeCube uses shared helper; removed unused `using UnityEngine.EventSystems`)
  - `MetroRift_Unity_Android/Assets/Scripts/MissionDirector.cs` (calls shared helper; local ResolveLitShader removed)
  - `MetroRift_Unity_Android/Assets/Scripts/TrafficVehicleAI.cs` (rewritten with tunable fields)
  - `MetroRift_Unity_Android/Assets/Scripts/PedestrianAI.cs` (rewritten with tunable fields)
  - `docs/AI_HANDOFF.md`
- **Not changed:** EditorBuildSettings already lists `Assets/Scenes/MetroRift.unity`. VehicleController, ThirdPersonController, CameraRig, LocalSaveSystem fields, mission state machine, native Android, input/direction signs.
- **Implementation details:** Status **implemented / source-reviewed only**.
  - Shared `MetroRiftShaders.ResolveLitShader()`: Standard → Mobile/Diffuse → Legacy Diffuse → Unlit/Color.
  - Traffic: cruise (default random 7–11 m/s), intersection factor 0.35 inside ±14 m of crossroads, followDistance 9, stopDistance 4, lookAhead 22, laneHalfWidth 2.4. Scans player vehicle and other TrafficVehicleAI peers; hard-stops when obstacle closer than stopDistance in-lane ahead. Still kinematic MovePosition, wrap at ±112.
  - Pedestrians: base walk 1.05–1.55, fleeSpeedMultiplier 2.1, crosswalkChance 0.18, vehicleThreatRange 11, vehiclePanicRange 5, roadHalfWidth 7.2, sidewalkOffset 9.2. Occasional destinations cross at ±6.4 crosswalk bands to opposite sidewalk. ConstrainToWalkable keeps non-crossing agents off road interior; flee pushes toward nearest sidewalk axis.
- **Validation performed:** Source review against main at `f7b13e8`. No Unity Editor. Not compiled, not Android-built, not device-tested.
- **Not tested:** Play Mode intersection slowdown, multi-car following, player blocking stop, pedestrian crosswalk path, flee under player approach, building intrusion, frame cost of FindObjectsOfType peer scan.
- **Known risks / follow-up:** FindObjectsOfType each FixedUpdate is fine for 5 traffic cars but should be cached if traffic count grows. Pedestrian crossing is heuristic (no navmesh) and may briefly clip curb visuals. Do not merge until lead reviews.

### 2026-12-24 — ChatGPT, native OpenGL visual pass v0.3 (feature branch; awaiting owner review)

- **Contributor / branch / base:** ChatGPT / `feat/native-v03-visuals` / requested base `main` at `86ee940365799e56d53ac4488cc1a7e5f1c70249`. Main subsequently gained six commits (Unity project changes and project-team documentation); those latest main changes were incorporated into the feature branch without editing or reverting their Unity files.
- **Scope:** Native renderer visuals, build version and docs only. No direction transforms, input/touch, vehicle dynamics, mission, coin, SharedPreferences or save/load logic was intentionally changed.
- **Files changed:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java`
  - `MetroRift_Native_Android/build.sh` (versionName 0.3 / versionCode 3)
  - `MetroRift_Native_Android/README.md`
  - `MetroRift_Native_Android/V03_VISUAL_HANDOFF.md`
  - `docs/AI_HANDOFF.md`
- **Shader encoding:** Vertex record is 8 floats: position(3), RGBA(4), material ID(1). IDs 1–4 are building palette families; 5 asphalt; 6 sidewalk; 7 ground; 8.x lit windows; 9.x unlit windows; 10 additive glow; 11 roof palette; 0 retains existing baked-color geometry. Fractional window material bits encode face and floor parity. The fragment shader receives uniform palette weights/colors and world Y for the lower-storey factor. Sky is a separate camera-facing fullscreen gradient plane and shader.
- **Cycle:** 180 seconds, smoothstep schedule [0,.06) night→dusk, [.06,.12) dusk→day, [.12,.52) day, [.52,.62) day→dusk, [.62,.72) dusk→night, [.72,1) night. Night-light factor is 0 on [.12,.54), ramps on [.54,.68), 1 on [.68,.98), then fades across [.98,1) and [0,.12).
- **Palette:** Day sky top (78,146,224), horizon/fog (176,212,240); dusk sky top (52,48,102), horizon (238,128,78), fog (214,122,86); night sky top (12,18,42), horizon (36,38,74), fog (32,34,68). Asphalt day/dusk/night: (68,72,80)/(62,54,64)/(34,38,48); sidewalk: (158,162,168)/(138,118,112)/(72,76,92). Fog ranges day 55–210m, dusk 45–185m, night 35–155m. Four building palettes match Gemini's A–D RGB values; see native handoff.
- **Building/window details:** +Y ×1.12, +Z ×1.00, +X ×0.86, -X ×0.82, -Z ×0.72; fragment shader applies ×0.88 at y≤3.6m. Windows reserve 3.6m base / 1.4m roof, use 3.2m floor and 3.0m column spacing, 1.40×1.75m panels, 0.04m protrusion, stable hash and neighbor grouping. Final lit rates target 36% at ≥22m and 28% below; lit tint split 50/30/20 with supplied RGB values; unlit glass alternates (22,30,52)/(16,22,40). Day/dusk reflection tints are face-dependent with deterministic ±6% parity. Buildings are 7–25m, so antenna threshold is 22m instead of unavailable 28m.
- **Lamp glow:** Crossed additive trapezoid cones (top width .45m at y5.55m; base width 3.2m at y2.60m; top alpha .32×factor fading to zero) plus 8-sided ground pool (radius 4.2m, center alpha .22×factor). Uses `GL_SRC_ALPHA, GL_ONE`, depth writes disabled. Pool y is .18m rather than spec .03m because existing lamps sit on sidewalks with top y=.17m; .03m would be occluded.
- **Static validation:** Source assertions passed for vertex layout/offsets, material groups, exact palette values and cycle windows, fog distances, face factors, window dimensions/reserves/hash/rates/tints, additive geometry/blend and unchanged gameplay/input/save sections.
- **Build / device status:** APK not built. GLES 2.0 shader compile/link, real-device screenshots, FPS, GPU overdraw, thermal and memory behavior have not been tested. Owner/product acceptance is outstanding.
- **Status:** Source-only PR for review. Do not merge or claim runtime acceptance until the owner reviews and tests the APK.

- Lead update: built MetroRift-v0.3.apk (33,171B, SHA256 0f44c6af61f6234013c1e86a8d4b24477d4bca7df7288a70603092efc7dca9b1, original signing key); owner screenshot-reviewed night scene and delegated merge decision to lead; merged with follow-ups: lit windows too sparse/dim vs concept, legacy window bands remain, HUD oversized (Gemini HUD spec next batch).


### 2026-12-24 — ChatGPT, Unity first Android APK build path (feature branch; awaiting owner review)

- **Contributor / branch / base:** ChatGPT / `fix/unity-first-build` / `main` at `b6b02dc251cf266ce507b85f734f2227ffb63f16`.
- **Goal:** Make a reproducible Unity 2022.3.62f1 Android APK build path available without pretending the repository can supply a proprietary Unity Editor license or a locally installed toolchain.
- **Verified project prerequisites:**
  - Unity project root is `MetroRift_Unity_Android/`; `ProjectSettings/ProjectVersion.txt` pins Editor `2022.3.62f1`.
  - `ProjectSettings/EditorBuildSettings.asset` enables `Assets/Scenes/MetroRift.unity`.
  - `Packages/manifest.json` currently lists only built-in modules: `imgui`, `jsonserialize`, `physics`, and `ui`. No third-party packages are declared. A generated `packages-lock.json` is not present; Unity Package Manager can generate it when the exact Editor opens the project.
  - Android is already configured for ARM64 (`AndroidTargetArchitectures: 2`) and IL2CPP (`scriptingBackend.Android: 1`), with minimum SDK 24 and automatic/default target SDK.
  - No Unity Editor installation, license file, Android SDK/NDK, OpenJDK, custom Gradle templates, or Gradle wrapper is present in the repository. Unity generates the Gradle project/wrapper during Android build; do not commit a random standalone Gradle toolchain without a concrete build error.
  - No release keystore is present. Never add signing keys or passwords to Git.
- **Files changed:**
  - Added `MetroRift_Unity_Android/Assets/Editor/AndroidBuild.cs`: batch-mode build entry point `MetroRift.Editor.AndroidBuild.Build`; validates enabled scenes, switches active target to Android, forces APK rather than AAB, accepts GameCI `-customBuildPath`, and fails on unsuccessful build or missing output.
  - Added `.github/workflows/unity-android-apk.yml`: pull-request and manual workflow using `game-ci/unity-builder@v4`, exact Editor `2022.3.62f1`, Android target, and APK artifact upload. It checks for the required `UNITY_LICENSE` secret before attempting the build.
  - Added `docs/UNITY_ANDROID_BUILD.md`: verified prerequisites, license setup, local batch command, Gradle/SDK/NDK explanation, signing and fallback routes.
  - Updated this file by appending this section only; prior history was retained.
- **What owner must supply:** Add a valid Unity license file as GitHub Actions repository secret `UNITY_LICENSE` (Settings → Secrets and variables → Actions). The license itself is not included in source control. If hosted activation is unavailable for the owner's entitlement, use Unity Hub with the exact 2022.3.62f1 Editor and Android Build Support (SDK & NDK Tools + OpenJDK), or a self-hosted runner activated under the owner's Unity account.
- **Build/signing behavior:** Workflow requests an APK, not AAB. It does not use the product's original release keystore; output is for first install testing only. A protected signing step and separately managed keystore secrets are still required for release distribution.
- **Validation performed:** Compared ProjectVersion, manifest, enabled build scene, Android architecture/backend/min SDK, Gradle template flags, and current handoff state against `main`. Reviewed the new C# build entry point and workflow wiring; verified the workflow uses the exact Editor version and artifact path. Verified the workflow license expression after correction. This is repository/source inspection only.
- **Not tested:** No Unity Editor is available in this execution environment; no license secret was supplied; GameCI workflow has not run; no C# Editor compilation, Unity asset import, Gradle task, IL2CPP native build, APK output, signing, installation, or physical-device test is claimed.
- **Known risks / follow-up:** First CI run may reveal a GameCI image/tag or license-entitlement issue; preserve the complete Editor/Gradle log and adjust only from that evidence. Android SDK/NDK/JDK versions should come from the Unity 2022.3.62f1 Android module image/installation, not arbitrary latest versions. The project's Android target SDK is automatic/default and should be reviewed against current Play distribution requirements before store release. Runtime behavior and performance remain owner/device acceptance items.
- **Status:** Build path and handoff documentation submitted on a feature branch. APK has **not** been built. Do not merge or describe the build pipeline as verified until the owner adds the license and a successful CI or local Editor build produces the artifact.
# MetroRift-Mobile — Multi-AI Collaboration Handoff

> Read this file before editing. This document distinguishes files actually present in GitHub from changes described in chat or supplied in external archives. Never assume a described file exists until you verify it in the checked-out branch.

## Note on this branch

The complete historical change log is identical to `main` at `b6b02dc` (including all entries through native v0.3 merge and the traffic/pedestrian upgrade). That full text is preserved on `main` and was restored by the lead in commit `262c266`. This branch **appends** the following entry only; it does not delete prior sections.

If a tool-size limit forced a short file in an intermediate commit, treat `main`'s `docs/AI_HANDOFF.md` as the authoritative history and this entry as the additive record for `feat/unity-delivery-plus`.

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
- **Not tested:** Play Mode difficulty cycle, payout math, streak across Accept, collision reaction on kinematic traffic, flash visibility, pedestrian Scare under real impacts, multi-car FindObjectsOfType cost.
- **Known risks / follow-up:** Kinematic traffic may not always generate Collision events depending on Rigidbody setup; if impacts never fire, consider a short overlap sphere check as a fallback. Chain streak is runtime-only (resets on reload). Do not merge until lead reviews.

### Parameter table (defaults)

| Component | Field | Default |
|-----------|--------|--------|
| MissionDirector | easyTimeScale | 1.25 |
| MissionDirector | normalTimeScale | 1.0 |
| MissionDirector | hardTimeScale | 0.72 |
| MissionDirector | easyPayScale | 0.85 |
| MissionDirector | normalPayScale | 1.0 |
| MissionDirector | hardPayScale | 1.35 |
| MissionDirector | chainBonusPerStreak | 0.12 |
| MissionDirector | maxChainBonus | 0.60 |
| MissionDirector | cycleDifficulty | true |
| TrafficVehicleAI | startledDuration | 2.2 |
| TrafficVehicleAI | impactMinRelativeSpeed | 3.5 |
| TrafficVehicleAI | flashHz | 6 |
| PedestrianAI | scareDuration | 1.6 |
| PedestrianAI | fastApproachSpeed | 8 |

### 2026-12-24 — Muse (lead), native v0.4–v1.2 source sync
- Native line driven directly by lead per owner pace directive; v0.4 windows/HUD/delivery+24 coins, v1.0 one-shot (texture atlas, shadows, stars/moon, models/animation, districts, gas station/parking/skybridge, traffic 10/peds 24, police, damage/repair, procedural audio), v1.1 atlas V-flip + pause touch/persistence fixes (device-verified pause + delivery loop, $937), v1.2 ghost pause buttons whitelist + camera building-collision clamp (device verdict pending).
- Unity line parked by owner 2026-12-24 (no UNITY_LICENSE); focus native.
- Files: MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java, build.sh (1.2/12). Signing key never in repo; lead builds APKs.
# Handoff append — 2026-12-24 Grok native v1.4 content spec

> Append this section to `docs/AI_HANDOFF.md` on merge (lead may paste). Full prior history on `main` is authoritative and must not be deleted.

### 2026-12-24 — Grok, Native v1.4 content specification (docs branch; awaiting lead review)

- **Contributor / branch / commit:** Grok / `docs/native-v14-content-spec` / (this branch)
- **Goal:** Design-only v1.4 content pack for native line: new Port/Dock region, two mission types (taxi + chase intercept), main menu splash. Markdown + concept art. Unity parked.
- **Files changed:**
  - `docs/NATIVE_V14_CONTENT_SPEC.md` (new, full numeric spec)
  - `docs/AI_HANDOFF_V14_APPEND.md` (this append stub)
- **Not changed:** Any Java/OpenGL source, Unity tree, save schema, direction/input.
- **Choices locked in spec:** Port district (not mountain); Taxi + Chase (collection deferred); menu PLAY/CONTINUE/SETTINGS.
- **Validation:** Design review only. No code, no compile, no device test.
- **Not tested / not implemented:** All gameplay and rendering items in the checklist inside the spec.
- **Known risks:** Concept images delivered in chat (not binary-committed). Implementing port water edge needs careful collision so vehicles do not fall through. Chase target AI is lane-heuristic only.
- **Status:** Spec for lead acceptance. Do not treat as implemented feature.

- Lead note: v1.4 number taken by stability batch; this content spec targets v1.5.


## perf/native-v15 · 动态几何与更新热路径（ChatGPT，2026-12-24）
- 范围：仅 MainActivity 渲染/交通行人更新；不改输入、存档、方向、设置、HUD/minimap。基于创建分支时 main。
- 前：buildDynamic 每帧重建全部动态实体（含 12 个交通灯箱体），动态 VBO 每帧上传含灯顶点；updateTraffic 每车重复计算焦点/信号相位；updatePeds 每帧 new Random；动态 FloatList 每帧 new。
- 后：交通灯三种相位预建到独立 STATIC VBO，按原先后顺序插入绘制；动态 FloatList 复用；交通焦点/相位提到循环外；行人复用 Random。动态 VBO 理论每帧减少 12×36×40=17,280 字节（灯顶点），不含 glow；一次性新增灯缓存 51,840 字节。原动态上传仍每帧执行，其他移动/动画实体仍重建；不是全量 dirty tracking。draw call 增加最多 2 次（原动态一次，拆成前/灯/后最多三次）。数值为源码推算，未实测。
- 没测：Android 编译/APK、GLES 真机、FPS/帧时间/GC、视觉及昼夜切换、上下文重建。未改其余动态实体的增量缓存、VBO subdata/环形缓冲。
- 风险：额外 draw call 可能抵消上传收益；灯相位切换、透明深度顺序需真机核对；缓存占用 GPU 内存；Random 序列变化；原有固定直接缓冲容量风险仍在。建议真机对比同场景 CPU/GPU/帧时间后再合并。

## 2026-12-24 · ChatGPT · gfx/shadow-perf
- 基线 main 9c2d9e85；仅修改原生 MainActivity 渲染及本交接，未合并。
- 建筑阴影选低成本方向投影面片：按固定方向光 (-.45,.82,.35) 和建筑高度计算地面投影范围，替换原脚底 AO，独立 STATIC VBO、深度测试、关闭深度写入并混合绘制；非 shadow map，无自阴影/动态光源投影，矩形近似，夜间强度未单独调节。
- 动态几何增量：静止玩家网格按位置、朝向缓存，移动时重建；批量复制缓存顶点。其余车辆、行人、金币和任务标记仍逐帧重建，动态主 VBO 仍整段上传；不宣称全量增量。
- 动态和光晕分离 VBO，容量按需增长后用 glBufferSubData，避免每帧重新指定存储；CPU staging 超容量时增长。保留交通灯绘制顺序。
- 未执行 Android 编译、APK、GLES 真机、FPS/帧时间/GC 测试。须验证地面高度、阴影叠加、昼夜强度、透明排序、静止/移动切换及上下文恢复；额外阴影 draw call 与驱动同步开销可能抵消收益。建议同场景对比平均 FPS、P95 帧时间及 GPU 上传。
