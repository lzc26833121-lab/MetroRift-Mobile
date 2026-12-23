# Native Android v0.3 visual pass — handoff

## Baseline and scope

- Repository: `lzc26833121-lab/MetroRift-Mobile`
- Requested base: `main` at `86ee940365799e56d53ac4488cc1a7e5f1c70249`
- Feature branch: `feat/native-v03-visuals`
- Scope: native OpenGL ES 2.0 renderer, build version and documentation only.
- Explicitly untouched: direction transforms, joystick/touch handling, vehicle dynamics, missions, coins, SharedPreferences keys and save/load logic.

## Shader / vertex encoding

The old vertex record was seven floats: position(3) + RGBA(4). v0.3 uses eight floats:

| Attribute | Floats | Meaning |
|---|---:|---|
| `aPos` | 3 | World-space position |
| `aColor` | 4 | Existing baked tint, face multiplier, or window/glow tint; alpha remains opacity |
| `aMaterial` | 1 | Palette/material group plus compact window face/parity metadata |

Material groups:
- 0: existing baked-color geometry
- 1–4: four building palette families
- 5: asphalt
- 6: sidewalk
- 7: ground
- 8.x: lit windows; fractional bits encode facade and floor parity
- 9.x: unlit windows; fractional bits encode facade and floor parity
- 10: additive lamp glow
- 11: roof palette

For buildings and environment surfaces, the shader uses material IDs and uniform colors rather than baking day/dusk/night colors into vertex RGB. Building face factors remain encoded as neutral per-vertex multipliers. The fragment shader receives world Y and applies the lower-storey ×0.88 multiplier at y ≤ 3.6m.

The sky is a dedicated camera-facing fullscreen sky plane (two triangles) with its own gradient shader. It is drawn before scene geometry with depth testing disabled. Fog color and distance are synchronized with the same palette weights.

## Day / dusk / night

- Full cycle: 180 seconds.
- Smoothstep phase schedule:
  - [0.00, 0.06): night → dusk
  - [0.06, 0.12): dusk → day
  - [0.12, 0.52): day
  - [0.52, 0.62): day → dusk
  - [0.62, 0.72): dusk → night
  - [0.72, 1.00): night
- Night light factor:
  - [0.12, 0.54): 0
  - [0.54, 0.68): smoothstep ramp to 1
  - [0.68, 0.98): 1
  - [0.98, 1.00) and [0.00, 0.12): smoothstep fade to/from 1.

Exact supplied palette values:
- Day sky top (78,146,224); horizon/fog (176,212,240).
- Dusk sky top (52,48,102); horizon (238,128,78); fog (214,122,86).
- Night sky top (12,18,42); horizon (36,38,74); fog (32,34,68).
- Asphalt: day (68,72,80), dusk (62,54,64), night (34,38,48).
- Sidewalk: day (158,162,168), dusk (138,118,112), night (72,76,92).
- Fog ranges: day 55–210m, dusk 45–185m, night 35–155m.
- Building A cool gray-blue: day (132,146,164), dusk (104,96,118), night (52,62,88).
- Building B warm beige-gray: day (178,168,152), dusk (154,122,104), night (68,62,76).
- Building C brick brown-gray: day (148,122,114), dusk (128,88,82), night (58,48,62).
- Building D deep steel-teal: day (92,112,134), dusk (72,72,98), night (38,48,72).
- Environment light multipliers: day 1.00, dusk 0.84, night 0.58.

## Building faces and windows

- Face factors: +Y/top ×1.12, +Z ×1.00, +X ×0.86, -X ×0.82, -Z ×0.72.
- Lower storey at y ≤ 3.6m receives ×0.88 in the fragment shader.
- Windows reserve 3.6m at the base and 1.4m at the roof; floor spacing 3.2m; column spacing 3.0m; panel size 1.40×1.75m; outer face protrudes 0.04m.
- Columns are centered with at least 0.6m facade-edge clearance.
- Stable integer `winHash(buildingId, faceId, floor, col)` selects windows at world-build time. A paired-column cluster gate produces grouped lighting; the conditional threshold is adjusted for the 70% cluster gate so the target overall rates remain approximately 36% for buildings ≥22m and 28% otherwise.
- Night lights: 50% warm amber (255,206,104), 30% soft warm yellow (252,224,146), 20% cool cyan-white (128,212,248). Unlit night glass alternates deterministically between (22,30,52) and (16,22,40).
- Day and dusk window reflections use separate lit-face/back-face colors, with deterministic ±6% floor-parity variation.
- Window geometry/tints are generated once in `buildWorld()`; there is no frame-time random flicker.
- Existing buildings are 7–25m tall. The reference ≥28m antenna threshold is lowered to ≥22m because no generated building reaches 28m.

## Street-lamp fake glow

- Existing lamp positions are reused; placement/gameplay logic is unchanged.
- Two crossed additive trapezoid cones: top width 0.45m at y=5.55m, bottom width 3.2m at y=2.60m; top alpha 0.32 × nightLightFactor fades to zero at the bottom.
- Eight-sided ground pool: radius 4.2m, center alpha 0.22 × nightLightFactor fading to zero at the edge.
- Blend mode is `glBlendFunc(GL_SRC_ALPHA, GL_ONE)`; depth writes are disabled during glow rendering.
- The pool is drawn at y=0.18m because the existing lamp locations sit on sidewalks whose top surface is y=0.17m; the reference y=0.03m would be occluded by the existing sidewalk mesh. Glow is fully disabled in daytime.

## Static validation

Source-level assertions passed for:
- Eight-float vertex stride, attribute offsets, static/dynamic vertex counts.
- Shader material groups and uniform binding paths.
- Exact day/dusk/night RGB palette values and fog ranges.
- 180-second smoothstep schedule and night-light schedule.
- Building face factors and lower-storey attenuation.
- Window base/top reserves, spacing, panel dimensions, protrusion, deterministic hash, target lit rates and color distribution.
- Additive crossed cones, eight-sided ground pool, blend mode and day-off gating.
- No changes to direction/input/vehicle/save-load source sections.

## Not tested / limitations

- No APK is claimed by this source-only change.
- Android SDK build and GLES 2.0 shader compile/link on a device have not been run.
- No real-device visual screenshots, frame-rate, GPU overdraw, thermal or memory measurements are claimed.
- Owner/product acceptance remains required, including a five-second stationary window repeatability check.
