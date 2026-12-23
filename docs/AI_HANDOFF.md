# MetroRift-Mobile — Multi-AI Collaboration Handoff

> Purpose: keep GPT, Claude, and other AI contributors synchronized. Read this file before changing the project, and update it in the same commit as any meaningful code change.

## Project baseline

- Project: MetroRift-Mobile, a mobile 3D open-world driving prototype.
- Engine target: Unity 2022.3 LTS (the uploaded project reports 2022.3.62f1).
- Target platform: Android.
- Current source baseline reviewed by GPT: `MetroRift_v3.zip` / `MetroRift_Unity_Android`.
- Important: source-level review and ZIP inspection do not prove Unity compilation, Android packaging, or real-device behavior. Do not describe any build as verified unless logs or test evidence are attached.

## Changes present in the V3 source package (as described in the supplied change notes)

### Fixes
- Added `imgui` and `jsonserialize` module entries to `Packages/manifest.json`.
- Reworked `VehicleController` for code-driven acceleration, braking, reverse, and grip with a low-friction vehicle body.
- Changed touch controls to track individual fingers, supporting simultaneous throttle and steering; sprint is hold-to-use.
- Removed duplicate camera-drag handling from `OnGUI`.
- Added `Assets/Resources/Base.mat` for shared color-based materials.
- Added kinematic rigidbodies to traffic vehicles.
- Removed colliders from mission markers.
- Flattened sidewalk/curb geometry and removed sidewalk colliders to avoid blocking vehicles.
- Added static batching and removed unnecessary colliders from decorative objects.
- Restricted pedestrian movement to sidewalk paths.

### Gameplay additions
- `OpenWorldExtras.cs`: 24 collectible coins; collecting a coin adds money.
- Repeatable timed delivery activity unlocks after the introductory mission.
- Added a vehicle RESET control.
- Money and coin progress are persisted through the save system.

### Visual additions
- `CityVisuals.cs`: procedural sky, shadows, anti-aliasing, glossy materials, building window textures, night-lit windows, roof details, simple human figures, and vehicle details (lights/wheels).
- Android validation focus: confirm `Sky.mat` and `Glow.mat` render correctly in the Android player and measure frame rate.

## GPT's first follow-up review / V3.1 work

The uploaded V3 package was inspected. GPT's first follow-up pass reported these source changes in its V3.1 archive:
- Removed redundant child colliders from the player vehicle's decorative body/roof/wheel parts, leaving collision handling to the intended root collider.
- Adjusted vehicle center of mass.
- Tuned braking/reverse and speed-dependent steering behavior.
- Removed unnecessary colliders from decorative city objects such as trees and streetlights.
- Added a short grounded-state grace period to reduce unstable ground detection for the player.

**Verification status:** GPT did not have Unity Editor available. These changes were not confirmed by Unity compilation, Android build, or physical-device testing. Treat them as unverified until a contributor supplies build logs and test results. Before integrating them, compare the actual branch diff/archive; this handoff records the reported work, not proof that those changes are already present in this repository.

## Known review points / open risks

1. **Vehicle collider consistency:** inspect every collider in the player vehicle hierarchy. Confirm only intended colliders remain, and that collision geometry still matches the visible vehicle. Check friction/material settings on every collider that remains.
2. **Vehicle dynamics:** test acceleration, braking, reverse, steering at low/high speed, slopes, collisions, and reset while moving.
3. **Multi-touch:** test throttle + steering simultaneously, button transitions, finger cancellation, pause/resume, and touch zones on multiple aspect ratios.
4. **Camera input:** ensure camera orbit does not compete with movement or UI touches.
5. **Android materials/shaders:** verify `Sky.mat`, `Glow.mat`, emission/window lighting, and fallback behavior on the actual Android graphics API.
6. **Performance:** profile CPU/GPU and frame pacing on a representative Android device; static batching and removed colliders alone do not establish good performance.
7. **Save compatibility:** test fresh save, reload, coin collection persistence, money persistence, and corrupted/missing save handling.
8. **Delivery loop:** test unlock timing, timeout, reward, destination selection, and behavior when exiting the vehicle or pausing.

## Collaboration rules for all AI contributors

- Read this file and the relevant source files before editing.
- Do not overwrite another contributor's work blindly. Inspect the current branch and diff first.
- Make focused changes; avoid broad rewrites unless the task explicitly requires them.
- Do not invent test results. Mark each item as **implemented**, **source-reviewed**, **Unity-compiled**, **Android-built**, or **device-tested**.
- Preserve existing project architecture and Unity 2022.3 compatibility unless a migration is explicitly agreed.
- Do not add large assets or dependencies without explaining size, license, Android impact, and why they are needed.
- Keep `Packages/manifest.json` and its lock file consistent when changing dependencies.
- Never commit signing keys, passwords, API tokens, private user data, or local machine secrets.
- Do not overwrite `db.json` or `firmware.json` if they appear in adjacent tooling workflows; they are outside this game's project scope.
- After each task, update the change log below with exact files, behavior changed, tests run, and remaining risks.
- Prefer separate feature/fix branches and pull requests. Merge only after reviewing the diff and checking for conflicts.

## Change log

### 2026-12-23 — GPT handoff record
- Added this collaboration handoff document.
- Recorded the V3 change-note summary and GPT's reported V3.1 follow-up review.
- No Unity compile, Android build, or device test is claimed.
- Repository branch observed before this file was added: `main`. The previously mentioned `fix/playability` branch was not present at that time.

## Required report format for the next AI

For every contribution, append a dated entry containing:

- **Contributor / branch / commit:**
- **Goal:**
- **Files changed:**
- **Implementation details:**
- **Validation performed:** (include exact Unity version, build target, device/API, logs, and result where available)
- **Not tested:**
- **Known risks / follow-up:**
