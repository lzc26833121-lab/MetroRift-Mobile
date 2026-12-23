using UnityEngine;
using UnityEngine.EventSystems;

public class MetroRiftBootstrap : MonoBehaviour
{
    public static MetroRiftBootstrap Instance;
    public Transform player;
    public VehicleController vehicle;
    public Camera mainCamera;
    public MissionDirector mission;
    public bool driving;
    public int money;
    public int coinsCollected;
    public float moveX, moveY;
    public bool sprint, jumpPressed, throttle, brake;
    public float lookX, lookY;
    bool lookDragging;
    bool paused;
    int moveFinger = -1, lookFinger = -1;
    Vector2 moveTouchOrigin;

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void StartGame()
    {
        if (FindObjectOfType<MetroRiftBootstrap>() == null)
            new GameObject("MetroRift Runtime").AddComponent<MetroRiftBootstrap>();
    }

    void Awake()
    {
        Instance = this;
        Application.targetFrameRate = 60;
        BuildWorld();
        BuildPlayer();
        BuildVehicle();
        BuildCamera();
        BuildCityLife();
        mission = gameObject.AddComponent<MissionDirector>();
        gameObject.AddComponent<LocalSaveSystem>().Load();
        BuildCoins();
    }

    void BuildWorld()
    {
        RenderSettings.ambientLight = new Color(.62f, .65f, .7f);
        RenderSettings.fog = true;
        RenderSettings.fogColor = new Color(.58f, .64f, .7f);
        RenderSettings.fogStartDistance = 70;
        RenderSettings.fogEndDistance = 230;

        MakeCube("Ground", new Vector3(0,-.55f,0), new Vector3(240,1,240), new Color(.23f,.28f,.24f));
        MakeCube("Main Road", new Vector3(0,.01f,0), new Vector3(13,.08f,220), new Color(.12f,.13f,.15f));
        MakeCube("Cross Road", new Vector3(0,.02f,0), new Vector3(220,.08f,12), new Color(.12f,.13f,.15f));
        // Visual curbs only. Colliders here were stopping the car.
        MakeCube("West Sidewalk", new Vector3(-9.2f,.08f,0), new Vector3(4,.18f,220), new Color(.42f,.43f,.42f), false);
        MakeCube("East Sidewalk", new Vector3(9.2f,.08f,0), new Vector3(4,.18f,220), new Color(.42f,.43f,.42f), false);
        MakeCube("North Sidewalk", new Vector3(0,.08f,9.2f), new Vector3(220,.18f,4), new Color(.42f,.43f,.42f), false);
        MakeCube("South Sidewalk", new Vector3(0,.08f,-9.2f), new Vector3(220,.18f,4), new Color(.42f,.43f,.42f), false);
        for (int i=-4; i<=4; i++)
        {
            MakeCube("Crosswalk", new Vector3(i*1.2f,.09f,6.4f), new Vector3(.7f,.035f,2.4f), new Color(.82f,.83f,.8f), false);
            MakeCube("Crosswalk", new Vector3(6.4f,.09f,i*1.2f), new Vector3(2.4f,.035f,.7f), new Color(.82f,.83f,.8f), false);
        }
        for (int z=-100; z<=100; z+=8)
            MakeCube("Lane Mark", new Vector3(0,.08f,z), new Vector3(.18f,.025f,3.5f), new Color(.85f,.78f,.52f), false);
        for (int x=-100; x<=100; x+=8)
            MakeCube("Lane Mark", new Vector3(x,.08f,0), new Vector3(3.5f,.025f,.18f), new Color(.85f,.78f,.52f), false);

        Random.InitState(73);
        for (int x=-5; x<=5; x++)
        for (int z=-5; z<=5; z++)
        {
            if (Mathf.Abs(x)<=1 || Mathf.Abs(z)<=1) continue;
            float h=Random.Range(7f,25f), w=Random.Range(7f,12f);
            Vector3 p=new Vector3(x*19, h*.5f, z*19);
            Color c=Color.Lerp(new Color(.28f,.32f,.38f),new Color(.55f,.56f,.57f),Random.value);
            MakeCube("Building",p,new Vector3(w,h,w),c);
            for (int k=0;k<3;k++)
            {
                float yy=Random.Range(2f,h-1f);
                MakeCube("Window Band",p+new Vector3(0,yy, w*.501f),new Vector3(w*.72f,.45f,.06f),new Color(.12f,.22f,.29f), false);
            }
        }
        for(int i=0;i<45;i++)
        {
            float x=Random.Range(-105,105), z=Random.Range(-105,105);
            if(Mathf.Abs(x)<9 || Mathf.Abs(z)<9) continue;
            GameObject trunk=GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            trunk.name="Tree Trunk"; trunk.transform.position=new Vector3(x,1.2f,z);
            trunk.transform.localScale=new Vector3(.35f,1.2f,.35f);
            trunk.isStatic = true;
            trunk.GetComponent<Renderer>().material.color=new Color(.25f,.16f,.1f);
            StripCollider(trunk);
            GameObject crown=GameObject.CreatePrimitive(PrimitiveType.Sphere);
            crown.name="Tree Crown"; crown.transform.position=new Vector3(x,3.1f,z);
            crown.transform.localScale=Vector3.one*2.7f;
            crown.isStatic = true;
            crown.GetComponent<Renderer>().material.color=new Color(.12f,.29f,.17f);
            StripCollider(crown);
        }
        for (int z=-90; z<=90; z+=30)
        {
            GameObject pole = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            pole.name = "Street Lamp"; pole.transform.position = new Vector3(-11, 3.2f, z);
            pole.transform.localScale = new Vector3(.12f, 3.2f, .12f);
            pole.isStatic = true;
            pole.GetComponent<Renderer>().material.color = new Color(.18f,.19f,.2f);
            StripCollider(pole);
            GameObject lamp = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            lamp.name = "Street Lamp Bulb";
            lamp.transform.position = new Vector3(-11, 6.4f, z);
            lamp.transform.localScale = Vector3.one*.45f;
            lamp.isStatic = true;
            lamp.GetComponent<Renderer>().material.color = new Color(1f,.82f,.55f);
            StripCollider(lamp);
        }
        var lightObj=new GameObject("Sun"); var sun=lightObj.AddComponent<Light>();
        sun.type=LightType.Directional; sun.intensity=1.15f;
        lightObj.transform.rotation=Quaternion.Euler(48,-32,0);
        lightObj.AddComponent<DayNightCycle>();
    }

