# MetroRift Native — v1.4 Content Specification

**Author:** Grok (task order under Muse)  
**Date:** 2026-12-24  
**Status:** Design-only. Not implemented. Not device-tested.  
**Target line:** `MetroRift_Native_Android/` (Unity line parked)  
**Baseline:** native source on `main` after v0.4–v1.2 sync (`6a71951`)

Concept art delivered in chat for lead review (port overview, taxi HUD, chase HUD, main menu). Filenames referenced below are logical; binary assets are not committed in this PR to avoid large binary blobs without lead approval.

---

## 0. Design choices (locked for this spec)

| Slot | Choice | Rationale |
|------|--------|-----------|
| New region | **Port / Dock district** (not mountain) | Fits existing flat procedural city; adds water edge, industrial silhouette, strong dusk sodium look without height-map systems. |
| Mission A | **Taxi passenger** | Low barrier, reuses vehicle + beacon patterns, steady cash loop. |
| Mission B | **Chase intercept** | High intensity contrast to taxi; reuses traffic AI + player vehicle collision. |
| Deferred | Collection challenge | Can return in v1.5 once port props (crates) exist. |

---

## 1. New region — Port / Dock District (`PortDistrict`)

### 1.1 World placement

| Param | Value | Notes |
|-------|-------|-------|
| Anchor | city **+Z water edge** | Extend existing map north of current ±112 Z bound. |
| Region AABB | X ∈ [-80, 80], Z ∈ [112, 200] | ~160×88 m dock belt. |
| Water plane Y | `-0.4` | Below road Y=0; visual only, no swim. |
| Road connection | two approach roads at X=±24, Z=112 | Merge into existing north-south arteries. |
| Streaming | always-resident with city | Same single-scene model as current native. |

### 1.2 Layout blocks

| Block | Footprint (m) | Height (m) | Role |
|-------|---------------|------------|------|
| Warehouse A/B/C | 18×12, 22×14, 16×10 | 8–14 | Solid collision, flat roof |
| Container stacks | 6×2.4 footprint, 2.6 m per tier | 1–3 tiers | Prop clusters, no enter |
| Pier fingers | 8 m wide × 28–40 m long | deck Y=0.15 | Driveable asphalt |
| Crane (landmark) | base 6×6, arm length 32 | mast 28 | Non-colliding arm, base collides |
| Signal tower (landmark) | 3×3 base | 18 | Beacon light night-only |
| Fence runs | 0.15 thick × 2.2 high | — | Block water edge; gaps at pier mouths |
| Fuel shed | 6×5 | 4 | Optional taxi spawn flavor |

Road grid inside port:
- Primary dock road: 8 m wide, runs X through pier roots at Z≈140.
- Secondary lanes: 6 m, between warehouses.
- Crosswalks: none required for v1.4 (ped density low).

### 1.3 Color palette (RGB 0–255)

Aligned with existing v0.3 day/dusk/night groups; port-specific accents:

| Surface | Day | Dusk | Night |
|---------|-----|------|-------|
| Water | (42, 78, 112) | (28, 48, 72) | (12, 22, 38) |
| Wet asphalt | (62, 66, 72) | (54, 52, 58) | (32, 34, 40) |
| Warehouse concrete | (148, 150, 154) | (128, 118, 108) | (68, 70, 78) |
| Container teal | (28, 118, 122) | (24, 96, 102) | (16, 58, 64) |
| Container rust | (168, 78, 42) | (148, 68, 38) | (88, 42, 28) |
| Sodium lamp | — | (255, 168, 64) | (255, 150, 48) |
| Crane steel | (96, 100, 108) | (88, 86, 92) | (48, 50, 56) |
| Signal beacon | off | (255, 72, 48) pulse | (255, 48, 32) pulse 1.2 Hz |

Fog distances (port side): day 60–200 m, dusk 45–170 m, night 30–140 m (slightly tighter than downtown to hide water edge).

### 1.4 Landmarks (player-facing names)

1. **North Crane** — tallest vertical cue; visible from downtown approach.
2. **Signal Tower** — pier tip; night red pulse for orientation.
3. **Teal Stack Yard** — container field near Z=160, X=40; taxi drop flavor.

### 1.5 Spawn / traffic notes

| Item | Value |
|------|-------|
| Ambient traffic count in port | 3 kinematic cars |
| Ped count | 4 (dock workers, sidewalk only) |
| Player enter trigger | crossing Z=112 with speed > 2 m/s OR map border |
| Minimap tint | region outline cyan when inside AABB |

---

## 2. Mission type A — Taxi Passenger (`MissionTaxi`)

### 2.1 Flow

