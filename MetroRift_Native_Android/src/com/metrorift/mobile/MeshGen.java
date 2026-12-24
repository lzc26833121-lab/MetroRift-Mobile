package com.metrorift.mobile;

/**
 * MeshGen — procedural detail meshes for MetroRift native (box-soup).
 * Each Emitter.box expands to 36 non-indexed vertices (6 faces × 2 tris × 3).
 * Vertex budgets documented on each builder (approx, excluding optional night beams).
 */
public final class MeshGen {
    private MeshGen() {}

    /** Sink into MainActivity.addBox / addBoxShade without depending on FloatList. */
    public interface Emitter {
        void box(float cx, float cy, float cz, float sx, float sy, float sz, float yawDeg, int rgb);
        void boxShade(float cx, float cy, float cz, float sx, float sy, float sz,
                      float yawDeg, int rgb, float alpha);
    }

    public static final int VERTS_PER_BOX = 36;

    /**
     * Detailed car: body layers, wheel arches, mirrors, door handles, light clusters.
     * Baseline ~25 boxes → ~900 verts; detailed ~42 boxes → ~1512 verts
     * (police lightbar + headlight beams extra when active).
     */
    public static int addCar(Emitter e, float x, float z, float yaw, int bodyColor,
                             boolean playerCar, float wheel, float nightFactor,
                             boolean police, float time, boolean showParkMarker) {
        int boxes = 0;
        float yr = yaw * 0.017453292f;
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);