    GameObject MakeCube(string n, Vector3 p, Vector3 s, Color c, bool solid = true)
    {
        GameObject g=GameObject.CreatePrimitive(PrimitiveType.Cube);
        g.name=n; g.transform.position=p; g.transform.localScale=s; g.isStatic=true;
        var r=g.GetComponent<Renderer>(); r.material=new Material(Shader.Find("Standard")); r.material.color=c;
        if (!solid) StripCollider(g);
        return g;
    }

    static void StripCollider(GameObject g)
    {
        if (g == null) return;
        var col = g.GetComponent<Collider>();
        if (col == null) return;
        col.enabled = false;
        Destroy(col);
    }

    void BuildPlayer()
    {
        GameObject p=GameObject.CreatePrimitive(PrimitiveType.Capsule);
        p.name="Player"; p.transform.position=new Vector3(2,1.1f,5);
        var rb=p.AddComponent<Rigidbody>(); rb.constraints=RigidbodyConstraints.FreezeRotation;
        rb.mass=75; rb.interpolation=RigidbodyInterpolation.Interpolate;
        p.AddComponent<ThirdPersonController>();
        player=p.transform;
    }

    void BuildVehicle()
    {
        GameObject car=new GameObject("Parked Compact");
        car.transform.position=new Vector3(3,0.8f,8);
        var body=GameObject.CreatePrimitive(PrimitiveType.Cube);
        body.name="Body"; body.transform.SetParent(car.transform,false);
        body.transform.localPosition=new Vector3(0,.25f,0); body.transform.localScale=new Vector3(2.1f,.65f,4.1f);
        body.GetComponent<Renderer>().material.color=new Color(.65f,.12f,.1f);
        StripCollider(body);
        var roof=GameObject.CreatePrimitive(PrimitiveType.Cube);
        roof.transform.SetParent(car.transform,false); roof.transform.localPosition=new Vector3(0,.82f,-.15f);
        roof.transform.localScale=new Vector3(1.55f,.65f,1.9f);
        roof.GetComponent<Renderer>().material.color=new Color(.13f,.2f,.25f);
        StripCollider(roof);
        for(int x=-1;x<=1;x+=2) for(int z=-1;z<=1;z+=2)
        {
            var wheel=GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            wheel.transform.SetParent(car.transform,false);
            wheel.transform.localPosition=new Vector3(x*1.02f,.05f,z*1.35f);
            wheel.transform.localRotation=Quaternion.Euler(0,0,90);
            wheel.transform.localScale=new Vector3(.42f,.22f,.42f);
            wheel.GetComponent<Renderer>().material.color=Color.black;
            StripCollider(wheel);
        }
        var rb=car.AddComponent<Rigidbody>(); rb.mass=1150; rb.interpolation=RigidbodyInterpolation.Interpolate;
        rb.constraints=RigidbodyConstraints.FreezeRotationX|RigidbodyConstraints.FreezeRotationZ;
        rb.collisionDetectionMode = CollisionDetectionMode.Continuous;
        var box=car.AddComponent<BoxCollider>(); box.center=new Vector3(0,.35f,0); box.size=new Vector3(2.15f,1.35f,4.2f);
        vehicle=car.AddComponent<VehicleController>();
    }

