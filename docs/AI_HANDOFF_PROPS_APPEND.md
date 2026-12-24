# Handoff append — 2026-12-24 Grok scene props detail

> Lead: append this section to `docs/AI_HANDOFF.md` on merge. Do not delete prior history.

### 2026-12-24 — Grok, PropsGen scene props (gfx/props-detail)

- **Contributor / branch:** Grok / `gfx/props-detail` (from main `9c2d9e8`)
- **Goal:** Refine static scene props — gas pumps/canopy pillars, port crane/containers, airport airliner/tower, traffic lights/signs/benches/bins/hydrants. Patch form. No gameplay / direction / save changes.
- **Files:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/PropsGen.java` (new)
  - `MetroRift_Native_Android/patches/props_detail.patch` (wires buildLandmarks + buildStreetFurniture)
  - `docs/AI_HANDOFF_PROPS_APPEND.md` (this file)
- **Apply:** `patch -p1 < MetroRift_Native_Android/patches/props_detail.patch` (verified dry-run on main MainActivity).
- **Placement notes:** Port crane+containers at NE edge (≈62,92); airport tower+airliner at SE (≈78,-78 / 55,-95) as **preview inside ±112** until v1.5 map expand moves port to Z∈[112,200].
- **Vertex budgets** (non-indexed, VERTS_PER_BOX=36):
  - Gas pump **~288** (was ~72); canopy pillar **~144** (was ~36)
  - Port crane **~504**; container+locks **~396**
  - Airliner **~432**; control tower **~324**
  - Traffic light pole **~216**; road sign **~108**; bench **~180**; trash bin **~144**; hydrant **~144**
- **Validation:** source-reviewed only; patch applies cleanly; brace-balanced. No javac/APK/device.
- **Risks:** static city VBO grows (port/airport clusters); if fill-rate hurts, gate port/airport props behind distance or v1.5 region flag. Dynamic traffic-light **colors** still from existing `buildTrafficLights` — poles are static shells only.
- **Status:** for lead review; do not self-merge.
