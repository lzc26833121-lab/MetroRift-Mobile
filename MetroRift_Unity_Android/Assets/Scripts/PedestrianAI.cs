using UnityEngine;

/// <summary>
/// Sidewalk walker with occasional crosswalk crossings, vehicle avoidance, and
/// stay-off-road-center rules. Can be Scare()'d by nearby traffic impacts.
/// Tunable fields document defaults.
/// </summary>
public class PedestrianAI : MonoBehaviour
{
    [Header("Walk")]
    [Tooltip("Base walk speed m/s. Default randomized 1.05–1.55 at Start if left at 0.")]
    public float walkSpeed = 0f;
    [Tooltip("Sprint multiplier when fleeing a vehicle. Default 2.1.")]
    public float fleeSpeedMultiplier = 2.1f;
    [Tooltip("Chance each destination pick is a crosswalk crossing. Default 0.18.")]
    public float crosswalkChance = 0.18f;

    [Header("Avoidance")]
    [Tooltip("Start reacting when a vehicle is within this planar range. Default 11.")]
    public float vehicleThreatRange = 11f;
    [Tooltip("Hard flee when closer than this. Default 5.")]
    public float vehiclePanicRange = 5f;
    [Tooltip("Road interior half-width treated as unsafe (not sidewalk). Default 7.2.")]
    public float roadHalfWidth = 7.2f;
    [Tooltip("Sidewalk centerline offset from origin. Default 9.2.")]
    public float sidewalkOffset = 9.2f;
    [Tooltip("Extra flee duration applied by Scare(). Default 1.6.")]
    public float scareDuration = 1.6f;
    [Tooltip("Player vehicle speed (m/s) above which near approaches always scare. Default 8.")]
    public float fastApproachSpeed = 8f;

    Vector3 destination;
    float pause, baseWalk;
    bool crossing;
    float fleeTimer;

    void Start()
    {
        baseWalk = walkSpeed > 0.05f ? walkSpeed : Random.Range(1.05f, 1.55f);
        walkSpeed = baseWalk;
        SnapToSidewalk();
        ChooseDestination();
    }

    /// <summary>External scare (e.g. traffic impact nearby). Forces a flee burst.</summary>
    public void Scare(float duration = -1f)
    {
        float d = duration > 0f ? duration : scareDuration;
        fleeTimer = Mathf.Max(fleeTimer, d);
        // Abandon current destination; pick a sidewalk escape.
        crossing = false;
        Vector3 p = transform.position;
        if (Mathf.Abs(p.x) < roadHalfWidth && Mathf.Abs(p.z) < roadHalfWidth)
        {
            if (Mathf.Abs(p.x) >= Mathf.Abs(p.z))
                p.x = p.x >= 0f ? sidewalkOffset : -sidewalkOffset;
            else
                p.z = p.z >= 0f ? sidewalkOffset : -sidewalkOffset;
        }
        else if (Mathf.Abs(Mathf.Abs(p.x) - sidewalkOffset) < 1.8f)
            p.z += Random.Range(-18f, 18f);
        else
            p.x += Random.Range(-18f, 18f);
        p.y = 0.95f;
        p.x = Mathf.Clamp(p.x, -105f, 105f);
        p.z = Mathf.Clamp(p.z, -105f, 105f);
        destination = p;
        pause = 0f;
    }

    void Update()
    {
        if (pause > 0f) { pause -= Time.deltaTime; return; }

        float speed = baseWalk;
        Vector3 avoid = VehicleAvoidance(ref speed);
        Vector3 delta = destination - transform.position;
        delta.y = 0f;

        if (delta.magnitude < 0.8f)
        {
            if (crossing) crossing = false;
            if (fleeTimer <= 0f)
            {
                pause = Random.Range(1f, 3.5f);
                ChooseDestination();
                return;
            }
            // Still fleeing: pick another escape point immediately.
            Scare(fleeTimer);
            return;
        }

        Vector3 direction = delta.normalized;
        if (avoid.sqrMagnitude > 0.01f)
        {
            direction = (direction + avoid * 1.6f).normalized;
            fleeTimer = Mathf.Max(fleeTimer, 0.6f);
        }
        else if (fleeTimer > 0f)
            fleeTimer -= Time.deltaTime;

        if (fleeTimer > 0f)
            speed = baseWalk * fleeSpeedMultiplier;

        Vector3 next = transform.position + direction * speed * Time.deltaTime;
        next.y = 0.95f;
        next = ConstrainToWalkable(next);
        transform.position = next;
        if (direction.sqrMagnitude > 0.001f)
            transform.rotation = Quaternion.Slerp(transform.rotation, Quaternion.LookRotation(direction), 5f * Time.deltaTime);
    }

