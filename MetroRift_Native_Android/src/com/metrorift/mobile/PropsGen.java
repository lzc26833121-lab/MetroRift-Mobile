package com.metrorift.mobile;

/**
 * PropsGen — detailed static scene props (box-soup).
 * VERTS_PER_BOX = 36 (non-indexed). Budgets noted per builder.
 */
public final class PropsGen {
    private PropsGen() {}

    public interface Emitter {
        void box(float cx, float cy, float cz, float sx, float sy, float sz, float yawDeg, int rgb);
        void boxShade(float cx, float cy, float cz, float sx, float sy, float sz,
                      float yawDeg, int rgb, float alpha);
        void boxMaterial(float cx, float cy, float cz, float sx, float sy, float sz,
                         float yawDeg, int rgb, float alpha, float material);
    }

    public static final int VERTS_PER_BOX = 36;

    /** Gas pump: ~8 boxes → ~288 verts (was ~2 / ~72). */
    public static int addGasPump(Emitter e, float x, float z) {
        int n = 0;
        e.box(x, 0.15f, z, 1.0f, 0.3f, 0.8f, 0, 0x2A2E34); n++;
        e.box(x, 0.95f, z, 0.75f, 1.5f, 0.55f, 0, 0xE8E8E8); n++;
        e.box(x, 1.85f, z, 0.82f, 0.28f, 0.62f, 0, 0x1A1E24); n++;
        e.box(x, 1.35f, z - 0.32f, 0.50f, 0.45f, 0.08f, 0, 0x1ABFFF); n++;
        e.box(x + 0.42f, 1.1f, z, 0.12f, 0.55f, 0.12f, 0, 0xC02020); n++;
        e.box(x + 0.55f, 0.85f, z + 0.05f, 0.08f, 0.08f, 0.55f, 15f, 0x111111); n++;
        e.box(x + 0.72f, 0.55f, z + 0.25f, 0.14f, 0.22f, 0.14f, 0, 0x222222); n++;
        e.box(x - 0.28f, 1.55f, z - 0.28f, 0.12f, 0.12f, 0.12f, 0, 0x22AA44); n++;
        return n * VERTS_PER_BOX;
    }

    /** Canopy pillar with capital + base: ~4 boxes → ~144 verts (was 1 / 36). */
    public static int addCanopyPillar(Emitter e, float x, float z, float height) {
        int n = 0;
        e.box(x, 0.2f, z, 0.7f, 0.4f, 0.7f, 0, 0x8A9098); n++;
        e.box(x, height * 0.5f, z, 0.38f, height, 0.38f, 0, 0xB8BDC4); n++;
        e.box(x, height - 0.15f, z, 0.55f, 0.3f, 0.55f, 0, 0xD0D4D8); n++;
        e.box(x, height * 0.55f, z, 0.42f, 0.08f, 0.42f, 0, 0x6A7078); n++;
        return n * VERTS_PER_BOX;
    }

    /** Port crane: mast + jib + cabin + counterweight. ~14 boxes → ~504 verts. */
    public static int addPortCrane(Emitter e, float x, float z) {
        int n = 0;
        e.box(x, 1.0f, z, 5.5f, 2.0f, 5.5f, 0, 0x4A5058); n++;
        e.box(x, 12f, z, 1.6f, 24f, 1.6f, 0, 0x606870); n++;
        e.box(x, 24.2f, z, 2.2f, 0.6f, 2.2f, 0, 0x788088); n++;
        e.box(x + 12f, 23.5f, z, 28f, 0.7f, 1.2f, 0, 0x606870); n++;
        e.box(x - 6f, 23.5f, z, 10f, 0.7f, 1.2f, 0, 0x505860); n++;
        e.box(x - 10f, 22.5f, z, 3.5f, 2.5f, 2.2f, 0, 0x3A4048); n++;
        e.box(x + 2f, 20f, z + 1.4f, 2.4f, 2.2f, 2.0f, 0, 0xC8A030); n++;
        e.box(x + 2f, 20.4f, z + 2.35f, 1.6f, 0.9f, 0.12f, 0, 0x88C8E8); n++;
        e.box(x + 22f, 22.8f, z, 0.4f, 0.4f, 0.4f, 0, 0x222222); n++;
        e.box(x + 22f, 18f, z, 0.15f, 9f, 0.15f, 0, 0x333333); n++;
        e.box(x + 22f, 13.2f, z, 1.8f, 0.5f, 1.2f, 0, 0x888C94); n++;
        e.box(x + 0.9f, 6f, z, 0.35f, 12f, 0.35f, 0, 0x788088); n++;
        e.box(x - 0.9f, 6f, z, 0.35f, 12f, 0.35f, 0, 0x788088); n++;
        e.box(x, 24.6f, z, 0.5f, 0.5f, 0.5f, 0, 0xFF3030); n++;
        return n * VERTS_PER_BOX;
    }

