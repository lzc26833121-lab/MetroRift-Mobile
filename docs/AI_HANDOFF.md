# MetroRift-Mobile — Multi-AI Collaboration Handoff

> Read this file before editing. This document distinguishes files actually present in GitHub from changes described in chat or supplied in external archives. Never assume a described file exists until you verify it in the checked-out branch.

## 1. Verified GitHub repository state

- Repository: `lzc26833121-lab/MetroRift-Mobile`
- Branch checked: `main`
- Unity target stated by project owner: Unity 2022.3 / Android (the precise editor version and project configuration still need confirmation from the actual archive).
- At the time this document was corrected, the GitHub `main` root contained:
  - `MetroRift_Unity_Android_Prototype.zip` — 14,369 bytes (14 KB), the only project archive currently in the repository.
  - `README.md`
  - `docs/AI_HANDOFF.md`
- The repository does **not** currently contain an expanded Unity project tree on `main`.
- In particular, the following files are **not verified as present in the GitHub repository**: `OpenWorldExtras.cs`, `CityVisuals.cs`, `VehicleController.cs`, `Sky.mat`, `Glow.mat`, and `Assets/Resources/Base.mat`.
- No `fix/playability` branch was visible when the repository branches were checked; only `main` was listed.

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
5. Keep the prototype archive intact until the replacement project is verified and the owner approves replacing it.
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

### Required entry format for future contributors

- **Contributor / branch / commit:**
- **Goal:**
- **Files changed (exact repository paths):**
- **Implementation details:**
- **Validation performed:** exact Unity version, build target, device/API, logs, and result.
- **Not tested:**
- **Known risks / follow-up:**
