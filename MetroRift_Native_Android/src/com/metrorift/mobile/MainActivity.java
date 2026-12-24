package com.metrorift.mobile;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * MetroRift v1.2 — native Android (Java + OpenGL ES 2.0) port of the
 * Unity prototype in MetroRift-Mobile (MetroRift_Unity_Android).
 * Single Activity, procedural city, no external assets.
 */
public class MainActivity extends Activity {

    // ---------- math helpers ----------
    static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    static float deg2rad(float d) { return d * 0.017453292f; }
    static float angleLerp(float a, float b, float t) {
        float d = (b - a) % 360f;
        if (d > 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return a + d * clamp(t, 0f, 1f);
    }
    static float dist2(float x1, float z1, float x2, float z2) {
        float dx = x1 - x2, dz = z1 - z2;
        return dx * dx + dz * dz;
    }

    static class FloatList {
        float[] a = new float[8192];
        int n = 0;
        void clear() { n = 0; }
        void add(float v) {
            if (n == a.length) { float[] b = new float[a.length * 2]; System.arraycopy(a, 0, b, 0, n); a = b; }
            a[n++] = v;
        }
    }

    // ---------- world data ----------
    static class Building { float x, z, w, h; }
    final ArrayList<Building> buildings = new ArrayList<Building>();
    final FloatList staticVerts = new FloatList();
    final FloatList lampGlowVerts = new FloatList();
    final FloatList dynamicVerts = new FloatList();
    final FloatList buildingShadows = new FloatList();
    final FloatList idlePlayerMesh = new FloatList();
    boolean idlePlayerValid;
    float idleX, idleY, idleZ, idleYaw;
    void appendVerts(FloatList dst, FloatList src) { int needed=dst.n+src.n; if(needed>dst.a.length){ float[] next=new float[Math.max(needed,dst.a.length*2)]; System.arraycopy(dst.a,0,next,0,dst.n); dst.a=next; } System.arraycopy(src.a,0,dst.a,dst.n,src.n); dst.n=needed; }
    final Random pedRandom = new Random();
    int dynamicBeforeLights;
    int trafficLightPhase() { return (time % 12f) < 5f ? 0 : (time % 12f) < 6f ? 1 : 2; }

    static class Traffic { float x, z, dir, speed, phase; int color; boolean horizontal; float wheel; }
    final Traffic[] traffic = new Traffic[10];

    static class Ped { float x, z, dest, pause, speed, yaw; boolean vertical; int color; float walkPhase; }
    final Ped[] peds = new Ped[24];

    static final float[][] COIN_SPOTS = {
        {6f, 18f}, {-6f, 28f}, {14f, 40f}, {-16f, -20f},
        {20f, -36f}, {-22f, 55f}, {8f, -48f}, {-8f, 68f},
        {0f, 36f}, {0f, -24f}, {0f, 56f}, {0f, -56f},
        {3.2f, 88f}, {-3.2f, -88f}, {32f, 0f}, {-32f, 0f},
        {48f, 3f}, {-48f, -3f}, {72f, 0f}, {-72f, 0f},
        {9.2f, 24f}, {-9.2f, -44f}, {9.2f, -72f}, {-9.2f, 84f}
    };
    static final float[][] DROP_POINTS = {
        {0f, 96f}, {0f, -96f}, {0f, 52f}, {0f, -52f},
        {64f, 0f}, {-64f, 0f}, {96f, 0f}, {-96f, 0f},
        {9.2f, 64f}, {-9.2f, -64f}, {44f, 9.2f}, {-44f, -9.2f}
    };

    // ---------- game state ----------
    float playerX = 2f, playerY = 0f, playerZ = 5f, playerYaw = 0f, playerVy = 0f;
    boolean grounded = true;
    float walkPhase = 0f;
    float carX = 3f, carZ = 8f, carYaw = 0f, carVx = 0f, carVz = 0f;
    boolean driving = false;
    int money = 0, coinsCollected = 0, missionState = 0; // 0 reach car, 1 checkpoint, 2 complete/ready, 3 delivery active, 4 delivery failed
    float deliveryDestX = 0f, deliveryDestZ = 0f, deliveryTimeLeft = 0f, deliveryOfferDistance = 0f;
    int deliveriesDone = 0;
    int wanted = 0; float wantedTimer = 0f, bustTimer = 0f, hitCooldown = 0f;
    float policeX = 0f, policeZ = -40f, policeYaw = 0f; boolean policeActive = false;
    float carHealth = 100f; boolean muted = false;
    float wheelAngle = 0f;
    float camYaw = 0f, camPitch = 15f;
    float camX = 0f, camY = 6f, camZ = -6f;
    boolean camInit = false;
    final float[] camClampTmp = new float[3]; // v1.2 camera-collision scratch
    float dayPhase = 0.30f; // start in daylight
    float time = 0f, autosave = 0f;
    boolean paused = false;
    String toast = "";
    float toastUntil = 0f;

    // input
    volatile float joyX = 0f, joyY = 0f;
    volatile boolean sprintHeld = false, gasHeld = false, brakeHeld = false, jumpQueued = false;

    SoundEngine sound;
    GLSurfaceView glView;
    OverlayView overlay;
    SharedPreferences prefs;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        sound = new SoundEngine();
        prefs = getSharedPreferences("metrorift_local_save_v2", Context.MODE_PRIVATE);
        buildWorld();
        buildCityLife();
        loadGame();
        paused = false; // v1.1: pause is session-only, never restored
        glView = new GLSurfaceView(this);
        glView.setEGLContextClientVersion(2);
        glView.setRenderer(new Renderer());
        glView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        overlay = new OverlayView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(glView);
        root.addView(overlay);
        setContentView(root);
        hideSystemUi();
    }

    void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override protected void onResume() { super.onResume(); glView.onResume(); if (sound != null) sound.start(); hideSystemUi(); }
    @Override protected void onPause() { saveGame(); if (sound != null) sound.stop(); glView.onPause(); super.onPause(); }

    // ---------- world building (mirrors MetroRiftBootstrap.BuildWorld) ----------
    static int tileForMaterial(float material) {
        int m = Math.round(material);
        if (m >= 1 && m <= 4) return m - 1;
        if (m == 5) return 4; if (m == 6) return 5; if (m == 7) return 6;
        if (m == 8) return 8; if (m == 9) return 9; if (m == 11) return 10;
        if (m == 12) return 7; if (m == 13) return 11; if (m == 14) return 12;
        return 15;
    }
    static float frac(float v) { return v - (float) Math.floor(v); }

    void addBox(FloatList out, float cx, float cy, float cz,
                float sx, float sy, float sz, float yawDeg, int rgb) {
        addBoxShade(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, 1f);
    }

    void addBoxMaterial(FloatList out, float cx, float cy, float cz,
                        float sx, float sy, float sz, float yawDeg, int rgb, float alpha, float material) {
        addBoxShadeMaterial(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, alpha, material, false);
    }

    void addBuildingBox(FloatList out, float cx, float cy, float cz,
                        float sx, float sy, float sz, float yawDeg, int paletteId) {
        addBoxShadeMaterial(out, cx, cy, cz, sx, sy, sz, yawDeg, 0xFFFFFF, 1f, paletteId, true);
    }

    void addBoxShade(FloatList out, float cx, float cy, float cz,
                     float sx, float sy, float sz, float yawDeg, int rgb, float alpha) {
        addBoxShadeMaterial(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, alpha, 0, false);
    }