    /** Shipping container with corner locks + door bars. ~11 boxes → ~396 verts. */
    public static int addContainer(Emitter e, float x, float y, float z, float yaw, int color) {
        int n = 0;
        e.box(x, y + 1.3f, z, 2.4f, 2.6f, 6.0f, yaw, color); n++;
        float yr = yaw * 0.017453292f;
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2)
                for (int sy = 0; sy <= 1; sy++) {
                    e.box(x + rx * sx * 1.15f + fx * sz * 2.9f,
                            y + 0.2f + sy * 2.2f,
                            z + rz * sx * 1.15f + fz * sz * 2.9f,
                            0.22f, 0.22f, 0.22f, yaw, 0x2A2E34); n++;
                }
        e.box(x - fx * 2.95f, y + 1.3f, z - fz * 2.95f, 0.08f, 2.2f, 0.08f, yaw, 0x1A1E24); n++;
        e.box(x - fx * 2.95f + rx * 0.5f, y + 1.3f, z - fz * 2.95f + rz * 0.5f, 0.08f, 2.2f, 0.08f, yaw, 0x1A1E24); n++;
        return n * VERTS_PER_BOX;
    }

    /** Small passenger plane silhouette. ~12 boxes → ~432 verts. */
    public static int addAirliner(Emitter e, float x, float z, float yaw) {
        int n = 0;
        float yr = yaw * 0.017453292f;
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);
        e.box(x, 3.2f, z, 3.2f, 3.0f, 18f, yaw, 0xE8ECF0); n++;
        e.box(x + fx * 8f, 3.4f, z + fz * 8f, 2.2f, 2.2f, 3.5f, yaw, 0xD0D4D8); n++;
        e.box(x - fx * 9f, 4.2f, z - fz * 9f, 1.6f, 4.5f, 2.0f, yaw, 0xE8ECF0); n++;
        e.box(x - fx * 8.5f, 3.4f, z - fz * 8.5f, 5.5f, 0.4f, 1.5f, yaw, 0xE8ECF0); n++;
        e.box(x, 2.9f, z, 16f, 0.35f, 2.2f, yaw, 0xC8CCD0); n++;
        e.box(x + rx * 4f + fx * 1f, 1.6f, z + rz * 4f + fz * 1f, 1.2f, 1.4f, 2.4f, yaw, 0x888C94); n++;
        e.box(x - rx * 4f + fx * 1f, 1.6f, z - rz * 4f + fz * 1f, 1.2f, 1.4f, 2.4f, yaw, 0x888C94); n++;
        e.box(x + fx * 2f, 4.4f, z + fz * 2f, 2.4f, 0.5f, 6f, yaw, 0x1A2A3A); n++;
        e.box(x + fx * 3f, 0.4f, z + fz * 3f, 0.3f, 0.8f, 0.8f, yaw, 0x333333); n++;
        e.box(x - fx * 2f + rx * 1.5f, 0.4f, z - fz * 2f + rz * 1.5f, 0.3f, 0.8f, 0.8f, yaw, 0x333333); n++;
        e.box(x - fx * 2f - rx * 1.5f, 0.4f, z - fz * 2f - rz * 1.5f, 0.3f, 0.8f, 0.8f, yaw, 0x333333); n++;
        e.box(x + fx * 9.5f, 3.2f, z + fz * 9.5f, 0.6f, 0.6f, 0.4f, yaw, 0x111111); n++;
        return n * VERTS_PER_BOX;
    }

    /** Control tower: ~9 boxes → ~324 verts. */
    public static int addControlTower(Emitter e, float x, float z) {
        int n = 0;
        e.box(x, 6f, z, 4.5f, 12f, 4.5f, 0, 0xA8ACB0); n++;
        e.box(x, 12.8f, z, 7.0f, 1.2f, 7.0f, 0, 0x788088); n++;
        e.box(x, 14.2f, z, 6.5f, 2.4f, 6.5f, 0, 0x88C8E8); n++;
        e.box(x, 15.6f, z, 7.2f, 0.5f, 7.2f, 0, 0x3A4048); n++;
        e.box(x, 17.5f, z, 0.4f, 3.5f, 0.4f, 0, 0x2A2E34); n++;
        e.box(x, 19.4f, z, 1.2f, 0.3f, 1.2f, 0, 0xFF3030); n++;
        e.box(x + 1.8f, 6f, z, 0.35f, 12f, 0.35f, 0, 0x666A70); n++;
        e.box(x, 0.4f, z, 5.5f, 0.8f, 5.5f, 0, 0x5A6068); n++;
        e.box(x, 13.5f, z + 3.4f, 4f, 1.4f, 0.15f, 0, 0x224466); n++;
        return n * VERTS_PER_BOX;
    }

    /** Traffic light pole + head housing. ~6 boxes → ~216 verts. */
    public static int addTrafficLightPole(Emitter e, float x, float z) {
        int n = 0;
        e.box(x, 0.15f, z, 0.45f, 0.3f, 0.45f, 0, 0x2A2E34); n++;
        e.box(x, 2.6f, z, 0.18f, 5.2f, 0.18f, 0, 0x2E3033); n++;
        e.box(x, 5.0f, z, 0.55f, 1.35f, 0.4f, 0, 0x14181E); n++;
        e.box(x, 5.45f, z + 0.22f, 0.36f, 0.28f, 0.08f, 0, 0x331111); n++;
        e.box(x, 5.00f, z + 0.22f, 0.36f, 0.28f, 0.08f, 0, 0x333311); n++;
        e.box(x, 4.55f, z + 0.22f, 0.36f, 0.28f, 0.08f, 0, 0x113311); n++;
        return n * VERTS_PER_BOX;
    }

    /** Road sign post + panel. ~3 boxes → ~108 verts. */
    public static int addRoadSign(Emitter e, float x, float z, int panelColor) {
        int n = 0;
        e.box(x, 1.6f, z, 0.12f, 3.2f, 0.12f, 0, 0x666666); n++;
        e.boxMaterial(x, 3.0f, z, 0.1f, 0.9f, 1.7f, 0, panelColor, 1f, 12f); n++;
        e.box(x, 2.45f, z, 0.18f, 0.12f, 0.18f, 0, 0x444444); n++;
        return n * VERTS_PER_BOX;
    }

    /** Bench with legs + back. ~5 boxes → ~180 verts (was 1 / 36). */
    public static int addBench(Emitter e, float x, float z, float yaw) {
        int n = 0;
        e.box(x, 0.55f, z, 0.55f, 0.12f, 2.4f, yaw, 0x7A5A3A); n++;
        e.box(x, 0.95f, z - 0.22f, 0.12f, 0.7f, 2.3f, yaw, 0x6A4A2A); n++;
        e.box(x - 0.9f, 0.28f, z, 0.12f, 0.55f, 0.45f, yaw, 0x3A3A3A); n++;
        e.box(x + 0.9f, 0.28f, z, 0.12f, 0.55f, 0.45f, yaw, 0x3A3A3A); n++;
        e.box(x, 0.48f, z, 1.9f, 0.08f, 0.08f, yaw, 0x3A3A3A); n++;
        return n * VERTS_PER_BOX;
    }

    /** Trash bin with lid + opening. ~4 boxes → ~144 verts (was 1 / 36). */
    public static int addTrashBin(Emitter e, float x, float z) {
        int n = 0;
        e.box(x, 0.55f, z, 0.65f, 1.1f, 0.65f, 0, 0x2E6B3A); n++;
        e.box(x, 1.15f, z, 0.72f, 0.12f, 0.72f, 0, 0x1A4A2A); n++;
        e.box(x, 1.05f, z + 0.2f, 0.35f, 0.08f, 0.25f, 0, 0x111111); n++;
        e.box(x, 0.08f, z, 0.7f, 0.12f, 0.7f, 0, 0x1A1A1A); n++;
        return n * VERTS_PER_BOX;
    }

    /** Fire hydrant. ~4 boxes → ~144 verts. */
    public static int addHydrant(Emitter e, float x, float z) {
        int n = 0;
        e.box(x, 0.15f, z, 0.5f, 0.3f, 0.5f, 0, 0x8A2020); n++;
        e.box(x, 0.55f, z, 0.38f, 0.9f, 0.38f, 0, 0xC02020); n++;
        e.box(x, 1.05f, z, 0.55f, 0.2f, 0.55f, 0, 0xE04040); n++;
        e.box(x + 0.28f, 0.7f, z, 0.25f, 0.18f, 0.18f, 0, 0xA01818); n++;
        return n * VERTS_PER_BOX;
    }
}
