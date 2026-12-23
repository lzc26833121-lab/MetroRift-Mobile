using UnityEngine;

/// <summary>
/// Kinematic lane traffic: intersection slowdown, follow gap, full stop when the
/// player car is blocking the lane ahead. Reacts to player impacts with a
/// brake-and-flash startled state. Tunable fields document defaults.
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

    [Header("Impact reaction")]
    [Tooltip("Seconds to stay stopped and flash after a player hit. Default 2.2.")]
    public float startledDuration = 2.2f;
    [Tooltip("Minimum relative impact speed (m/s) to trigger reaction. Default 3.5.")]
    public float impactMinRelativeSpeed = 3.5f;
    [Tooltip("Flash rate (Hz) while startled. Default 6.")]
    public float flashHz = 6f;

    float laneX, direction, baseY, phase;
    Rigidbody rb;
    float baseCruise;
    float startledTimer;
    Renderer bodyRenderer;
    Color baseColor = Color.white;
    bool hasBaseColor;

    void Start()
    {
        laneX = transform.position.x;
        baseY = transform.position.y;
        direction = transform.forward.z >= 0f ? 1f : -1f;
        baseCruise = cruiseSpeed > 0.1f ? cruiseSpeed : Random.Range(7f, 11f);
        cruiseSpeed = baseCruise;
        phase = Random.Range(0f, 10f);
        rb = GetComponent<Rigidbody>();
        bodyRenderer = GetComponentInChildren<Renderer>();
        if (bodyRenderer != null && bodyRenderer.material != null)
        {
            baseColor = bodyRenderer.material.color;
            hasBaseColor = true;
        }
    }

    void OnCollisionEnter(Collision collision)
    {
        if (startledTimer > 0f) return;
        var game = MetroRiftBootstrap.Instance;
        if (game == null || game.vehicle == null) return;
        if (collision.rigidbody == null) return;
        // Player vehicle is the only non-kinematic car we care about.
        if (collision.gameObject != game.vehicle.gameObject &&
            collision.rigidbody.gameObject != game.vehicle.gameObject)
            return;
        float rel = collision.relativeVelocity.magnitude;
        if (rel < impactMinRelativeSpeed) return;
        startledTimer = startledDuration;
        // Scare nearby pedestrians.
        ScareNearbyPeds(14f);
    }

    void ScareNearbyPeds(float radius)
    {
        var peds = FindObjectsOfType<PedestrianAI>();
        Vector3 origin = transform.position;
        for (int i = 0; i < peds.Length; i++)
        {
            var p = peds[i];
            if (p == null) continue;
            if ((p.transform.position - origin).sqrMagnitude > radius * radius) continue;
            p.Scare(1.8f);
        }
    }

    void FixedUpdate()
    {
        phase += Time.fixedDeltaTime;
        if (startledTimer > 0f)
        {
            startledTimer -= Time.fixedDeltaTime;
            // Flash lights / body color while stopped.
            if (bodyRenderer != null && hasBaseColor)
            {
                float blink = Mathf.Sin(Time.time * flashHz * Mathf.PI * 2f) * 0.5f + 0.5f;
                bodyRenderer.material.color = Color.Lerp(baseColor, new Color(1f, 0.15f, 0.1f), blink);
            }
            // Stay put while startled.
            Vector3 hold = rb != null ? rb.position : transform.position;
            hold = new Vector3(laneX, baseY, hold.z);
            if (rb != null) rb.MovePosition(hold);
            else transform.position = hold;
            if (startledTimer <= 0f && bodyRenderer != null && hasBaseColor)
                bodyRenderer.material.color = baseColor;
            return;
        }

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
