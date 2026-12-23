using UnityEngine;

public class PedestrianAI : MonoBehaviour
{
    Vector3 destination;
    float pause, walkSpeed;

    void Start()
    {
        walkSpeed = Random.Range(1.05f, 1.55f);
        SnapToSidewalk();
        ChooseDestination();
    }

    void Update()
    {
        if (pause > 0f) { pause -= Time.deltaTime; return; }
        Vector3 delta = destination - transform.position;
        delta.y = 0f;
        if (delta.magnitude < .8f)
        {
            pause = Random.Range(1f, 3.5f);
            ChooseDestination();
            return;
        }
        Vector3 direction = delta.normalized;
        transform.position += direction * walkSpeed * Time.deltaTime;
        transform.position = new Vector3(transform.position.x, .95f, transform.position.z);
        transform.rotation = Quaternion.Slerp(transform.rotation, Quaternion.LookRotation(direction), 5f * Time.deltaTime);
    }

    void SnapToSidewalk()
    {
        Vector3 p = transform.position;
        bool nearVertical = Mathf.Abs(p.x) < 16f;
        bool nearHorizontal = Mathf.Abs(p.z) < 16f;
        if (nearVertical && !nearHorizontal) p.x = p.x >= 0f ? 9.2f : -9.2f;
        else if (nearHorizontal && !nearVertical) p.z = p.z >= 0f ? 9.2f : -9.2f;
        else if (Mathf.Abs(p.x) <= Mathf.Abs(p.z)) p.x = p.x >= 0f ? 9.2f : -9.2f;
        else p.z = p.z >= 0f ? 9.2f : -9.2f;
        p.y = .95f;
        p.x = Mathf.Clamp(p.x, -105f, 105f);
        p.z = Mathf.Clamp(p.z, -105f, 105f);
        transform.position = p;
    }

    void ChooseDestination()
    {
        // Keep the current sidewalk axis so the walk does not cut across the road.
        if (Mathf.Abs(Mathf.Abs(transform.position.x) - 9.2f) < 1.5f)
            destination = new Vector3(transform.position.x, .95f, Random.Range(-105f, 105f));
        else
            destination = new Vector3(Random.Range(-105f, 105f), .95f, transform.position.z);
    }
}
