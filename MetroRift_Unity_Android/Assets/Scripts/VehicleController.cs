using UnityEngine;

[RequireComponent(typeof(Rigidbody))]
public class VehicleController : MonoBehaviour
{
    Rigidbody rb;
    public float SpeedKph => rb == null ? 0f : rb.velocity.magnitude * 3.6f;

    void Awake()
    {
        rb = GetComponent<Rigidbody>();
        rb.centerOfMass = new Vector3(0f, -0.15f, 0.05f);
        rb.collisionDetectionMode = CollisionDetectionMode.Continuous;
        enabled = false;
    }

    public void ResetMotion()
    {
        if (rb == null) rb = GetComponent<Rigidbody>();
        rb.velocity = Vector3.zero;
        rb.angularVelocity = Vector3.zero;
    }

    void FixedUpdate()
    {
        var g = MetroRiftBootstrap.Instance;
        if (g == null || !g.driving || rb == null) return;

        float gas = g.throttle ? 1f : 0f;
        float stop = g.brake ? 1f : 0f;
        float steer = g.moveX;
#if UNITY_EDITOR || UNITY_STANDALONE
        if (Input.GetKey(KeyCode.W)) gas = 1f;
        if (Input.GetKey(KeyCode.S)) stop = 1f;
        float keySteer = Input.GetAxisRaw("Horizontal");
        if (Mathf.Abs(keySteer) > 0.01f) steer = keySteer;
#endif
        float forward = Vector3.Dot(rb.velocity, transform.forward);
        if (gas > 0f) rb.AddForce(transform.forward * (gas * 8200f), ForceMode.Force);

        // Brake while still rolling forward. Only command reverse once nearly stopped,
        // so holding BRAKE at speed does not instantly shove the car backward.
        if (stop > 0f)
        {
            if (forward > 0.8f) rb.AddForce(-transform.forward * (stop * 14000f), ForceMode.Force);
            else rb.AddForce(-transform.forward * (stop * 5200f), ForceMode.Force);
        }

        float speed = rb.velocity.magnitude;
        float steerAuthority = Mathf.InverseLerp(0.6f, 2.2f, speed);
        float highSpeedCut = Mathf.Lerp(1f, 0.42f, Mathf.InverseLerp(8f, 22f, speed));
        if (speed > 0.6f)
        {
            // Positive steer rotates forward (+Z) toward screen-right (+X); reverse steering is mirrored below.
            float yaw = steer * 62f * steerAuthority * highSpeedCut * Time.fixedDeltaTime;
            if (forward < -0.4f) yaw = -yaw;
            rb.MoveRotation(rb.rotation * Quaternion.Euler(0f, yaw, 0f));
        }

        float drag = stop > 0f ? 0.975f : 0.992f;
        rb.velocity *= Mathf.Lerp(1f, drag, Time.fixedDeltaTime * 50f);
        Vector3 flat = Vector3.ProjectOnPlane(rb.velocity, Vector3.up);
        if (flat.magnitude > 22f)
            rb.velocity = flat.normalized * 22f + Vector3.up * rb.velocity.y;
    }
}
