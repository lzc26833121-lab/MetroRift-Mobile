using UnityEngine;

public class MissionDirector : MonoBehaviour
{
    public enum MissionState { ReachVehicle, DriveToCheckpoint, Complete }
    public MissionState state = MissionState.ReachVehicle;
    Transform checkpoint;
    float pulse;
    public string Objective => state == MissionState.ReachVehicle ? "OBJECTIVE: ENTER THE RED CAR" :
        state == MissionState.DriveToCheckpoint ? "OBJECTIVE: REACH THE BLUE CHECKPOINT" : "MISSION COMPLETE: CITY INTRO";

    void Start()
    {
        GameObject marker = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
        marker.name = "Mission Checkpoint";
        marker.transform.position = new Vector3(0f, .18f, 72f);
        marker.transform.localScale = new Vector3(3.2f, .18f, 3.2f);
        var col = marker.GetComponent<Collider>();
        if (col != null) { col.enabled = false; Destroy(col); }
        var r = marker.GetComponent<Renderer>();
        r.material = new Material(Shader.Find("Standard"));
        r.material.color = new Color(.1f, .75f, 1f);
        checkpoint = marker.transform;
        if (state == MissionState.Complete) marker.SetActive(false);
    }

    public void RestoreState(int value)
    {
        state = (MissionState)Mathf.Clamp(value, 0, 2);
        if (checkpoint != null) checkpoint.gameObject.SetActive(state != MissionState.Complete);
    }

    void Update()
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null || game.vehicle == null || checkpoint == null) return;
        if (state == MissionState.ReachVehicle && game.driving) state = MissionState.DriveToCheckpoint;
        if (state == MissionState.DriveToCheckpoint && game.driving &&
            Vector3.Distance(game.vehicle.transform.position, checkpoint.position) < 5f)
        {
            state = MissionState.Complete;
            checkpoint.gameObject.SetActive(false);
        }
        if (checkpoint.gameObject.activeSelf)
        {
            pulse += Time.deltaTime * 2f;
            float scale = 3.2f + Mathf.Sin(pulse) * .22f;
            checkpoint.localScale = new Vector3(scale, .18f, scale);
        }
    }
}
