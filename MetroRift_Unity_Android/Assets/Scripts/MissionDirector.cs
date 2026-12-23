using UnityEngine;

public class MissionDirector : MonoBehaviour
{
    public enum MissionState { ReachVehicle, DriveToCheckpoint, Complete, DeliveryActive, DeliveryFailed }
    public const int MaxSavedState = (int)MissionState.DeliveryFailed;

    public enum DeliveryDifficulty { Easy = 0, Normal = 1, Hard = 2 }

    public MissionState state = MissionState.ReachVehicle;
    Transform checkpoint;
    Transform beacon;
    float pulse;
    float timeLeft;
    float offerDistance;
    int destIndex = -1;

    [Header("Delivery difficulty (tunable)")]
    [Tooltip("Starting difficulty when Accept is pressed. Cycles Easy→Normal→Hard after each success if cycleDifficulty is true.")]
    public DeliveryDifficulty difficulty = DeliveryDifficulty.Normal;
    [Tooltip("If true, difficulty advances after each successful delivery. Default true.")]
    public bool cycleDifficulty = true;
    [Tooltip("Time limit scale for Easy. Default 1.25 (more time).")]
    public float easyTimeScale = 1.25f;
    [Tooltip("Time limit scale for Normal. Default 1.0.")]
    public float normalTimeScale = 1.0f;
    [Tooltip("Time limit scale for Hard. Default 0.72 (less time).")]
    public float hardTimeScale = 0.72f;
    [Tooltip("Payout scale for Easy. Default 0.85.")]
    public float easyPayScale = 0.85f;
    [Tooltip("Payout scale for Normal. Default 1.0.")]
    public float normalPayScale = 1.0f;
    [Tooltip("Payout scale for Hard. Default 1.35.")]
    public float hardPayScale = 1.35f;

    [Header("Chain streak bonus (tunable)")]
    [Tooltip("Extra payout fraction per consecutive success. Default 0.12 (12%).")]
    public float chainBonusPerStreak = 0.12f;
    [Tooltip("Cap on chain payout multiplier bonus. Default 0.60 (max +60%).")]
    public float maxChainBonus = 0.60f;
    [Tooltip("Runtime streak; resets on fail or scene reload. Not persisted.")]
    public int chainStreak = 0;

    DeliveryDifficulty activeDifficulty = DeliveryDifficulty.Normal;

    static readonly Vector3[] DropPoints =
    {
        new Vector3(0f, 0.2f, 96f),
        new Vector3(0f, 0.2f, -96f),
        new Vector3(0f, 0.2f, 52f),
        new Vector3(0f, 0.2f, -52f),
        new Vector3(64f, 0.2f, 0f),
        new Vector3(-64f, 0.2f, 0f),
        new Vector3(96f, 0.2f, 0f),
        new Vector3(-96f, 0.2f, 0f),
        new Vector3(9.2f, 0.2f, 64f),
        new Vector3(-9.2f, 0.2f, -64f),
        new Vector3(44f, 0.2f, 9.2f),
        new Vector3(-44f, 0.2f, -9.2f)
    };

    public float SavedTimeLeft => timeLeft;
    public int SavedDestIndex => destIndex < 0 ? 0 : destIndex;
    public float SavedOfferDistance => offerDistance;

    public string Objective
    {
        get
        {
            if (state == MissionState.ReachVehicle) return "OBJECTIVE: ENTER THE RED CAR";
            if (state == MissionState.DriveToCheckpoint) return "OBJECTIVE: REACH THE BLUE CHECKPOINT";
            if (state == MissionState.DeliveryActive)
            {
                string tier = activeDifficulty == DeliveryDifficulty.Easy ? "EASY"
                    : activeDifficulty == DeliveryDifficulty.Hard ? "HARD" : "NORMAL";
                string chain = chainStreak > 0 ? ("  x" + (chainStreak + 1)) : "";
                return "DELIVERY " + tier + chain + ": BEACON  " + Mathf.CeilToInt(Mathf.Max(0f, timeLeft)) + "s";
            }
            if (state == MissionState.DeliveryFailed) return "DELIVERY FAILED: ACCEPT AGAIN";
            string next = difficulty == DeliveryDifficulty.Easy ? "EASY"
                : difficulty == DeliveryDifficulty.Hard ? "HARD" : "NORMAL";
            string streakHud = chainStreak > 0 ? ("  STREAK " + chainStreak) : "";
            return "DELIVERY READY (" + next + ")" + streakHud + ": ACCEPT ORDER";
        }
    }

