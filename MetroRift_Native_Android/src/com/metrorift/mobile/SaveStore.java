package com.metrorift.mobile;

import android.content.SharedPreferences;

final class SaveStore {
    private static float clamp(float v, float lo, float hi) { return MainActivity.clamp(v, lo, hi); }
    // ---------- save / load (SharedPreferences, mirrors LocalSaveSystem) ----------
    void loadGame(MainActivity game) {
        SharedPreferences prefs = game.prefs;
        game.paused = false;
        if (prefs.contains("paused")) prefs.edit().remove("paused").apply();
        if (!prefs.contains("money")) return;
        game.playerX = prefs.getFloat("px", game.playerX);
        game.playerZ = prefs.getFloat("pz", game.playerZ);
        game.playerYaw = prefs.getFloat("playerYaw", 0f);
        game.carX = prefs.getFloat("cx", game.carX);
        game.carZ = prefs.getFloat("cz", game.carZ);
        game.carYaw = prefs.getFloat("carYaw", 0f);
        game.money = Math.max(0, prefs.getInt("money", 0));
        game.coinsCollected = prefs.getInt("coinsCollected", 0);
        game.missionState = (int) clamp(prefs.getInt("missionState", 0), 0, 4);
        game.deliveryDestX = prefs.getFloat("deliveryDestX", 0f);
        game.deliveryDestZ = prefs.getFloat("deliveryDestZ", 0f);
        game.deliveryTimeLeft = Math.max(0f, prefs.getFloat("deliveryTimeLeft", 0f));
        game.deliveryOfferDistance = Math.max(0f, prefs.getFloat("deliveryOfferDistance", 0f));
        game.deliveriesDone = Math.max(0, prefs.getInt("deliveriesDone", 0));
        game.wanted = (int) clamp(prefs.getInt("wanted", 0), 0, 5);
        game.carHealth = clamp(prefs.getFloat("carHealth", 100f), 5f, 100f);
        game.muted = prefs.getBoolean("muted", false);
        if (game.missionState == 3 && game.deliveryTimeLeft <= 0f) game.missionState = 4;
        game.driving = prefs.getBoolean("driving", false);
        game.camYaw = game.driving ? game.carYaw : game.playerYaw;
    }

    void saveGame(MainActivity game) {
        SharedPreferences prefs = game.prefs;
        if (prefs == null) return;
        prefs.edit().remove("paused")
            .putFloat("px", game.playerX).putFloat("pz", game.playerZ).putFloat("playerYaw", game.playerYaw)
            .putFloat("cx", game.carX).putFloat("cz", game.carZ).putFloat("carYaw", game.carYaw)
            .putInt("money", game.money).putInt("coinsCollected", game.coinsCollected)
            .putInt("missionState", game.missionState).putBoolean("driving", game.driving)
            .putFloat("deliveryDestX", game.deliveryDestX).putFloat("deliveryDestZ", game.deliveryDestZ)
            .putFloat("deliveryTimeLeft", game.deliveryTimeLeft)
            .putFloat("deliveryOfferDistance", game.deliveryOfferDistance)
            .putInt("deliveriesDone", game.deliveriesDone)
            .putInt("wanted", game.wanted).putFloat("carHealth", game.carHealth).putBoolean("muted", game.muted)
            .apply();
    }

}