    void addBoxShadeMaterial(FloatList out, float cx, float cy, float cz,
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

    static int winHash(int buildingId, int faceId, int floor, int col) {
        int h = buildingId * 374761393 + faceId * 668265263
                + floor * 2147483647 + col * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    void addBuildingWindows(FloatList out, float x, float z, float width, float height, int buildingId) {
        // Reserve 3.6m at the base and 1.4m at the roof.
        int rows = Math.max(0, (int) Math.floor((height - 6.2f) / 2.9f) + 1);
        int columns = Math.max(1, (int) Math.floor((width - 1.0f) / 2.4f) + 1);
        int threshold = height >= 22f ? 65 : 60; // v0.4: full warm facades at night
        for (int side = 0; side < 4; side++) {
            for (int row = 0; row < rows; row++) {
                float wy = 4.35f + row * 2.9f;
                for (int col = 0; col < columns; col++) {
                    if (winHash(buildingId, side, row, col / 2) % 10 >= 9) continue; // keep most windows, slight grouping
                    boolean lit = winHash(buildingId, side, row, col) % 100 < threshold;
                    int tint = winHash(buildingId, side, row, col + 97) % 10;
                    int nightColor = tint < 5 ? 0xFFFFCE68
                            : (tint < 8 ? 0xFFFCE092 : 0xFF80D4F8);
                    if (!lit) nightColor = (winHash(buildingId, side, row, col + 197) & 1) == 0
                            ? 0xFF161E34 : 0xFF101628;
                    float offset = (col - (columns - 1) * 0.5f) * 2.4f;
                    float wx = x, wz = z, yaw = 0f;
                    if (side == 0) { wx += offset; wz += width * 0.5f + 0.02f; }
                    else if (side == 1) { wx += offset; wz -= width * 0.5f + 0.02f; }
                    else if (side == 2) { wx += width * 0.5f + 0.02f; wz += offset; yaw = 90f; }
                    else { wx -= width * 0.5f + 0.02f; wz += offset; yaw = 90f; }
                    float material = (lit ? 8f : 9f) + side * 0.1f + (row & 1) * 0.05f;
                    addBoxMaterial(out, wx, wy, wz, 1.55f, 1.95f, 0.04f, yaw, nightColor, 1f, material);
                }
            }
        }
    }

    void addGlowVertex(FloatList out, float x, float y, float z,
                       float r, float g, float b, float alpha) {
        out.add(x); out.add(y); out.add(z);
        out.add(r); out.add(g); out.add(b);
        out.add(alpha); out.add(10f);
        out.add(0.875f); out.add(0.125f); // white tile (15) centre in GL UV space
    }

    void addGlowTriangle(FloatList out,
                         float ax, float ay, float az, float aa,
                         float bx, float by, float bz, float ba,
                         float cx, float cy, float cz, float ca,
                         float r, float g, float b) {
        addGlowVertex(out, ax, ay, az, r, g, b, aa);
        addGlowVertex(out, bx, by, bz, r, g, b, ba);
        addGlowVertex(out, cx, cy, cz, r, g, b, ca);
    }

    void addGlowTrapezoid(FloatList out, float x, float z, boolean alongX, float factor) {
        float topHalf = 0.225f, bottomHalf = 1.6f;
        float yTop = 5.55f, yBottom = 2.60f;
        float topAlpha = 0.32f * factor;
        float tx1 = alongX ? x - topHalf : x, tz1 = alongX ? z : z - topHalf;
        float tx2 = alongX ? x + topHalf : x, tz2 = alongX ? z : z + topHalf;
        float bx1 = alongX ? x - bottomHalf : x, bz1 = alongX ? z : z - bottomHalf;
        float bx2 = alongX ? x + bottomHalf : x, bz2 = alongX ? z : z + bottomHalf;
        addGlowTriangle(out, tx1,yTop,tz1,topAlpha, bx1,yBottom,bz1,0f,
                bx2,yBottom,bz2,0f, 1f,0.878f,0.588f);
        addGlowTriangle(out, tx1,yTop,tz1,topAlpha, bx2,yBottom,bz2,0f,
                tx2,yTop,tz2,topAlpha, 1f,0.878f,0.588f);
    }

    FloatList buildLampGlow(float factor) {
        FloatList glow = lampGlowVerts;
        glow.clear();
        if (factor <= 0.005f) return glow;
        for (int z = -90; z <= 90; z += 30) {
            addLampGlow(glow, -11f, z, factor);
            addLampGlow(glow, 11f, z + 15f, factor);
        }
        return glow;
    }

    void addLampGlow(FloatList out, float x, float z, float factor) {
        addGlowTrapezoid(out, x, z, true, factor);
        addGlowTrapezoid(out, x, z, false, factor);
        float radius = 4.2f, centerAlpha = 0.22f * factor;
        for (int i = 0; i < 8; i++) {
            double a0 = Math.PI * 2.0 * i / 8.0;
            double a1 = Math.PI * 2.0 * (i + 1) / 8.0;
            float x0 = x + (float) Math.cos(a0) * radius;
            float z0 = z + (float) Math.sin(a0) * radius;
            float x1 = x + (float) Math.cos(a1) * radius;
            float z1 = z + (float) Math.sin(a1) * radius;
            addGlowTriangle(out, x,0.18f,z,centerAlpha, x0,0.18f,z0,0f,
                    x1,0.18f,z1,0f, 1f,0.831f,0.518f);
        }
    }

    void buildWorld() {
        FloatList v = staticVerts;
        addBoxMaterial(v, 0, -0.55f, 0, 240, 1, 240, 0, 0xFFFFFF, 1f, 7); // palette ground
        addBoxMaterial(v, 0, 0.01f, 0, 13, 0.08f, 220, 0, 0xFFFFFF, 1f, 5);
        addBoxMaterial(v, 0, 0.02f, 0, 220, 0.08f, 12, 0, 0xFFFFFF, 1f, 5);
        addBoxMaterial(v, -9.2f, 0.08f, 0, 4, 0.18f, 220, 0, 0xFFFFFF, 1f, 6);
        addBoxMaterial(v, 9.2f, 0.08f, 0, 4, 0.18f, 220, 0, 0xFFFFFF, 1f, 6);
        addBoxMaterial(v, 0, 0.08f, 9.2f, 220, 0.18f, 4, 0, 0xFFFFFF, 1f, 6);
        addBoxMaterial(v, 0, 0.08f, -9.2f, 220, 0.18f, 4, 0, 0xFFFFFF, 1f, 6);
        for (int i = -4; i <= 4; i++) {
            addBox(v, i * 1.2f, 0.09f, 6.4f, 0.7f, 0.04f, 2.4f, 0, 0xD1D4CC);
            addBox(v, 6.4f, 0.09f, i * 1.2f, 2.4f, 0.04f, 0.7f, 0, 0xD1D4CC);
        }
        for (int z = -100; z <= 100; z += 8)
            addBox(v, 0, 0.08f, z, 0.18f, 0.03f, 3.5f, 0, 0xD9C785);
        for (int x = -100; x <= 100; x += 8)
            addBox(v, x, 0.08f, 0, 3.5f, 0.03f, 0.18f, 0, 0xD9C785);

        Random rnd = new Random(73);
        int buildingIndex = 0;
        for (int gx = -5; gx <= 5; gx++)
            for (int gz = -5; gz <= 5; gz++) {
                if (Math.abs(gx) <= 1 || Math.abs(gz) <= 1) continue;
                float px = gx * 19f, pz = gz * 19f;
                boolean commercial = Math.abs(gx) <= 2 && Math.abs(gz) <= 2;
                boolean industrial = gx >= 4;
                float h = industrial ? 6f + rnd.nextFloat() * 6f
                        : commercial ? 14f + rnd.nextFloat() * 14f
                        : 7f + rnd.nextFloat() * 13f;
                float w = industrial ? 11f + rnd.nextFloat() * 3f : 7f + rnd.nextFloat() * 5f;
                int paletteId = industrial ? 4 : commercial ? 1 + (buildingIndex % 2)
                        : 2 + (buildingIndex % 2); // residential warm / commercial cool / industrial grey
                // Directional ground projection: L=(-.45,.82,.35), bounded by building height.
                float shiftX = h * 0.45f / 0.82f, shiftZ = -h * 0.35f / 0.82f;
                addBoxShade(buildingShadows, px + shiftX * 0.5f, 0.14f, pz + shiftZ * 0.5f,
                        w + Math.abs(shiftX), 0.02f, w + Math.abs(shiftZ), 0, 0x182238, 0.16f);
                addBuildingBox(v, px, h * 0.5f, pz, w, h, w, 0, paletteId);
                addBuildingWindows(v, px, pz, w, h, buildingIndex++);
                addBoxMaterial(v, px, h + 0.25f, pz, w * 0.55f, 0.5f, w * 0.55f, 0, 0xFFFFFF, 1f, 11f); // roof palette
                // Existing city heights top out at 25m; use 22m (not the unavailable 28m threshold) for roof antennas.
                if (h >= 22f) {
                    addBox(v, px, h + 1.15f, pz, 0.12f, 2.3f, 0.12f, 0, 0x303B48);
                    addBox(v, px, h + 2.35f, pz, 0.34f, 0.16f, 0.34f, 0, 0xD9B77D);
                }
                if (industrial) {
                    addBox(v, px + w * 0.28f, h + 2.2f, pz, 1.1f, 4.4f, 1.1f, 0, 0x6E625A);
                    addBox(v, px + w * 0.28f, h + 4.5f, pz, 1.3f, 0.25f, 1.3f, 0, 0x8A4A3A);
                }
                // v0.4 details: parapet, roof AC boxes, storefront + sign (old window bands removed)
                float hw = w * 0.5f;
                addBoxMaterial(v, px, h + 0.32f, pz + hw - 0.2f, w, 0.65f, 0.4f, 0, 0xFFFFFF, 1f, 11f);
                addBoxMaterial(v, px, h + 0.32f, pz - hw + 0.2f, w, 0.65f, 0.4f, 0, 0xFFFFFF, 1f, 11f);
                addBoxMaterial(v, px + hw - 0.2f, h + 0.32f, pz, 0.4f, 0.65f, w, 0, 0xFFFFFF, 1f, 11f);
                addBoxMaterial(v, px - hw + 0.2f, h + 0.32f, pz, 0.4f, 0.65f, w, 0, 0xFFFFFF, 1f, 11f);
                int acCount = 1 + (winHash(buildingIndex, 9, 0, 0) % 2);
                for (int k = 0; k < acCount; k++) {
                    float ax = px + ((winHash(buildingIndex, 9, k, 1) % 100) / 100f - 0.5f) * (w - 3f);
                    float az = pz + ((winHash(buildingIndex, 9, k, 2) % 100) / 100f - 0.5f) * (w - 3f);
                    addBox(v, ax, h + 0.95f, az, 1.4f, 0.9f, 1.1f, 0, 0x888C94);
                }
                int[] signColors = {0xD04E48, 0x309894, 0xE09E34, 0x3E6CBC, 0x9456A8, 0xDAD8D0};
                int signColor = signColors[winHash(buildingIndex, 7, 0, 0) % 6];
                float signW = Math.min(w * 0.62f, 4.4f);
                if (Math.abs(px) < Math.abs(pz)) {
                    float fx2 = px - Math.signum(px) * (hw + 0.10f);
                    addBoxMaterial(v, fx2, 1.55f, pz, 0.12f, 2.3f, w * 0.78f, 0, 0xFFFFFF, 1f, 13f);
                    addBoxMaterial(v, fx2 - Math.signum(px) * 0.10f, 3.35f, pz, 0.18f, 0.85f, signW, 0, signColor, 1f, 12f);
                } else {
                    float fz2 = pz - Math.signum(pz) * (hw + 0.10f);
                    addBoxMaterial(v, px, 1.55f, fz2, w * 0.78f, 2.3f, 0.12f, 0, 0xFFFFFF, 1f, 13f);
                    addBoxMaterial(v, px, 3.35f, fz2 - Math.signum(pz) * 0.10f, signW, 0.85f, 0.18f, 0, signColor, 1f, 12f);
                }
                if (commercial) addBoxMaterial(v, px, h * 0.72f, pz - Math.signum(pz == 0 ? 1 : pz) * (hw + 0.12f),
                        signW, 1.1f, 0.16f, 0, signColors[(buildingIndex + 3) % 6], 1f, 12f);
                Building b = new Building();
                b.x = px; b.z = pz; b.w = w; b.h = h;
                buildings.add(b);
            }
        for (int i = 0; i < 45; i++) {
            float x = -105f + rnd.nextFloat() * 210f;
            float z = -105f + rnd.nextFloat() * 210f;
            if (Math.abs(x) < 9 || Math.abs(z) < 9) continue;
            addBox(v, x, 1.2f, z, 0.35f, 2.4f, 0.35f, 0, 0x40291A);
            addBox(v, x, 3.4f, z, 2.6f, 2.2f, 2.6f, rnd.nextFloat() * 45f, 0x2E6B3A);
            addBox(v, x, 4.6f, z, 1.7f, 1.4f, 1.7f, rnd.nextFloat() * 45f, 0x3E8A4A);
        }
        for (int z = -90; z <= 90; z += 30) {
            addBox(v, -11, 3.2f, z, 0.16f, 6.4f, 0.16f, 0, 0x2E3033);
            addBox(v, -11, 6.5f, z, 0.5f, 0.35f, 0.5f, 0, 0xFFD18C);
            addBox(v, 11, 3.2f, z + 15, 0.16f, 6.4f, 0.16f, 0, 0x2E3033);
            addBox(v, 11, 6.5f, z + 15, 0.5f, 0.35f, 0.5f, 0, 0xFFD18C);
        }
        buildLandmarks(v);
        buildStreetFurniture(v);
    }

    void buildLandmarks(FloatList v) {
        // parking lot (SE quadrant between buildings)
        addBoxMaterial(v, 28f, 0.06f, 28f, 17f, 0.07f, 17f, 0, 0xFFFFFF, 1f, 14f);
        int[] parked = {0x30455E, 0x7A2E2E, 0xC8C8CC, 0x2E5E46};
        for (int i = 0; i < 4; i++)
            addStaticCar(v, 22f + i * 4f, 22.5f, 0f, parked[i]);
        // gas station + repair point (SW)
        addBoxMaterial(v, -28f, 0.06f, 28f, 17f, 0.07f, 15f, 0, 0xFFFFFF, 1f, 6f);
        addBox(v, -28f, 5.2f, 28f, 13f, 0.5f, 9f, 0, 0xD04E48);
        addBoxMaterial(v, -28f, 4.55f, 23.4f, 9f, 0.9f, 0.2f, 0, 0xE09E34, 1f, 12f);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2)
            addBox(v, -28f + sx * 5.5f, 2.5f, 28f + sz * 3.5f, 0.4f, 5f, 0.4f, 0, 0xB8BDC4);
        for (int i = 0; i < 3; i++) {
            addBox(v, -32f + i * 4f, 0.85f, 28f, 0.8f, 1.7f, 0.6f, 0, 0xE8E8E8);
            addBox(v, -32f + i * 4f, 1.35f, 27.65f, 0.55f, 0.5f, 0.08f, 0, 0x1ABFFF);
        }
        addBox(v, -19.5f, 3.4f, 28f, 0.3f, 6.8f, 0.3f, 0, 0x444444);
        addBoxMaterial(v, -19.5f, 6.6f, 28f, 2.6f, 1.6f, 0.2f, 0, 0x309894, 1f, 12f);
        // pedestrian bridge over main road at z=42
        addBoxMaterial(v, 0f, 6.1f, 42f, 34f, 0.45f, 3.2f, 0, 0xFFFFFF, 1f, 6f);
        for (int sx = -1; sx <= 1; sx += 2) {
            addBox(v, sx * 13f, 3f, 42f, 0.7f, 6f, 0.7f, 0, 0x8A9098);
            addBox(v, sx * 19f, 3f, 42f, 9f, 0.35f, 3f, 0, 0x9EA2A8); // ramp slab (visual)
            Building pillar = new Building();
            pillar.x = sx * 13f; pillar.z = 42f; pillar.w = 1.2f; pillar.h = 6f;
            buildings.add(pillar);
        }
        for (int sz = -1; sz <= 1; sz += 2) {
            addBox(v, 0f, 7.15f, 42f + sz * 1.5f, 34f, 0.12f, 0.12f, 0, 0x3E6CBC);
            for (int i = -8; i <= 8; i++)
                addBox(v, i * 2f, 6.75f, 42f + sz * 1.5f, 0.1f, 0.9f, 0.1f, 0, 0x3E6CBC);
        }
        addBoxMaterial(v, 0f, 8.3f, 42f, 7f, 1.1f, 0.18f, 0, 0x9456A8, 1f, 12f);
    }

    void addStaticCar(FloatList v, float x, float z, float yaw, int color) {
        addBoxShade(v, x, 0.06f, z, 2.5f, 0.04f, 4.2f, yaw, 0x000000, 0.35f);
        addBox(v, x, 0.62f, z, 2.1f, 0.65f, 4.1f, yaw, color);
        addBox(v, x, 1.18f, z, 1.55f, 0.62f, 1.9f, yaw, 0x212F3D);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2)
            addBox(v, x + sx * 1.02f, 0.36f, z + sz * 1.22f, 0.28f, 0.72f, 0.72f, yaw, 0x0A0A0A);
    }

