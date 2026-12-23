#if UNITY_EDITOR
using System;
using System.IO;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEngine;

namespace MetroRift.Editor
{
    /// <summary>
    /// Batch-mode entry point used by CI and local Unity Editor builds.
    /// Invoke with -executeMethod MetroRift.Editor.AndroidBuild.Build.
    /// GameCI supplies -customBuildPath; local builds default to Build/Android/MetroRift.apk.
    /// </summary>
    public static class AndroidBuild
    {
        public static void Build()
        {
            if (!EditorUserBuildSettings.SwitchActiveBuildTarget(
                    BuildTargetGroup.Android, BuildTarget.Android))
            {
                throw new InvalidOperationException("Could not switch the active Unity build target to Android. Install Android Build Support (SDK, NDK and OpenJDK) for this Editor version.");
            }

            EditorUserBuildSettings.buildAppBundle = false;

            var scenes = Array.FindAll(
                EditorBuildSettings.scenes,
                scene => scene.enabled && !string.IsNullOrEmpty(scene.path));

            if (scenes.Length == 0)
                throw new InvalidOperationException("No enabled scenes are listed in ProjectSettings/EditorBuildSettings.asset.");

            foreach (var scene in scenes)
            {
                if (!File.Exists(scene.path))
                    throw new FileNotFoundException("A scene listed in Build Settings is missing.", scene.path);
            }

            var outputPath = GetArgument("-customBuildPath");
            if (string.IsNullOrEmpty(outputPath))
                outputPath = Path.Combine("Build", "Android", "MetroRift.apk");

            if (Directory.Exists(outputPath))
                outputPath = Path.Combine(outputPath, "MetroRift.apk");
            if (!outputPath.EndsWith(".apk", StringComparison.OrdinalIgnoreCase))
                outputPath += ".apk";

            var outputDirectory = Path.GetDirectoryName(outputPath);
            if (!string.IsNullOrEmpty(outputDirectory))
                Directory.CreateDirectory(outputDirectory);

            var options = new BuildPlayerOptions
            {
                scenes = Array.ConvertAll(scenes, scene => scene.path),
                locationPathName = outputPath,
                target = BuildTarget.Android,
                options = BuildOptions.None
            };

            Debug.Log("MetroRift Android build starting. Output: " + Path.GetFullPath(outputPath));
            var report = BuildPipeline.BuildPlayer(options);
            var summary = report.summary;

            Debug.Log("MetroRift Android build result: " + summary.result
                + "; errors=" + summary.totalErrors
                + "; warnings=" + summary.totalWarnings
                + "; output=" + summary.outputPath);

            if (summary.result != BuildResult.Succeeded)
                throw new BuildFailedException("MetroRift Android APK build failed: " + summary.result);
            if (!File.Exists(summary.outputPath))
                throw new BuildFailedException("Unity reported success but the APK file does not exist: " + summary.outputPath);

            Debug.Log("METRORIFT_APK_OK " + summary.outputPath
                + " (" + new FileInfo(summary.outputPath).Length + " bytes)");
        }

        static string GetArgument(string name)
        {
            var args = Environment.GetCommandLineArgs();
            for (var i = 0; i < args.Length - 1; i++)
                if (string.Equals(args[i], name, StringComparison.Ordinal))
                    return args[i + 1];
            return null;
        }
    }
}
#endif
