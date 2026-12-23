using System;
using UnityEngine;

[Serializable]
public class MetroRiftSaveData
{
    public float px, py, pz, cx, cy, cz, playerYaw, carYaw;
    public int missionState;
    public int money;
    public int coinsCollected;
    public bool driving;
    public float deliveryTimeLeft;
    public int deliveryDestIndex;
    public float deliveryOfferDistance;
}

public class LocalSaveSystem : MonoBehaviour
{
    const string SaveKey = "metrorift_local_save_v2";
    float autosave;

    public void Load()
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null || !PlayerPrefs.HasKey(SaveKey)) return;
        try
        {
            var data = JsonUtility.FromJson<MetroRiftSaveData>(PlayerPrefs.GetString(SaveKey));
            if (data == null) return;
            game.player.position = new Vector3(data.px, Mathf.Max(1.1f, data.py), data.pz);
            game.player.rotation = Quaternion.Euler(0, data.playerYaw, 0);
            game.vehicle.transform.position = new Vector3(data.cx, Mathf.Max(.8f, data.cy), data.cz);
            game.vehicle.transform.rotation = Quaternion.Euler(0, data.carYaw, 0);
            game.money = Mathf.Max(0, data.money);
            game.coinsCollected = data.coinsCollected;
            if (game.mission != null)
            {
                game.mission.RestoreState(data.missionState);
                game.mission.RestoreDelivery(data.deliveryTimeLeft, data.deliveryDestIndex, data.deliveryOfferDistance);
            }
            if (data.driving)
            {
                game.driving = true;
                game.player.gameObject.SetActive(false);
                game.vehicle.enabled = true;
            }
        }
        catch (Exception) { PlayerPrefs.DeleteKey(SaveKey); }
    }

    public void Save()
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null || game.player == null || game.vehicle == null) return;
        var data = new MetroRiftSaveData {
            px = game.player.position.x, py = game.player.position.y, pz = game.player.position.z,
            cx = game.vehicle.transform.position.x, cy = game.vehicle.transform.position.y, cz = game.vehicle.transform.position.z,
            playerYaw = game.player.eulerAngles.y, carYaw = game.vehicle.transform.eulerAngles.y,
            missionState = game.mission == null ? 0 : (int)game.mission.state,
            money = game.money,
            coinsCollected = game.coinsCollected,
            driving = game.driving,
            deliveryTimeLeft = game.mission == null ? 0f : game.mission.SavedTimeLeft,
            deliveryDestIndex = game.mission == null ? 0 : game.mission.SavedDestIndex,
            deliveryOfferDistance = game.mission == null ? 0f : game.mission.SavedOfferDistance
        };
        PlayerPrefs.SetString(SaveKey, JsonUtility.ToJson(data));
        PlayerPrefs.Save();
    }

    void Update()
    {
        if (Time.timeScale == 0f) return;
        autosave += Time.deltaTime;
        if (autosave >= 25f) { autosave = 0f; Save(); }
    }

    void OnApplicationPause(bool paused) { if (paused) Save(); }
    void OnApplicationQuit() { Save(); }
}