    void buildStreetFurniture(FloatList v) {
        // traffic light poles at central intersection (lights drawn dynamic)
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            float x = sx * 8.2f, z = sz * 8.2f;
            addBox(v, x, 2.6f, z, 0.18f, 5.2f, 0.18f, 0, 0x2E3033);
            addBox(v, x, 5.0f, z, 0.55f, 1.35f, 0.4f, 0, 0x14181E);
        }
        // bus stops, road signs, bins, benches, hydrants along main road
        for (int z = -75; z <= 75; z += 50) {
            addBox(v, 9.2f, 1.5f, z, 0.14f, 3f, 0.14f, 0, 0x666666);
            addBoxMaterial(v, 9.2f, 2.9f, z, 0.12f, 0.9f, 1.4f, 0, 0x3E6CBC, 1f, 12f);
            addBox(v, 9.2f, 0.55f, z + 2.2f, 0.6f, 0.12f, 2.4f, 0, 0x7A5A3A); // bench
            addBox(v, -9.2f, 0.5f, z + 6f, 0.65f, 1.0f, 0.65f, 0, 0x2E6B3A); // bin
            addBox(v, -9.2f, 1.6f, z - 8f, 0.12f, 3.2f, 0.12f, 0, 0x666666);
            addBoxMaterial(v, -9.2f, 3.0f, z - 8f, 0.1f, 0.8f, 1.6f, 0, 0xE09E34, 1f, 12f); // road sign
            addBox(v, 9.2f, 0.4f, z - 14f, 0.4f, 0.8f, 0.4f, 0, 0xC02020); // hydrant
        }
    }

    void buildCityLife() {
        Random rnd = new Random(20261223);
        int[] carColors = {0x1A4DA6, 0x3A7CA5, 0x8A8F94, 0x2E7D5B, 0xB3B3B8, 0xC0A030, 0x7030A0, 0xD06030};
        for (int i = 0; i < traffic.length; i++) {
            Traffic t = new Traffic();
            t.horizontal = i >= 6;
            t.dir = (i % 2 == 0) ? 1f : -1f;
            if (t.horizontal) { t.z = t.dir > 0 ? 3.0f : -3.0f; t.x = -95f + (i - 6) * 48f; }
            else { t.x = t.dir > 0 ? -3.2f : 3.2f; t.z = -95f + i * 32f; }
            t.speed = 7f + rnd.nextFloat() * 4f;
            t.phase = rnd.nextFloat() * 10f;
            t.color = carColors[i % carColors.length];
            traffic[i] = t;
        }
        for (int i = 0; i < peds.length; i++) {
            Ped p = new Ped();
            p.vertical = rnd.nextBoolean();
            float along = -95f + rnd.nextFloat() * 190f;
            float side = rnd.nextBoolean() ? 9.2f : -9.2f;
            if (p.vertical) { p.x = side; p.z = along; }
            else { p.x = along; p.z = side; }
            p.dest = -100f + rnd.nextFloat() * 200f;
            p.speed = 1.05f + rnd.nextFloat() * 0.5f;
            p.color = Color.HSVToColor(new float[]{rnd.nextFloat() * 360f, 0.45f, 0.8f});
            p.walkPhase = rnd.nextFloat() * 6.28f;
            peds[i] = p;
        }
    }

    // ---------- save / load (SharedPreferences, mirrors LocalSaveSystem) ----------
    void loadGame() {
        paused = false;
        if (prefs.contains("paused")) prefs.edit().remove("paused").apply();
        if (!prefs.contains("money")) return;
        playerX = prefs.getFloat("px", playerX);
        playerZ = prefs.getFloat("pz", playerZ);
        playerYaw = prefs.getFloat("playerYaw", 0f);
        carX = prefs.getFloat("cx", carX);
        carZ = prefs.getFloat("cz", carZ);
        carYaw = prefs.getFloat("carYaw", 0f);
        money = Math.max(0, prefs.getInt("money", 0));
        coinsCollected = prefs.getInt("coinsCollected", 0);
        missionState = (int) clamp(prefs.getInt("missionState", 0), 0, 4);
        deliveryDestX = prefs.getFloat("deliveryDestX", 0f);
        deliveryDestZ = prefs.getFloat("deliveryDestZ", 0f);
        deliveryTimeLeft = Math.max(0f, prefs.getFloat("deliveryTimeLeft", 0f));
        deliveryOfferDistance = Math.max(0f, prefs.getFloat("deliveryOfferDistance", 0f));
        deliveriesDone = Math.max(0, prefs.getInt("deliveriesDone", 0));
        wanted = (int) clamp(prefs.getInt("wanted", 0), 0, 5);
        carHealth = clamp(prefs.getFloat("carHealth", 100f), 5f, 100f);
        muted = prefs.getBoolean("muted", false);
        if (missionState == 3 && deliveryTimeLeft <= 0f) missionState = 4;
        driving = prefs.getBoolean("driving", false);
        camYaw = driving ? carYaw : playerYaw;
    }

    void saveGame() {
        if (prefs == null) return;
        prefs.edit().remove("paused")
            .putFloat("px", playerX).putFloat("pz", playerZ).putFloat("playerYaw", playerYaw)
            .putFloat("cx", carX).putFloat("cz", carZ).putFloat("carYaw", carYaw)
            .putInt("money", money).putInt("coinsCollected", coinsCollected)
            .putInt("missionState", missionState).putBoolean("driving", driving)
            .putFloat("deliveryDestX", deliveryDestX).putFloat("deliveryDestZ", deliveryDestZ)
            .putFloat("deliveryTimeLeft", deliveryTimeLeft)
            .putFloat("deliveryOfferDistance", deliveryOfferDistance)
            .putInt("deliveriesDone", deliveriesDone)
            .putInt("wanted", wanted).putFloat("carHealth", carHealth).putBoolean("muted", muted)
            .apply();
    }

    void showToast(String s) { toast = s; toastUntil = time + 2.6f; }

    String objectiveText() {
        if (missionState == 0) return "目标：上红色汽车";
        if (missionState == 1) return "目标：开到蓝色标记点";
        if (missionState == 3) return "送货：开到橙色光柱 剩余 " + (int) Math.ceil(Math.max(0f, deliveryTimeLeft)) + "s";
        if (missionState == 4) return "送货超时：点右侧按钮重新接单";
        return "自由探索 · 可接限时送货单（已完成 " + deliveriesDone + " 单）";
    }

    void acceptDelivery() {
        if (missionState != 2 && missionState != 4) return;
        float fromX = driving ? carX : playerX;
        float fromZ = driving ? carZ : playerZ;
        int start = (int) (Math.abs(time * 7f + money) % DROP_POINTS.length);
        int best = start;
        float bestDist = -1f;
        for (int i = 0; i < DROP_POINTS.length; i++) {
            int idx = (start + i) % DROP_POINTS.length;
            float d = (float) Math.sqrt(dist2(fromX, fromZ, DROP_POINTS[idx][0], DROP_POINTS[idx][1]));
            if (d > bestDist) { bestDist = d; best = idx; }
            if (d >= 42f) { best = idx; bestDist = d; break; }
        }
        deliveryDestX = DROP_POINTS[best][0];
        deliveryDestZ = DROP_POINTS[best][1];
        deliveryOfferDistance = bestDist;
        deliveryTimeLeft = clamp(bestDist / 7f + 24f, 30f, 105f);
        missionState = 3;
        showToast("已接单：限时 " + (int) deliveryTimeLeft + "s，送到橙色光柱");
        saveGame();
    }

    // ---------- actions ----------
    void toggleVehicle() {
        if (!driving) {
            if (dist2(playerX, playerZ, carX, carZ) < 4.5f * 4.5f) {
                driving = true;
                if (missionState == 0) missionState = 1;
                showToast("已上车：左摇杆转向，右侧油门/刹车");
                saveGame();
            } else {
                showToast("离红色汽车太远，先走过去");
            }
        } else {
            driving = false;
            gasHeld = brakeHeld = false;
            float yaw = deg2rad(carYaw);
            // OpenGL port: screen-right is (-cos(yaw), sin(yaw)).
        float rx = (float) -Math.cos(yaw), rz = (float) Math.sin(yaw);
            float[][] spots = {
                {carX + rx * 2.6f, carZ + rz * 2.6f},
                {carX - rx * 2.6f, carZ - rz * 2.6f},
                {carX - (float) Math.sin(yaw) * 3.4f, carZ - (float) Math.cos(yaw) * 3.4f},
                {carX + (float) Math.sin(yaw) * 3.4f, carZ + (float) Math.cos(yaw) * 3.4f}
            };
            playerX = spots[0][0]; playerZ = spots[0][1];
            for (float[] s : spots) {
                if (!insideBuilding(s[0], s[1], 0.4f)) { playerX = s[0]; playerZ = s[1]; break; }
            }
            playerY = 0f; playerVy = 0f; playerYaw = carYaw;
            saveGame();
        }
    }

    void resetVehicle() {
        if (Math.abs(carX) > 7.5f && Math.abs(carZ) > 7.5f) {
            if (Math.abs(carX) < Math.abs(carZ)) carX = clamp(carX, -4f, 4f);
            else carZ = clamp(carZ, -4f, 4f);
        }
        carVx = 0f; carVz = 0f;
        showToast("车辆已重置");
    }

    boolean insideBuilding(float x, float z, float r) {
        for (Building b : buildings) {
            float hw = b.w / 2f + r;
            if (Math.abs(x - b.x) < hw && Math.abs(z - b.z) < hw) return true;
        }
        return false;
    }

    /** Circle vs building AABBs, push out along smallest penetration. Returns true if hit. */
    boolean collideBuildings(float[] pos, float r) {
        boolean hit = false;
        for (Building b : buildings) {
            float hw = b.w / 2f;
            float dx = pos[0] - b.x, dz = pos[1] - b.z;
            if (Math.abs(dx) > hw + r || Math.abs(dz) > hw + r) continue;
            float px = hw + r - Math.abs(dx);
            float pz = hw + r - Math.abs(dz);
            if (px < pz) pos[0] = b.x + (dx >= 0 ? hw + r : -hw - r);
            else pos[1] = b.z + (dz >= 0 ? hw + r : -hw - r);
            hit = true;
        }
        pos[0] = clamp(pos[0], -112f, 112f);
        pos[1] = clamp(pos[1], -112f, 112f);
        return hit;
    }

    // ---------- simulation ----------
    void update(float dt) {
        if (paused) return;
        time += dt;
        dayPhase = (dayPhase + dt / 180f) % 1f;
        autosave += dt;
        if (autosave >= 25f) { autosave = 0f; saveGame(); }

        if (driving) updateCar(dt); else updatePlayer(dt);
        updateTraffic(dt);
        updatePeds(dt);
        updatePolice(dt);
        updateRepair(dt);
        if (hitCooldown > 0f) hitCooldown -= dt;
        if (sound != null) sound.engine(driving ? carSpeedKph() : 0f, driving && !paused);
        updateCoins();
        if (missionState == 1 && driving && dist2(carX, carZ, 0f, 72f) < 25f) {
            missionState = 2;
            showToast("任务完成！可接限时送货单");
                if (sound != null) sound.beep(880f, 0.18f);
            saveGame();
        }
        if (missionState == 3) {
            deliveryTimeLeft -= dt;
            if (deliveryTimeLeft <= 0f) {
                deliveryTimeLeft = 0f;
                missionState = 4;
                showToast("送货超时，可重新接单");
                saveGame();
            } else if (driving && dist2(carX, carZ, deliveryDestX, deliveryDestZ) < 6.5f * 6.5f) {
                int payout = Math.round(50f + deliveryOfferDistance * 2f + deliveryTimeLeft * 5f);
                money += payout;
                deliveriesDone++;
                missionState = 2;
                deliveryTimeLeft = 0f;
                showToast("送货完成 +$" + payout + "（共 $" + money + "）");
                if (sound != null) sound.beep(1174f, 0.22f);
                saveGame();
            }
        }
        updateCamera(dt);
    }

    void updatePlayer(float dt) {
        float yaw = deg2rad(camYaw);
        float fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw);
        float rx = (float) -Math.cos(yaw), rz = (float) Math.sin(yaw);
        float dx = fx * joyY + rx * joyX;
        float dz = fz * joyY + rz * joyX;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len > 1f) { dx /= len; dz /= len; len = 1f; }
        float speed = sprintHeld ? 7.2f : 4.5f;
        playerX += dx * speed * dt;
        playerZ += dz * speed * dt;
        if (len > 0.08f) {
            float targetYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
            playerYaw = angleLerp(playerYaw, targetYaw, 12f * dt);
            walkPhase += dt * (sprintHeld ? 13f : 9f);
        }
        if (jumpQueued && grounded) { playerVy = 5.5f; grounded = false; }
        jumpQueued = false;
        if (!grounded || playerY > 0f) {
            playerVy -= 13.5f * dt;
            playerY += playerVy * dt;
            if (playerY <= 0f) { playerY = 0f; playerVy = 0f; grounded = true; }
        }
        float[] pos = {playerX, playerZ};
        collideBuildings(pos, 0.35f);
        // don't walk through the parked car
        float d2 = dist2(pos[0], pos[1], carX, carZ);
        if (d2 < 1.5f * 1.5f && d2 > 0.0001f) {
            float d = (float) Math.sqrt(d2);
            pos[0] = carX + (pos[0] - carX) / d * 1.5f;
            pos[1] = carZ + (pos[1] - carZ) / d * 1.5f;
        }
        playerX = pos[0]; playerZ = pos[1];
    }

    void updateCar(float dt) {
        float yaw = deg2rad(carYaw);
        float fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw);
        // OpenGL screen-right basis; positive steering maps to negative yaw below.
        float rx = (float) -Math.cos(yaw), rz = (float) Math.sin(yaw);
        float forward = carVx * fx + carVz * fz;
        float lateral = carVx * rx + carVz * rz;
        if (gasHeld) forward += 7.13f * dt;                       // 8200N / 1150kg
        if (brakeHeld) {
            if (forward > 0.8f) forward -= 12.17f * dt;           // brake
            else forward -= 4.52f * dt;                           // reverse
        }
        float drag = brakeHeld ? 0.975f : 0.992f;
        float dragF = lerp(1f, drag, clamp(dt * 50f, 0f, 1f));
        forward *= dragF;
        lateral *= (float) Math.exp(-7.5f * dt);                  // grip
        float speed = (float) Math.sqrt(forward * forward + lateral * lateral);
        float maxSpeed = carHealth < 35f ? 11f : carHealth < 65f ? 17f : 22f;
        if (speed > maxSpeed) { forward *= maxSpeed / speed; lateral *= maxSpeed / speed; speed = maxSpeed; }
        wheelAngle += forward * dt / 0.36f;
        if (forward < -8f) forward = -8f;
        carVx = fx * forward + rx * lateral;
        carVz = fz * forward + rz * lateral;
        carX += carVx * dt;
        carZ += carVz * dt;
        if (speed > 0.6f) {
            float authority = clamp((speed - 0.6f) / 1.6f, 0f, 1f);
            float highCut = lerp(1f, 0.42f, clamp((speed - 8f) / 14f, 0f, 1f));
            // Positive joystick X means screen-right; with this port's basis that is negative yaw.
            float yawRate = -joyX * 62f * authority * highCut;
            if (forward < -0.4f) yawRate = -yawRate;
            carYaw += yawRate * dt;
        }
        // building collision at front/rear circles
        float nyaw = deg2rad(carYaw);
        float nfx = (float) Math.sin(nyaw), nfz = (float) Math.cos(nyaw);
        float[] front = {carX + nfx * 1.4f, carZ + nfz * 1.4f};
        float[] rear = {carX - nfx * 1.4f, carZ - nfz * 1.4f};
        boolean hitF = collideBuildings(front, 1.05f);
        boolean hitR = collideBuildings(rear, 1.05f);
        if (hitF || hitR) {
            carX = (front[0] + rear[0]) / 2f;
            carZ = (front[1] + rear[1]) / 2f;
            if (speed > 6f && hitCooldown <= 0f) damageCar(speed * 1.6f, false);
            carVx *= 0.35f; carVz *= 0.35f;
        }
        carX = clamp(carX, -112f, 112f);
        carZ = clamp(carZ, -112f, 112f);
        // traffic car bump
        for (Traffic t : traffic) {
            float d2 = dist2(carX, carZ, t.x, t.z);
            if (d2 < 2.6f * 2.6f && d2 > 0.0001f) {
                float d = (float) Math.sqrt(d2);
                carX = t.x + (carX - t.x) / d * 2.6f;
                carZ = t.z + (carZ - t.z) / d * 2.6f;
                if (speed > 4f && hitCooldown <= 0f) { damageCar(speed * 1.2f, true); addWanted(1); }
                carVx *= 0.5f; carVz *= 0.5f;
            }
        }
        for (Ped p : peds) {
            if (dist2(carX, carZ, p.x, p.z) < 1.6f * 1.6f && speed > 3f && hitCooldown <= 0f) {
                p.x += (p.x - carX) * 2.2f; p.z += (p.z - carZ) * 2.2f; p.pause = 1.2f;
                damageCar(4f, true); addWanted(1);
                showToast("撞到行人！警察来了");
            }
        }
        jumpQueued = false;
    }

    void damageCar(float amount, boolean crashSound) {
        carHealth = clamp(carHealth - amount, 5f, 100f);
        hitCooldown = 0.9f;
        if (sound != null) sound.crash();
        if (carHealth < 35f) showToast("车辆严重损坏，去加油站修理");
    }

    void addWanted(int stars) {
        wanted = (int) clamp(wanted + stars, 0, 5);
        wantedTimer = 0f;
        if (!policeActive && wanted > 0) {
            policeActive = true;
            float a = deg2rad(camYaw);
            policeX = clamp(carX - (float) Math.sin(a) * 45f, -105f, 105f);
            policeZ = clamp(carZ - (float) Math.cos(a) * 45f, -105f, 105f);
        }
    }

    void updatePolice(float dt) {
        if (wanted <= 0) { policeActive = false; return; }
        float tx = driving ? carX : playerX, tz = driving ? carZ : playerZ;
        float dx = tx - policeX, dz = tz - policeZ;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        policeYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
        float sp = 13f + wanted * 2.2f;
        if (d > 4.2f) { policeX += dx / d * sp * dt; policeZ += dz / d * sp * dt; }
        float[] pp = {policeX, policeZ};
        collideBuildings(pp, 1.0f); policeX = pp[0]; policeZ = pp[1];
        float playerSpeed = driving ? carSpeedKph() / 3.6f : 3f;
        if (d < 5.5f && playerSpeed < 2.5f) {
            bustTimer += dt;
            if (bustTimer > 2.2f) {
                int fine = 60 * wanted;
                money = Math.max(0, money - fine);
                wanted = 0; bustTimer = 0f; policeActive = false;
                carVx = 0f; carVz = 0f;
                showToast("被警察拦停，罚款 $" + fine);
                if (sound != null) sound.beep(392f, 0.3f);
                saveGame();
            }
        } else bustTimer = Math.max(0f, bustTimer - dt);
        wantedTimer += dt;
        if (d > 70f && wantedTimer > 18f) {
            wanted--; wantedTimer = 0f;
            showToast(wanted > 0 ? "甩掉一部分警察，警星 " + wanted : "成功甩掉警察");
            if (wanted <= 0) policeActive = false;
        }
    }

    void updateRepair(float dt) {
        // gas station repair bay at (-28, 28)
        if (driving && carHealth < 100f && dist2(carX, carZ, -28f, 28f) < 7f * 7f
                && carSpeedKph() < 8f) {
            carHealth = clamp(carHealth + 22f * dt, 0f, 100f);
            if (carHealth >= 100f) { showToast("车辆已修好"); saveGame(); }
        }
    }

    void updateTraffic(float dt) {
        final float focusX = driving ? carX : playerX;
        final float focusZ = driving ? carZ : playerZ;
        final boolean red = trafficLightPhase() == 0;
        for (Traffic t : traffic) {
            t.phase += dt;
            float sp = t.speed;
            // red light at central intersection
            float along = t.horizontal ? t.x : t.z;
            if (red && Math.abs(along) > 9f && Math.abs(along) < 17f
                    && (t.dir > 0 ? along < 0 : along > 0)) sp *= 0.12f;
            float dAlong = t.horizontal ? focusX - t.x : focusZ - t.z;
            float dSide = t.horizontal ? focusZ - t.z : focusX - t.x;
            if (Math.abs(dSide) < 3f && dAlong * t.dir > 0f && Math.abs(dAlong) < 12f)
                sp *= clamp((Math.abs(dAlong) - 3f) / 9f, 0f, 1f);
            if (t.horizontal) {
                t.x += t.dir * sp * dt;
                if (t.x > 112f) t.x = -112f;
                if (t.x < -112f) t.x = 112f;
            } else {
                t.z += t.dir * sp * dt;
                if (t.z > 112f) t.z = -112f;
                if (t.z < -112f) t.z = 112f;
            }
            t.wheel += sp * dt / 0.36f;
        }
    }

    void updatePeds(float dt) {
        for (Ped p : peds) {
            if (p.pause > 0f) { p.pause -= dt; continue; }
            float cur = p.vertical ? p.z : p.x;
            float delta = p.dest - cur;
            if (Math.abs(delta) < 0.8f) {
                p.pause = 1f + pedRandom.nextFloat() * 2.5f;
                p.dest = -100f + pedRandom.nextFloat() * 200f;
                continue;
            }
            float step = Math.signum(delta) * p.speed * dt;
            if (p.vertical) { p.z += step; p.yaw = delta > 0 ? 0f : 180f; }
            else { p.x += step; p.yaw = delta > 0 ? 90f : -90f; }
            p.walkPhase += dt * 8f;
        }
    }

    void updateCoins() {
        float fx = driving ? carX : playerX;
        float fz = driving ? carZ : playerZ;
        for (int i = 0; i < COIN_SPOTS.length; i++) {
            if ((coinsCollected & (1 << i)) != 0) continue;
            if (dist2(fx, fz, COIN_SPOTS[i][0], COIN_SPOTS[i][1]) < 1.7f * 1.7f) {
                coinsCollected |= (1 << i);
                money += 25;
                showToast("金币 +$25（共 $" + money + "）");
                if (sound != null) sound.beep(1568f, 0.09f);
                saveGame();
            }
        }
    }

    void updateCamera(float dt) {
        float tx = driving ? carX : playerX;
        float tz = driving ? carZ : playerZ;
        float ty = (driving ? 1.55f : 1.15f + playerY);
        float dist = driving ? 9f : 5.5f;
        float yaw = deg2rad(camYaw), pitch = deg2rad(camPitch);
        float back = (float) Math.cos(pitch) * dist;
        float desiredX = tx - (float) Math.sin(yaw) * back;
        float desiredZ = tz - (float) Math.cos(yaw) * back;
        float desiredY = ty + (float) Math.sin(pitch) * dist + 0.8f;
        // v1.2: pull the desired camera position in front of any building
        // between the target and the camera, so wedging against a wall no
        // longer puts the camera inside it (walking and driving alike).
        clampCameraSegment(tx, ty, tz, desiredX, desiredY, desiredZ);
        desiredX = camClampTmp[0]; desiredY = camClampTmp[1]; desiredZ = camClampTmp[2];
        if (!camInit) { camX = desiredX; camY = desiredY; camZ = desiredZ; camInit = true; }
        float k = clamp(dt * 7f, 0f, 1f);
        camX = lerp(camX, desiredX, k);
        camY = lerp(camY, desiredY, k);
        camZ = lerp(camZ, desiredZ, k);
        // The smoothed position can still swing through a corner while the
        // desired point is already clear; clamp the final segment too.
        clampCameraSegment(tx, ty, tz, camX, camY, camZ);
        camX = camClampTmp[0]; camY = camClampTmp[1]; camZ = camClampTmp[2];
        if (camY < 0.6f) camY = 0.6f;
    }

    /**
     * Writes into camClampTmp the point on segment (ox,oy,oz)->(px,py,pz)
     * closest to p that stays in front of the first building AABB the
     * segment would enter. Buildings are square footprints (w x w, height h);
     * the box is padded sideways for signs/parapets and the camera stops a
     * margin before the face. A floor distance keeps the camera out of the
     * player/car model in the tightest wedge; in open space the segment is
     * returned unchanged.
     */
    void clampCameraSegment(float ox, float oy, float oz, float px, float py, float pz) {
        float dx = px - ox, dy = py - oy, dz = pz - oz;
        float segLen = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        camClampTmp[0] = px; camClampTmp[1] = py; camClampTmp[2] = pz;
        if (segLen < 0.001f) return;
        float hitT = 1f; // earliest entry, as a fraction of the segment
        for (Building b : buildings) {
            float hw = b.w * 0.5f + 0.22f;
            float top = b.h + 0.35f;
            float tMin = 0f, tMax = 1f;
            if (Math.abs(dx) < 0.0001f) {
                if (ox < b.x - hw || ox > b.x + hw) continue;
            } else {
                float t1 = (b.x - hw - ox) / dx, t2 = (b.x + hw - ox) / dx;
                if (t1 > t2) { float tmp = t1; t1 = t2; t2 = tmp; }
                if (t1 > tMin) tMin = t1;
                if (t2 < tMax) tMax = t2;
                if (tMin > tMax) continue;
            }
            if (Math.abs(dy) < 0.0001f) {
                if (oy < 0f || oy > top) continue;
            } else {
                float t1 = (0f - oy) / dy, t2 = (top - oy) / dy;
                if (t1 > t2) { float tmp = t1; t1 = t2; t2 = tmp; }
                if (t1 > tMin) tMin = t1;
                if (t2 < tMax) tMax = t2;
                if (tMin > tMax) continue;
            }
            if (Math.abs(dz) < 0.0001f) {
                if (oz < b.z - hw || oz > b.z + hw) continue;
            } else {
                float t1 = (b.z - hw - oz) / dz, t2 = (b.z + hw - oz) / dz;
                if (t1 > t2) { float tmp = t1; t1 = t2; t2 = tmp; }
                if (t1 > tMin) tMin = t1;
                if (t2 < tMax) tMax = t2;
                if (tMin > tMax) continue;
            }
            // tMin == 0 means the target already overlaps this padded box;
            // ignore that building rather than collapsing the camera onto
            // the target. Player/car collision keeps the target outside
            // every padded box in normal play, so wedged-against-a-wall
            // still registers here with tMin > 0.
            if (tMin > 0f && tMin < hitT) hitT = tMin;
        }
        if (hitT >= 1f) return;
        float allowed = hitT * segLen - 0.30f; // stop before the face
        // Floor keeps the camera out of the model (walk: behind the torso;
        // drive: above the roof) while still letting the wall win in the
        // tightest wedge, where any residual penetration stays inside the
        // 0.1 near plane instead of filling the screen with wall.
        float floor = driving ? 1.15f : 0.45f;
        if (allowed < floor) allowed = floor;
        if (allowed >= segLen) return;
        float t = allowed / segLen;
        camClampTmp[0] = ox + dx * t;
        camClampTmp[1] = oy + dy * t;
        camClampTmp[2] = oz + dz * t;
    }

    float carSpeedKph() {
        return (float) Math.sqrt(carVx * carVx + carVz * carVz) * 3.6f;
    }

    static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    float[] paletteWeights() {
        float p = dayPhase;
        float day = 0f, dusk = 0f, night = 0f;
        if (p < 0.06f) {
            float t = smoothstep(0f, 0.06f, p); night = 1f - t; dusk = t;
        } else if (p < 0.12f) {
            float t = smoothstep(0.06f, 0.12f, p); dusk = 1f - t; day = t;
        } else if (p < 0.52f) day = 1f;
        else if (p < 0.62f) {
            float t = smoothstep(0.52f, 0.62f, p); day = 1f - t; dusk = t;
        } else if (p < 0.72f) {
            float t = smoothstep(0.62f, 0.72f, p); dusk = 1f - t; night = t;
        } else night = 1f;
        return new float[]{day, dusk, night};
    }

    float nightLightFactor() {
        float p = dayPhase;
        if (p >= 0.12f && p < 0.54f) return 0f;
        if (p >= 0.54f && p < 0.68f) return smoothstep(0.54f, 0.68f, p);
        if (p >= 0.68f && p < 0.98f) return 1f;
        if (p >= 0.98f) return 1f - smoothstep(0.98f, 1f, p);
        return 1f - smoothstep(0f, 0.12f, p);
    }

    static float[] blendRgb(int day, int dusk, int night, float[] w) {
        return new float[]{
            ((((day >> 16) & 255) * w[0]) + (((dusk >> 16) & 255) * w[1]) + (((night >> 16) & 255) * w[2])) / 255f,
            ((((day >> 8) & 255) * w[0]) + (((dusk >> 8) & 255) * w[1]) + (((night >> 8) & 255) * w[2])) / 255f,
            (((day & 255) * w[0]) + ((dusk & 255) * w[1]) + ((night & 255) * w[2])) / 255f
        };
    }

    float daylight() {
        return paletteWeights()[0];
    }

    // ---------- dynamic geometry ----------
    void addCar(FloatList v, float x, float z, float yaw, int bodyColor, boolean playerCar, float wheel) {
        // blob shadow
        addBoxShade(v, x, 0.06f, z, 2.5f, 0.04f, 4.2f, yaw, 0x000000, 0.35f);
        addBox(v, x, 0.66f, z, 2.1f, 0.72f, 3.7f, yaw, bodyColor);
        float yr = deg2rad(yaw);
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);
        // layered body: hood, trunk, bumpers, grille, mirrors
        addBox(v, x + fx * 1.28f, 0.94f, z + fz * 1.28f, 1.9f, 0.30f, 1.05f, yaw, bodyColor);
        addBox(v, x - fx * 1.36f, 0.98f, z - fz * 1.36f, 1.9f, 0.36f, 0.8f, yaw, bodyColor);
        addBox(v, x + fx * 1.92f, 0.42f, z + fz * 1.92f, 2.15f, 0.34f, 0.22f, yaw, 0x22262C);
        addBox(v, x - fx * 1.92f, 0.42f, z - fz * 1.92f, 2.15f, 0.34f, 0.22f, yaw, 0x22262C);
        addBox(v, x + fx * 1.88f, 0.74f, z + fz * 1.88f, 1.1f, 0.3f, 0.1f, yaw, 0x14181E);
        for (int sx = -1; sx <= 1; sx += 2)
            addBox(v, x + rx * sx * 1.12f + fx * 0.75f, 1.22f, z + rz * sx * 1.12f + fz * 0.75f,
                    0.22f, 0.18f, 0.3f, yaw, bodyColor);
        // cabin + glass band + roof
        addBox(v, x - fx * 0.12f, 1.26f, z - fz * 0.12f, 1.58f, 0.74f, 1.75f, yaw, 0x212F3D);
        addBox(v, x - fx * 0.12f, 1.66f, z - fz * 0.12f, 1.48f, 0.12f, 1.58f, yaw, bodyColor);
        // wheels + hubcaps
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                addBox(v, x + rx * sx * 1.02f + fx * sz * 1.22f, 0.36f,
                        z + rz * sx * 1.02f + fz * sz * 1.22f,
                        0.28f, 0.72f, 0.72f, yaw, 0x0A0A0A);
                addBox(v, x + rx * sx * 1.17f + fx * sz * 1.22f, 0.36f,
                        z + rz * sx * 1.17f + fz * sz * 1.22f,
                        0.06f, 0.38f, 0.38f, yaw, 0xB8BDC4);
                // rotating spokes (offset dots around hub)
                for (int k = 0; k < 2; k++) {
                    float a = wheel + k * 3.14159f;
                    float oy = (float) Math.sin(a) * 0.24f;
                    float of = (float) Math.cos(a) * 0.24f;
                    addBox(v, x + rx * sx * 1.21f + fx * (sz * 1.22f + of), 0.36f + oy,
                            z + rz * sx * 1.21f + fz * (sz * 1.22f + of),
                            0.05f, 0.16f, 0.16f, yaw, 0xE8ECF0);
                }
            }
        // headlights + taillights
        for (int sx = -1; sx <= 1; sx += 2) {
            addBox(v, x + rx * sx * 0.72f + fx * 1.86f, 0.74f,
                    z + rz * sx * 0.72f + fz * 1.86f, 0.46f, 0.26f, 0.08f, yaw, nightLightFactor() > 0.3f ? 0xFFFFFF : 0xFFF2B0);
            addBox(v, x + rx * sx * 0.72f - fx * 1.86f, 0.74f,
                    z + rz * sx * 0.72f - fz * 1.86f, 0.46f, 0.26f, 0.08f, yaw, nightLightFactor() > 0.3f ? 0xFF2222 : 0xC02020);
        }
        float nf = nightLightFactor();
        if (nf > 0.15f) {
            for (int sx = -1; sx <= 1; sx += 2)
                addBoxShade(v, x + rx * sx * 0.72f + fx * 5.2f, 0.55f,
                        z + rz * sx * 0.72f + fz * 5.2f, 1.1f, 0.5f, 6.2f, yaw, 0xFFE9A8, 0.13f * nf);
        }
        if (bodyColor == 0xF2F2F2) { // police lightbar flashing
            boolean phase = ((int) (time * 4f) % 2) == 0;
            addBox(v, x - rx * 0.4f, 1.82f, z - rz * 0.4f, 0.7f, 0.22f, 0.4f, yaw, phase ? 0xFF2222 : 0x661111);
            addBox(v, x + rx * 0.4f, 1.82f, z + rz * 0.4f, 0.7f, 0.22f, 0.4f, yaw, phase ? 0x2244FF : 0x111166);
            addBox(v, x, 0.98f, z, 2.14f, 0.3f, 3.74f, yaw, 0x1A2A6E);
        }
        if (playerCar && !driving) {
            // floating marker above parked player car
            float bob = (float) Math.sin(time * 3f) * 0.18f;
            addBox(v, x, 2.6f + bob, z, 0.5f, 0.5f, 0.5f, time * 90f, 0xFFD23F);
        }
    }

    void addPerson(FloatList v, float x, float y, float z, float yaw, int shirt, float phase, boolean moving) {
        addBoxShade(v, x, 0.06f, z, 0.9f, 0.04f, 0.9f, yaw, 0x000000, 0.3f);
        float swing = moving ? (float) Math.sin(phase) * 0.28f : 0f;
        float yr = deg2rad(yaw);
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);
        // legs
        addBox(v, x - rx * 0.16f + fx * swing, y + 0.42f, z - rz * 0.16f + fz * swing,
                0.24f, 0.84f, 0.28f, yaw, 0x2B3550);
        addBox(v, x + rx * 0.16f - fx * swing, y + 0.42f, z + rz * 0.16f - fz * swing,
                0.24f, 0.84f, 0.28f, yaw, 0x232C44);
        // torso
        addBox(v, x, y + 1.18f, z, 0.62f, 0.72f, 0.36f, yaw, shirt);
        // arms
        addBox(v, x - rx * 0.42f - fx * swing, y + 1.14f, z - rz * 0.42f - fz * swing,
                0.2f, 0.68f, 0.24f, yaw, shirt);
        addBox(v, x + rx * 0.42f + fx * swing, y + 1.14f, z + rz * 0.42f + fz * swing,
                0.2f, 0.68f, 0.24f, yaw, shirt);
        addBox(v, x - rx * 0.16f + fx * (swing + 0.08f), y + 0.07f, z - rz * 0.16f + fz * (swing + 0.08f),
                0.26f, 0.14f, 0.4f, yaw, 0xE8E8E8);
        addBox(v, x + rx * 0.16f + fx * (-swing + 0.08f), y + 0.07f, z + rz * 0.16f + fz * (-swing + 0.08f),
                0.26f, 0.14f, 0.4f, yaw, 0xE8E8E8);
        // head + cap
        addBox(v, x, y + 1.78f, z, 0.42f, 0.46f, 0.42f, yaw, 0xE8B98A);
        addBox(v, x + fx * 0.05f, y + 2.04f, z + fz * 0.05f, 0.48f, 0.14f, 0.52f, yaw, 0x1C2733);
    }

    void buildTrafficLights(FloatList v, int phase) {
        boolean redPhase = phase == 0;
        boolean yellowPhase = phase == 1;
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            float lx = sx * 8.2f, lz = sz * 8.2f;
            addBox(v, lx, 5.45f, lz, 0.34f, 0.34f, 0.46f, 0, redPhase ? 0xFF2222 : 0x441111);
            addBox(v, lx, 5.0f, lz, 0.34f, 0.34f, 0.46f, 0, yellowPhase ? 0xFFC020 : 0x443311);
            addBox(v, lx, 4.55f, lz, 0.34f, 0.34f, 0.46f, 0, (!redPhase && !yellowPhase) ? 0x22DD55 : 0x114411);
        }
    }

    FloatList buildDynamic() {
        FloatList v = dynamicVerts;
        v.clear();
        // mission checkpoint
        if (missionState == 3) {
            float pulse = 3.4f + (float) Math.sin(time * 3f) * 0.25f;
            addBoxShade(v, deliveryDestX, 0.16f, deliveryDestZ, pulse * 2f, 0.22f, pulse * 2f, time * 20f, 0xFF9E1C, 0.80f);
            addBoxShade(v, deliveryDestX, 8f, deliveryDestZ, 1.1f, 16f, 1.1f, time * 45f, 0xFF9E1C, 0.35f);
        } else if (missionState < 2) {
            float pulse = 3.2f + (float) Math.sin(time * 2f) * 0.22f;
            addBoxShade(v, 0f, 0.16f, 72f, pulse * 2f, 0.22f, pulse * 2f, time * 20f, 0x1ABFFF, 0.75f);
            addBoxShade(v, 0f, 7f, 72f, 0.7f, 14f, 0.7f, time * 45f, 0x1ABFFF, 0.30f);
        }
        // coins
        for (int i = 0; i < COIN_SPOTS.length; i++) {
            if ((coinsCollected & (1 << i)) != 0) continue;
            float bob = (float) Math.sin(time * 3f + i) * 0.12f;
            addBox(v, COIN_SPOTS[i][0], 1.05f + bob, COIN_SPOTS[i][1],
                    0.75f, 0.75f, 0.12f, time * 140f + i * 40f, 0xFFD23F);
        }
        for (Traffic t : traffic)
            addCar(v, t.x, t.z, t.horizontal ? (t.dir > 0 ? 90f : -90f) : (t.dir > 0 ? 0f : 180f),
                    t.color, false, t.wheel);
        if (policeActive) addCar(v, policeX, policeZ, policeYaw, 0xF2F2F2, false, time * 8f);
        // Static intersection lamps are cached in a phase VBO; preserve draw order.
        dynamicBeforeLights = v.n / 10;
        // repair marker at gas station
        if (carHealth < 100f) {
            float pulse = 2.6f + (float) Math.sin(time * 3f) * 0.2f;
            addBoxShade(v, -28f, 0.14f, 28f, pulse * 2f, 0.18f, pulse * 2f, time * 20f, 0x22DD88, 0.55f);
        }
        for (Ped p : peds)
            addPerson(v, p.x, 0f, p.z, p.yaw, p.color, p.walkPhase, p.pause <= 0f);
        addCar(v, carX, carZ, carYaw, 0xA61F1A, true, wheelAngle);
        if (carHealth < 65f) { // damage smoke
            float yr2 = deg2rad(carYaw);
            float hfx = (float) Math.sin(yr2), hfz = (float) Math.cos(yr2);
            for (int i = 0; i < 5; i++) {
                float ph = (time * 0.9f + i * 0.2f) % 1f;
                float sz2 = 0.35f + ph * 0.9f;
                addBoxShade(v, carX + hfx * 1.7f + (float) Math.sin(time * 2f + i) * 0.2f,
                        1.1f + ph * 2.2f, carZ + hfz * 1.7f, sz2, sz2, sz2, time * 40f + i * 30f,
                        carHealth < 35f ? 0x222222 : 0x777777, 0.35f * (1f - ph));
            }
        }
        if (!driving) {
            boolean moving = Math.abs(joyX) > 0.08f || Math.abs(joyY) > 0.08f;
            if (moving || !idlePlayerValid || idleX != playerX || idleY != playerY || idleZ != playerZ || idleYaw != playerYaw) {
                idlePlayerMesh.clear();
                addPerson(idlePlayerMesh, playerX, playerY, playerZ, playerYaw, 0x1F6FEB, walkPhase, moving);
                idleX=playerX; idleY=playerY; idleZ=playerZ; idleYaw=playerYaw; idlePlayerValid=!moving;
            }
            appendVerts(v, idlePlayerMesh);
        }
        return v;
    }

    // ---------- procedural texture atlas (4x4 tiles, 1024px) ----------
    Bitmap makeAtlas() {
        Bitmap bmp = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint pt = new Paint();
        Random r = new Random(42);
        // tiles 0-3 building facades (light grayscale so palette colour multiplies)
        int[] facadeBase = {0xFFD8DCE2, 0xFFE2D8C8, 0xFFDCC8BC, 0xFFC4CCD4};
        for (int tile = 0; tile < 4; tile++) {
            int ox = (tile % 4) * 256, oy = (tile / 4) * 256;
            pt.setColor(facadeBase[tile]); c.drawRect(ox, oy, ox + 256, oy + 256, pt);
            for (int i = 0; i < 900; i++) {
                int g = 165 + r.nextInt(70);
                pt.setColor(Color.rgb(g, g, g));
                float sx = ox + r.nextInt(254), sy = oy + r.nextInt(254);
                c.drawRect(sx, sy, sx + 2, sy + 2, pt);
            }
            pt.setColor(0x55000000);
            for (int y = 0; y <= 256; y += 32) c.drawRect(ox, oy + y, ox + 256, oy + y + 2, pt);
            for (int x = 0; x <= 256; x += 64) c.drawRect(ox + x, oy, ox + x + 2, oy + 256, pt);
            if (tile == 2) { pt.setColor(0x33000000);
                for (int y = 16; y < 256; y += 32) c.drawRect(ox, oy + y, ox + 256, oy + y + 1, pt); }
        }
        // tile4 asphalt, 5 sidewalk, 6 grass
        int[][] groundTiles = {{4, 0xFF3A3E46}, {5, 0xFFB9BDC2}, {6, 0xFF5E7A52}};
        for (int[] gt : groundTiles) {
            int ox = (gt[0] % 4) * 256, oy = (gt[0] / 4) * 256;
            pt.setColor(gt[1]); c.drawRect(ox, oy, ox + 256, oy + 256, pt);
            for (int i = 0; i < 2600; i++) {
                int v = r.nextInt(50) - 25;
                int base = gt[1];
                pt.setColor(Color.rgb(clamp255(((base >> 16) & 255) + v),
                        clamp255(((base >> 8) & 255) + v), clamp255((base & 255) + v)));
                float x = ox + r.nextInt(254), y = oy + r.nextInt(254);
                c.drawRect(x, y, x + 2, y + 2, pt);
            }
            if (gt[0] == 5) { pt.setColor(0x66000000);
                c.drawRect(ox, oy, ox + 256, oy + 3, pt); c.drawRect(ox, oy, ox + 3, oy + 256, pt);
                c.drawRect(ox, oy + 128, ox + 256, oy + 131, pt); c.drawRect(ox + 128, oy, ox + 131, oy + 256, pt); }
            if (gt[0] == 6) { pt.setColor(0xFF4A6A42);
                for (int i = 0; i < 500; i++) { float x = ox + r.nextInt(256), y = oy + r.nextInt(256);
                    c.drawLine(x, y, x + 2, y - 6, pt); } }
        }
        // tile7 sign (white, vertex colour tints), 11 storefront, 12 parking, 10 roof, 15 white
        { int ox = 3 * 256, oy = 256;
          pt.setColor(0xFFF4F4F4); c.drawRect(ox, oy, ox + 256, oy + 256, pt);
          pt.setColor(0xFF222222);
          for (int i = 0; i < 4; i++) c.drawRect(ox + 24, oy + 36 + i * 52, ox + 150 + r.nextInt(70), oy + 62 + i * 52, pt);
          pt.setColor(0xFFFFFFFF); c.drawCircle(ox + 205, oy + 55, 30, pt); }
        { int ox = 3 * 256, oy = 512;
          pt.setColor(0xFF2A3644); c.drawRect(ox, oy, ox + 256, oy + 256, pt);
          pt.setColor(0xFFFFD98A);
          for (int i = 0; i < 3; i++) c.drawRect(ox + 18 + i * 82, oy + 50, ox + 82 + i * 82, oy + 205, pt);
          pt.setColor(0xFF8A5A2A); c.drawRect(ox, oy, ox + 256, oy + 34, pt);
          pt.setColor(0xFF3A2A1A);
          for (int i = 0; i < 3; i++) c.drawRect(ox + 48 + i * 82, oy + 50, ox + 54 + i * 82, oy + 205, pt); }
        { int ox = 0, oy = 768;
          pt.setColor(0xFF34383F); c.drawRect(ox, oy, ox + 256, oy + 256, pt);
          pt.setColor(0xFFF0E6B0);
          for (int x = 8; x < 256; x += 62) c.drawRect(ox + x, oy + 18, ox + x + 6, oy + 238, pt);
          pt.setColor(0xFFD8D8D8); c.drawRect(ox, oy + 18, ox + 256, oy + 24, pt); }
        { int ox = 2 * 256, oy = 512;
          pt.setColor(0xFF9AA0A6); c.drawRect(ox, oy, ox + 256, oy + 256, pt);
          pt.setColor(0x44000000);
          for (int i = 0; i <= 256; i += 42) { c.drawRect(ox + i, oy, ox + i + 2, oy + 256, pt);
              c.drawRect(ox, oy + i, ox + 256, oy + i + 2, pt); } }
        // tile8 lit window, 9 dark window
        { int ox = 0, oy = 512;
          LinearGradient grad = new LinearGradient(ox, oy, ox, oy + 256, 0xFFFFE9B0, 0xFFFFBE5A, Shader.TileMode.CLAMP);
          pt.setShader(grad); c.drawRect(ox, oy, ox + 256, oy + 256, pt); pt.setShader(null);
          pt.setColor(0xFF5A4632); c.drawRect(ox, oy, ox + 256, oy + 16, pt);
          c.drawRect(ox, oy + 240, ox + 256, oy + 256, pt);
          c.drawRect(ox, oy, ox + 16, oy + 256, pt); c.drawRect(ox + 240, oy, ox + 256, oy + 256, pt);
          c.drawRect(ox + 122, oy, ox + 134, oy + 256, pt);
          pt.setColor(0x66FFFFFF); c.drawRect(ox + 30, oy + 30, ox + 90, oy + 120, pt); }
        { int ox = 256, oy = 512;
          LinearGradient grad = new LinearGradient(ox, oy, ox + 256, oy + 256, 0xFF7FA8C8, 0xFF2E4258, Shader.TileMode.CLAMP);
          pt.setShader(grad); c.drawRect(ox, oy, ox + 256, oy + 256, pt); pt.setShader(null);
          pt.setColor(0xFF3A3F46); c.drawRect(ox, oy, ox + 256, oy + 16, pt);
          c.drawRect(ox, oy + 240, ox + 256, oy + 256, pt);
          c.drawRect(ox, oy, ox + 16, oy + 256, pt); c.drawRect(ox + 240, oy, ox + 256, oy + 256, pt);
          c.drawRect(ox + 122, oy, ox + 134, oy + 256, pt);
          pt.setColor(0x33FFFFFF);
          c.drawRect(ox + 28, oy + 28, ox + 104, oy + 228, pt);
          c.drawRect(ox + 148, oy + 28, ox + 196, oy + 228, pt); }
        pt.setColor(0xFFFFFFFF); c.drawRect(768, 768, 1024, 1024, pt);
        return bmp;
    }
    static int clamp255(int v) { return v < 0 ? 0 : v > 255 ? 255 : v; }

    // ---------- OpenGL renderer ----------
    class Renderer implements GLSurfaceView.Renderer {
        int program, aPos, aColor, aMaterial, aUv, uMVP, uView, uFogColor, uLight, uTex, atlasTex;
        int uFogNear, uFogFar, uNightFactor, uDayFactor, uDuskFactor, uNightWeight;
        int uAsphalt, uSidewalk, uGround, uRoof;
        final int[] uBuilding = new int[4];
        int staticVbo, dynamicVbo, staticCount, lightVbo, lightPhaseCount, shadowVbo, shadowCount, glowVbo;
        int dynamicCapacity, glowCapacity;
        int skyProgram, skyVbo, skyPosition, uSkyTop, uSkyHorizon, uSkyNight, uSkyTime;
        float aspect = 1.7f;
        long lastNs = 0;
        final float[] proj = new float[16];
        final float[] view = new float[16];
        final float[] mvp = new float[16];
        FloatBuffer dynBuf, glowBuf;

        final String VERT =
            "attribute vec3 aPos; attribute vec4 aColor; attribute float aMaterial; attribute vec2 aUv;\n" +
            "uniform mat4 uMVP; uniform mat4 uView;\n" +
            "varying vec4 vColor; varying float vDepth; varying float vMaterial; varying float vWorldY; varying vec2 vUv;\n" +
            "void main(){ gl_Position = uMVP * vec4(aPos,1.0);\n" +
            " vColor = aColor; vMaterial = aMaterial; vWorldY = aPos.y; vUv = aUv; vDepth = -(uView * vec4(aPos,1.0)).z; }";
        final String FRAG =
            "precision mediump float;\n" +
            "varying vec4 vColor; varying float vDepth; varying float vMaterial; varying float vWorldY; varying vec2 vUv;\n" +
            "uniform sampler2D uTex;\n" +
            "uniform vec3 uFogColor; uniform float uLight; uniform float uFogNear; uniform float uFogFar;\n" +
            "uniform float uNightFactor; uniform float uDayFactor; uniform float uDuskFactor; uniform float uNightWeight;\n" +
            "uniform vec3 uBuilding0; uniform vec3 uBuilding1; uniform vec3 uBuilding2; uniform vec3 uBuilding3;\n" +
            "uniform vec3 uAsphalt; uniform vec3 uSidewalk; uniform vec3 uGround; uniform vec3 uRoof;\n" +
            "void main(){ vec3 base = vColor.rgb;\n" +
            " if(vMaterial > 0.5 && vMaterial < 1.5) base = uBuilding0 * vColor.rgb;\n" +
            " else if(vMaterial > 1.5 && vMaterial < 2.5) base = uBuilding1 * vColor.rgb;\n" +
            " else if(vMaterial > 2.5 && vMaterial < 3.5) base = uBuilding2 * vColor.rgb;\n" +
            " else if(vMaterial > 3.5 && vMaterial < 4.5) base = uBuilding3 * vColor.rgb;\n" +
            " if(vMaterial > 0.5 && vMaterial < 4.5 && vWorldY <= 3.6) base *= 0.88;\n" +
            " else if(vMaterial > 4.5 && vMaterial < 5.5) base = uAsphalt * vColor.rgb;\n" +
            " else if(vMaterial > 5.5 && vMaterial < 6.5) base = uSidewalk * vColor.rgb;\n" +
            " else if(vMaterial > 6.5 && vMaterial < 7.5) base = uGround * vColor.rgb;\n" +
            " else if(vMaterial > 7.5 && vMaterial < 8.5) { float side = floor(fract(vMaterial)*10.0+0.1); float parity = mod(floor(fract(vMaterial)*20.0+0.1),2.0);\n" +
            " vec3 d = (side < 0.5 || (side > 1.5 && side < 2.5)) ? vec3(0.4784,0.6588,0.8314) : vec3(0.3294,0.4549,0.5804);\n" +
            " vec3 s = (side < 0.5 || (side > 1.5 && side < 2.5)) ? vec3(0.4392,0.3765,0.4941) : vec3(0.2667,0.2431,0.3373);\n" +
            " float v = parity > 0.5 ? 1.06 : 0.94; vec3 nightTint = mix(vec3(0.0863,0.1176,0.2039), vColor.rgb * 2.6, uNightFactor);\n" +
            " base = d*v*uDayFactor + s*v*uDuskFactor + nightTint*uNightWeight; }\n" +
            " else if(vMaterial > 8.5 && vMaterial < 9.5) { float side = floor(fract(vMaterial)*10.0+0.1); float parity = mod(floor(fract(vMaterial)*20.0+0.1),2.0);\n" +
            " vec3 d = (side < 0.5 || (side > 1.5 && side < 2.5)) ? vec3(0.4784,0.6588,0.8314) : vec3(0.3294,0.4549,0.5804);\n" +
            " vec3 s = (side < 0.5 || (side > 1.5 && side < 2.5)) ? vec3(0.4392,0.3765,0.4941) : vec3(0.2667,0.2431,0.3373);\n" +
            " float v = parity > 0.5 ? 1.06 : 0.94; base = d*v*uDayFactor + s*v*uDuskFactor + vColor.rgb*uNightWeight; }\n" +
            " else if(vMaterial > 9.5 && vMaterial < 10.5) base = vColor.rgb;\n" +
            " else if(vMaterial > 10.5 && vMaterial < 11.5) base = uRoof * vColor.rgb;\n" +
            " float f = clamp((vDepth - uFogNear) / max(1.0, uFogFar - uFogNear), 0.0, 1.0);\n" +
            " float lm = (vMaterial > 7.5 && vMaterial < 8.5) ? max(uLight, 1.15) : uLight;\n" +
            " vec3 tex = texture2D(uTex, vUv).rgb;\n" +
            " float texAmt = (vMaterial > 0.5 && vMaterial < 14.5) ? 1.0 : 0.0;\n" +
            " vec3 lit = base * lm * mix(vec3(1.0), tex * 1.25, texAmt);\n" +
            " vec3 c = mix(lit, uFogColor, f); gl_FragColor = vec4(c, vColor.a); }";
        final String SKY_VERT =
            "attribute vec2 aPosition; varying float vHeight; varying vec2 vPos;\n" +
            "void main(){ vHeight = (aPosition.y + 1.0) * 0.5; vPos = aPosition * 0.5 + 0.5; gl_Position = vec4(aPosition, 1.0, 1.0); }";
        final String SKY_FRAG =
            "precision mediump float; varying float vHeight; varying vec2 vPos;\n" +
            "uniform vec3 uSkyTop; uniform vec3 uSkyHorizon; uniform float uSkyNight; uniform float uSkyTime;\n" +
            "float hash(vec2 p){ return fract(sin(dot(p, vec2(127.1,311.7))) * 43758.5453); }\n" +
            "void main(){ float t = smoothstep(0.0, 1.0, vHeight); vec3 col = mix(uSkyHorizon, uSkyTop, t);\n" +
            " vec2 grid = floor(vPos * vec2(90.0, 55.0)); float h = hash(grid);\n" +
            " vec2 f = fract(vPos * vec2(90.0, 55.0)) - 0.5;\n" +
            " float star = smoothstep(0.16, 0.0, length(f)) * step(0.985, h);\n" +
            " float tw = 0.7 + 0.3 * sin(uSkyTime * 3.0 + h * 40.0);\n" +
            " col += vec3(1.0, 0.98, 0.9) * star * tw * uSkyNight * smoothstep(0.25, 0.7, vHeight);\n" +
            " vec2 mp = vPos - vec2(0.62, 0.72); mp.x *= 1.9;\n" +
            " float moon = smoothstep(0.055, 0.048, length(mp));\n" +
            " float crater = smoothstep(0.02, 0.012, length(mp - vec2(0.015, 0.01))) * 0.25;\n" +
            " col = mix(col, vec3(0.92, 0.94, 0.98) * (1.0 - crater), moon * uSkyNight);\n" +
            " col += vec3(0.25, 0.28, 0.4) * smoothstep(0.16, 0.05, length(mp)) * 0.35 * uSkyNight;\n" +
            " gl_FragColor = vec4(col, 1.0); }";

        int compile(int type, String src) {
            int sh = GLES20.glCreateShader(type);
            GLES20.glShaderSource(sh, src);
            GLES20.glCompileShader(sh);
            return sh;
        }

        void uniformColor(int location, float[] color) {
            GLES20.glUniform3f(location, color[0], color[1], color[2]);
        }

        public void onSurfaceCreated(GL10 gl, EGLConfig cfg) {
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, compile(GLES20.GL_VERTEX_SHADER, VERT));
            GLES20.glAttachShader(program, compile(GLES20.GL_FRAGMENT_SHADER, FRAG));
            GLES20.glLinkProgram(program);
            aPos = GLES20.glGetAttribLocation(program, "aPos");
            aColor = GLES20.glGetAttribLocation(program, "aColor");
            aMaterial = GLES20.glGetAttribLocation(program, "aMaterial");
            aUv = GLES20.glGetAttribLocation(program, "aUv");
            uTex = GLES20.glGetUniformLocation(program, "uTex");
            int[] texIds = new int[1];
            GLES20.glGenTextures(1, texIds, 0);
            atlasTex = texIds[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTex);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            Bitmap atlas = makeAtlas();
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, atlas, 0);
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
            atlas.recycle();
            uMVP = GLES20.glGetUniformLocation(program, "uMVP");
            uView = GLES20.glGetUniformLocation(program, "uView");
            uFogColor = GLES20.glGetUniformLocation(program, "uFogColor");
            uLight = GLES20.glGetUniformLocation(program, "uLight");
            uFogNear = GLES20.glGetUniformLocation(program, "uFogNear");
            uFogFar = GLES20.glGetUniformLocation(program, "uFogFar");
            uNightFactor = GLES20.glGetUniformLocation(program, "uNightFactor");
            uDayFactor = GLES20.glGetUniformLocation(program, "uDayFactor");
            uDuskFactor = GLES20.glGetUniformLocation(program, "uDuskFactor");
            uNightWeight = GLES20.glGetUniformLocation(program, "uNightWeight");
            uAsphalt = GLES20.glGetUniformLocation(program, "uAsphalt");
            uSidewalk = GLES20.glGetUniformLocation(program, "uSidewalk");
            uGround = GLES20.glGetUniformLocation(program, "uGround");
            uRoof = GLES20.glGetUniformLocation(program, "uRoof");
            uBuilding[0] = GLES20.glGetUniformLocation(program, "uBuilding0");
            uBuilding[1] = GLES20.glGetUniformLocation(program, "uBuilding1");
            uBuilding[2] = GLES20.glGetUniformLocation(program, "uBuilding2");
            uBuilding[3] = GLES20.glGetUniformLocation(program, "uBuilding3");

            skyProgram = GLES20.glCreateProgram();
            GLES20.glAttachShader(skyProgram, compile(GLES20.GL_VERTEX_SHADER, SKY_VERT));
            GLES20.glAttachShader(skyProgram, compile(GLES20.GL_FRAGMENT_SHADER, SKY_FRAG));
            GLES20.glLinkProgram(skyProgram);
            skyPosition = GLES20.glGetAttribLocation(skyProgram, "aPosition");
            uSkyTop = GLES20.glGetUniformLocation(skyProgram, "uSkyTop");
            uSkyHorizon = GLES20.glGetUniformLocation(skyProgram, "uSkyHorizon");
            uSkyNight = GLES20.glGetUniformLocation(skyProgram, "uSkyNight");
            uSkyTime = GLES20.glGetUniformLocation(skyProgram, "uSkyTime");

            int[] bufs = new int[6];
            GLES20.glGenBuffers(6, bufs, 0);
            staticVbo = bufs[0]; dynamicVbo = bufs[1]; skyVbo = bufs[2]; lightVbo = bufs[3]; shadowVbo=bufs[4]; glowVbo=bufs[5];
            FloatBuffer sh=ByteBuffer.allocateDirect(buildingShadows.n*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            sh.put(buildingShadows.a,0,buildingShadows.n).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,shadowVbo);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,buildingShadows.n*4,sh,GLES20.GL_STATIC_DRAW);
            shadowCount=buildingShadows.n/10;
            dynamicCapacity=glowCapacity=0;
            FloatBuffer sb = ByteBuffer.allocateDirect(staticVerts.n * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            sb.put(staticVerts.a, 0, staticVerts.n).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, staticVbo);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, staticVerts.n * 4, sb, GLES20.GL_STATIC_DRAW);
            staticCount = staticVerts.n / 10;
            FloatList lights = new FloatList();
            buildTrafficLights(lights, 0);
            lightPhaseCount = lights.n / 10;
            buildTrafficLights(lights, 1);
            buildTrafficLights(lights, 2);
            FloatBuffer lb = ByteBuffer.allocateDirect(lights.n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            lb.put(lights.a, 0, lights.n).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, lightVbo);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, lights.n * 4, lb, GLES20.GL_STATIC_DRAW);
            dynBuf = ByteBuffer.allocateDirect(1 << 20)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            glowBuf = ByteBuffer.allocateDirect(1 << 18)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            float[] sky = {-1f,-1f, 1f,-1f, -1f,1f, -1f,1f, 1f,-1f, 1f,1f};
            FloatBuffer skyBuf = ByteBuffer.allocateDirect(sky.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            skyBuf.put(sky).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skyVbo);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, sky.length * 4, skyBuf, GLES20.GL_STATIC_DRAW);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            lastNs = System.nanoTime();
        }

        public void onSurfaceChanged(GL10 gl, int w, int h) {
            GLES20.glViewport(0, 0, w, h);
            aspect = (float) w / Math.max(1, h);
        }

        void drawSky(float[] top, float[] horizon) {
            GLES20.glDisable(GLES20.GL_DEPTH_TEST);
            GLES20.glDepthMask(false);
            GLES20.glUseProgram(skyProgram);
            uniformColor(uSkyTop, top);
            uniformColor(uSkyHorizon, horizon);
            GLES20.glUniform1f(uSkyNight, nightLightFactor());
            GLES20.glUniform1f(uSkyTime, time);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skyVbo);
            GLES20.glEnableVertexAttribArray(skyPosition);
            GLES20.glVertexAttribPointer(skyPosition, 2, GLES20.GL_FLOAT, false, 8, 0);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6);
            GLES20.glDisableVertexAttribArray(skyPosition);
            GLES20.glDepthMask(true);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        }

        void drawBuffer(int vbo, int count) { drawBuffer(vbo, 0, count); }
        int uploadDynamic(int vbo, FloatBuffer data, int bytes, int capacity) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,vbo);
            if(bytes>capacity){ int next=1; while(next<bytes) next*=2; capacity=next; GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,capacity,null,GLES20.GL_DYNAMIC_DRAW); }
            if(bytes>0) GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER,0,bytes,data);
            return capacity;
        }
        void drawBuffer(int vbo, int first, int count) {
            if (count <= 0) return;
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
            GLES20.glEnableVertexAttribArray(aPos);
            GLES20.glEnableVertexAttribArray(aColor);
            GLES20.glEnableVertexAttribArray(aMaterial);
            GLES20.glEnableVertexAttribArray(aUv);
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 40, 0);
            GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, 40, 12);
            GLES20.glVertexAttribPointer(aMaterial, 1, GLES20.GL_FLOAT, false, 40, 28);
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 40, 32);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, first, count);
            GLES20.glDisableVertexAttribArray(aPos);
            GLES20.glDisableVertexAttribArray(aColor);
            GLES20.glDisableVertexAttribArray(aMaterial);
            GLES20.glDisableVertexAttribArray(aUv);
        }

        void applyPalette(float[] w) {
            uniformColor(uFogColor, blendRgb(0xB0D4F0, 0xD67A56, 0x202244, w));
            int[] day = {0x8492A4, 0xB2A898, 0x947A72, 0x5C7086};
            int[] dusk = {0x686076, 0x9A7A68, 0x805852, 0x484862};
            int[] night = {0x4A5878, 0x5E5464, 0x52424E, 0x3A4664};
            for (int i = 0; i < 4; i++) uniformColor(uBuilding[i], blendRgb(day[i], dusk[i], night[i], w));
            uniformColor(uAsphalt, blendRgb(0x444850, 0x3E3640, 0x303644, w));
            uniformColor(uSidewalk, blendRgb(0x9EA2A8, 0x8A7670, 0x62687A, w));
            uniformColor(uGround, blendRgb(0x50694E, 0x5D4C4B, 0x1C2334, w));
            uniformColor(uRoof, blendRgb(0x6C727A, 0x5C5258, 0x2C303E, w));
            GLES20.glUniform1f(uFogNear, 55f*w[0] + 45f*w[1] + 35f*w[2]);
            GLES20.glUniform1f(uFogFar, 210f*w[0] + 185f*w[1] + 155f*w[2]);
            GLES20.glUniform1f(uDayFactor, w[0]);
            GLES20.glUniform1f(uDuskFactor, w[1]);
            GLES20.glUniform1f(uNightWeight, w[2]);
            GLES20.glUniform1f(uNightFactor, nightLightFactor());
            GLES20.glUniform1f(uLight, 1.00f*w[0] + 0.90f*w[1] + 0.80f*w[2]); // v1.1 brighter night ambient
        }

        public void onDrawFrame(GL10 gl) {
            long now = System.nanoTime();
            float dt = clamp((now - lastNs) / 1e9f, 0f, 0.05f);
            lastNs = now;
            update(dt);

            float[] weights = paletteWeights();
            float nightLightFactor = nightLightFactor();
            GLES20.glClearColor(0f, 0f, 0f, 1f);
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            drawSky(blendRgb(0x4E92E0, 0x343066, 0x0C122A, weights),
                    blendRgb(0xB0D4F0, 0xEE804E, 0x24264A, weights));
            GLES20.glUseProgram(program);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTex);
            GLES20.glUniform1i(uTex, 0);
            applyPalette(weights);

            float tx = driving ? carX : playerX;
            float tz = driving ? carZ : playerZ;
            float ty = (driving ? 1.55f : 1.15f + playerY);
            Matrix.perspectiveM(proj, 0, 68f, aspect, 0.1f, 320f);
            Matrix.setLookAtM(view, 0, camX, camY, camZ, tx, ty, tz, 0f, 1f, 0f);
            Matrix.multiplyMM(mvp, 0, proj, 0, view, 0);

            GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);
            GLES20.glUniformMatrix4fv(uView, 1, false, view, 0);
            GLES20.glDisable(GLES20.GL_BLEND);
            GLES20.glDepthMask(true);
            drawBuffer(staticVbo, staticCount);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,GLES20.GL_ONE_MINUS_SRC_ALPHA);
            GLES20.glDepthMask(false);
            drawBuffer(shadowVbo,shadowCount);
            GLES20.glDepthMask(true);
            GLES20.glDisable(GLES20.GL_BLEND);

            FloatList dyn = buildDynamic();
            if(dyn.n>dynBuf.capacity()) dynBuf=ByteBuffer.allocateDirect(dyn.n*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            dynBuf.clear(); dynBuf.put(dyn.a,0,dyn.n).position(0);
            dynamicCapacity=uploadDynamic(dynamicVbo,dynBuf,dyn.n*4,dynamicCapacity);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
            drawBuffer(dynamicVbo, 0, dynamicBeforeLights);
            drawBuffer(lightVbo, trafficLightPhase() * lightPhaseCount, lightPhaseCount);
            drawBuffer(dynamicVbo, dynamicBeforeLights, dyn.n / 10 - dynamicBeforeLights);
            GLES20.glDisable(GLES20.GL_BLEND);

            FloatList glow = buildLampGlow(nightLightFactor);
            if (glow.n > 0) {
                if(glow.n>glowBuf.capacity()) glowBuf=ByteBuffer.allocateDirect(glow.n*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
                glowBuf.clear(); glowBuf.put(glow.a,0,glow.n).position(0);
                glowCapacity=uploadDynamic(glowVbo,glowBuf,glow.n*4,glowCapacity);
                GLES20.glEnable(GLES20.GL_BLEND);
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE);
                GLES20.glDepthMask(false);
                drawBuffer(glowVbo, glow.n / 10);
                GLES20.glDepthMask(true);
                GLES20.glDisable(GLES20.GL_BLEND);
            }
            if (overlay != null) overlay.postInvalidateOnAnimation();
        }
    }

    // ---------- procedural audio (AudioTrack synth) ----------
    class SoundEngine {
        AudioTrack track;
        Thread thread;
        volatile boolean running = false;
        volatile float engineKph = 0f;
        volatile boolean engineOn = false;
        volatile float beepFreq = 0f, beepLeft = 0f;
        volatile float crashLeft = 0f;
        void start() {
            if (running) return;
            running = true;
            thread = new Thread(new Runnable() {
                public void run() { loop(); }
            });
            thread.setDaemon(true);
            thread.start();
        }
        void stop() {
            running = false;
            if (track != null) { try { track.stop(); track.release(); } catch (Exception e) {} track = null; }
        }
        void engine(float kph, boolean on) { engineKph = kph; engineOn = on; }
        void beep(float freq, float seconds) { if (!muted) { beepFreq = freq; beepLeft = seconds; } }
        void crash() { if (!muted) crashLeft = 0.22f; }
        void loop() {
            int rate = 22050;
            int minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            track = new AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(minBuf, 4096), AudioTrack.MODE_STREAM);
            track.play();
            short[] buf = new short[1024];
            double phase = 0, beepPhase = 0;
            java.util.Random noise = new java.util.Random(7);
            while (running) {
                for (int i = 0; i < buf.length; i++) {
                    double sample = 0;
                    if (!muted && engineOn) {
                        double f = 55 + engineKph * 2.4;
                        phase += 2 * Math.PI * f / rate;
                        sample += (Math.sin(phase) * 0.5 + Math.sin(phase * 2.02) * 0.25
                                + (noise.nextFloat() - 0.5f) * 0.08) * 0.20;
                    }
                    if (beepLeft > 0) {
                        beepPhase += 2 * Math.PI * beepFreq / rate;
                        sample += Math.sin(beepPhase) * 0.30 * Math.min(1f, beepLeft * 8f);
                        beepLeft -= 1f / rate;
                    }
                    if (crashLeft > 0) {
                        sample += (noise.nextFloat() - 0.5f) * 0.9 * Math.min(1f, crashLeft * 5f);
                        crashLeft -= 1f / rate;
                    }
                    buf[i] = (short) (clamp((float) sample, -1f, 1f) * 32767);
                }
                if (track != null) track.write(buf, 0, buf.length);
            }
        }
    }

    // ---------- HUD + touch overlay ----------
    class OverlayView extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final HashMap<Integer, Integer> pointerRole = new HashMap<Integer, Integer>();
        final HashMap<Integer, float[]> pointerLast = new HashMap<Integer, float[]>();
        float joyCx, joyCy, joyR, knobX, knobY;
        int joyPointer = -1;
        // button ids
        static final int B_ENTER = 1, B_ACTION = 2, B_SECOND = 3, B_RESET = 4, B_PAUSE = 5,
                B_RESUME = 6, B_SAVE = 7, B_DELIVERY = 8, B_MUTE = 9, B_SETTINGS = 10;
        final RectF[] btn = new RectF[11];
        final RectF pausePanel = new RectF();

        OverlayView(Context c) {
            super(c);
            for (int i = 0; i < btn.length; i++) btn[i] = new RectF();
        }

        void layoutButtons(int w, int h) {
            float s = Math.min(w, h);
            float pad = s * 0.030f;
            joyR = s * 0.12f; // diameter = 24% of short side
            joyCx = pad + joyR;
            joyCy = h - pad - joyR;
            if (joyPointer < 0) { knobX = joyCx; knobY = joyCy; }
            float main = s * 0.15f, sub = s * 0.12f, gap = s * 0.018f;
            float mainCx = w - pad - main / 2f;
            float mainCy = h - pad - main / 2f;
            btn[B_ENTER].set(mainCx - main / 2f, mainCy - main / 2f, mainCx + main / 2f, mainCy + main / 2f);
            float actCy = mainCy - main / 2f - gap - sub / 2f;
            btn[B_ACTION].set(mainCx - sub / 2f, actCy - sub / 2f, mainCx + sub / 2f, actCy + sub / 2f);
            float secCx = mainCx - main / 2f - gap - sub / 2f;
            btn[B_SECOND].set(secCx - sub / 2f, mainCy - sub / 2f, secCx + sub / 2f, mainCy + sub / 2f);
            float delW = s * 0.22f, delH = s * 0.075f;
            btn[B_DELIVERY].set(w - pad - delW, actCy - sub / 2f - gap - delH,
                    w - pad, actCy - sub / 2f - gap);
            float pause = s * 0.09f;
            btn[B_PAUSE].set(w - pad - pause, pad, w - pad, pad + pause);
            btn[B_MUTE].set(w - pad - pause * 2f - gap, pad, w - pad - pause - gap, pad + pause);
            float map = s * 0.24f;
            float resetH = s * 0.07f;
            float resetTop = pad + pause + gap + map + gap;
            btn[B_RESET].set(w - pad - map, resetTop, w - pad, resetTop + resetH);
            // Gemini pause panel: 58%S panel, 46%S x 9.2%S buttons, shared by draw + touch
            float panelW = s * 0.58f, panelH = s * 0.54f;
            pausePanel.set(w / 2f - panelW / 2f, h / 2f - panelH / 2f,
                    w / 2f + panelW / 2f, h / 2f + panelH / 2f);
            float bw = s * 0.46f, bh = s * 0.092f, bgap = s * 0.026f;
            float by = pausePanel.top + s * 0.155f;
            btn[B_RESUME].set(w / 2f - bw / 2f, by, w / 2f + bw / 2f, by + bh);
            btn[B_SAVE].set(w / 2f - bw / 2f, by + bh + bgap, w / 2f + bw / 2f, by + bh * 2f + bgap);
            btn[B_SETTINGS].set(w / 2f - bw / 2f, by + (bh + bgap) * 2f,
                    w / 2f + bw / 2f, by + (bh + bgap) * 2f + bh);
        }

        String btnLabel(int id) {
            switch (id) {
                case B_ENTER: return driving ? "下车" : "上车";
                case B_ACTION: return driving ? "油门" : "跳跃";
                case B_SECOND: return driving ? "刹车/倒车" : "疾跑";
                case B_RESET: return "重置车辆";
                case B_DELIVERY: return missionState == 4 ? "重新接单" : "接送货单";
                case B_PAUSE: return paused ? "▶" : "❚❚";
                case B_MUTE: return muted ? "静音" : "音效";
                case B_RESUME: return "继续游戏";
                case B_SAVE: return "保存进度";
                case B_SETTINGS: return muted ? "设置：音效关" : "设置：音效开";
                default: return "";
            }
        }

        boolean btnVisible(int id) {
            if (paused) return id == B_RESUME || id == B_SAVE || id == B_SETTINGS || id == B_PAUSE;
            // v1.2: explicit whitelist. The old "B_ENTER..B_MUTE" range also
            // covered B_RESUME/B_SAVE, so the pause buttons were drawn (and
            // tappable) mid-screen while not paused.
            switch (id) {
                case B_ENTER: case B_ACTION: case B_SECOND:
                case B_PAUSE: case B_MUTE:
                    return true;
                case B_RESET: return driving;
                case B_DELIVERY: return missionState == 2 || missionState == 4;
                default: return false; // B_RESUME/B_SAVE/B_SETTINGS: pause only
            }
        }

        boolean btnHeld(int id) {
            if (id == B_ACTION && driving) return gasHeld;
            if (id == B_SECOND) return driving ? brakeHeld : sprintHeld;
            return false;
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w == 0) return;
            layoutButtons(w, h);
            float s = Math.min(w, h);
            float pad = s * 0.030f;

            // top-left status panel
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x99000000);
            canvas.drawRoundRect(new RectF(pad, pad, pad + Math.min(w * 0.46f, s * 1.02f), pad + s * 0.138f), 14, 14, paint);
            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(s * 0.042f);
            paint.setFakeBoldText(true);
            canvas.drawText("MetroRift v1.2   $" + money, pad + 16, pad + s * 0.044f, paint);
            paint.setFakeBoldText(false);
            paint.setTextSize(s * 0.036f);
            paint.setColor(0xFFFFD23F);
            String obj = objectiveText();
            if (driving) obj += "   " + Math.round(carSpeedKph()) + " km/h";
            canvas.drawText(obj, pad + 16, pad + s * 0.086f, paint);
            if (wanted > 0) {
                paint.setTextSize(s * 0.052f);
                paint.setColor(0xFFFF4040);
                StringBuilder stars = new StringBuilder();
                for (int i = 0; i < 5; i++) stars.append(i < wanted ? "★" : "☆");
                canvas.drawText(stars.toString(), pad + s * 0.62f, pad + s * 0.055f, paint);
            }
            // vehicle health bar
            float barX = pad + 16, barY = pad + s * 0.104f, barW = s * 0.34f, barH = s * 0.022f;
            paint.setColor(0xAA222222);
            canvas.drawRoundRect(new RectF(barX, barY, barX + barW, barY + barH), 6, 6, paint);
            paint.setColor(carHealth > 65f ? 0xFF22DD88 : carHealth > 35f ? 0xFFFFC020 : 0xFFFF4040);
            canvas.drawRoundRect(new RectF(barX, barY, barX + barW * carHealth / 100f, barY + barH), 6, 6, paint);
            paint.setTextSize(s * 0.028f);
            paint.setColor(0xFFFFFFFF);
            canvas.drawText("车辆 " + Math.round(carHealth) + "%", barX + barW + 10, barY + barH, paint);

            drawMinimap(canvas, w, h, s, pad);

            // joystick
            paint.setColor(0x55333333);
            canvas.drawCircle(joyCx, joyCy, joyR, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(0xAAFFFFFF);
            canvas.drawCircle(joyCx, joyCy, joyR, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCCFFFFFF);
            canvas.drawCircle(knobX, knobY, joyR * 0.42f, paint);
            paint.setColor(0xFF222222);
            paint.setTextSize(s * 0.04f);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(driving ? "转向" : "移动", knobX, knobY + s * 0.015f, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            // buttons
            for (int id = 1; id < btn.length; id++) {
                if (!btnVisible(id)) continue;
                RectF r = btn[id];
                paint.setColor(btnHeld(id) ? 0xCC1F6FEB
                        : (id == B_DELIVERY ? 0xB35A3200 : 0x80101420));
                float radius = Math.min(r.width(), r.height()) / 2f;
                canvas.drawRoundRect(r, radius, radius, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(0x88FFFFFF);
                canvas.drawRoundRect(r, radius, radius, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setTextSize(Math.min(s * 0.040f, r.width() * 0.26f));
                paint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fm = paint.getFontMetrics();
                canvas.drawText(btnLabel(id), r.centerX(),
                        r.centerY() - (fm.ascent + fm.descent) / 2f, paint);
                paint.setTextAlign(Paint.Align.LEFT);
            }

            // toast
            if (time < toastUntil && toast.length() > 0) {
                paint.setTextSize(s * 0.05f);
                float tw = paint.measureText(toast);
                paint.setColor(0xAA000000);
                canvas.drawRoundRect(new RectF(w / 2f - tw / 2f - 24, h * 0.16f,
                        w / 2f + tw / 2f + 24, h * 0.16f + s * 0.10f), 20, 20, paint);
                paint.setColor(0xFFFFFFFF);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(toast, w / 2f, h * 0.16f + s * 0.068f, paint);
                paint.setTextAlign(Paint.Align.LEFT);
            }

            // hint
            paint.setTextSize(s * 0.036f);
            paint.setColor(0xCCFFFFFF);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("拖动右侧转视角 · 左摇杆" + (driving ? "转向" : "移动"),
                    w / 2f, h - pad * 0.7f, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            if (paused) {
                // dim everything, then panel + buttons drawn last (on top, same rects as touch)
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xB3000000);
                canvas.drawRect(0, 0, w, h, paint);
                paint.setColor(0xF0141B26);
                canvas.drawRoundRect(pausePanel, s * 0.035f, s * 0.035f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.5f);
                paint.setColor(0x66FFFFFF);
                canvas.drawRoundRect(pausePanel, s * 0.035f, s * 0.035f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setTextSize(s * 0.062f);
                paint.setFakeBoldText(true);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("已暂停", w / 2f, pausePanel.top + s * 0.095f, paint);
                paint.setFakeBoldText(false);
                int[] pauseBtns = {B_RESUME, B_SAVE, B_SETTINGS};
                for (int id : pauseBtns) {
                    RectF r = btn[id];
                    paint.setColor(id == B_RESUME ? 0xFF1F6FEB : 0xFF232D3A);
                    canvas.drawRoundRect(r, s * 0.028f, s * 0.028f, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(0x88FFFFFF);
                    canvas.drawRoundRect(r, s * 0.028f, s * 0.028f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFFFFFFFF);
                    paint.setTextSize(s * 0.040f);
                    Paint.FontMetrics fm2 = paint.getFontMetrics();
                    canvas.drawText(btnLabel(id), r.centerX(),
                            r.centerY() - (fm2.ascent + fm2.descent) / 2f, paint);
                }
                paint.setTextAlign(Paint.Align.LEFT);
            }
        }

        void drawMinimap(Canvas canvas, int w, int h, float s, float pad) {
            float map = s * 0.24f;
            float mx = w - map - pad, my = pad + s * 0.09f + s * 0.018f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x990E141B);
            canvas.drawRoundRect(new RectF(mx, my, mx + map, my + map), 16, 16, paint);
            float cx = mx + map / 2f, cy = my + map / 2f;
            paint.setColor(0xFF3A4552);
            float roadW = map * 13f / 220f;
            canvas.drawRect(cx - roadW / 2f, my + 6, cx + roadW / 2f, my + map - 6, paint);
            canvas.drawRect(mx + 6, cy - roadW / 2f, mx + map - 6, cy + roadW / 2f, paint);
            float scale = map / 220f;
            // coins
            paint.setColor(0xFFFFD23F);
            for (int i = 0; i < COIN_SPOTS.length; i++) {
                if ((coinsCollected & (1 << i)) != 0) continue;
                canvas.drawCircle(cx + COIN_SPOTS[i][0] * scale, cy - COIN_SPOTS[i][1] * scale, 3.5f, paint);
            }
            if (missionState < 2) {
                paint.setColor(0xFF1ABFFF);
                canvas.drawCircle(cx, cy - 72f * scale, 7f, paint);
            } else if (missionState == 3) {
                paint.setColor(0xFFFF9E1C);
                canvas.drawCircle(cx + deliveryDestX * scale, cy - deliveryDestZ * scale, 7f, paint);
            }
            paint.setColor(0xFFFF4040);
            canvas.drawCircle(cx + carX * scale, cy - carZ * scale, 6f, paint);
            if (policeActive) {
                paint.setColor(((int) (time * 4f) % 2) == 0 ? 0xFF2244FF : 0xFFFF2222);
                canvas.drawCircle(cx + policeX * scale, cy - policeZ * scale, 7f, paint);
            }
            paint.setColor(0xFF22DD88);
            canvas.drawCircle(cx - 28f * scale, cy - 28f * scale, 5f, paint); // repair
            paint.setColor(0xFFFFFFFF);
            float px = driving ? carX : playerX, pz = driving ? carZ : playerZ;
            canvas.drawCircle(cx + px * scale, cy - pz * scale, 5f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f);
            paint.setColor(0x88FFFFFF);
            canvas.drawRoundRect(new RectF(mx, my, mx + map, my + map), 16, 16, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        void pressButton(int id) {
            switch (id) {
                case B_ENTER: toggleVehicle(); break;
                case B_ACTION:
                    if (driving) gasHeld = true; else jumpQueued = true;
                    break;
                case B_SECOND:
                    if (driving) brakeHeld = true; else sprintHeld = true;
                    break;
                case B_RESET: resetVehicle(); break;
                case B_DELIVERY: acceptDelivery(); break;
                case B_PAUSE: paused = !paused; clearHeldInputs(); if (paused) saveGame(); break;
                case B_MUTE: muted = !muted; showToast(muted ? "已静音" : "音效已开启"); saveGame(); break;
                case B_RESUME: paused = false; clearHeldInputs(); break;
                case B_SAVE: saveGame(); showToast("已保存"); paused = false; clearHeldInputs(); break;
                case B_SETTINGS: muted = !muted; saveGame(); break;
            }
        }

        void clearHeldInputs() {
            gasHeld = false; brakeHeld = false; sprintHeld = false;
            joyX = 0f; joyY = 0f; joyPointer = -1;
            knobX = joyCx; knobY = joyCy;
            pointerRole.clear(); pointerLast.clear();
        }

        void releaseButton(int id) {
            if (id == B_ACTION) gasHeld = false;
            if (id == B_SECOND) { brakeHeld = false; sprintHeld = false; }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int w = getWidth(), h = getHeight();
            layoutButtons(w, h);
            int action = e.getActionMasked();
            int idx = e.getActionIndex();
            int pid = e.getPointerId(idx);
            float x = e.getX(idx), y = e.getY(idx);
            if (paused) {
                // v1.1: pause menu handled first, before pointer-role allocation,
                // so joystick/look roles can never swallow pause buttons.
                if (action == MotionEvent.ACTION_DOWN
                        || action == MotionEvent.ACTION_POINTER_DOWN) {
                    int[] pauseBtns = {B_RESUME, B_SAVE, B_SETTINGS, B_PAUSE};
                    for (int id : pauseBtns) {
                        if (btn[id].contains(x, y)) { pressButton(id); break; }
                    }
                }
                invalidate();
                return true; // underlying HUD/joystick never responds while paused
            }
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    int role = -2; // look
                    for (int id = 1; id < btn.length; id++) {
                        if (btnVisible(id) && btn[id].contains(x, y)) { role = id; break; }
                    }
                    if (role == -2 && !paused && joyPointer < 0
                            && dist2(x, y, joyCx, joyCy) < (joyR * 1.6f) * (joyR * 1.6f)) {
                        role = -1;
                        joyPointer = pid;
                        updateJoystick(x, y);
                    }
                    pointerRole.put(pid, role);
                    pointerLast.put(pid, new float[]{x, y});
                    if (role > 0) pressButton(role);
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    for (int i = 0; i < e.getPointerCount(); i++) {
                        int id = e.getPointerId(i);
                        Integer role = pointerRole.get(id);
                        if (role == null) continue;
                        float px = e.getX(i), py = e.getY(i);
                        if (role == -1) {
                            updateJoystick(px, py);
                        } else if (role == -2) {
                            float[] last = pointerLast.get(id);
                            if (last != null && !paused) {
                                // Rightward finger drag rotates the OpenGL camera toward screen-right (negative yaw).
                                camYaw -= (px - last[0]) * 0.16f;
                                camPitch = clamp(camPitch + (py - last[1]) * 0.10f, 5f, 42f);
                            }
                        }
                        pointerLast.put(id, new float[]{px, py});
                    }
                    break;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_CANCEL: {
                    if (action == MotionEvent.ACTION_CANCEL) {
                        for (Integer role : pointerRole.values())
                            if (role != null && role > 0) releaseButton(role);
                        pointerRole.clear();
                        pointerLast.clear();
                        joyPointer = -1; joyX = 0f; joyY = 0f;
                        knobX = joyCx; knobY = joyCy;
                    } else {
                        Integer role = pointerRole.remove(pid);
                        pointerLast.remove(pid);
                        if (role != null) {
                            if (role > 0) releaseButton(role);
                            if (role == -1) {
                                joyPointer = -1; joyX = 0f; joyY = 0f;
                                knobX = joyCx; knobY = joyCy;
                            }
                        }
                    }
                    break;
                }
            }
            invalidate();
            return true;
        }

        void updateJoystick(float x, float y) {
            float dx = x - joyCx, dy = y - joyCy;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float max = joyR * 0.85f;
            if (len > max) { dx *= max / len; dy *= max / len; }
            knobX = joyCx + dx;
            knobY = joyCy + dy;
            joyX = clamp(dx / max, -1f, 1f);
            joyY = clamp(-dy / max, -1f, 1f);
            if (Math.abs(joyX) < 0.08f) joyX = 0f;
            if (Math.abs(joyY) < 0.08f) joyY = 0f;
        }
    }
}
