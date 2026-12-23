# MetroRift-Mobile — Multi-AI Collaboration Handoff

> Read this file before editing. This document distinguishes files actually present in GitHub from changes described in chat or supplied in external archives. Never assume a described file exists until you verify it in the checked-out branch.

## Collaboration rules (summary)
- Feature branch + PR; do not push main or self-merge.
- Source-reviewed only unless Unity/device evidence is attached.
- Update this log on every task.

## 7. Change log (recent)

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

### Prior entries
- Native v0.2 device acceptance (lead) — merged.
- Unity V3 delivery + 24 coins — merged.
- Unity compile-readiness (PR #6) — merged.
- Direction sign / native direction work — see previous sections on main history.
