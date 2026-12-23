using UnityEngine;

[RequireComponent(typeof(Rigidbody))]
public class ThirdPersonController : MonoBehaviour
{
    Rigidbody rb;
    float groundedUntil;

    void Awake() { rb = GetComponent<Rigidbody>(); }

    void FixedUpdate()
    {
        var g = MetroRiftBootstrap.Instance;
        if (g == null) return;
        if (g.driving)
        {
            g.jumpPressed = false;
            g.sprint = false;
            return;
        }

        float x = g.moveX, z = g.moveY;
        bool sprint = g.sprint;
        bool jump = g.jumpPressed;
#if UNITY_EDITOR || UNITY_STANDALONE
        float keyX = Input.GetAxisRaw("Horizontal");
        float keyZ = Input.GetAxisRaw("Vertical");
        if (Mathf.Abs(keyX) > 0.01f || Mathf.Abs(keyZ) > 0.01f) { x = keyX; z = keyZ; }
        if (Input.GetKey(KeyCode.LeftShift)) sprint = true;
        if (Input.GetKeyDown(KeyCode.Space)) jump = true;
#endif
        Vector3 camFwd = Camera.main != null ? Camera.main.transform.forward : Vector3.forward;
        Vector3 forward = Vector3.ProjectOnPlane(camFwd, Vector3.up).normalized;
        if (forward.sqrMagnitude < 0.001f) forward = Vector3.forward;
        Vector3 right = Vector3.Cross(Vector3.up, forward).normalized;

        // Screen-left joystick is mapped to character-left in the camera-relative frame.
        Vector3 dir = forward * z - right * x;
        if (dir.sqrMagnitude > 1f) dir.Normalize();

        float speed = sprint ? 7.2f : 4.5f;
        Vector3 vel = dir * speed;
        vel.y = rb.velocity.y;
        rb.velocity = vel;
        if (dir.sqrMagnitude > .01f)
            transform.rotation = Quaternion.Slerp(transform.rotation, Quaternion.LookRotation(dir), 12f * Time.fixedDeltaTime);

        if (jump && Time.time <= groundedUntil)
        {
            rb.AddForce(Vector3.up * 5.5f, ForceMode.VelocityChange);
            groundedUntil = 0f;
        }
        g.jumpPressed = false;
        g.sprint = false;
    }

    void OnCollisionStay(Collision c)
    {
        foreach (var p in c.contacts)
            if (p.normal.y > .55f) groundedUntil = Time.time + 0.12f;
    }
}