    void BuildCamera()
    {
        mainCamera=Camera.main;
        if(mainCamera==null) { var c=new GameObject("Main Camera"); c.tag="MainCamera"; mainCamera=c.AddComponent<Camera>(); }
        mainCamera.fieldOfView=68;
        mainCamera.gameObject.AddComponent<CameraRig>();
    }

    void BuildCityLife()
    {
        for (int i = 0; i < 5; i++)
        {
            GameObject traffic = new GameObject("Ambient Traffic " + i);
            float lane = i % 2 == 0 ? -3.2f : 3.2f;
            float z = -88f + i * 35f;
            traffic.transform.position = new Vector3(lane, .75f, z);
            traffic.transform.rotation = Quaternion.Euler(0f, i % 2 == 0 ? 0f : 180f, 0f);
            GameObject shell = GameObject.CreatePrimitive(PrimitiveType.Cube);
            shell.transform.SetParent(traffic.transform, false);
            shell.transform.localPosition = new Vector3(0, .1f, 0);
            shell.transform.localScale = new Vector3(1.7f, .8f, 3.3f);
            shell.GetComponent<Renderer>().material.color = Color.Lerp(new Color(.1f,.3f,.65f), new Color(.7f,.7f,.72f), i / 5f);
            StripCollider(shell);
            var box = traffic.AddComponent<BoxCollider>();
            box.center = new Vector3(0f, .1f, 0f);
            box.size = new Vector3(1.7f, .8f, 3.3f);
            var rb = traffic.AddComponent<Rigidbody>();
            rb.isKinematic = true;
            rb.useGravity = false;
            rb.interpolation = RigidbodyInterpolation.Interpolate;
            traffic.AddComponent<TrafficVehicleAI>();
        }
        for (int i = 0; i < 12; i++)
        {
            GameObject npc = GameObject.CreatePrimitive(PrimitiveType.Capsule);
            npc.name = "Pedestrian NPC";
            npc.transform.position = new Vector3(Random.Range(-90f,90f), .95f, Random.Range(-90f,90f));
            if (Mathf.Abs(npc.transform.position.x) < 10) npc.transform.position += Vector3.right * 14;
            if (Mathf.Abs(npc.transform.position.z) < 10) npc.transform.position += Vector3.forward * 14;
            npc.transform.localScale = new Vector3(.65f, .95f, .65f);
            npc.GetComponent<Renderer>().material.color = Color.HSVToRGB(Random.value, .45f, .8f);
            StripCollider(npc);
            npc.AddComponent<PedestrianAI>();
        }
    }

