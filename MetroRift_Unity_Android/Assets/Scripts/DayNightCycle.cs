using UnityEngine;

public class DayNightCycle : MonoBehaviour
{
    Light sun;
    float phase = 0.18f;
    void Start() { sun = GetComponent<Light>(); }
    void Update()
    {
        phase = (phase + Time.deltaTime / 360f) % 1f;
        float angle = phase * 360f - 90f;
        transform.rotation = Quaternion.Euler(angle, -32f, 0);
        float daylight = Mathf.Clamp01(Mathf.Sin(phase * Mathf.PI * 2f) * 1.2f + .12f);
        if (sun != null) sun.intensity = Mathf.Lerp(.12f, 1.2f, daylight);
        RenderSettings.ambientLight = Color.Lerp(new Color(.12f,.15f,.22f), new Color(.65f,.67f,.7f), daylight);
        RenderSettings.fogColor = Color.Lerp(new Color(.08f,.1f,.16f), new Color(.58f,.64f,.7f), daylight);
    }
}
