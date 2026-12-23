using UnityEngine;

public class TrafficVehicleAI : MonoBehaviour
{
    float laneX, direction, speed, baseY, phase;
    Rigidbody rb;

    void Start()
    {
        laneX = transform.position.x;
        baseY = transform.position.y;
        direction = transform.forward.z >= 0f ? 1f : -1f;
        speed = Random.Range(7f, 11f);
        phase = Random.Range(0f, 10f);
        rb = GetComponent<Rigidbody>();
    }

    void FixedUpdate()
    {
        phase += Time.fixedDeltaTime;
        float currentSpeed = speed;
        var game = MetroRiftBootstrap.Instance;
        if (game != null && game.vehicle != null)
        {
            Vector3 delta = game.vehicle.transform.position - transform.position;
            if (Mathf.Abs(delta.x) < 3f && delta.z * direction > 0f && Mathf.Abs(delta.z) < 12f)
                currentSpeed *= Mathf.Clamp01((Mathf.Abs(delta.z) - 3f) / 9f);
        }
        Vector3 pos = rb != null ? rb.position : transform.position;
        pos += Vector3.forward * (direction * currentSpeed * Time.fixedDeltaTime);
        pos = new Vector3(laneX, baseY + Mathf.Sin(phase * 2f) * .015f, pos.z);
        if (pos.z > 112f) pos.z = -112f;
        if (pos.z < -112f) pos.z = 112f;
        if (rb != null) rb.MovePosition(pos);
        else transform.position = pos;
    }
}
