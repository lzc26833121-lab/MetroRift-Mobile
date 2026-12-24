# Handoff append — 2026-12-24 Grok native driving (v2, based on main bd15909)

> Lead: append this section to `docs/AI_HANDOFF.md` on merge. Do not delete prior history.

### 2026-12-24 — Grok, Native driving feel + traffic/ped AI (feat/native-driving-v2)

- **Contributor / branch:** Grok / `feat/native-driving-v2` (from main `bd15909`)
- **Goal:** Tunable player-car feel; traffic intersection slowdown / follow / hard-stop / impact startle; pedestrian crosswalk + flee. No direction-sign or save-field changes. Port content left to lead.
- **Files:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java` (apply `patches/native_driving.patch`, ~262 lines)
  - `MetroRift_Native_Android/patches/native_driving.patch`
  - `docs/AI_HANDOFF_NATIVE_DRIVING_APPEND.md` (this file)
- **Not changed:** yaw sign (`-joyX`), SharedPreferences schema, mission/delivery, police, Unity, port v1.5.
- **Defaults:** CAR_ACCEL=7.13, CAR_BRAKE=12.17, CAR_REVERSE=4.52, CAR_DRAG=0.992, CAR_BRAKE_DRAG=0.975, CAR_LATERAL_GRIP=7.5, max 22/17/11, STEER_RATE=62; TRAFFIC intersect 0.35 / half 14 / follow 9 / stop 4 / look 22 / lane 2.4 / startle 2.2 / impact 3.5; PED crosswalk chance 0.18 / flee 2.1 / threat 11 / panic 5 / sidewalk 9.2 / road half 7.2 / cross 6.4 / fast 8.
- **Validation:** source-reviewed only; patch produced against `bd15909` MainActivity; brace-balanced. No javac/APK/device.
- **Risks:** kinematic startle is motion-hold only (no draw flash); ped crosswalk is axis-heuristic.
- **Note:** Previous `feat/native-driving` had a corrupted MainActivity placeholder — abandoned; use **v2** only.