```
Idle → Offer (ACCEPT) → DriveToPickup → WaitBoard (1.2s) → DriveToDrop → Payout → Idle
         ↘ Decline / timeout offer
Fail paths: abandon (leave radius), destroy vehicle, timer zero on legs that have timers
```

### 2.2 Rules (numbers)

| Param | Default | Notes |
|-------|---------|-------|
| Offer lifetime | 25 s | On-screen ACCEPT window |
| Pickup radius | 6.0 m | Player vehicle center |
| Boarding hold | 1.2 s | Speed must be < 1.5 m/s |
| Drop radius | 7.0 m | |
| Leg timer (pickup→drop) | `clamp(dist/9 + 18, 30, 90)` s | Uses planar distance |
| Max speed soft-cap during fare | none | Player freedom; reckless optional later |
| Passenger seat offset | local (+0.45, 0.9, 0.2) | Visual only if model exists; else HUD icon |
| Cooldown between offers | 40 s | After success or fail |
| Unlock | after intro mission complete (same gate as delivery) |

### 2.3 Rewards

```
base = 40
distancePay = dist_m * 1.8
timePay = max(0, timeLeft) * 3.5
payout = round(base + distancePay + timePay)
```

| Modifier | Value |
|----------|-------|
| Perfect (no collision with world during fare) | ×1.15 |
| Port destination bonus | +25 flat |
| Fail | $0, cooldown still applies |

Money adds to existing `money` int; no new save field required if fare is not mid-persist (v1.4: fares abort on app background → fail).

### 2.4 Fail conditions

1. Timer hits 0 on DriveToDrop.
2. Player exits vehicle during active fare.
3. Player vehicle Y < -2 (fell off map) or reset.
4. Distance from fare path corridor > 220 m (abandon).
5. Offer ignored for 25 s.

### 2.5 HUD prompts (exact strings)

| State | Top objective line | Extra |
|-------|--------------------|-------|
| Offer | `TAXI JOB AVAILABLE` | Button `ACCEPT` |
| DriveToPickup | `PICK UP PASSENGER` | Timer if offer residue shown optional |
| WaitBoard | `STOP TO BOARD` | |
| DriveToDrop | `DELIVER PASSENGER  {ceil(timeLeft)}s` | Minimap cyan pin |
| Success | `FARE COMPLETE  +${payout}` | 2.0 s banner |
| Fail timer | `FARE FAILED — TIME` | |
| Fail abandon | `FARE FAILED — ABANDONED` | |

Minimap: passenger = cyan `P`, drop = cyan `D`.

### 2.6 Difficulty tiers (optional, tunable)

| Tier | Timer scale | Pay scale |
|------|-------------|-----------|
| Easy | 1.20 | 0.90 |
| Normal | 1.00 | 1.00 |
| Hard | 0.75 | 1.25 |

Default Normal. Can share director pattern with Unity delivery-plus if ported.

---

## 3. Mission type B — Chase Intercept (`MissionChase`)

### 3.1 Flow

```
Idle → Offer → SpawnTarget → Chase → ContactCheck → Success or EscapeFail
```

Target is a dedicated traffic-like vehicle with elevated speed AI, fleeing away from player on the road graph (or simple +Z/−Z lane logic extended into port).

### 3.2 Rules (numbers)

| Param | Default | Notes |
|-------|---------|-------|
| Offer lifetime | 20 s | |
| Chase duration | 75 s | Global fail if target not stopped |
| Target cruise | 14–18 m/s | Faster than normal traffic 7–11 |
| Target panic boost | +4 m/s when player < 25 m | |
| Intercept contact | relative speed ≥ 6 m/s AND distance < 3.2 m | Or bumper collision event |
| Soft intercept | hold within 8 m for 2.5 s while target speed < 4 m/s | Alternate success |
| Stars (heat) | 0–5 | +1 every 12 s while chasing; cosmetic + traffic density cue |
| Cooldown | 60 s | |
| Unlock | money ≥ 200 OR 3 taxi fares completed | Anti-softlock |

### 3.3 Rewards

```
base = 120
heatBonus = stars * 35
timeBonus = max(0, 75 - elapsed) * 2.0
payout = round((base + heatBonus + timeBonus) * tierPay)
```

| Tier | Timer scale | Pay scale |
|------|-------------|-----------|
| Easy | 1.15 (more time) | 0.85 |
| Normal | 1.00 | 1.00 |
| Hard | 0.80 | 1.40 |

### 3.4 Fail conditions

1. Chase timer 0 and target not intercepted.
2. Target reaches escape node (port signal tower OR map edge beyond Z=200 / |X|>100) with distance to player > 40 m.
3. Player vehicle disabled / reset mid-chase.
4. Player exits vehicle for > 3 s.

