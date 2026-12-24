package com.metrorift.mobile;

import com.metrorift.mobile.MainActivity.FloatList;

final class MeshGrid {
    private MeshGrid() {}
    private static float deg2rad(float v) { return MainActivity.deg2rad(v); }
    static int tileForMaterial(float material) {
        int m = Math.round(material);
        if (m >= 1 && m <= 4) return m - 1;
        if (m == 5) return 4; if (m == 6) return 5; if (m == 7) return 6;
        if (m == 8) return 8; if (m == 9) return 9; if (m == 11) return 10;
        if (m == 12) return 7; if (m == 13) return 11; if (m == 14) return 12;
        return 15;
    }
    static float frac(float v) { return v - (float) Math.floor(v); }

    static void addBox(FloatList out, float cx, float cy, float cz,
                float sx, float sy, float sz, float yawDeg, int rgb) {
        addBoxShade(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, 1f);
    }

    static void addBoxMaterial(FloatList out, float cx, float cy, float cz,
                        float sx, float sy, float sz, float yawDeg, int rgb, float alpha, float material) {
        addBoxShadeMaterial(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, alpha, material, false);
    }

    static void addBuildingBox(FloatList out, float cx, float cy, float cz,
                        float sx, float sy, float sz, float yawDeg, int paletteId) {
        addBoxShadeMaterial(out, cx, cy, cz, sx, sy, sz, yawDeg, 0xFFFFFF, 1f, paletteId, true);
    }

    static void addBoxShade(FloatList out, float cx, float cy, float cz,
                     float sx, float sy, float sz, float yawDeg, int rgb, float alpha) {
        addBoxShadeMaterial(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, alpha, 0, false);
    }

    static void addBoxShadeMaterial(FloatList out, float cx, float cy, float cz,
                             float sx, float sy, float sz, float yawDeg, int rgb, float alpha,
                             float material, boolean buildingFaceLighting) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float hx = sx / 2f, hy = sy / 2f, hz = sz / 2f;
        float yaw = deg2rad(yawDeg);
        float cos = (float) Math.cos(yaw), sin = (float) Math.sin(yaw);
        float[][] c = new float[8][3];
        int i = 0;
        for (int yi = 0; yi < 2; yi++)
            for (int zi = 0; zi < 2; zi++)
                for (int xi = 0; xi < 2; xi++) {
                    float lx = xi == 0 ? -hx : hx;
                    float ly = yi == 0 ? -hy : hy;
                    float lz = zi == 0 ? -hz : hz;
                    c[i][0] = cx + lx * cos + lz * sin;
                    c[i][1] = cy + ly;
                    c[i][2] = cz - lx * sin + lz * cos;
                    i++;
                }
        int[][] faces = {
            {4, 5, 7, 6}, // top
            {1, 0, 2, 3}, // bottom
            {2, 3, 7, 6}, // +Z
            {1, 0, 4, 5}, // -Z
            {3, 1, 5, 7}, // +X
            {0, 2, 6, 4}  // -X
        };
        float[] shades = buildingFaceLighting
                ? new float[]{1.12f, 0.50f, 1.00f, 0.72f, 0.86f, 0.82f}
                : new float[]{1.0f, 0.5f, 0.84f, 0.66f, 0.92f, 0.74f};
        for (int face = 0; face < 6; face++) {
            int[] q = faces[face];
            int[] tri = {q[0], q[1], q[2], q[0], q[2], q[3]};
            for (int t = 0; t < 6; t++) {
                int ci = tri[t];
                float[] p = c[ci];
                float shade = shades[face];
                out.add(p[0]); out.add(p[1]); out.add(p[2]);
                out.add(r * shade); out.add(g * shade); out.add(b * shade);
                out.add(alpha); out.add((float) material);
                float lx = (ci & 1) == 0 ? -hx : hx;
                float ly = (ci & 4) == 0 ? -hy : hy;
                float lz = (ci & 2) == 0 ? -hz : hz;
                float uu, vv;
                if (face <= 1) { uu = lx; vv = lz; }
                else if (face <= 3) { uu = lx; vv = ly; }
                else { uu = lz; vv = ly; }
                int tile = tileForMaterial(material);
                float tileU = (tile % 4) * 0.25f, tileV = (3 - tile / 4) * 0.25f; // GL V origin is bottom, bitmap rows are top-down
                float fu, fv;
                int mm = Math.round(material);
                if (mm == 8 || mm == 9 || mm == 12 || mm == 13) {
                    float su = face <= 1 ? sx : (face <= 3 ? sx : sz);
                    fu = su > 0 ? (uu / su + 0.5f) : 0.5f;
                    fv = sy > 0 ? (vv / sy + 0.5f) : 0.5f;
                    if (face <= 1) fv = sz > 0 ? (vv / sz + 0.5f) : 0.5f;
                } else if (mm >= 1 && mm <= 7 || mm == 11 || mm == 14) {
                    float scale = (mm >= 1 && mm <= 4) ? 0.16f : 0.09f;
                    fu = frac((uu + cx + cz) * scale);
                    fv = frac((vv + cy) * scale);
                } else { fu = 0.5f; fv = 0.5f; }
                out.add(tileU + 0.004f + fu * 0.242f);
                out.add(tileV + 0.004f + fv * 0.242f);
            }
        }
    }

}
