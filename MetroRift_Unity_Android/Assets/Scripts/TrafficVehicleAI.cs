using UnityEngine;

/// <summary>
/// Kinematic lane traffic: intersection slowdown, follow gap, full stop when the
/// player car is blocking the lane ahead. Tunable fields document defaults.
/// </summary>
public class TrafficVehicleAI : MonoBehaviour
{
    [Header("Speed")]
    [Tooltip("Cruise speed m/s. Default randomized 7–11 at Start if left at 0.")]
    public float cruiseSpeed = 0f;
    [Tooltip("Multiplier applied near the main crossroads. Default 0.35.")]
    public float intersectionSpeedFactor = 0.35f;
    [Tooltip("Half-extent of intersection zone on Z (and conceptually on X). Default 14.")]
    public float intersectionHalfExtent = 14f;

    [Header("Following / blocking")]
    [Tooltip("Desired clear distance along the lane before matching lead speed. Default 9.")]
    public float followDistance = 9f;
    [Tooltip("Lane half-width for considering another vehicle \"in lane\". Default 2.4.")]
    public float laneHalfWidth = 2.4f;
    [Tooltip("Hard stop when an obstacle is closer than this. Default 4.")]
    public float stopDistance = 4f;
    [Tooltip("How far ahead to scan for other traffic/player. Default 22.")]
    public float lookAhead = 22f;

    float laneX, direction, baseY, phase;
    Rigidbody rb;
    float baseCruise;

    void Start()
    {
        laneX = transform.position.x;
        baseY = transform.position.y;
        direction = transform.forward.z >= 0f ? 1f : -1f;
        baseCruise = cruiseSpeed > 0.1f ? cruiseSpeed : Random.Range(7f, 11f);
        cruiseSpeed = baseCruise;
        phase = Random.Range(0f, 10f);
        rb = GetComponent<Rigidbody>();
    }

    void FixedUpdate()
    {
        phase += Time.fixedDeltaTime;
        float currentSpeed = baseCruise;

        // Intersection: main cross at z≈0 (also x≈0 for the crossing arm).
        float absZ = Mathf.Abs(transform.position.z);
        float absX = Mathf.Abs(transform.position.x);
        if (absZ < intersectionHalfExtent || absX < intersectionHalfExtent * 0.55f)
            currentSpeed *= Mathf.Clamp01(intersectionSpeedFactor);

        // Player car blocking / following in the same lane.
        var game = MetroRiftBootstrap.Instance;
        if (game != null && game.vehicle != null)
            currentSpeed = ApplyObstacle(currentSpeed, game.vehicle.transform.position);

        // Other ambient traffic in the same lane ahead.
        currentSpeed = ScanTrafficPeers(currentSpeed);

        Vector3 pos = rb != null ? rb.position : transform.position;
        pos += Vector3.forward * (direction * currentSpeed * Time.fixedDeltaTime);
        pos = new Vector3(laneX, baseY + Mathf.Sin(phase * 2f) * .015f, pos.z);
        if (pos.z > 112f) pos.z = -112f;
        if (pos.z < -112f) pos.z = 112f;
        if (rb != null) rb.MovePosition(pos);
        else transform.position = pos;
    }

    float ApplyObstacle(float speed, Vector3 other)
    {
        float dx = other.x - transform.position.x;
        float dz = (other.z - transform.position.z) * direction;
        if (Mathf.Abs(dx) > laneHalfWidth) return speed;
        if (dz <= 0f || dz > lookAhead) return speed;
        if (dz < stopDistance) return 0f;
        if (dz < followDistance)
            return speed * Mathf.Clamp01((dz - stopDistance) / Mathf.Max(0.1f, followDistance - stopDistance));
        return speed;
    }

    float ScanTrafficPeers(float speed)
    {
        // Lightweight: only consider other TrafficVehicleAI instances in the scene.
        var peers = FindObjectsOfType<TrafficVehicleAI>();
        for (int i = 0; i < peers.Length; i++)
        {
            var p = peers[i];
            if (p == null || p == this) continue;
            speed = ApplyObstacle(speed, p.transform.position);
            if (speed <= 0.01f) break;
        }
        return speed;
    }
}
