# Handoff append — 2026-12-24 Grok MeshGen model detail

> Lead: append this section to `docs/AI_HANDOFF.md` on merge. Do not delete prior history.

### 2026-12-24 — Grok, MeshGen model detail (gfx/model-detail)

- **Contributor / branch:** Grok / `gfx/model-detail` (from main `bd15909`)
- **Goal:** Refine procedural car / person / building meshes via new `MeshGen` (box-soup). Deliver as new source + MainActivity wire patch. No gameplay/direction/save changes.
- **Files:**
  - `MetroRift_Native_Android/src/com/metrorift/mobile/MeshGen.java` (new)
  - `MetroRift_Native_Android/patches/model_detail.patch` (wire `addCar` / `addPerson` / building details)
  - `docs/AI_HANDOFF_MESHGEN_APPEND.md` (this file)
- **Apply:** `patch -p1 < MetroRift_Native_Android/patches/model_detail.patch` then ensure `MeshGen.java` is on classpath (same package).
- **Vertex budgets** (non-indexed; `VERTS_PER_BOX = 36`):
  - **Car:** ~42 boxes → **~1512 verts** base (was ~25 / ~900). +beams/police/marker when active.
  - **Person:** ~16 boxes → **~576 verts** (was ~10 / ~360). Face nose+eyes, hands, dark shoes.
  - **Building details:** +6–10 boxes → **+216–360 verts/building** (balcony slab+rail, façade AC+vent, door+header).
- **Validation:** source-reviewed only. No javac/APK/device. Brace-balanced MeshGen.
- **Risks:** higher dynamic VBO fill cost for traffic×10 + peds×24; if frame drops, LOD skip arches/handles beyond 40 m. Anonymous Emitter allocs per draw — acceptable for current counts; cache if profiling hurts.
- **Status:** design+code for lead review; do not self-merge.