    public bool TryGetMapMarker(out Vector3 world)
    {
        if ((state == MissionState.ReachVehicle || state == MissionState.DriveToCheckpoint) && checkpoint != null)
        {
            world = checkpoint.position;
            return true;
        }
        if (state == MissionState.DeliveryActive && beacon != null)
        {
            world = beacon.position;
            return true;
        }
        world = Vector3.zero;
        return false;
    }

    void Start()
    {
        GameObject marker = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
        marker.name = "Mission Checkpoint";
        marker.transform.position = new Vector3(0f, .18f, 72f);
        marker.transform.localScale = new Vector3(3.2f, .18f, 3.2f);
        Strip(marker);
        var r = marker.GetComponent<Renderer>();
        Shader lit = MetroRiftShaders.ResolveLitShader();
        if (lit != null)
            r.material = new Material(lit);
        r.material.color = new Color(.1f, .75f, 1f);
        checkpoint = marker.transform;
        if (state != MissionState.ReachVehicle && state != MissionState.DriveToCheckpoint)
            marker.SetActive(false);
        if (state == MissionState.DeliveryActive)
            SpawnBeacon(destIndex, false);
    }

    public void RestoreState(int value)
    {
        state = (MissionState)Mathf.Clamp(value, 0, MaxSavedState);
        if (checkpoint != null)
            checkpoint.gameObject.SetActive(state == MissionState.ReachVehicle || state == MissionState.DriveToCheckpoint);
    }

    public void RestoreDelivery(float savedTime, int savedDest, float savedDistance)
    {
        timeLeft = Mathf.Max(0f, savedTime);
        destIndex = savedDest;
        offerDistance = Mathf.Max(0f, savedDistance);
        if (state == MissionState.DeliveryActive && timeLeft <= 0f)
            state = MissionState.DeliveryFailed;
    }

