# Native Android v0.3 visual pass — handoff

## Baseline and scope

- Repository: `lzc26833121-lab/MetroRift-Mobile`
- Base: `main` at `86ee940365799e56d53ac4488cc1a7e5f1c70249`
- Feature branch: `feat/native-v03-visuals`
- Scope: native OpenGL ES 2.0 renderer only, plus build version and documentation.
- Explicitly untouched: walking/vehicle direction transforms, joystick and touch handling, vehicle dynamics, missions, coins, SharedPreferences keys and save/load code.

## Shader encoding plan

The renderer previously uploaded seven floats per vertex: position (3) + RGBA (4). v0.3 uses an eight-float record:

| Attribute | Floats | Meaning |
|---|---:|---|
| `aPos` | 3 | World-space position |
| `aColor` | 4 | Base tint / face-light multiplier in RGB; alpha remains opacity |
| `aMaterial` | 1 | Palette/material group ID |

Material IDs are constant across each face/primitive:
- 0: existing baked-color geometry (dynamic props and non-palette details)
- 1–4: the four building palette families
- 5: asphalt
- 6: sidewalk
- 7: ground
- 8: facade windows
- 9: additive lamp glow

The main fragment shader receives building colors, asphalt, sidewalk, ground, fog, fog near/far and night-window factor as uniforms. Thus buildings and environment surfaces retain only a material ID and per-face multiplier in the vertex buffer; their day/dusk/night base colors are not baked into vertex RGB. The shader also receives world Y and applies the lower-storey 0.88 factor below 3.6m per fragment, avoiding a gradient at the floor boundary.

The sky is a separate camera-facing fullscreen sky plane (two triangles) with a dedicated gradient shader. It interpolates horizon-to-zenith colors and is rendered with depth testing disabled before the world geometry. Fog uses the same blended horizon/fog palette.

## Day / dusk / night cycle

- Full cycle: 180 seconds.
- Three phases are cross-faded with smoothstep windows at the day→dusk, dusk→night and night→day boundaries.
- Day sky top: RGB (78,146,224); day horizon/fog: (176,212,240).
- Dusk horizon: (238,128,78); dusk fog: (214,122,86). Dusk zenith is an authored intermediate (82,72,120).
- Night sky top: (12,18,42); horizon: (36,38,74); fog: (32,34,68).
- Asphalt: night (34,38,48); sidewalk: night (72,76,92).
- Fog ranges: day 55–210m, dusk 45–185m, night 35–155m.
- Four building families use separate day/dusk/night uniform colors: cool gray-blue, warm beige-gray, brick brown-gray, and deep steel-teal.

## Building faces and windows

- Face factors: top ×1.12, +Z ×1.00, +X ×0.86, -X ×0.82, -Z ×0.72.
- Lower building section below 3.6m receives ×0.88 in the fragment shader.
- Window floor spacing 3.2m; column spacing 3.0m; panel size 1.40×1.75m; panels protrude 0.04m.
- A deterministic integer hash of building/floor/column/side selects lit windows. Probability is 36% for buildings at least 22m high, otherwise 28%. Lit tint distribution is 50% warm amber, 30% soft warm yellow, 20% cool cyan-white. Unlit night glass is RGB (22,30,52).
- Window geometry and tint are generated once in `buildWorld()`; no per-frame random flicker.
- Existing generated building heights are 7–25m. The reference antenna threshold of ≥28m cannot occur, so the roof-antenna threshold is lowered to ≥22m and documented here.

## Street-lamp glow

- Existing lamp positions are reused; no gameplay/world placement changes.
- Two crossed translucent triangular cones and a ground diamond/pool are emitted into a separate dynamic glow buffer.
- Blend mode is additive (`GL_ONE, GL_ONE`); fragment intensity is scaled by vertex alpha.
- Glow factor is `night + 0.38 × dusk`, clamped to [0,1], so it is fully off in daylight and fades in through dusk.

## Static validation

Source assertions performed:
- Vertex stride, attribute offsets and draw counts consistently use eight floats.
- Palette IDs and shader uniform branches are present.
- Required day/night RGB constants and fog distances are present.
- 180-second cycle and smoothstep transitions are present.
- Building face factors, lower-storey shader factor and window dimensions/spacing/rates are present.
- Window selection uses a deterministic hash and occurs during world construction only.
- Additive lamp cones/ground pools are gated by the night-light factor.
- Direction, input, vehicle and save/load sections were not edited by this visual pass.

## Not tested / limitations

- No APK is claimed by this source-only change.
- Android SDK / device build was not run in this workflow; shader compile/link on an actual GLES 2.0 driver is not yet verified.
- No physical-device visual, frame-rate, GPU-overdraw, thermal or memory measurements are claimed. Owner/product acceptance remains required.
- In particular, the dedicated sky shader, eight-float vertex layout, uniform binding and additive glow should be checked on the target Android GPU before release.