    void BuildCoins()
    {
        Vector3[] spots =
        {
            new Vector3(6f, 1.05f, 18f),
            new Vector3(-6f, 1.05f, 28f),
            new Vector3(14f, 1.05f, 40f),
            new Vector3(-16f, 1.05f, -20f),
            new Vector3(20f, 1.05f, -36f),
            new Vector3(-22f, 1.05f, 55f),
            new Vector3(8f, 1.05f, -48f),
            new Vector3(-8f, 1.05f, 68f),
            new Vector3(0f, 1.05f, 36f),
            new Vector3(0f, 1.05f, -24f),
            new Vector3(0f, 1.05f, 56f),
            new Vector3(0f, 1.05f, -56f),
            new Vector3(3.2f, 1.05f, 88f),
            new Vector3(-3.2f, 1.05f, -88f),
            new Vector3(32f, 1.05f, 0f),
            new Vector3(-32f, 1.05f, 0f),
            new Vector3(48f, 1.05f, 3f),
            new Vector3(-48f, 1.05f, -3f),
            new Vector3(72f, 1.05f, 0f),
            new Vector3(-72f, 1.05f, 0f),
            new Vector3(9.2f, 1.05f, 24f),
            new Vector3(-9.2f, 1.05f, -44f),
            new Vector3(9.2f, 1.05f, -72f),
            new Vector3(-9.2f, 1.05f, 84f)
        };
        for (int i = 0; i < spots.Length; i++)
        {
            if ((coinsCollected & (1 << i)) != 0) continue;
            GameObject coin = new GameObject("Coin " + i);
            coin.transform.position = spots[i];
            GameObject disc = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            disc.name = "Disc";
            disc.transform.SetParent(coin.transform, false);
            disc.transform.localScale = new Vector3(.7f, .05f, .7f);
            var renderer = disc.GetComponent<Renderer>();
            renderer.material.color = new Color(1f, .82f, .2f);
            StripCollider(disc);
            var box = coin.AddComponent<BoxCollider>();
            box.isTrigger = true;
            box.center = new Vector3(0f, .35f, 0f);
            box.size = new Vector3(1.5f, 1.5f, 1.5f);
            var pickup = coin.AddComponent<CoinPickup>();
            pickup.id = i;
            pickup.value = 25;
        }
    }

    public void ToggleVehicle()
    {
        if (vehicle == null || player == null) return;
        if (!driving && Vector3.Distance(player.position, vehicle.transform.position) < 4.5f)
        {
            driving = true;
            player.gameObject.SetActive(false);
            vehicle.enabled = true;
        }
        else if (driving)
        {
            driving = false;
            throttle = brake = false;
            vehicle.enabled = false;
            player.gameObject.SetActive(true);
            player.position = FindExitPoint();
            player.rotation = Quaternion.Euler(0f, vehicle.transform.eulerAngles.y, 0f);
            var prb = player.GetComponent<Rigidbody>();
            if (prb != null)
            {
                prb.velocity = Vector3.zero;
                prb.angularVelocity = Vector3.zero;
            }
        }
    }

    Vector3 FindExitPoint()
    {
        Vector3[] spots =
        {
            vehicle.transform.position + vehicle.transform.right * 2.6f + Vector3.up,
            vehicle.transform.position - vehicle.transform.right * 2.6f + Vector3.up,
            vehicle.transform.position - vehicle.transform.forward * 3.4f + Vector3.up,
            vehicle.transform.position + vehicle.transform.forward * 3.4f + Vector3.up
        };
        foreach (var spot in spots)
        {
            Vector3 feet = spot;
            Vector3 head = spot + Vector3.up * 1.2f;
            if (!Physics.CheckCapsule(feet, head, .35f, ~0, QueryTriggerInteraction.Ignore))
                return spot;
        }
        return spots[0];
    }