### 3.5 HUD prompts

| State | Objective | Extra |
|-------|-----------|-------|
| Offer | `INTERCEPT CONTRACT` | `ACCEPT` |
| Chase | `INTERCEPT THE TARGET` | Timer, stars, radar arrow |
| Close | `RAM TO STOP` | When dist < 12 m |
| Success | `TARGET STOPPED  +${payout}` | |
| Fail time | `TARGET ESCAPED — TIME` | |
| Fail escape | `TARGET ESCAPED` | |

Radar: red wedge toward target heading; minimap red `!`.

### 3.6 Target AI constraints (implementation hints)

- Reuse kinematic mover; no NavMesh.
- Prefer existing lane X values; at intersections roll 50% turn toward increasing distance from player.
- Port roads allowed; if target enters water AABB without road, snap back to last valid lane.

---

## 4. Main menu / splash (`MainMenu`)

### 4.1 Composition (portrait 9:16)

| Layer | Content | Layout |
|-------|---------|--------|
| Background | Dusk skyline + port crane silhouette, full-bleed | Rendered still or slow pan ±4° yaw over 12 s loop |
| Vignette | 40% edge darken | |
| Title | `METRORIFT` | Center X, Y = 28% from top; condensed bold; cyan underline 2 px × 42% title width |
| Subtitle | optional `OPEN CITY` | 12 sp, 60% white, 8 dp under title |
| Buttons | column centered | Top of stack at Y=52% |
| Version | `v1.4` | Bottom-right 12 dp margin, 40% white |
| Safe area | respect notches | Buttons above home indicator |

### 4.2 Buttons

| ID | Label | Style | Action |
|----|-------|-------|--------|
| `btn_play` | PLAY | Filled cyan `#2EC4FF`, text black | New session or continue if no save distinction |
| `btn_continue` | CONTINUE | Outline cyan, text white | Load `metrorift_local_save_v2`; disabled if no save |
| `btn_settings` | SETTINGS | Outline gray | Volume / graphics stubs |

| Param | Value |
|-------|-------|
| Button width | 72% of screen width |
| Button height | 48 dp |
| Corner radius | 10 dp |
| Stack gap | 12 dp |
| Touch target min | 48 dp |

### 4.3 Motion / audio (spec only)

- Title fade-in 400 ms on cold start.
- First button active after 200 ms (avoid mis-tap).
- Optional ambient city bed −18 dB; mute toggle in settings.
- No auto-start gameplay without explicit PLAY/CONTINUE.

### 4.4 States

| State | Behavior |
|-------|----------|
| Cold start | Splash → MainMenu |
| From pause | Return to gameplay, not menu (existing pause) |
| After game over / future | Menu with CONTINUE if save exists |

---

## 5. HUD global layout notes (v1.4 missions)

Share with existing native HUD discipline (Gemini %S style where applicable):

| Element | Position | Size cue |
|---------|----------|----------|
| Objective | top center | ≤ 2 lines, 16–18 sp |
| Timer | top right | monospace |
| Stars (chase) | top left | 5 slots |
| Minimap | bottom right | existing size |
| Prompt (RAM/STOP) | bottom center | 18 sp, high contrast |
| Money toast | center | 2 s |

---

## 6. Save / meta impact

| Change | Required in v1.4? |
|--------|-------------------|
| New save fields for mid-fare | **No** (abort fare on background) |
| Unlock flags taxi/chase | Optional bools; can derive from money + counters in memory |
| Region discovered bit | Optional; minimap tint can be AABB test only |

Prefer zero schema break relative to `metrorift_local_save_v2`.

---

## 7. Acceptance checklist (for future implementation PR)

- [ ] Port AABB reachable from downtown without falling through
- [ ] Crane + signal tower visible at dusk/night
- [ ] Taxi: full flow, payout formula match, fail paths
- [ ] Chase: intercept + escape, stars, payout
- [ ] Main menu: PLAY/CONTINUE/SETTINGS hit targets, version label
- [ ] No regression on walk/drive/camera directions
- [ ] Source-reviewed or device-tested explicitly labeled

---

## 8. Concept art index (chat delivery)

| ID | Subject |
|----|---------|
| C1 | Port district dusk overview (16:9) |
| C2 | Taxi mission HUD mock (9:16) |
| C3 | Chase intercept HUD mock (9:16) |
| C4 | Main menu splash METRORIFT v1.4 (9:16) |

---

## 9. Out of scope for v1.4

- Mountain region
- Collection challenge mission
- Multiplayer / wanted police AI beyond cosmetic stars
- Water physics / boats
- New native dependency packages