    void Update()
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null) return;
        if (Time.timeScale <= 0f) return;

        if (checkpoint != null)
        {
            if (state == MissionState.ReachVehicle && game.driving) state = MissionState.DriveToCheckpoint;
            if (state == MissionState.DriveToCheckpoint && game.driving && game.vehicle != null &&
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

        if (state != MissionState.DeliveryActive || beacon == null || game.vehicle == null) return;
        timeLeft -= Time.deltaTime;
        if (timeLeft <= 0f)
        {
            FailDelivery();
            return;
        }
        if (game.driving && FlatDistance(game.vehicle.transform.position, beacon.position) < 6.5f)
            CompleteDelivery(game);
        else
        {
            pulse += Time.deltaTime * 3f;
            float height = 8f + Mathf.Sin(pulse) * 0.35f;
            beacon.localScale = new Vector3(1.15f, height, 1.15f);
            Vector3 bp = beacon.position;
            bp.y = height;
            beacon.position = bp;
        }
    }

    void OnGUI()
    {
        if (state != MissionState.Complete && state != MissionState.DeliveryFailed) return;
        if (Time.timeScale <= 0f) return;
        GUI.skin.button.fontSize = Mathf.Max(16, Screen.width / 42);
        if (GUI.Button(new Rect(18f, 52f, 168f, 36f), "ACCEPT"))
            AcceptOrder();
    }

    void AcceptOrder()
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null || game.vehicle == null) return;
        if (state != MissionState.Complete && state != MissionState.DeliveryFailed) return;
        Vector3 from = game.vehicle.transform.position;
        destIndex = PickDrop(from);
        offerDistance = FlatDistance(from, DropPoints[destIndex]);

        activeDifficulty = difficulty;
        float tScale = TimeScaleFor(activeDifficulty);
        float baseTime = Mathf.Clamp(offerDistance / 8f + 22f, 28f, 100f);
        timeLeft = baseTime * tScale;

        state = MissionState.DeliveryActive;
        SpawnBeacon(destIndex, true);
    }

    float TimeScaleFor(DeliveryDifficulty d)
    {
        if (d == DeliveryDifficulty.Easy) return easyTimeScale;
        if (d == DeliveryDifficulty.Hard) return hardTimeScale;
        return normalTimeScale;
    }

    float PayScaleFor(DeliveryDifficulty d)
    {
        if (d == DeliveryDifficulty.Easy) return easyPayScale;
        if (d == DeliveryDifficulty.Hard) return hardPayScale;
        return normalPayScale;
    }

    int PickDrop(Vector3 from)
    {
        int best = 0;
        float bestDist = -1f;
        int guard = 0;
        int choice = Random.Range(0, DropPoints.Length);
        while (guard < 8)
        {
            float dist = FlatDistance(from, DropPoints[choice]);
            if (dist > bestDist) { bestDist = dist; best = choice; }
            if (dist >= 28f) return choice;
            choice = (choice + 1) % DropPoints.Length;
            guard++;
        }
        return best;
    }

    void SpawnBeacon(int index, bool resetPulse)
    {
        if (beacon != null) Destroy(beacon.gameObject);
        index = Mathf.Clamp(index, 0, DropPoints.Length - 1);
        destIndex = index;
        GameObject pillar = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
        pillar.name = "Delivery Beacon";
        Vector3 p = DropPoints[index];
        pillar.transform.position = new Vector3(p.x, 8f, p.z);
        pillar.transform.localScale = new Vector3(1.15f, 8f, 1.15f);
        Strip(pillar);
        var renderer = pillar.GetComponent<Renderer>();
        Shader lit = MetroRiftShaders.ResolveLitShader();
        if (lit != null)
            renderer.material = new Material(lit);
        // Hard = redder, Easy = greener, Normal = orange
        if (activeDifficulty == DeliveryDifficulty.Hard)
            renderer.material.color = new Color(1f, .28f, .18f);
        else if (activeDifficulty == DeliveryDifficulty.Easy)
            renderer.material.color = new Color(.35f, .95f, .4f);
        else
            renderer.material.color = new Color(1f, .62f, .12f);
        var glow = new GameObject("Delivery Glow");
        glow.transform.SetParent(pillar.transform, false);
        var light = glow.AddComponent<Light>();
        light.type = LightType.Point;
        light.color = renderer.material.color;
        light.range = 18f;
        light.intensity = 2.2f;
        beacon = pillar.transform;
        if (resetPulse) pulse = 0f;
    }

    void CompleteDelivery(MetroRiftBootstrap game)
    {
        float payScale = PayScaleFor(activeDifficulty);
        float chainMul = 1f + Mathf.Min(maxChainBonus, chainStreak * chainBonusPerStreak);
        int payout = Mathf.RoundToInt((50f + offerDistance * 2f + Mathf.Max(0f, timeLeft) * 5f) * payScale * chainMul);
        game.money += payout;
        chainStreak++;
        if (cycleDifficulty)
        {
            int next = ((int)difficulty + 1) % 3;
            difficulty = (DeliveryDifficulty)next;
        }
        state = MissionState.Complete;
        timeLeft = 0f;
        if (beacon != null) Destroy(beacon.gameObject);
        beacon = null;
        var save = game.GetComponent<LocalSaveSystem>();
        if (save != null) save.Save();
    }

    void FailDelivery()
    {
        chainStreak = 0;
        state = MissionState.DeliveryFailed;
        timeLeft = 0f;
        if (beacon != null) Destroy(beacon.gameObject);
        beacon = null;
        var game = MetroRiftBootstrap.Instance;
        if (game == null) return;
        var save = game.GetComponent<LocalSaveSystem>();
        if (save != null) save.Save();
    }

    static float FlatDistance(Vector3 a, Vector3 b)
    {
        a.y = 0f;
        b.y = 0f;
        return Vector3.Distance(a, b);
    }

    static void Strip(GameObject g)
    {
        var col = g.GetComponent<Collider>();
        if (col == null) return;
        col.enabled = false;
        Destroy(col);
    }
}
