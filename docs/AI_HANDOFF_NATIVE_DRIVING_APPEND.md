# Handoff append — 2026-12-24 Grok native driving / traffic / peds

> Lead: paste this section at the end of `docs/AI_HANDOFF.md` on merge. Do not delete prior history.

### 2026-12-24 — Grok, Native driving feel + traffic/ped AI port (feature branch; awaiting lead review)

- **Contributor / branch / commit:** Grok / `feat/native-driving` / (this branch)
- **Goal:** Port Unity-tuned driving parameters (exposed as named constants with defaults), traffic intersection slowdown / follow-gap / stop-when-blocked / impact startle, and pedestrian crosswalk + vehicle flee into native OpenGL line. Only `MetroRift_Native_Android/`. No direction-sign changes, no save-field changes. Port v1.5 content left to lead.
- **Files changed:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java`
  - `docs/AI_HANDOFF_NATIVE_DRIVING_APPEND.md` (this stub)
- **Not changed:** Direction/yaw sign convention (v0.2 accepted), SharedPreferences keys/fields, mission/delivery logic, police, HUD layout, Unity tree.
- **Implementation details:** Status **source-reviewed only**.
  - Driving: `CAR_ACCEL=7.13`, `CAR_BRAKE=12.17`, `CAR_REVERSE=4.52`, `CAR_DRAG=0.992`, `CAR_BRAKE_DRAG=0.975`, `CAR_LATERAL_GRIP=7.5`, max speeds 22/17/11 by health, `CAR_STEER_RATE=62`, steer auth 0.6–2.2, high-cut 8→22 m/s to 0.42. JoyX→yaw sign unchanged (`-joyX`).
  - Traffic: `TRAFFIC_INTERSECT_FACTOR=0.35`, half-extent 14, follow 9, stop 4, look-ahead 22, lane half 2.4; peer+player obstacle scan; startle 2.2s on impact ≥3.5 m/s; existing red-light logic kept.
  - Peds: crosswalk chance 0.18 via ±6.4 bands, flee mult 2.1, threat 11 / panic 5, sidewalk 9.2, road half 7.2, fast approach 8; `scarePed` on hit or nearby traffic startle.
- **Validation:** Static review against `main` at `039b803`. No javac/APK/device run in this environment.
- **Not tested:** Real steering feel, multi-car follow trains, startle flash visibility, crosswalk path correctness, frame cost.
- **Known risks:** Ped crossing is heuristic (axis swap); traffic startle has no material flash in draw path yet (motion stop only). Do not merge until lead reviews.
