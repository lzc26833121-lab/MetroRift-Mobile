package com.metrorift.mobile;

import android.content.SharedPreferences;

final class SaveStore {
    private static float clamp(float v, float lo, float hi) { return MainActivity.clamp(v, lo, hi); }
    // ---------- save / load (SharedPreferences, mirrors LocalSaveSystem) ----------
    void loadGame(MainActivity game) {
        SharedPreferences prefs = game.prefs;
        game.paused = false;
        if (prefs.contains("paused")) prefs.edit().remove("paused").apply();
        if (!prefs.contains("game.money")) return;
        game.playerX = prefs.getFloat("px", game.playerX);
        game.playerZ = prefs.getFloat("pz", game.playerZ);
        game.playerYaw = prefs.getFloat("game.playerYaw", 0f);
        game.carX = prefs.getFloat("cx", game.carX);
        game.carZ = prefs.getFloat("cz", game.carZ);
        game.carYaw = prefs.getFloat("game.carYaw", 0f);
        game.money = Math.max(0, prefs.getInt("game.money", 0));
        game.coinsCollected = prefs.getInt("game.coinsCollected", 0);
        game.missionState = (int) clamp(prefs.getInt("game.missionState", 0), 0, 4);
        game.deliveryDestX = prefs.getFloat("game.deliveryDestX", 0f);
        game.deliveryDestZ = prefs.getFloat("game.deliveryDestZ", 0f);
        game.deliveryTimeLeft = Math.max(0f, prefs.getFloat("game.deliveryTimeLeft", 0f));
        game.deliveryOfferDistance = Math.max(0f, prefs.getFloat("game.deliveryOfferDistance", 0f));
        game.deliveriesDone = Math.max(0, prefs.getInt("game.deliveriesDone", 0));
        game.wanted = (int) clamp(prefs.getInt("game.wanted", 0), 0, 5);
        game.carHealth = clamp(prefs.getFloat("game.carHealth", 100f), 5f, 100f);
        game.muted = prefs.getBoolean("game.muted", false);
        if (game.missionState == 3 && game.deliveryTimeLeft <= 0f) game.missionState = 4;
        game.driving = prefs.getBoolean("game.driving", false);
        game.camYaw = game.driving ? game.carYaw : game.playerYaw;
    }

    void saveGame(MainActivity game) {
        SharedPreferences prefs = game.prefs;
        if (prefs == null) return;
        prefs.edit().remove("paused")
            .putFloat("px", game.playerX).putFloat("pz", game.playerZ).putFloat("game.playerYaw", game.playerYaw)
            .putFloat("cx", game.carX).putFloat("cz", game.carZ).putFloat("game.carYaw", game.carYaw)
            .putInt("game.money", game.money).putInt("game.coinsCollected", game.coinsCollected)
            .putInt("game.missionState", game.missionState).putBoolean("game.driving", game.driving)
            .putFloat("game.deliveryDestX", game.deliveryDestX).putFloat("game.deliveryDestZ", game.deliveryDestZ)
            .putFloat("game.deliveryTimeLeft", game.deliveryTimeLeft)
            .putFloat("game.deliveryOfferDistance", game.deliveryOfferDistance)
            .putInt("game.deliveriesDone", game.deliveriesDone)
            .putInt("game.wanted", game.wanted).putFloat("game.carHealth", game.carHealth).putBoolean("game.muted", game.muted)
            .apply();
    }

}
