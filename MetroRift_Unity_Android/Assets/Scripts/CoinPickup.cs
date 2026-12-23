using UnityEngine;

public class CoinPickup : MonoBehaviour
{
    public int id;
    public int value = 25;
    float baseY;
    float phase;

    void Start()
    {
        baseY = transform.position.y;
        phase = Random.Range(0f, 6.28f);
    }

    void Update()
    {
        phase += Time.deltaTime;
        transform.Rotate(0f, 140f * Time.deltaTime, 0f, Space.World);
        Vector3 p = transform.position;
        p.y = baseY + Mathf.Sin(phase * 3f) * 0.12f;
        transform.position = p;
    }

    void OnTriggerEnter(Collider other)
    {
        var game = MetroRiftBootstrap.Instance;
        if (game == null || (game.coinsCollected & (1 << id)) != 0) return;
        Transform root = other.attachedRigidbody != null ? other.attachedRigidbody.transform : other.transform;
        bool player = game.player != null && (root == game.player || root.IsChildOf(game.player));
        bool car = game.vehicle != null && (root == game.vehicle.transform || root.IsChildOf(game.vehicle.transform));
        if (!player && !car) return;
        game.coinsCollected |= 1 << id;
        game.money += value;
        var save = game.GetComponent<LocalSaveSystem>();
        if (save != null) save.Save();
        Destroy(gameObject);
    }
}