    public void ResetVehicle()
    {
        if (vehicle == null) return;
        Vector3 p = vehicle.transform.position;
        if (Mathf.Abs(p.x) > 7.5f && Mathf.Abs(p.z) > 7.5f)
        {
            if (Mathf.Abs(p.x) < Mathf.Abs(p.z)) p.x = Mathf.Clamp(p.x, -4f, 4f);
            else p.z = Mathf.Clamp(p.z, -4f, 4f);
        }
        p.y = 0.95f;
        vehicle.transform.position = p;
        vehicle.transform.rotation = Quaternion.Euler(0f, vehicle.transform.eulerAngles.y, 0f);
        vehicle.ResetMotion();
    }

    void Update()
    {
        if (Input.GetKeyDown(KeyCode.Escape)) paused = !paused;
        Time.timeScale = paused ? 0f : 1f;
        if (paused)
        {
            moveX = moveY = 0f;
            throttle = brake = sprint = false;
            return;
        }
        if (Input.GetKeyDown(KeyCode.E)) ToggleVehicle();
        if (driving && Input.GetKeyDown(KeyCode.R)) ResetVehicle();

        for (int i = 0; i < Input.touchCount; i++)
        {
            Touch t = Input.GetTouch(i);
            if (t.phase == TouchPhase.Began)
            {
                if (t.position.x < Screen.width * .46f && t.position.y < Screen.height * .78f && moveFinger < 0)
                { moveFinger = t.fingerId; moveTouchOrigin = t.position; }
                else if (t.position.x >= Screen.width * .46f && lookFinger < 0) lookFinger = t.fingerId;
            }
            if (t.fingerId == moveFinger)
            {
                if (t.phase == TouchPhase.Ended || t.phase == TouchPhase.Canceled)
                { moveFinger = -1; moveX = moveY = 0; }
                else
                {
                    Vector2 v = (t.position - moveTouchOrigin) / (Mathf.Min(Screen.width, Screen.height) * .12f);
                    moveX = Mathf.Clamp(v.x, -1, 1); moveY = Mathf.Clamp(v.y, -1, 1);
                }
            }
            if (t.fingerId == lookFinger)
            {
                if (t.phase == TouchPhase.Ended || t.phase == TouchPhase.Canceled) lookFinger = -1;
                else if (t.phase == TouchPhase.Moved)
                {
                    lookX += t.deltaPosition.x * .16f;
                    // Touch coordinates use a bottom-left origin: upward finger motion is +Y.
                    lookY += t.deltaPosition.y * .16f;
                }
            }
        }
    }