        e.boxShade(x, 0.06f, z, 2.5f, 0.04f, 4.2f, yaw, 0x000000, 0.35f); boxes++;
        e.box(x, 0.66f, z, 2.1f, 0.72f, 3.7f, yaw, bodyColor); boxes++;
        e.box(x + fx * 1.28f, 0.94f, z + fz * 1.28f, 1.9f, 0.30f, 1.05f, yaw, bodyColor); boxes++;
        e.box(x - fx * 1.36f, 0.98f, z - fz * 1.36f, 1.9f, 0.36f, 0.8f, yaw, bodyColor); boxes++;
        e.box(x + fx * 1.92f, 0.42f, z + fz * 1.92f, 2.15f, 0.34f, 0.22f, yaw, 0x22262C); boxes++;
        e.box(x - fx * 1.92f, 0.42f, z - fz * 1.92f, 2.15f, 0.34f, 0.22f, yaw, 0x22262C); boxes++;
        e.box(x + fx * 1.88f, 0.74f, z + fz * 1.88f, 1.1f, 0.3f, 0.1f, yaw, 0x14181E); boxes++;
        for (int sx = -1; sx <= 1; sx += 2) {
            float mx = x + rx * sx * 1.12f + fx * 0.75f;
            float mz = z + rz * sx * 1.12f + fz * 0.75f;
            e.box(mx, 1.22f, mz, 0.22f, 0.18f, 0.30f, yaw, bodyColor); boxes++;
            e.box(mx + rx * sx * 0.12f, 1.22f, mz + rz * sx * 0.12f, 0.08f, 0.14f, 0.20f, yaw, 0x1A222C); boxes++;
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (float along : new float[]{0.35f, -0.55f}) {
                e.box(x + rx * sx * 1.08f + fx * along, 0.92f, z + rz * sx * 1.08f + fz * along,
                        0.06f, 0.10f, 0.18f, yaw, 0xC0C4CA); boxes++;
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                e.box(x + rx * sx * 1.08f + fx * sz * 1.22f, 0.55f,
                        z + rz * sx * 1.08f + fz * sz * 1.22f,
                        0.36f, 0.28f, 0.90f, yaw, darken(bodyColor, 0.82f)); boxes++;
            }
        }
        e.box(x - fx * 0.12f, 1.26f, z - fz * 0.12f, 1.58f, 0.74f, 1.75f, yaw, 0x212F3D); boxes++;
        e.box(x - fx * 0.12f, 1.66f, z - fz * 0.12f, 1.48f, 0.12f, 1.58f, yaw, bodyColor); boxes++;
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                e.box(x + rx * sx * 1.02f + fx * sz * 1.22f, 0.36f,
                        z + rz * sx * 1.02f + fz * sz * 1.22f,
                        0.28f, 0.72f, 0.72f, yaw, 0x0A0A0A); boxes++;
                e.box(x + rx * sx * 1.17f + fx * sz * 1.22f, 0.36f,
                        z + rz * sx * 1.17f + fz * sz * 1.22f,
                        0.06f, 0.38f, 0.38f, yaw, 0xB8BDC4); boxes++;
                for (int k = 0; k < 2; k++) {
                    float a = wheel + k * 3.14159f;
                    float oy = (float) Math.sin(a) * 0.24f;
                    float of = (float) Math.cos(a) * 0.24f;
                    e.box(x + rx * sx * 1.21f + fx * (sz * 1.22f + of), 0.36f + oy,
                            z + rz * sx * 1.21f + fz * (sz * 1.22f + of),
                            0.05f, 0.16f, 0.16f, yaw, 0xE8ECF0); boxes++;
                }
            }
        for (int sx = -1; sx <= 1; sx += 2) {
            e.box(x + rx * sx * 0.72f + fx * 1.86f, 0.74f,
                    z + rz * sx * 0.72f + fz * 1.86f, 0.50f, 0.28f, 0.12f, yaw, 0x1A1E24); boxes++;
            e.box(x + rx * sx * 0.72f + fx * 1.90f, 0.74f,
                    z + rz * sx * 0.72f + fz * 1.90f, 0.40f, 0.20f, 0.06f, yaw,
                    nightFactor > 0.3f ? 0xFFFFFF : 0xFFF2B0); boxes++;
            e.box(x + rx * sx * 0.72f - fx * 1.86f, 0.74f,
                    z + rz * sx * 0.72f - fz * 1.86f, 0.50f, 0.28f, 0.12f, yaw, 0x1A1E24); boxes++;
            e.box(x + rx * sx * 0.72f - fx * 1.90f, 0.74f,
                    z + rz * sx * 0.72f - fz * 1.90f, 0.40f, 0.20f, 0.06f, yaw,
                    nightFactor > 0.3f ? 0xFF2222 : 0xC02020); boxes++;
        }
        if (nightFactor > 0.15f) {
            for (int sx = -1; sx <= 1; sx += 2) {
                e.boxShade(x + rx * sx * 0.72f + fx * 5.2f, 0.55f,
                        z + rz * sx * 0.72f + fz * 5.2f, 1.1f, 0.5f, 6.2f, yaw, 0xFFE9A8, 0.13f * nightFactor);
                boxes++;
            }
        }
        if (police) {
            boolean phase = ((int) (time * 4f) % 2) == 0;
            e.box(x - rx * 0.4f, 1.82f, z - rz * 0.4f, 0.7f, 0.22f, 0.4f, yaw, phase ? 0xFF2222 : 0x661111); boxes++;
            e.box(x + rx * 0.4f, 1.82f, z + rz * 0.4f, 0.7f, 0.22f, 0.4f, yaw, phase ? 0x2244FF : 0x111166); boxes++;
            e.box(x, 0.98f, z, 2.14f, 0.3f, 3.74f, yaw, 0x1A2A6E); boxes++;
        }
        if (playerCar && showParkMarker) {
            float bob = (float) Math.sin(time * 3f) * 0.18f;
            e.box(x, 2.6f + bob, z, 0.5f, 0.5f, 0.5f, time * 90f, 0xFFD23F); boxes++;
        }
        return boxes * VERTS_PER_BOX;
    }

    /**
     * Detailed person: shoes, hands, facial blocks (nose/eyes), hair/cap.
     * Baseline ~10 boxes → ~360 verts; detailed ~16 boxes → ~576 verts.
     */
    public static int addPerson(Emitter e, float x, float y, float z, float yaw,
                                int shirt, float phase, boolean moving) {
        int boxes = 0;
        float swing = moving ? (float) Math.sin(phase) * 0.28f : 0f;
        float yr = yaw * 0.017453292f;
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);

        e.boxShade(x, 0.06f, z, 0.9f, 0.04f, 0.9f, yaw, 0x000000, 0.3f); boxes++;
        e.box(x - rx * 0.16f + fx * swing, y + 0.42f, z - rz * 0.16f + fz * swing,
                0.24f, 0.84f, 0.28f, yaw, 0x2B3550); boxes++;
        e.box(x + rx * 0.16f - fx * swing, y + 0.42f, z + rz * 0.16f - fz * swing,
                0.24f, 0.84f, 0.28f, yaw, 0x232C44); boxes++;
        e.box(x - rx * 0.16f + fx * (swing + 0.08f), y + 0.07f, z - rz * 0.16f + fz * (swing + 0.08f),
                0.26f, 0.14f, 0.40f, yaw, 0x1A1A1A); boxes++;
        e.box(x + rx * 0.16f + fx * (-swing + 0.08f), y + 0.07f, z + rz * 0.16f + fz * (-swing + 0.08f),
                0.26f, 0.14f, 0.40f, yaw, 0x1A1A1A); boxes++;
        e.box(x, y + 1.18f, z, 0.62f, 0.72f, 0.36f, yaw, shirt); boxes++;
        e.box(x - rx * 0.42f - fx * swing, y + 1.14f, z - rz * 0.42f - fz * swing,
                0.20f, 0.68f, 0.24f, yaw, shirt); boxes++;
        e.box(x + rx * 0.42f + fx * swing, y + 1.14f, z + rz * 0.42f + fz * swing,
                0.20f, 0.68f, 0.24f, yaw, shirt); boxes++;
        e.box(x - rx * 0.42f - fx * (swing + 0.05f), y + 0.72f, z - rz * 0.42f - fz * (swing + 0.05f),
                0.16f, 0.16f, 0.16f, yaw, 0xE8B98A); boxes++;
        e.box(x + rx * 0.42f + fx * (swing + 0.05f), y + 0.72f, z + rz * 0.42f + fz * (swing + 0.05f),
                0.16f, 0.16f, 0.16f, yaw, 0xE8B98A); boxes++;
        e.box(x, y + 1.78f, z, 0.42f, 0.46f, 0.42f, yaw, 0xE8B98A); boxes++;
        e.box(x + fx * 0.22f, y + 1.78f, z + fz * 0.22f, 0.08f, 0.10f, 0.08f, yaw, 0xD4A07A); boxes++;
        e.box(x + fx * 0.20f + rx * 0.10f, y + 1.86f, z + fz * 0.20f + rz * 0.10f,
                0.07f, 0.06f, 0.05f, yaw, 0x1A1A1A); boxes++;
        e.box(x + fx * 0.20f - rx * 0.10f, y + 1.86f, z + fz * 0.20f - rz * 0.10f,
                0.07f, 0.06f, 0.05f, yaw, 0x1A1A1A); boxes++;
        e.box(x + fx * 0.05f, y + 2.04f, z + fz * 0.05f, 0.48f, 0.14f, 0.52f, yaw, 0x1C2733); boxes++;
        return boxes * VERTS_PER_BOX;
    }

    /**
     * Building façade extras: balcony slab+rail, window AC, door header.
     * Typical +6–10 boxes → +216–360 verts per building.
     */
    public static int addBuildingDetails(Emitter e, float px, float pz, float w, float h,
                                         int buildingId, boolean commercial) {
        int boxes = 0;
        float hw = w * 0.5f;
        if (h >= 10f) {
            float by = 3.6f + (buildingId % 3) * 2.9f;
            if (by < h - 2f) {
                float side = Math.abs(px) >= Math.abs(pz) ? Math.signum(px == 0 ? 1 : px) : 0f;
                float sdz = Math.abs(pz) > Math.abs(px) ? Math.signum(pz == 0 ? 1 : pz) : 0f;
                float bx = px + side * (hw + 0.55f);
                float bz = pz + sdz * (hw + 0.55f);
                float slabW = Math.min(w * 0.55f, 4.2f);
                if (Math.abs(side) > 0.1f) {
                    e.box(bx, by, pz, 1.0f, 0.12f, slabW, 0, 0xC8CCD0); boxes++;
                    for (int i = -1; i <= 1; i++) {
                        e.box(bx + 0.4f, by + 0.45f, pz + i * slabW * 0.35f, 0.08f, 0.9f, 0.08f, 0, 0x8A9098); boxes++;
                    }
                    e.box(bx + 0.4f, by + 0.9f, pz, 0.08f, 0.08f, slabW * 0.85f, 0, 0x8A9098); boxes++;
                } else {
                    e.box(px, by, bz, slabW, 0.12f, 1.0f, 0, 0xC8CCD0); boxes++;
                    for (int i = -1; i <= 1; i++) {
                        e.box(px + i * slabW * 0.35f, by + 0.45f, bz + 0.4f, 0.08f, 0.9f, 0.08f, 0, 0x8A9098); boxes++;
                    }
                    e.box(px, by + 0.9f, bz + 0.4f, slabW * 0.85f, 0.08f, 0.08f, 0, 0x8A9098); boxes++;
                }
            }
        }
        int acN = 1 + (hash(buildingId, 3) % 2);
        for (int k = 0; k < acN; k++) {
            float ay = 2.8f + k * 3.2f;
            if (ay > h - 1.5f) continue;
            float face = (hash(buildingId, 4 + k) % 2 == 0) ? 1f : -1f;
            if (Math.abs(px) >= Math.abs(pz)) {
                e.box(px + face * (hw + 0.35f), ay, pz + ((hash(buildingId, 5 + k) % 100) / 100f - 0.5f) * (w - 2f),
                        0.7f, 0.55f, 0.9f, 0, 0x7A8088); boxes++;
                e.box(px + face * (hw + 0.55f), ay, pz + ((hash(buildingId, 5 + k) % 100) / 100f - 0.5f) * (w - 2f),
                        0.08f, 0.35f, 0.7f, 0, 0x2A2E34); boxes++;
            } else {
                e.box(px + ((hash(buildingId, 5 + k) % 100) / 100f - 0.5f) * (w - 2f), ay, pz + face * (hw + 0.35f),
                        0.9f, 0.55f, 0.7f, 0, 0x7A8088); boxes++;
                e.box(px + ((hash(buildingId, 5 + k) % 100) / 100f - 0.5f) * (w - 2f), ay, pz + face * (hw + 0.55f),
                        0.7f, 0.35f, 0.08f, 0, 0x2A2E34); boxes++;
            }
        }
        float doorW = Math.min(w * 0.35f, 2.4f);
        if (Math.abs(px) >= Math.abs(pz)) {
            float face = Math.signum(px == 0 ? 1 : px);
            e.box(px + face * (hw + 0.2f), 2.35f, pz, 0.5f, 0.18f, doorW + 0.4f, 0, 0x4A5058); boxes++;
            e.box(px + face * (hw + 0.05f), 1.1f, pz, 0.12f, 2.1f, doorW, 0, 0x2A1A12); boxes++;
        } else {
            float face = Math.signum(pz == 0 ? 1 : pz);
            e.box(px, 2.35f, pz + face * (hw + 0.2f), doorW + 0.4f, 0.18f, 0.5f, 0, 0x4A5058); boxes++;
            e.box(px, 1.1f, pz + face * (hw + 0.05f), doorW, 2.1f, 0.12f, 0, 0x2A1A12); boxes++;
        }
        return boxes * VERTS_PER_BOX;
    }

    static int hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    static int darken(int rgb, float f) {
        int r = (int) (((rgb >> 16) & 255) * f);
        int g = (int) (((rgb >> 8) & 255) * f);
        int b = (int) ((rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }
}
