package com.metrorift.mobile;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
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
 * MetroRift v0.2 — native Android (Java + OpenGL ES 2.0) port of the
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

    static class Traffic { float x, z, dir, speed, phase; int color; }
    final Traffic[] traffic = new Traffic[5];

    static class Ped { float x, z, dest, pause, speed, yaw; boolean vertical; int color; float walkPhase; }
    final Ped[] peds = new Ped[12];

    static final float[][] COIN_SPOTS = {
        {6f, 18f}, {-6f, 28f}, {14f, 40f}, {-16f, -20f},
        {20f, -36f}, {-22f, 55f}, {8f, -48f}, {-8f, 68f}
    };

    // ---------- game state ----------
    float playerX = 2f, playerY = 0f, playerZ = 5f, playerYaw = 0f, playerVy = 0f;
    boolean grounded = true;
    float walkPhase = 0f;
    float carX = 3f, carZ = 8f, carYaw = 0f, carVx = 0f, carVz = 0f;
    boolean driving = false;
    int money = 0, coinsCollected = 0, missionState = 0; // 0 reach car, 1 checkpoint, 2 complete
    float camYaw = 0f, camPitch = 15f;
    float camX = 0f, camY = 6f, camZ = -6f;
    boolean camInit = false;
    float dayPhase = 0.30f; // start in daylight
    float time = 0f, autosave = 0f;
    boolean paused = false;
    String toast = "";
    float toastUntil = 0f;

    // input
    volatile float joyX = 0f, joyY = 0f;
    volatile boolean sprintHeld = false, gasHeld = false, brakeHeld = false, jumpQueued = false;

    GLSurfaceView glView;
    OverlayView overlay;
    SharedPreferences prefs;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences("metrorift_local_save_v2", Context.MODE_PRIVATE);
        buildWorld();
        buildCityLife();
        loadGame();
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

    @Override protected void onResume() { super.onResume(); glView.onResume(); hideSystemUi(); }
    @Override protected void onPause() { saveGame(); glView.onPause(); super.onPause(); }

    // ---------- world building (mirrors MetroRiftBootstrap.BuildWorld) ----------
    void addBox(FloatList out, float cx, float cy, float cz,
                float sx, float sy, float sz, float yawDeg, int rgb) {
        addBoxShade(out, cx, cy, cz, sx, sy, sz, yawDeg, rgb, 1f);
    }

    void addBoxShade(FloatList out, float cx, float cy, float cz,
                     float sx, float sy, float sz, float yawDeg, int rgb, float alpha) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float hx = sx / 2f, hy = sy / 2f, hz = sz / 2f;
        float yaw = deg2rad(yawDeg);
        float cos = (float) Math.cos(yaw), sin = (float) Math.sin(yaw);
        // corners: x right, z forward (Unity-style yaw: forward=(sin,cos))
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
        // index: yi*4+zi*2+xi ; faces (quad, shade)
        int[][] faces = {
            {4, 5, 7, 6}, // top
            {1, 0, 2, 3}, // bottom
            {2, 3, 7, 6}, // front (+z local)
            {1, 0, 4, 5}, // back
            {3, 1, 5, 7}, // right (+x local)
            {0, 2, 6, 4}  // left
        };
        float[] shades = {1.0f, 0.5f, 0.84f, 0.66f, 0.92f, 0.74f};
        for (int f = 0; f < 6; f++) {
            float s = shades[f];
            int[] q = faces[f];
            int[] tri = {q[0], q[1], q[2], q[0], q[2], q[3]};
            for (int t = 0; t < 6; t++) {
                float[] p = c[tri[t]];
                out.add(p[0]); out.add(p[1]); out.add(p[2]);
                out.add(r * s); out.add(g * s); out.add(b * s); out.add(alpha);
            }
        }
    }

    void buildWorld() {
        FloatList v = staticVerts;
        addBox(v, 0, -0.55f, 0, 240, 1, 240, 0, 0x3B473D);              // ground
        addBox(v, 0, 0.01f, 0, 13, 0.08f, 220, 0, 0x1F2126);            // main road
        addBox(v, 0, 0.02f, 0, 220, 0.08f, 12, 0, 0x1F2126);            // cross road
        addBox(v, -9.2f, 0.08f, 0, 4, 0.18f, 220, 0, 0x6B6E6B);         // sidewalks
        addBox(v, 9.2f, 0.08f, 0, 4, 0.18f, 220, 0, 0x6B6E6B);
        addBox(v, 0, 0.08f, 9.2f, 220, 0.18f, 4, 0, 0x6B6E6B);
        addBox(v, 0, 0.08f, -9.2f, 220, 0.18f, 4, 0, 0x6B6E6B);
        for (int i = -4; i <= 4; i++) {
            addBox(v, i * 1.2f, 0.09f, 6.4f, 0.7f, 0.04f, 2.4f, 0, 0xD1D4CC);
            addBox(v, 6.4f, 0.09f, i * 1.2f, 2.4f, 0.04f, 0.7f, 0, 0xD1D4CC);
        }
        for (int z = -100; z <= 100; z += 8)
            addBox(v, 0, 0.08f, z, 0.18f, 0.03f, 3.5f, 0, 0xD9C785);
        for (int x = -100; x <= 100; x += 8)
            addBox(v, x, 0.08f, 0, 3.5f, 0.03f, 0.18f, 0, 0xD9C785);

        Random rnd = new Random(73);
        for (int gx = -5; gx <= 5; gx++)
            for (int gz = -5; gz <= 5; gz++) {
                if (Math.abs(gx) <= 1 || Math.abs(gz) <= 1) continue;
                float h = 7f + rnd.nextFloat() * 18f;
                float w = 7f + rnd.nextFloat() * 5f;
                float px = gx * 19f, pz = gz * 19f;
                float t = rnd.nextFloat();
                int col = Color.rgb((int) lerp(71, 140, t), (int) lerp(82, 143, t), (int) lerp(97, 145, t));
                addBox(v, px, h * 0.5f, pz, w, h, w, 0, col);
                addBox(v, px, h + 0.25f, pz, w * 0.55f, 0.5f, w * 0.55f, 0, 0x4A4F55); // roof block
                for (int k = 0; k < 3; k++) {
                    float yy = 2f + rnd.nextFloat() * Math.max(1f, h - 3f);
                    addBox(v, px, yy, pz + w * 0.505f, w * 0.72f, 0.45f, 0.08f, 0, 0x1F384A);
                    addBox(v, px, yy, pz - w * 0.505f, w * 0.72f, 0.45f, 0.08f, 0, 0x1F384A);
                    addBox(v, px + w * 0.505f, yy, pz, 0.08f, 0.45f, w * 0.72f, 0, 0x27455C);
                    addBox(v, px - w * 0.505f, yy, pz, 0.08f, 0.45f, w * 0.72f, 0, 0x27455C);
                }
                Building b = new Building();
                b.x = px; b.z = pz; b.w = w; b.h = h;
                buildings.add(b);
            }
        for (int i = 0; i < 45; i++) {
            float x = -105f + rnd.nextFloat() * 210f;
            float z = -105f + rnd.nextFloat() * 210f;
            if (Math.abs(x) < 9 || Math.abs(z) < 9) continue;
            addBox(v, x, 1.2f, z, 0.35f, 2.4f, 0.35f, 0, 0x40291A);
            addBox(v, x, 3.4f, z, 2.6f, 2.2f, 2.6f, rnd.nextFloat() * 45f, 0x1F4A2B);
            addBox(v, x, 4.6f, z, 1.7f, 1.4f, 1.7f, rnd.nextFloat() * 45f, 0x276038);
        }
        for (int z = -90; z <= 90; z += 30) {
            addBox(v, -11, 3.2f, z, 0.16f, 6.4f, 0.16f, 0, 0x2E3033);
            addBox(v, -11, 6.5f, z, 0.5f, 0.35f, 0.5f, 0, 0xFFD18C);
            addBox(v, 11, 3.2f, z + 15, 0.16f, 6.4f, 0.16f, 0, 0x2E3033);
            addBox(v, 11, 6.5f, z + 15, 0.5f, 0.35f, 0.5f, 0, 0xFFD18C);
        }
    }

    void buildCityLife() {
        Random rnd = new Random(20261223);
        int[] carColors = {0x1A4DA6, 0x3A7CA5, 0x8A8F94, 0x2E7D5B, 0xB3B3B8};
        for (int i = 0; i < traffic.length; i++) {
            Traffic t = new Traffic();
            t.x = (i % 2 == 0) ? -3.2f : 3.2f;
            t.z = -88f + i * 35f;
            t.dir = (i % 2 == 0) ? 1f : -1f;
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
        if (!prefs.contains("money")) return;
        playerX = prefs.getFloat("px", playerX);
        playerZ = prefs.getFloat("pz", playerZ);
        playerYaw = prefs.getFloat("playerYaw", 0f);
        carX = prefs.getFloat("cx", carX);
        carZ = prefs.getFloat("cz", carZ);
        carYaw = prefs.getFloat("carYaw", 0f);
        money = Math.max(0, prefs.getInt("money", 0));
        coinsCollected = prefs.getInt("coinsCollected", 0);
        missionState = (int) clamp(prefs.getInt("missionState", 0), 0, 2);
        driving = prefs.getBoolean("driving", false);
        camYaw = driving ? carYaw : playerYaw;
    }

    void saveGame() {
        if (prefs == null) return;
        prefs.edit()
            .putFloat("px", playerX).putFloat("pz", playerZ).putFloat("playerYaw", playerYaw)
            .putFloat("cx", carX).putFloat("cz", carZ).putFloat("carYaw", carYaw)
            .putInt("money", money).putInt("coinsCollected", coinsCollected)
            .putInt("missionState", missionState).putBoolean("driving", driving)
            .apply();
    }

    void showToast(String s) { toast = s; toastUntil = time + 2.6f; }

    String objectiveText() {
        if (missionState == 0) return "目标：上红色汽车";
        if (missionState == 1) return "目标：开到蓝色标记点";
        return "任务完成：城市初探 ✓ 自由探索";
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
        dayPhase = (dayPhase + dt / 360f) % 1f;
        autosave += dt;
        if (autosave >= 25f) { autosave = 0f; saveGame(); }

        if (driving) updateCar(dt); else updatePlayer(dt);
        updateTraffic(dt);
        updatePeds(dt);
        updateCoins();
        if (missionState == 1 && driving && dist2(carX, carZ, 0f, 72f) < 25f) {
            missionState = 2;
            showToast("任务完成！城市初探 ✓");
            saveGame();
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
        if (speed > 22f) { forward *= 22f / speed; lateral *= 22f / speed; speed = 22f; }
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
                carVx *= 0.5f; carVz *= 0.5f;
            }
        }
        jumpQueued = false;
    }

    void updateTraffic(float dt) {
        for (Traffic t : traffic) {
            t.phase += dt;
            float sp = t.speed;
            float focusX = driving ? carX : playerX;
            float focusZ = driving ? carZ : playerZ;
            float dz = focusZ - t.z;
            if (Math.abs(focusX - t.x) < 3f && dz * t.dir > 0f && Math.abs(dz) < 12f)
                sp *= clamp((Math.abs(dz) - 3f) / 9f, 0f, 1f);
            t.z += t.dir * sp * dt;
            if (t.z > 112f) t.z = -112f;
            if (t.z < -112f) t.z = 112f;
        }
    }

    void updatePeds(float dt) {
        Random rnd = new Random();
        for (Ped p : peds) {
            if (p.pause > 0f) { p.pause -= dt; continue; }
            float cur = p.vertical ? p.z : p.x;
            float delta = p.dest - cur;
            if (Math.abs(delta) < 0.8f) {
                p.pause = 1f + rnd.nextFloat() * 2.5f;
                p.dest = -100f + rnd.nextFloat() * 200f;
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
        if (!camInit) { camX = desiredX; camY = desiredY; camZ = desiredZ; camInit = true; }
        float k = clamp(dt * 7f, 0f, 1f);
        camX = lerp(camX, desiredX, k);
        camY = lerp(camY, desiredY, k);
        camZ = lerp(camZ, desiredZ, k);
        if (camY < 0.6f) camY = 0.6f;
    }

    float carSpeedKph() {
        return (float) Math.sqrt(carVx * carVx + carVz * carVz) * 3.6f;
    }

    float daylight() {
        return clamp((float) Math.sin(dayPhase * Math.PI * 2f) * 1.2f + 0.35f, 0.18f, 1f);
    }

    // ---------- dynamic geometry ----------
    void addCar(FloatList v, float x, float z, float yaw, int bodyColor, boolean playerCar) {
        // blob shadow
        addBoxShade(v, x, 0.06f, z, 2.5f, 0.04f, 4.6f, yaw, 0x000000, 0.35f);
        addBox(v, x, 0.62f, z, 2.1f, 0.65f, 4.1f, yaw, bodyColor);
        float yr = deg2rad(yaw);
        float fx = (float) Math.sin(yr), fz = (float) Math.cos(yr);
        float rx = (float) Math.cos(yr), rz = (float) -Math.sin(yr);
        // cabin slightly rear of centre
        addBox(v, x - fx * 0.15f, 1.18f, z - fz * 0.15f, 1.55f, 0.62f, 1.9f, yaw, 0x212F3D);
        // wheels
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2)
                addBox(v, x + rx * sx * 1.02f + fx * sz * 1.35f, 0.36f,
                        z + rz * sx * 1.02f + fz * sz * 1.35f,
                        0.28f, 0.72f, 0.72f, yaw, 0x0A0A0A);
        // headlights + taillights
        for (int sx = -1; sx <= 1; sx += 2) {
            addBox(v, x + rx * sx * 0.72f + fx * 2.06f, 0.72f,
                    z + rz * sx * 0.72f + fz * 2.06f, 0.42f, 0.22f, 0.08f, yaw, 0xFFF2B0);
            addBox(v, x + rx * sx * 0.72f - fx * 2.06f, 0.72f,
                    z + rz * sx * 0.72f - fz * 2.06f, 0.42f, 0.22f, 0.08f, yaw, 0xC02020);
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
        // head + cap
        addBox(v, x, y + 1.78f, z, 0.42f, 0.46f, 0.42f, yaw, 0xE8B98A);
        addBox(v, x + fx * 0.05f, y + 2.04f, z + fz * 0.05f, 0.48f, 0.14f, 0.52f, yaw, 0x1C2733);
    }

    FloatList buildDynamic() {
        FloatList v = new FloatList();
        // mission checkpoint
        if (missionState != 2) {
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
            addCar(v, t.x, t.z, t.dir > 0 ? 0f : 180f, t.color, false);
        for (Ped p : peds)
            addPerson(v, p.x, 0f, p.z, p.yaw, p.color, p.walkPhase, p.pause <= 0f);
        addCar(v, carX, carZ, carYaw, 0xA61F1A, true);
        if (!driving) {
            boolean moving = Math.abs(joyX) > 0.08f || Math.abs(joyY) > 0.08f;
            addPerson(v, playerX, playerY, playerZ, playerYaw, 0x1F6FEB, walkPhase, moving);
        }
        return v;
    }

    // ---------- OpenGL renderer ----------
    class Renderer implements GLSurfaceView.Renderer {
        int program, aPos, aColor, uMVP, uView, uFogColor, uLight;
        int staticVbo, dynamicVbo, staticCount;
        float aspect = 1.7f;
        long lastNs = 0;
        final float[] proj = new float[16];
        final float[] view = new float[16];
        final float[] mvp = new float[16];
        FloatBuffer dynBuf;

        final String VERT =
            "attribute vec3 aPos; attribute vec4 aColor;\n" +
            "uniform mat4 uMVP; uniform mat4 uView;\n" +
            "varying vec4 vColor; varying float vDepth;\n" +
            "void main(){ gl_Position = uMVP * vec4(aPos,1.0);\n" +
            " vColor = aColor; vDepth = -(uView * vec4(aPos,1.0)).z; }";
        final String FRAG =
            "precision mediump float;\n" +
            "varying vec4 vColor; varying float vDepth;\n" +
            "uniform vec3 uFogColor; uniform float uLight;\n" +
            "void main(){ float f = clamp((vDepth - 70.0) / 160.0, 0.0, 1.0);\n" +
            " vec3 c = mix(vColor.rgb * uLight, uFogColor, f);\n" +
            " gl_FragColor = vec4(c, vColor.a); }";

        int compile(int type, String src) {
            int sh = GLES20.glCreateShader(type);
            GLES20.glShaderSource(sh, src);
            GLES20.glCompileShader(sh);
            return sh;
        }

        public void onSurfaceCreated(GL10 gl, EGLConfig cfg) {
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, compile(GLES20.GL_VERTEX_SHADER, VERT));
            GLES20.glAttachShader(program, compile(GLES20.GL_FRAGMENT_SHADER, FRAG));
            GLES20.glLinkProgram(program);
            aPos = GLES20.glGetAttribLocation(program, "aPos");
            aColor = GLES20.glGetAttribLocation(program, "aColor");
            uMVP = GLES20.glGetUniformLocation(program, "uMVP");
            uView = GLES20.glGetUniformLocation(program, "uView");
            uFogColor = GLES20.glGetUniformLocation(program, "uFogColor");
            uLight = GLES20.glGetUniformLocation(program, "uLight");

            int[] bufs = new int[2];
            GLES20.glGenBuffers(2, bufs, 0);
            staticVbo = bufs[0]; dynamicVbo = bufs[1];
            FloatBuffer sb = ByteBuffer.allocateDirect(staticVerts.n * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            sb.put(staticVerts.a, 0, staticVerts.n).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, staticVbo);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, staticVerts.n * 4, sb, GLES20.GL_STATIC_DRAW);
            staticCount = staticVerts.n / 7;
            dynBuf = ByteBuffer.allocateDirect(1 << 20)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            lastNs = System.nanoTime();
        }

        public void onSurfaceChanged(GL10 gl, int w, int h) {
            GLES20.glViewport(0, 0, w, h);
            aspect = (float) w / Math.max(1, h);
        }

        void drawBuffer(int vbo, int count) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
            GLES20.glEnableVertexAttribArray(aPos);
            GLES20.glEnableVertexAttribArray(aColor);
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 28, 0);
            GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, 28, 12);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count);
            GLES20.glDisableVertexAttribArray(aPos);
            GLES20.glDisableVertexAttribArray(aColor);
        }

        public void onDrawFrame(GL10 gl) {
            long now = System.nanoTime();
            float dt = clamp((now - lastNs) / 1e9f, 0f, 0.05f);
            lastNs = now;
            update(dt);

            float day = daylight();
            float skyR = lerp(0.05f, 0.45f, day);
            float skyG = lerp(0.07f, 0.62f, day);
            float skyB = lerp(0.14f, 0.82f, day);
            GLES20.glClearColor(skyR, skyG, skyB, 1f);
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

            float tx = driving ? carX : playerX;
            float tz = driving ? carZ : playerZ;
            float ty = (driving ? 1.55f : 1.15f + playerY);
            Matrix.perspectiveM(proj, 0, 68f, aspect, 0.1f, 320f);
            Matrix.setLookAtM(view, 0, camX, camY, camZ, tx, ty, tz, 0f, 1f, 0f);
            Matrix.multiplyMM(mvp, 0, proj, 0, view, 0);

            GLES20.glUseProgram(program);
            GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);
            GLES20.glUniformMatrix4fv(uView, 1, false, view, 0);
            GLES20.glUniform3f(uFogColor, skyR, skyG, skyB);
            GLES20.glUniform1f(uLight, lerp(0.45f, 1.08f, day));

            GLES20.glDisable(GLES20.GL_BLEND);
            GLES20.glDepthMask(true);
            drawBuffer(staticVbo, staticCount);

            FloatList dyn = buildDynamic();
            dynBuf.clear();
            dynBuf.put(dyn.a, 0, dyn.n).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dynamicVbo);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, dyn.n * 4, dynBuf, GLES20.GL_DYNAMIC_DRAW);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
            drawBuffer(dynamicVbo, dyn.n / 7);
            GLES20.glDisable(GLES20.GL_BLEND);

            if (overlay != null) overlay.postInvalidateOnAnimation();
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
                B_RESUME = 6, B_SAVE = 7;
        final RectF[] btn = new RectF[8];

        OverlayView(Context c) {
            super(c);
            for (int i = 0; i < btn.length; i++) btn[i] = new RectF();
        }

        void layoutButtons(int w, int h) {
            float s = Math.min(w, h);
            float pad = s * 0.035f;
            joyR = s * 0.16f;
            joyCx = pad + joyR;
            joyCy = h - pad - joyR;
            if (joyPointer < 0) { knobX = joyCx; knobY = joyCy; }
            float bw = s * 0.30f, bh = s * 0.17f;
            btn[B_ENTER].set(w - pad - bw, h - pad - bh, w - pad, h - pad);
            btn[B_ACTION].set(w - pad - bw, h - pad - bh * 2.25f, w - pad, h - pad - bh * 1.25f);
            btn[B_SECOND].set(w - pad - bw * 2.15f, h - pad - bh, w - pad - bw * 1.15f, h - pad);
            btn[B_RESET].set(w * 0.44f, pad + s * 0.10f, w * 0.44f + s * 0.24f, pad + s * 0.10f + bh * 0.8f);
            btn[B_PAUSE].set(w - pad - s * 0.13f, pad, w - pad, pad + s * 0.13f);
            btn[B_RESUME].set(w * 0.36f, h * 0.42f, w * 0.64f, h * 0.42f + bh);
            btn[B_SAVE].set(w * 0.36f, h * 0.42f + bh * 1.3f, w * 0.64f, h * 0.42f + bh * 2.3f);
        }

        String btnLabel(int id) {
            switch (id) {
                case B_ENTER: return driving ? "下车" : "上车";
                case B_ACTION: return driving ? "油门" : "跳跃";
                case B_SECOND: return driving ? "刹车/倒车" : "疾跑";
                case B_RESET: return "重置车辆";
                case B_PAUSE: return paused ? "▶" : "❚❚";
                case B_RESUME: return "继续游戏";
                case B_SAVE: return "保存进度";
                default: return "";
            }
        }

        boolean btnVisible(int id) {
            if (paused) return id == B_RESUME || id == B_SAVE || id == B_PAUSE;
            if (id == B_RESET) return driving;
            return id >= B_ENTER && id <= B_PAUSE;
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
            float pad = s * 0.035f;

            // top-left status panel
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x99000000);
            canvas.drawRoundRect(new RectF(pad, pad, w * 0.62f, pad + s * 0.17f), 18, 18, paint);
            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(s * 0.052f);
            paint.setFakeBoldText(true);
            canvas.drawText("MetroRift v0.2   $" + money, pad + 18, pad + s * 0.065f, paint);
            paint.setFakeBoldText(false);
            paint.setTextSize(s * 0.045f);
            paint.setColor(0xFFFFD23F);
            String obj = objectiveText();
            if (driving) obj += "   " + Math.round(carSpeedKph()) + " km/h";
            canvas.drawText(obj, pad + 18, pad + s * 0.135f, paint);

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
                paint.setColor(btnHeld(id) ? 0xCC1F6FEB : 0x88000000);
                canvas.drawRoundRect(r, 22, 22, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(0xAAFFFFFF);
                canvas.drawRoundRect(r, 22, 22, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setTextSize(Math.min(s * 0.055f, r.width() * 0.30f));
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
                paint.setColor(0x99000000);
                canvas.drawRect(0, 0, w, h, paint);
                paint.setColor(0xFFFFFFFF);
                paint.setTextSize(s * 0.09f);
                paint.setFakeBoldText(true);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("已暂停", w / 2f, h * 0.34f, paint);
                paint.setFakeBoldText(false);
                paint.setTextAlign(Paint.Align.LEFT);
            }
        }

        void drawMinimap(Canvas canvas, int w, int h, float s, float pad) {
            float map = clamp(s * 0.34f, 110f, 190f);
            float mx = w - map - pad, my = pad + s * 0.16f;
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
            if (missionState != 2) {
                paint.setColor(0xFF1ABFFF);
                canvas.drawCircle(cx, cy - 72f * scale, 7f, paint);
            }
            paint.setColor(0xFFFF4040);
            canvas.drawCircle(cx + carX * scale, cy - carZ * scale, 6f, paint);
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
                case B_PAUSE: paused = !paused; if (paused) saveGame(); break;
                case B_RESUME: paused = false; break;
                case B_SAVE: saveGame(); showToast("已保存"); paused = false; break;
            }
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
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    int role = -2; // look
                    for (int id = 1; id < btn.length; id++) {
                        if (btnVisible(id) && btn[id].contains(x, y)) { role = id; break; }
                    }
                    if (role == -2 && joyPointer < 0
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