    void OnGUI()
    {
        GUI.skin.label.fontSize=Mathf.Max(16,Screen.width/42);
        GUI.skin.button.fontSize=Mathf.Max(18,Screen.width/38);
        float s=Mathf.Min(Screen.width,Screen.height);
        float pad=s*.035f, d=s*.17f;
        Rect joy=new Rect(pad,Screen.height-d-pad,d,d);
        GUI.Box(joy,"MOVE");
        if (!paused && Input.touchCount == 0)
        {
            if (Event.current.type == EventType.MouseDown && Event.current.button == 0)
                lookDragging = Event.current.mousePosition.x > Screen.width * .48f;
            if (Event.current.type == EventType.MouseUp && Event.current.button == 0) lookDragging = false;
            if (lookDragging && Event.current.type == EventType.MouseDrag && Event.current.button == 0)
            {
                lookX += Event.current.delta.x * .16f;
                // IMGUI coordinates use a top-left origin, so negate delta.y to match touch lookY.
                lookY -= Event.current.delta.y * .16f;
            }
            if (Event.current.type==EventType.MouseDown || Event.current.type==EventType.MouseDrag)
            {
                Vector2 mp=Event.current.mousePosition;
                if (joy.Contains(mp))
                {
                    Vector2 center=new Vector2(joy.center.x, joy.center.y);
                    Vector2 v=(mp-center)/(d*.42f);
                    moveX=Mathf.Clamp(v.x,-1,1); moveY=Mathf.Clamp(-v.y,-1,1);
                }
            }
            if (Event.current.type==EventType.MouseUp) { moveX=moveY=0; throttle=brake=sprint=false; }
        }
        if (!driving && GUI.RepeatButton(new Rect(pad+d*.25f,Screen.height-d*.52f,d*.65f,d*.32f),"SPRINT")) sprint=true;
        if (GUI.Button(new Rect(Screen.width-pad-d*.8f,Screen.height-d-pad,d*.8f,d*.42f),driving?"EXIT":"ENTER")) ToggleVehicle();
        if (driving)
        {
            throttle=GUI.RepeatButton(new Rect(Screen.width-pad-d*.85f,Screen.height-d*1.65f,d*.85f,d*.55f),"GAS");
            brake=GUI.RepeatButton(new Rect(Screen.width-pad-d*.85f,Screen.height-d*.98f,d*.85f,d*.48f),"BRAKE");
            if (GUI.Button(new Rect(Screen.width*.40f, 58f, 130f, 36f), "RESET")) ResetVehicle();
            GUI.Label(new Rect(Screen.width*.40f,18,260,36), Mathf.RoundToInt(vehicle.SpeedKph)+" km/h");
        }
        else if (GUI.Button(new Rect(Screen.width-pad-d*.8f,Screen.height-d*1.65f,d*.8f,d*.55f),"JUMP"))
        {
            jumpPressed=true;
        }
        string objective = mission == null ? "CITY PROTOTYPE" : mission.Objective;
        GUI.Label(new Rect(pad,12,Screen.width*.9f,40), "METRORIFT  |  $" + money + "  |  " + objective);
        DrawMiniMap(pad, d);
        if (GUI.Button(new Rect(Screen.width-pad-d*.38f, pad, d*.38f, d*.32f), paused ? "PLAY" : "II"))
            paused = !paused;
        if (paused)
        {
            throttle = brake = sprint = false;
            moveX = moveY = 0f;
            GUI.Box(new Rect(Screen.width*.28f, Screen.height*.28f, Screen.width*.44f, Screen.height*.4f), "PAUSED");
            if (GUI.Button(new Rect(Screen.width*.36f, Screen.height*.42f, Screen.width*.28f, d*.42f), "RESUME")) paused = false;
            if (GUI.Button(new Rect(Screen.width*.36f, Screen.height*.54f, Screen.width*.28f, d*.42f), "SAVE")) GetComponent<LocalSaveSystem>().Save();
        }
    }

    void DrawMiniMap(float pad, float controlSize)
    {
        float mapSize = Mathf.Clamp(controlSize * 1.05f, 86f, 150f);
        Rect map = new Rect(Screen.width - mapSize - pad, pad + controlSize * .42f, mapSize, mapSize);
        GUI.Box(map, "CITY");
        float inner = mapSize - 18f;
        Vector2 center = new Vector2(map.x + map.width * .5f, map.y + map.height * .56f);
        GUI.Box(new Rect(center.x - inner * .045f, map.y + 18f, inner * .09f, inner), "");
        GUI.Box(new Rect(map.x + 9f, center.y - inner * .045f, inner, inner * .09f), "");
        Vector3 focus = driving && vehicle != null ? vehicle.transform.position : player.position;
        DrawMapDot(center, focus, inner, "P");
        if (vehicle != null) DrawMapDot(center, vehicle.transform.position, inner, "C");
        if (mission != null && mission.TryGetMapMarker(out Vector3 marker))
            DrawMapDot(center, marker, inner, mission.state == MissionDirector.MissionState.DeliveryActive ? "D" : "X");
    }

    void DrawMapDot(Vector2 center, Vector3 world, float mapSize, string mark)
    {
        float scale = mapSize / 220f;
        float x = center.x + Mathf.Clamp(world.x, -110f, 110f) * scale;
        float y = center.y - Mathf.Clamp(world.z, -110f, 110f) * scale;
        GUI.Label(new Rect(x - 8f, y - 10f, 20f, 20f), mark);
    }
}