    Vector3 VehicleAvoidance(ref float speed)
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null || game.vehicle == null) return Vector3.zero;
        Vector3 toMe = transform.position - game.vehicle.transform.position;
        toMe.y = 0f;
        float dist = toMe.magnitude;
        if (dist > vehicleThreatRange || dist < 0.01f) return Vector3.zero;

        float vehicleSpeed = 0f;
        var vrb = game.vehicle.GetComponent<Rigidbody>();
        if (vrb != null) vehicleSpeed = vrb.velocity.magnitude;

        // Fast approach near the ped → auto scare.
        if (vehicleSpeed >= fastApproachSpeed && dist < vehicleThreatRange * 0.85f)
            fleeTimer = Mathf.Max(fleeTimer, scareDuration * 0.75f);

        float urgency = 1f - Mathf.Clamp01((dist - vehiclePanicRange) / Mathf.Max(0.1f, vehicleThreatRange - vehiclePanicRange));
        if (dist < vehiclePanicRange) speed = baseWalk * fleeSpeedMultiplier;
        Vector3 push = toMe.normalized;
        if (Mathf.Abs(transform.position.x) < roadHalfWidth && Mathf.Abs(transform.position.z) < roadHalfWidth)
        {
            if (Mathf.Abs(transform.position.x) >= Mathf.Abs(transform.position.z))
                push = new Vector3(Mathf.Sign(transform.position.x), 0f, 0f);
            else
                push = new Vector3(0f, 0f, Mathf.Sign(transform.position.z));
        }
        return push * urgency;
    }

    Vector3 ConstrainToWalkable(Vector3 p)
    {
        if (!crossing)
        {
            bool onVerticalWalk = Mathf.Abs(Mathf.Abs(p.x) - sidewalkOffset) < 1.8f;
            bool onHorizontalWalk = Mathf.Abs(Mathf.Abs(p.z) - sidewalkOffset) < 1.8f;
            if (!onVerticalWalk && !onHorizontalWalk)
            {
                if (Mathf.Abs(p.x) < roadHalfWidth && Mathf.Abs(p.z) < roadHalfWidth)
                {
                    if (Mathf.Abs(p.x) >= Mathf.Abs(p.z))
                        p.x = p.x >= 0f ? sidewalkOffset : -sidewalkOffset;
                    else
                        p.z = p.z >= 0f ? sidewalkOffset : -sidewalkOffset;
                }
            }
        }
        else
        {
            bool nearCrossZ = Mathf.Abs(Mathf.Abs(p.z) - 6.4f) < 3.5f || Mathf.Abs(p.z) < 3f;
            bool nearCrossX = Mathf.Abs(Mathf.Abs(p.x) - 6.4f) < 3.5f || Mathf.Abs(p.x) < 3f;
            if (!(nearCrossZ || nearCrossX))
            {
                if (Mathf.Abs(destination.x - transform.position.x) > Mathf.Abs(destination.z - transform.position.z))
                    p.z = Mathf.Clamp(p.z, -8f, 8f);
                else
                    p.x = Mathf.Clamp(p.x, -8f, 8f);
            }
        }
        p.x = Mathf.Clamp(p.x, -105f, 105f);
        p.z = Mathf.Clamp(p.z, -105f, 105f);
        return p;
    }

    void SnapToSidewalk()
    {
        Vector3 p = transform.position;
        bool nearVertical = Mathf.Abs(p.x) < 16f;
        bool nearHorizontal = Mathf.Abs(p.z) < 16f;
        if (nearVertical && !nearHorizontal) p.x = p.x >= 0f ? sidewalkOffset : -sidewalkOffset;
        else if (nearHorizontal && !nearVertical) p.z = p.z >= 0f ? sidewalkOffset : -sidewalkOffset;
        else if (Mathf.Abs(p.x) <= Mathf.Abs(p.z)) p.x = p.x >= 0f ? sidewalkOffset : -sidewalkOffset;
        else p.z = p.z >= 0f ? sidewalkOffset : -sidewalkOffset;
        p.y = 0.95f;
        p.x = Mathf.Clamp(p.x, -105f, 105f);
        p.z = Mathf.Clamp(p.z, -105f, 105f);
        transform.position = p;
        crossing = false;
    }

    void ChooseDestination()
    {
        if (Random.value < crosswalkChance)
        {
            bool onVertical = Mathf.Abs(Mathf.Abs(transform.position.x) - sidewalkOffset) < 1.8f;
            if (onVertical)
            {
                float zCross = Random.value < 0.5f ? 6.4f : -6.4f;
                float targetX = transform.position.x >= 0f ? -sidewalkOffset : sidewalkOffset;
                destination = new Vector3(targetX, 0.95f, zCross);
                crossing = true;
                return;
            }
            else
            {
                float xCross = Random.value < 0.5f ? 6.4f : -6.4f;
                float targetZ = transform.position.z >= 0f ? -sidewalkOffset : sidewalkOffset;
                destination = new Vector3(xCross, 0.95f, targetZ);
                crossing = true;
                return;
            }
        }
        crossing = false;
        if (Mathf.Abs(Mathf.Abs(transform.position.x) - sidewalkOffset) < 1.8f)
            destination = new Vector3(transform.position.x, 0.95f, Random.Range(-105f, 105f));
        else
            destination = new Vector3(Random.Range(-105f, 105f), 0.95f, transform.position.z);
    }
}
