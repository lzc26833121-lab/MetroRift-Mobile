using UnityEngine;

/// <summary>
/// Shared shader resolution so Bootstrap and MissionDirector do not each own a copy.
/// Standard may be stripped on Android; fall back before assigning materials.
/// </summary>
public static class MetroRiftShaders
{
    public static Shader ResolveLitShader()
    {
        Shader s = Shader.Find("Standard");
        if (s != null) return s;
        s = Shader.Find("Mobile/Diffuse");
        if (s != null) return s;
        s = Shader.Find("Legacy Shaders/Diffuse");
        if (s != null) return s;
        return Shader.Find("Unlit/Color");
    }
}
