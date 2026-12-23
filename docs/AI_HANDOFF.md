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
