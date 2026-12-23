using UnityEngine;

public class CameraRig : MonoBehaviour
{
    Vector3 velocity;
    float yaw, pitch = 13f;
    bool initialized;

    void LateUpdate()
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null) return;
        Transform target = game.driving ? game.vehicle.transform : game.player;
        if (target == null) return;
        if (!initialized) { yaw = target.eulerAngles.y; initialized = true; }

        // Touch drag is interpreted as camera-look direction, not camera-position direction.
        yaw -= game.lookX;
        pitch -= game.lookY;
        game.lookX = 0f;
        game.lookY = 0f;
#if UNITY_EDITOR || UNITY_STANDALONE
        if (Input.touchCount == 0 && Input.GetMouseButton(1))
        {
            yaw -= Input.GetAxis("Mouse X") * 3f;
            pitch += Input.GetAxis("Mouse Y") * 2f;
        }
#endif
        pitch = Mathf.Clamp(pitch, 5f, 42f);
        float distance = game.driving ? 9f : 5.5f;
        Vector3 focus = target.position + (game.driving ? Vector3.up * 1.55f : Vector3.up * 1.15f);
        Quaternion orbit = Quaternion.Euler(pitch, yaw, 0f);
        Vector3 desired = focus + orbit * new Vector3(0f, 1.1f, -distance);
        Vector3 ray = desired - focus;
        float dist = ray.magnitude;
        if (dist > 0.05f)
        {
            Vector3 dir = ray / dist;
            RaycastHit[] hits = Physics.SphereCastAll(focus, .22f, dir, dist, ~0, QueryTriggerInteraction.Ignore);
            float nearest = dist;
            foreach (var hit in hits)
            {
                if (hit.transform == null) continue;
                if (IsFollowTarget(game, hit.transform)) continue;
                nearest = Mathf.Min(nearest, hit.distance);
            }
            if (nearest < dist)
                desired = focus + dir * Mathf.Max(1.2f, nearest - .3f);
        }
        transform.position = Vector3.SmoothDamp(transform.position, desired, ref velocity, .11f);
        transform.LookAt(focus);
    }

    static bool IsFollowTarget(MetroRiftBootstrap game, Transform hit)
    {
        if (game.player != null && (hit == game.player || hit.IsChildOf(game.player))) return true;
        if (game.vehicle != null && (hit == game.vehicle.transform || hit.IsChildOf(game.vehicle.transform))) return true;
        return false;
    }
}